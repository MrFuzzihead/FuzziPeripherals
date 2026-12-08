package com.mrfuzzihead.fuzziperipherals.content.ic2;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.api.crops.CropCard;
import ic2.api.crops.ICropTile;

/** Crop-card statistics for an IC2 crop tile. */
@Asynchronous
@PeripheralTypeId("crop")
@FeatureGroup("fuzziperipherals-ic2")
public final class IC2CropAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return ICropTile.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_ic2_crop";
    }

    @ScriptCallable(
        name = "getID",
        description = "Crop card name, matching the OpenPeripheral contract; empty for an empty crop.",
        returnTypes = { ReturnType.STRING })
    public String getID(ICropTile crop) {
        return getName(crop);
    }

    @ScriptCallable(name = "getNumericID", description = "Numeric crop id.", returnTypes = { ReturnType.NUMBER })
    public int getNumericID(ICropTile crop) {
        return crop.getID();
    }

    @ScriptCallable(name = "getSize", description = "Current crop size.", returnTypes = { ReturnType.NUMBER })
    public int getSize(ICropTile crop) {
        return crop.getSize();
    }

    @ScriptCallable(name = "getGrowth", description = "Crop growth stat.", returnTypes = { ReturnType.NUMBER })
    public int getGrowth(ICropTile crop) {
        return crop.getGrowth();
    }

    @ScriptCallable(name = "getGain", description = "Crop gain stat.", returnTypes = { ReturnType.NUMBER })
    public int getGain(ICropTile crop) {
        return crop.getGain();
    }

    @ScriptCallable(name = "getResistance", description = "Crop resistance stat.", returnTypes = { ReturnType.NUMBER })
    public int getResistance(ICropTile crop) {
        return crop.getResistance();
    }

    @ScriptCallable(name = "getScanLevel", description = "Crop scan level.", returnTypes = { ReturnType.NUMBER })
    public int getScanLevel(ICropTile crop) {
        return crop.getScanLevel();
    }

    @ScriptCallable(
        name = "getNutrientStorage",
        description = "Stored crop nutrients.",
        returnTypes = { ReturnType.NUMBER })
    public int getNutrientStorage(ICropTile crop) {
        return crop.getNutrientStorage();
    }

    @ScriptCallable(
        name = "getHydrationStorage",
        description = "Stored crop hydration.",
        returnTypes = { ReturnType.NUMBER })
    public int getHydrationStorage(ICropTile crop) {
        return crop.getHydrationStorage();
    }

    @ScriptCallable(name = "getWeedExStorage", description = "Stored weed-ex.", returnTypes = { ReturnType.NUMBER })
    public int getWeedExStorage(ICropTile crop) {
        return crop.getWeedExStorage();
    }

    @ScriptCallable(name = "getHumidity", description = "Local humidity.", returnTypes = { ReturnType.NUMBER })
    public int getHumidity(ICropTile crop) {
        return crop.getHumidity();
    }

    @ScriptCallable(name = "getNutrients", description = "Local nutrient level.", returnTypes = { ReturnType.NUMBER })
    public int getNutrients(ICropTile crop) {
        return crop.getNutrients();
    }

    @ScriptCallable(name = "getAirQuality", description = "Local air quality.", returnTypes = { ReturnType.NUMBER })
    public int getAirQuality(ICropTile crop) {
        return crop.getAirQuality();
    }

    @ScriptCallable(
        name = "getLightLevel",
        description = "Light level at the crop.",
        returnTypes = { ReturnType.NUMBER })
    public int getLightLevel(ICropTile crop) {
        return crop.getLightLevel();
    }

    @ScriptCallable(
        name = "getName",
        description = "Crop card name, or an empty string for an empty crop.",
        returnTypes = { ReturnType.STRING })
    public String getName(ICropTile crop) {
        CropCard card = crop.getCrop();
        return card == null ? "" : card.name();
    }

    @ScriptCallable(name = "getTier", description = "Crop card tier.", returnTypes = { ReturnType.NUMBER })
    public int getTier(ICropTile crop) {
        CropCard card = crop.getCrop();
        return card == null ? 0 : card.tier();
    }

    @ScriptCallable(name = "getMaxSize", description = "Crop card maximum size.", returnTypes = { ReturnType.NUMBER })
    public int getMaxSize(ICropTile crop) {
        CropCard card = crop.getCrop();
        return card == null ? 0 : card.maxSize();
    }

    @ScriptCallable(name = "isWeed", description = "Whether the crop is a weed.", returnTypes = { ReturnType.BOOLEAN })
    public boolean isWeed(ICropTile crop) {
        CropCard card = crop.getCrop();
        return card != null && card.isWeed(crop);
    }

    @ScriptCallable(
        name = "canGrow",
        description = "Whether the crop can grow now.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canGrow(ICropTile crop) {
        CropCard card = crop.getCrop();
        return card != null && card.canGrow(crop);
    }

    @ScriptCallable(
        name = "canBeHarvested",
        description = "Whether the crop is ready to harvest.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canBeHarvested(ICropTile crop) {
        CropCard card = crop.getCrop();
        return card != null && card.canBeHarvested(crop);
    }

    @ScriptCallable(
        name = "harvest",
        description = "Harvest the crop, using IC2's automated-harvest path.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean harvest(ICropTile crop) {
        return crop.harvest(true);
    }

    @ScriptCallable(name = "pick", description = "Pick the crop.", returnTypes = { ReturnType.BOOLEAN })
    public boolean pick(ICropTile crop) {
        return crop.pick(true);
    }

    @ScriptCallable(name = "reset", description = "Reset the crop tile.", returnTypes = { ReturnType.BOOLEAN })
    public boolean reset(ICropTile crop) {
        crop.reset();
        return true;
    }
}
