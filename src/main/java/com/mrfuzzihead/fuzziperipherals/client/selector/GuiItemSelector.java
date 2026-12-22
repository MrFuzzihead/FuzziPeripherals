package com.mrfuzzihead.fuzziperipherals.client.selector;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.StatCollector;

import com.mrfuzzihead.fuzziperipherals.content.selector.ContainerItemSelector;

public final class GuiItemSelector extends GuiContainer {

    private static final int BORDER = 0xFF2A2A2A;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFD8D8D8;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_INNER = 0xFF9A9A9A;
    private static final int TEXT = 0xFF303030;
    private static final int TEXT_MUTED = 0xFF555555;

    private static final int SELECTOR_SLOT_BORDER = 0xFF4E4E4E;
    private static final int SELECTOR_SLOT_ACTIVE = 0xFF3D7A4A;
    private static final int TIER_ONE = 0xFFFFFFFF;
    private static final int TIER_TWO = 0xFFBBBBBB;
    private static final int TIER_THREE = 0xFF888888;

    private final ContainerItemSelector container;

    public GuiItemSelector(ContainerItemSelector container) {
        super(container);
        this.container = container;
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, BORDER);
        drawRect(guiLeft + 1, guiTop + 1, guiLeft + xSize - 1, guiTop + ySize - 1, PANEL);
        drawRect(guiLeft + 4, guiTop + 14, guiLeft + xSize - 4, guiTop + 74, PANEL_LIGHT);
        drawRect(guiLeft + 4, guiTop + 80, guiLeft + xSize - 4, guiTop + 162, PANEL_LIGHT);

        for (int i = 0; i < 9; i++) {
            int x = guiLeft + ContainerItemSelector.SELECTOR_X + (i % 3) * 18;
            int y = guiTop + ContainerItemSelector.SELECTOR_Y + (i / 3) * 18;
            drawSelectorSlot(x, y, i, container.isSlotDisplayed(i));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(
                    guiLeft + ContainerItemSelector.INVENTORY_X + col * 18,
                    guiTop + ContainerItemSelector.INVENTORY_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(guiLeft + ContainerItemSelector.INVENTORY_X + col * 18, guiTop + ContainerItemSelector.HOTBAR_Y);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj
            .drawString(StatCollector.translateToLocal("container.fuzziperipherals.item_selector"), 8, 6, TEXT);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, 74, TEXT_MUTED);
        String grid = StatCollector
            .translateToLocalFormatted("gui.fuzziperipherals.item_selector.grid", gridLabel(container.getGridSize()));
        fontRendererObj.drawString(grid, xSize - 8 - fontRendererObj.getStringWidth(grid), 6, TEXT_MUTED);
    }

    private void drawSelectorSlot(int x, int y, int slot, boolean displayed) {
        drawRect(x - 1, y - 1, x + 17, y + 17, displayed ? SELECTOR_SLOT_ACTIVE : SELECTOR_SLOT_BORDER);
        drawRect(x, y, x + 16, y + 16, slotTier(slot));
    }

    private void drawSlot(int x, int y) {
        drawRect(x - 1, y - 1, x + 17, y + 17, BORDER);
        drawRect(x, y, x + 16, y + 16, SLOT);
        drawRect(x + 1, y + 1, x + 15, y + 15, SLOT_INNER);
    }

    private static int slotTier(int slot) {
        if (slot == 0) {
            return TIER_ONE;
        }
        if (slot == 1 || slot == 3 || slot == 4) {
            return TIER_TWO;
        }
        return TIER_THREE;
    }

    private static String gridLabel(int gridSize) {
        switch (gridSize) {
            case 1:
                return StatCollector.translateToLocal("gui.fuzziperipherals.item_selector.grid1");
            case 2:
                return StatCollector.translateToLocal("gui.fuzziperipherals.item_selector.grid2");
            case 3:
                return StatCollector.translateToLocal("gui.fuzziperipherals.item_selector.grid3");
            default:
                return StatCollector.translateToLocal("gui.fuzziperipherals.item_selector.gridEmpty");
        }
    }
}
