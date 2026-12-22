package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

class NeuralModuleStorageTest {

    private static final String ID_A = "fuzziperipherals:module_a";
    private static final String ID_B = "fuzziperipherals:module_b";
    private static final Item TEST_ITEM = new Item() {};

    private int oldMaxModules;
    private int oldMaxDataBytes;

    @BeforeEach
    void setUp() {
        registerTestItem();
        oldMaxModules = Config.neuralMaxModules;
        oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        Config.neuralMaxModules = 5;
        Config.neuralMaxModuleDataBytes = 4096;
    }

    @AfterEach
    void tearDown() {
        Config.neuralMaxModules = oldMaxModules;
        Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
    }

    @Test
    void absentModulesAreSafeAndInert() {
        ItemStack stack = stack();
        assertTrue(
            NeuralModuleStorage.readEntries(stack)
                .isEmpty());
        assertTrue(
            NeuralModuleStorage.listModules(stack)
                .isEmpty());
        assertFalse(NeuralModuleStorage.hasModule(stack, ID_A));
        assertNull(NeuralModuleStorage.find(stack, ID_A));
        assertNull(NeuralModuleStorage.getData(stack, ID_A));
        assertNull(NeuralModuleStorage.getData(null, ID_A));
        assertFalse(NeuralModuleStorage.remove(stack, ID_A));
        assertFalse(NeuralModuleStorage.setData(stack, ID_A, data("x")));
        assertFalse(NeuralModuleStorage.isSupportedSchema(stack));
        assertFalse(NeuralModuleStorage.isUnsupportedSchema(stack));
        assertFalse(NeuralModuleStorage.install(null, ID_A, null, null));
        assertFalse(NeuralModuleStorage.remove(null, ID_A));
        assertFalse(NeuralModuleStorage.write(null, new ArrayList<NeuralModuleEntry>()));
    }

    @Test
    void roundTripsOrderedEntriesWithOptionalStackAndDataAndDefensiveCopies() {
        ItemStack neural = stack();
        ItemStack moduleStack = moduleStack("custom-name");
        NBTTagCompound data = data("first");
        NeuralModuleEntry first = new NeuralModuleEntry(ID_A, moduleStack, data);
        NeuralModuleEntry second = new NeuralModuleEntry(ID_B, null, null);

        assertTrue(NeuralModuleStorage.write(neural, Arrays.asList(first, second)));
        assertEquals(Arrays.asList(ID_A, ID_B), NeuralModuleStorage.listModules(neural));
        assertTrue(NeuralModuleStorage.isSupportedSchema(neural));

        NeuralModuleEntry storedFirst = NeuralModuleStorage.find(neural, ID_A);
        assertNotNull(storedFirst);
        assertEquals(ID_A, storedFirst.getId());
        assertEquals(
            "first",
            storedFirst.getData()
                .getString("value"));
        ItemStack loadedStack = storedFirst.getStack();
        assertNotNull(loadedStack);
        assertEquals(
            moduleStack.getTagCompound()
                .getString("custom"),
            loadedStack.getTagCompound()
                .getString("custom"));
        assertNotNull(storedFirst.getStackNbt());

        storedFirst.getData()
            .setString("value", "mutated-copy");
        assertEquals(
            "first",
            NeuralModuleStorage.getData(neural, ID_A)
                .getString("value"));

        NeuralModuleEntry storedSecond = NeuralModuleStorage.find(neural, ID_B);
        assertNotNull(storedSecond);
        assertNull(storedSecond.getStack());
        assertNull(storedSecond.getData());

        data.setString("value", "mutated-input");
        assertEquals(
            "first",
            NeuralModuleStorage.getData(neural, ID_A)
                .getString("value"));
    }

