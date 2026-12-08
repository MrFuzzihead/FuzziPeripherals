package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ae2.TileMEBridge;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.networking.energy.IEnergyGrid;
import appeng.api.networking.security.MachineSource;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.data.IAEItemStack;
import appeng.tile.grid.AENetworkTile;
import appeng.tile.storage.TileDrive;
import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Real AE2 network coverage for the ME Bridge. */
final class AE2IntegrationChecks {

    private static final int X = 100;
    private static final int Y = 120;
    private static final int Z = 8;

    private AE2IntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("appliedenergistics2")) {
            return;
        }
        GameTestChecks.check("AE2 integration: module loaded", ModuleRegistry.isLoaded("ae2"));
        if (ContentRegistry.meBridge == null) {
            GameTestChecks.check("AE2 integration: me_bridge block registered", false);
            return;
        }
        boolean recipe = false;
        for (Object entry : net.minecraft.item.crafting.CraftingManager.getInstance()
            .getRecipeList()) {
            if (entry instanceof net.minecraft.item.crafting.IRecipe) {
                ItemStack output = ((net.minecraft.item.crafting.IRecipe) entry).getRecipeOutput();
                if (output != null
                    && output.getItem() == net.minecraft.item.Item.getItemFromBlock(ContentRegistry.meBridge)) {
                    recipe = true;
                    break;
                }
            }
        }
        GameTestChecks.check("AE2 integration: me_bridge recipe registered", recipe);
        Block energyCell = AEApi.instance()
            .definitions()
            .blocks()
            .creativeEnergyController()
            .maybeBlock()
            .orNull();
        Block drive = AEApi.instance()
            .definitions()
            .blocks()
            .drive()
            .maybeBlock()
            .orNull();
        ItemStack cell = AEApi.instance()
            .definitions()
            .items()
            .cell1k()
            .maybeStack(1)
            .orNull();
        GameTestChecks.check("AE2 integration: energy cell exists", energyCell != null);
        GameTestChecks.check("AE2 integration: drive exists", drive != null);
        GameTestChecks.check("AE2 integration: storage cell exists", cell != null);
        if (energyCell == null || drive == null || cell == null) {
            return;
        }

        world.setBlock(X, Y, Z, ContentRegistry.meBridge, 0, 3);
        world.setBlock(X + 1, Y, Z, energyCell, 0, 3);
        world.setBlock(X + 2, Y, Z, drive, 0, 3);
        world.setBlock(X, Y, Z - 1, Blocks.chest, 0, 3);

        TileEntity bridgeTile = world.getTileEntity(X, Y, Z);
        TileEntity driveTile = world.getTileEntity(X + 2, Y, Z);
        GameTestChecks.check("AE2 integration: me_bridge tile exists", bridgeTile instanceof TileMEBridge);
        GameTestChecks.check("AE2 integration: drive tile exists", driveTile instanceof TileDrive);
        if (!(bridgeTile instanceof TileMEBridge) || !(driveTile instanceof TileDrive)) {
            return;
        }
        TileMEBridge bridge = (TileMEBridge) bridgeTile;
        TileDrive tileDrive = (TileDrive) driveTile;
        tileDrive.getInternalInventory()
            .setInventorySlotContents(0, cell);
        tileDrive.getProxy()
            .onReady();
        tileDrive.getProxy()
            .validate();
        TileEntity energyTile = world.getTileEntity(X + 1, Y, Z);
        if (energyTile instanceof AENetworkTile) {
            ((AENetworkTile) energyTile).getProxy()
                .onReady();
        }
        if (energyTile != null) {
            invoke(energyTile, "onReady");
            invoke(energyTile, "onNeighborChange", true);
        }

        IGridHost bridgeHost = bridge;
        IGridHost driveHost = tileDrive;
        if (energyTile instanceof appeng.api.networking.IGridHost) {
            bridge.updateEntity();
            tileDrive.updateEntity();
            energyTile.updateEntity();
            IGridNode bridgeNode = bridgeHost.getGridNode(ForgeDirection.UNKNOWN);
            IGridNode driveNode = driveHost.getGridNode(ForgeDirection.UNKNOWN);
            IGridNode energyNode = ((appeng.api.networking.IGridHost) energyTile).getGridNode(ForgeDirection.UNKNOWN);
            try {
                if (bridgeNode != null && driveNode != null) {
                    AEApi.instance()
                        .createGridConnection(bridgeNode, driveNode);
                }
                if (bridgeNode != null && energyNode != null) {
                    AEApi.instance()
                        .createGridConnection(bridgeNode, energyNode);
                }
            } catch (appeng.api.exceptions.FailedConnection ignored) {
                // The world may already have connected adjacent machines; the explicit links are only a test fallback.
            }
        }
        IGrid grid = null;
        for (int i = 0; i < 100 && grid == null; i++) {
            bridge.updateEntity();
            tileDrive.updateEntity();
            if (energyTile != null) {
                energyTile.updateEntity();
            }
            grid = bridge.getGrid();
            if (grid instanceof appeng.me.Grid) {
                ((appeng.me.Grid) grid).update();
            }
            if (grid == null) {
                try {
                    Thread.sleep(5L);
                } catch (InterruptedException e) {
                    Thread.currentThread()
                        .interrupt();
                    break;
                }
            }
        }
        GameTestChecks.check("AE2 integration: bridge joins a grid", grid != null);
        if (grid == null) {
            return;
        }
        IEnergyGrid energy = grid.getCache(IEnergyGrid.class);
        GameTestChecks.check("AE2 integration: grid has energy", energy != null && energy.isNetworkPowered());
        IStorageGrid storage = grid.getCache(IStorageGrid.class);
        GameTestChecks.check("AE2 integration: grid has storage", storage != null);
        if (storage == null) {
            return;
        }
        IMEMonitor<IAEItemStack> monitor = storage.getItemInventory();
        GameTestChecks.check("AE2 integration: grid has item storage", monitor != null);
        if (monitor == null) {
            return;
        }
        IAEItemStack item = AEApi.instance()
            .storage()
            .createItemStack(new ItemStack(Blocks.stone, 8));
        monitor.injectItems(item, Actionable.MODULATE, new MachineSource(bridge));

        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("AE2 integration: me_bridge resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }
        GameTestChecks.check("AE2 integration: me_bridge type", "me_bridge".equals(peripheral.getType()));
        for (String method : new String[] { "listAll", "listItems", "listCraft", "retrieve", "craft", "getEnergy",
            "getCellCount", "getCellStatus", "getCraftingCPUs", "getItemDetail", "getAvailableItemCount" }) {
            GameTestChecks
                .check("AE2 integration: method " + method, IntegrationTestSupport.hasMethod(peripheral, method));
        }

        Object[] list = IntegrationTestSupport.call(peripheral, "listItems");
        GameTestChecks.check("AE2 integration: listItems returns a table", list != null && list[0] instanceof Map);
        Object[] count = IntegrationTestSupport.call(peripheral, "getAvailableItemCount", "minecraft:stone");
        GameTestChecks.check(
            "AE2 integration: item count is visible",
            IntegrationTestSupport.number(count, 0) != null && IntegrationTestSupport.number(count, 0) >= 8);
        Object[] energyResult = IntegrationTestSupport.call(peripheral, "getEnergy");
        GameTestChecks.check(
            "AE2 integration: getEnergy returns a table",
            energyResult != null && energyResult[0] instanceof Map);
        Object[] cells = IntegrationTestSupport.call(peripheral, "getCellCount");
        GameTestChecks.check(
            "AE2 integration: drive cells are visible",
            IntegrationTestSupport.number(cells, 0) != null && IntegrationTestSupport.number(cells, 0) == 10);
        Object[] cellList = IntegrationTestSupport.call(peripheral, "getCells");
        GameTestChecks.check(
            "AE2 integration: cell details are visible",
            cellList != null && cellList[0] instanceof Map && ((Map<?, ?>) cellList[0]).size() == 10);
        Object[] cellStatus = IntegrationTestSupport.call(peripheral, "getCellStatus", 1);
        GameTestChecks
            .check("AE2 integration: cell status is readable", IntegrationTestSupport.number(cellStatus, 0) != null);
        Object[] detail = IntegrationTestSupport.call(peripheral, "getItemDetail", "minecraft:stone");
        GameTestChecks.check(
            "AE2 integration: item detail is visible",
            detail != null && detail[0] instanceof Map
                && ((Number) ((Map<?, ?>) detail[0]).get("amount")).longValue() >= 8);
        Object[] cpus = IntegrationTestSupport.call(peripheral, "getCraftingCPUs");
        GameTestChecks.check("AE2 integration: CPU list is a table", cpus != null && cpus[0] instanceof Map);
        Object[] craft = IntegrationTestSupport.call(peripheral, "craft", "minecraft:stone", 1);
        GameTestChecks
            .check("AE2 integration: non-craftable item is rejected", craft != null && Boolean.FALSE.equals(craft[0]));
        Object[] retrieve = IntegrationTestSupport.call(peripheral, "retrieve", "minecraft:stone", 3, "north");
        GameTestChecks.check(
            "AE2 integration: retrieve extracts into an adjacent chest",
            IntegrationTestSupport.number(retrieve, 0) != null && IntegrationTestSupport.number(retrieve, 0) == 3);
        GameTestChecks.check(
            "AE2 integration: retrieved items are in the chest",
            ((net.minecraft.inventory.IInventory) world.getTileEntity(X, Y, Z - 1)).getStackInSlot(0) != null);
    }

    private static void invoke(Object target, String method, Object... args) {
        try {
            Class<?>[] types = new Class<?>[args.length];
            for (int i = 0; i < args.length; i++) {
                types[i] = args[i] instanceof Boolean ? boolean.class : args[i].getClass();
            }
            target.getClass()
                .getMethod(method, types)
                .invoke(target, args);
        } catch (Throwable ignored) {
            // Reflection is only needed for controller readiness, whose base class pulls optional mod interfaces.
        }
    }
}
