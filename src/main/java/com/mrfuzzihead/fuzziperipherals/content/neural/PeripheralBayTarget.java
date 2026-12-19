package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Player-host Neural Peripheral Bay target. Owns bounded detached-safe peripheral hardware handles loaded from the
 * installed Peripheral Bay item stack's own NBT, exposes list/wrap, deduplicates attaches per computer and invalidates
 * every wrapper/hardware handle on removal, unwear, config disable and host lifecycle cleanup.
 */
public final class PeripheralBayTarget implements NeuralModuleLifecycle, NeuralModuleTicker {

    private NeuralModuleContext context;
    private final List<PeripheralBayHardware> slots = new ArrayList<>();
    private final List<ItemStack> structureDisplays = new ArrayList<>();
    private boolean activated;

    PeripheralBayTarget(NeuralModuleContext context) {
        this.context = context;
    }

    @Override
    public synchronized void onActivate(NeuralModuleContext activationContext) {
        this.context = activationContext;
        this.activated = activationContext != null && activationContext.isActive();
        invalidateHardware();
        structureDisplays.clear();
        if (activated) {
            loadHardware(activationContext.getModuleStack());
        }
    }

    @Override
    public synchronized void onInvalidate(NeuralModuleContext invalidationContext,
        NeuralModuleInvalidationReason reason) {
        try {
            persistTiles();
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Peripheral bay tile persistence failed during {} cleanup", reason, e);
        }
        invalidateHardware();
        structureDisplays.clear();
        activated = false;
        context = null;
    }

    @Override
    public synchronized void onServerTick(NeuralModuleContext tickContext) {
        if (!activated || context == null || !context.isActive()) {
            return;
        }
        if (tickContext != null && tickContext != context) {
            return;
        }
        World world = context.getWorld();
        if (world == null || world.isRemote) {
            return;
        }
        try {
            refreshIfChanged();
            for (PeripheralBayHardware hardware : slots) {
                if (hardware != null && hardware.isValid()) {
                    hardware.update();
                }
            }
            persistTiles();
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.error("Peripheral bay tick failed", e);
        }
    }

    public synchronized int getHardwareCount() {
        int count = 0;
        for (PeripheralBayHardware hardware : slots) {
            if (hardware != null && hardware.isValid()) {
                count++;
            }
        }
        return count;
    }

    public synchronized List<Map<Object, Object>> list() throws LuaException {
        requireActive();
        refreshIfChanged();
        List<Map<Object, Object>> result = new ArrayList<>();
        int index = 1;
        for (PeripheralBayHardware hardware : slots) {
            if (hardware == null || !hardware.isValid()) {
                continue;
            }
            Map<Object, Object> entry = new LinkedHashMap<>();
            entry.put("index", index++);
            entry.put("type", hardware.getType());
            entry.put(
                "name",
                hardware.getDisplay()
                    .getDisplayName());
            result.add(entry);
        }
        return result;
    }

    public synchronized Object wrap(Object selector, IComputerAccess computer) throws LuaException {
        requireActive();
        refreshIfChanged();
        PeripheralBayHardware hardware = select(selector);
        if (hardware == null) {
            throw new LuaException("No such peripheral module: " + selector);
        }
        return new PeripheralBayObject(this, hardware, computer);
    }

    /** Revalidates the live bay item payload before a previously returned wrapper forwards any method call. */
    synchronized boolean isWrapperValid(PeripheralBayHardware hardware) {
        if (hardware == null || !hardware.isValid()) {
            return false;
        }
        if (!activated || context == null || !context.isActive()) {
            return false;
        }
        try {
            refreshIfChanged();
        } catch (RuntimeException e) {
            return false;
        }
        return hardware.isValid() && slots.contains(hardware);
    }

    private PeripheralBayHardware select(Object selector) throws LuaException {
        List<PeripheralBayHardware> active = activeHardware();
        if (selector instanceof Number) {
            double raw = ((Number) selector).doubleValue();
            if (Double.isNaN(raw) || Double.isInfinite(raw) || raw != Math.rint(raw)) {
                throw new LuaException("Module index must be a whole number: " + selector);
            }
            int index = ((Number) selector).intValue();
            if (index < 1 || index > active.size()) {
                throw new LuaException("Module index out of range: " + index);
            }
            return active.get(index - 1);
        }
        if (selector instanceof String) {
            String type = (String) selector;
            for (PeripheralBayHardware hardware : active) {
                if (hardware.getType()
                    .equalsIgnoreCase(type)) {
                    return hardware;
                }
            }
            return null;
        }
        throw new LuaException("Module selector must be a 1-based index or a type name");
    }

    private List<PeripheralBayHardware> activeHardware() {
        List<PeripheralBayHardware> result = new ArrayList<>();
        for (PeripheralBayHardware hardware : slots) {
            if (hardware != null && hardware.isValid()) {
                result.add(hardware);
            }
        }
        return result;
    }

