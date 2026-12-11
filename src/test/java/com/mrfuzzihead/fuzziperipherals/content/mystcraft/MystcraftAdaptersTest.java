package com.mrfuzzihead.fuzziperipherals.content.mystcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.xcompwiz.mystcraft.api.hook.LinkPropertyAPI;
import com.xcompwiz.mystcraft.api.hook.LinkingAPI;
import com.xcompwiz.mystcraft.api.hook.PageAPI;
import com.xcompwiz.mystcraft.api.hook.SymbolAPI;
import com.xcompwiz.mystcraft.api.item.IItemPortalActivator;
import com.xcompwiz.mystcraft.api.linking.ILinkInfo;
import com.xcompwiz.mystcraft.api.symbol.IAgeSymbol;
import com.xcompwiz.mystcraft.tileentity.TileEntityDesk;

import dan200.computercraft.api.lua.LuaException;

class MystcraftAdaptersTest {

    @AfterEach
    void clearApi() {
        MystcraftAccess.linkingApi = null;
        MystcraftAccess.linkPropertiesApi = null;
        MystcraftAccess.pageApi = null;
        MystcraftAccess.symbolApi = null;
    }

    @Test
    void readsDeskCapacity() {
        TileEntityDesk desk = mock(TileEntityDesk.class);
        when(desk.getMaxSurfaceTabCount()).thenReturn(8);
        assertEquals(8, new MystcraftWritingDeskAdapter().getMaxNotebookCount(desk));
    }

    @Test
    void findsLastNotebookSlotAndRejectsEmptySlots() throws Exception {
        TileEntityDesk desk = mock(TileEntityDesk.class);
        when(desk.getMaxSurfaceTabCount()).thenReturn(8);
        when(desk.getTabItem((byte) 6)).thenReturn(new ItemStack(new Item()));
        MystcraftWritingDeskAdapter adapter = new MystcraftWritingDeskAdapter();
        assertEquals(7, adapter.getLastNotebookSlot(desk));
        assertThrows(LuaException.class, () -> adapter.getNotebook(desk, 0));
        assertThrows(LuaException.class, () -> adapter.getNotebook(desk, 9));
        assertThrows(LuaException.class, () -> adapter.getNotebook(desk, 1));
    }

    @Test
    void addsPageAndLinkPanelMetadata() {
        PageAPI pageApi = mock(PageAPI.class);
        SymbolAPI symbolApi = mock(SymbolAPI.class);
        IAgeSymbol symbol = mock(IAgeSymbol.class);
        when(symbol.displayName()).thenReturn("Link Panel");
        when(symbol.getPoem()).thenReturn(new String[] { "a", "b" });
        when(pageApi.getPageSymbol(Mockito.any(ItemStack.class))).thenReturn("link");
        when(pageApi.hasLinkPanel(Mockito.any(ItemStack.class))).thenReturn(true);
        when(pageApi.getPageLinkProperties(Mockito.any(ItemStack.class))).thenReturn(Arrays.asList("intra", "natural"));
        when(symbolApi.getSymbol("link")).thenReturn(symbol);
        MystcraftAccess.pageApi = pageApi;
        MystcraftAccess.symbolApi = symbolApi;

        ItemStack stack = new ItemStack(new Item());
        Map<Object, Object> details = new LinkedHashMap<>();
        new MystcraftPageMetadata().addDetails(stack, details);
        assertNotNull(details.get("symbol"));
        @SuppressWarnings("unchecked")
        Map<Object, Object> symbolDetails = (Map<Object, Object>) details.get("symbol");
        assertEquals("link", symbolDetails.get("id"));
        assertEquals("Link Panel", symbolDetails.get("name"));

        new MystcraftLinkPanelMetadata().addDetails(stack, details);
        assertNotNull(details.get("link_panel"));
        assertTrue(((java.util.Collection<?>) details.get("link_panel")).contains("intra"));
    }

    private static final class TestBook extends Item implements IItemPortalActivator {

        @Override
        public void onPortalCollision(ItemStack stack, net.minecraft.world.World world,
            net.minecraft.entity.Entity entity, int x, int y, int z) {}

        @Override
        public int getPortalColor(ItemStack stack, net.minecraft.world.World world) {
            return 0;
        }
    }

    @Test
    void addsBookMetadata() {
        Item item = new TestBook();
        LinkingAPI linkingApi = mock(LinkingAPI.class);
        LinkPropertyAPI propertyApi = mock(LinkPropertyAPI.class);
        ILinkInfo link = mock(ILinkInfo.class);
        when(link.getDisplayName()).thenReturn("Overworld");
        when(link.getDimensionUID()).thenReturn(0);
        when(link.getFlag("natural")).thenReturn(true);
        when(propertyApi.getLinkProperties()).thenReturn(Arrays.asList("natural"));
        when(linkingApi.createLinkInfo(Mockito.any(NBTTagCompound.class))).thenReturn(link);
        MystcraftAccess.linkingApi = linkingApi;
        MystcraftAccess.linkPropertiesApi = propertyApi;

        ItemStack stack = new ItemStack(item);
        stack.setTagCompound(new NBTTagCompound());
        Map<Object, Object> details = new LinkedHashMap<>();
        System.out.println(
            "DEBUG item=" + stack.getItem()
                + " portal="
                + (stack.getItem() instanceof IItemPortalActivator)
                + " api="
                + MystcraftAccess.linkingApi
                + " tag="
                + stack.getTagCompound());
        new MystcraftBookMetadata().addDetails(stack, details);
        assertNotNull(details.get("myst_book"));
        assertTrue(details.get("myst_book") instanceof Map);
        @SuppressWarnings("unchecked")
        Map<Object, Object> book = (Map<Object, Object>) details.get("myst_book");
        assertEquals("Overworld", book.get("destination"));
        assertEquals(0, book.get("dimension"));
    }
}
