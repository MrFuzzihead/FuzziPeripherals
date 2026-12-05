package com.mrfuzzihead.fuzziperipherals.client.selector;

import net.minecraft.client.gui.inventory.GuiContainer;

import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.content.selector.ContainerItemSelector;

public final class GuiItemSelector extends GuiContainer {

    public GuiItemSelector(ContainerItemSelector container) {
        super(container);
        xSize = 176;
        ySize = 166;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, 0xFF202020);
        drawRect(guiLeft + 7, guiTop + 83, guiLeft + 169, guiTop + 83 + 3 * 18, 0xFF303030);
        drawRect(guiLeft + 7, guiTop + 141, guiLeft + 169, guiTop + 141 + 18, 0xFF303030);
        for (int i = 0; i < 9; i++) {
            int x = guiLeft + 62 + (i % 3) * 18;
            int y = guiTop + 18 + (i / 3) * 18;
            drawRect(x, y, x + 16, y + 16, 0xFF555555);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString("Item Selector", 8, 6, 0xFFFFFF);
        fontRendererObj.drawString("Inventory", 8, 73, 0xFFFFFF);
    }
}
