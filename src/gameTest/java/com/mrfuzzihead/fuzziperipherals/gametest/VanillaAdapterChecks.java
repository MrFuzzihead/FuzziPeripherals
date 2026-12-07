package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Map;

import net.minecraft.block.BlockJukebox;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.tileentity.TileEntityComparator;
import net.minecraft.tileentity.TileEntityDaylightDetector;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.peripheral.IPeripheral;

/** Real block checks for the low-risk vanilla decorator adapters. */
final class VanillaAdapterChecks {

    private static final int Y = 120;
    private static final int Z = 8;

    private VanillaAdapterChecks() {}

    static void run(World world) {
        if (!Config.vanillaEnabled) {
            return;
        }
        checkSign(world, 230);
        checkComparator(world, 232);
        checkBeacon(world, 234);
        checkDaylight(world, 236);
        checkSpawner(world, 238);
        checkJukebox(world, 240);
        checkSkull(world, 242);
        checkFlowerPot(world, 244);
    }

    private static void checkSign(World world, int x) {
        world.setBlock(x, Y, Z, Blocks.standing_sign, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        GameTestChecks.check("sign tile exists", tile instanceof TileEntitySign);
        if (!(tile instanceof TileEntitySign)) {
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("sign resolves", p != null);
        GameTestChecks.check("sign type is sign", p != null && "sign".equals(p.getType()));
        for (String method : new String[] { "getLine", "setLine", "getLines", "setLines", "getText", "setText" }) {
            GameTestChecks.check("sign exposes " + method, IntegrationTestSupport.hasMethod(p, method));
        }
        IntegrationTestSupport.call(p, "setLine", 1, "Hello");
        Object[] line = IntegrationTestSupport.call(p, "getLine", 1);
        GameTestChecks.check("sign line round-trips", line != null && "Hello".equals(line[0]));
        Object[] lines = IntegrationTestSupport.call(p, "getLines");
        GameTestChecks.check("sign getLines returns a table", lines != null && lines[0] instanceof Map);
        world.setBlockToAir(x, Y, Z);
    }

    private static void checkComparator(World world, int x) {
        world.setBlock(x, Y, Z, Blocks.unpowered_comparator, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        GameTestChecks.check("comparator tile exists", tile instanceof TileEntityComparator);
        if (!(tile instanceof TileEntityComparator)) {
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("comparator resolves", p != null);
        GameTestChecks.check("comparator type is comparator", p != null && "comparator".equals(p.getType()));
        IntegrationTestSupport.call(p, "setOutputSignal", 12);
        Object[] signal = IntegrationTestSupport.call(p, "getOutputSignal");
        GameTestChecks.check(
            "comparator signal round-trips",
            signal != null && Integer.valueOf(12)
                .equals(signal[0]));
        world.setBlockToAir(x, Y, Z);
    }

    private static void checkBeacon(World world, int x) {
        world.setBlock(x, Y, Z, Blocks.beacon, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        GameTestChecks.check("beacon tile exists", tile instanceof TileEntityBeacon);
        if (!(tile instanceof TileEntityBeacon)) {
            return;
        }
        TileEntityBeacon beacon = (TileEntityBeacon) tile;
        try {
            java.lang.reflect.Field levels = TileEntityBeacon.class.getDeclaredField("levels");
            levels.setAccessible(true);
            levels.setInt(beacon, 4);
        } catch (ReflectiveOperationException e) {
            GameTestChecks.check("beacon level fixture", false);
            return;
        }
        beacon.setPrimaryEffect(1);
        beacon.setSecondaryEffect(3);
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("beacon resolves", p != null);
        GameTestChecks.check("beacon exposes the beacon type", IntegrationTestSupport.hasType(p, "beacon"));
        Object[] levels = IntegrationTestSupport.call(p, "getLevels");
        Object[] primary = IntegrationTestSupport.call(p, "getPrimaryEffect");
        Object[] secondary = IntegrationTestSupport.call(p, "getSecondaryEffect");
        GameTestChecks.check(
            "beacon levels are readable",
            levels != null && Integer.valueOf(4)
                .equals(levels[0]));
        GameTestChecks.check(
            "beacon primary effect is readable",
            primary != null && Integer.valueOf(1)
                .equals(primary[0]));
        GameTestChecks.check(
            "beacon secondary effect is readable",
            secondary != null && Integer.valueOf(3)
                .equals(secondary[0]));
        world.setBlockToAir(x, Y, Z);
    }

    private static void checkDaylight(World world, int x) {
        world.setBlock(x, Y, Z, Blocks.daylight_detector, 7, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        GameTestChecks.check("daylight sensor tile exists", tile instanceof TileEntityDaylightDetector);
        if (!(tile instanceof TileEntityDaylightDetector)) {
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("daylight sensor resolves", p != null);
        GameTestChecks
            .check("daylight sensor type is daylight_sensor", p != null && "daylight_sensor".equals(p.getType()));
        Object[] light = IntegrationTestSupport.call(p, "getBlockLight");
        Object[] sky = IntegrationTestSupport.call(p, "hasSky");
        GameTestChecks.check(
            "daylight sensor light is readable",
            light != null && Integer.valueOf(7)
                .equals(light[0]));
        GameTestChecks.check("daylight sensor sky flag is readable", sky != null && Boolean.TRUE.equals(sky[0]));
        world.setBlockToAir(x, Y, Z);
    }

    private static void checkSpawner(World world, int x) {
        world.setBlock(x, Y, Z, Blocks.mob_spawner, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        GameTestChecks.check("spawner tile exists", tile instanceof TileEntityMobSpawner);
        if (!(tile instanceof TileEntityMobSpawner)) {
            return;
        }
        ((TileEntityMobSpawner) tile).func_145881_a()
            .setEntityName("Zombie");
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("spawner resolves", p != null);
        GameTestChecks.check("spawner type is mob_spawner", p != null && "mob_spawner".equals(p.getType()));
        Object[] name = IntegrationTestSupport.call(p, "getSpawningMobName");
        GameTestChecks.check("spawner entity name is readable", name != null && "Zombie".equals(name[0]));
        world.setBlockToAir(x, Y, Z);
    }

    private static void checkJukebox(World world, int x) {
        world.setBlock(x, Y, Z, Blocks.jukebox, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        GameTestChecks.check("jukebox tile exists", tile instanceof BlockJukebox.TileEntityJukebox);
        if (!(tile instanceof BlockJukebox.TileEntityJukebox)) {
            return;
        }
        ((BlockJukebox.TileEntityJukebox) tile).func_145857_a(new ItemStack(Items.record_13));
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("jukebox resolves", p != null);
        GameTestChecks.check("jukebox type is jukebox", p != null && "jukebox".equals(p.getType()));
        Object[] record = IntegrationTestSupport.call(p, "getRecord");
        GameTestChecks.check(
            "jukebox record is readable",
            record != null && record[0] instanceof Map
                && Integer.valueOf(1)
                    .equals(((Map<?, ?>) record[0]).get("count")));
        world.setBlockToAir(x, Y, Z);
    }

    private static void checkSkull(World world, int x) {
        world.setBlock(x, Y, Z, Blocks.skull, 1, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        GameTestChecks.check("skull tile exists", tile instanceof TileEntitySkull);
        if (!(tile instanceof TileEntitySkull)) {
            return;
        }
        ((TileEntitySkull) tile).func_152107_a(1);
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("skull resolves", p != null);
        GameTestChecks.check("skull type is skull", p != null && "skull".equals(p.getType()));
        Object[] type = IntegrationTestSupport.call(p, "getType");
        GameTestChecks.check(
            "skull type is readable",
            type != null && Integer.valueOf(1)
                .equals(type[0]));
        world.setBlockToAir(x, Y, Z);
    }

    private static void checkFlowerPot(World world, int x) {
        world.setBlock(x, Y, Z, Blocks.flower_pot, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        GameTestChecks.check("flower pot tile exists", tile instanceof TileEntityFlowerPot);
        if (!(tile instanceof TileEntityFlowerPot)) {
            return;
        }
        ((TileEntityFlowerPot) tile).func_145964_a(new Item(), 2);
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("flower pot resolves", p != null);
        GameTestChecks.check("flower pot type is flower_pot", p != null && "flower_pot".equals(p.getType()));
        Object[] contents = IntegrationTestSupport.call(p, "getContents");
        GameTestChecks.check(
            "flower pot contents are readable",
            contents != null && contents[0] instanceof Map
                && Integer.valueOf(2)
                    .equals(((Map<?, ?>) contents[0]).get("damage")));
        world.setBlockToAir(x, Y, Z);
    }

}
