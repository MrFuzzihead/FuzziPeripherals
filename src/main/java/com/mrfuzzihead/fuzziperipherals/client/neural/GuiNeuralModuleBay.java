package com.mrfuzzihead.fuzziperipherals.client.neural;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerNeuralModuleBay;

/** Minimal generated-in-code GUI for the owner-only Neural Module Bay. */
public final class GuiNeuralModuleBay extends GuiContainer {

    private static final int BORDER = 0xFF2A2A2A;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFD8D8D8;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_INNER = 0xFF9A9A9A;
    private static final int TEXT = 0xFF303030;
    private static final int TEXT_MUTED = 0xFF555555;

    private final ContainerNeuralModuleBay container;

    public GuiNeuralModuleBay(EntityPlayer player, ItemStack targetStack) {
        this(new ContainerNeuralModuleBay(player, targetStack));
    }

    public GuiNeuralModuleBay(ContainerNeuralModuleBay container) {
        super(container);
        this.container = container;
        xSize = 176;
        ySize = container.getHotbarY() + 26;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, BORDER);
        drawRect(guiLeft + 1, guiTop + 1, guiLeft + xSize - 1, guiTop + ySize - 1, PANEL);
        drawRect(guiLeft + 4, guiTop + 14, guiLeft + xSize - 4, guiTop + container.getBayY() - 2, PANEL_LIGHT);
        drawRect(
            guiLeft + 4,
            guiTop + container.getBayY() - 2,
            guiLeft + xSize - 4,
            guiTop + container.getInventoryY() - 2,
            PANEL_LIGHT);
        drawRect(guiLeft + 4, guiTop + container.getInventoryY() - 2, guiLeft + xSize - 4, guiTop + 160, PANEL_LIGHT);

        int moduleSlots = container.getModuleSlotCount();
        int moduleColumns = container.getModuleColumns();
        for (int i = 0; i < moduleSlots; i++) {
            drawSlot(
                guiLeft + ContainerNeuralModuleBay.MODULE_X + (i % moduleColumns) * 18,
                guiTop + ContainerNeuralModuleBay.MODULE_Y + (i / moduleColumns) * 18);
        }
        int baySlots = container.getBaySlotCount();
        for (int i = 0; i < baySlots; i++) {
            drawSlot(
                guiLeft + ContainerNeuralModuleBay.BAY_X + (i % 9) * 18,
                guiTop + container.getBayY() + (i / 9) * 18);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(
                    guiLeft + ContainerNeuralModuleBay.INVENTORY_X + col * 18,
                    guiTop + container.getInventoryY() + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(guiLeft + ContainerNeuralModuleBay.INVENTORY_X + col * 18, guiTop + container.getHotbarY());
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString("Neural Module Bay", 8, 5, TEXT);
        fontRendererObj.drawString("Modules", 8, 12, TEXT_MUTED);
        fontRendererObj.drawString("Bay Hardware", 8, container.getBayY() - 10, TEXT_MUTED);
        fontRendererObj.drawString("Inventory", 8, container.getInventoryY() - 10, TEXT_MUTED);
    }

    private void drawSlot(int x, int y) {
        drawRect(x - 1, y - 1, x + 17, y + 17, BORDER);
        drawRect(x, y, x + 16, y + 16, SLOT);
        drawRect(x + 1, y + 1, x + 15, y + 15, SLOT_INNER);
    }
}
