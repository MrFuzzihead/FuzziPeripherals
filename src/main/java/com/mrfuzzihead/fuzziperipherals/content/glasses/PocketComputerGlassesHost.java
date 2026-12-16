package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.PocketGlassesHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

import dan200.computercraft.api.lua.LuaException;

/**
 * A glasses host owned by a Pocket Computer.
 *
 * <p>
 * Unlike the fixed-Computer host, availability is not implied by a loaded tile. The pocket computer is an item, so the
 * host serves only while an online player holds the pocket stack with this computer id and that player also owns
 * glasses bound to this computer. A dropped, stored, destroyed or turned-off pocket computer therefore ends the
 * session and clears the client even if the glasses are still worn. When the holder returns, the same computer id and
 * terminal id are resolved again and the surface is reattached and resynchronized.
 * </p>
 *
 * <p>
 * {@code pocketSeen} records that this host has resolved a real holder at least once. It keeps the host from treating
 * a merely worn copy of the glasses as sufficient before any pocket computer has been seen, which is the copied-item
 * case. Ambiguous or copied pocket holders are rejected rather than split; the normal W5a authorization still decides
 * which wearer can receive snapshots and input.
 * </p>
 */
public final class PocketComputerGlassesHost extends ComputerGlassesHost implements PocketGlassesHost {

    private volatile boolean pocketSeen;
    private volatile UUID lastHolderUuid;

    public PocketComputerGlassesHost(int computerId) {
        super(computerId);
    }

    /** @return whether a real pocket-computer holder has been resolved for this host */
    public boolean hasSeenPocketHolder() {
        return pocketSeen;
    }

    @Override
    public long bind() throws LuaException {
        if (deactivated) {
            throw new LuaException("The glasses API is not available on this computer");
        }
        if (!GlassesServerEvents.isServerThread()) {
            throw new LuaException("glasses.bind() must run on the server thread");
        }
        PocketComputers.Resolution resolution = PocketComputers.resolve(getComputerId());
        if (resolution.ambiguous) {
            throw new LuaException(
                "Pocket Computer " + getComputerId()
                    + " is held in more than one place; remove the copies before binding");
        }
        if (resolution.holder == null) {
            throw new LuaException("Pocket Computer " + getComputerId() + " is not held by an online player");
        }
        GlassesBindingService.BindResult result = GlassesBindingService.bind(resolution.holder, getComputerId());
        if (result == null) {
            throw new LuaException("The Pocket Computer holder has no glasses to bind");
        }
        pocketSeen = true;
        refresh();
        return result.terminalId;
    }

    @Override
    public boolean unbind() throws LuaException {
        if (deactivated) {
            throw new LuaException("The glasses API is not available on this computer");
        }
        if (!GlassesServerEvents.isServerThread()) {
            throw new LuaException("glasses.unbind() must run on the server thread");
        }
        PocketComputers.Resolution resolution = PocketComputers.resolve(getComputerId());
        if (resolution.ambiguous) {
            throw new LuaException(
                "Pocket Computer " + getComputerId()
                    + " is held in more than one place; remove the copies before unbinding");
        }
        if (resolution.holder == null) {
            throw new LuaException("Pocket Computer " + getComputerId() + " is not held by an online player");
        }
        int cleared = GlassesBindingService.unbind(resolution.holder, getComputerId());
        refresh();
        return cleared > 0;
    }

    @Override
    public boolean isBound() {
        if (deactivated) {
            return false;
        }
        PocketComputers.Resolution resolution = PocketComputers.resolve(getComputerId());
        return resolution.resolved() && GlassesBindingService.isBound(resolution.holder, getComputerId());
    }

