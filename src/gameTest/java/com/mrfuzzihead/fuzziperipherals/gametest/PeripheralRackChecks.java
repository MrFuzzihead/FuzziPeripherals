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

        // Computer tiles are not peripheral modules; accepting one used to crash when the detached
        // TileTurtle tried to create its server computer during rack ticking.
        int cx = X + 2;
        world.setBlock(cx, Y, Z, ContentRegistry.peripheralRack, 0, 3);
        TilePeripheralRack external = (TilePeripheralRack) world.getTileEntity(cx, Y, Z);
        external.setInventorySlotContents(0, new ItemStack(ComputerCraft.Blocks.turtle));
        GameTestChecks.check("peripheral rack: turtle is rejected", external.getModule(0) == null);
        external.setInventorySlotContents(1, new ItemStack(ComputerCraft.Blocks.speaker));
        external.setInventorySlotContents(2, new ItemStack(ComputerCraft.Blocks.chatBox));
        external.setInventorySlotContents(3, new ItemStack(ComputerCraft.Blocks.redstoneRelay));
        external.setInventorySlotContents(4, PeripheralItemFactory.create(PeripheralType.DiskDrive, null, 1));
        external.setInventorySlotContents(5, PeripheralItemFactory.create(PeripheralType.WiredModem, null, 1));
        GameTestChecks.check("peripheral rack: speaker is accepted", external.getModule(1) != null);
        GameTestChecks.check("peripheral rack: chat box is accepted", external.getModule(2) != null);
        GameTestChecks.check("peripheral rack: relay is accepted", external.getModule(3) != null);
        GameTestChecks.check("peripheral rack: disk drive is accepted", external.getModule(4) != null);
        GameTestChecks.check("peripheral rack: wired modem is rejected", external.getModule(5) == null);
        external.updateEntity();
        GameTestChecks.check("peripheral rack: CC modules tick safely", true);
        world.setBlockToAir(cx, Y, Z);
    }
}
