package com.mrfuzzihead.fuzziperipherals.compat.postea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyNbt.RackModuleEntry;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyNbt.RackModuleKind;

class LegacyRuntimeContextTest {

    private static final Item ITEM_A = register("fuzziperipherals:runtime_test_a", 330);
    private static final Item ITEM_B = register("fuzziperipherals:runtime_test_b", 331);
    private static final Item LIVE_TURTLE = register("ComputerCraft:CC-Turtle", 340);
    private static final Item LIVE_TURTLE_EXPANDED = register("ComputerCraft:CC-TurtleExpanded", 341);
    private static final Item LIVE_TURTLE_ADVANCED = register("ComputerCraft:CC-TurtleAdvanced", 342);
    private static final Item LIVE_POCKET = register("ComputerCraft:pocketComputer", 343);

    private LegacyRuntimeContext context;

    @BeforeEach
    void setUp() {
        context = new LegacyRuntimeContext();
        context.clearTestState();
    }

    @Test
    void blockAndItemIdsIgnoreNegativeResolversAndReplacePreviousIds() {
        context.registerLegacyBlockId("old:block", 1200);
        assertEquals(Integer.valueOf(1200), context.legacyBlockId("old:block"));
        context.registerLegacyBlockId("old:block", 1300);
        assertEquals(Integer.valueOf(1300), context.legacyBlockId("old:block"));
        context.registerLegacyBlockId("old:block", -1);
        assertNull(context.legacyBlockId("old:block"));

        context.registerLegacyItemId("old:item", 2200);
        assertEquals(Integer.valueOf(2200), context.legacyItemId("old:item"));
        context.registerLegacyItemId("old:item", -1);
        assertNull(context.legacyItemId("old:item"));
    }

    @Test
    void namedResolverUsesTargetMappingAndPreservesOrForcesMeta() {
        context.registerTargetItem("old:tool", ITEM_A, 0, true);
        context.registerTargetItem("old:block", ITEM_B, 0, false);

        ItemStack preserved = context.itemResolver()
            .resolveNamed("old:tool", 1);
        assertNotNull(preserved);
        assertEquals(ITEM_A, preserved.getItem());
        assertEquals(1, preserved.getItemDamage());

        ItemStack forced = context.itemResolver()
            .resolveNamed("old:block", 3);
        assertNotNull(forced);
        assertEquals(ITEM_B, forced.getItem());
        assertEquals(0, forced.getItemDamage());
        assertNull(
            context.itemResolver()
                .resolveNamed("missing:item", 0));
    }

    @Test
    void legacyNumericResolverUsesWorldResolvedIdsAndRejectsConflicts() {
        context.registerTargetItem("old:card", ITEM_A, 0, true);
        context.registerLegacyItemId("old:card", 2200);
        ItemStack card = context.itemResolver()
            .resolveLegacyId(2200, 1);
        assertNotNull(card);
        assertEquals(ITEM_A, card.getItem());
        assertEquals(1, card.getItemDamage());
        assertNull(
            context.itemResolver()
                .resolveLegacyId(2201, 0));

        context.registerTargetItem("old:other", ITEM_B, 0, false);
        context.registerLegacyItemId("old:other", 2200);
        assertNull(
            context.itemResolver()
                .resolveLegacyId(2200, 0),
            "two different legacy names sharing one id must not be guessed");
    }

    @Test
    void rackModulesUseCapturedBlockIdsAndDropAmbiguousIds() {
        context
            .registerRackDescriptor("old:sensor", RackModuleKind.SENSOR, new ItemStack(ITEM_A, 1, 0), "playerSensor");
        context.registerRackDescriptor(
            "old:interface",
            RackModuleKind.PLAYER_INTERFACE,
            new ItemStack(ITEM_B, 1, 0),
            "playerInterfacePPP");
        context.registerLegacyBlockId("old:sensor", 4100);
        context.registerLegacyBlockId("old:interface", 4200);
        Map<Integer, RackModuleEntry> modules = context.rackModules();
        assertEquals(2, modules.size());
        assertEquals(RackModuleKind.SENSOR, modules.get(4100).kind);
        assertEquals("playerSensor", modules.get(4100).legacyChildTypeKey);
        assertEquals(ITEM_B, modules.get(4200).displayStack.getItem());

        context.registerRackDescriptor(
            "old:duplicate",
            RackModuleKind.ENVIRONMENT_SENSOR,
            new ItemStack(ITEM_B, 1, 0),
            "environmentScanner");
        context.registerLegacyBlockId("old:duplicate", 4200);
        Map<Integer, RackModuleEntry> ambiguous = context.rackModules();
        assertFalse(ambiguous.containsKey(4200));
        assertTrue(ambiguous.containsKey(4100));
    }

