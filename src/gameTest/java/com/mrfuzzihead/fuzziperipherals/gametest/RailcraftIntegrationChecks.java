package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.sensor.TileSensor;
import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadata;

import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;
import mods.railcraft.common.blocks.machine.alpha.EnumMachineAlpha;
import mods.railcraft.common.blocks.machine.beta.EnumMachineBeta;
import mods.railcraft.common.carts.EntityCartTNT;
import mods.railcraft.common.items.ItemTicket;

/** Real Railcraft boiler, turbine, ticket and cart metadata coverage. */
final class RailcraftIntegrationChecks {

    private static final int X = 128;
    private static final int Y = 120;
    private static final int Z = 8;

    private RailcraftIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("Railcraft")) {
            return;
        }
        GameTestChecks.check("Railcraft integration: module loaded", ModuleRegistry.isLoaded("railcraft"));

        checkBoiler(world, X);
        checkTurbine(world, X + 2);
        checkTicketMetadata(world, X + 4);
        checkCartMetadata(world, X + 6);
        checkSensorCartMetadata(world, X + 8);
    }

    private static void checkBoiler(World world, int x) {
        ItemStack stack = EnumMachineBeta.BOILER_FIREBOX_SOLID.getItem();
        if (!IntegrationTestSupport.placeStack(world, x, Y, Z, stack)) {
            GameTestChecks.check("Railcraft integration: boiler placed", false);
            return;
        }
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("Railcraft integration: boiler resolves", peripheral != null);
        GameTestChecks.check(
            "Railcraft integration: boiler type",
            IntegrationTestSupport.hasType(peripheral, "railcraft_boiler"));
        for (String method : new String[] { "isBurning", "getHeat", "getMaxHeat", "getHeatLevel", "isBoiling",
            "isSuperHeated", "hasFuel", "getBurnProgress" }) {
            GameTestChecks.check(
                "Railcraft integration: boiler has " + method,
                IntegrationTestSupport.hasMethod(peripheral, method));
        }
        GameTestChecks.check(
            "Railcraft integration: boiler exposes temperature trigger",
            IntegrationTestSupport.hasType(peripheral, "railcraft_temperature")
                && IntegrationTestSupport.hasMethod(peripheral, "getTemperature"));
        GameTestChecks.check(
            "Railcraft integration: solid boiler exposes fuel trigger",
            IntegrationTestSupport.hasType(peripheral, "railcraft_needs_fuel")
                && IntegrationTestSupport.hasMethod(peripheral, "needsFuel"));
        GameTestChecks.check(
            "Railcraft integration: boiler heat is readable",
            IntegrationTestSupport.number(IntegrationTestSupport.call(peripheral, "getMaxHeat"), 0) > 0);
    }

    private static void checkTurbine(World world, int x) {
        ItemStack stack = EnumMachineAlpha.TURBINE.getItem();
        if (!IntegrationTestSupport.placeStack(world, x, Y, Z, stack)) {
            GameTestChecks.check("Railcraft integration: turbine placed", false);
            return;
        }
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("Railcraft integration: turbine resolves", peripheral != null);
        GameTestChecks.check(
            "Railcraft integration: turbine type",
            IntegrationTestSupport.hasType(peripheral, "railcraft_turbine"));
        for (String method : new String[] { "getTurbineRotorStatus", "getTurbineOutput", "getOutput", "getMainGauge",
            "hasEnergy", "getEnergy", "needsMaintenance" }) {
            GameTestChecks.check(
                "Railcraft integration: turbine has " + method,
                IntegrationTestSupport.hasMethod(peripheral, method));
        }
    }

    private static void checkTicketMetadata(World world, int x) {
        ItemStack ticket = ItemTicket.getTicket();
        if (ticket == null) {
            GameTestChecks.check("Railcraft integration: ticket item exists", false);
            return;
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("dest", "Spawn");
        ticket.setTagCompound(tag);
        world.setBlock(x, Y, Z, Blocks.chest, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        if (!(tile instanceof IInventory)) {
            GameTestChecks.check("Railcraft integration: ticket chest exists", false);
            return;
        }
        ((IInventory) tile).setInventorySlotContents(0, ticket);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("Railcraft integration: ticket chest resolves", peripheral != null);
        Object[] result = IntegrationTestSupport.call(peripheral, "getItemMeta", 1);
        GameTestChecks.check(
            "Railcraft integration: ticket metadata is present",
            result != null && result[0] instanceof Map && ((Map<?, ?>) result[0]).get("rail-ticket") instanceof Map);
        if (result != null && result[0] instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<Object, Object> ticketData = (Map<Object, Object>) ((Map<?, ?>) result[0]).get("rail-ticket");
            GameTestChecks.check(
                "Railcraft integration: ticket destination is readable",
                ticketData != null && "Spawn".equals(ticketData.get("destination")));
        }
    }

    private static void checkSensorCartMetadata(World world, int x) {
        world.setBlock(x, Y, Z, ContentRegistry.sensor, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        if (tile instanceof TileSensor) {
            ((TileSensor) tile).setSensorRange(5);
        }
        EntityCartTNT cart = new EntityCartTNT(world, x + 2.5D, Y + 1.0D, Z + 0.5D);
        world.spawnEntityInWorld(cart);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("Railcraft integration: sensor resolves", peripheral != null);
        Object[] ids = IntegrationTestSupport.call(peripheral, "getMinecartIds");
        GameTestChecks.check(
            "Railcraft integration: sensor finds the cart",
            ids != null && ids[0] instanceof Map && ((Map<?, ?>) ids[0]).containsValue(cart.getEntityId()));
        Object[] data = IntegrationTestSupport.call(peripheral, "getMinecartData", cart.getEntityId());
        GameTestChecks.check(
            "Railcraft integration: sensor cart metadata is present",
            data != null && data[0] instanceof Map && ((Map<?, ?>) data[0]).get("explosive_cart") instanceof Map);
        cart.setDead();
    }

    private static void checkCartMetadata(World world, int x) {
        EntityCartTNT cart = new EntityCartTNT(world, x + 0.5D, Y + 1.0D, Z + 0.5D);
        world.spawnEntityInWorld(cart);
        Map<Object, Object> details = new LinkedHashMap<>();
        EntityMetadata.append(cart, details);
        GameTestChecks
            .check("Railcraft integration: cart metadata is registered", details.get("explosive_cart") instanceof Map);
        cart.setDead();
    }
}
