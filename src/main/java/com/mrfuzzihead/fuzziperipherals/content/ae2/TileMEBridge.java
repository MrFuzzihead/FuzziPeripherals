package com.mrfuzzihead.fuzziperipherals.content.ae2;

import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import appeng.api.AEApi;
import appeng.api.networking.GridFlags;
import appeng.api.networking.GridNotification;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridBlock;
import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.util.AECableType;
import appeng.api.util.AEColor;
import appeng.api.util.DimensionalCoord;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** AE2 grid host for the ME Bridge block. */
public class TileMEBridge extends TileEntity implements IGridHost, IGridBlock, IActionHost {

    private static final String NODE_TAG = "node";

    private IGridNode node;
    private boolean initialized;
    private EntityPlayer placed;
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(new IdentityHashMap<IComputerAccess, Boolean>());

    public void setPlaced(EntityPlayer player) {
        placed = player;
    }

    /** Used by the peripheral adapter. */
    public IGrid getGrid() {
        IGridNode gridNode = getNode();
        return gridNode == null ? null : gridNode.getGrid();
    }

    public void addComputer(IComputerAccess computer) {
        computers.add(computer);
    }

    public void removeComputer(IComputerAccess computer) {
        computers.remove(computer);
    }

    public void queueEvent(String name, Object... args) {
        for (IComputerAccess computer : computers) {
            computer.queueEvent(name, args);
        }
    }

    private IGridNode getNode() {
        if (worldObj == null || worldObj.isRemote) {
            return null;
        }
        if (node == null) {
            node = AEApi.instance()
                .createGridNode(this);
        }
        return node;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null || worldObj.isRemote || initialized) {
            return;
        }
        IGridNode gridNode = getNode();
        if (gridNode == null) {
            return;
        }
        if (placed != null) {
            gridNode.setPlayerID(
                AEApi.instance()
                    .registries()
                    .players()
                    .getID(placed.getGameProfile()));
        }
        gridNode.updateState();
        initialized = true;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        if (node != null) {
            node.destroy();
        }
        node = AEApi.instance()
            .createGridNode(this);
        node.loadFromNBT(NODE_TAG, compound);
        initialized = false;
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        if (node != null) {
            node.saveToNBT(NODE_TAG, compound);
        }
    }

    @Override
    public void invalidate() {
        if (node != null) {
            node.destroy();
            node = null;
        }
        computers.clear();
        initialized = false;
        super.invalidate();
    }

    @Override
    public IGridNode getGridNode(ForgeDirection direction) {
        return getNode();
    }

    @Override
    public AECableType getCableConnectionType(ForgeDirection direction) {
        return AECableType.COVERED;
    }

    @Override
    public void securityBreak() {
        queueEvent("securityBreak");
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.setBlockToAir(xCoord, yCoord, zCoord);
        }
    }

    @Override
    public IGridNode getActionableNode() {
        return getNode();
    }

    @Override
    public double getIdlePowerUsage() {
        return 1.0D;
    }

    @Override
    public EnumSet<GridFlags> getFlags() {
        return EnumSet.of(GridFlags.REQUIRE_CHANNEL);
    }

    @Override
    public boolean isWorldAccessible() {
        return true;
    }

    @Override
    public DimensionalCoord getLocation() {
        return new DimensionalCoord(this);
    }

    @Override
    public AEColor getGridColor() {
        return AEColor.Transparent;
    }

    @Override
    public void onGridNotification(GridNotification notification) {
        queueEvent("gridNotification", String.valueOf(notification));
    }

    @Override
    public void setNetworkStatus(IGrid grid, int channelsInUse) {}

    @Override
    public EnumSet<ForgeDirection> getConnectableSides() {
        EnumSet<ForgeDirection> sides = EnumSet.allOf(ForgeDirection.class);
        sides.remove(ForgeDirection.UNKNOWN);
        return sides;
    }

    @Override
    public IGridHost getMachine() {
        return this;
    }

    @Override
    public void gridChanged() {
        queueEvent("gridChanged");
    }

    @Override
    public ItemStack getMachineRepresentation() {
        return ContentRegistry.meBridge == null ? null : new ItemStack(ContentRegistry.meBridge);
    }
}
