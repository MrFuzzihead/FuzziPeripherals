package com.mrfuzzihead.fuzziperipherals.content.mystcraft;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.core.converter.LuaTypeConverter;
import com.xcompwiz.mystcraft.api.item.IItemPageCollection;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;

/** Lua view of one Mystcraft notebook stack inside a writing desk. */
final class MystcraftNotebookWrapper implements ILuaObject {

    private static final String[] METHODS = new String[] { "getName", "getAllPages", "getSlotCount", "getPageFromSlot",
        "getPages" };

    private final WorldServer world;
    private final IItemPageCollection collection;
    private final ItemStack notebook;

    MystcraftNotebookWrapper(WorldServer world, IItemPageCollection collection, ItemStack notebook) {
        this.world = world;
        this.collection = collection;
        this.notebook = notebook;
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public Object[] callMethod(ILuaContext context, int method, Object[] args) throws LuaException {
        switch (method) {
            case 0:
                return new Object[] { name() };
            case 1:
            case 4:
                return new Object[] { LuaTypeConverter.toLua(pages()) };
            case 2:
                return new Object[] { pages().size() };
            case 3:
                int slot = integer(args, 0, "slot") - 1;
                List<ItemStack> pages = pages();
                if (slot < 0 || slot >= pages.size()) {
                    throw new LuaException("slot out of range");
                }
                return new Object[] { LuaTypeConverter.toLua(pages.get(slot)) };
            default:
                throw new LuaException("No such method index " + method);
        }
    }

    ItemStack removePage(ItemStack page) {
        return collection.remove(fakePlayer(), notebook, page);
    }

    ItemStack addPage(ItemStack page) {
        return collection.addPage(fakePlayer(), notebook, page);
    }

    String name() {
        return collection.getDisplayName(fakePlayer(), notebook);
    }

    List<ItemStack> pages() {
        List<ItemStack> result = collection.getItems(fakePlayer(), notebook);
        return result == null ? new ArrayList<>() : result;
    }

    private EntityPlayer fakePlayer() {
        return FakePlayerFactory.getMinecraft(world);
    }

    private static int integer(Object[] args, int index, String name) throws LuaException {
        if (index >= args.length || !(args[index] instanceof Number)) {
            throw new LuaException("Expected number for argument '" + name + "'");
        }
        return ((Number) args[index]).intValue();
    }
}
