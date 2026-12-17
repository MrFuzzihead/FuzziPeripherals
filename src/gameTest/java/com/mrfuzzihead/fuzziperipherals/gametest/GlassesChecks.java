package com.mrfuzzihead.fuzziperipherals.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.TileGlassesDebugHost;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

/** W0 block, adapter, binding and snapshot checks. Client overlay is a manual test. */
final class GlassesChecks {

    private static final int X = 150;
    private static final int Y = 120;
    private static final int Z = 8;

    private GlassesChecks() {}

    static void run(World world) {
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ContentRegistry.glassesDebugHost == null) {
            return;
        }
        GameTestChecks.check("glasses crafting recipe is registered", hasRecipeForItem(ContentRegistry.glasses));
        GameTestChecks.check(
            "wireless keyboard crafting recipe is registered",
            hasRecipeForItem(ContentRegistry.wirelessKeyboard));
        IntegrationTestSupport.placeStack(world, X, Y, Z, new ItemStack(ContentRegistry.glassesDebugHost));
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("glasses debug host resolves", peripheral != null);
        GameTestChecks
            .check("glasses debug host type", peripheral != null && "glasses_debug".equals(peripheral.getType()));
        for (String method : new String[] { "sync", "getGuid", "getUsers", "getSurface", "getGlobalSurface",
            "getPrivateSurface", "getSurfaceByName", "addText", "clear", "getCaptureControl", "getResolution",
            "waitForResolution", "addMessage", "getMessages", "clearMessages", "setHudBackground", "setHudVisible" }) {
            GameTestChecks
                .check("glasses host exposes " + method, IntegrationTestSupport.hasMethod(peripheral, method));
        }
        Object[] guid = IntegrationTestSupport.call(peripheral, "getGuid");
        GameTestChecks.check("glasses getGuid returns a string", guid != null && guid[0] instanceof String);
        Object[] guidAgain = IntegrationTestSupport.call(peripheral, "getGuid");
        GameTestChecks.check(
            "glasses getGuid is stable across calls",
            guid != null && guidAgain != null && guid[0] instanceof String && guid[0].equals(guidAgain[0]));
        GameTestChecks.check(
            "glasses getGuid is uppercase base 36",
            guid != null && guid[0] instanceof String
                && ((String) guid[0]).matches("[0-9A-Z]+")
                && ((String) guid[0]).equals(((String) guid[0]).toUpperCase(java.util.Locale.ROOT)));

