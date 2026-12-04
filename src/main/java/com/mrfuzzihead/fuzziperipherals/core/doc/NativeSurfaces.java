package com.mrfuzzihead.fuzziperipherals.core.doc;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The ComputerCraft-owned method surfaces that FuzziPeripherals extends. The generated reference prints these
 * alongside the add-on methods so a page never suggests that, for example, {@code size} belongs to this mod.
 */
public final class NativeSurfaces {

    public static final NativeSurface INVENTORY = new NativeSurface(
        "inventory",
        "ComputerCraft native",
        "Any inventory ComputerCraft resolves, including chests, furnaces and modded machines.",
        Arrays.asList(
            new NativeMethod("size()", "number", "Number of slots in the inventory."),
            new NativeMethod("list()", "table", "Map of 1-based slot numbers to basic item details."),
            new NativeMethod("getItemDetail(slot)", "table or nil", "Full item detail for a 1-based slot."),
            new NativeMethod("getItemLimit(slot)", "number", "Maximum stack size accepted by a 1-based slot."),
            new NativeMethod(
                "pushItems(toName, fromSlot?, toSlot?, amount?)",
                "number",
                "Push items into another attached inventory peripheral."),
            new NativeMethod(
                "pullItems(fromName, fromSlot?, toSlot?, amount?)",
                "number",
                "Pull items from another attached inventory peripheral.")));

    public static final NativeSurface FLUID_STORAGE = new NativeSurface(
        "fluid_storage",
        "ComputerCraft native",
        "Any fluid handler ComputerCraft resolves.",
        Arrays.asList(
            new NativeMethod("tanks()", "table", "Tank metadata: fluid name, amount and capacity."),
            new NativeMethod(
                "pushFluid(toName, fluid, amount?)",
                "number",
                "Push fluid into another attached fluid peripheral."),
            new NativeMethod(
                "pullFluid(fromName, fluid, amount?)",
                "number",
                "Pull fluid from another attached fluid peripheral.")));

    public static final NativeSurface ENERGY_STORAGE = new NativeSurface(
        "energy_storage",
        "ComputerCraft native (CoFH RF only)",
        "RF energy handlers ComputerCraft resolves natively. IC2 EU tiles are supplied by the add-on adapter.",
        Arrays.asList(
            new NativeMethod("getEnergy()", "number", "Energy currently stored, in RF."),
            new NativeMethod("getEnergyCapacity()", "number", "Maximum energy the block can store, in RF.")));

    private static final List<NativeSurface> ALL = Collections
        .unmodifiableList(Arrays.asList(INVENTORY, FLUID_STORAGE, ENERGY_STORAGE));

    private NativeSurfaces() {}

    public static List<NativeSurface> all() {
        return ALL;
    }

    /** The native method names for a type, used by tests and generated pages. */
    public static String[] methodNames(String type) {
        for (NativeSurface surface : ALL) {
            if (surface.getType()
                .equals(type)) {
                String[] result = new String[surface.getMethods()
                    .size()];
                for (int i = 0; i < result.length; i++) {
                    String signature = surface.getMethods()
                        .get(i)
                        .getSignature();
                    result[i] = signature.substring(0, signature.indexOf('('));
                }
                return result;
            }
        }
        return new String[0];
    }
}