    @Override
    protected void refreshSession() {
        PocketComputers.Resolution resolution = PocketComputers.resolve(getComputerId());
        if (!resolution.resolved()) {
            // Dropped, stored, turned off or copied into two holders: no owner means no serving host.
            if (activeTerminalId > 0L) {
                endSession();
            }
            lastHolderUuid = null;
            return;
        }
        pocketSeen = true;
        UUID holderUuid = resolution.holder.getUniqueID();
        ItemStack glasses = resolvePocketGlasses(resolution.holder);
        if (glasses == null) {
            if (lastHolderUuid != null && !lastHolderUuid.equals(holderUuid)) {
                // The pocket computer moved to a different holder that does not own the bound glasses.
                if (activeTerminalId > 0L) {
                    endSession();
                }
                lastHolderUuid = holderUuid;
                return;
            }
            lastHolderUuid = holderUuid;
            // The pocket computer is still held but the glasses item is temporarily absent (for example while it is
            // carried on the inventory cursor or dropped). Keep the server-side surface alive so re-equipping the
            // same bound glasses resynchronizes the existing content; stop serving the terminal while absent.
            if (activeTerminalId > 0L) {
                setUsers(Collections.<EntityPlayerMP>emptyList());
                if (registered) {
                    GlassesHostRegistry.unregister(this);
                    registered = false;
                }
            }
            return;
        }
        lastHolderUuid = holderUuid;
        long resolvedTerminal = TerminalId.get(glasses);
        int boundComputer = ComputerBinding.getComputerId(glasses);
        if (resolvedTerminal <= 0L || boundComputer != getComputerId()) {
            if (activeTerminalId > 0L) {
                endSession();
            }
            return;
        }
        DisplayHost owner = GlassesHostRegistry.get(resolvedTerminal);
        if (owner != null && owner != this) {
            // A copied pair must not duplicate access to an already claimed terminal.
            if (activeTerminalId > 0L) {
                endSession();
            }
            return;
        }
        if (resolvedTerminal != activeTerminalId) {
            if (activeTerminalId > 0L) {
                endSession();
            }
            startSession(resolvedTerminal);
        } else if (!registered) {
            GlassesHostRegistry.register(this);
            registered = true;
        } else if (GlassesHostRegistry.get(activeTerminalId) != this) {
            endSession();
            startSession(resolvedTerminal);
        }
        List<EntityPlayerMP> active = new ArrayList<>();
        if (resolution.holder != null) {
            ItemStack worn = GlassesSlots.worn(resolution.holder);
            if (worn != null && TerminalId.get(worn) == activeTerminalId
                && ComputerBinding.getComputerId(worn) == getComputerId()) {
                active.add(resolution.holder);
            }
        }
        setUsers(active);
        if (users.isEmpty() && registered) {
            // Keep the surface while the glasses are merely carried, but do not claim the terminal without a wearer.
            GlassesHostRegistry.unregister(this);
            registered = false;
        }
    }

    private ItemStack resolvePocketGlasses(EntityPlayerMP holder) {
        ItemStack worn = GlassesBindingService.wornGlasses(holder);
        if (worn != null) {
            return worn;
        }
        if (holder == null || holder.inventory == null || holder.inventory.mainInventory == null) {
            return null;
        }
        ItemStack fallback = null;
        for (ItemStack stack : holder.inventory.mainInventory) {
            if (stack == null || !(stack.getItem() instanceof ItemGlasses)) {
                continue;
            }
            if (ComputerBinding.getComputerId(stack) != getComputerId()) {
                continue;
            }
            if (activeTerminalId > 0L && TerminalId.get(stack) == activeTerminalId) {
                return stack;
            }
            if (fallback == null) {
                fallback = stack;
            }
        }
        return fallback;
    }

    @Override
    public boolean acceptsUser(EntityPlayerMP player) {
        if (!pocketSeen) {
            // Never authorize from glasses alone; a pocket holder must have been resolved first.
            return false;
        }
        PocketComputers.Resolution resolution = PocketComputers.resolve(getComputerId());
        if (!resolution.resolved() || resolution.holder != player) {
            return false;
        }
        return super.acceptsUser(player);
    }
}
