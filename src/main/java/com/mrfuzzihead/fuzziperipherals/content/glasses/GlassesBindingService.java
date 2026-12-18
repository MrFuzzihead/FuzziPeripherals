package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

/**
 * Shared glasses binding service for computer-bound terminals.
 *
 * <p>
 * The service is the single place that decides which glasses stack a player action targets. The worn helmet slot
 * wins; otherwise the lowest main-inventory slot with an {@link ItemGlasses} stack is used, so the choice is
 * deterministic and does not depend on item-stack iteration order. Bind creates or replaces the computer binding
 * while preserving the terminal id; unbind removes only the computer binding. Nothing here keys a host by item-stack
 * identity.
 * </p>
 *
 * <p>
 * Callers must invoke the mutating methods on the main server thread. The pocket adapter provides that dispatch; the
 * service itself intentionally has no queuing so tests can drive it directly.
 * </p>
 */
public final class GlassesBindingService {

    private GlassesBindingService() {}

    /** One successful bind. */
    public static final class BindResult {

        public final ItemStack stack;
        public final long terminalId;
        public final boolean worn;

        private BindResult(ItemStack stack, long terminalId, boolean worn) {
            this.stack = stack;
            this.terminalId = terminalId;
            this.worn = worn;
        }
    }

    /** @return the worn glasses stack, or {@code null} */
    public static ItemStack wornGlasses(EntityPlayerMP player) {
        return GlassesSlots.worn(player);
    }

    /** @return the lowest-slot carried glasses stack, or {@code null} */
    public static ItemStack carriedGlasses(EntityPlayerMP player) {
        if (player == null || player.inventory == null || player.inventory.mainInventory == null) {
            return null;
        }
        ItemStack[] stacks = player.inventory.mainInventory;
        for (ItemStack stack : stacks) {
            if (stack != null && stack.getItem() instanceof ItemGlasses) {
                return stack;
            }
        }
        return null;
    }

    /** @return the worn glasses when present, otherwise the deterministic carried stack */
    public static ItemStack resolveGlasses(EntityPlayerMP player) {
        ItemStack worn = wornGlasses(player);
        return worn != null ? worn : carriedGlasses(player);
    }

    /**
     * Bind the player's glasses to a computer id. A different existing computer binding is replaced because the
     * caller explicitly asked to bind; the terminal id is preserved unless the stack never had one.
     *
     * @return the bind result, or {@code null} when the player carries no glasses
     */
    public static BindResult bind(EntityPlayerMP player, int computerId) {
        if (computerId <= 0) {
            throw new IllegalArgumentException("Computer id must be positive");
        }
        ItemStack worn = wornGlasses(player);
        ItemStack stack = worn != null ? worn : carriedGlasses(player);
        if (stack == null) {
            return null;
        }
        BindResult result = bindStack(stack, computerId);
        return new BindResult(result.stack, result.terminalId, worn != null);
    }

    /**
     * Bind one specific glasses stack to a computer id. This is the shared commit path used by terminal calls, block
     * right-click binding and held-item pairing; the terminal id is preserved (or created when missing).
     *
     * @return the bind result, or {@code null} when the stack is not glasses
     */
    public static BindResult bindStack(ItemStack stack, int computerId) {
        if (stack == null || !(stack.getItem() instanceof ItemGlasses)) {
            return null;
        }
        if (computerId <= 0) {
            throw new IllegalArgumentException("Computer id must be positive");
        }
        ((ItemGlasses) stack.getItem()).bindToComputer(stack, computerId);
        return new BindResult(stack, TerminalId.get(stack), false);
    }

    /**
     * Clear this computer's binding from every glasses stack the player wears or carries. Other bindings are left
     * alone, and the terminal id survives on every stack.
     *
     * @return the number of glasses stacks that lost a binding
     */
    public static int unbind(EntityPlayerMP player, int computerId) {
        if (player == null || computerId <= 0) {
            return 0;
        }
        int cleared = 0;
        ItemStack worn = wornGlasses(player);
        if (isBoundTo(worn, computerId)) {
            ComputerBinding.clear(worn);
            cleared++;
        }
        if (player.inventory != null && player.inventory.mainInventory != null) {
            for (ItemStack stack : player.inventory.mainInventory) {
                if (isBoundTo(stack, computerId)) {
                    ComputerBinding.clear(stack);
                    cleared++;
                }
            }
        }
        return cleared;
    }

    /** @return whether the player wears or carries glasses bound to this computer id */
    public static boolean isBound(EntityPlayerMP player, int computerId) {
        return resolveBoundGlasses(player, computerId) != null;
    }

    /**
     * Resolve the deterministic glasses stack bound to a computer id: worn first, then the lowest main-inventory
     * slot. Returns {@code null} when no bound glasses with a terminal identity are available.
     */
    public static ItemStack resolveBoundGlasses(EntityPlayerMP player, int computerId) {
        if (player == null || computerId <= 0) {
            return null;
        }
        ItemStack worn = wornGlasses(player);
        if (isBoundTo(worn, computerId)) {
            return worn;
        }
        if (player.inventory != null && player.inventory.mainInventory != null) {
            for (ItemStack stack : player.inventory.mainInventory) {
                if (isBoundTo(stack, computerId)) {
                    return stack;
                }
            }
        }
        return null;
    }

    private static boolean isBoundTo(ItemStack stack, int computerId) {
        return stack != null && stack.getItem() instanceof ItemGlasses
            && ComputerBinding.getComputerId(stack) == computerId
            && TerminalId.get(stack) > 0L;
    }
}