    @Test
    void enforcesOrderedMaxModulesAndRejectsExcessAtomically() {
        Config.neuralMaxModules = 2;
        ItemStack stack = stack();
        assertTrue(NeuralModuleStorage.install(stack, new NeuralModuleEntry("test:a", null, null)));
        assertTrue(NeuralModuleStorage.install(stack, new NeuralModuleEntry("test:b", null, null)));
        String before = modulesNbtString(stack);

        assertFalse(NeuralModuleStorage.install(stack, new NeuralModuleEntry("test:c", null, null)));
        assertEquals(before, modulesNbtString(stack));
        assertEquals(Arrays.asList("test:a", "test:b"), NeuralModuleStorage.listModules(stack));

        assertFalse(
            NeuralModuleStorage.write(
                stack,
                Arrays.asList(
                    new NeuralModuleEntry("test:a", null, null),
                    new NeuralModuleEntry("test:b", null, null),
                    new NeuralModuleEntry("test:c", null, null))));
        assertEquals(before, modulesNbtString(stack));
    }

    @Test
    void readSkipsExcessAndMalformedEntriesButPreservesValidOnes() {
        ItemStack stack = stackWithRawModules(rawModulesWithMalformedEntries());
        Config.neuralMaxModules = 2;

        assertEquals(Arrays.asList("test:valid1", "test:valid2"), NeuralModuleStorage.listModules(stack));
        assertFalse(NeuralModuleStorage.hasModule(stack, "test:oversized"));
        assertFalse(NeuralModuleStorage.hasModule(stack, "test:duplicate"));
        assertFalse(NeuralModuleStorage.hasModule(stack, "test:valid3"));
        assertEquals(
            "ok",
            NeuralModuleStorage.getData(stack, "test:valid1")
                .getString("v"));

        Config.neuralMaxModules = 5;
        assertEquals(
            Arrays.asList("test:valid1", "test:valid2", "test:valid3"),
            NeuralModuleStorage.listModules(stack));
    }

    @Test
    void invalidIdsAndDuplicatesAreRejectedOnWriteWithoutMutation() {
        ItemStack stack = stack();
        assertTrue(NeuralModuleStorage.install(stack, new NeuralModuleEntry(ID_A, null, null)));
        String before = modulesNbtString(stack);

        for (String invalid : new String[] { null, "", "no_namespace", ":path", "ns:", "BAD:id", "a:b c", "a:b\n",
            "test:" + repeat('a', NeuralModuleId.MAX_LENGTH) }) {
            assertFalse(NeuralModuleStorage.install(stack, new NeuralModuleEntry(invalid, null, null)));
            assertFalse(
                NeuralModuleStorage.write(
                    stack,
                    Arrays
                        .asList(new NeuralModuleEntry(ID_A, null, null), new NeuralModuleEntry(invalid, null, null))));
        }
        assertEquals(before, modulesNbtString(stack));

        assertFalse(NeuralModuleStorage.install(stack, new NeuralModuleEntry(ID_A, null, data("duplicate"))));
        assertFalse(
            NeuralModuleStorage.write(
                stack,
                Arrays.asList(new NeuralModuleEntry(ID_A, null, null), new NeuralModuleEntry(ID_A, null, null))));
        assertEquals(before, modulesNbtString(stack));
        assertNull(NeuralModuleStorage.getData(stack, ID_A));
    }

