package com.mrfuzzihead.fuzziperipherals.content.pocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.pocket.IPocketAccess;
import dan200.computercraft.api.pocket.IPocketUpgrade;
import dan200.computercraft.shared.pocket.PocketUpgrades;
import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

class PocketContainerTest {

    private static final Item CONTAINER_ITEM = new Item();
    private static final Item UPGRADE_ITEM = new Item();
    private static final TestUpgrade TEST_UPGRADE = new TestUpgrade();

    @BeforeAll
    static void registerTestUpgrade() {
        if (PocketUpgrades.getUpgrade(TEST_UPGRADE.getUpgradeID()) == null) {
            PocketUpgrades.register(TEST_UPGRADE);
        }
    }

    @Test
    void recipeInstallsContainerAndAddsUpgrades() {
        ItemStack computer = new ItemStack(new ItemPocketComputer());
        InventoryCrafting inventory = crafting(computer, new ItemStack(CONTAINER_ITEM));
        PocketContainerRecipe recipe = new PocketContainerRecipe(new ItemStack(CONTAINER_ITEM));
        ItemStack installed = recipe.getCraftingResult(inventory);
        assertNotNull(installed);
        assertEquals(
            PocketContainerUpgrade.UPGRADE_ID,
            installed.getTagCompound()
                .getInteger("upgrade"));

        InventoryCrafting add = crafting(installed, new ItemStack(UPGRADE_ITEM));
        ItemStack added = recipe.getCraftingResult(add);
        assertNotNull(added);
        assertTrue(
            PocketContainerNbt.get(added)
                .contains(TEST_UPGRADE.getUpgradeID()));
        assertNull(recipe.getCraftingResult(crafting(added, new ItemStack(UPGRADE_ITEM))));
        assertNull(recipe.getCraftingResult(crafting(computer, new ItemStack(UPGRADE_ITEM))));
    }

    @Test
    void upgradeBuildsAndWrapsContainedPeripherals() throws Exception {
        ItemStack computer = new ItemStack(new ItemPocketComputer());
        PocketContainerNbt.add(computer, TEST_UPGRADE.getUpgradeID());
        IPocketAccess access = mock(IPocketAccess.class);
        when(access.getStack()).thenReturn(computer);
        PocketContainerUpgrade upgrade = new PocketContainerUpgrade();
        IPeripheral peripheral = upgrade.createPeripheral(access);
        assertTrue(peripheral instanceof PocketPeripheralContainerPeripheral);
        PocketPeripheralContainerPeripheral container = (PocketPeripheralContainerPeripheral) peripheral;
        assertEquals(
            1,
            container.getContained()
                .size());
        assertEquals("peripheral_container", container.getType());
        assertTrue(
            java.util.Arrays.asList(container.getMethodNames())
                .contains("wrap"));

        IComputerAccess computerAccess = mock(IComputerAccess.class);
        Object wrapped = container.callMethod(computerAccess, null, 3, new Object[] { "test" })[0];
        assertTrue(wrapped instanceof ILuaObject);
        assertEquals("ping", ((ILuaObject) wrapped).getMethodNames()[0]);
        assertThrows(
            LuaException.class,
            () -> container.callMethod(computerAccess, null, 3, new Object[] { "missing" }));

        container.detach(computerAccess);
        assertThrows(LuaException.class, () -> ((ILuaObject) wrapped).callMethod(null, 0, new Object[0]));

        upgrade.update(access, container);
        assertEquals(1, TEST_UPGRADE.updates);
    }

    @Test
    void nbtIsNamespacedAndDeduplicated() {
        ItemStack stack = new ItemStack(new ItemPocketComputer());
        PocketContainerNbt.add(stack, 20);
        PocketContainerNbt.add(stack, 20);
        PocketContainerNbt.add(stack, 7);
        assertEquals(java.util.Arrays.asList(20, 7), PocketContainerNbt.get(stack));
        assertTrue(
            stack.getTagCompound()
                .hasKey("fuzziperipherals:pocket_upgrades"));
    }

    private static InventoryCrafting crafting(ItemStack first, ItemStack second) {
        InventoryCrafting inventory = new InventoryCrafting(mock(Container.class), 3, 3);
        inventory.setInventorySlotContents(0, first);
        inventory.setInventorySlotContents(1, second);
        return inventory;
    }

    private static final class TestUpgrade implements IPocketUpgrade {

        private final IPeripheral peripheral = mock(IPeripheral.class);
        private int updates;

        TestUpgrade() {
            when(peripheral.getType()).thenReturn("test");
            when(peripheral.getMethodNames()).thenReturn(new String[] { "ping" });
        }

        @Override
        public int getUpgradeID() {
            return 90;
        }

        @Override
        public String getUnlocalisedAdjective() {
            return "test";
        }

        @Override
        public ItemStack getCraftingItem() {
            return new ItemStack(UPGRADE_ITEM);
        }

        @Override
        public IPeripheral createPeripheral(IPocketAccess access) {
            return peripheral;
        }

        @Override
        public void update(IPocketAccess access, IPeripheral peripheral) {
            updates++;
        }
    }
}
