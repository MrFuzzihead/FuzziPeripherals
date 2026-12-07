package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.teleporter.TileTeleporter;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

/** Real block, link and adapter checks for the teleporter slice. */
final class TeleporterChecks {

    private static final int X = 150;
    private static final int Y = 120;
    private static final int Z = 8;

    private TeleporterChecks() {}

    static void run(World world) {
        if (!Config.teleporterEnabled || ContentRegistry.teleporter == null) {
            return;
        }
        IntegrationTestSupport.placeStack(world, X, Y, Z, new ItemStack(ContentRegistry.teleporter));
        IPeripheral p = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("teleporter resolves", p != null);
        GameTestChecks.check("teleporter type is teleporter", p != null && "teleporter".equals(p.getType()));
        for (String method : new String[] { "teleport", "tp", "getLinks", "getLinkCount", "getMaxLinks",
            "getTeleportCost", "canTeleport", "renameLink", "setName", "removeLink" }) {
            GameTestChecks.check("teleporter exposes " + method, IntegrationTestSupport.hasMethod(p, method));
        }

        TileEntity tile = world.getTileEntity(X, Y, Z);
        GameTestChecks.check("teleporter tile exists", tile instanceof TileTeleporter);
        if (!(tile instanceof TileTeleporter)) {
            return;
        }
        TileTeleporter teleporter = (TileTeleporter) tile;
        GameTestChecks.check("teleporter starts with one link", teleporter.getMaxLinks() == 1);
        GameTestChecks
            .check("teleporter adds a link", teleporter.addLink(world.provider.dimensionId, X + 4, Y, Z, "Test"));
        GameTestChecks.check(
            "teleporter rejects duplicate links",
            !teleporter.addLink(world.provider.dimensionId, X + 4, Y, Z, "Duplicate"));
        GameTestChecks.check(
            "teleporter rejects a second link before upgrade",
            !teleporter.addLink(world.provider.dimensionId, X + 5, Y, Z, "Second"));
        GameTestChecks.check("teleporter upgrades", teleporter.upgrade() && teleporter.getMaxLinks() == 8);
        GameTestChecks.check(
            "teleporter accepts a second link after upgrade",
            teleporter.addLink(world.provider.dimensionId, X + 5, Y, Z, "Second"));

        Object[] links = IntegrationTestSupport.call(p, "getLinks");
        GameTestChecks.check("teleporter getLinks returns a table", links != null && links[0] instanceof Map);
        if (links != null && links[0] instanceof Map) {
            GameTestChecks.check(
                "teleporter getLinks has a name",
                ((Map<?, ?>) links[0]).values()
                    .stream()
                    .anyMatch(value -> value instanceof Map && ((Map<?, ?>) value).containsKey("name")));
        }

        NBTTagCompound tag = new NBTTagCompound();
        teleporter.writeToNBT(tag);
        TileTeleporter loaded = new TileTeleporter();
        loaded.readFromNBT(tag);
        GameTestChecks.check(
            "teleporter link NBT round-trip",
            loaded.getLinks()
                .size() == 2);

        checkTeleportWithTurtle(world);
        checkLinker(world);
        checkBlockedArrival(world);
        checkInsufficientFuel(world);
        checkLinkerCancel(world);
        checkUpgradeItem(world);

        world.setBlockToAir(X, Y, Z);
        world.setBlockToAir(X, Y - 1, Z);
    }