    @Test
    void unknownNewerOrMissingSchemaIsInertAndPreserved() {
        for (int schema : new int[] { 2, 99, -1 }) {
            ItemStack stack = stack();
            NBTTagCompound modules = new NBTTagCompound();
            modules.setInteger("schema", schema);
            NBTTagList slots = new NBTTagList();
            slots.appendTag(new NeuralModuleEntry("test:valid", null, data("v")).toNbt());
            modules.setTag("slots", slots);
            setRawModules(stack, modules);
            String before = rawModulesString(stack);

            assertTrue(NeuralModuleStorage.isUnsupportedSchema(stack));
            assertFalse(NeuralModuleStorage.isSupportedSchema(stack));
            assertTrue(
                NeuralModuleStorage.readEntries(stack)
                    .isEmpty());
            assertTrue(
                NeuralModuleStorage.listModules(stack)
                    .isEmpty());
            assertFalse(NeuralModuleStorage.hasModule(stack, "test:valid"));
            assertNull(NeuralModuleStorage.find(stack, "test:valid"));
            assertNull(NeuralModuleStorage.getData(stack, "test:valid"));
            assertFalse(NeuralModuleStorage.install(stack, new NeuralModuleEntry(ID_A, null, null)));
            assertFalse(NeuralModuleStorage.remove(stack, "test:valid"));
            assertFalse(NeuralModuleStorage.setData(stack, "test:valid", data("new")));
            assertFalse(NeuralModuleStorage.write(stack, new ArrayList<NeuralModuleEntry>()));
            assertFalse(NeuralModuleStorage.clear(stack));
            assertEquals(before, rawModulesString(stack), "unsupported schema must not be overwritten");
        }

        ItemStack missingSchema = stack();
        NBTTagCompound modules = new NBTTagCompound();
        modules.setString("other", "keep");
        setRawModules(missingSchema, modules);
        String before = rawModulesString(missingSchema);
        assertTrue(NeuralModuleStorage.isUnsupportedSchema(missingSchema));
        assertFalse(NeuralModuleStorage.install(missingSchema, ID_A, null, null));
        assertFalse(NeuralModuleStorage.clear(missingSchema));
        assertEquals(before, rawModulesString(missingSchema));

        ItemStack wrongType = stack();
        NBTTagCompound root = new NBTTagCompound();
        root.setString(NeuralNbt.MODULES_TAG, "legacy");
        outer(root, wrongType);
        assertTrue(NeuralModuleStorage.isUnsupportedSchema(wrongType));
        assertFalse(NeuralModuleStorage.install(wrongType, ID_A, null, null));
        assertEquals(
            "legacy",
            NeuralNbt.getRoot(wrongType)
                .getString(NeuralNbt.MODULES_TAG));
    }

    @Test
    void oversizedDataIsRejectedAtomicallyAndBoundaryAccepted() {
        ItemStack stack = stack();
        assertTrue(NeuralModuleStorage.install(stack, new NeuralModuleEntry(ID_A, null, data("small"))));
        String before = modulesNbtString(stack);

        NBTTagCompound oversized = new NBTTagCompound();
        oversized.setString("blob", repeat('x', 500));
        assertTrue(NeuralModuleStorage.serializedSize(oversized) > 256);
        Config.neuralMaxModuleDataBytes = 256;
        assertFalse(NeuralModuleStorage.setData(stack, ID_A, oversized));
        assertEquals(before, modulesNbtString(stack));
        assertEquals(
            "small",
            NeuralModuleStorage.getData(stack, ID_A)
                .getString("value"));
        assertFalse(NeuralModuleStorage.install(stack, ID_B, null, oversized));
        assertFalse(
            NeuralModuleStorage.write(
                stack,
                Arrays.asList(new NeuralModuleEntry(ID_A, null, oversized), new NeuralModuleEntry(ID_B, null, null))));
        assertEquals(before, modulesNbtString(stack));

        NBTTagCompound boundary = new NBTTagCompound();
        boundary.setString("value", "boundary-value");
        int size = NeuralModuleStorage.serializedSize(boundary);
        Config.neuralMaxModuleDataBytes = size;
        assertTrue(NeuralModuleStorage.setData(stack, ID_A, boundary));
        assertEquals(
            "boundary-value",
            NeuralModuleStorage.getData(stack, ID_A)
                .getString("value"));

        Config.neuralMaxModuleDataBytes = size - 1;
        String afterBoundary = modulesNbtString(stack);
        assertFalse(NeuralModuleStorage.setData(stack, ID_A, boundary));
        assertEquals(afterBoundary, modulesNbtString(stack));
    }

