package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.turtle.ChunkLoaderPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.turtle.CompassPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.turtle.DispenserPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.turtle.FeederPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.turtle.GardenerPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.turtle.SignReaderPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeChunkLoader;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeCompass;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeDispenser;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeFeeder;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeGardener;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeShears;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeSignReader;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeXP;
import com.mrfuzzihead.fuzziperipherals.content.turtle.XPPeripheral;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IPeripheral;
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
    private static final int FEEDER_X = 268;
    private static final int GARDENER_X = 272;
    private static final int DISPENSER_X = 276;
    private static final int CHUNK_LOADER_X = 280;
    private static final int COMPASS_X = 284;
    private static final int SIGN_READER_X = 288;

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
        GameTestChecks.check(
            "feeder turtle upgrade is registered",
            ComputerCraft.getTurtleUpgrade(TurtleUpgradeFeeder.UPGRADE_ID) != null);
        GameTestChecks.check(
            "gardener turtle upgrade is registered",
            ComputerCraft.getTurtleUpgrade(TurtleUpgradeGardener.UPGRADE_ID) != null);
        if (Config.turtleFeederEnabled) {
            checkFeeder(world);
        }
        if (Config.turtleGardenerEnabled) {
            checkGardener(world);
        }
        GameTestChecks.check(
            "dispenser turtle upgrade is registered",
            ComputerCraft.getTurtleUpgrade(TurtleUpgradeDispenser.UPGRADE_ID) != null);
        if (Config.turtleDispenserEnabled) {
            checkDispenser(world);
        }
        GameTestChecks.check(
            "chunk loader turtle upgrade is registered",
            ComputerCraft.getTurtleUpgrade(TurtleUpgradeChunkLoader.UPGRADE_ID) != null);
        if (Config.turtleChunkLoaderEnabled) {
            checkChunkLoader(world);
        }
        GameTestChecks.check(
            "compass turtle upgrade is registered",
            ComputerCraft.getTurtleUpgrade(TurtleUpgradeCompass.UPGRADE_ID) != null);
        if (Config.turtleCompassEnabled) {
            checkCompass(world);
        }
        GameTestChecks.check(
            "sign reader turtle upgrade is registered",
            ComputerCraft.getTurtleUpgrade(TurtleUpgradeSignReader.UPGRADE_ID) != null);
        if (Config.turtleSignReaderEnabled) {
            checkSignReader(world);
        }
    }

    private static void checkCompass(World world) {
        TileTurtle turtle = turtle(world, COMPASS_X);
        if (turtle == null) {
            GameTestChecks.check("compass turtle fixture exists", false);
            return;
        }
        turtle.getAccess()
            .setUpgrade(TurtleSide.Left, new TurtleUpgradeCompass());
        IPeripheral peripheral = turtle.getAccess()
            .getPeripheral(TurtleSide.Left);
        GameTestChecks.check("compass peripheral exists", peripheral instanceof CompassPeripheral);
        try {
            GameTestChecks.check(
                "compass reports the turtle facing",
                peripheral != null && "north".equals(peripheral.callMethod(null, null, 0, new Object[0])[0]));
        } catch (Exception e) {
            GameTestChecks.check("compass reports the turtle facing", false);
        }
        world.setBlockToAir(COMPASS_X, Y, Z);
    }

    private static void checkSignReader(World world) {
        TileTurtle turtle = turtle(world, SIGN_READER_X);
        if (turtle == null) {
            GameTestChecks.check("sign reader turtle fixture exists", false);
            return;
        }
        turtle.getAccess()
            .setUpgrade(TurtleSide.Left, new TurtleUpgradeSignReader());
        world.setBlock(SIGN_READER_X, Y, Z - 1, Blocks.standing_sign, 0, 3);
        TileEntity tile = world.getTileEntity(SIGN_READER_X, Y, Z - 1);
        if (!(tile instanceof TileEntitySign)) {
            GameTestChecks.check("sign reader sign fixture exists", false);
            world.setBlockToAir(SIGN_READER_X, Y, Z);
            return;
        }
        TileEntitySign sign = (TileEntitySign) tile;
        sign.signText = new String[] { "one", "two", "three", "four" };
        IPeripheral peripheral = turtle.getAccess()
            .getPeripheral(TurtleSide.Left);
        GameTestChecks.check("sign reader peripheral exists", peripheral instanceof SignReaderPeripheral);
        try {
            GameTestChecks.check(
                "sign reader reads forward",
                peripheral != null
                    && ((java.util.Map<?, ?>) peripheral.callMethod(null, null, 0, new Object[0])[0]).get(1)
                        .equals("one"));
            GameTestChecks.check(
                "sign reader reads up",
                peripheral != null && peripheral.callMethod(null, null, 1, new Object[0]).length == 0);
        } catch (Exception e) {
            GameTestChecks.check("sign reader operations completed", false);
        }
        world.setBlockToAir(SIGN_READER_X, Y, Z - 1);
        world.setBlockToAir(SIGN_READER_X, Y, Z);
    }

    private static void checkChunkLoader(World world) {
        TileTurtle turtle = turtle(world, CHUNK_LOADER_X);
        if (turtle == null) {
            GameTestChecks.check("chunk loader turtle fixture exists", false);
            return;
        }
        ITurtleAccess access = turtle.getAccess();
        access.setUpgrade(TurtleSide.Left, new TurtleUpgradeChunkLoader());
        IPeripheral peripheral = access.getPeripheral(TurtleSide.Left);
        if (!(peripheral instanceof ChunkLoaderPeripheral)) {
            GameTestChecks.check("chunk loader peripheral exists", false);
            world.setBlockToAir(CHUNK_LOADER_X, Y, Z);
            return;
        }
        ChunkLoaderPeripheral loader = (ChunkLoaderPeripheral) peripheral;
        int oldRadius = Config.turtleChunkLoaderRadius;
        try {
            loader.tick();
            GameTestChecks.check("chunk loader reserves a ticket", loader.getTicket() != null);
            GameTestChecks.check(
                "chunk loader forces a bounded radius",
                loader.getForcedChunks()
                    .size() == 9);
            GameTestChecks.check(
                "chunk loader includes its own chunk",
                loader.getForcedChunks()
                    .contains(new net.minecraft.world.ChunkCoordIntPair(CHUNK_LOADER_X >> 4, Z >> 4)));

            int movedX = CHUNK_LOADER_X + 64;
            world.setBlockToAir(movedX, Y, Z);
            access.teleportTo(world, movedX, Y, Z);
            loader.tick();
            GameTestChecks.check(
                "chunk loader retargets after turtle movement",
                loader.getForcedChunks()
                    .size() == 9);
            GameTestChecks.check(
                "chunk loader moves its forced centre",
                loader.getForcedChunks()
                    .contains(new net.minecraft.world.ChunkCoordIntPair(movedX >> 4, Z >> 4)));
            GameTestChecks.check(
                "chunk loader releases the old centre",
                !loader.getForcedChunks()
                    .contains(new net.minecraft.world.ChunkCoordIntPair(CHUNK_LOADER_X >> 4, Z >> 4)));

        } finally {
            Config.turtleChunkLoaderRadius = oldRadius;
            loader.release();
            world.setBlockToAir(CHUNK_LOADER_X, Y, Z);
        }
    }

    private static void checkFeeder(World world) {
        TileTurtle turtle = turtle(world, FEEDER_X);
        if (turtle == null) {
            GameTestChecks.check("feeder turtle fixture exists", false);
            return;
        }
        ITurtleAccess access = turtle.getAccess();
        access.setUpgrade(TurtleSide.Left, new TurtleUpgradeFeeder());
        access.getInventory()
            .setInventorySlotContents(access.getSelectedSlot(), new ItemStack(Items.wheat, 2));
        EntityCow cow = new EntityCow(world);
        cow.setPosition(FEEDER_X + 0.5D, Y + 0.5D, Z - 0.5D);
        cow.setGrowingAge(0);
        world.spawnEntityInWorld(cow);
        try {
            GameTestChecks.check("feeder upgrade feeds an animal", new FeederPeripheral(access).feed());
            GameTestChecks.check("feeder upgrade puts the animal in love", cow.isInLove());
            GameTestChecks
                .check("feeder upgrade consumes one item", countItem(access.getInventory(), Items.wheat) == 1);
        } finally {
            cow.setDead();
        }
        world.setBlockToAir(FEEDER_X, Y, Z);
    }

    private static void checkDispenser(World world) {
        TileTurtle turtle = turtle(world, DISPENSER_X);
        if (turtle == null) {
            GameTestChecks.check("dispenser turtle fixture exists", false);
            return;
        }
        ITurtleAccess access = turtle.getAccess();
        access.setUpgrade(TurtleSide.Left, new TurtleUpgradeDispenser());
        DispenserPeripheral dispenser = new DispenserPeripheral(access);

        access.getInventory()
            .setInventorySlotContents(1, new ItemStack(Items.arrow, 2));
        access.setSelectedSlot(0);
        GameTestChecks.check("dispenser can dispense arrows from an arbitrary slot", dispenser.canDispense(1, 2));
        GameTestChecks.check("dispenser dispenses an arrow", dispenser.dispense(1, 2));
        GameTestChecks.check(
            "dispenser consumes one arrow",
            access.getInventory()
                .getStackInSlot(1).stackSize == 1);

        access.getInventory()
            .setInventorySlotContents(0, new ItemStack(net.minecraft.init.Blocks.stone));
        access.setSelectedSlot(0);
        GameTestChecks.check("dispenser rejects an item with no dispenser behavior", !dispenser.canDispense(0, 2));
        GameTestChecks.check("dispenser leaves a non-dispensable item in place", !dispenser.dispense(0, 2));
        GameTestChecks.check(
            "dispenser preserves a non-dispensable item",
            access.getInventory()
                .getStackInSlot(0) != null);

        world.setBlock(DISPENSER_X, Y, Z - 1, Blocks.water, 0, 3);
        access.getInventory()
            .setInventorySlotContents(0, new ItemStack(Items.bucket, 2));
        GameTestChecks.check("dispenser can fill an empty bucket", dispenser.dispense(0, 2));
        GameTestChecks
            .check("dispenser stores the filled bucket", countItem(access.getInventory(), Items.water_bucket) == 1);
        GameTestChecks
            .check("dispenser keeps the remaining empty bucket", countItem(access.getInventory(), Items.bucket) == 1);
        world.setBlockToAir(DISPENSER_X, Y, Z - 1);

        boolean oldDestructive = Config.turtleDispenserAllowDestructive;
        try {
            Config.turtleDispenserAllowDestructive = false;
            access.getInventory()
                .setInventorySlotContents(2, new ItemStack(net.minecraft.init.Blocks.tnt));
            GameTestChecks
                .check("dispenser policy blocks TNT", !dispenser.canDispense(2, 2) && !dispenser.dispense(2, 2));
            GameTestChecks.check(
                "dispenser policy preserves TNT",
                access.getInventory()
                    .getStackInSlot(2) != null);
        } finally {
            Config.turtleDispenserAllowDestructive = oldDestructive;
        }

        world.setBlockToAir(DISPENSER_X, Y, Z);
    }

    private static void checkGardener(World world) {
        TileTurtle turtle = turtle(world, GARDENER_X);
        if (turtle == null) {
            GameTestChecks.check("gardener turtle fixture exists", false);
            return;
        }
        ITurtleAccess access = turtle.getAccess();
        access.setUpgrade(TurtleSide.Left, new TurtleUpgradeGardener());
        world.setBlock(GARDENER_X, Y, Z - 1, Blocks.wheat, 7, 3);
        GardenerPeripheral garden = new GardenerPeripheral(access);
        GameTestChecks.check(
            "gardener reads crop growth",
            Double.valueOf(100.0D)
                .equals(garden.getGrowth(0)));

        world.setBlockToAir(GARDENER_X, Y, Z - 1);
        world.setBlock(GARDENER_X, Y, Z - 1, Blocks.wheat, 0, 3);
        GameTestChecks.check("gardener crop reset to zero growth", world.getBlockMetadata(GARDENER_X, Y, Z - 1) == 0);
        access.getInventory()
            .setInventorySlotContents(access.getSelectedSlot(), new ItemStack(Items.dye, 1, 15));
        ItemStack held = access.getInventory()
            .getStackInSlot(access.getSelectedSlot());
        GameTestChecks.check(
            "gardener has bonemeal selected",
            held != null && held.getItem() == Items.dye && held.getItemDamage() == 15);
        GameTestChecks.check(
            "gardener target is growable",
            world.getBlock(GARDENER_X, Y, Z - 1) instanceof net.minecraft.block.IGrowable);
        GameTestChecks.check("gardener applies bonemeal", garden.fertilize(3));
        GameTestChecks.check(
            "gardener consumes the bonemeal",
            access.getInventory()
                .getStackInSlot(access.getSelectedSlot()) == null);
        world.setBlockToAir(GARDENER_X, Y, Z - 1);
        world.setBlockToAir(GARDENER_X, Y, Z);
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
