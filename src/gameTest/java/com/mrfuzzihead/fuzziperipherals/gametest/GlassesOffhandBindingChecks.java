package com.mrfuzzihead.fuzziperipherals.gametest;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindingEvents;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindings;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

/**
 * Dedicated-server checks for held binding through the generic hand abstraction. The offhand half runs only when GTNH
 * Backhand is installed; worn-glasses pairing with a held Pocket Computer works with or without it.
 */
final class GlassesOffhandBindingChecks {

    private static final int POCKET_ID = 424242;
    private static final int BLOCK_X = 704;
    private static final int BLOCK_Y = 120;
    private static final int BLOCK_Z = 152;

    private GlassesOffhandBindingChecks() {}

    static void run(WorldServer world) {
        if (!Config.glassesEnabled || world == null || ContentRegistry.glasses == null) {
            return;
        }
        FakePlayer player = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "HeldBindCheck"));
        ItemStack oldMain = player.inventory.mainInventory[0];
        ItemStack oldArmor = player.inventory.armorInventory[3];
        int oldSlot = player.inventory.currentItem;
        boolean oldSneaking = player.isSneaking();
        GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(player));
        try {
            player.setSneaking(true);
            ItemStack pocket = pocketStack();
            player.inventory.currentItem = 0;
            player.inventory.mainInventory[0] = pocket;

            if (HeldHands.backhandAvailable()) {
                Method setOffhand = Class.forName("xonin.backhand.api.core.BackhandUtils")
                    .getMethod("setPlayerOffhandItem", net.minecraft.entity.player.EntityPlayer.class, ItemStack.class);
                ItemStack offGlasses = new ItemStack(ContentRegistry.glasses);
                setOffhand.invoke(null, player, offGlasses);
                player.inventory.mainInventory[0] = pocketStack();

                GameTestChecks.check(
                    "held binding resolves Backhand offhand item",
                    HeldHands.off(player)
                        .getStack() == offGlasses);
                GameTestChecks.check(
                    "held binding pairs offhand glasses with main Pocket Computer",
                    HeldBindings.tryPair(player, world) && ComputerBinding.getComputerId(offGlasses) == POCKET_ID);

                ItemStack mainGlasses = new ItemStack(ContentRegistry.glasses);
                setOffhand.invoke(null, player, null);
                player.inventory.mainInventory[0] = mainGlasses;
                ItemStack offPocket = pocketStack();
                setOffhand.invoke(null, player, offPocket);
                GameTestChecks.check(
                    "held binding pairs main-hand glasses with offhand Pocket Computer",
                    HeldBindings.tryPair(player, world) && ComputerBinding.getComputerId(mainGlasses) == POCKET_ID
                        && TerminalId.get(mainGlasses) > 0L);
                setOffhand.invoke(null, player, null);

                if (ComputerCraft.Blocks.computer != null) {
                    ServerComputer computer = placeComputer(world);
                    try {
                        if (computer != null) {
                            ItemStack blockGlasses = new ItemStack(ContentRegistry.glasses);
                            player.inventory.mainInventory[0] = new ItemStack(net.minecraft.init.Items.stick);
                            setOffhand.invoke(null, player, blockGlasses);
                            player.setSneaking(false);
                            PlayerInteractEvent event = new PlayerInteractEvent(
                                player,
                                PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
                                BLOCK_X,
                                BLOCK_Y,
                                BLOCK_Z,
                                1,
                                world);
                            new HeldBindingEvents().onPlayerInteract(event);
                            GameTestChecks.check(
                                "held binding event consumes offhand glasses block binding",
                                event.useItem == cpw.mods.fml.common.eventhandler.Event.Result.DENY);
                            GameTestChecks.check(
                                "offhand glasses bind to a real Computer through the event dispatcher",
                                ComputerBinding.getComputerId(blockGlasses) == computer.getID()
                                    && TerminalId.get(blockGlasses) > 0L);
                        } else {
                            GameTestChecks.check("held binding test computer could be placed", false);
                        }
                    } finally {
                        try {
                            setOffhand.invoke(null, player, null);
                        } catch (ReflectiveOperationException ignored) {
                            // Best-effort cleanup of the simulated offhand.
                        }
                        if (computer != null) {
                            computer.shutdown();
                        }
                        world.setBlockToAir(BLOCK_X, BLOCK_Y, BLOCK_Z);
                    }
                }
            } else {
                GameTestChecks.check("Backhand is optional and absent in this runtime", !HeldHands.backhandAvailable());
            }

            ItemStack wornGlasses = new ItemStack(ContentRegistry.glasses);
            player.setSneaking(true);
            player.inventory.armorInventory[3] = wornGlasses;
            player.inventory.mainInventory[0] = pocketStack();
            GameTestChecks.check(
                "held Pocket Computer binds worn glasses through the pairing service",
                HeldBindings.tryPair(player, world) && ComputerBinding.getComputerId(wornGlasses) == POCKET_ID);
            GameTestChecks.check("worn pairing preserves a positive terminal id", TerminalId.get(wornGlasses) > 0L);
        } catch (ReflectiveOperationException e) {
            GameTestChecks.check("Backhand offhand API is available", false);
        } finally {
            GlassesWearers.reset();
            GlassesSlots.setActive(null);
            try {
                if (HeldHands.backhandAvailable()) {
                    Class.forName("xonin.backhand.api.core.BackhandUtils")
                        .getMethod(
                            "setPlayerOffhandItem",
                            net.minecraft.entity.player.EntityPlayer.class,
                            ItemStack.class)
                        .invoke(null, player, null);
                }
            } catch (ReflectiveOperationException ignored) {
                // Test cleanup must not mask the assertion result.
            }
            player.inventory.mainInventory[0] = oldMain;
            player.inventory.armorInventory[3] = oldArmor;
            player.inventory.currentItem = oldSlot;
            player.setSneaking(oldSneaking);
        }
    }

    private static ServerComputer placeComputer(WorldServer world) {
        world.setBlock(BLOCK_X, BLOCK_Y - 1, BLOCK_Z, Blocks.stone);
        world.setBlockToAir(BLOCK_X, BLOCK_Y, BLOCK_Z);
        world.setBlock(BLOCK_X, BLOCK_Y, BLOCK_Z, ComputerCraft.Blocks.computer, 0, 3);
        TileEntity tile = world.getTileEntity(BLOCK_X, BLOCK_Y, BLOCK_Z);
        if (!(tile instanceof TileComputerBase)) {
            return null;
        }
        TileComputerBase computerTile = (TileComputerBase) tile;
        ServerComputer computer = computerTile.createServerComputer();
        if (computer != null) {
            computerTile.updateInput();
        }
        return computer;
    }

    private static ItemStack pocketStack() {
        ItemStack stack = new ItemStack(new ItemPocketComputer());
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("computerID", POCKET_ID);
        stack.setTagCompound(tag);
        return stack;
    }
}