    @Test
    void removePrunesEntryAndDataWithoutTouchingOthersAndRemovesEmptyTag() {
        ItemStack stack = stack();
        NeuralNbt.setLabel(stack, "keep-label");
        ItemStack moduleStack = moduleStack("keep-stack");
        assertTrue(
            NeuralModuleStorage.write(
                stack,
                Arrays.asList(
                    new NeuralModuleEntry(ID_A, moduleStack, data("a")),
                    new NeuralModuleEntry(ID_B, null, data("b")))));
        String beforeUnknown = modulesNbtString(stack);
        assertFalse(NeuralModuleStorage.remove(stack, "test:missing"));
        assertEquals(beforeUnknown, modulesNbtString(stack));

        assertTrue(NeuralModuleStorage.remove(stack, ID_A));
        assertEquals(Arrays.asList(ID_B), NeuralModuleStorage.listModules(stack));
        assertNull(NeuralModuleStorage.find(stack, ID_A));
        assertNull(NeuralModuleStorage.getData(stack, ID_A));
        assertEquals(
            "b",
            NeuralModuleStorage.getData(stack, ID_B)
                .getString("value"));

        assertTrue(NeuralModuleStorage.remove(stack, ID_B));
        assertNull(NeuralNbt.getModules(stack));
        assertTrue(
            NeuralModuleStorage.readEntries(stack)
                .isEmpty());
        assertEquals("keep-label", NeuralNbt.getLabel(stack));

        assertTrue(NeuralModuleStorage.install(stack, ID_A, moduleStack, data("again")));
        assertTrue(NeuralModuleStorage.remove(stack, ID_A));
        assertNull(NeuralNbt.getModules(stack));
    }

    @Test
    void dataSurvivesItemCopyDropRestartAndComputerRecreation() {
        ItemStack original = stack();
        ItemStack moduleStack = moduleStack("persisted");
        assertTrue(NeuralModuleStorage.install(original, ID_A, moduleStack, data("persisted-data")));

        ItemStack copied = original.copy();
        assertEquals(Arrays.asList(ID_A), NeuralModuleStorage.listModules(copied));
        assertEquals(
            "persisted-data",
            NeuralModuleStorage.getData(copied, ID_A)
                .getString("value"));
        ItemStack copiedStack = NeuralModuleStorage.find(copied, ID_A)
            .getStack();
        assertNotNull(copiedStack);
        assertEquals(
            moduleStack.getTagCompound()
                .getString("custom"),
            copiedStack.getTagCompound()
                .getString("custom"));

        assertTrue(NeuralModuleStorage.setData(copied, ID_A, data("updated")));
        assertEquals(
            "updated",
            NeuralModuleStorage.getData(copied, ID_A)
                .getString("value"));
        assertEquals(
            "persisted-data",
            NeuralModuleStorage.getData(original, ID_A)
                .getString("value"));

        assertTrue(NeuralModuleStorage.write(copied, new ArrayList<NeuralModuleEntry>()));
        assertNull(NeuralNbt.getModules(copied));
    }

    @Test
    void rawMalformedDataWithWrongTypeAndInvalidStackAreSkipped() {
        ItemStack stack = stack();
        NBTTagCompound modules = new NBTTagCompound();
        modules.setInteger("schema", 1);
        NBTTagList slots = new NBTTagList();

        NBTTagCompound wrongStackType = new NBTTagCompound();
        wrongStackType.setString("id", "test:wrongstack");
        wrongStackType.setString("stack", "not-a-compound");
        slots.appendTag(wrongStackType);

        NBTTagCompound invalidStack = new NBTTagCompound();
        invalidStack.setString("id", "test:invalidstack");
        NBTTagCompound stackTag = new NBTTagCompound();
        stackTag.setInteger("id", 999999);
        invalidStack.setTag("stack", stackTag);
        slots.appendTag(invalidStack);

        NBTTagCompound wrongDataType = new NBTTagCompound();
        wrongDataType.setString("id", "test:wrongdata");
        wrongDataType.setString("data", "not-a-compound");
        slots.appendTag(wrongDataType);

        modules.setTag("slots", slots);
        setRawModules(stack, modules);

        assertTrue(
            NeuralModuleStorage.readEntries(stack)
                .isEmpty());
        String before = rawModulesString(stack);
        assertFalse(NeuralModuleStorage.remove(stack, "test:invalidstack"));
        assertEquals(before, rawModulesString(stack));
        assertFalse(
            NeuralModuleStorage.write(
                stack,
                Arrays.asList(
                    new NeuralModuleEntry("test:new", null, null),
                    new NeuralModuleEntry("test:bad id", null, null))));
        assertEquals(before, rawModulesString(stack));

        ItemStack primitiveSlots = stack();
        NBTTagCompound primitiveModules = new NBTTagCompound();
        primitiveModules.setInteger("schema", 1);
        NBTTagList primitiveList = new NBTTagList();
        primitiveList.appendTag(new net.minecraft.nbt.NBTTagString("not-a-compound"));
        primitiveModules.setTag("slots", primitiveList);
        setRawModules(primitiveSlots, primitiveModules);
        assertTrue(
            NeuralModuleStorage.readEntries(primitiveSlots)
                .isEmpty());
        assertTrue(NeuralModuleStorage.isSupportedSchema(primitiveSlots));
    }