        Object[] added = IntegrationTestSupport.call(peripheral, "addText", 1.0, 2.0, "w0", 0xFFFFFF);
        GameTestChecks.check("glasses addText returns an object", added != null && added[0] != null);
        Object[] adapterSurface = IntegrationTestSupport.call(peripheral, "getSurface");
        GameTestChecks
            .check("glasses adapter getSurface returns an object", adapterSurface != null && adapterSurface[0] != null);
        Object[] globalSurface = IntegrationTestSupport.call(peripheral, "getGlobalSurface");
        GameTestChecks
            .check("glasses adapter exposes global surface", globalSurface != null && globalSurface[0] != null);
        ILuaObject global = globalSurface == null || !(globalSurface[0] instanceof ILuaObject) ? null
            : (ILuaObject) globalSurface[0];
        if (global != null) {
            GameTestChecks.check(
                "glasses global surface has addBox",
                IntegrationTestSupport.callObject(global, "addBox", 2.0, 2.0, 8.0, 4.0, 0xFF0000) != null);
            GameTestChecks.check(
                "glasses global surface has addLine",
                IntegrationTestSupport.callObject(global, "addLine", 0.0, 0.0, 4.0, 4.0, 0x00FF00) != null);
            GameTestChecks.check(
                "glasses global surface has addItemIcon",
                IntegrationTestSupport.callObject(global, "addItemIcon", 5.0, 5.0, "minecraft:stone", null, null)
                    != null);
            GameTestChecks.check(
                "glasses global surface has addGradientBox",
                IntegrationTestSupport
                    .callObject(global, "addGradientBox", 1.0, 1.0, 4.0, 4.0, 0x112233, 0x445566, 0.5, 1) != null);
            GameTestChecks.check(
                "glasses global surface has addTriangle",
                IntegrationTestSupport.callObject(global, "addTriangle", 0.0, 0.0, 2.0, 0.0, 0.0, 2.0, 0xFFFFFF)
                    != null);
            GameTestChecks.check(
                "glasses global surface has addGradientTriangle",
                IntegrationTestSupport
                    .callObject(global, "addGradientTriangle", 0.0, 0.0, 2.0, 0.0, 0.0, 2.0, 0xFFFFFF, 0x000000, 0.5)
                    != null);
            GameTestChecks.check(
                "glasses global surface has addQuad",
                IntegrationTestSupport.callObject(global, "addQuad", 0.0, 0.0, 2.0, 0.0, 2.0, 2.0, 0.0, 2.0, 0xFFFFFF)
                    != null);
            GameTestChecks.check(
                "glasses global surface has addGradientQuad",
                IntegrationTestSupport.callObject(
                    global,
                    "addGradientQuad",
                    0.0,
                    0.0,
                    2.0,
                    0.0,
                    2.0,
                    2.0,
                    0.0,
                    2.0,
                    0xFFFFFF,
                    0x000000,
                    0.5) != null);
            GameTestChecks.check(
                "glasses global surface has addPolygon",
                IntegrationTestSupport.callObject(global, "addPolygon", points(3), 0xFFFFFF) != null);
            GameTestChecks.check(
                "glasses global surface has addGradientPolygon",
                IntegrationTestSupport.callObject(global, "addGradientPolygon", points(3), 0xFFFFFF, 0x000000, 0.5)
                    != null);
            GameTestChecks.check(
                "glasses global surface has addLineStrip",
                IntegrationTestSupport.callObject(global, "addLineStrip", points(3), 0xFFFFFF) != null);
            GameTestChecks.check(
                "glasses global surface has addGradientLineStrip",
                IntegrationTestSupport.callObject(global, "addGradientLineStrip", points(3), 0xFFFFFF, 0x000000, 0.5)
                    != null);
            GameTestChecks.check(
                "glasses global surface has addFluidIcon",
                IntegrationTestSupport.callObject(global, "addFluidIcon", 1.0, 1.0, 4.0, 4.0, "water", 0xFFFFFF)
                    != null);
            GameTestChecks.check(
                "glasses global surface has addTexture",
                IntegrationTestSupport
                    .callObject(global, "addTexture", 1.0, 1.0, 8.0, 8.0, "fuzziperipherals:textures/gui/test.png")
                    != null);
            Object[] groupResult = IntegrationTestSupport.callObject(global, "addGroup", 10.0, 10.0);
            ILuaObject group = groupResult == null || !(groupResult[0] instanceof ILuaObject) ? null
                : (ILuaObject) groupResult[0];
            GameTestChecks.check("glasses global surface has addGroup", group != null);
            Object[] frameResult = IntegrationTestSupport.callObject(global, "addFrame", 20.0, 20.0, 16.0, 16.0);
            ILuaObject frame = frameResult == null || !(frameResult[0] instanceof ILuaObject) ? null
                : (ILuaObject) frameResult[0];
            GameTestChecks.check("glasses global surface has addFrame", frame != null);
            if (group != null) {
                Object[] child = IntegrationTestSupport.callObject(group, "addBox", 1.0, 2.0, 4.0, 4.0, 0xFFFFFF);
                GameTestChecks.check("glasses group has scoped addBox", child != null && child[0] != null);
                if (frame != null) {
                    GameTestChecks.check(
                        "glasses frame has scoped addBox",
                        IntegrationTestSupport.callObject(frame, "addBox", 1.0, 1.0, 4.0, 4.0, 0xFF00FF) != null);
                }
            }
            Object[] relativeOn = IntegrationTestSupport.callObject(global, "setRelativeMode", 64.0, 48.0);
            GameTestChecks.check("glasses surface exposes setRelativeMode", relativeOn != null);
            Object[] relativeState = IntegrationTestSupport.callObject(global, "isRelativeMode");
            GameTestChecks.check(
                "glasses surface reports the relative canvas",
                relativeState != null && relativeState.length == 3
                    && Boolean.TRUE.equals(relativeState[0])
                    && IntegrationTestSupport.number(relativeState, 1) != null
                    && IntegrationTestSupport.number(relativeState, 1) == 64
                    && IntegrationTestSupport.number(relativeState, 2) != null
                    && IntegrationTestSupport.number(relativeState, 2) == 48);
            Object[] byId = IntegrationTestSupport
                .callObject(global, "addBoxWithId", 900.0, 1.0, 1.0, 4.0, 4.0, 0xFFFFFF);
            GameTestChecks.check("glasses surface has addBoxWithId", byId != null && byId[0] != null);
            Object[] cleared = IntegrationTestSupport.callObject(global, "clearElement", 900.0);
            GameTestChecks.check(
                "glasses surface clearElement removes the object",
                cleared != null && Boolean.TRUE.equals(cleared[0]));
            Object[] clearedAgain = IntegrationTestSupport.callObject(global, "clearElement", 900.0);
            GameTestChecks.check(
                "glasses surface clearElement reports a missing id",
                clearedAgain != null && Boolean.FALSE.equals(clearedAgain[0]));
            IntegrationTestSupport.callObject(global, "setRelativeMode", 0.0, 0.0);
            Object[] relativeOff = IntegrationTestSupport.callObject(global, "isRelativeMode");
            GameTestChecks.check(
                "glasses surface disables relative mode",
                relativeOff != null && relativeOff.length == 1 && Boolean.FALSE.equals(relativeOff[0]));
        }

