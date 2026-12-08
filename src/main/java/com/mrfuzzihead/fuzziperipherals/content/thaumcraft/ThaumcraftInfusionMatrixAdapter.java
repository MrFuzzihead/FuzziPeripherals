package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileInfusionMatrix;

/** Read-only infusion-matrix activity, symmetry and instability. */
@Asynchronous
@PeripheralTypeId("thaumcraft_infusion_matrix")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftInfusionMatrixAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileInfusionMatrix.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_infusion_matrix";
    }

    @ScriptCallable(
        name = "isActive",
        description = "Whether the infusion matrix is active.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isActive(TileInfusionMatrix matrix) {
        return matrix.active;
    }

    @ScriptCallable(
        name = "isCrafting",
        description = "Whether an infusion is currently crafting.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isCrafting(TileInfusionMatrix matrix) {
        return matrix.crafting;
    }

    @ScriptCallable(name = "getSymmetry", description = "Current symmetry value.", returnTypes = { ReturnType.NUMBER })
    public int getSymmetry(TileInfusionMatrix matrix) {
        return matrix.symmetry;
    }

    @ScriptCallable(name = "getInstability", description = "Current instability.", returnTypes = { ReturnType.NUMBER })
    public int getInstability(TileInfusionMatrix matrix) {
        return matrix.instability;
    }

    @ScriptCallable(name = "getStartUp", description = "Current startup progress.", returnTypes = { ReturnType.NUMBER })
    public float getStartUp(TileInfusionMatrix matrix) {
        return matrix.startUp;
    }

    @ScriptCallable(
        name = "isValidLocation",
        description = "Whether the matrix structure is valid.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isValidLocation(TileInfusionMatrix matrix) {
        return matrix.validLocation();
    }
}
