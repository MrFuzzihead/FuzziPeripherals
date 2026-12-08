package com.mrfuzzihead.fuzziperipherals.content.cofh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import cofh.api.inventory.IInventoryConnection;
import cofh.api.inventory.IInventoryHandler;
import cofh.api.tileentity.IAugmentable;
import cofh.api.tileentity.IReconfigurableFacing;
import cofh.api.tileentity.IReconfigurableSides;
import cofh.api.tileentity.IRedstoneControl;
import cofh.api.tileentity.ISecurable;
import cofh.api.transport.IEnderAttuned;
import cofh.api.transport.IEnderEnergyHandler;
import cofh.api.transport.IEnderFluidHandler;
import cofh.api.transport.IEnderItemHandler;
import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermalexpansion.block.dynamo.TileDynamoBase;
import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.block.light.TileLight;
import cofh.thermalexpansion.block.machine.TileMachineBase;

class CoFHAdaptersTest {

    @Test
    void inventoryAdapterReadsCoFHHandler() {
        IInventoryHandler handler = mock(IInventoryHandler.class);
        ItemStack stack = new ItemStack(new net.minecraft.item.Item());
        when(handler.getInventoryContents(ForgeDirection.UNKNOWN)).thenReturn(Arrays.asList(stack));
        when(handler.getSizeInventory(ForgeDirection.UNKNOWN)).thenReturn(1);
        when(handler.isEmpty(ForgeDirection.UNKNOWN)).thenReturn(false);
        when(handler.isFull(ForgeDirection.UNKNOWN)).thenReturn(false);
        when(handler.canConnectInventory(ForgeDirection.UNKNOWN))
            .thenReturn(IInventoryConnection.ConnectionType.DEFAULT);

        CoFHInventoryAdapter adapter = new CoFHInventoryAdapter();
        assertEquals(
            1,
            adapter.getInventoryContents(handler, null)
                .size());
        assertEquals(1, adapter.getSizeInventory(handler, null));
        assertFalse(adapter.isEmpty(handler, null));
        assertFalse(adapter.isFull(handler, null));
        assertEquals("DEFAULT", adapter.getInventoryConnection(handler, null));
    }

    @Test
    void tileAdaptersReadConfigurationAndAugments() {
        IReconfigurableFacing facing = mock(IReconfigurableFacing.class);
        when(facing.getFacing()).thenReturn(3);
        when(facing.allowYAxisFacing()).thenReturn(true);
        CoFHFacingAdapter facingAdapter = new CoFHFacingAdapter();
        assertEquals(3, facingAdapter.getFacing(facing));
        assertTrue(facingAdapter.allowYAxisFacing(facing));

        IReconfigurableSides sides = mock(IReconfigurableSides.class);
        when(sides.getNumConfig(2)).thenReturn(4);
        CoFHSidesAdapter sidesAdapter = new CoFHSidesAdapter();
        assertEquals(4, sidesAdapter.getNumConfig(sides, 2));
        assertEquals(0, sidesAdapter.getNumConfig(sides, 9));

        IRedstoneControl redstone = mock(IRedstoneControl.class);
        when(redstone.getControl()).thenReturn(IRedstoneControl.ControlMode.HIGH);
        when(redstone.isPowered()).thenReturn(true);
        CoFHRedstoneAdapter redstoneAdapter = new CoFHRedstoneAdapter();
        assertEquals("HIGH", redstoneAdapter.getRedstoneControl(redstone));
        assertTrue(redstoneAdapter.isPowered(redstone));

        IAugmentable augmentable = mock(IAugmentable.class);
        when(augmentable.getAugmentSlots())
            .thenReturn(new ItemStack[] { new ItemStack(new net.minecraft.item.Item()) });
        when(augmentable.getAugmentStatus()).thenReturn(new boolean[] { true });
        CoFHAugmentableAdapter augmentableAdapter = new CoFHAugmentableAdapter();
        assertEquals(
            1,
            augmentableAdapter.getAugmentSlots(augmentable)
                .size());
        assertEquals(
            1,
            augmentableAdapter.getAugmentStatus(augmentable)
                .size());
        assertEquals(
            1,
            augmentableAdapter.getAugmentInfo(augmentable)
                .size());

        ISecurable secure = mock(ISecurable.class);
        when(secure.getAccess()).thenReturn(ISecurable.AccessMode.PRIVATE);
        when(secure.getOwnerName()).thenReturn("Owner");
        CoFHSecureAdapter secureAdapter = new CoFHSecureAdapter();
        assertEquals("PRIVATE", secureAdapter.getAccess(secure));
        assertEquals("Owner", secureAdapter.getOwnerName(secure));
    }

    @Test
    void transportAdapterReadsEnderCapabilities() {
        IEnderAttuned attuned = Mockito.mock(
            IEnderAttuned.class,
            Mockito.withSettings()
                .extraInterfaces(IEnderItemHandler.class, IEnderFluidHandler.class, IEnderEnergyHandler.class));
        IEnderItemHandler item = (IEnderItemHandler) attuned;
        IEnderFluidHandler fluid = (IEnderFluidHandler) attuned;
        IEnderEnergyHandler energy = (IEnderEnergyHandler) attuned;
        when(attuned.getChannelString()).thenReturn("channel");
        when(attuned.getFrequency()).thenReturn(7);
        when(item.canSendItems()).thenReturn(true);
        when(item.canReceiveItems()).thenReturn(false);
        when(fluid.canSendFluid()).thenReturn(true);
        when(fluid.canReceiveFluid()).thenReturn(true);
        when(energy.canSendEnergy()).thenReturn(false);
        when(energy.canReceiveEnergy()).thenReturn(true);

        CoFHTransportAdapter adapter = new CoFHTransportAdapter();
        assertEquals("channel", adapter.getChannelName(attuned));
        assertEquals(7, adapter.getFrequency(attuned));
        assertTrue(adapter.canSendItems(attuned));
        assertFalse(adapter.canReceiveItems(attuned));
        assertTrue(adapter.canSendFluid(attuned));
        assertTrue(adapter.canReceiveFluid(attuned));
        assertFalse(adapter.canSendEnergy(attuned));
        assertTrue(adapter.canReceiveEnergy(attuned));
    }

