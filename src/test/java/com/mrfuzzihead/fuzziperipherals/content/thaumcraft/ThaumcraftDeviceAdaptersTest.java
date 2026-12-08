package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.tiles.TileAlchemyFurnace;
import thaumcraft.common.tiles.TileAlchemyFurnaceAdvanced;
import thaumcraft.common.tiles.TileArcaneFurnace;
import thaumcraft.common.tiles.TileArcaneLampFertility;
import thaumcraft.common.tiles.TileArcaneLampGrowth;
import thaumcraft.common.tiles.TileBellows;
import thaumcraft.common.tiles.TileCentrifuge;
import thaumcraft.common.tiles.TileCrucible;
import thaumcraft.common.tiles.TileEssentiaCrystalizer;
import thaumcraft.common.tiles.TileEssentiaReservoir;
import thaumcraft.common.tiles.TileFluxScrubber;
import thaumcraft.common.tiles.TileFocalManipulator;
import thaumcraft.common.tiles.TileInfusionMatrix;
import thaumcraft.common.tiles.TileInfusionPillar;
import thaumcraft.common.tiles.TileMirror;
import thaumcraft.common.tiles.TileMirrorEssentia;
import thaumcraft.common.tiles.TileNodeConverter;
import thaumcraft.common.tiles.TileNodeEnergized;
import thaumcraft.common.tiles.TileNodeStabilizer;
import thaumcraft.common.tiles.TileResearchTable;
import thaumcraft.common.tiles.TileThaumatorium;
import thaumcraft.common.tiles.TileTubeBuffer;
import thaumcraft.common.tiles.TileTubeFilter;
import thaumcraft.common.tiles.TileTubeValve;
import thaumcraft.common.tiles.TileVisRelay;
import thaumcraft.common.tiles.TileWandPedestal;
import thaumcraft.common.tiles.TileWarded;
import thaumcraft.common.tiles.TileWardingStone;

class ThaumcraftDeviceAdaptersTest {

    @Test
    void crucibleAdapterExposesHeatAndFluid() {
        TileCrucible crucible = mock(TileCrucible.class);
        crucible.heat = 180;
        when(crucible.getFluidHeight()).thenReturn(0.5F);

        ThaumcraftCrucibleAdapter adapter = new ThaumcraftCrucibleAdapter();
        assertEquals(180, adapter.getHeat(crucible));
        assertEquals(0.5F, adapter.getFluidHeight(crucible));
    }

    @Test
    void arcaneFurnaceProgressUsesCountdown() {
        TileArcaneFurnace furnace = mock(TileArcaneFurnace.class);
        furnace.furnaceCookTime = 25;
        furnace.furnaceMaxCookTime = 100;
        furnace.speedyTime = 5;

        ThaumcraftArcaneFurnaceAdapter adapter = new ThaumcraftArcaneFurnaceAdapter();
        assertEquals(25, adapter.getCookTime(furnace));
        assertEquals(100, adapter.getMaxCookTime(furnace));
        assertEquals(75, adapter.getProgress(furnace));
        assertEquals(5, adapter.getSpeedyTime(furnace));
        assertTrue(adapter.isCooking(furnace));
    }

    @Test
    void centrifugeAdapterExposesAspectsAndState() {
        TileCentrifuge centrifuge = mock(TileCentrifuge.class);
        centrifuge.aspectIn = Aspect.AIR;
        centrifuge.aspectOut = Aspect.FIRE;
        centrifuge.rotation = 45.0F;
        when(centrifuge.gettingPower()).thenReturn(true);

        ThaumcraftCentrifugeAdapter adapter = new ThaumcraftCentrifugeAdapter();
        assertEquals(Aspect.AIR.getTag(), adapter.getAspectIn(centrifuge));
        assertEquals(Aspect.FIRE.getTag(), adapter.getAspectOut(centrifuge));
        assertTrue(adapter.isProcessing(centrifuge));
        assertTrue(adapter.isPowered(centrifuge));
        assertEquals(45.0F, adapter.getRotation(centrifuge));
    }

