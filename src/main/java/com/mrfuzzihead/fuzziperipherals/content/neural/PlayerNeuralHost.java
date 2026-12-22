package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesBindingService;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Player-hosted NeuralHost implementation for v1. It owns the item identity/owner mapping and exposes the live
 * NeuralComputer through the shared NeuralHost contract; future mob hosts implement NeuralHost separately.
 */
public final class PlayerNeuralHost implements NeuralHost {

    private final UUID ownerUuid;
    private final String ownerName;
    private final UUID hostId;
    private final int computerId;
    private NeuralComputer computer;
    private volatile boolean active = true;

    PlayerNeuralHost(UUID ownerUuid, UUID hostId, int computerId, String ownerName) {
        if (ownerUuid == null || hostId == null) {
            throw new IllegalArgumentException("Neural owner and host identity are required");
        }
        if (computerId <= 0) {
            throw new IllegalArgumentException("Neural computer id must be positive");
        }
        this.ownerUuid = ownerUuid;
        this.ownerName = ownerName == null ? null : ownerName.trim();
        this.hostId = hostId;
        this.computerId = computerId;
    }

    void attachComputer(NeuralComputer computer) {
        this.computer = computer;
    }

    void markInactive() {
        this.active = false;
    }

    public boolean isActive() {
        return active && computer != null;
    }

    public NeuralComputer getComputer() {
        return computer;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public UUID getHostUuid() {
        return hostId;
    }

    @Override
    public int getComputerId() {
        return computerId;
    }

    @Override
    public String getHostId() {
        return hostId.toString();
    }

    @Override
    public String getOwner() {
        return ownerName == null || ownerName.isEmpty() ? ownerUuid.toString() : ownerName;
    }

    @Override
    public String getOwnerId() {
        return ownerUuid.toString();
    }

    @Override
    public String getLabel() {
        return computer == null ? null : computer.getLabel();
    }

    @Override
    public String setLabel(String label) {
        String normalized = NeuralNbt.normalizeLabel(label);
        if (computer != null) {
            computer.setLabel(normalized);
        }
        NeuralHostManager.persistLabel(this, normalized);
        return normalized;
    }

    @Override
    public boolean isWorn() {
        return NeuralHostManager.isHostWorn(this);
    }

    @Override
    public boolean isBoundToGlasses() {
        return resolveBoundGlasses() != null;
    }

    @Override
    public String getBoundGlassesTerminal() {
        ItemStack glasses = resolveBoundGlasses();
        if (glasses == null) {
            return null;
        }
        long terminalId = TerminalId.get(glasses);
        return terminalId > 0L ? TerminalId.format(terminalId) : null;
    }

    private ItemStack resolveBoundGlasses() {
        if (!isActive()) {
            return null;
        }
        EntityPlayerMP owner = NeuralHostManager.onlineOwner(ownerUuid);
        if (owner == null) {
            return null;
        }
        return GlassesBindingService.resolveBoundGlasses(owner, computerId);
    }

    @Override
    public List<String> listModules() {
        return NeuralHostManager.listModules(this);
    }

    @Override
    public boolean hasModule(String moduleId) {
        return NeuralHostManager.hasModule(this, moduleId);
    }

    @Override
    public ILuaObject getModule(String moduleId, IComputerAccess computer) {
        return NeuralHostManager.getModule(this, moduleId, computer);
    }

    @Override
    public Map<String, Object> getCapabilities() {
        Map<String, Object> capabilities = new LinkedHashMap<>();
        capabilities.put("host", "player");
        capabilities.put("computer", true);
        capabilities.put("glasses", true);
        capabilities.put("modules", true);
        return capabilities;
    }
}
