package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

class NeuralModuleStorageCoverageTest {

    private static final Item TEST_ITEM = new Item() {};

    @Test
    void nullAndEmptyInputsAreSafe() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        NeuralModuleEntry entry = new NeuralModuleEntry("test:module", null, null);

        assertEquals(0, NeuralModuleStorage.serializedSize(null));
        assertFalse(NeuralModuleStorage.write(null, Collections.emptyList()));
        assertFalse(NeuralModuleStorage.write(stack, null));
        assertFalse(NeuralModuleStorage.write(stack, Collections.singletonList(null)));
        assertFalse(NeuralModuleStorage.install(null, entry));
        assertFalse(NeuralModuleStorage.install(stack, (NeuralModuleEntry) null));
        assertFalse(NeuralModuleStorage.install(stack, "bad id", null, null));
        assertFalse(NeuralModuleStorage.install(stack, (String) null, null, null));
        assertFalse(NeuralModuleStorage.add(stack, null));
        assertFalse(NeuralModuleStorage.remove(null, "test:module"));
        assertFalse(NeuralModuleStorage.remove(stack, "bad id"));
        assertFalse(NeuralModuleStorage.setData(null, "test:module", null));
        assertFalse(NeuralModuleStorage.setData(stack, "bad id", null));
        assertNull(NeuralModuleStorage.find(stack, "bad id"));
        assertFalse(NeuralModuleStorage.hasModule(stack, "bad id"));
        assertTrue(NeuralModuleStorage.clear(stack));
        assertTrue(
            NeuralModuleStorage.getEntries(stack)
                .isEmpty());
        assertTrue(
            NeuralModuleStorage.listModuleIds(stack)
                .isEmpty());
        assertEquals(
            0,
            NeuralModuleStorage.getEntries(stack)
                .size());
    }

    @Test
    void schemaWithoutSlotsAndUnsupportedContainersAreHandled() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        NBTTagCompound outer = new NBTTagCompound();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound modules = new NBTTagCompound();
        modules.setInteger(NeuralModuleStorage.SCHEMA_TAG, NeuralModuleStorage.SCHEMA_VERSION);
        root.setTag(NeuralNbt.MODULES_TAG, modules);
        outer.setTag(NeuralNbt.ROOT_TAG, root);
        stack.setTagCompound(outer);

        assertTrue(NeuralModuleStorage.isSupportedSchema(stack));
        assertFalse(NeuralModuleStorage.isUnsupportedSchema(stack));
        assertTrue(
            NeuralModuleStorage.readEntries(stack)
                .isEmpty());
        assertNull(NeuralModuleStorage.getEntry(stack, "test:module"));
        assertFalse(NeuralModuleStorage.removeModule(stack, "test:module"));
        assertFalse(NeuralModuleStorage.setData(stack, "test:module", null));

        stack.getTagCompound()
            .getCompoundTag(NeuralNbt.ROOT_TAG)
            .setString(NeuralNbt.MODULES_TAG, "not-compound");
        assertFalse(NeuralModuleStorage.isSupportedSchema(stack));
        assertTrue(NeuralModuleStorage.isUnsupportedSchema(stack));
        assertFalse(NeuralModuleStorage.updateData(stack, "test:module", null));
        assertFalse(NeuralModuleStorage.remove(stack, "test:module"));
        assertFalse(NeuralModuleStorage.install(stack, "test:module", null, null));
    }

    @Test
    void entryAliasesAndStackRoundTrip() {
        registerTestItem();
        ItemStack moduleStack = new ItemStack(TEST_ITEM);
        NBTTagCompound data = new NBTTagCompound();
        data.setString("value", "entry");
        NeuralModuleEntry entry = new NeuralModuleEntry("test:entry", moduleStack, data);

        assertEquals("test:entry", entry.getId());
        assertNotNull(entry.getStack());
        assertNotNull(entry.getModuleStack());
        assertNotNull(entry.getStackNbt());
        assertEquals(
            "entry",
            entry.getData()
                .getString("value"));
        NeuralModuleEntry clearedStack = entry.withStack(null);
        assertNull(clearedStack.getStack());
        assertNull(clearedStack.getStackNbt());
        NeuralModuleEntry raw = NeuralModuleEntry.fromRaw("test:raw", null, data);
        assertNull(raw.getStack());
        assertNotNull(raw.getData());
        NeuralModuleEntry noId = NeuralModuleEntry.fromRaw(null, null, null);
        assertFalse(
            noId.toNbt()
                .hasKey("id"));
    }

    @Test
    void storageAliasesInstallUpdateAndRemove() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        NBTTagCompound data = new NBTTagCompound();
        data.setString("value", "initial");
        assertTrue(NeuralModuleStorage.install(stack, "test:alias", null, data));
        assertTrue(NeuralModuleStorage.add(stack, new NeuralModuleEntry("test:second", null, null)));
        assertEquals(
            2,
            NeuralModuleStorage.getEntries(stack)
                .size());
        assertEquals(
            2,
            NeuralModuleStorage.listModuleIds(stack)
                .size());
        assertNotNull(NeuralModuleStorage.getEntry(stack, "test:alias"));
        assertTrue(NeuralModuleStorage.hasModule(stack, "test:second"));

        NBTTagCompound updated = new NBTTagCompound();
        updated.setString("value", "updated");
        assertTrue(NeuralModuleStorage.updateData(stack, "test:alias", updated));
        assertEquals(
            "updated",
            NeuralModuleStorage.getData(stack, "test:alias")
                .getString("value"));

        assertTrue(NeuralModuleStorage.removeModule(stack, "test:second"));
        assertEquals(Collections.singletonList("test:alias"), NeuralModuleStorage.listModules(stack));
        assertTrue(NeuralModuleStorage.remove(stack, "test:alias"));
        assertNull(NeuralModuleStorage.getData(stack, "test:alias"));
        assertTrue(NeuralModuleStorage.clear(stack));
    }

    @Test
    void invalidEntryDataAndInvalidIdsAreRejectedAtomically() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        NBTTagCompound original = new NBTTagCompound();
        original.setString("value", "kept");
        assertTrue(NeuralModuleStorage.install(stack, "test:valid", null, original));

        NeuralModuleEntry invalidId = new NeuralModuleEntry("bad id", null, null);
        assertFalse(NeuralModuleStorage.write(stack, Collections.singletonList(invalidId)));
        assertEquals(Collections.singletonList("test:valid"), NeuralModuleStorage.listModules(stack));
        assertEquals(
            "kept",
            NeuralModuleStorage.getData(stack, "test:valid")
                .getString("value"));

        NBTTagCompound oversized = new NBTTagCompound();
        oversized.setString("value", repeat('x', Config.neuralMaxModuleDataBytes + 128));
        assertFalse(NeuralModuleStorage.setData(stack, "test:valid", oversized));
        assertEquals(
            "kept",
            NeuralModuleStorage.getData(stack, "test:valid")
                .getString("value"));
        assertNotNull(NeuralModuleStorage.getData(stack, "test:valid"));
    }

    private static void registerTestItem() {
        if (Item.getIdFromItem(TEST_ITEM) > 0) {
            return;
        }
        try {
            java.lang.reflect.Method addRaw = Item.itemRegistry.getClass()
                .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
            addRaw.setAccessible(true);
            addRaw.invoke(Item.itemRegistry, 281, "fuzziperipherals:test_item_coverage", TEST_ITEM);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not register test item: " + e + " cause=" + e.getCause(), e);
        }
    }

    private static String repeat(char c, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            builder.append(c);
        }
        return builder.toString();
    }
}