    @Test
    void thaumatoriumAdapterExposesRecipeState() {
        TileThaumatorium thaumatorium = mock(TileThaumatorium.class);
        thaumatorium.currentCraft = 2;
        thaumatorium.maxRecipes = 8;
        thaumatorium.recipeHash = new java.util.ArrayList<>();
        thaumatorium.recipeHash.add(1);
        thaumatorium.currentSuction = Aspect.AIR;
        when(thaumatorium.getCurrentOutputRecipe()).thenReturn(null);

        ThaumcraftThaumatoriumAdapter adapter = new ThaumcraftThaumatoriumAdapter();
        assertEquals(2, adapter.getCurrentCraft(thaumatorium));
        assertEquals(1, adapter.getRecipeCount(thaumatorium));
        assertEquals(8, adapter.getMaxRecipes(thaumatorium));
        assertEquals(Aspect.AIR.getTag(), adapter.getCurrentSuction(thaumatorium));
        assertEquals(null, adapter.getInput(thaumatorium));
        assertEquals(null, adapter.getCurrentOutput(thaumatorium));
    }

    @Test
    void reservoirAndCrystalizerAdaptersExposeState() {
        TileEssentiaReservoir reservoir = mock(TileEssentiaReservoir.class);
        reservoir.maxAmount = 256;
        reservoir.essentia = new AspectList().add(Aspect.AIR, 4)
            .add(Aspect.FIRE, 6);
        reservoir.displayAspect = Aspect.FIRE;
        ThaumcraftEssentiaReservoirAdapter reservoirAdapter = new ThaumcraftEssentiaReservoirAdapter();
        assertEquals(256, reservoirAdapter.getMaxAmount(reservoir));
        assertEquals(10, reservoirAdapter.getStoredAmount(reservoir));
        assertEquals(Aspect.FIRE.getTag(), reservoirAdapter.getDisplayAspect(reservoir));

        TileEssentiaCrystalizer crystalizer = mock(TileEssentiaCrystalizer.class);
        crystalizer.aspect = Aspect.AIR;
        when(crystalizer.gettingPower()).thenReturn(true);
        ThaumcraftEssentiaCrystalizerAdapter crystalizerAdapter = new ThaumcraftEssentiaCrystalizerAdapter();
        assertEquals(Aspect.AIR.getTag(), crystalizerAdapter.getAspect(crystalizer));
        assertTrue(crystalizerAdapter.isPowered(crystalizer));
    }

    @Test
    void lampAndFluxAdaptersExposeCharges() {
        TileArcaneLampGrowth growth = mock(TileArcaneLampGrowth.class);
        growth.charges = 10;
        TileArcaneLampFertility fertility = mock(TileArcaneLampFertility.class);
        fertility.charges = 4;
        TileFluxScrubber scrubber = mock(TileFluxScrubber.class);
        scrubber.essentia = 3;
        scrubber.charges = 2;
        scrubber.power = 1;

        assertEquals(10, new ThaumcraftGrowthLampAdapter().getCharges(growth));
        assertEquals(4, new ThaumcraftFertilityLampAdapter().getCharges(fertility));
        assertEquals(3, new ThaumcraftFluxScrubberAdapter().getEssentia(scrubber));
        assertEquals(2, new ThaumcraftFluxScrubberAdapter().getCharges(scrubber));
        assertEquals(1, new ThaumcraftFluxScrubberAdapter().getPower(scrubber));
    }

