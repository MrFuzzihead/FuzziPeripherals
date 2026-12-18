package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputers;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;

/**
 * Glasses display host owned by an item-hosted neural computer.
 *
 * <p>
 * The host serves only while the neural interface is active and worn by its owner. Unlike a fixed computer, the
 * glasses alone can never keep a session alive: losing the worn neural host ends the session, clears surfaces,
 * resolution and client state, and unregisters the computer host. A non-owner wearing copied glasses bound to the
 * same computer id/terminal is rejected even if the terminal registry is otherwise valid.
 * </p>
 */
public final class NeuralComputerGlassesHost extends ComputerGlassesHost {

    public static final String LINK_CHANGED_EVENT = "neural_link_changed";

    private boolean linkKnown;
    private boolean linkBound;
    private long linkTerminalId;
    private boolean neuralLost;

    public NeuralComputerGlassesHost(int computerId) {
        super(computerId);
    }

    /**
     * Mark this host permanently dead after its neural host is removed. A queued activation from the old computer API
     * must not resurrect the host over a replacement neural computer with the same computer id.
     */
    public synchronized void onNeuralHostLost() {
        neuralLost = true;
        linkKnown = false;
        linkBound = false;
        linkTerminalId = 0L;
        deactivateNow();
    }

    public boolean hasLostNeuralHost() {
        return neuralLost;
    }

    @Override
    synchronized void activateNow() {
        if (neuralLost || !NeuralComputers.isExpected(computerId)) {
            return;
        }
        super.activateNow();
    }

    @Override
    protected synchronized void refreshSession() {
        if (deactivated || neuralLost) {
            return;
        }
        EntityPlayerMP owner = NeuralHostManager.activeWornOwnerForComputer(computerId);
        if (owner == null) {
            linkKnown = false;
            linkBound = false;
            linkTerminalId = 0L;
            if (activeTerminalId > 0L || registered || !users.isEmpty()) {
                endSession();
            }
            setUsers(Collections.<EntityPlayerMP>emptyList());
            return;
        }

        boolean bound = GlassesBindingService.isBound(owner, computerId);
        ItemStack boundGlasses = bound ? GlassesBindingService.resolveBoundGlasses(owner, computerId) : null;
        long boundTerminal = boundGlasses == null ? 0L : TerminalId.get(boundGlasses);
        if (boundTerminal <= 0L) {
            bound = false;
        }
        updateLink(owner.getUniqueID(), bound, boundTerminal);

        ItemStack worn = GlassesSlots.worn(owner);
        long wornTerminal = worn != null && ComputerBinding.getComputerId(worn) == computerId ? TerminalId.get(worn)
            : 0L;
        if (wornTerminal <= 0L) {
            if (activeTerminalId > 0L && (!bound || boundTerminal != activeTerminalId)) {
                // The owner rebound or cleared the glasses; do not leave the old terminal/surface state behind.
                endSession();
            } else if (registered) {
                // The binding is still ours, but no glasses are worn. Keep the server surface while the terminal is
                // not claimed, matching fixed/pocket host detach semantics; the next attach resynchronizes state.
                GlassesHostRegistry.unregister(this);
                registered = false;
            }
            setUsers(Collections.<EntityPlayerMP>emptyList());
            return;
        }

        DisplayHost existingOwner = GlassesHostRegistry.get(wornTerminal);
        if (existingOwner != null && existingOwner != this) {
            // A copied terminal must not be stolen; stop serving rather than fight the current host.
            if (activeTerminalId > 0L || registered) {
                endSession();
            }
            setUsers(Collections.<EntityPlayerMP>emptyList());
            return;
        }

        if (wornTerminal != activeTerminalId) {
            if (activeTerminalId > 0L) {
                endSession();
            }
            startSession(wornTerminal);
        } else if (!registered) {
            ComputerGlassesHost current = ComputerGlassesHosts.get(computerId);
            if (current != null && current != this) {
                endSession();
                setUsers(Collections.<EntityPlayerMP>emptyList());
                return;
            }
            if (current == null) {
                ComputerGlassesHosts.register(this);
            }
            GlassesHostRegistry.register(this);
            registered = true;
        } else if (GlassesHostRegistry.get(activeTerminalId) != this) {
            // Another host took over the terminal (for example a copied pair bound to a second computer).
            endSession();
            setUsers(Collections.<EntityPlayerMP>emptyList());
            return;
        }

        if (registered && activeTerminalId == wornTerminal) {
            setUsers(Collections.singletonList(owner));
        } else {
            setUsers(Collections.<EntityPlayerMP>emptyList());
        }
    }

    @Override
    public boolean acceptsUser(EntityPlayerMP player) {
        if (deactivated || neuralLost || player == null || activeTerminalId <= 0L) {
            return false;
        }
        EntityPlayerMP owner = NeuralHostManager.activeWornOwnerForComputer(computerId);
        if (!samePlayer(owner, player)) {
            return false;
        }
        return super.acceptsUser(player);
    }

    private void updateLink(UUID ownerUuid, boolean bound, long terminalId) {
        if (!linkKnown) {
            linkKnown = true;
            linkBound = bound;
            linkTerminalId = bound ? terminalId : 0L;
            return;
        }
        boolean changed = linkBound != bound || (bound && linkTerminalId != terminalId);
        if (!changed) {
            return;
        }
        boolean lostTerminal = linkBound && (!bound || linkTerminalId != terminalId);
        long previousTerminal = linkTerminalId;
        linkBound = bound;
        linkTerminalId = bound ? terminalId : 0L;
        if (lostTerminal) {
            NeuralHostManager.auditLink(
                "glasses-unbind",
                ownerUuid,
                "computer=" + computerId + " terminal=" + TerminalId.format(previousTerminal));
        }
        Object terminal = bound ? TerminalId.format(terminalId) : null;
        queueInput(LINK_CHANGED_EVENT, new Object[] { Boolean.valueOf(bound), terminal, Integer.valueOf(computerId) });
    }

    private static boolean samePlayer(EntityPlayerMP left, EntityPlayerMP right) {
        if (left == null || right == null) {
            return false;
        }
        if (left == right) {
            return true;
        }
        UUID leftId = left.getUniqueID();
        UUID rightId = right.getUniqueID();
        return leftId != null && leftId.equals(rightId);
    }
}
