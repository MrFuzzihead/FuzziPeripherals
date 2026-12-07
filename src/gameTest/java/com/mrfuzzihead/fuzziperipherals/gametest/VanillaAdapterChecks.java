package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.tileentity.TileEntityComparator;
import net.minecraft.tileentity.TileEntityDaylightDetector;
import net.minecraft.tileentity.TileEntitySign;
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
}