    private static NBTTagCompound rawModulesWithMalformedEntries() {
        NBTTagCompound modules = new NBTTagCompound();
        modules.setInteger("schema", 1);
        NBTTagList slots = new NBTTagList();
        slots.appendTag(new NBTTagCompound());

        NBTTagCompound valid1 = new NBTTagCompound();
        valid1.setString("id", "test:valid1");
        NBTTagCompound data1 = new NBTTagCompound();
        data1.setString("v", "ok");
        valid1.setTag("data", data1);
        slots.appendTag(valid1);

        NBTTagCompound duplicate = new NBTTagCompound();
        duplicate.setString("id", "test:valid1");
        slots.appendTag(duplicate);

        NBTTagCompound invalidId = new NBTTagCompound();
        invalidId.setString("id", "Bad Id");
        slots.appendTag(invalidId);

        NBTTagCompound oversized = new NBTTagCompound();
        oversized.setString("id", "test:oversized");
        NBTTagCompound big = new NBTTagCompound();
        big.setString("v", repeat('x', 5000));
        oversized.setTag("data", big);
        slots.appendTag(oversized);

        NBTTagCompound valid2 = new NBTTagCompound();
        valid2.setString("id", "test:valid2");
        slots.appendTag(valid2);

        NBTTagCompound valid3 = new NBTTagCompound();
        valid3.setString("id", "test:valid3");
        slots.appendTag(valid3);

        modules.setTag("slots", slots);
        return modules;
    }

    private static void registerTestItem() {
        if (Item.getIdFromItem(TEST_ITEM) > 0) {
            return;
        }
        try {
            java.lang.reflect.Method addRaw = Item.itemRegistry.getClass()
                .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
            addRaw.setAccessible(true);
            addRaw.invoke(Item.itemRegistry, 280, "fuzziperipherals:test_item", TEST_ITEM);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not register test item: " + e + " cause=" + e.getCause(), e);
        }
    }

    private static ItemStack stack() {
        return new ItemStack(new ItemNeuralInterface());
    }

    private static ItemStack moduleStack(String custom) {
        ItemStack stack = new ItemStack(TEST_ITEM);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("custom", custom);
        stack.setTagCompound(tag);
        return stack;
    }

    private static NBTTagCompound data(String value) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("value", value);
        return data;
    }

    private static ItemStack stackWithRawModules(NBTTagCompound modules) {
        ItemStack stack = stack();
        setRawModules(stack, modules);
        return stack;
    }

    private static void setRawModules(ItemStack stack, NBTTagCompound modules) {
        NBTTagCompound root = new NBTTagCompound();
        root.setTag(NeuralNbt.MODULES_TAG, modules);
        outer(root, stack);
    }

    private static void outer(NBTTagCompound root, ItemStack stack) {
        NBTTagCompound outer = new NBTTagCompound();
        outer.setTag(NeuralNbt.ROOT_TAG, root);
        stack.setTagCompound(outer);
    }

    private static String modulesNbtString(ItemStack stack) {
        NBTTagCompound modules = NeuralNbt.getModules(stack);
        return modules == null ? "<absent>" : modules.toString();
    }

    private static String rawModulesString(ItemStack stack) {
        NBTTagCompound root = NeuralNbt.getRoot(stack);
        return root == null ? "<no-root>"
            : root.getTag(NeuralNbt.MODULES_TAG)
                .toString();
    }

    private static String repeat(char c, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            builder.append(c);
        }
        return builder.toString();
    }
}