    @Test
    void thermalAdaptersReadMachineTesseractLightCacheAndTank() {
        TileMachineBase machine = mock(TileMachineBase.class);
        when(machine.getScaledProgress(100)).thenReturn(25);
        when(machine.getScaledSpeed(100)).thenReturn(75);
        when(machine.getName()).thenReturn("Furnace");
        when(machine.getType()).thenReturn(1);
        ThermalMachineAdapter machineAdapter = new ThermalMachineAdapter();
        assertEquals(25, machineAdapter.getProgress(machine));
        assertEquals(75, machineAdapter.getSpeed(machine));
        assertEquals("Furnace", machineAdapter.getMachineName(machine));
        assertEquals(1, machineAdapter.getMachineType(machine));

        TileDynamoBase dynamo = mock(TileDynamoBase.class);
        when(dynamo.getEnergyStored(ForgeDirection.UNKNOWN)).thenReturn(100);
        when(dynamo.getMaxEnergyStored(ForgeDirection.UNKNOWN)).thenReturn(1000);
        when(dynamo.getScaledDuration(100)).thenReturn(50);
        when(dynamo.getName()).thenReturn("Steam Dynamo");
        ThermalDynamoAdapter dynamoAdapter = new ThermalDynamoAdapter();
        assertEquals(100, dynamoAdapter.getStoredEnergy(dynamo));
        assertEquals(1000, dynamoAdapter.getMaxStoredEnergy(dynamo));
        assertEquals(50, dynamoAdapter.getDuration(dynamo));
        assertEquals("Steam Dynamo", dynamoAdapter.getDynamoName(dynamo));

        TileTesseract tesseract = mock(TileTesseract.class);
        when(tesseract.modeSendItems()).thenReturn(true);
        when(tesseract.modeReceiveItems()).thenReturn(false);
        when(tesseract.modeSendFluid()).thenReturn(false);
        when(tesseract.modeReceiveFluid()).thenReturn(true);
        when(tesseract.modeSendEnergy()).thenReturn(false);
        when(tesseract.modeReceiveEnergy()).thenReturn(false);
        when(tesseract.isOwner("Owner")).thenReturn(true);
        ThermalTesseractAdapter tesseractAdapter = new ThermalTesseractAdapter();
        assertEquals("send", tesseractAdapter.getItemMode(tesseract));
        assertEquals("receive", tesseractAdapter.getFluidMode(tesseract));
        assertEquals("disabled", tesseractAdapter.getEnergyMode(tesseract));
        assertTrue(tesseractAdapter.isOwner(tesseract, "Owner"));

        TileLight light = mock(TileLight.class);
        light.color = 0x123456;
        light.mode = 2;
        light.style = 3;
        light.alignment = 4;
        light.isPowered = true;
        when(light.getLightValue()).thenReturn(12);
        when(light.getInternalLight()).thenReturn(8);
        ThermalLightAdapter lightAdapter = new ThermalLightAdapter();
        assertEquals(0x123456, lightAdapter.getColor(light));
        assertEquals(2, lightAdapter.getMode(light));
        assertEquals(3, lightAdapter.getStyle(light));
        assertEquals(4, lightAdapter.getAlignment(light));
        assertTrue(lightAdapter.isPowered(light));
        assertEquals(12, lightAdapter.getLightValue(light));
        assertEquals(8, lightAdapter.getInternalLight(light));
    }

    @Test
    void ductAdapterReadsConnectionState() {
        TileTDBase duct = mock(TileTDBase.class);
        duct.isInput = true;
        duct.isOutput = false;
        duct.connectionTypes = new TileTDBase.ConnectionTypes[6];
        duct.neighborTypes = new TileTDBase.NeighborTypes[6];
        duct.connectionTypes[0] = TileTDBase.ConnectionTypes.NORMAL;
        duct.neighborTypes[0] = TileTDBase.NeighborTypes.INPUT;
        when(duct.isSideConnected((byte) 0)).thenReturn(true);
        when(duct.isBlockedSide(0)).thenReturn(false);
        duct.attachments = new cofh.thermaldynamics.block.Attachment[6];
        ThermalDuctAdapter adapter = new ThermalDuctAdapter();
        assertTrue(adapter.isInput(duct));
        assertFalse(adapter.isOutput(duct));
        assertEquals(
            "NORMAL",
            adapter.getConnection(duct, 0)
                .get("connection"));
        assertEquals(
            "INPUT",
            adapter.getConnection(duct, 0)
                .get("neighbor"));
        assertEquals(
            0,
            adapter.getAttachments(duct, null)
                .size());
        assertEquals(
            0,
            adapter.getAttachments(duct, 0)
                .size());
    }
}
