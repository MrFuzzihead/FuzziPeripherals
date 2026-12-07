package com.mrfuzzihead.fuzziperipherals.client.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeShears;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeXP;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.turtle.items.TurtleItemFactory;

/**
 * Shows the ComputerCraft turtle-upgrade recipes to NEI.
 *
 * <p>
 * ComputerCraft's {@code TurtleUpgradeRecipe} is a custom {@code IRecipe}, so NEI's shaped/shapeless handlers cannot
 * discover it. This handler mirrors the two supported input layouts: a base turtle plus one upgrade item, producing
 * either a left- or right-upgraded turtle. Both normal and advanced turtles are shown.
 */
public class TurtleUpgradeRecipeHandler extends TemplateRecipeHandler {

    private static final int[] UPGRADE_IDS = { TurtleUpgradeShears.UPGRADE_ID, TurtleUpgradeXP.UPGRADE_ID };

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("nei.fuzziperipherals.turtle_upgrade");
    }

    @Override
    public String getGuiTexture() {
        return "textures/gui/container/crafting_table.png";
    }

    @Override
    public void drawExtras(int recipe) {
        CachedTurtleUpgradeRecipe cached = (CachedTurtleUpgradeRecipe) arecipes.get(recipe);
        GuiDraw.drawString(cached.detail, 8, 52, 0x404040);
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if ("all".equals(outputId) || "crafting".equals(outputId)) {
            arecipes.addAll(createRecipes());
        } else {
            super.loadCraftingRecipes(outputId, results);
        }
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        if (result == null) {
            return;
        }
        for (CachedTurtleUpgradeRecipe recipe : createRecipes()) {
            if (NEIServerUtils.areStacksSameTypeWithNBT(recipe.getResult().item, result)) {
                arecipes.add(recipe);
            }
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (ingredient == null) {
            return;
        }
        for (CachedTurtleUpgradeRecipe recipe : createRecipes()) {
            if (recipe.contains(recipe.getIngredients(), ingredient)) {
                recipe.setIngredientPermutation(recipe.getIngredients(), ingredient);
                arecipes.add(recipe);
            }
        }
    }

    private List<CachedTurtleUpgradeRecipe> createRecipes() {
        List<CachedTurtleUpgradeRecipe> recipes = new ArrayList<>();
        for (int upgradeId : UPGRADE_IDS) {
            ITurtleUpgrade upgrade = ComputerCraft.getTurtleUpgrade(upgradeId);
            if (upgrade == null || upgrade.getCraftingItem() == null) {
                continue;
            }
            for (ComputerFamily family : new ComputerFamily[] { ComputerFamily.Normal, ComputerFamily.Advanced }) {
                ItemStack turtle = TurtleItemFactory.create(-1, null, null, family, null, null, 0, null, null);
                if (turtle == null) {
                    continue;
                }
                addRecipe(recipes, turtle, upgrade, family, TurtleSide.Left);
                addRecipe(recipes, turtle, upgrade, family, TurtleSide.Right);
            }
        }
        return recipes;
    }

    List<ItemStack> getItemListEntries() {
        List<ItemStack> entries = new ArrayList<>();
        for (CachedTurtleUpgradeRecipe recipe : createRecipes()) {
            entries.add(recipe.getResult().item.copy());
        }
        return entries;
    }

    private void addRecipe(List<CachedTurtleUpgradeRecipe> recipes, ItemStack turtle, ITurtleUpgrade upgrade,
        ComputerFamily family, TurtleSide side) {
        ItemStack result = TurtleItemFactory.create(
            -1,
            null,
            null,
            family,
            side == TurtleSide.Left ? upgrade : null,
            side == TurtleSide.Right ? upgrade : null,
            0,
            null,
            null);
        if (result != null) {
            recipes.add(new CachedTurtleUpgradeRecipe(turtle, upgrade.getCraftingItem(), result, family, side));
        }
    }

    public class CachedTurtleUpgradeRecipe extends CachedRecipe {

        private final PositionedStack turtle;
        private final PositionedStack upgrade;
        private final PositionedStack result;
        private final String detail;

        CachedTurtleUpgradeRecipe(ItemStack turtle, ItemStack upgrade, ItemStack result, ComputerFamily family,
            TurtleSide side) {
            this.turtle = new PositionedStack(turtle, 25, 6, false);
            this.upgrade = new PositionedStack(upgrade, 43, 6, false);
            this.result = new PositionedStack(result, 119, 24, false);
            this.detail = (family == ComputerFamily.Advanced ? "Advanced" : "Normal") + " / "
                + (side == TurtleSide.Left ? "Left" : "Right");
        }

        @Override
        public List<PositionedStack> getIngredients() {
            List<PositionedStack> ingredients = new ArrayList<>();
            ingredients.add(turtle);
            ingredients.add(upgrade);
            return ingredients;
        }

        @Override
        public PositionedStack getResult() {
            return result;
        }
    }
}
