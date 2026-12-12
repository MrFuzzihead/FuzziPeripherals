package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.TileGlassesDebugHost;

import dan200.computercraft.api.peripheral.IPeripheral;

/** W0 block, adapter, binding and snapshot checks. Client overlay is a manual test. */
final class GlassesChecks {

    private static final int X = 150;
    private static final int Y = 120;
    private static final int Z = 8;

    private GlassesChecks() {}

    static void run(World world) {
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ContentRegistry.glassesDebugHost == null) {
            return;
        }
        IntegrationTestSupport.placeStack(world, X, Y, Z, new ItemStack(ContentRegistry.glassesDebugHost));
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("glasses debug host resolves", peripheral != null);
        GameTestChecks
            .check("glasses debug host type", peripheral != null && "glasses_debug".equals(peripheral.getType()));
        for (String method : new String[] { "sync", "getGuid", "getUsers", "getSurface", "addText", "clear" }) {
            GameTestChecks
                .check("glasses host exposes " + method, IntegrationTestSupport.hasMethod(peripheral, method));
        }
        Object[] guid = IntegrationTestSupport.call(peripheral, "getGuid");
        GameTestChecks.check("glasses getGuid returns a string", guid != null && guid[0] instanceof String);

        Object[] added = IntegrationTestSupport.call(peripheral, "addText", 1.0, 2.0, "w0", 0xFFFFFF);
        GameTestChecks.check("glasses addText returns an object", added != null && added[0] != null);
        Object[] users = IntegrationTestSupport.call(peripheral, "getUsers");
        GameTestChecks.check("glasses getUsers returns a table", users != null && users[0] instanceof java.util.Map);
        IntegrationTestSupport.call(peripheral, "sync");

        TileEntity tile = world.getTileEntity(X, Y, Z);
        GameTestChecks.check("glasses debug host tile exists", tile instanceof TileGlassesDebugHost);
        if (!(tile instanceof TileGlassesDebugHost)) {
            return;
        }
        TileGlassesDebugHost host = (TileGlassesDebugHost) tile;
        long terminalId = host.getTerminalId();
        GameTestChecks.check("glasses host has a terminal id", terminalId > 0L);
        GameTestChecks.check(
            "glasses surface has the text",
            host.getSurface()
                .snapshotTexts()
                .size() == 1);

        ItemStack glasses = new ItemStack(ContentRegistry.glasses);
        ItemGlasses item = (ItemGlasses) glasses.getItem();
        item.setTerminalId(glasses, terminalId);
        GameTestChecks.check("glasses item stores terminal id", item.getTerminalId(glasses) == terminalId);
        GameTestChecks.check(
            "glasses item format is stable",
            TerminalId.format(terminalId)
                .equals(TerminalId.format(item.getTerminalId(glasses))));

        FakePlayer fake = FakePlayerFactory.getMinecraft((net.minecraft.world.WorldServer) world);
        fake.inventory.mainInventory[fake.inventory.currentItem] = glasses;
        world.setBlockMetadataWithNotify(X, Y, Z, 0, 3);
        net.minecraft.block.Block block = world.getBlock(X, Y, Z);
        boolean bound = block.onBlockActivated(world, X, Y, Z, fake, 2, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check("glasses bind action succeeds", bound);
        GameTestChecks.check("glasses bind writes terminal id", item.getTerminalId(fake.getHeldItem()) == terminalId);

        NBTTagCompound tag = new NBTTagCompound();
        host.writeToNBT(tag);
        TileGlassesDebugHost loaded = new TileGlassesDebugHost();
        loaded.readFromNBT(tag);
        GameTestChecks.check("glasses host terminal id survives NBT", loaded.getTerminalId() == terminalId);

        IntegrationTestSupport.call(peripheral, "clear");
        GameTestChecks.check(
            "glasses clear removes the text",
            host.getSurface()
                .snapshotTexts()
                .isEmpty());

        world.setBlockToAir(X, Y, Z);
    }
}
