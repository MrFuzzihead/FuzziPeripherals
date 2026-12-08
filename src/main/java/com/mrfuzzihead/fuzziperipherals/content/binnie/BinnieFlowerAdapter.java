package com.mrfuzzihead.fuzziperipherals.content.binnie;

import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import binnie.botany.api.EnumAcidity;
import binnie.botany.api.EnumMoisture;
import binnie.botany.api.EnumSoilType;
import binnie.botany.flower.TileEntityFlower;
import binnie.botany.gardening.Gardening;

/** Read-only Binnie flower and soil state. */
@Asynchronous
@PeripheralTypeId("binnie_flower")
@FeatureGroup("fuzziperipherals-binnie")
public final class BinnieFlowerAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityFlower.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_binnie_flower";
    }

    @ScriptCallable(
        name = "getFlower",
        description = "Flower individual table, or nil.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getFlower(TileEntityFlower tile) {
        return tile.getFlower() == null ? null : BinnieFlowerUtils.describe(tile.getFlower(), tile);
    }

    @ScriptCallable(name = "getAge", description = "Current flower age.", returnTypes = { ReturnType.NUMBER })
    public int getAge(TileEntityFlower tile) {
        return tile.getAge();
    }

    @ScriptCallable(name = "getMaxAge", description = "Maximum flower age.", returnTypes = { ReturnType.NUMBER })
    public int getMaxAge(TileEntityFlower tile) {
        return tile.getFlower() == null ? 0
            : tile.getFlower()
                .getMaxAge();
    }

    @ScriptCallable(
        name = "isWilted",
        description = "Whether the flower is wilted.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isWilted(TileEntityFlower tile) {
        return tile.isWilted();
    }

    @ScriptCallable(
        name = "isFlowered",
        description = "Whether the flower has flowered.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isFlowered(TileEntityFlower tile) {
        return tile.isFlowered();
    }

    @ScriptCallable(
        name = "isPollinated",
        description = "Whether the flower is pollinated.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPollinated(TileEntityFlower tile) {
        return tile.isPollinated();
    }

    @ScriptCallable(
        name = "isBreeding",
        description = "Whether the flower is breeding.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isBreeding(TileEntityFlower tile) {
        return tile.isBreeding();
    }

    @ScriptCallable(
        name = "getPrimaryColor",
        description = "Primary flower colour.",
        returnTypes = { ReturnType.NUMBER })
    public int getPrimaryColor(TileEntityFlower tile) {
        return tile.getFlower() == null ? 0 : tile.getPrimaryColor();
    }

    @ScriptCallable(
        name = "getSecondaryColor",
        description = "Secondary flower colour.",
        returnTypes = { ReturnType.NUMBER })
    public int getSecondaryColor(TileEntityFlower tile) {
        return tile.getFlower() == null ? 0 : tile.getSecondaryColor();
    }

    @ScriptCallable(name = "getStemColor", description = "Flower stem colour.", returnTypes = { ReturnType.NUMBER })
    public int getStemColor(TileEntityFlower tile) {
        return tile.getFlower() == null ? 0 : tile.getStemColour();
    }

    @ScriptCallable(
        name = "getSoilPH",
        description = "Soil acidity under the flower.",
        returnTypes = { ReturnType.STRING })
    public String getSoilPH(TileEntityFlower tile) {
        if (tile.getWorld() == null) {
            return "";
        }
        EnumAcidity acidity = Gardening.getNaturalPH(tile.getWorld(), tile.xCoord, tile.yCoord - 1, tile.zCoord);
        return acidity == null ? "" : acidity.name();
    }

    @ScriptCallable(
        name = "getSoilMoisture",
        description = "Soil moisture under the flower.",
        returnTypes = { ReturnType.STRING })
    public String getSoilMoisture(TileEntityFlower tile) {
        if (tile.getWorld() == null) {
            return "";
        }
        EnumMoisture moisture = Gardening
            .getNaturalMoisture(tile.getWorld(), tile.xCoord, tile.yCoord - 1, tile.zCoord);
        return moisture == null ? "" : moisture.name();
    }

    @ScriptCallable(
        name = "getSoilType",
        description = "Soil type under the flower.",
        returnTypes = { ReturnType.STRING })
    public String getSoilType(TileEntityFlower tile) {
        if (tile.getWorld() == null) {
            return "";
        }
        EnumSoilType type = Gardening.getSoilType(tile.getWorld(), tile.xCoord, tile.yCoord - 1, tile.zCoord);
        return type == null ? "" : type.name();
    }
}
