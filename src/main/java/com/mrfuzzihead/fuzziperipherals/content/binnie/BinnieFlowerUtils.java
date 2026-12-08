package com.mrfuzzihead.fuzziperipherals.content.binnie;

import java.util.LinkedHashMap;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryIndividualUtils;

import binnie.botany.api.IFlower;
import binnie.botany.api.IFlowerColor;
import binnie.botany.api.IFlowerGenome;
import binnie.botany.api.IFlowerType;
import binnie.botany.flower.TileEntityFlower;
import forestry.api.genetics.IAlleleSpecies;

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
        IFlowerGenome genome = flower.getGenome();
        if (genome != null) {
            result.put("flowerGenome", describeGenome(genome));
        }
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

    private static Map<Object, Object> describeGenome(IFlowerGenome genome) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("primary", species(genome.getPrimary()));
        result.put("secondary", species(genome.getSecondary()));
        result.put("primaryColor", color(genome.getPrimaryColor()));
        result.put("secondaryColor", color(genome.getSecondaryColor()));
        result.put("stemColor", color(genome.getStemColor()));
        result.put("fertility", genome.getFertility());
        result.put("lifespan", genome.getLifespan());
        IFlowerType type = genome.getType();
        if (type != null) {
            result.put("flowerType", type.ordinal());
            result.put("flowerTypeID", type.getID());
            result.put("sections", type.getSections());
        }
        result.put(
            "temperatureTolerance",
            genome.getToleranceTemperature() == null ? ""
                : genome.getToleranceTemperature()
                    .name());
        result.put(
            "moistureTolerance",
            genome.getToleranceMoisture() == null ? ""
                : genome.getToleranceMoisture()
                    .name());
        result.put(
            "pHTolerance",
            genome.getTolerancePH() == null ? ""
                : genome.getTolerancePH()
                    .name());
        result.put("ageChance", genome.getAgeChance());
        result.put("sappiness", genome.getSappiness());
        return result;
    }

    private static Map<Object, Object> species(IAlleleSpecies species) {
        Map<Object, Object> result = new LinkedHashMap<>();
        if (species == null) {
            return result;
        }
        result.put("uid", species.getUID());
        result.put("name", species.getName());
        result.put("binomial", species.getBinomial());
        result.put("authority", species.getAuthority());
        return result;
    }

    private static Map<Object, Object> color(IFlowerColor color) {
        Map<Object, Object> result = new LinkedHashMap<>();
        if (color == null) {
            return result;
        }
        result.put("id", color.getID());
        result.put("name", color.getName());
        result.put("color", color.getColor(false));
        return result;
    }
}