    @Test
    void computerCraftItemIdsComeFromRegisteredNames() {
        context.registerLegacyItemId("ComputerCraft:CC-Turtle", 5000);
        context.registerLegacyItemId("ComputerCraft:CC-TurtleExpanded", 5001);
        context.registerLegacyItemId("ComputerCraft:CC-TurtleAdvanced", 5002);
        context.registerLegacyItemId("ComputerCraft:pocketComputer", 5003);
        assertTrue(
            context.currentTurtleItemIds()
                .contains(5000));
        assertTrue(
            context.currentTurtleItemIds()
                .contains(5001));
        assertTrue(
            context.currentTurtleItemIds()
                .contains(5002));
        assertTrue(
            context.currentPocketItemIds()
                .contains(5003));
        assertFalse(
            context.currentPocketItemIds()
                .contains(5000));
    }

    @Test
    void computerCraftItemIdsIncludeLiveRegistryIds() {
        assertEquals(340, Item.getIdFromItem(LIVE_TURTLE));
        assertTrue(
            context.currentTurtleItemIds()
                .contains(340));
        assertTrue(
            context.currentTurtleItemIds()
                .contains(341));
        assertTrue(
            context.currentTurtleItemIds()
                .contains(342));
        assertTrue(
            context.currentPocketItemIds()
                .contains(343));
        assertTrue(
            context.currentTurtleItemIds()
                .containsAll(java.util.Arrays.asList(340, 341, 342)));
        assertFalse(
            context.currentPocketItemIds()
                .contains(340));
    }

    @Test
    void registrationNullGuardsAndLookupNullsAreIgnored() {
        context.registerLegacyBlockId(null, 1);
        context.registerLegacyItemId(null, 2);
        context.registerTargetItem(null, ITEM_A, 0, true);
        context.registerTargetItem("old:nullItem", null, 0, true);
        context.registerRackDescriptor(null, RackModuleKind.SENSOR, new ItemStack(ITEM_A, 1, 0), "a");
        context.registerRackDescriptor("old:nullKind", null, new ItemStack(ITEM_A, 1, 0), "a");
        context.registerRackDescriptor("old:nullDisplay", RackModuleKind.SENSOR, null, "a");
        assertNull(context.legacyBlockId(null));
        assertNull(context.legacyItemId(null));
        assertNull(
            context.itemResolver()
                .resolveNamed(null, 0));
        assertNull(
            context.itemResolver()
                .resolveNamed("", 0));
        ItemStack live = context.itemResolver()
            .resolveNamed("fuzziperipherals:runtime_test_a", 0);
        if (live != null) {
            assertEquals(ITEM_A, live.getItem());
        }

        context.registerLegacyItemId("old:noTarget", 6000);
        assertNull(
            context.itemResolver()
                .resolveLegacyId(6000, 0));
        context.registerLegacyItemId("ComputerCraft:CC-Turtle", 0);
        assertFalse(
            context.currentTurtleItemIds()
                .contains(0));
        context.registerLegacyBlockId("old:block", 1);
        context.clearTestState();
        assertNull(context.legacyBlockId("old:block"));
        assertNull(context.legacyItemId("ComputerCraft:CC-Turtle"));
    }

    @Test
    void sameRackDescriptorIsKeptAndUnmappedDescriptorIsSkipped() {
        context.registerRackDescriptor("old:unmapped", RackModuleKind.SENSOR, new ItemStack(ITEM_A, 1, 0), "a");
        context.registerRackDescriptor("old:first", RackModuleKind.SENSOR, new ItemStack(ITEM_A, 1, 0), "first");
        context.registerLegacyBlockId("old:first", 7000);
        context.registerRackDescriptor("old:second", RackModuleKind.SENSOR, new ItemStack(ITEM_A, 1, 0), "second");
        context.registerLegacyBlockId("old:second", 7000);
        Map<Integer, RackModuleEntry> same = context.rackModules();
        assertEquals(1, same.size());
        assertEquals(RackModuleKind.SENSOR, same.get(7000).kind);
        assertTrue(
            "first".equals(same.get(7000).legacyChildTypeKey) || "second".equals(same.get(7000).legacyChildTypeKey));

        context.registerRackDescriptor("old:differentMeta", RackModuleKind.SENSOR, new ItemStack(ITEM_A, 1, 1), "diff");
        context.registerLegacyBlockId("old:differentMeta", 7000);
        assertFalse(
            context.rackModules()
                .containsKey(7000));
    }

    private static Item register(String name, int id) {
        Item item = new Item().setUnlocalizedName(name.replace(':', '_'));
        try {
            java.lang.reflect.Method addRaw = Item.itemRegistry.getClass()
                .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
            addRaw.setAccessible(true);
            addRaw.invoke(Item.itemRegistry, id, name, item);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not register test item " + name, e);
        }
        return item;
    }
}
