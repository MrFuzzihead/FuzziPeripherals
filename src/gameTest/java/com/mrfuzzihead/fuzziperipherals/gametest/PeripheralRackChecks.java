package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.rack.TilePeripheralRack;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.peripheral.PeripheralType;
import dan200.computercraft.shared.peripheral.common.PeripheralItemFactory;

/** Real rack block, module lifecycle and wrapper checks. */
final class PeripheralRackChecks {

    private static final int X = 380;
    private static final int Y = 120;
    private static final int Z = 8;

    private PeripheralRackChecks() {}

    static void run(World world) {
        GameTestChecks.check("peripheral rack: module loaded", ModuleRegistry.isLoaded("peripheral_rack"));
        GameTestChecks.check("peripheral rack: block registered", ContentRegistry.peripheralRack != null);
        GameTestChecks.check("peripheral rack: debug module block registered", ContentRegistry.debugPeripheral != null);
        if (ContentRegistry.peripheralRack == null || ContentRegistry.debugPeripheral == null) {
            return;
        }
        world.setBlock(X, Y, Z, ContentRegistry.peripheralRack, 0, 3);
        TileEntity tile = world.getTileEntity(X, Y, Z);
        if (!(tile instanceof TilePeripheralRack)) {
            GameTestChecks.check("peripheral rack: tile exists", false);
            return;
        }
        TilePeripheralRack rack = (TilePeripheralRack) tile;
        rack.setInventorySlotContents(0, new ItemStack(ContentRegistry.debugPeripheral));
        GameTestChecks
            .check("peripheral rack: module is stored", rack.getStackInSlot(0) != null && rack.getModule(0) != null);
        rack.setInventorySlotContents(1, new ItemStack(Blocks.stone));
        GameTestChecks.check("peripheral rack: non-peripheral block is rejected", rack.getModule(1) == null);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check(
            "peripheral rack: resolves as peripheral_rack",
            IntegrationTestSupport.hasType(peripheral, "peripheral_rack"));
        Object[] listed = IntegrationTestSupport.call(peripheral, "list");
        GameTestChecks.check(
            "peripheral rack: list returns a module",
            listed != null && listed[0] instanceof Map && !((Map<?, ?>) listed[0]).isEmpty());
        Object[] wrapped = IntegrationTestSupport.call(peripheral, "wrap", 1);
        GameTestChecks
            .check("peripheral rack: wrap returns a Lua object", wrapped != null && wrapped[0] instanceof ILuaObject);
        if (wrapped != null && wrapped[0] instanceof ILuaObject) {
            GameTestChecks.check(
                "peripheral rack: wrapper exposes module methods",
                java.util.Arrays.asList(((ILuaObject) wrapped[0]).getMethodNames())
                    .contains("getSide"));
        }
        NBTTagCompound saved = new NBTTagCompound();
        rack.writeToNBT(saved);
        TilePeripheralRack reloaded = new TilePeripheralRack();
        reloaded.setWorldObj(world);
        reloaded.xCoord = X;
        reloaded.yCoord = Y;
        reloaded.zCoord = Z;
        reloaded.readFromNBT(saved);
        GameTestChecks.check(
            "peripheral rack: module survives NBT round-trip",
            "debug_peripheral".equals(reloaded.getModuleType(0)));
        GameTestChecks.check(
            "peripheral rack: contents drop from the tile",
            rack.dropContents()
                .size() == 1);
        world.setBlockToAir(X, Y, Z);

        // Detached computer and display/network tiles are not useful modules. A wireless modem is
        // the one CC block whose peripheral can operate from the rack position without its own block.
        int cx = X + 2;
        world.setBlock(cx, Y, Z, ContentRegistry.peripheralRack, 0, 3);
        TilePeripheralRack external = (TilePeripheralRack) world.getTileEntity(cx, Y, Z);
        external.setInventorySlotContents(0, new ItemStack(ComputerCraft.Blocks.turtle));
        GameTestChecks.check("peripheral rack: turtle is rejected", external.getModule(0) == null);
        external.setInventorySlotContents(0, PeripheralItemFactory.create(PeripheralType.WirelessModem, null, 1));
        GameTestChecks.check("peripheral rack: wireless modem is accepted", external.getModule(0) != null);
        GameTestChecks.check(
            "peripheral rack: wireless modem survives NBT round-trip",
            modemSurvivesRoundTrip(external, "modem"));
        external.setInventorySlotContents(0, new ItemStack(ComputerCraft.Blocks.advancedWirelessModem));
        GameTestChecks.check("peripheral rack: ender modem is accepted", external.getModule(0) != null);
        GameTestChecks
            .check("peripheral rack: ender modem survives NBT round-trip", modemSurvivesRoundTrip(external, "modem"));
        external.setInventorySlotContents(0, null);

        checkRejected(external, "chest", new ItemStack(Blocks.chest));
        checkRejected(external, "wired modem", PeripheralItemFactory.create(PeripheralType.WiredModem, null, 1));
        checkRejected(external, "monitor", PeripheralItemFactory.create(PeripheralType.Monitor, null, 1));
        checkRejected(
            external,
            "advanced monitor",
            PeripheralItemFactory.create(PeripheralType.AdvancedMonitor, null, 1));
        checkRejected(external, "relay", new ItemStack(ComputerCraft.Blocks.redstoneRelay));
        checkRejected(external, "disk drive", PeripheralItemFactory.create(PeripheralType.DiskDrive, null, 1));
        checkRejected(external, "speaker", new ItemStack(ComputerCraft.Blocks.speaker));
        checkRejected(external, "chat box", new ItemStack(ComputerCraft.Blocks.chatBox));
        external.updateEntity();
        GameTestChecks.check("peripheral rack: CC modules tick safely", true);
        world.setBlockToAir(cx, Y, Z);
    }

    private static boolean modemSurvivesRoundTrip(TilePeripheralRack rack, String type) {
        NBTTagCompound saved = new NBTTagCompound();
        rack.writeToNBT(saved);
        TilePeripheralRack reloaded = new TilePeripheralRack();
        reloaded.readFromNBT(saved);
        if (reloaded.getModule(0) != null) {
            return false;
        }
        reloaded.setWorldObj(rack.getWorldObj());
        reloaded.xCoord = rack.xCoord;
        reloaded.yCoord = rack.yCoord;
        reloaded.zCoord = rack.zCoord;
        return type.equals(reloaded.getModuleType(0));
    }

    private static void checkRejected(TilePeripheralRack rack, String name, ItemStack stack) {
        rack.setInventorySlotContents(0, stack);
        GameTestChecks.check("peripheral rack: " + name + " is rejected", rack.getModule(0) == null);
        rack.setInventorySlotContents(0, null);
    }
}
