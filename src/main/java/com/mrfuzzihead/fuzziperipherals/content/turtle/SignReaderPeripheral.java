package com.mrfuzzihead.fuzziperipherals.content.turtle;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSign;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;

/** Reads the four lines of a sign in front of, above or below the turtle. */
public final class SignReaderPeripheral implements IPeripheral {

    private static final String[] METHODS = new String[] { "read", "readUp", "readDown" };

    private final ITurtleAccess turtle;

    public SignReaderPeripheral(ITurtleAccess turtle) {
        this.turtle = turtle;
    }

    @Override
    public String getType() {
        return "sign_reader";
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException {
        if (!Config.turtleSignReaderEnabled) {
            throw new LuaException("Sign reader turtle upgrade is disabled");
        }
        if (method < 0 || method >= METHODS.length) {
            throw new LuaException("No such method " + method);
        }
        ForgeDirection direction = method == 1 ? ForgeDirection.UP
            : method == 2 ? ForgeDirection.DOWN : ForgeDirection.getOrientation(turtle.getDirection());
        Map<Object, Object> lines = read(direction);
        return lines == null ? new Object[0] : new Object[] { lines };
    }

    public Map<Object, Object> read(ForgeDirection direction) {
        ChunkCoordinates position = turtle.getPosition();
        World world = turtle.getWorld();
        int x = position.posX + direction.offsetX;
        int y = position.posY + direction.offsetY;
        int z = position.posZ + direction.offsetZ;
        Block block = world.getBlock(x, y, z);
        if (!(block instanceof BlockSign)) {
            return null;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntitySign)) {
            return null;
        }
        String[] text = ((TileEntitySign) tile).signText;
        Map<Object, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < text.length && i < 4; i++) {
            result.put(i + 1, text[i]);
        }
        return result;
    }

    @Override
    public boolean equals(IPeripheral other) {
        return this == other;
    }

    @Override
    public void attach(IComputerAccess computer) {}

    @Override
    public void detach(IComputerAccess computer) {}
}
