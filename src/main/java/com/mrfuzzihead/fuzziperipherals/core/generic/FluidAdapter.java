package com.mrfuzzihead.fuzziperipherals.core.generic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

/**
 * Extra tank helpers for any {@link IFluidHandler}. ComputerCraft's native {@code fluid_storage} methods
 * ({@code tanks}, {@code pushFluid}, {@code pullFluid}) remain untouched.
 *
 * <p>
 * {@link IFluidHandler} has no per-tank fill/drain operation, so the index in {@code fillTank}/{@code drainTank} is
 * validated and used for the tank metadata, but the actual transfer is the handler's normal side-based operation.
 * </p>
 */
@Asynchronous
@PeripheralTypeId("fluid_storage")
@FeatureGroup("fuzziperipherals-generic-fluid")
public final class FluidAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IFluidHandler.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_generic_fluid";
    }

    @ScriptCallable(
        name = "getTank",
        description = "Get one tank's fluid, amount and capacity by 1-based index.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getTank(IFluidHandler handler, @Env("side") int side,
        @Arg(name = "index", description = "1-based tank index.") int index) throws LuaException {
        FluidTankInfo[] tanks = tanks(handler, side);
        checkIndex(index, tanks.length);
        return tankDetail(tanks[index - 1]);
    }

    @ScriptCallable(
        name = "getTanks",
        description = "List every tank's fluid, amount and capacity.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getTanks(IFluidHandler handler, @Env("side") int side) {
        FluidTankInfo[] tanks = tanks(handler, side);
        List<Map<Object, Object>> result = new ArrayList<>(tanks.length);
        for (FluidTankInfo tank : tanks) {
            result.add(tankDetail(tank));
        }
        return result;
    }

    @ScriptCallable(
        name = "compareTank",
        description = "Whether a tank contains the named fluid.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean compareTank(IFluidHandler handler, @Env("side") int side,
        @Arg(name = "index", description = "1-based tank index.") int index,
        @Arg(name = "fluid", description = "Fluid registry name.") String fluid) throws LuaException {
        FluidTankInfo[] tanks = tanks(handler, side);
        checkIndex(index, tanks.length);
        String name = nameOf(tanks[index - 1].fluid);
        return name != null && name.equalsIgnoreCase(fluid);
    }

    @ScriptCallable(
        name = "fillTank",
        description = "Fill the handler from the given direction. The index is validated against the tank list.",
        returnTypes = { ReturnType.NUMBER })
    public int fillTank(IFluidHandler handler, @Env("side") int side,
        @Arg(name = "index", description = "1-based tank index.") int index,
        @Arg(name = "fluid", description = "Fluid table with name and amount.") FluidStack fluid,
        @Optionals @Arg(
            name = "amount",
            description = "Override the fluid table's amount.",
            isNullable = true) Integer amount)
        throws LuaException {
        FluidTankInfo[] tanks = tanks(handler, side);
        checkIndex(index, tanks.length);
        FluidStack stack = fluid.copy();
        if (amount != null) {
            if (amount <= 0) {
                throw new LuaException("amount must be positive");
            }
            stack.amount = amount;
        }
        return handler.fill(ForgeDirection.getOrientation(side), stack, true);
    }

    @ScriptCallable(
        name = "drainTank",
        description = "Drain from the handler in the given direction. The index is validated against the tank list.",
        returnTypes = { ReturnType.NUMBER })
    public int drainTank(IFluidHandler handler, @Env("side") int side,
        @Arg(name = "index", description = "1-based tank index.") int index,
        @Optionals @Arg(
            name = "amount",
            description = "Amount to drain; defaults to 1000.",
            isNullable = true) Integer amount)
        throws LuaException {
        FluidTankInfo[] tanks = tanks(handler, side);
        checkIndex(index, tanks.length);
        int wanted = amount == null ? 1000 : amount;
        if (wanted <= 0) {
            throw new LuaException("amount must be positive");
        }
        FluidStack drained = handler.drain(ForgeDirection.getOrientation(side), wanted, true);
        return drained == null ? 0 : drained.amount;
    }

    private static FluidTankInfo[] tanks(IFluidHandler handler, int side) {
        FluidTankInfo[] tanks = handler.getTankInfo(ForgeDirection.getOrientation(side));
        return tanks == null ? new FluidTankInfo[0] : tanks;
    }

    private static Map<Object, Object> tankDetail(FluidTankInfo tank) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("fluid", nameOf(tank.fluid));
        result.put("amount", tank.fluid == null ? 0 : tank.fluid.amount);
        result.put("capacity", tank.capacity);
        return result;
    }

    private static String nameOf(FluidStack stack) {
        if (stack == null || stack.getFluid() == null) {
            return null;
        }
        return stack.getFluid()
            .getName();
    }

    private static void checkIndex(int index, int size) throws LuaException {
        if (index < 1 || index > size) {
            throw new LuaException("index must be between 1 and " + size + ", got " + index);
        }
    }
}
