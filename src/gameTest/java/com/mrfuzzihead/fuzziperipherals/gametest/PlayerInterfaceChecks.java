package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Map;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModuleHandle;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModules;
import com.mrfuzzihead.fuzziperipherals.api.rack.TileItemNbt;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.player.ItemPermissionCard;
import com.mrfuzzihead.fuzziperipherals.content.player.PlayerInterfaceTile;

import dan200.computercraft.api.peripheral.IPeripheral;

/** Real block, adapter and permission-card checks for the player interface. */
final class PlayerInterfaceChecks {

    private static final int X = 130;
    private static final int Y = 120;
    private static final int Z = 8;

    private PlayerInterfaceChecks() {}

    static void run(World world) {
        if (!Config.playerInterfaceEnabled || ContentRegistry.playerInterface == null) {
            return;
        }
        IntegrationTestSupport.placeStack(world, X, Y, Z, new ItemStack(ContentRegistry.playerInterface));
        IPeripheral p = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("player interface resolves", p != null);
        GameTestChecks
            .check("player interface keeps the native inventory type", p != null && "inventory".equals(p.getType()));
        GameTestChecks.check(
            "player interface exposes the player_interface type",
            IntegrationTestSupport.hasType(p, "player_interface"));
        GameTestChecks.check("player interface has the PIM alias", IntegrationTestSupport.hasType(p, "pim"));
        for (String method : new String[] { "getPlayerInv", "getPlayerEquipment", "getPlayerBaubles", "getPlayerEnder",
            "getPlayerNames", "hasPermission", "getStandingPlayer", "setInputSide", "setOutputSide", "getInputSide",
            "getOutputSide" }) {
            GameTestChecks.check("player interface exposes " + method, IntegrationTestSupport.hasMethod(p, method));
        }

        Object[] names = IntegrationTestSupport.call(p, "getPlayerNames");
        GameTestChecks.check("player interface lists names", names != null && names[0] instanceof Map);
        Object[] standing = IntegrationTestSupport.call(p, "getStandingPlayer");
        GameTestChecks.check("player interface standing player is nil", standing != null && standing[0] == null);
        Object[] input = IntegrationTestSupport.call(p, "setInputSide", "north");
        GameTestChecks.check("player interface setInputSide succeeds", input != null);
        Object[] inputName = IntegrationTestSupport.call(p, "getInputSide");
        GameTestChecks
            .check("player interface input side round-trips", inputName != null && "north".equals(inputName[0]));
        IntegrationTestSupport.call(p, "setOutputSide", "south");
        Object[] outputName = IntegrationTestSupport.call(p, "getOutputSide");
        GameTestChecks
            .check("player interface output side round-trips", outputName != null && "south".equals(outputName[0]));

        TileEntity tile = world.getTileEntity(X, Y, Z);
        GameTestChecks.check("player interface tile exists", tile instanceof PlayerInterfaceTile);
        if (!(tile instanceof PlayerInterfaceTile)) {
            return;
        }
        PlayerInterfaceTile playerInterface = (PlayerInterfaceTile) tile;
        FakePlayer fake = FakePlayerFactory.getMinecraft((net.minecraft.world.WorldServer) world);
        ItemStack card = new ItemStack(ContentRegistry.permissionCard);
        ContentRegistry.permissionCard.onItemRightClick(card, world, fake);
        GameTestChecks.check(
            "permission card binds a profile",
            card.hasTagCompound() && card.getTagCompound()
                .hasKey(ItemPermissionCard.TAG_PROFILE));
        GameTestChecks.check("permission card recognises its owner", ItemPermissionCard.isOwner(card, fake));
        playerInterface.setCard(0, card);
        GameTestChecks.check("player interface finds the owner card", playerInterface.getCardFor(fake) == card);

        NBTTagCompound tag = new NBTTagCompound();
        playerInterface.writeToNBT(tag);
        PlayerInterfaceTile loaded = new PlayerInterfaceTile();
        loaded.readFromNBT(tag);
        GameTestChecks.check("player interface card NBT round-trip", loaded.getCard(0) != null);
        GameTestChecks.check(
            "player interface side NBT round-trip",
            loaded.getInputSide() != null && loaded.getOutputSide() != null);

        Item blockItem = Item.getItemFromBlock(ContentRegistry.playerInterface);
        ItemStack configuredItem = new ItemStack(blockItem);
        TileItemNbt.write(configuredItem, playerInterface);
        RackModuleHandle rackHandle = RackModules.get(configuredItem) == null ? null
            : RackModules.get(configuredItem)
                .create(configuredItem, world, X, Y, Z);
        GameTestChecks.check(
            "player interface item NBT restores permission cards for rack and bay hardware",
            rackHandle != null && rackHandle.getTileEntity() instanceof PlayerInterfaceTile
                && ((PlayerInterfaceTile) rackHandle.getTileEntity()).getCard(0) != null
                && ((PlayerInterfaceTile) rackHandle.getTileEntity()).getCardFor(fake) != null);
        if (rackHandle != null && rackHandle.getTileEntity() != null) {
            rackHandle.getTileEntity()
                .invalidate();
        }

        // Placing a configured block item restores its cards, and breaking it drops one NBT-bearing interface item.
        world.setBlock(X + 2, Y, Z, ContentRegistry.playerInterface, 0, 3);
        ContentRegistry.playerInterface.onBlockPlacedBy(world, X + 2, Y, Z, fake, configuredItem.copy());
        TileEntity placedTile = world.getTileEntity(X + 2, Y, Z);
        GameTestChecks.check(
            "placed player interface item restores permission cards",
            placedTile instanceof PlayerInterfaceTile && ((PlayerInterfaceTile) placedTile).getCard(0) != null);
        if (placedTile instanceof PlayerInterfaceTile) {
            ((PlayerInterfaceTile) placedTile).setCard(0, card.copy());
        }
        boolean broken = ContentRegistry.playerInterface.removedByPlayer(world, fake, X + 2, Y, Z, true);
        boolean droppedConfiguredItem = false;
        for (Object object : world.loadedEntityList) {
            if (!(object instanceof EntityItem)) {
                continue;
            }
            EntityItem entityItem = (EntityItem) object;
            if (entityItem.posX < X + 1 || entityItem.posX > X + 4
                || entityItem.posY < Y - 1
                || entityItem.posY > Y + 2
                || entityItem.posZ < Z - 2
                || entityItem.posZ > Z + 2) {
                continue;
            }
            ItemStack dropped = entityItem.getEntityItem();
            if (dropped == null || dropped.getItem() != blockItem) {
                continue;
            }
            PlayerInterfaceTile droppedTile = new PlayerInterfaceTile();
            if (TileItemNbt.apply(dropped, droppedTile) && droppedTile.getCardFor(fake) != null) {
                droppedConfiguredItem = true;
                break;
            }
        }
        GameTestChecks
            .check("player interface block break drops configured item with cards", broken && droppedConfiguredItem);

        InventoryCrafting recipeGrid = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        ItemStack[] recipe = new ItemStack[] { new ItemStack(Items.iron_ingot), new ItemStack(Blocks.glass),
            new ItemStack(Items.iron_ingot), new ItemStack(Blocks.glass), new ItemStack(Items.comparator),
            new ItemStack(Blocks.glass), new ItemStack(Items.iron_ingot), new ItemStack(Blocks.glass),
            new ItemStack(Items.iron_ingot) };
        for (int i = 0; i < recipe.length; i++) {
            recipeGrid.setInventorySlotContents(i, recipe[i]);
        }
        ItemStack crafted = CraftingManager.getInstance()
            .findMatchingRecipe(recipeGrid, world);
        GameTestChecks.check(
            "player interface recipe is registered",
            crafted != null
                && crafted.getItem() == net.minecraft.item.Item.getItemFromBlock(ContentRegistry.playerInterface));

        ItemStack[] cardRecipe = new ItemStack[] { new ItemStack(Items.paper), new ItemStack(Items.iron_ingot),
            new ItemStack(Items.paper), new ItemStack(Items.iron_ingot), new ItemStack(Items.redstone),
            new ItemStack(Items.iron_ingot), new ItemStack(Items.paper), new ItemStack(Items.iron_ingot),
            new ItemStack(Items.paper) };
        for (int i = 0; i < cardRecipe.length; i++) {
            recipeGrid.setInventorySlotContents(i, cardRecipe[i]);
        }
        ItemStack craftedCard = CraftingManager.getInstance()
            .findMatchingRecipe(recipeGrid, world);
        GameTestChecks.check(
            "permission card recipe is registered",
            craftedCard != null && craftedCard.getItem() == ContentRegistry.permissionCard);
        if (craftedCard != null) {
            ContentRegistry.permissionCard.onItemRightClick(craftedCard, world, fake);
            for (int i = 0; i < 9; i++) {
                recipeGrid.setInventorySlotContents(i, null);
            }
            recipeGrid.setInventorySlotContents(0, craftedCard);
            ItemStack cleared = CraftingManager.getInstance()
                .findMatchingRecipe(recipeGrid, world);
            GameTestChecks.check(
                "permission card alone clears its NBT",
                cleared != null && cleared.getItem() == ContentRegistry.permissionCard
                    && cleared.getTagCompound() == null);
        }

        world.setBlockToAir(X, Y, Z);
        world.setBlockToAir(X, Y - 1, Z);
    }
}
