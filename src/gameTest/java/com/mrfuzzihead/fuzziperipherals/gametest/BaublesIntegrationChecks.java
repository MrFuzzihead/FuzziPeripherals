package com.mrfuzzihead.fuzziperipherals.gametest;

import java.lang.reflect.Method;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.player.PlayerInterfaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.player.PlayerInterfaceTile;

import cpw.mods.fml.common.Loader;

/**
 * Optional GTNH Baubles-Expanded integration checks. Uses reflection so the base game test needs no Baubles classes.
 */
final class BaublesIntegrationChecks {

    private static final String EXPANDED_MOD_ID = "Baubles|Expanded";
    private static final String LEGACY_MOD_ID = "Baubles";

    private BaublesIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded(EXPANDED_MOD_ID) && !Loader.isModLoaded(LEGACY_MOD_ID)) {
            return;
        }
        if (!(world instanceof WorldServer)) {
            GameTestChecks.check("Baubles game-test world is a server world", false);
            return;
        }

        GameTestChecks.check("Baubles mod is loaded", true);
        try {
            Class<?> api = Class.forName("baubles.api.BaublesApi");
            Class<?> expandedSlots = null;
            try {
                expandedSlots = Class.forName("baubles.api.expanded.BaubleExpandedSlots");
            } catch (ClassNotFoundException ignored) {
                // Legacy Baubles has the inventory API but no expanded slot-type API.
            }
            Method getBaubles = api.getMethod("getBaubles", EntityPlayer.class);

            FakePlayer fake = FakePlayerFactory.getMinecraft((WorldServer) world);
            IInventory inventory = (IInventory) getBaubles.invoke(null, fake);
            GameTestChecks.check("Baubles inventory resolves for a fake player", inventory != null);
            if (inventory == null) {
                return;
            }
            GameTestChecks.check("Baubles inventory has slots", inventory.getSizeInventory() > 0);
            if (expandedSlots != null) {
                Method getSlotType = expandedSlots.getMethod("getSlotType", int.class);
                String slotType = String.valueOf(getSlotType.invoke(null, 0));
                GameTestChecks.check("Baubles expanded slot type is readable", slotType != null && !slotType.isEmpty());
            }

            GameProfile profile = fake.getGameProfile();
            PlayerInterfaceTile tile = new PlayerInterfaceTile();
            ItemStack card = new ItemStack(ContentRegistry.permissionCard);
            NBTTagCompound tag = new NBTTagCompound();
            NBTTagCompound profileTag = new NBTTagCompound();
            NBTUtil.func_152460_a(profileTag, profile);
            tag.setTag("profile", profileTag);
            tag.setBoolean("getStacks", true);
            tag.setBoolean("withdraw", true);
            tag.setBoolean("deposit", true);
            card.setTagCompound(tag);
            tile.setCard(0, card);

            @SuppressWarnings("unchecked")
            List<EntityPlayer> players = (List<EntityPlayer>) (List<?>) MinecraftServer.getServer()
                .getConfigurationManager().playerEntityList;
            players.add(fake);
            try {
                Object baubles = new PlayerInterfaceAdapter().getPlayerBaubles(tile, fake.getCommandSenderName());
                GameTestChecks.check("player_interface.getPlayerBaubles resolves", baubles != null);
            } finally {
                players.remove(fake);
            }
        } catch (ReflectiveOperationException e) {
            GameTestChecks.check("Baubles-Expanded API is available", false);
        } catch (dan200.computercraft.api.lua.LuaException e) {
            GameTestChecks.check("player_interface.getPlayerBaubles resolves", false);
        }
    }
}
