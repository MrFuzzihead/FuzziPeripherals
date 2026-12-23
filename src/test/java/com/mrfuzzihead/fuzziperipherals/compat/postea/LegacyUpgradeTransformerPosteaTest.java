package com.mrfuzzihead.fuzziperipherals.compat.postea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Exercises the Postea-facing versioned transformer when Postea is on the test runtime classpath. The whole test
 * class skips under -PwithoutPostea, while the same paths are also exercised in the real-server game test.
 */
class LegacyUpgradeTransformerPosteaTest {

    private static final String TRANSFORMER_CLASS = "com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyUpgradeTransformer";
    private static final String CONTEXT_CLASS = "com.gtnewhorizons.postea.api.ChunkTransformContext";
    private static final String CUSTOM_CONTEXT_CLASS = "com.gtnewhorizons.postea.api.CustomDataTransformContext";
    private static final String KEY = "fuzziperipherals:legacy_upgrades";
    private static final int VERSION = 1;

    private Map<Integer, Integer> turtleMap;
    private Map<Integer, Integer> pocketMap;
    private LegacyRuntimeContext runtime;

    @BeforeEach
    void requirePosteaRuntime() {
        Assumptions.assumeTrue(posteaPresent(), "Postea is not on the test runtime classpath");
        turtleMap = new HashMap<>();
        turtleMap.put(102, 402);
        turtleMap.put(108, 410);
        pocketMap = new HashMap<>();
        pocketMap.put(7, 21);
        pocketMap.put(8, 20);
        runtime = new LegacyRuntimeContext();
        runtime.registerLegacyItemId("ComputerCraft:CC-TurtleExpanded", 500);
        runtime.registerLegacyItemId("ComputerCraft:pocketComputer", 501);
    }

    @Test
    void keyVersionAndStackTransformGuards() throws Exception {
        Object transformer = newTransformer(true);
        assertEquals(KEY, invoke(transformer, "key"));
        assertEquals(VERSION, ((Number) invoke(transformer, "currentVersion")).intValue());
        assertNull(stackTransform(transformer, VERSION));

        try {
            stackTransform(transformer, VERSION + 1);
            fail("newer stored version must be rejected");
        } catch (InvocationTargetException e) {
            assertTrue(
                e.getCause()
                    .getMessage()
                    .contains("cannot downgrade"));
        }

        Consumer<NBTTagCompound> consumer = stackTransform(transformer, -1);
        assertNotNull(consumer);
        NBTTagCompound stringStack = stack("ComputerCraft:CC-TurtleExpanded", 500, turtleTag(102, 108));
        consumer.accept(stringStack);
        NBTTagCompound stringTag = stringStack.getCompoundTag("tag");
        assertEquals(402, stringTag.getShort("leftUpgrade"));
        assertEquals(410, stringTag.getShort("rightUpgrade"));

        NBTTagCompound numericPaired = stack(null, 500, turtleTag(108, 102));
        consumer.accept(numericPaired);
        assertEquals(
            410,
            numericPaired.getCompoundTag("tag")
                .getShort("leftUpgrade"));
        assertEquals(
            402,
            numericPaired.getCompoundTag("tag")
                .getShort("rightUpgrade"));

        NBTTagCompound pocket = stack(null, 501, pocketTag(8));
        consumer.accept(pocket);
        NBTTagCompound pocketTag = pocket.getCompoundTag("tag");
        assertEquals(20, pocketTag.getInteger("upgrade"));
        assertTrue(pocketTag.hasKey(LegacyUpgradeNbt.POCKET_UPGRADES_KEY));

        NBTTagCompound untouched = stack(null, 501, pocketTag(7));
        consumer.accept(untouched);
        assertEquals(
            21,
            untouched.getCompoundTag("tag")
                .getInteger("upgrade"));
    }

