package com.mrfuzzihead.fuzziperipherals.content.binnie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.Test;

import binnie.Binnie;
import binnie.botany.api.IFlower;
import binnie.botany.api.IFlowerColor;
import binnie.botany.api.IFlowerGenome;
import binnie.botany.api.IFlowerType;
import binnie.botany.flower.TileEntityFlower;
import binnie.core.genetics.BreedingSystem;
import binnie.core.genetics.ManagerGenetics;
import binnie.core.machines.Machine;
import binnie.core.machines.MachinePackage;
import binnie.core.machines.TileEntityMachine;
import binnie.core.machines.power.IProcess;
import binnie.core.machines.power.PowerInfo;
import binnie.core.machines.power.ProcessInfo;
import binnie.core.machines.power.TankInfo;
import binnie.extrabees.apiary.TileExtraBeeAlveary;
import forestry.api.apiculture.IBeeHousing;
import forestry.api.genetics.EnumTolerance;
import forestry.api.genetics.IAlleleSpecies;
import forestry.api.multiblock.IMultiblockLogicAlveary;

class BinnieAdaptersTest {

    @Test
    void flowerUtilsAndAdapterExposeFlowerState() {
        IFlower flower = mock(IFlower.class);
        when(flower.getDisplayName()).thenReturn("Rose");
        when(flower.getIdent()).thenReturn("flower-1");
        when(flower.isAnalyzed()).thenReturn(false);
        when(flower.isSecret()).thenReturn(false);
        when(flower.hasEffect()).thenReturn(false);
        when(flower.getAge()).thenReturn(3);
        when(flower.getMaxAge()).thenReturn(10);
        when(flower.isWilted()).thenReturn(false);
        when(flower.hasFlowered()).thenReturn(true);
        IFlowerGenome genome = mock(IFlowerGenome.class);
        IFlowerColor primary = mock(IFlowerColor.class);
        IFlowerType type = mock(IFlowerType.class);
        when(primary.getID()).thenReturn(1);
        when(primary.getName()).thenReturn("Red");
        when(primary.getColor(false)).thenReturn(0xFF0000);
        when(type.ordinal()).thenReturn(2);
        when(type.getID()).thenReturn(2);
        when(type.getSections()).thenReturn(1);
        when(genome.getPrimaryColor()).thenReturn(primary);
        when(genome.getSecondaryColor()).thenReturn(primary);
        when(genome.getStemColor()).thenReturn(primary);
        when(genome.getFertility()).thenReturn(2);
        when(genome.getLifespan()).thenReturn(5);
        when(genome.getType()).thenReturn(type);
        when(genome.getToleranceTemperature()).thenReturn(EnumTolerance.NONE);
        when(genome.getToleranceMoisture()).thenReturn(EnumTolerance.NONE);
        when(genome.getTolerancePH()).thenReturn(EnumTolerance.NONE);
        when(genome.getAgeChance()).thenReturn(0.5F);
        when(genome.getSappiness()).thenReturn(0.25F);
        when(flower.getGenome()).thenReturn(genome);

        Map<Object, Object> data = BinnieFlowerUtils.describe(flower, null);
        assertEquals("flower", data.get("type"));
        assertEquals(3, data.get("age"));
        assertEquals(10, data.get("maxAge"));
        assertTrue(data.get("flowerGenome") instanceof Map);

        TileEntityFlower tile = mock(TileEntityFlower.class);
        when(tile.getFlower()).thenReturn(flower);
        when(tile.getAge()).thenReturn(3);
        when(tile.isWilted()).thenReturn(false);
        when(tile.isFlowered()).thenReturn(true);
        when(tile.getPrimaryColor()).thenReturn(0x123456);
        when(tile.getSecondaryColor()).thenReturn(0x654321);
        when(tile.getStemColour()).thenReturn(0x111111);
        BinnieFlowerAdapter adapter = new BinnieFlowerAdapter();
        assertEquals(3, adapter.getAge(tile));
        assertEquals(10, adapter.getMaxAge(tile));
        assertFalse(adapter.isWilted(tile));
        assertTrue(adapter.isFlowered(tile));
        assertEquals(0x123456, adapter.getPrimaryColor(tile));
        assertEquals(0x654321, adapter.getSecondaryColor(tile));
        assertEquals(0x111111, adapter.getStemColor(tile));
        assertEquals(
            "Rose",
            adapter.getFlower(tile)
                .get("displayName"));
    }

    @Test
    void emptyFlowerAdapterIsSafe() {
        TileEntityFlower tile = mock(TileEntityFlower.class);
        when(tile.getFlower()).thenReturn(null);
        assertNull(new BinnieFlowerAdapter().getFlower(tile));
        assertEquals(0, new BinnieFlowerAdapter().getMaxAge(tile));
    }