    @Test
    void mirrorAdaptersExposeLinkState() {
        TileMirror mirror = mock(TileMirror.class);
        mirror.linked = true;
        mirror.linkX = 1;
        mirror.linkY = 2;
        mirror.linkZ = 3;
        mirror.linkDim = 0;
        mirror.instability = 4;
        when(mirror.isLinkValid()).thenReturn(true);
        ThaumcraftMirrorAdapter adapter = new ThaumcraftMirrorAdapter();
        assertTrue(adapter.isLinked(mirror));
        assertTrue(adapter.isLinkValid(mirror));
        assertEquals(1, adapter.getLinkX(mirror));
        assertEquals(2, adapter.getLinkY(mirror));
        assertEquals(3, adapter.getLinkZ(mirror));
        assertEquals(0, adapter.getLinkDim(mirror));
        assertEquals(4, adapter.getInstability(mirror));

        TileMirrorEssentia essentia = mock(TileMirrorEssentia.class);
        essentia.linked = true;
        essentia.linkX = 4;
        essentia.linkY = 5;
        essentia.linkZ = 6;
        essentia.linkDim = -1;
        when(essentia.isLinkValid()).thenReturn(false);
        ThaumcraftEssentiaMirrorAdapter essentiaAdapter = new ThaumcraftEssentiaMirrorAdapter();
        assertTrue(essentiaAdapter.isLinked(essentia));
        assertFalse(essentiaAdapter.isLinkValid(essentia));
        assertEquals(4, essentiaAdapter.getLinkX(essentia));
        assertEquals(5, essentiaAdapter.getLinkY(essentia));
        assertEquals(6, essentiaAdapter.getLinkZ(essentia));
        assertEquals(-1, essentiaAdapter.getLinkDim(essentia));
    }

    @Test
    void wardedAdapterExposesDisguiseAndOwner() {
        TileWarded warded = mock(TileWarded.class);
        warded.owner = 42;
        warded.blockMd = 3;
        warded.light = 7;
        warded.safeToRemove = true;
        ThaumcraftWardedAdapter adapter = new ThaumcraftWardedAdapter();
        assertEquals(42, adapter.getOwnerId(warded));
        assertEquals("", adapter.getDisguiseBlock(warded));
        assertEquals(3, adapter.getDisguiseMeta(warded));
        assertEquals(7, adapter.getLight(warded));
        assertTrue(adapter.isSafeToRemove(warded));
    }

    @Test
    void researchWandAndFocalAdaptersExposeState() {
        TileResearchTable table = mock(TileResearchTable.class);
        table.bonusAspects = new AspectList().add(Aspect.AIR, 2);
        assertEquals(
            1,
            new ThaumcraftResearchTableAdapter().getBonusAspects(table)
                .size());

        TileWandPedestal pedestal = mock(TileWandPedestal.class);
        pedestal.draining = true;
        pedestal.drainX = 1;
        pedestal.drainY = 2;
        pedestal.drainZ = 3;
        pedestal.drainColor = 4;
        ThaumcraftWandPedestalAdapter pedestalAdapter = new ThaumcraftWandPedestalAdapter();
        assertTrue(pedestalAdapter.isDraining(pedestal));
        assertEquals(1, pedestalAdapter.getDrainX(pedestal));
        assertEquals(2, pedestalAdapter.getDrainY(pedestal));
        assertEquals(3, pedestalAdapter.getDrainZ(pedestal));
        assertEquals(4, pedestalAdapter.getDrainColor(pedestal));

        TileFocalManipulator focal = mock(TileFocalManipulator.class);
        focal.aspects = new AspectList().add(Aspect.FIRE, 1);
        focal.size = 2;
        focal.upgrade = 3;
        focal.rank = 4;
        focal.reset = true;
        ThaumcraftFocalManipulatorAdapter focalAdapter = new ThaumcraftFocalManipulatorAdapter();
        assertEquals(
            1,
            focalAdapter.getAspects(focal)
                .size());
        assertEquals(2, focalAdapter.getSize(focal));
        assertEquals(3, focalAdapter.getUpgrade(focal));
        assertEquals(4, focalAdapter.getRank(focal));
        assertTrue(focalAdapter.isReset(focal));
    }

