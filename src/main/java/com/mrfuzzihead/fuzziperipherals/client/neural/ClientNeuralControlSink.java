package com.mrfuzzihead.fuzziperipherals.client.neural;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralControlClientSink;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Applies server-authorized neural control swing/use feedback to the local client player for visible animation. */
@SideOnly(Side.CLIENT)
public final class ClientNeuralControlSink implements NeuralControlClientSink {

    @Override
    public void swing() {
        onClient(new Runnable() {

            @Override
            public void run() {
                EntityPlayerSP player = currentPlayer();
                if (player == null) {
                    return;
                }
                // Set the vanilla client swing animation fields directly to avoid echoing a C0A animation packet
                // back to the server after the server already started the swing broadcast.
                player.swingProgressInt = -1;
                player.isSwingInProgress = true;
            }
        });
    }

    @Override
    public void startUse(final int duration) {
        onClient(new Runnable() {

            @Override
            public void run() {
                EntityPlayerSP player = currentPlayer();
                if (player == null || duration <= 0) {
                    return;
                }
                ItemStack held = player.getHeldItem();
                if (held != null) {
                    player.setItemInUse(held, duration);
                }
            }
        });
    }

    @Override
    public void stopUse() {
        onClient(new Runnable() {

            @Override
            public void run() {
                EntityPlayerSP player = currentPlayer();
                if (player != null) {
                    player.clearItemInUse();
                }
            }
        });
    }

    private static EntityPlayerSP currentPlayer() {
        Minecraft minecraft = Minecraft.getMinecraft();
        return minecraft == null ? null : minecraft.thePlayer;
    }

    private static void onClient(Runnable task) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null) {
            return;
        }
        if (minecraft.func_152345_ab()) {
            task.run();
        } else {
            minecraft.func_152344_a(task);
        }
    }
}
