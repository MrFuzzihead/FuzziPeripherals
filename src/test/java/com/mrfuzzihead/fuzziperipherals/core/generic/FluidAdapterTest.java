package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;

class FluidAdapterTest {

    private final FluidAdapter adapter = new FluidAdapter();

    @Test
    void emptyTankIsReportedAndOutOfRangeIndexesAreRejected() throws Exception {
        FakeTankHandler handler = new FakeTankHandler(0, 4000);
        Map<Object, Object> tank = adapter.getTank(handler, 0, 1);
        assertEquals(null, tank.get("fluid"));
        assertEquals(0, tank.get("amount"));
        assertEquals(4000, tank.get("capacity"));

        List<Map<Object, Object>> tanks = adapter.getTanks(handler, 0);
        assertEquals(1, tanks.size());
        assertTrue(!adapter.compareTank(handler, 0, 1, "water"));
        assertThrows(LuaException.class, () -> adapter.getTank(handler, 0, 2));
        assertThrows(LuaException.class, () -> adapter.drainTank(handler, 0, 2, 10));
    }

    @Test
    void fillTankValidatesTheIndexAndDelegatesToTheHandler() throws Exception {
        FakeTankHandler handler = new FakeTankHandler(1000, 4000);
        FluidStack fluid = mock(FluidStack.class);
        when(fluid.copy()).thenReturn(fluid);

        int filled = adapter.fillTank(handler, 0, 1, fluid, 500);
        assertEquals(500, filled);
        assertEquals(1500, handler.amount);
        assertThrows(LuaException.class, () -> adapter.fillTank(handler, 0, 9, fluid, 500));
    }

    @Test
    void drainTankReturnsZeroWhenNothingIsAvailable() throws Exception {
        FakeTankHandler handler = new FakeTankHandler(0, 4000);
        assertEquals(0, adapter.drainTank(handler, 0, 1, 250));
    }

    private static final class FakeTankHandler implements IFluidHandler {

        private int amount;
        private final int capacity;

        private FakeTankHandler(int amount, int capacity) {
            this.amount = amount;
            this.capacity = capacity;
        }

        @Override
        public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
            int accepted = Math.min(500, capacity - amount);
            if (doFill) {
                amount += accepted;
            }
            return accepted;
        }

        @Override
        public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
            return drain(from, resource == null ? 0 : resource.amount, doDrain);
        }

        @Override
        public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
            int drained = Math.min(maxDrain, amount);
            if (drained <= 0) {
                return null;
            }
            if (doDrain) {
                amount -= drained;
            }
            return null;
        }

        @Override
        public boolean canFill(ForgeDirection from, Fluid fluid) {
            return fluid != null;
        }

        @Override
        public boolean canDrain(ForgeDirection from, Fluid fluid) {
            return fluid != null;
        }

        @Override
        public FluidTankInfo[] getTankInfo(ForgeDirection from) {
            return new FluidTankInfo[] { new FluidTankInfo(null, capacity) };
        }
    }
}
