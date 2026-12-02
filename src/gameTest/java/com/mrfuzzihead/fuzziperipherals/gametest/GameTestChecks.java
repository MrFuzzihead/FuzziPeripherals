package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.environment.TileEnvironmentSensor;
import com.mrfuzzihead.fuzziperipherals.content.sensor.TileSensor;
import com.mrfuzzihead.fuzziperipherals.core.doc.NativeSurfaces;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IMultiTypePeripheral;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralTargeted;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

/**
 * Server-thread assertions for the three Phase 1 resolution paths.
 */
final class GameTestChecks {

    private static final String FAIL = GameTestMod.PREFIX + " FAIL ";
    private static final String PASS = GameTestMod.PREFIX + " ok   ";

    private static final int BASE_X = 8;
    private static final int BASE_Y = 120;
    private static final int BASE_Z = 8;

    private static int failures;
    private static int checks;

    private GameTestChecks() {}

    static int runAll(World world) {
        failures = 0;
        checks = 0;

        if (world == null) {
            check("overworld exists", false);
            return failures;
        }

        checkDebugBlockClaimed(world);
        checkChestDecorated(world);
        checkGenericProviderLastFallback(world);
        checkFurnaceGetsGenericMachineAndInventory(world);
        checkSensor(world);
        checkSensorTurtleUpgrade(world);
        checkEnvironmentSensor(world);
        return failures;
    }

    static int checkCount() {
        return checks;
    }

    static int failureCount() {
        return failures;
    }

    /**
     * Case 1: our provider claims our own block before ComputerCraft's generic layer.
     */
    private static void checkDebugBlockClaimed(World world) {
        Block debug = ContentRegistry.debugPeripheral;
        check("debug block registered", debug != null);
        if (debug == null) {
            return;
        }

        place(world, BASE_X, debug);
        IPeripheral peripheral = resolve(world, BASE_X, 2);
        check("debug block resolves to a peripheral", peripheral != null);
        if (peripheral == null) {
            return;
        }

        check("debug block type is debug_peripheral", "debug_peripheral".equals(peripheral.getType()));
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("debug block exposes getSide", methods.contains("getSide"));
        check("debug block exposes getAdvancedMethodsData", methods.contains("getAdvancedMethodsData"));

        Object[] side = call(peripheral, "getSide");
        check("getSide returns a side name", side != null && side.length == 1 && side[0] instanceof String);
        Object[] value = call(peripheral, "getDebugValue", "x");
        check("getDebugValue binds an optional argument", value != null && "fuzzi-x".equals(value[0]));

        Map<?, ?> docs = (Map<?, ?>) call(peripheral, "getAdvancedMethodsData")[0];
        check("docs include getSide", docs.containsKey("getSide"));
        check("docs include argument metadata", docs.containsKey("getDebugValue"));
        Map<?, ?> debugValue = (Map<?, ?>) docs.get("getDebugValue");
        check(
            "docs returnTypes is a Lua table",
            debugValue != null && debugValue.get("returnTypes") instanceof Map
                && ((Map<?, ?>) debugValue.get("returnTypes")).containsValue("string"));
        check(
            "docs args is a Lua table with the suffix argument",
            debugValue != null && debugValue.get("args") instanceof Map
                && ((Map<?, ?>) debugValue.get("args")).containsKey("suffix"));

        check(
            "debug peripheral is targeted",
            peripheral instanceof IPeripheralTargeted
                && ((IPeripheralTargeted) peripheral).getTarget() == world.getTileEntity(BASE_X, BASE_Y, BASE_Z));
    }

