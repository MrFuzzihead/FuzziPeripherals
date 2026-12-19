package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.api.rack.RackModuleHandle;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModuleProvider;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModules;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Shared registered test hardware/provider fixtures for Neural Peripheral Bay unit tests. */
final class TestPeripheralBayHardware {

    static final Item ACCEPTED_ITEM = new Item() {

        @Override
        public String getItemStackDisplayName(ItemStack stack) {
            return "Test Sensor";
        }
    };
    static final Item FILTERED_ITEM = new Item() {};
    static final Item EXCLUDED_ITEM = new Item() {};

    static final List<TestTileEntity> CREATED_TILES = Collections.synchronizedList(new ArrayList<TestTileEntity>());
    static final List<TestPeripheral> CREATED_PERIPHERALS = Collections
        .synchronizedList(new ArrayList<TestPeripheral>());

    static {
        register(ACCEPTED_ITEM, "fuzziperipherals:test_bay_sensor", 296);
        register(FILTERED_ITEM, "fuzziperipherals:test_bay_filtered", 297);
        register(EXCLUDED_ITEM, "fuzziperipherals:test_bay_excluded", 298);
    }

    private TestPeripheralBayHardware() {}

    static void resetCreated() {
        CREATED_TILES.clear();
        CREATED_PERIPHERALS.clear();
    }

    static void registerProviders() {
        resetCreated();
        RackModules.register(ACCEPTED_ITEM, new RackModuleProvider() {

            @Override
            public RackModuleHandle create(ItemStack stack, World world, int x, int y, int z) {
                if (stack == null || stack.getItem() != ACCEPTED_ITEM) {
                    return null;
                }
                final TestTileEntity tile = new TestTileEntity();
                final TestPeripheral peripheral = new TestPeripheral("test_sensor");
                CREATED_TILES.add(tile);
                CREATED_PERIPHERALS.add(peripheral);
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
                        return true;
                    }
                };
            }
        });
        RackModules.register(FILTERED_ITEM, new RackModuleProvider() {

            @Override
            public RackModuleHandle create(ItemStack stack, World world, int x, int y, int z) {
                return null;
            }
        });
    }

    static ItemStack acceptedStack() {
        return new ItemStack(ACCEPTED_ITEM);
    }

    static ItemStack filteredStack() {
        return new ItemStack(FILTERED_ITEM);
    }

    static ItemStack excludedStack() {
        return new ItemStack(EXCLUDED_ITEM);
    }

    static TestPeripheral lastPeripheral() {
        return CREATED_PERIPHERALS.isEmpty() ? null : CREATED_PERIPHERALS.get(CREATED_PERIPHERALS.size() - 1);
    }

    static TestTileEntity lastTile() {
        return CREATED_TILES.isEmpty() ? null : CREATED_TILES.get(CREATED_TILES.size() - 1);
    }

    static final class TestTileEntity extends TileEntity {

        int value;

        @Override
        public void updateEntity() {
            value++;
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            tag.setInteger("testValue", value);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            value = tag.getInteger("testValue");
        }
    }

    static final class TestPeripheral implements IPeripheral {

        private final String type;
        private final String[] methods = new String[] { "ping" };
        final List<IComputerAccess> attached = Collections.synchronizedList(new ArrayList<IComputerAccess>());
        final List<IComputerAccess> detached = Collections.synchronizedList(new ArrayList<IComputerAccess>());
        final Set<IComputerAccess> attachedSet = Collections
            .newSetFromMap(new IdentityHashMap<IComputerAccess, Boolean>());
        int callCount;

        TestPeripheral(String type) {
            this.type = type;
        }

        @Override
        public String getType() {
            return type;
        }

        @Override
        public String[] getMethodNames() {
            return methods.clone();
        }

        @Override
        public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] arguments)
            throws LuaException, InterruptedException {
            callCount++;
            return new Object[] { "pong:" + callCount };
        }

        @Override
        public void attach(IComputerAccess computer) {
            attached.add(computer);
            attachedSet.add(computer);
        }

        @Override
        public void detach(IComputerAccess computer) {
            detached.add(computer);
        }

        @Override
        public boolean equals(IPeripheral other) {
            return this == other;
        }
    }

    private static void register(Item item, String name, int fallbackId) {
        if (Item.getIdFromItem(item) > 0) {
            return;
        }
        try {
            java.lang.reflect.Method addRaw = Item.itemRegistry.getClass()
                .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
            addRaw.setAccessible(true);
            addRaw.invoke(Item.itemRegistry, fallbackId, name, item);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not register test bay hardware item: " + e, e);
        }
    }
}
