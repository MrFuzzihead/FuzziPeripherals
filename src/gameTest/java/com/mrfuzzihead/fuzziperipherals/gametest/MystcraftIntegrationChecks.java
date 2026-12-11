package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.mystcraft.MystcraftAccess;
import com.xcompwiz.mystcraft.data.ModBlocks;
import com.xcompwiz.mystcraft.data.ModItems;
import com.xcompwiz.mystcraft.tileentity.TileEntityDesk;

import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Real Mystcraft writing-desk and API initialization checks. */
final class MystcraftIntegrationChecks {

    private static final int X = 410;
    private static final int Y = 120;
    private static final int Z = 8;

    private MystcraftIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("Mystcraft")) {
            return;
        }
        GameTestChecks.check("Mystcraft integration: module loaded", ModuleRegistry.isLoaded("mystcraft"));
        GameTestChecks.check("Mystcraft integration: API initialized", MystcraftAccess.pageApi != null);
        Block desk = ModBlocks.writingdesk;
        GameTestChecks.check("Mystcraft integration: writing desk exists", desk != null);
        if (desk == null) {
            return;
        }
        world.setBlock(X, Y, Z, desk, 0, 3);
        world.setBlock(X, Y, Z + 1, desk, 8, 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check(
            "Mystcraft integration: writing desk resolves",
            IntegrationTestSupport.hasType(peripheral, "mystcraft_writing_desk"));
        GameTestChecks.check(
            "Mystcraft integration: writing desk exposes capacity",
            IntegrationTestSupport.hasMethod(peripheral, "getMaxNotebookCount"));
        Object[] result = IntegrationTestSupport.call(peripheral, "getMaxNotebookCount");
        GameTestChecks
            .check("Mystcraft integration: writing desk callable", result != null && result[0] instanceof Number);
        GameTestChecks.check(
            "Mystcraft integration: writing desk exposes last notebook slot",
            IntegrationTestSupport.hasMethod(peripheral, "getLastNotebookSlot"));
        Object[] last = IntegrationTestSupport.call(peripheral, "getLastNotebookSlot");
        GameTestChecks.check(
            "Mystcraft integration: empty desk reports no notebook",
            last != null && last.length > 0 && last[0] instanceof Number && ((Number) last[0]).intValue() == 0);

        TileEntityDesk deskTile = (TileEntityDesk) world.getTileEntity(X, Y, Z);
        EntityPlayer player = FakePlayerFactory.getMinecraft((WorldServer) world);
        ItemStack page = new ItemStack(ModItems.page);
        MystcraftAccess.pageApi.setPageSymbol(page, "link");
        ItemStack portfolio = new ItemStack(ModItems.portfolio);
        ItemStack remainder = ModItems.portfolio instanceof com.xcompwiz.mystcraft.api.item.IItemPageCollection
            ? ((com.xcompwiz.mystcraft.api.item.IItemPageCollection) ModItems.portfolio)
                .addPage(player, portfolio, page)
            : page;
        GameTestChecks.check("Mystcraft integration: notebook accepts page", remainder == null);
        deskTile.setInventorySlotContents(deskTile.getMainInventorySize(), portfolio);
        GameTestChecks
            .check("Mystcraft integration: notebook slot accepts notebook", deskTile.getTabItem((byte) 0) != null);
        GameTestChecks.check(
            "Mystcraft integration: notebook name callable",
            IntegrationTestSupport.call(peripheral, "getNotebookName", 1) != null);
        Object[] size = IntegrationTestSupport.call(peripheral, "getNotebookSize", 1);
        GameTestChecks.check(
            "Mystcraft integration: notebook page count",
            size != null && size.length > 0 && size[0] instanceof Number && ((Number) size[0]).intValue() == 1);
        GameTestChecks.check(
            "Mystcraft integration: notebook page readable",
            IntegrationTestSupport.call(peripheral, "getNotebookStackInSlot", 1, 1) != null);
        Object[] lastFilled = IntegrationTestSupport.call(peripheral, "getLastNotebookSlot");
        GameTestChecks.check(
            "Mystcraft integration: filled notebook slot reported",
            lastFilled != null && lastFilled.length > 0 && ((Number) lastFilled[0]).intValue() == 1);

        world.setBlock(X + 1, Y, Z, Blocks.chest, 0, 3);
        Object[] pushed = IntegrationTestSupport.call(peripheral, "pushNotebookPage", 1, "east", 1);
        GameTestChecks.check(
            "Mystcraft integration: notebook page pushes to chest",
            pushed != null && pushed.length > 0 && ((Number) pushed[0]).intValue() == 1);
        Object[] sizeAfterPush = IntegrationTestSupport.call(peripheral, "getNotebookSize", 1);
        GameTestChecks.check(
            "Mystcraft integration: pushed page leaves notebook",
            sizeAfterPush != null && sizeAfterPush.length > 0 && ((Number) sizeAfterPush[0]).intValue() == 0);
        Object[] pulled = IntegrationTestSupport.call(peripheral, "pullNotebookPage", 1, "east", 1);
        GameTestChecks.check(
            "Mystcraft integration: notebook page pulls from chest",
            pulled != null && pulled.length > 0 && Boolean.TRUE.equals(pulled[0]));
    }
}
