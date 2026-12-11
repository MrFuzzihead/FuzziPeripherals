package com.mrfuzzihead.fuzziperipherals.client.player;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.content.player.ContainerPlayerInterface;
import com.mrfuzzihead.fuzziperipherals.content.player.ItemPermissionCard;
import com.mrfuzzihead.fuzziperipherals.content.player.PlayerInterfaceTile;

public class GuiPlayerInterface extends GuiContainer {

    private static final int BORDER = 0xFF2A2A2A;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFD8D8D8;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_INNER = 0xFF9A9A9A;
    private static final int TEXT = 0xFF303030;
    private static final int TEXT_MUTED = 0xFF555555;

    private final PlayerInterfaceTile tile;

    public GuiPlayerInterface(EntityPlayer player, PlayerInterfaceTile tile) {
        super(new ContainerPlayerInterface(player, tile));
        this.tile = tile;
        xSize = 176;
        ySize = 166;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, BORDER);
        drawRect(guiLeft + 1, guiTop + 1, guiLeft + xSize - 1, guiTop + ySize - 1, PANEL);
        drawRect(guiLeft + 4, guiTop + 16, guiLeft + xSize - 4, guiTop + 40, PANEL_LIGHT);
        drawRect(guiLeft + 4, guiTop + 68, guiLeft + xSize - 4, guiTop + 160, PANEL_LIGHT);

        for (int i = 0; i < PlayerInterfaceTile.CARD_SLOTS; i++) {
            drawSlot(guiLeft + ContainerPlayerInterface.CARD_X + i * 18, guiTop + ContainerPlayerInterface.CARD_Y);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(
                    guiLeft + ContainerPlayerInterface.INVENTORY_X + col * 18,
                    guiTop + ContainerPlayerInterface.INVENTORY_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(
                guiLeft + ContainerPlayerInterface.INVENTORY_X + col * 18,
                guiTop + ContainerPlayerInterface.HOTBAR_Y);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString("Player Interface", 8, 6, TEXT);
        fontRendererObj.drawString("Permission cards", ContainerPlayerInterface.CARD_X, 43, TEXT_MUTED);
        fontRendererObj.drawString(cardSummary(), 8, 54, TEXT_MUTED);
        fontRendererObj.drawString(
            "Input: " + side(tile.getInputSide()) + "   Output: " + side(tile.getOutputSide()),
            8,
            64,
            TEXT_MUTED);
        fontRendererObj.drawString("Inventory", 8, 74, TEXT_MUTED);
    }

    private void drawSlot(int x, int y) {
        drawRect(x - 1, y - 1, x + 17, y + 17, BORDER);
        drawRect(x, y, x + 16, y + 16, SLOT);
        drawRect(x + 1, y + 1, x + 15, y + 15, SLOT_INNER);
    }

    private String cardSummary() {
        for (int slot = 0; slot < PlayerInterfaceTile.CARD_SLOTS; slot++) {
            net.minecraft.item.ItemStack card = tile.getCard(slot);
            if (card != null && card.getItem() instanceof ItemPermissionCard) {
                return "Card: R=" + ItemPermissionCard.flag(card, ItemPermissionCard.TAG_GET_STACKS)
                    + " W="
                    + ItemPermissionCard.flag(card, ItemPermissionCard.TAG_WITHDRAW)
                    + " D="
                    + ItemPermissionCard.flag(card, ItemPermissionCard.TAG_DEPOSIT);
            }
        }
        return "Card: none";
    }

    private static String side(ForgeDirection side) {
        return side == null ? "none"
            : side.name()
                .toLowerCase(java.util.Locale.ENGLISH);
    }
}
