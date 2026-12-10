package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.content.turtle.RidableTurtleEntity;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeRidable;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import dan200.computercraft.shared.turtle.items.ITurtleItem;
import dan200.computercraft.shared.util.ImpostorRecipe;

/** Real turtle upgrade, entity-spawn and peripheral checks for the Ridable upgrade. */
final class RidableTurtleChecks {

    private static final int X = 430;
    private static final int Y = 120;
    private static final int Z = 8;

    private RidableTurtleChecks() {}

    private static boolean hasUpgradeRecipe() {
        for (Object recipe : CraftingManager.getInstance()
            .getRecipeList()) {
            if (recipe instanceof ImpostorRecipe) {
                ItemStack output = ((ImpostorRecipe) recipe).getRecipeOutput();
                if (output != null && output.getItem() instanceof ITurtleItem) {
                    ITurtleItem item = (ITurtleItem) output.getItem();
                    if (item.getUpgrade(output, TurtleSide.Left) instanceof TurtleUpgradeRidable
                        || item.getUpgrade(output, TurtleSide.Right) instanceof TurtleUpgradeRidable) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    static void run(World world) {
        ITurtleUpgrade upgrade = ComputerCraft.getTurtleUpgrade(TurtleUpgradeRidable.UPGRADE_ID);
        GameTestChecks.check("Ridable turtle: upgrade registered", upgrade instanceof TurtleUpgradeRidable);
        if (!(upgrade instanceof TurtleUpgradeRidable)) {
            return;
        }
        GameTestChecks.check("Ridable turtle: NEI recipe registered", hasUpgradeRecipe());
        world.setBlock(X, Y, Z, ComputerCraft.Blocks.turtle, 0, 3);
        if (!(world.getTileEntity(X, Y, Z) instanceof TileTurtle)) {
            GameTestChecks.check("Ridable turtle: tile exists", false);
            return;
        }
        TileTurtle tile = (TileTurtle) world.getTileEntity(X, Y, Z);
        tile.createServerComputer();
        ITurtleAccess access = tile.getAccess();
        access.setUpgrade(TurtleSide.Left, upgrade);
        ((TurtleUpgradeRidable) upgrade).update(access, TurtleSide.Left);
        RidableTurtleEntity entity = TurtleUpgradeRidable.findFor(access);
        GameTestChecks.check("Ridable turtle: entity spawned", entity != null);
        if (entity == null) {
            return;
        }
        IPeripheral peripheral = access.getPeripheral(TurtleSide.Left);
        GameTestChecks
            .check("Ridable turtle: peripheral type", peripheral != null && "ridable".equals(peripheral.getType()));
        GameTestChecks.check(
            "Ridable turtle: methods",
            peripheral != null && IntegrationTestSupport.hasMethod(peripheral, "getEntity")
                && IntegrationTestSupport.hasMethod(peripheral, "mountNearbyEntity")
                && IntegrationTestSupport.hasMethod(peripheral, "unmount")
                && IntegrationTestSupport.hasMethod(peripheral, "up"));
        Object[] rider = IntegrationTestSupport.call(peripheral, "getEntity");
        GameTestChecks.check("Ridable turtle: empty rider table", rider != null && rider.length > 0);
        world.setBlockToAir(X, Y, Z);
        entity.onUpdate();
        GameTestChecks.check("Ridable turtle: breaking turtle removes mount", entity.isDead);
    }
}
