package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModuleHandle;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModuleProvider;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModules;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.rack.PeripheralRackAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.peripheral.PeripheralType;
import dan200.computercraft.shared.peripheral.common.BlockPeripheral;
import dan200.computercraft.shared.peripheral.common.IPeripheralItem;
import dan200.computercraft.shared.peripheral.common.IPeripheralTile;

/** Peripheral rack block, module adapter and GUI. */
public final class PeripheralRackModule implements IModule {

    @Override
    public String getId() {
        return "peripheral_rack";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.peripheralRackEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerPeripheralRack();
        AdapterRegistry.register(new PeripheralRackAdapter());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        registerModules();
        if (!Config.peripheralRackCrafting) {
            return;
        }
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ContentRegistry.peripheralRack),
                "IRI",
                "RCR",
                "IMI",
                'I',
                RecipeIngredients.ore("ingotIron", Items.iron_ingot),
                'R',
                RecipeIngredients.ore("dustRedstone", Items.redstone),
                'C',
                RecipeIngredients.ore("chestWood", Blocks.chest),
                'M',
                new ItemStack(ComputerCraft.Blocks.cable, 1, 1)));
    }

    /**
     * Registers the shared detached-safe block/provider set once. Safe to call from both the rack and neural bay
     * modules so the bay still accepts the same hardware when the rack module is disabled.
     */
    public static void registerModules() {
        registerTileIfPresent(ContentRegistry.debugPeripheral);
        registerTileIfPresent(ContentRegistry.sensor);
        registerTileIfPresent(ContentRegistry.environmentSensor);
        registerTileIfPresent(ContentRegistry.playerInterface);
        registerModem(Item.getItemFromBlock(ComputerCraft.Blocks.peripheral));
        registerModem(Item.getItemFromBlock(ComputerCraft.Blocks.advancedWirelessModem));
    }

    private static void registerTileIfPresent(Block block) {
        if (block == null) {
            return;
        }
        Item item = Item.getItemFromBlock(block);
        if (item != null && RackModules.get(new ItemStack(item)) != null) {
            return;
        }
        RackModules.registerTile(block);
    }

    /** Wireless and ender modems are the only CC blocks safe and useful while detached. */
    private static void registerModem(final Item item) {
        if (item == null || RackModules.get(new ItemStack(item)) != null) {
            return;
        }
        RackModules.register(item, new RackModuleProvider() {

            @Override
            public RackModuleHandle create(ItemStack stack, World world, int x, int y, int z) {
                if (stack == null || stack.getItem() != item || !(item instanceof IPeripheralItem)) {
                    return null;
                }
                PeripheralType type = ((IPeripheralItem) item).getPeripheralType(stack);
                if (type != PeripheralType.WirelessModem && type != PeripheralType.AdvancedWirelessModem) {
                    return null;
                }
                Block block = Block.getBlockFromItem(item);
                if (block == null) {
                    return null;
                }
                int metadata = stack.getItemDamage();
                if (block instanceof BlockPeripheral) {
                    metadata = ((BlockPeripheral) block).getDefaultMetadata(type, 2);
                }
                TileEntity tile = block.createTileEntity(world, metadata);
                if (!(tile instanceof IPeripheralTile)) {
                    return null;
                }
                tile.setWorldObj(world);
                tile.xCoord = x;
                tile.yCoord = y;
                tile.zCoord = z;
                IPeripheral found = null;
                for (int side = 0; side < 6 && found == null; side++) {
                    found = ((IPeripheralTile) tile).getPeripheral(side);
                }
                if (found == null) {
                    tile.invalidate();
                    return null;
                }
                final IPeripheral peripheral = found;
                return new RackModuleHandle() {

                    @Override
                    public IPeripheral getPeripheral() {
                        return peripheral;
                    }

                    @Override
                    public TileEntity getTileEntity() {
                        return tile;
                    }

                    @Override
                    public boolean isTickable() {
                        return false;
                    }
                };
            }
        });
    }
}