        Object[] messageId = IntegrationTestSupport.call(peripheral, "addMessage", "w3a", 0xFFFFFF, 1.0);
        GameTestChecks
            .check("glasses host addMessage returns an id", messageId != null && messageId[0] instanceof Number);
        Object[] messages = IntegrationTestSupport.call(peripheral, "getMessages");
        GameTestChecks.check(
            "glasses host getMessages returns the queued message",
            messages != null && messages[0] instanceof java.util.Map
                && ((java.util.Map<?, ?>) messages[0]).size() == 1);
        IntegrationTestSupport.call(peripheral, "setHudBackground", 0x112233, 0.5);
        IntegrationTestSupport.call(peripheral, "setHudVisible", false);
        IntegrationTestSupport.call(peripheral, "setHudVisible", true);
        IntegrationTestSupport.call(peripheral, "clearMessages");
        GameTestChecks.check(
            "glasses host clearMessages removes the queue",
            IntegrationTestSupport.call(peripheral, "getMessages") != null
                && ((java.util.Map<?, ?>) IntegrationTestSupport.call(peripheral, "getMessages")[0]).isEmpty());

        Object[] users = IntegrationTestSupport.call(peripheral, "getUsers");
        GameTestChecks.check("glasses getUsers returns a table", users != null && users[0] instanceof java.util.Map);
        IntegrationTestSupport.call(peripheral, "sync");

        TileEntity tile = world.getTileEntity(X, Y, Z);
        GameTestChecks.check("glasses debug host tile exists", tile instanceof TileGlassesDebugHost);
        if (!(tile instanceof TileGlassesDebugHost)) {
            return;
        }
        TileGlassesDebugHost host = (TileGlassesDebugHost) tile;
        long terminalId = host.getTerminalId();
        GameTestChecks.check("glasses host has a terminal id", terminalId > 0L);
        GameTestChecks.check("glasses host is registered by terminal id", GlassesHostRegistry.get(terminalId) == host);
        GameTestChecks.check(
            "glasses surface has the text",
            host.getSurface()
                .snapshotTexts()
                .size() == 1);
        GameTestChecks.check(
            "glasses typed objects include box, line and item icon",
            host.getGlobalSurface()
                .snapshotObjects()
                .size() >= 7 && host.getGlobalSurface()
                    .snapshotObjects()
                    .stream()
                    .anyMatch(
                        object -> object.type
                            == com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry.BOX)
                && host.getGlobalSurface()
                    .snapshotObjects()
                    .stream()
                    .anyMatch(
                        object -> object.type
                            == com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry.LINE)
                && host.getGlobalSurface()
                    .snapshotObjects()
                    .stream()
                    .anyMatch(
                        object -> object.type
                            == com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry.ITEM_ICON));
        GameTestChecks.check(
            "glasses surface text matches the adapter write",
            host.getSurface()
                .snapshotTexts()
                .size() == 1 && "w0".equals(
                    host.getSurface()
                        .snapshotTexts()
                        .get(0).text));
        GameTestChecks.check(
            "glasses typed objects include a texture",
            host.getGlobalSurface()
                .snapshotObjects()
                .stream()
                .anyMatch(
                    object -> object.type
                        == com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry.TEXTURE));
        GameTestChecks.check(
            "glasses typed objects include a group",
            host.getGlobalSurface()
                .snapshotObjects()
                .stream()
                .anyMatch(
                    object -> object.type
                        == com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry.GROUP));
        GameTestChecks.check(
            "glasses typed objects include a nested child",
            host.getGlobalSurface()
                .snapshotObjects()
                .stream()
                .anyMatch(
                    object -> object.parentId > 0 && object.type
                        != com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry.GROUP));
        GameTestChecks.check(
            "glasses surface getAllIds returns all typed objects",
            host.getGlobalSurface()
                .getAllIds()
                .size() >= 7);
        GameTestChecks.check(
            "glasses surface getById returns object 1",
            host.getGlobalSurface()
                .getById(1) != null);
        GameTestChecks.check(
            "glasses surface terminal id matches the host",
            host.getSurface()
                .getTerminalId() == terminalId);
        GameTestChecks.check(
            "glasses surface terminal id is stable across calls",
            host.getSurface()
                .getTerminalId() == terminalId
                && host.getSurface()
                    .getTerminalId() == terminalId);

