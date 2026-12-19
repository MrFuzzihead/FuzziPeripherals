package com.mrfuzzihead.fuzziperipherals.client.neural;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerPeripheralBayItem;

/** Minimal hardware-slot GUI for configuring a held Peripheral Bay module item. */
public final class GuiPeripheralBayItem extends GuiContainer {

    private static final int BORDER = 0xFF2A2A2A;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFD8D8D8;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_INNER = 0xFF9A9A9A;
    private static final int TEXT = 0xFF303030;
    private static final int TEXT_MUTED = 0xFF555555;

    private final ContainerPeripheralBayItem container;

    public GuiPeripheralBayItem(EntityPlayer player, ItemStack targetStack) {
        this(new ContainerPeripheralBayItem(player, targetStack));
    }

    public GuiPeripheralBayItem(ContainerPeripheralBayItem container) {
        super(container);
        this.container = container;
        xSize = 176;
        ySize = 142;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, BORDER);
        drawRect(guiLeft + 1, guiTop + 1, guiLeft + xSize - 1, guiTop + ySize - 1, PANEL);
        drawRect(guiLeft + 4, guiTop + 14, guiLeft + xSize - 4, guiTop + 46, PANEL_LIGHT);
        drawRect(guiLeft + 4, guiTop + 50, guiLeft + xSize - 4, guiTop + 68, PANEL_LIGHT);
        drawRect(guiLeft + 4, guiTop + 70, guiLeft + xSize - 4, guiTop + 130, PANEL_LIGHT);

        int slots = container.getBaySlotCount();
        for (int i = 0; i < slots; i++) {
            drawSlot(
                guiLeft + ContainerPeripheralBayItem.BAY_X + (i % 9) * 18,
                guiTop + ContainerPeripheralBayItem.BAY_Y + (i / 9) * 18);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(
                    guiLeft + ContainerPeripheralBayItem.INVENTORY_X + col * 18,
                    guiTop + ContainerPeripheralBayItem.INVENTORY_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(
                guiLeft + ContainerPeripheralBayItem.INVENTORY_X + col * 18,
                guiTop + ContainerPeripheralBayItem.HOTBAR_Y);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString("Peripheral Bay", 8, 5, TEXT);
        fontRendererObj.drawString("Hardware", 8, 14, TEXT_MUTED);
        fontRendererObj.drawString("Inventory", 8, 50, TEXT_MUTED);
    }

    private void drawSlot(int x, int y) {
        drawRect(x - 1, y - 1, x + 17, y + 17, BORDER);
        drawRect(x, y, x + 16, y + 16, SLOT);
        drawRect(x + 1, y + 1, x + 15, y + 15, SLOT_INNER);
    }
}