    @Test
    void machineAdapterExposesProcessPowerAndTanks() {
        TileEntityMachine tile = mock(TileEntityMachine.class);
        Machine machine = mock(Machine.class);
        MachinePackage pkg = mock(MachinePackage.class);
        PowerInfo power = mock(PowerInfo.class);
        IProcess process = mock(IProcess.class);
        ProcessInfo processInfo = mock(ProcessInfo.class);
        TankInfo tank = mock(TankInfo.class);
        when(tile.getMachine()).thenReturn(machine);
        when(machine.getPackage()).thenReturn(pkg);
        when(pkg.getUID()).thenReturn("isolator");
        when(pkg.getDisplayName()).thenReturn("Isolator");
        when(machine.getInterface(IProcess.class)).thenReturn(process);
        when(process.isInProgress()).thenReturn(true);
        when(process.getInfo()).thenReturn(processInfo);
        when(processInfo.getCurrentProgress()).thenReturn(0.5F);
        when(processInfo.getProcessTime()).thenReturn(200);
        when(processInfo.getProcessEnergy()).thenReturn(1000);
        when(processInfo.getEnergyPerTick()).thenReturn(5.0F);
        when(tile.getPowerInfo()).thenReturn(power);
        when(power.getStoredEnergy()).thenReturn(50);
        when(power.getMaxEnergy()).thenReturn(500);
        when(tile.getTankInfos()).thenReturn(new TankInfo[] { tank });
        when(tank.getName()).thenReturn("Water");
        when(tank.getAmount()).thenReturn(100.0F);
        when(tank.getCapacity()).thenReturn(1000.0F);

        BinnieMachineAdapter adapter = new BinnieMachineAdapter();
        assertEquals("isolator", adapter.getPackageUID(tile));
        assertEquals("Isolator", adapter.getPackageName(tile));
        assertEquals(50, adapter.getStoredEnergy(tile));
        assertEquals(500, adapter.getMaxStoredEnergy(tile));
        assertTrue(adapter.isInProgress(tile));
        assertEquals(0.5F, adapter.getProcessProgress(tile));
        assertEquals(200, adapter.getProcessTime(tile));
        assertEquals(1000, adapter.getProcessEnergy(tile));
        assertEquals(5.0F, adapter.getProcessEnergyPerTick(tile));
        assertEquals(
            1,
            adapter.getBinnieTanks(tile)
                .size());
    }

    @Test
    void unassembledAlvearyIsSafe() {
        TileExtraBeeAlveary alveary = mock(TileExtraBeeAlveary.class);
        IMultiblockLogicAlveary logic = mock(IMultiblockLogicAlveary.class);
        when(alveary.getMultiblockLogic()).thenReturn(logic);
        when(logic.getController()).thenReturn(null);

        BinnieAlvearyAdapter adapter = new BinnieAlvearyAdapter();
        assertFalse(adapter.isAssembled(alveary));
        assertEquals(0, adapter.getAlvearyBlockCount(alveary));
        assertEquals(0, adapter.getBeeModifierCount(alveary));
    }

    @Test
    void breedingAdapterUsesBinnieSystems() {
        ManagerGenetics previous = Binnie.Genetics;
        ManagerGenetics genetics = mock(ManagerGenetics.class);
        BreedingSystem system = mock(BreedingSystem.class);
        IAlleleSpecies species = mock(IAlleleSpecies.class);
        when(genetics.getSystem("bees")).thenReturn(system);
        when(genetics.getActiveSystems()).thenReturn(java.util.Collections.singletonList(system));
        when(system.getIdent()).thenReturn("bees");
        when(system.getName()).thenReturn("Bees");
        when(system.getAllSpecies()).thenReturn(java.util.Collections.singletonList(species));
        when(system.getAllBranches()).thenReturn(java.util.Collections.emptyList());
        when(system.getAllMutations()).thenReturn(java.util.Collections.emptyList());
        when(species.getUID()).thenReturn("forestry.speciesForest");
        when(species.getName()).thenReturn("Forest");
        when(species.getBinomial()).thenReturn("Apis forestis");
        when(species.getAuthority()).thenReturn("Author");
        when(species.getComplexity()).thenReturn(1);
        when(species.getTemperature()).thenReturn(forestry.api.core.EnumTemperature.NORMAL);
        when(species.getHumidity()).thenReturn(forestry.api.core.EnumHumidity.NORMAL);
        Binnie.Genetics = genetics;
        try {
            IBeeHousing housing = mock(IBeeHousing.class);
            BinnieBreedingAdapter adapter = new BinnieBreedingAdapter();
            assertEquals(
                1,
                adapter.getBinnieSystems(housing)
                    .size());
            assertEquals(
                1,
                adapter.getBinnieSpecies(housing, "bees", false)
                    .size());
            assertEquals(
                0,
                adapter.getBinnieMutations(housing, "bees", false)
                    .size());
        } finally {
            Binnie.Genetics = previous;
        }
    }
}