    private static void checkTeleportWithTurtle(World world) {
        int sourceX = 160;
        int destinationX = 164;
        int z = 8;
        int y = Y;
        world.setBlock(sourceX, y - 1, z, Blocks.stone);
        world.setBlock(sourceX + 1, y - 1, z, Blocks.stone);
        world.setBlock(destinationX, y - 1, z, Blocks.stone);
        world.setBlock(sourceX, y, z, ContentRegistry.teleporter, 5, 3);
        world.setBlock(destinationX, y, z, ContentRegistry.teleporter, 4, 3);
        world.setBlock(sourceX + 1, y, z, ComputerCraft.Blocks.turtle, 0, 3);
        world.setBlockToAir(destinationX - 1, y, z);

        TileEntity sourceTile = world.getTileEntity(sourceX, y, z);
        TileEntity destinationTile = world.getTileEntity(destinationX, y, z);
        TileEntity turtleTile = world.getTileEntity(sourceX + 1, y, z);
        if (!(sourceTile instanceof TileTeleporter) || !(destinationTile instanceof TileTeleporter)
            || !(turtleTile instanceof TileTurtle)) {
            GameTestChecks.check("teleporter turtle fixture exists", false);
            return;
        }
        TileTeleporter source = (TileTeleporter) sourceTile;
        TileTeleporter destination = (TileTeleporter) destinationTile;
        ITurtleAccess turtle = ((TileTurtle) turtleTile).getAccess();
        source.addLink(world.provider.dimensionId, destinationX, y, z, "Turtle Test");
        turtle.setFuelLevel(1000);
        int beforeFuel = turtle.getFuelLevel();
        GameTestChecks.check("teleporter cost covers distance and penalty", source.getTeleportCost(0) == 8);
        GameTestChecks.check("teleporter can teleport before jump", source.canTeleport(0));
        TileTeleporter.TeleportResult result = source.teleport(0);
        GameTestChecks.check("teleporter turtle teleport succeeds", result.isSuccess());
        if (result.isSuccess()) {
            ChunkCoordinates position = turtle.getPosition();
            GameTestChecks.check(
                "teleporter turtle arrives in front of destination",
                position.posX == destinationX - 1 && position.posY == y && position.posZ == z);
            GameTestChecks
                .check("teleporter turtle spends the exact fuel cost", turtle.getFuelLevel() == beforeFuel - 8);
            TileEntity arrivedTile = world.getTileEntity(destinationX - 1, y, z);
            if (arrivedTile instanceof TileTurtle) {
                GameTestChecks.check(
                    "teleporter preserves fuel on the moved turtle",
                    ((TileTurtle) arrivedTile).getAccess()
                        .getFuelLevel() == beforeFuel - 8);
            } else {
                GameTestChecks.check("teleporter moved turtle tile exists", false);
            }
            GameTestChecks.check("teleporter enters cooldown", !source.canTeleport(0));
            int afterFuel = turtle.getFuelLevel();
            TileTeleporter.TeleportResult cooldown = source.teleport(0);
            GameTestChecks.check(
                "teleporter rejects a jump during cooldown",
                !cooldown.isSuccess() && cooldown.getError()
                    .contains("cooling"));
            GameTestChecks.check("teleporter cooldown does not spend fuel", turtle.getFuelLevel() == afterFuel);
        } else {
            GameTestChecks.check("teleporter turtle teleport error: " + result.getError(), false);
        }

        world.setBlockToAir(sourceX, y, z);
        world.setBlockToAir(destinationX, y, z);
        world.setBlockToAir(sourceX + 1, y, z);
        world.setBlockToAir(sourceX + 1, y - 1, z);
        world.setBlockToAir(destinationX - 1, y, z);
        world.setBlockToAir(destinationX, y - 1, z);
    }

    private static void checkLinker(World world) {
        int sourceX = 170;
        int destinationX = 174;
        int y = Y;
        int z = 8;
        world.setBlock(sourceX, y, z, ContentRegistry.teleporter, 5, 3);
        world.setBlock(destinationX, y, z, ContentRegistry.teleporter, 4, 3);
        TileEntity sourceTile = world.getTileEntity(sourceX, y, z);
        if (!(sourceTile instanceof TileTeleporter)) {
            GameTestChecks.check("teleporter linker source tile exists", false);
            return;
        }
        FakePlayer fake = FakePlayerFactory.getMinecraft((WorldServer) world);
        ItemStack linker = new ItemStack(ContentRegistry.teleporterLinker);
        linker.getItem()
            .onItemUse(linker, fake, world, sourceX, y, z, 5, 0.5F, 0.5F, 0.5F);
        linker.getItem()
            .onItemUse(linker, fake, world, destinationX, y, z, 4, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "teleporter linker creates a link",
            ((TileTeleporter) sourceTile).getLinks()
                .size() == 1);
        world.setBlockToAir(sourceX, y, z);
        world.setBlockToAir(destinationX, y, z);
    }

    private static void checkBlockedArrival(World world) {
        int sourceX = 180;
        int destinationX = 184;
        int y = Y;
        int z = 8;
        world.setBlock(sourceX, y, z, ContentRegistry.teleporter, 5, 3);
        world.setBlock(destinationX, y, z, ContentRegistry.teleporter, 4, 3);
        world.setBlock(sourceX + 1, y, z, ComputerCraft.Blocks.turtle, 0, 3);
        world.setBlock(destinationX - 1, y, z, Blocks.stone, 0, 3);

        TileEntity sourceTile = world.getTileEntity(sourceX, y, z);
        TileEntity turtleTile = world.getTileEntity(sourceX + 1, y, z);
        if (!(sourceTile instanceof TileTeleporter) || !(turtleTile instanceof TileTurtle)) {
            GameTestChecks.check("teleporter obstruction fixture exists", false);
            return;
        }
        TileTeleporter source = (TileTeleporter) sourceTile;
        ITurtleAccess turtle = ((TileTurtle) turtleTile).getAccess();
        source.addLink(world.provider.dimensionId, destinationX, y, z, "Blocked");
        turtle.setFuelLevel(1000);
        int fuel = turtle.getFuelLevel();
        TileTeleporter.TeleportResult result = source.teleport(0);
        GameTestChecks.check(
            "teleporter rejects an obstructed destination",
            !result.isSuccess() && result.getError()
                .contains("obstructed"));
        GameTestChecks.check("teleporter obstruction does not spend fuel", turtle.getFuelLevel() == fuel);
        GameTestChecks
            .check("teleporter obstruction leaves the turtle in place", turtle.getPosition().posX == sourceX + 1);

        world.setBlockToAir(sourceX, y, z);
        world.setBlockToAir(destinationX, y, z);
        world.setBlockToAir(sourceX + 1, y, z);
        world.setBlockToAir(destinationX - 1, y, z);
    }

