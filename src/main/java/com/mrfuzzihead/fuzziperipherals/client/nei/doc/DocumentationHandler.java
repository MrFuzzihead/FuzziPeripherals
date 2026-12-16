package com.mrfuzzihead.fuzziperipherals.client.nei.doc;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.api.IOverlayHandler;
import codechicken.nei.api.IRecipeOverlayRenderer;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.ICraftingHandler;
import codechicken.nei.recipe.IUsageHandler;

/** Renders documentation pages through NEI's item usage and recipe pages. */
@SuppressWarnings("deprecation")
public class DocumentationHandler implements ICraftingHandler, IUsageHandler {

    public static final int WIDTH = 166;

    private final List<String> pages;
    private final ItemStack stack;

    public DocumentationHandler() {
        this(null, null);
    }

    private DocumentationHandler(ItemStack stack, List<String> pages) {
        this.stack = stack;
        this.pages = pages;
    }

    private DocumentationHandler forIngredients(Object... ingredients) {
        for (Object ingredient : ingredients) {
            if (!(ingredient instanceof ItemStack)) {
                continue;
            }
            ItemStack item = (ItemStack) ingredient;
            List<String> found = DocumentationRegistry.getPages(item);
            if (found != null && !found.isEmpty()) {
                return new DocumentationHandler(item, found);
            }
        }
        return this;
    }

    @Override
    public ICraftingHandler getRecipeHandler(String input, Object... ingredients) {
        return "item".equals(input) ? forIngredients(ingredients) : this;
    }

    @Override
    public IUsageHandler getUsageHandler(String output, Object... ingredients) {
        return "item".equals(output) ? forIngredients(ingredients) : this;
    }

    @Override
    public String getRecipeName() {
        return stack == null ? "Documentation"
            : stack.getDisplayName()
                .trim();
    }

    @Override
    public int numRecipes() {
        return pages == null ? 0 : pages.size();
    }

    @Override
    public void drawBackground(int recipe) {}

    @Override
    public void drawForeground(int recipe) {
        if (pages == null || recipe < 0 || recipe >= pages.size()) {
            return;
        }
        FontRenderer renderer = GuiDraw.fontRenderer;
        if (renderer == null) {
            return;
        }
        List<?> lines = renderer.listFormattedStringToWidth(pages.get(recipe), WIDTH - 12);
        int y = 18;
        for (Object value : lines) {
            String line = (String) value;
            renderer.drawString(line, WIDTH / 2 - renderer.getStringWidth(line) / 2, y, -12566464, false);
            y += renderer.FONT_HEIGHT + 1;
        }
    }

    @Override
    public List<PositionedStack> getIngredientStacks(int recipe) {
        return Collections.emptyList();
    }

    @Override
    public List<PositionedStack> getOtherStacks(int recipe) {
        return Collections.emptyList();
    }

    @Override
    public PositionedStack getResultStack(int recipe) {
        return stack == null ? null : new PositionedStack(stack, WIDTH / 2 - 9, 0, false);
    }

    @Override
    public void onUpdate() {}

    @Override
    public boolean hasOverlay(GuiContainer gui, Container container, int recipe) {
        return false;
    }

    @Override
    public IRecipeOverlayRenderer getOverlayRenderer(GuiContainer gui, int recipe) {
        return null;
    }

    @Override
    public IOverlayHandler getOverlayHandler(GuiContainer gui, int recipe) {
        return null;
    }

    @Override
    public int recipiesPerPage() {
        return 1;
    }

    @Override
    public List<String> handleTooltip(GuiRecipe<?> gui, List<String> current, int recipe) {
        return current;
    }

    @Override
    public List<String> handleItemTooltip(GuiRecipe<?> gui, ItemStack itemStack, List<String> current, int recipe) {
        return current;
    }

    @Override
    public boolean keyTyped(GuiRecipe<?> gui, char character, int recipe, int key) {
        return false;
    }

    @Override
    public boolean mouseClicked(GuiRecipe<?> gui, int button, int recipe) {
        return false;
    }
}
