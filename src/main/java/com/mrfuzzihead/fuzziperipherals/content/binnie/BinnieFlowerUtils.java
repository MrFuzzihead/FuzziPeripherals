package com.mrfuzzihead.fuzziperipherals.content.binnie;

import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryIndividualUtils;

import binnie.botany.api.IFlower;
import binnie.botany.flower.TileEntityFlower;

/** Describes Binnie flowers while reusing the Forestry individual base conversion. */
final class BinnieFlowerUtils {

    private BinnieFlowerUtils() {}

    static Map<Object, Object> describe(IFlower flower, TileEntityFlower tile) {
        Map<Object, Object> result = ForestryIndividualUtils.describe(flower);
        if (flower == null) {
            return result;
        }
        result.put("type", "flower");
        result.put("age", flower.getAge());
        result.put("maxAge", flower.getMaxAge());
        result.put("wilting", flower.isWilted());
        result.put("flowered", flower.hasFlowered());
        if (tile != null) {
            result.put("primaryColor", tile.getPrimaryColor());
            result.put("secondaryColor", tile.getSecondaryColor());
            result.put("stemColor", tile.getStemColour());
            result.put(
                "flowerType",
                tile.getType() == null ? ""
                    : tile.getType()
                        .ordinal());
            result.put("pollinated", tile.isPollinated());
            result.put("breeding", tile.isBreeding());
            result.put(
                "owner",
                tile.getOwner() == null ? ""
                    : String.valueOf(
                        tile.getOwner()
                            .getName()));
            result.put(
                "temperature",
                tile.getTemperature() == null ? ""
                    : tile.getTemperature()
                        .name());
            result.put(
                "humidity",
                tile.getHumidity() == null ? ""
                    : tile.getHumidity()
                        .name());
        }
        return result;
    }
}
