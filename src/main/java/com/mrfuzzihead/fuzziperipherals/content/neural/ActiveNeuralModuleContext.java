package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

/**
 * Active host-neutral module context implementation. It derives owner/time-sensitive references from the active
 * {@link NeuralHost}, stores no player reference, persists data only through the current item NBT and clears all
 * references synchronously on invalidation.
 */
final class ActiveNeuralModuleContext implements NeuralModuleContext {

    interface DataChangeListener {

        void onModuleDataChanged();
    }

    private final String moduleId;
    private NeuralHost host;
    private World world;
    private NeuralComputer computer;
    private ItemStack stack;
    private DataChangeListener dataChangeListener;
    private boolean active;

    ActiveNeuralModuleContext(NeuralHost host, World world, NeuralComputer computer, ItemStack stack, String moduleId,
        DataChangeListener dataChangeListener) {
        this.host = host;
        this.world = world;
        this.computer = computer;
        this.stack = stack;
        this.moduleId = moduleId;
        this.dataChangeListener = dataChangeListener;
        this.active = host != null && stack != null && moduleId != null;
    }

    @Override
    public synchronized NeuralHost getHost() {
        return active ? host : null;
    }

    @Override
    public String getModuleId() {
        return moduleId;
    }

    @Override
    public synchronized String getOwnerId() {
        return active && host != null ? host.getOwnerId() : null;
    }

    @Override
    public synchronized String getOwner() {
        return active && host != null ? host.getOwner() : null;
    }

    @Override
    public synchronized World getWorld() {
        return active ? world : null;
    }

    @Override
    public synchronized NeuralComputer getComputer() {
        return active ? computer : null;
    }

    @Override
    public synchronized boolean isActive() {
        return active;
    }

    @Override
    public synchronized int getMaxDataBytes() {
        return Config.neuralMaxModuleDataBytes;
    }

    @Override
    public synchronized ItemStack getModuleStack() {
        if (!active || stack == null) {
            return null;
        }
        ItemStack installed = NeuralModuleStorage.getStack(stack, moduleId);
        return installed == null ? null : installed.copy();
    }

    @Override
    public synchronized boolean updateModuleStack(ItemStack moduleStack) {
        if (!active || stack == null || moduleStack == null) {
            return false;
        }
        if (!NeuralModuleStorage.setStack(stack, moduleId, moduleStack)) {
            return false;
        }
        notifyChanged();
        return true;
    }

    @Override
    public synchronized NBTTagCompound getData() {
        if (!active || stack == null) {
            return null;
        }
        return NeuralModuleStorage.getData(stack, moduleId);
    }

    @Override
    public synchronized boolean setData(NBTTagCompound data) {
        if (!active || stack == null) {
            return false;
        }
        if (!NeuralModuleStorage.setData(stack, moduleId, data)) {
            return false;
        }
        notifyChanged();
        return true;
    }

    private void notifyChanged() {
        DataChangeListener listener = dataChangeListener;
        if (listener != null) {
            try {
                listener.onModuleDataChanged();
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.error("Neural module data dirty notification failed for {}", moduleId, e);
            }
        }
    }

    synchronized void updateItemStack(ItemStack currentStack) {
        if (active && currentStack != null) {
            this.stack = currentStack;
        }
    }

    synchronized void invalidate() {
        active = false;
        host = null;
        world = null;
        computer = null;
        stack = null;
        dataChangeListener = null;
    }
}