    private void requireActive() throws LuaException {
        if (!activated || context == null || !context.isActive()) {
            throw new LuaException("Peripheral Bay module is no longer active");
        }
        if (!Config.coreEnabled || !Config.adaptersEnabled || !Config.neuralEnabled) {
            throw new LuaException("Peripheral Bay module is disabled in server configuration");
        }
        if (!NeuralModuleItems.matchesModule(context.getModuleStack(), PeripheralBayModuleDefinition.ID)) {
            throw new LuaException("Peripheral Bay module item is missing or invalid");
        }
    }

    private void refreshIfChanged() {
        if (!activated || context == null || !context.isActive()) {
            return;
        }
        ItemStack bayStack = context.getModuleStack();
        if (!NeuralModuleItems.matchesModule(bayStack, PeripheralBayModuleDefinition.ID)) {
            invalidateHardware();
            structureDisplays.clear();
            return;
        }
        List<ItemStack> current = structureSnapshot(bayStack);
        if (sameStructure(structureDisplays, current)) {
            return;
        }
        // Structure edits already preserve untouched entries' tile NBT in storage; do not write old tile data
        // back by position before reloading because identical hardware items can have shifted indices.
        invalidateHardware();
        structureDisplays.clear();
        loadHardware(context.getModuleStack());
    }

    private void loadHardware(ItemStack bayStack) {
        slots.clear();
        structureDisplays.clear();
        if (!NeuralModuleItems.matchesModule(bayStack, PeripheralBayModuleDefinition.ID)) {
            return;
        }
        World world = context == null ? null : context.getWorld();
        List<PeripheralBayStorage.Entry> entries = PeripheralBayStorage.readEntries(bayStack);
        for (PeripheralBayStorage.Entry entry : entries) {
            ItemStack itemStack = entry.getItemStack();
            structureDisplays.add(itemStack == null ? null : itemStack.copy());
            slots.add(PeripheralBayHardware.create(itemStack, entry.getTileNbt(), world));
        }
    }

    private List<ItemStack> structureSnapshot(ItemStack bayStack) {
        List<ItemStack> result = new ArrayList<>();
        if (!NeuralModuleItems.matchesModule(bayStack, PeripheralBayModuleDefinition.ID)) {
            return result;
        }
        for (PeripheralBayStorage.Entry entry : PeripheralBayStorage.readEntries(bayStack)) {
            ItemStack itemStack = entry.getItemStack();
            result.add(itemStack == null ? null : itemStack.copy());
        }
        return result;
    }

    private static boolean sameStructure(List<ItemStack> first, List<ItemStack> second) {
        if (first.size() != second.size()) {
            return false;
        }
        for (int i = 0; i < first.size(); i++) {
            ItemStack a = first.get(i);
            ItemStack b = second.get(i);
            if (a == null || b == null) {
                if (a != b) {
                    return false;
                }
                continue;
            }
            if (a.getItem() != b.getItem() || a.getItemDamage() != b.getItemDamage()
                || !ItemStack.areItemStackTagsEqual(a, b)) {
                return false;
            }
        }
        return true;
    }

    /** Saves active hardware tile NBT back into the installed bay item stack without touching unrelated modules. */
    private void persistTiles() {
        if (context == null || !context.isActive()) {
            return;
        }
        ItemStack bayStack = context.getModuleStack();
        if (!NeuralModuleItems.matchesModule(bayStack, PeripheralBayModuleDefinition.ID)) {
            return;
        }
        if (!PeripheralBayStorage.isStructurallyValid(bayStack)) {
            return;
        }
        List<PeripheralBayStorage.Entry> entries = PeripheralBayStorage.readEntries(bayStack);
        boolean changed = false;
        int limit = Math.min(entries.size(), slots.size());
        for (int i = 0; i < limit; i++) {
            PeripheralBayHardware hardware = slots.get(i);
            if (hardware == null || !hardware.isValid()) {
                continue;
            }
            PeripheralBayStorage.Entry entry = entries.get(i);
            if (!hardware.matchesDisplay(entry.getItemStack())) {
                continue;
            }
            NBTTagCompound tileTag = hardware.writeTileNbt();
            if (tileTag == null) {
                continue;
            }
            NBTTagCompound previous = entry.getTileNbt();
            if (previous == null || !nbtEquals(previous, tileTag)) {
                entries.set(i, entry.withTile(tileTag));
                changed = true;
            }
        }
        if (!changed) {
            return;
        }
        ItemStack updated = bayStack.copy();
        if (PeripheralBayStorage.write(updated, entries)) {
            context.updateModuleStack(updated);
        }
    }

    private static boolean nbtEquals(NBTTagCompound first, NBTTagCompound second) {
        if (first == null) {
            return second == null;
        }
        if (second == null) {
            return false;
        }
        return first.toString()
            .equals(second.toString());
    }

    private void invalidateHardware() {
        for (PeripheralBayHardware hardware : slots) {
            if (hardware != null) {
                hardware.invalidate();
            }
        }
        slots.clear();
    }
}
