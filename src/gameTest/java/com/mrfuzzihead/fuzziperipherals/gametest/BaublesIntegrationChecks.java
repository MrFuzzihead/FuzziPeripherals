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
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.BaublesGlassesCompat;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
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
                GameTestChecks.check(
                    "Baubles glasses bridge reports expanded availability",
                    BaublesGlassesCompat.isAvailable() && BaublesGlassesCompat.isExpandedAvailable());
                Method getSlotType = expandedSlots.getMethod("getSlotType", int.class);
                String slotType = String.valueOf(getSlotType.invoke(null, 0));
                GameTestChecks.check("Baubles expanded slot type is readable", slotType != null && !slotType.isEmpty());

                Method getIndexes = expandedSlots.getMethod("getIndexesOfAssignedSlotsOfType", String.class);
                int[] glassesSlots = (int[]) getIndexes.invoke(null, "glasses");
                GameTestChecks.check(
                    "Baubles Expanded assigned a dedicated glasses slot",
                    glassesSlots != null && glassesSlots.length > 0);
                GameTestChecks
                    .check("Baubles glasses bridge resolves the assigned slot", BaublesGlassesCompat.hasGlassesSlot());
                int[] headSlots = (int[]) getIndexes.invoke(null, "head");
                if (glassesSlots != null && glassesSlots.length > 0) {
                    ItemStack glassesStack = new ItemStack(ContentRegistry.glasses);
                    TerminalId.set(glassesStack, 424242L);
                    int glassesSlot = glassesSlots[0];
                    GameTestChecks.check(
                        "Baubles dedicated glasses slot is typed and accepts glasses",
                        "glasses".equals(String.valueOf(getSlotType.invoke(null, glassesSlot)))
                            && inventory.isItemValidForSlot(glassesSlot, glassesStack));
                    Class<?> expandedBauble = Class.forName("baubles.api.expanded.IBaubleExpanded");
                    Method getTypes = expandedBauble.getMethod("getBaubleTypes", ItemStack.class);
                    String[] types = (String[]) getTypes.invoke(glassesStack.getItem(), glassesStack);
                    GameTestChecks.check(
                        "glasses Baubles variant advertises only the glasses slot",
                        expandedBauble.isInstance(glassesStack.getItem()) && types != null
                            && types.length == 1
                            && "glasses".equals(types[0]));
                    if (headSlots != null) {
                        for (int headSlot : headSlots) {
                            GameTestChecks.check(
                                "glasses are rejected by Baubles head slots",
                                !inventory.isItemValidForSlot(headSlot, glassesStack));
                        }
                    }

                    ItemStack originalArmor = fake.inventory.armorInventory[3];
                    boolean oldOnly = Config.glassesBaublesOnly;
                    boolean oldEnabled = Config.glassesBaublesEnabled;
                    try {
                        inventory.setInventorySlotContents(glassesSlot, glassesStack);
                        GlassesSlots.setActive(null);
                        GameTestChecks.check(
                            "glasses in the Baubles glasses slot resolve as worn",
                            GlassesSlots.worn(fake) == glassesStack && GlassesSlots.terminalId(fake) == 424242L);

                        fake.inventory.armorInventory[3] = null;
                        Config.glassesBaublesEnabled = false;
                        GameTestChecks.check(
                            "baublesEnabled=false disables the Baubles glasses slot",
                            GlassesSlots.worn(fake) == null && !BaublesGlassesCompat.isAvailable());
                        Config.glassesBaublesEnabled = oldEnabled;
                        GlassesSlots.setActive(null);
                        GameTestChecks.check(
                            "re-enabled Baubles glasses slot resolves again",
                            GlassesSlots.worn(fake) == glassesStack);

                        ItemStack helmetStack = new ItemStack(ContentRegistry.glasses);
                        TerminalId.set(helmetStack, 525252L);
                        fake.inventory.armorInventory[3] = helmetStack;
                        GameTestChecks.check(
                            "Baubles glasses win over the helmet fallback",
                            GlassesSlots.worn(fake) == glassesStack);
                        inventory.setInventorySlotContents(glassesSlot, null);
                        GameTestChecks.check(
                            "helmet fallback resolves when the Baubles glasses slot is empty",
                            GlassesSlots.worn(fake) == helmetStack);
                        Config.glassesBaublesOnly = true;
                        GameTestChecks.check(
                            "baublesOnly disables the helmet fallback while Baubles is available",
                            GlassesSlots.worn(fake) == null);
                    } finally {
                        Config.glassesBaublesOnly = oldOnly;
                        Config.glassesBaublesEnabled = oldEnabled;
                        inventory.setInventorySlotContents(glassesSlot, null);
                        fake.inventory.armorInventory[3] = originalArmor;
                        GlassesSlots.setActive(null);
                    }
                }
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