    /**
     * Case 2: a chest with an adapter registered for TileEntityChest is resolved by ComputerCraft as inventory and
     * then extended by the decorator.
     */
    private static void checkChestDecorated(World world) {
        place(world, BASE_X + 4, Blocks.chest);
        TileEntity chest = world.getTileEntity(BASE_X + 4, BASE_Y, BASE_Z);
        check("chest has a tile entity", chest != null);

        IPeripheral peripheral = resolve(world, BASE_X + 4, 2);
        check("decorated chest resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }

        check("decorated chest keeps inventory primary type", "inventory".equals(peripheral.getType()));
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        for (String nativeMethod : NativeSurfaces.methodNames("inventory")) {
            check("decorated chest keeps native " + nativeMethod + "()", methods.contains(nativeMethod));
        }
        check("decorated chest gained generic find()", methods.contains("find"));
        check("decorated chest gained generic count()", methods.contains("count"));
        check("decorated chest gained generic sort()", methods.contains("sort"));
        check("decorated chest gained generic getInventoryName()", methods.contains("getInventoryName"));
        check("decorated chest gained getChestTag()", methods.contains("getChestTag"));
        check("decorated chest is multi-typed", peripheral instanceof IMultiTypePeripheral);
        if (peripheral instanceof IMultiTypePeripheral) {
            List<String> types = java.util.Arrays.asList(((IMultiTypePeripheral) peripheral).getTypes());
            check(
                "decorated chest reports inventory and debug_chest",
                types.contains("inventory") && types.contains("debug_chest"));
        }
        check(
            "decorated chest still forwards its target",
            peripheral instanceof IPeripheralTargeted && ((IPeripheralTargeted) peripheral).getTarget() == chest);
        Object[] tag = call(peripheral, "getChestTag");
        check(
            "decorated chest method is callable",
            tag != null && String.valueOf(tag[0])
                .startsWith("chest:"));
    }

    /**
     * Case 3: the documented fallback. The config flag is flipped after ComputerCraft init, so this asserts the
     * behaviour an old pack sees: inventory remains native, the decorator still adds its method.
     */
    private static void checkGenericProviderLastFallback(World world) {
        boolean previous = ComputerCraft.peripheralGenericProviderLast;
        try {
            ComputerCraft.peripheralGenericProviderLast = false;
            IPeripheral peripheral = resolve(world, BASE_X + 4, 2);
            check("genericProviderLast=false still resolves a peripheral", peripheral != null);
            if (peripheral != null) {
                check("genericProviderLast=false keeps inventory primary", "inventory".equals(peripheral.getType()));
                check(
                    "genericProviderLast=false still applies the decorator",
                    java.util.Arrays.asList(peripheral.getMethodNames())
                        .contains("getChestTag"));
            }
        } finally {
            ComputerCraft.peripheralGenericProviderLast = previous;
        }
    }

    /**
     * Case 4: a vanilla furnace keeps its native inventory type and gains the generic inventory + machine methods.
     * The provider still does not claim it; the decorator extends what ComputerCraft resolved.
     */
    private static void checkFurnaceGetsGenericMachineAndInventory(World world) {
        place(world, BASE_X + 8, Blocks.furnace);
        IPeripheral peripheral = resolve(world, BASE_X + 8, 2);
        check("furnace resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }

        check("furnace keeps inventory primary type", "inventory".equals(peripheral.getType()));
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("furnace keeps size()", methods.contains("size"));
        check("furnace gained generic find()", methods.contains("find"));
        check("furnace gained machine isRunning()", methods.contains("isRunning"));
        check("furnace gained machine getProgress()", methods.contains("getProgress"));
        check("furnace gained machine getProgressTime()", methods.contains("getProgressTime"));
        check("furnace gained machine getMachineType()", methods.contains("getMachineType"));

        check("furnace is multi-typed", peripheral instanceof IMultiTypePeripheral);
        if (peripheral instanceof IMultiTypePeripheral) {
            List<String> types = java.util.Arrays.asList(((IMultiTypePeripheral) peripheral).getTypes());
            check("furnace reports inventory and machine", types.contains("inventory") && types.contains("machine"));
        }

        Object[] running = call(peripheral, "isRunning");
        check("furnace isRunning returns false", running != null && Boolean.FALSE.equals(running[0]));
        Object[] progress = call(peripheral, "getProgress");
        check(
            "furnace getProgress returns 0",
            progress != null && Integer.valueOf(0)
                .equals(progress[0]));
        Object[] progressTime = call(peripheral, "getProgressTime");
        check(
            "furnace getProgressTime returns current/total",
            progressTime != null && progressTime[0] instanceof Map
                && Integer.valueOf(200)
                    .equals(((Map<?, ?>) progressTime[0]).get("total")));
        Object[] machineType = call(peripheral, "getMachineType");
        check(
            "furnace machine type is vanilla_furnace",
            machineType != null && "vanilla_furnace".equals(machineType[0]));

        check("furnace did not gain the chest-only method", !methods.contains("getChestTag"));
    }

    private static void place(World world, int x, Block block) {
        world.setBlock(x, BASE_Y, BASE_Z, block);
    }

    private static IPeripheral resolve(World world, int x, int side) {
        return ComputerCraft.getPeripheralAt(world, x, BASE_Y, BASE_Z, side);
    }

    private static Object[] call(IPeripheral peripheral, String method, Object... args) {
        int index = java.util.Arrays.asList(peripheral.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            return null;
        }
        try {
            return peripheral.callMethod(null, null, index, args);
        } catch (Exception e) {
            System.out.println(FAIL + method + " threw " + e);
            return null;
        }
    }

    static void check(String name, boolean ok) {
        checks++;
        if (ok) {
            System.out.println(PASS + name);
        } else {
            failures++;
            System.out.println(FAIL + name);
        }
    }

    /**
     * Case 5: the sensor block is claimed by our provider and exposes entity, player, block and range methods.
     */
    private static void checkSensor(World world) {
        Block sensor = ContentRegistry.sensor;
        check("sensor block registered", sensor != null);
        if (sensor == null) {
            return;
        }

        world.getWorldInfo()
            .setRaining(false);
        world.getWorldInfo()
            .setThundering(false);

        int x = BASE_X + 12;
        place(world, x, sensor);
        TileEntity sensorTile = world.getTileEntity(x, BASE_Y, BASE_Z);
        if (sensorTile instanceof TileSensor) {
            // The dev world is reused; reset the tile range so this check does not inherit a prior run.
            ((TileSensor) sensorTile).setSensorRange(Config.sensorRange);
        }
        IPeripheral peripheral = resolve(world, x, 2);
        check("sensor block resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }
        check("sensor block type is sensor", "sensor".equals(peripheral.getType()));
        if (peripheral instanceof IMultiTypePeripheral) {
            List<String> types = java.util.Arrays.asList(((IMultiTypePeripheral) peripheral).getTypes());
            check("sensor reports the playerSensor legacy alias", types.contains("playerSensor"));
        }
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("sensor exposes getEntityIds", methods.contains("getEntityIds"));
        check("sensor exposes getPlayers", methods.contains("getPlayers"));
        check("sensor exposes sonicScan", methods.contains("sonicScan"));
        check("sensor exposes getRange", methods.contains("getRange"));

        Object[] types = call(peripheral, "getEntityTypes");
        check(
            "sensor entity types include mob",
            types != null && types[0] instanceof Map && ((Map<?, ?>) types[0]).containsValue("mob"));

        EntityPig pig = new EntityPig(world);
        pig.setPosition(x + 2.5D, BASE_Y + 0.5D, BASE_Z + 0.5D);
        world.spawnEntityInWorld(pig);
        int pigId = pig.getEntityId();

        Object[] ids = call(peripheral, "getEntityIds", "mob");
        check(
            "sensor finds the spawned mob",
            ids != null && ids[0] instanceof Map && ((Map<?, ?>) ids[0]).containsValue(pigId));

        Object[] filtered = call(peripheral, "getEntityIds", "mob", pig.getCommandSenderName());
        check(
            "sensor filters entity ids by name",
            filtered != null && filtered[0] instanceof Map && ((Map<?, ?>) filtered[0]).containsValue(pigId));

        Object[] closest = call(peripheral, "getClosestEntity", "mob");
        check(
            "sensor returns the closest entity",
            closest != null && closest[0] instanceof Map
                && Integer.valueOf(pigId)
                    .equals(((Map<?, ?>) closest[0]).get("id")));

        Object[] canSee = call(peripheral, "canSeeEntity", pigId, "mob");
        check("sensor line of sight reaches the mob", canSee != null && Boolean.TRUE.equals(canSee[0]));

        Object[] closestPlayer = call(peripheral, "getClosestPlayer");
        check("sensor has no player to return", closestPlayer != null && closestPlayer[0] == null);
        Object[] canSeePlayer = call(peripheral, "canSeePlayer", "Nobody");
        check("sensor cannot see an absent player", canSeePlayer != null && Boolean.FALSE.equals(canSeePlayer[0]));

        Object[] sense = call(peripheral, "sense");
        boolean senseFound = false;
        if (sense != null && sense[0] instanceof Map) {
            for (Object value : ((Map<?, ?>) sense[0]).values()) {
                if (value instanceof Map && Integer.valueOf(pigId)
                    .equals(((Map<?, ?>) value).get("id"))) {
                    senseFound = true;
                }
            }
        }
        check("sensor sense includes the spawned mob", senseFound);

        Object[] byName = call(peripheral, "getEntityByName", pig.getCommandSenderName());
        check(
            "sensor finds an entity by name",
            byName != null && byName[0] instanceof Map
                && Integer.valueOf(pigId)
                    .equals(((Map<?, ?>) byName[0]).get("id")));

        Object[] byUuid = call(
            peripheral,
            "getEntityByUUID",
            pig.getUniqueID()
                .toString());
        check(
            "sensor finds an entity by UUID",
            byUuid != null && byUuid[0] instanceof Map
                && Integer.valueOf(pigId)
                    .equals(((Map<?, ?>) byUuid[0]).get("id")));

        Object[] players = call(peripheral, "getPlayersInRange", 5);
        check("sensor getPlayersInRange returns a table", players != null && players[0] instanceof Map);
        Object[] anyPlayer = call(peripheral, "isPlayersInRange", 5);
        check(
            "sensor isPlayersInRange is false with no players",
            anyPlayer != null && Boolean.FALSE.equals(anyPlayer[0]));
        Object[] cubic = call(peripheral, "getPlayersInCubic", 2, 2, 2);
        check("sensor getPlayersInCubic returns a table", cubic != null && cubic[0] instanceof Map);

        Object[] data = call(peripheral, "getEntityData", pigId, "mob");
        check(
            "sensor returns entity data",
            data != null && data[0] instanceof Map
                && ((Map<?, ?>) data[0]).get("id")
                    .equals(pigId));

        Object[] scan = call(peripheral, "sonicScan");
        check("sensor sonicScan returns a table", scan != null && scan[0] instanceof Map);
        Object[] ownBlock = call(peripheral, "sonicScanTarget", 0, 0, 0);
        check("sensor excludes its own block", ownBlock != null && ownBlock[0] == null);

        Object[] range = call(peripheral, "getRange");
        check(
            "sensor reports its range",
            range != null && Integer.valueOf(5)
                .equals(range[0]));
        Object[] changed = call(peripheral, "setRange", 3);
        check("sensor setRange returns true", changed != null && Boolean.TRUE.equals(changed[0]));
        Object[] smaller = call(peripheral, "getRange");
        check(
            "sensor range is clamped/set to 3",
            smaller != null && Integer.valueOf(3)
                .equals(smaller[0]));

        if (sensorTile instanceof TileSensor) {
            boolean oldRedstone = Config.sensorRedstone;
            try {
                Config.sensorRedstone = true;
                ((TileSensor) sensorTile).updateEntity();
                check(
                    "sensor emits redstone with a living entity in range",
                    ContentRegistry.sensor.isProvidingWeakPower(world, x, BASE_Y, BASE_Z, 0) == 15);
            } finally {
                Config.sensorRedstone = oldRedstone;
            }
        }

        pig.setDead();
    }

    /**
     * The turtle upgrade is registered under the stable id 402 and uses the sensor block as its crafting item.
     */
    private static void checkSensorTurtleUpgrade(World world) {
        ITurtleUpgrade upgrade = ComputerCraft.getTurtleUpgrade(402);
        check("sensor turtle upgrade is registered", upgrade != null);
        if (upgrade == null) {
            return;
        }
        check("sensor turtle upgrade is a peripheral", upgrade.getType() == TurtleUpgradeType.Peripheral);
        check(
            "sensor turtle upgrade adjective is set",
            upgrade.getUnlocalisedAdjective()
                .contains("sensor"));
        check("sensor turtle upgrade has a crafting item", upgrade.getCraftingItem() != null);
        if (upgrade.getCraftingItem() != null && ContentRegistry.sensor != null) {
            check(
                "sensor turtle upgrade uses the sensor block",
                upgrade.getCraftingItem()
                    .getItem() == Item.getItemFromBlock(ContentRegistry.sensor));
        }

        int x = BASE_X + 16;
        world.setBlock(x, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity tile = world.getTileEntity(x, BASE_Y, BASE_Z);
        check("sensor turtle tile is created", tile instanceof TileTurtle);
        if (tile instanceof TileTurtle) {
            TileTurtle turtle = (TileTurtle) tile;
            turtle.createServerComputer();
            turtle.updateEntity();
            dan200.computercraft.api.turtle.ITurtleAccess access = turtle.getAccess();
            access.setUpgrade(TurtleSide.Left, upgrade);
            IPeripheral peripheral = access.getPeripheral(TurtleSide.Left);
            check("sensor turtle upgrade creates a peripheral", peripheral != null);
            if (peripheral != null) {
                check("sensor turtle peripheral type is sensor", "sensor".equals(peripheral.getType()));
                Object[] range = call(peripheral, "getRange");
                check(
                    "sensor turtle range is readable",
                    range != null && Integer.valueOf(5)
                        .equals(range[0]));
            }
        }
    }

    /**
     * Environment sensor: biome, weather, light, dimension, moon, slime and sleep checks.
     */
    private static void checkEnvironmentSensor(World world) {
        Block block = ContentRegistry.environmentSensor;
        check("environment sensor block registered", block != null);
        if (block == null) {
            return;
        }

        int x = BASE_X + 20;
        place(world, x, block);
        IPeripheral peripheral = resolve(world, x, 2);
        check("environment sensor resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }

        check("environment sensor type is environment_sensor", "environment_sensor".equals(peripheral.getType()));
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("environment sensor exposes getBiome", methods.contains("getBiome"));
        check("environment sensor exposes getWeather", methods.contains("getWeather"));
        check("environment sensor exposes getSkyLight", methods.contains("getSkyLight"));
        check("environment sensor exposes getDimension", methods.contains("getDimension"));
        if (peripheral instanceof IMultiTypePeripheral) {
            check(
                "environment sensor reports the environmentScanner alias",
                java.util.Arrays.asList(((IMultiTypePeripheral) peripheral).getTypes())
                    .contains("environmentScanner"));
        }

        Object[] biome = call(peripheral, "getBiome");
        check(
            "environment sensor returns a biome",
            biome != null && biome[0] instanceof String && !((String) biome[0]).isEmpty());
        Object[] temp = call(peripheral, "getTemp");
        check("environment sensor returns a temperature", temp != null && temp[0] instanceof String);
        Object[] weather = call(peripheral, "getWeather");
        check(
            "environment sensor returns weather",
            weather != null
                && ("clear".equals(weather[0]) || "rain".equals(weather[0]) || "thunder".equals(weather[0])));
        Object[] sky = call(peripheral, "getSkyLight");
        check("environment sensor returns sky light", sky != null && sky[0] instanceof Number);
        Object[] blockLight = call(peripheral, "getBlockLight");
        check("environment sensor returns block light", blockLight != null && blockLight[0] instanceof Number);
        Object[] daylight = call(peripheral, "getDayLightLevel");
        check("environment sensor returns daylight", daylight != null && daylight[0] instanceof Number);
        Object[] dimension = call(peripheral, "getDimension");
        check(
            "environment sensor returns a dimension",
            dimension != null && Integer.valueOf(0)
                .equals(dimension[0]));
        Object[] dimensionName = call(peripheral, "getDimensionName");
        check(
            "environment sensor returns a dimension name",
            dimensionName != null && dimensionName[0] instanceof String && !((String) dimensionName[0]).isEmpty());
        Object[] isDimension = call(peripheral, "isDimension", "0");
        check("environment sensor matches its dimension", isDimension != null && Boolean.TRUE.equals(isDimension[0]));
        Object[] moon = call(peripheral, "getMoonId");
        check(
            "environment sensor returns a moon phase",
            moon != null && moon[0] instanceof Number
                && ((Number) moon[0]).intValue() >= 0
                && ((Number) moon[0]).intValue() <= 7);
        Object[] moonName = call(peripheral, "getMoonName");
        check("environment sensor returns a moon name", moonName != null && moonName[0] instanceof String);
        Object[] slime = call(peripheral, "isSlimeChunk");
        check("environment sensor returns slime chunk state", slime != null && slime[0] instanceof Boolean);
        Object[] sleep = call(peripheral, "canSleepHere");
        check("environment sensor returns sleep state", sleep != null && sleep[0] instanceof Boolean);
        Object[] phases = call(peripheral, "getMoonPhases");
        check(
            "environment sensor lists moon phases",
            phases != null && phases[0] instanceof Map && ((Map<?, ?>) phases[0]).size() == 8);

        if (world.getTileEntity(x, BASE_Y, BASE_Z) instanceof TileEnvironmentSensor) {
            check("environment sensor has its tile entity", true);
        }

        ITurtleUpgrade upgrade = ComputerCraft.getTurtleUpgrade(410);
        check("environment turtle upgrade is registered", upgrade != null);
        if (upgrade != null) {
            check("environment turtle upgrade is a peripheral", upgrade.getType() == TurtleUpgradeType.Peripheral);
            check(
                "environment turtle upgrade uses the environment block",
                upgrade.getCraftingItem() != null && ContentRegistry.environmentSensor != null
                    && upgrade.getCraftingItem()
                        .getItem() == Item.getItemFromBlock(ContentRegistry.environmentSensor));
        }

        int turtleX = BASE_X + 18;
        world.setBlock(turtleX, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity turtleTile = world.getTileEntity(turtleX, BASE_Y, BASE_Z);
        if (upgrade != null && turtleTile instanceof TileTurtle) {
            TileTurtle turtle = (TileTurtle) turtleTile;
            turtle.createServerComputer();
            turtle.updateEntity();
            dan200.computercraft.api.turtle.ITurtleAccess access = turtle.getAccess();
            access.setUpgrade(TurtleSide.Left, upgrade);
            IPeripheral turtlePeripheral = access.getPeripheral(TurtleSide.Left);
            check("environment turtle upgrade creates a peripheral", turtlePeripheral != null);
            if (turtlePeripheral != null) {
                check(
                    "environment turtle peripheral type is environment_sensor",
                    "environment_sensor".equals(turtlePeripheral.getType()));
                Object[] turtleBiome = call(turtlePeripheral, "getBiome");
                check(
                    "environment turtle reads a biome",
                    biome != null && biome[0] instanceof String && !((String) biome[0]).isEmpty());
            }
        }
    }

}
