package com.mrfuzzihead.fuzziperipherals.gametest;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.ThreadedFileIOBase;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralTypes;

/** Reflection-only helpers for optional mod integrations, so a missing runtime mod never loads its classes. */
final class IntegrationTestSupport {

    private IntegrationTestSupport() {}

    static IPeripheral resolve(World world, int x, int y, int z) {
        return ComputerCraft.getPeripheralAt(world, x, y, z, 2);
    }

    static boolean placeStack(World world, int x, int y, int z, ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        Block block = Block.getBlockFromItem(stack.getItem());
        if (block == null) {
            return false;
        }
        world.setBlock(x, y - 1, z, net.minecraft.init.Blocks.stone);
        world.setBlock(x, y, z, block, stack.getItemDamage(), 3);
        return true;
    }

    static ItemStack staticStack(String className, String field) {
        try {
            Class<?> type = Class.forName(className);
            Field item = type.getField(field);
            Object value = item.get(null);
            return value instanceof ItemStack ? (ItemStack) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    static ItemStack ic2Item(String name) {
        try {
            Class<?> items = Class.forName("ic2.api.item.IC2Items");
            Method getItem = items.getMethod("getItem", String.class);
            Object value = getItem.invoke(null, name);
            return value instanceof ItemStack ? (ItemStack) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    static boolean hasMethod(IPeripheral peripheral, String name) {
        return peripheral != null && Arrays.asList(peripheral.getMethodNames())
            .contains(name);
    }

    static boolean hasType(IPeripheral peripheral, String type) {
        return peripheral != null && Arrays.asList(PeripheralTypes.typesOf(peripheral))
            .contains(type);
    }

    static Object[] call(IPeripheral peripheral, String method, Object... args) {
        if (peripheral == null) {
            return null;
        }
        int index = Arrays.asList(peripheral.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            return null;
        }
        try {
            return peripheral.callMethod(null, null, index, args);
        } catch (Exception e) {
            System.out.println(GameTestMod.PREFIX + " FAIL " + method + " threw " + e);
            return null;
        }
    }

    static Object[] callObject(ILuaObject object, String method, Object... args) {
        if (object == null) {
            return null;
        }
        String[] names = object.getMethodNames();
        int index = Arrays.asList(names)
            .indexOf(method);
        if (index < 0) {
            return null;
        }
        try {
            return object.callMethod(null, index, args);
        } catch (Exception e) {
            System.out.println(GameTestMod.PREFIX + " FAIL object." + method + " threw " + e);
            return null;
        }
    }

    /**
     * Call a Lua object method that is expected to fail. Returns the Lua error message, or {@code null} when the call
     * unexpectedly succeeded.
     */
    static String callObjectError(ILuaObject object, String method, Object... args) {
        if (object == null) {
            return "missing object";
        }
        String[] names = object.getMethodNames();
        int index = Arrays.asList(names)
            .indexOf(method);
        if (index < 0) {
            return "missing method " + method;
        }
        try {
            object.callMethod(null, index, args);
            return null;
        } catch (dan200.computercraft.api.lua.LuaException e) {
            return e.getMessage();
        } catch (InterruptedException e) {
            Thread.currentThread()
                .interrupt();
            return "interrupted";
        } catch (Exception e) {
            return e.getMessage() == null ? e.toString() : e.getMessage();
        }
    }

    static Integer number(Object[] result, int index) {
        if (result == null || result.length <= index || !(result[index] instanceof Number)) {
            return null;
        }
        return ((Number) result[index]).intValue();
    }

    /** Force a single server chunk through the normal unload path regardless of world spawn or save state. */
    static boolean unloadChunk(WorldServer world, int chunkX, int chunkZ) {
        ChunkCoordinates spawn = world.getSpawnPoint();
        int spawnX = spawn.posX;
        int spawnY = spawn.posY;
        int spawnZ = spawn.posZ;
        boolean levelSaving = world.levelSaving;
        try {
            // Move the spawn far enough that vanilla's near-spawn guard queues the fixture chunk, and make sure
            // a save-in-progress flag cannot suppress the unload queue.
            world.setSpawnLocation((chunkX << 4) + 8 + 4096, spawnY, (chunkZ << 4) + 8 + 4096);
            world.levelSaving = false;
            clearFastloadProtection(world, chunkX, chunkZ);
            world.getChunkFromChunkCoords(chunkX, chunkZ)
                .setChunkModified();
            world.theChunkProviderServer.unloadChunksIfNotNearSpawn(chunkX, chunkZ);
            for (int attempt = 0; attempt < 500
                && world.theChunkProviderServer.chunkExists(chunkX, chunkZ); attempt++) {
                world.theChunkProviderServer.unloadQueuedChunks();
            }
            boolean unloaded = !world.theChunkProviderServer.chunkExists(chunkX, chunkZ);
            if (unloaded) {
                // Unloading queues an asynchronous Anvil write. Flush it before callers reload the chunk so the
                // reload cannot race the pending save and read stale region data.
                try {
                    ThreadedFileIOBase.threadedIOInstance.waitForFinish();
                } catch (InterruptedException e) {
                    Thread.currentThread()
                        .interrupt();
                    return false;
                }
            }
            return unloaded;
        } finally {
            world.setSpawnLocation(spawnX, spawnY, spawnZ);
            world.levelSaving = levelSaving;
        }
    }

    private static void clearFastloadProtection(WorldServer world, int chunkX, int chunkZ) {
        try {
            Class<?> schedulerClass = Class.forName("com.mitchej123.hodgepodge.mixins.hooks.ChunkGenScheduler");
            Object scheduler = schedulerClass.getMethod("forDimension", int.class)
                .invoke(null, world.provider.dimensionId);
            java.lang.reflect.Method onChunkUnload = schedulerClass.getMethod("onChunkUnload", long.class);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    long key = ((long) (chunkX + dx) & 0xFFFFFFFFL) | (((long) (chunkZ + dz) & 0xFFFFFFFFL) << 32);
                    onChunkUnload.invoke(scheduler, key);
                }
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Hodgepodge fastload is optional; without it there is no terrain protection to clear.
        }
    }

}
