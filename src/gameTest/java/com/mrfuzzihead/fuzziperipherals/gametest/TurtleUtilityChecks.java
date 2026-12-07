package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeShears;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeXP;
import com.mrfuzzihead.fuzziperipherals.content.turtle.XPPeripheral;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleCommandResult;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleVerb;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

/** Real turtle coverage for the standalone shears and XP upgrades. */
final class TurtleUtilityChecks {

    private static final int Y = 120;
    private static final int Z = 8;
    private static final int SHEARS_X = 260;
    private static final int XP_X = 264;

    private TurtleUtilityChecks() {}

    static void run(World world) {
        GameTestChecks.check(
            "shears turtle upgrade is registered",
            ComputerCraft.getTurtleUpgrade(TurtleUpgradeShears.UPGRADE_ID) != null);
        GameTestChecks.check(
            "xp turtle upgrade is registered",
            ComputerCraft.getTurtleUpgrade(TurtleUpgradeXP.UPGRADE_ID) != null);
        if (Config.turtleShearsEnabled) {
            checkShears(world);
        }
        if (Config.turtleXpEnabled) {
            checkXp(world);
        }
    }

    private static void checkShears(World world) {
        TileTurtle turtle = turtle(world, SHEARS_X);
        if (turtle == null) {
            GameTestChecks.check("shears turtle fixture exists", false);
            return;
        }
        ITurtleAccess access = turtle.getAccess();
        access.setUpgrade(TurtleSide.Left, new TurtleUpgradeShears());
        EntitySheep sheep = new EntitySheep(world);
        sheep.setPosition(SHEARS_X + 0.5D, Y + 0.5D, Z - 0.5D);
        sheep.setSheared(false);
        world.spawnEntityInWorld(sheep);
        TurtleCommandResult result = new TurtleUpgradeShears().useTool(access, TurtleSide.Left, TurtleVerb.Attack, 2);
        GameTestChecks.check("shears upgrade shears a sheep", result.isSuccess() && sheep.getSheared());
        GameTestChecks.check(
            "shears upgrade stores wool",
            countItem(access.getInventory(), net.minecraft.item.Item.getItemFromBlock(Blocks.wool)) > 0);

        world.setBlock(SHEARS_X, Y, Z - 1, Blocks.leaves, 0, 3);
        TurtleCommandResult dig = new TurtleUpgradeShears().useTool(access, TurtleSide.Left, TurtleVerb.Dig, 2);
        GameTestChecks.check("shears upgrade dig succeeds", dig.isSuccess());
        GameTestChecks.check("shears upgrade removes leaves", world.isAirBlock(SHEARS_X, Y, Z - 1));
        world.setBlockToAir(SHEARS_X, Y, Z);
    }

    private static void checkXp(World world) {
        TileTurtle turtle = turtle(world, XP_X);
        if (turtle == null) {
            GameTestChecks.check("xp turtle fixture exists", false);
            return;
        }
        ITurtleAccess access = turtle.getAccess();
        access.setUpgrade(TurtleSide.Left, new TurtleUpgradeXP());
        NBTTagCompound tag = access.getUpgradeNBTData(TurtleSide.Left);
        tag.setInteger("experience", 100);
        tag.setInteger("experienceLevel", 2);
        tag.setInteger("experienceRemainder", 0);
        access.updateUpgradeNBTData(TurtleSide.Left);

        XPPeripheral xp = new XPPeripheral(access, TurtleSide.Left);
        EntityXPOrb orb = new EntityXPOrb(world, XP_X + 0.5D, Y + 0.5D, Z + 0.5D, 10);
        world.spawnEntityInWorld(orb);
        try {
            Object[] collected = xp.callMethod(null, null, 3, new Object[0]);
            GameTestChecks.check(
                "xp upgrade collects an orb",
                collected != null && Integer.valueOf(10)
                    .equals(collected[0]));
            GameTestChecks.check(
                "xp upgrade stores collected points",
                xp.callMethod(null, null, 1, new Object[0])[0].equals(110));
            GameTestChecks.check("xp upgrade reports levels", xp.callMethod(null, null, 2, new Object[0])[0].equals(2));
            GameTestChecks.check(
                "xp upgrade toggles auto-collect",
                Boolean.TRUE.equals(xp.callMethod(null, null, 4, new Object[] { true })[0]));
            xp.update();
            XPPeripheral reloaded = new XPPeripheral(access, TurtleSide.Left);
            GameTestChecks.check(
                "xp upgrade persists stored points",
                Integer.valueOf(110)
                    .equals(reloaded.callMethod(null, null, 1, new Object[0])[0]));

            IInventory inventory = access.getInventory();
            inventory.setInventorySlotContents(access.getSelectedSlot(), new ItemStack(Items.experience_bottle, 2));
            Object[] added = xp.callMethod(null, null, 0, new Object[] { 2 });
            GameTestChecks.check(
                "xp upgrade consumes experience bottles",
                added != null && ((Number) added[0]).intValue() > 0
                    && inventory.getStackInSlot(access.getSelectedSlot()) == null);

            inventory.setInventorySlotContents(access.getSelectedSlot(), new ItemStack(Items.diamond_sword, 1));
            Object[] enchanted = xp.callMethod(null, null, 5, new Object[] { 1 });
            GameTestChecks
                .check("xp upgrade enchants the selected item", enchanted != null && Boolean.TRUE.equals(enchanted[0]));
            GameTestChecks.check(
                "xp upgrade writes enchantment data",
                inventory.getStackInSlot(access.getSelectedSlot()) != null
                    && inventory.getStackInSlot(access.getSelectedSlot())
                        .hasTagCompound());

        } catch (Exception e) {
            GameTestChecks.check("xp upgrade operations completed", false);
        }

        world.setBlockToAir(XP_X, Y, Z);
    }

    private static TileTurtle turtle(World world, int x) {
        world.setBlock(x, Y, Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        if (!(tile instanceof TileTurtle)) {
            return null;
        }
        TileTurtle turtle = (TileTurtle) tile;
        ITurtleAccess access = turtle.getAccess();
        access.setDirection(2);
        access.setSelectedSlot(0);
        return turtle;
    }

    private static int countItem(IInventory inventory, net.minecraft.item.Item item) {
        int count = 0;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null && stack.getItem() == item) {
                count += stack.stackSize;
            }
        }
        return count;
    }
}
