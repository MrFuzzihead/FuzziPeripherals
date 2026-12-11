package com.mrfuzzihead.fuzziperipherals.client.rack;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;

import com.mrfuzzihead.fuzziperipherals.content.rack.ContainerPeripheralRack;
import com.mrfuzzihead.fuzziperipherals.content.rack.TilePeripheralRack;

/** Minimal generated-in-code GUI for the peripheral rack. */
public final class GuiPeripheralRack extends GuiContainer {

    private static final int BORDER = 0xFF2A2A2A;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFD8D8D8;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_INNER = 0xFF9A9A9A;
    private static final int TEXT = 0xFF303030;
    private static final int TEXT_MUTED = 0xFF555555;

    public GuiPeripheralRack(EntityPlayer player, TilePeripheralRack tile) {
        super(new ContainerPeripheralRack(player.inventory, tile));
        xSize = 176;
        ySize = 166;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, BORDER);
        drawRect(guiLeft + 1, guiTop + 1, guiLeft + xSize - 1, guiTop + ySize - 1, PANEL);
        drawRect(guiLeft + 4, guiTop + 14, guiLeft + xSize - 4, guiTop + 62, PANEL_LIGHT);
        drawRect(guiLeft + 4, guiTop + 70, guiLeft + xSize - 4, guiTop + 160, PANEL_LIGHT);
        for (int i = 0; i < TilePeripheralRack.slotCount(); i++) {
            drawSlot(
                guiLeft + ContainerPeripheralRack.SLOT_X + (i % 3) * 18,
                guiTop + ContainerPeripheralRack.SLOT_Y + (i / 3) * 18);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(
                    guiLeft + ContainerPeripheralRack.INVENTORY_X + col * 18,
                    guiTop + ContainerPeripheralRack.INVENTORY_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(
                guiLeft + ContainerPeripheralRack.INVENTORY_X + col * 18,
                guiTop + ContainerPeripheralRack.HOTBAR_Y);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString("Peripheral Rack", 8, 5, TEXT);
        fontRendererObj.drawString("Modules", 8, 64, TEXT_MUTED);
        fontRendererObj.drawString("Inventory", 8, 74, TEXT_MUTED);
    }

    private void drawSlot(int x, int y) {
        drawRect(x - 1, y - 1, x + 17, y + 17, BORDER);
        drawRect(x, y, x + 16, y + 16, SLOT);
        drawRect(x + 1, y + 1, x + 15, y + 15, SLOT_INNER);
    }
}