    @Test
    void tubeAdaptersExposeFilterBufferAndValveState() {
        TileTubeFilter filter = mock(TileTubeFilter.class);
        filter.aspectFilter = Aspect.AIR;
        ThaumcraftTubeFilterAdapter filterAdapter = new ThaumcraftTubeFilterAdapter();
        assertEquals(Aspect.AIR.getName(), filterAdapter.getAspectFilter(filter));
        assertEquals(Aspect.AIR.getTag(), filterAdapter.getAspectFilterTag(filter));

        TileTubeBuffer buffer = mock(TileTubeBuffer.class);
        buffer.aspects = new AspectList().add(Aspect.FIRE, 2)
            .add(Aspect.AIR, 3);
        ThaumcraftTubeBufferAdapter bufferAdapter = new ThaumcraftTubeBufferAdapter();
        assertEquals(buffer.MAXAMOUNT, bufferAdapter.getMaxAmount(buffer));
        assertEquals(5, bufferAdapter.getStoredAmount(buffer));

        TileTubeValve valve = mock(TileTubeValve.class);
        valve.allowFlow = true;
        when(valve.gettingPower()).thenReturn(false);
        ThaumcraftTubeValveAdapter valveAdapter = new ThaumcraftTubeValveAdapter();
        assertTrue(valveAdapter.isOpen(valve));
        assertFalse(valveAdapter.isPowered(valve));
    }

    @Test
    void visRelayAndNodeAdaptersExposeState() {
        TileVisRelay relay = mock(TileVisRelay.class);
        relay.color = 2;
        relay.orientation = 1;
        when(relay.getAttunement()).thenReturn((byte) 3);
        when(relay.getRange()).thenReturn(16);
        when(relay.isSource()).thenReturn(true);
        ThaumcraftVisRelayAdapter relayAdapter = new ThaumcraftVisRelayAdapter();
        assertEquals(3, relayAdapter.getAttunement(relay));
        assertEquals(16, relayAdapter.getRange(relay));
        assertTrue(relayAdapter.isSource(relay));
        assertEquals(2, relayAdapter.getColor(relay));
        assertEquals(1, relayAdapter.getOrientation(relay));

        TileNodeStabilizer stabilizer = mock(TileNodeStabilizer.class);
        stabilizer.lock = 4;
        stabilizer.count = 5;
        ThaumcraftNodeStabilizerAdapter stabilizerAdapter = new ThaumcraftNodeStabilizerAdapter();
        assertEquals(4, stabilizerAdapter.getLock(stabilizer));
        assertEquals(5, stabilizerAdapter.getCount(stabilizer));

        TileNodeConverter converter = mock(TileNodeConverter.class);
        converter.status = 2;
        converter.count = 6;
        ThaumcraftNodeConverterAdapter converterAdapter = new ThaumcraftNodeConverterAdapter();
        assertEquals(2, converterAdapter.getStatus(converter));
        assertEquals(6, converterAdapter.getCount(converter));

        TileNodeEnergized node = mock(TileNodeEnergized.class);
        when(node.getNodeType()).thenReturn(thaumcraft.api.nodes.NodeType.NORMAL);
        when(node.getNodeModifier()).thenReturn(null);
        when(node.getAuraBase()).thenReturn(new AspectList().add(Aspect.AIR, 1));
        when(node.getRange()).thenReturn(8);
        when(node.getAttunement()).thenReturn((byte) 1);
        ThaumcraftEnergizedNodeAdapter nodeAdapter = new ThaumcraftEnergizedNodeAdapter();
        assertEquals("NORMAL", nodeAdapter.getNodeType(node));
        assertEquals("NONE", nodeAdapter.getNodeModifier(node));
        assertEquals(
            1,
            nodeAdapter.getAuraBase(node)
                .size());
        assertEquals(8, nodeAdapter.getRange(node));
        assertEquals(1, nodeAdapter.getAttunement(node));
    }