    @Test
    void transformChunkRewritesTileEntitiesAndNestedStacksAndHandlesVersions() throws Exception {
        Object transformer = newTransformer(true);
        Class<?> contextClass = Class.forName(CONTEXT_CLASS);
        Method transformChunk = transformer.getClass()
            .getMethod("transformChunk", contextClass);

        NBTTagCompound level = new NBTTagCompound();
        NBTTagList tiles = new NBTTagList();
        NBTTagCompound turtleTile = new NBTTagCompound();
        turtleTile.setString("id", "turtle");
        turtleTile.setInteger("x", 1);
        turtleTile.setInteger("y", 64);
        turtleTile.setInteger("z", 2);
        turtleTile.setInteger("leftUpgrade", 102);
        turtleTile.setInteger("rightUpgrade", 108);
        NBTTagList inventory = new NBTTagList();
        NBTTagCompound nested = stack(null, 500, turtleTag(108, 102));
        inventory.appendTag(nested);
        turtleTile.setTag("Items", inventory);
        tiles.appendTag(turtleTile);
        NBTTagCompound chest = new NBTTagCompound();
        chest.setString("id", "Chest");
        tiles.appendTag(chest);
        level.setTag("TileEntities", tiles);

        Object context = newContext(contextClass, level, -1);
        transformChunk.invoke(transformer, context);
        assertEquals(402, turtleTile.getInteger("leftUpgrade"));
        assertEquals(410, turtleTile.getInteger("rightUpgrade"));
        assertEquals(
            410,
            nested.getCompoundTag("tag")
                .getShort("leftUpgrade"));
        assertEquals(
            402,
            nested.getCompoundTag("tag")
                .getShort("rightUpgrade"));

        NBTTagCompound stampedLevel = new NBTTagCompound();
        NBTTagList stampedTiles = new NBTTagList();
        NBTTagCompound stampedTile = new NBTTagCompound();
        stampedTile.setString("id", "turtle");
        stampedTile.setInteger("leftUpgrade", 102);
        stampedTiles.appendTag(stampedTile);
        stampedLevel.setTag("TileEntities", stampedTiles);
        Object stampedContext = newContext(contextClass, stampedLevel, VERSION);
        transformChunk.invoke(transformer, stampedContext);
        assertEquals(102, stampedTile.getInteger("leftUpgrade"));

        NBTTagCompound newerLevel = new NBTTagCompound();
        NBTTagList newerTiles = new NBTTagList();
        NBTTagCompound newerTile = new NBTTagCompound();
        newerTile.setString("id", "turtle");
        newerTile.setInteger("leftUpgrade", 102);
        newerTiles.appendTag(newerTile);
        newerLevel.setTag("TileEntities", newerTiles);
        Object newerContext = newContext(contextClass, newerLevel, VERSION + 1);
        try {
            transformChunk.invoke(transformer, newerContext);
            fail("newer stored version must be rejected");
        } catch (InvocationTargetException e) {
            assertTrue(
                e.getCause()
                    .getMessage()
                    .contains("cannot downgrade"));
        }
        assertEquals(102, newerTile.getInteger("leftUpgrade"));
    }

    @Test
    void transformCustomDataRewritesStringIdStacksAndHonorsStoredVersion() throws Exception {
        Object transformer = newTransformer(true);
        Class<?> customContextClass = Class.forName(CUSTOM_CONTEXT_CLASS);
        Method transformCustomData = transformer.getClass()
            .getMethod("transformCustomData", customContextClass);
        Constructor<?> customCtor = customContextClass.getConstructor(String.class, NBTTagCompound.class, int.class);
        customCtor.setAccessible(true);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag("turtle", stack("ComputerCraft:CC-TurtleExpanded", 0, turtleTag(102, 108)));
        root.setTag("plain", stack("minecraft:stone", 0, new NBTTagCompound()));
        Object context = customCtor.newInstance("fuzziperipherals:test", root, -1);
        transformCustomData.invoke(transformer, context);
        assertEquals(
            402,
            root.getCompoundTag("turtle")
                .getCompoundTag("tag")
                .getShort("leftUpgrade"));
        assertFalse(
            root.getCompoundTag("plain")
                .getCompoundTag("tag")
                .hasKey("leftUpgrade"));
    }

    private Object newTransformer(boolean verbose) throws Exception {
        Class<?> type = Class.forName(TRANSFORMER_CLASS);
        Constructor<?> ctor = type
            .getDeclaredConstructor(Map.class, Map.class, LegacyRuntimeContext.class, boolean.class);
        ctor.setAccessible(true);
        return ctor.newInstance(turtleMap, pocketMap, runtime, verbose);
    }

    private static Object newContext(Class<?> contextClass, NBTTagCompound level, int storedVersion) throws Exception {
        Constructor<?> ctor = contextClass.getConstructor(
            Class.forName("net.minecraft.world.chunk.Chunk"),
            Class.forName("net.minecraft.world.World"),
            NBTTagCompound.class,
            int.class);
        ctor.setAccessible(true);
        return ctor.newInstance(null, null, level, storedVersion);
    }

    @SuppressWarnings("unchecked")
    private static Consumer<NBTTagCompound> stackTransform(Object transformer, int storedVersion) throws Exception {
        Method method = transformer.getClass()
            .getDeclaredMethod("stackTransform", int.class);
        method.setAccessible(true);
        return (Consumer<NBTTagCompound>) method.invoke(transformer, storedVersion);
    }

    private static Object invoke(Object target, String name) throws Exception {
        Method method = target.getClass()
            .getMethod(name);
        return method.invoke(target);
    }

    private static boolean posteaPresent() {
        try {
            Class.forName("com.gtnewhorizons.postea.api.VersionedStackTransformer");
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    private static NBTTagCompound stack(String stringId, int numericId, NBTTagCompound tag) {
        NBTTagCompound stack = new NBTTagCompound();
        if (stringId != null) {
            stack.setString("id", stringId);
        } else {
            stack.setShort("id", (short) numericId);
        }
        stack.setByte("Count", (byte) 1);
        stack.setShort("Damage", (short) 0);
        stack.setTag("tag", tag);
        return stack;
    }

    private static NBTTagCompound turtleTag(int left, int right) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("leftUpgrade", (short) left);
        tag.setShort("rightUpgrade", (short) right);
        return tag;
    }

    private static NBTTagCompound pocketTag(int upgrade) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("upgrade", upgrade);
        NBTTagList list = new NBTTagList();
        list.appendTag(new net.minecraft.nbt.NBTTagFloat(7f));
        list.appendTag(new net.minecraft.nbt.NBTTagFloat(999f));
        tag.setTag("upgrades", list);
        return tag;
    }
}