    private static void checkInsufficientFuel(World world) {
        int sourceX = 190;
        int destinationX = 194;
        int y = Y;
        int z = 8;
        world.setBlock(sourceX, y, z, ContentRegistry.teleporter, 5, 3);
        world.setBlock(destinationX, y, z, ContentRegistry.teleporter, 4, 3);
        world.setBlock(sourceX + 1, y, z, ComputerCraft.Blocks.turtle, 0, 3);

        TileEntity sourceTile = world.getTileEntity(sourceX, y, z);
        TileEntity turtleTile = world.getTileEntity(sourceX + 1, y, z);
        if (!(sourceTile instanceof TileTeleporter) || !(turtleTile instanceof TileTurtle)) {
            GameTestChecks.check("teleporter fuel fixture exists", false);
            return;
        }
        TileTeleporter source = (TileTeleporter) sourceTile;
        ITurtleAccess turtle = ((TileTurtle) turtleTile).getAccess();
        source.addLink(world.provider.dimensionId, destinationX, y, z, "No Fuel");
        turtle.setFuelLevel(0);
        TileTeleporter.TeleportResult result = source.teleport(0);
        GameTestChecks.check(
            "teleporter rejects insufficient fuel",
            !result.isSuccess() && result.getError()
                .contains("fuel"));
        GameTestChecks
            .check("teleporter insufficient fuel leaves the turtle in place", turtle.getPosition().posX == sourceX + 1);

        world.setBlockToAir(sourceX, y, z);
        world.setBlockToAir(destinationX, y, z);
        world.setBlockToAir(sourceX + 1, y, z);
    }

    private static void checkLinkerCancel(World world) {
        int sourceX = 200;
        int destinationX = 204;
        int y = Y;
        int z = 8;
        world.setBlock(sourceX, y, z, ContentRegistry.teleporter, 5, 3);
        world.setBlock(destinationX, y, z, ContentRegistry.teleporter, 4, 3);
        TileEntity sourceTile = world.getTileEntity(sourceX, y, z);
        if (!(sourceTile instanceof TileTeleporter)) {
            GameTestChecks.check("teleporter linker-cancel source exists", false);
            return;
        }
        FakePlayer fake = FakePlayerFactory.getMinecraft((WorldServer) world);
        ItemStack linker = new ItemStack(ContentRegistry.teleporterLinker);
        linker.getItem()
            .onItemUse(linker, fake, world, sourceX, y, z, 5, 0.5F, 0.5F, 0.5F);
        fake.setSneaking(true);
        linker.getItem()
            .onItemUse(linker, fake, world, destinationX, y, z, 4, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "teleporter linker sneak-cancel clears the pending source",
            !linker.hasTagCompound() || !linker.getTagCompound()
                .hasKey("sourceX"));
        GameTestChecks.check(
            "teleporter linker sneak-cancel does not create a link",
            ((TileTeleporter) sourceTile).getLinks()
                .isEmpty());
        world.setBlockToAir(sourceX, y, z);
        world.setBlockToAir(destinationX, y, z);
    }

    private static void checkUpgradeItem(World world) {
        int x = 210;
        int y = Y;
        int z = 8;
        world.setBlock(x, y, z, ContentRegistry.teleporter, 5, 3);
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileTeleporter)) {
            GameTestChecks.check("teleporter upgrade fixture exists", false);
            return;
        }
        FakePlayer fake = FakePlayerFactory.getMinecraft((WorldServer) world);
        ItemStack upgrade = new ItemStack(ContentRegistry.teleporterUpgrade, 2);
        upgrade.getItem()
            .onItemUse(upgrade, fake, world, x, y, z, 5, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check("teleporter upgrade item raises capacity", ((TileTeleporter) tile).getMaxLinks() == 8);
        GameTestChecks.check("teleporter upgrade item consumes one item", upgrade.stackSize == 1);
        world.setBlockToAir(x, y, z);
    }

}