        ItemStack glasses = new ItemStack(ContentRegistry.glasses);
        ItemGlasses item = (ItemGlasses) glasses.getItem();
        GameTestChecks.check(
            "glasses item is a helmet armor item",
            item instanceof ItemArmor && ((ItemArmor) item).armorType == 0);
        GameTestChecks.check("glasses item is not stackable beyond one", glasses.getMaxStackSize() == 1);
        item.setTerminalId(glasses, terminalId);
        GameTestChecks.check("glasses item stores terminal id", item.getTerminalId(glasses) == terminalId);
        GameTestChecks.check(
            "glasses item format is stable",
            TerminalId.format(terminalId)
                .equals(TerminalId.format(item.getTerminalId(glasses))));
        GameTestChecks.check("wireless keyboard item is registered", ContentRegistry.wirelessKeyboard != null);
        GameTestChecks.check(
            "wireless keyboard is non-stackable",
            ContentRegistry.wirelessKeyboard != null && ContentRegistry.wirelessKeyboard.getItemStackLimit() == 1);
        boolean uiAtlasBundled = false;
        try (InputStream stream = GlassesChecks.class
            .getResourceAsStream("/assets/fuzziperipherals/textures/gui/glasses_ui.png")) {
            uiAtlasBundled = stream != null && stream.read() >= 0;
        } catch (IOException ignored) {
            uiAtlasBundled = false;
        }
        GameTestChecks.check("glasses UI atlas is bundled", uiAtlasBundled);

        FakePlayer fake = FakePlayerFactory.getMinecraft((net.minecraft.world.WorldServer) world);
        fake.inventory.mainInventory[fake.inventory.currentItem] = glasses;
        world.setBlockMetadataWithNotify(X, Y, Z, 0, 3);
        net.minecraft.block.Block block = world.getBlock(X, Y, Z);
        boolean bound = block.onBlockActivated(world, X, Y, Z, fake, 2, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check("glasses bind action succeeds", bound);
        GameTestChecks.check("glasses bind writes terminal id", item.getTerminalId(fake.getHeldItem()) == terminalId);
        item.clearTerminalId(glasses);
        GameTestChecks.check("glasses item clears terminal id", item.getTerminalId(glasses) == 0L);

        NBTTagCompound tag = new NBTTagCompound();
        host.writeToNBT(tag);
        TileGlassesDebugHost loaded = new TileGlassesDebugHost();
        loaded.readFromNBT(tag);
        GameTestChecks.check("glasses host terminal id survives NBT", loaded.getTerminalId() == terminalId);

        NBTTagCompound revisionTag = new NBTTagCompound();
        host.writeToNBT(revisionTag);
        revisionTag.setInteger("revision", 7);
        TileGlassesDebugHost revisionLoaded = new TileGlassesDebugHost();
        revisionLoaded.readFromNBT(revisionTag);
        NBTTagCompound revisionOut = new NBTTagCompound();
        revisionLoaded.writeToNBT(revisionOut);
        GameTestChecks.check(
            "glasses host revision survives NBT",
            revisionOut.getInteger("revision") == 7 && revisionLoaded.getTerminalId() == terminalId);

        GameTestChecks.check(
            "glasses debug host is not in a creative tab",
            creativeTabOf(ContentRegistry.glassesDebugHost) == null);
        GameTestChecks
            .check("glasses debug host has no crafting recipe", !hasRecipeFor(ContentRegistry.glassesDebugHost));

        IntegrationTestSupport.call(peripheral, "clear");
        GameTestChecks.check(
            "glasses clear removes the text",
            host.getSurface()
                .snapshotTexts()
                .isEmpty());

        Object[] readded = IntegrationTestSupport.call(peripheral, "addText", 3.0, 4.0, "after-clear", 0x00FF00);
        GameTestChecks.check("glasses addText works after clear", readded != null && readded[0] != null);
        GameTestChecks.check(
            "glasses adapter addText updates the host surface",
            host.getSurface()
                .snapshotTexts()
                .size() == 1 && "after-clear".equals(
                    host.getSurface()
                        .snapshotTexts()
                        .get(0).text));
        IntegrationTestSupport.call(peripheral, "sync");
        host.getSurface()
            .clear();
        GameTestChecks.check(
            "glasses host surface clear removes the text",
            host.getSurface()
                .snapshotTexts()
                .isEmpty());

        FakePlayer capturePlayer = FakePlayerFactory.getMinecraft((net.minecraft.world.WorldServer) world);
        ItemStack captureGlasses = new ItemStack(ContentRegistry.glasses);
        ((ItemGlasses) captureGlasses.getItem()).setTerminalId(captureGlasses, terminalId);
        capturePlayer.inventory.armorInventory[3] = captureGlasses;
        host.getGlobalSurface()
            .clear();
        try {
            host.getGlobalSurface()
                .addText(10, 10, "hit", 0xFFFFFF);
        } catch (dan200.computercraft.api.lua.LuaException e) {
            throw new RuntimeException(e);
        }
        RecordingComputer recording = new RecordingComputer();
        host.addComputer(recording);
        GlassesCaptureEvents.enqueue(
            capturePlayer,
            new GlassesCaptureMessage(terminalId, GlassesCaptureMessage.MOUSE_DOWN, 0, 0, 10, 10, 0, 0));
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "glasses capture dispatches component event",
            recording.lastEvent != null && recording.lastEvent.startsWith("glasses_component_mouse_"));
        host.removeComputer(recording);
        host.getGlobalSurface()
            .clear();

