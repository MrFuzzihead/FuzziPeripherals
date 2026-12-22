package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Non-player entity neural host backed by the custom persisted mob slot. */
public final class MobNeuralHost implements NeuralHost {

    private final UUID ownerUuid;
    private final String ownerName;
    private final UUID hostId;
    private final int computerId;
    private final UUID entityUuid;
    private final Entity entity;
    private final ItemStack stack;
    private NeuralComputer computer;
    private volatile boolean active = true;

    MobNeuralHost(UUID ownerUuid, String ownerName, UUID hostId, int computerId, Entity entity, ItemStack stack) {
        if (ownerUuid == null || hostId == null || entity == null || stack == null) {
            throw new IllegalArgumentException("Mob neural host identity, entity and stack are required");
        }
        if (computerId <= 0) {
            throw new IllegalArgumentException("Neural computer id must be positive");
        }
        this.ownerUuid = ownerUuid;
        this.ownerName = ownerName == null ? null : ownerName.trim();
        this.hostId = hostId;
        this.computerId = computerId;
        this.entityUuid = entity.getUniqueID();
        this.entity = entity;
        this.stack = stack;
    }

    void attachComputer(NeuralComputer computer) {
        this.computer = computer;
    }

    void markInactive() {
        this.active = false;
    }

    public boolean isActive() {
        return active && computer != null && entity != null && !entity.isDead;
    }

    public NeuralComputer getComputer() {
        return computer;
    }

    public Entity getEntity() {
        return active ? entity : null;
    }

    public UUID getEntityUuid() {
        return entityUuid;
    }

    public UUID getHostUuid() {
        return hostId;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    ItemStack getLiveStack() {
        return stack;
    }

    void persistStack() {
        MobNeuralSlot.save(entity, stack);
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
        NeuralHostManager.persistMobLabel(this, normalized);
        return normalized;
    }

    @Override
    public boolean isWorn() {
        return NeuralHostManager.isMobHostActive(this);
    }

    @Override
    public boolean isBoundToGlasses() {
        return false;
    }

    @Override
    public String getBoundGlassesTerminal() {
        return null;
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
        capabilities.put("host", "mob");
        capabilities.put("computer", true);
        capabilities.put("glasses", false);
        capabilities.put("modules", true);
        return capabilities;
    }
}