    @Test
    void infusionAndWardingAdaptersExposeReadOnlyState() {
        TileInfusionMatrix matrix = mock(TileInfusionMatrix.class);
        matrix.active = true;
        matrix.crafting = true;
        matrix.symmetry = 4;
        matrix.instability = 2;
        matrix.startUp = 0.5F;
        when(matrix.validLocation()).thenReturn(true);
        ThaumcraftInfusionMatrixAdapter matrixAdapter = new ThaumcraftInfusionMatrixAdapter();
        assertTrue(matrixAdapter.isActive(matrix));
        assertTrue(matrixAdapter.isCrafting(matrix));
        assertEquals(4, matrixAdapter.getSymmetry(matrix));
        assertEquals(2, matrixAdapter.getInstability(matrix));
        assertEquals(0.5F, matrixAdapter.getStartUp(matrix));
        assertTrue(matrixAdapter.isValidLocation(matrix));

        TileInfusionPillar pillar = mock(TileInfusionPillar.class);
        pillar.orientation = 3;
        assertEquals(3, new ThaumcraftInfusionPillarAdapter().getOrientation(pillar));

        TileWardingStone stone = mock(TileWardingStone.class);
        when(stone.gettingPower()).thenReturn(true);
        assertTrue(new ThaumcraftWardingStoneAdapter().isPowered(stone));
    }

    @Test
    void bellowsAndAlchemyFurnacesExposeState() {
        TileBellows bellows = mock(TileBellows.class);
        bellows.inflation = 0.5F;
        bellows.orientation = 2;
        bellows.onVanillaFurnace = true;
        when(bellows.gettingPower()).thenReturn(true);
        ThaumcraftBellowsAdapter bellowsAdapter = new ThaumcraftBellowsAdapter();
        assertEquals(0.5F, bellowsAdapter.getInflation(bellows));
        assertEquals(2, bellowsAdapter.getOrientation(bellows));
        assertTrue(bellowsAdapter.isOnVanillaFurnace(bellows));
        assertTrue(bellowsAdapter.isPowered(bellows));

        TileAlchemyFurnace furnace = mock(TileAlchemyFurnace.class);
        furnace.aspects = new AspectList().add(Aspect.AIR, 1);
        furnace.vis = 2;
        furnace.smeltTime = 3;
        when(furnace.getCookProgressScaled(100)).thenReturn(40);
        when(furnace.getBurnTimeRemainingScaled(100)).thenReturn(50);
        when(furnace.isBurning()).thenReturn(true);
        ThaumcraftAlchemyFurnaceAdapter furnaceAdapter = new ThaumcraftAlchemyFurnaceAdapter();
        assertEquals(
            1,
            furnaceAdapter.getAspects(furnace)
                .size());
        assertEquals(2, furnaceAdapter.getVis(furnace));
        assertEquals(40, furnaceAdapter.getProgress(furnace));
        assertEquals(50, furnaceAdapter.getBurnProgress(furnace));
        assertTrue(furnaceAdapter.isBurning(furnace));
        assertEquals(3, furnaceAdapter.getSmeltTime(furnace));

        TileAlchemyFurnaceAdvanced advanced = mock(TileAlchemyFurnaceAdvanced.class);
        advanced.aspects = new AspectList().add(Aspect.FIRE, 1);
        advanced.vis = 4;
        advanced.maxVis = 8;
        advanced.heat = 5;
        advanced.power1 = 6;
        advanced.power2 = 7;
        advanced.maxPower = 9;
        advanced.destroy = true;
        ThaumcraftAdvancedAlchemyFurnaceAdapter advancedAdapter = new ThaumcraftAdvancedAlchemyFurnaceAdapter();
        assertEquals(
            1,
            advancedAdapter.getAspects(advanced)
                .size());
        assertEquals(4, advancedAdapter.getVis(advanced));
        assertEquals(8, advancedAdapter.getMaxVis(advanced));
        assertEquals(5, advancedAdapter.getHeat(advanced));
        assertEquals(6, advancedAdapter.getPower1(advanced));
        assertEquals(7, advancedAdapter.getPower2(advanced));
        assertEquals(9, advancedAdapter.getMaxPower(advanced));
        assertTrue(advancedAdapter.isDestroy(advanced));
    }
}
