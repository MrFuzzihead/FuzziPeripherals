package com.mrfuzzihead.fuzziperipherals.api.rack;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.generic.GenericCombinedPeripheral;

/**
 * Explicit opt-in registry for peripheral-rack modules.
 *
 * <p>
 * The rack never guesses module eligibility from {@code IInventory}, energy, fluid or machine
 * adapters. A block item must be registered here, or it is rejected. Mods can register a
 * tile-backed block with {@link #registerTile(Block)} or provide a custom
 * {@link RackModuleProvider}.
 * </p>
 */
public final class RackModules {

    private static final Map<Item, RackModuleProvider> PROVIDERS = new ConcurrentHashMap<>();

    private RackModules() {}

    public static void register(Block block, RackModuleProvider provider) {
        if (block == null) {
            throw new IllegalArgumentException("Cannot register a null block");
        }
        register(Item.getItemFromBlock(block), provider);
    }

    public static void register(Item item, RackModuleProvider provider) {
        if (item == null) {
            throw new IllegalArgumentException("Cannot register a null item");
        }
        if (provider == null) {
            throw new IllegalArgumentException("Cannot register a null rack module provider");
        }
        RackModuleProvider previous = PROVIDERS.putIfAbsent(item, provider);
        if (previous != null) {
            throw new IllegalStateException(
                "Rack module already registered for " + Item.itemRegistry.getNameForObject(item));
        }
    }

    /**
     * Register a conventional tile-backed module. The block's tile is created in memory at the
     * rack position and resolved through the direct {@link IPeripheral} or adapter path.
     */
    public static void registerTile(Block block) {
        register(block, tileProvider(block));
    }

    public static RackModuleProvider tileProvider(final Block block) {
        if (block == null) {
            throw new IllegalArgumentException("Cannot create a tile provider for a null block");
        }
        final Item item = Item.getItemFromBlock(block);
        if (item == null) {
            throw new IllegalArgumentException("Block has no item: " + block.getUnlocalizedName());
        }
        return new RackModuleProvider() {

            @Override
            public RackModuleHandle create(ItemStack stack, World world, int x, int y, int z) {
                if (stack == null || stack.getItem() != item) {
                    return null;
                }
                TileEntity tile = block.createTileEntity(world, stack.getItemDamage());
                if (tile == null) {
                    return null;
                }
                tile.setWorldObj(world);
                tile.xCoord = x;
                tile.yCoord = y;
                tile.zCoord = z;
                TileItemNbt.apply(stack, tile);
                final IPeripheral peripheral = resolve(tile);
                if (peripheral == null) {
                    tile.invalidate();
                    return null;
                }
                return new RackModuleHandle() {

                    @Override
                    public IPeripheral getPeripheral() {
                        return peripheral;
                    }

                    @Override
                    public TileEntity getTileEntity() {
                        return tile;
                    }
                };
            }
        };
    }

    public static RackModuleProvider get(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        return PROVIDERS.get(stack.getItem());
    }

    public static boolean isRegistered(ItemStack stack) {
        return get(stack) != null;
    }

    /**
     * Probes whether the explicit provider accepts this stack and can create a usable detached-safe peripheral handle.
     * Any probe handle tile is invalidated immediately so callers can validate items without leaking tiles.
     */
    public static boolean canCreate(ItemStack stack, World world, int x, int y, int z) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        RackModuleProvider provider = get(stack);
        if (provider == null) {
            return false;
        }
        ItemStack probeStack = stack.copy();
        probeStack.stackSize = 1;
        try {
            RackModuleHandle handle = provider.create(probeStack, world, x, y, z);
            if (handle == null || handle.getPeripheral() == null) {
                return false;
            }
            TileEntity tile = handle.getTileEntity();
            if (tile != null) {
                try {
                    tile.invalidate();
                } catch (RuntimeException ignored) {
                    // Probe cleanup must not reject an otherwise valid provider.
                }
            }
            return true;
        } catch (RuntimeException | LinkageError ignored) {
            return false;
        }
    }

    private static IPeripheral resolve(TileEntity tile) {
        if (tile instanceof IPeripheral) {
            return (IPeripheral) tile;
        }
        List<IPeripheral> modules = AdapterRegistry.modulesFor(tile, 0);
        if (modules.isEmpty()) {
            return null;
        }
        if (modules.size() == 1) {
            return modules.get(0);
        }
        return GenericCombinedPeripheral.create(modules, tile);
    }

    /** Test hook. */
    public static void clear() {
        PROVIDERS.clear();
    }
}