        host.invalidate();
        GameTestChecks.check("glasses host unregisters on invalidation", GlassesHostRegistry.get(terminalId) == null);

        world.setBlockToAir(X, Y, Z);
        GameTestChecks
            .check("glasses host stays unregistered after removal", GlassesHostRegistry.get(terminalId) == null);
    }

    private static final Object NO_TAB_ACCESS = new Object();

    /**
     * Creative-tab accessors are @SideOnly(CLIENT) and stripped on a dedicated server, so read the backing field
     * instead of calling getCreativeTabToDisplayOn().
     */
    private static Object creativeTabOf(net.minecraft.block.Block block) {
        if (block == null) {
            return NO_TAB_ACCESS;
        }
        try {
            java.lang.reflect.Field field = net.minecraft.block.Block.class.getDeclaredField("displayOnCreativeTab");
            field.setAccessible(true);
            return field.get(block);
        } catch (ReflectiveOperationException e) {
            return NO_TAB_ACCESS;
        }
    }

    private static boolean hasRecipeForItem(Item item) {
        if (item == null) {
            return false;
        }
        List<?> recipes = CraftingManager.getInstance()
            .getRecipeList();
        if (recipes == null) {
            return false;
        }
        for (Object object : recipes) {
            if (!(object instanceof IRecipe)) {
                continue;
            }
            ItemStack output;
            try {
                output = ((IRecipe) object).getRecipeOutput();
            } catch (RuntimeException ignored) {
                continue;
            }
            if (output != null && output.getItem() == item) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasRecipeFor(net.minecraft.block.Block block) {
        if (block == null) {
            return false;
        }
        Item blockItem = Item.getItemFromBlock(block);
        if (blockItem == null) {
            return false;
        }
        List<?> recipes = CraftingManager.getInstance()
            .getRecipeList();
        if (recipes == null) {
            return false;
        }
        for (Object object : recipes) {
            if (!(object instanceof IRecipe)) {
                continue;
            }
            ItemStack output;
            try {
                output = ((IRecipe) object).getRecipeOutput();
            } catch (RuntimeException ignored) {
                continue;
            }
            if (output != null && output.getItem() == blockItem) {
                return true;
            }
        }
        return false;
    }

    private static java.util.Map<Object, Object> points(int count) {
        java.util.Map<Object, Object> table = new java.util.LinkedHashMap<>();
        for (int i = 1; i <= count; i++) {
            java.util.Map<Object, Object> point = new java.util.LinkedHashMap<>();
            point.put("x", i);
            point.put("y", i + 1);
            table.put(i, point);
        }
        return table;
    }

    private static final class RecordingComputer implements IComputerAccess {

        private String lastEvent;

        @Override
        public String mount(String name, dan200.computercraft.api.filesystem.IMount mount) {
            return name;
        }

        @Override
        public String mount(String name, dan200.computercraft.api.filesystem.IMount mount, String location) {
            return location;
        }

        @Override
        public String mountWritable(String name, dan200.computercraft.api.filesystem.IWritableMount mount) {
            return name;
        }

        @Override
        public String mountWritable(String name, dan200.computercraft.api.filesystem.IWritableMount mount,
            String location) {
            return location;
        }

        @Override
        public void unmount(String location) {}

        @Override
        public int getID() {
            return 29;
        }

        @Override
        public void queueEvent(String event, Object[] args) {
            lastEvent = event;
        }

        @Override
        public String getAttachmentName() {
            return "test";
        }
    }
}
