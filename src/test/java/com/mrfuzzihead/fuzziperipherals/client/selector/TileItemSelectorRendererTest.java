package com.mrfuzzihead.fuzziperipherals.client.selector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.selector.SelectorOrientation;
import com.mrfuzzihead.fuzziperipherals.content.selector.TileItemSelector;

class TileItemSelectorRendererTest {

    private final TileItemSelectorRenderer renderer = new TileItemSelectorRenderer();

    @Test
    void orientationUsesWorldMetadataWhenAvailableAndFallsBackToBlockMetadata() {
        World world = mock(World.class);
        when(world.getBlockMetadata(1, 2, 3)).thenReturn(7);
        TileItemSelector tile = new TileItemSelector();
        tile.xCoord = 1;
        tile.yCoord = 2;
        tile.zCoord = 3;
        tile.setWorldObj(world);
        assertEquals(SelectorOrientation.DOWN_WEST, TileItemSelectorRenderer.resolveOrientation(tile));

        TileItemSelector detached = new TileItemSelector();
        detached.blockMetadata = 4;
        assertEquals(SelectorOrientation.WEST_DOWN, TileItemSelectorRenderer.resolveOrientation(detached));
        detached.blockMetadata = -1;
        assertEquals(SelectorOrientation.DOWN_NORTH, TileItemSelectorRenderer.resolveOrientation(detached));
    }

    @Test
    void displayEntityIsCachedAndHoverStartIsReset() {
        TileItemSelector first = new TileItemSelector();
        EntityItem entity = renderer.getDisplayEntity(first);
        assertNotNull(entity);
        assertEquals(0.0F, entity.hoverStart);
        assertSame(entity, renderer.getDisplayEntity(first));
        assertSame(entity, renderer.getDisplayEntity(new TileItemSelector()));
    }

    @Test
    void renderInFrameStateIsRestoredOnSuccessAndFailure() {
        boolean previous = RenderItem.renderInFrame;
        try {
            RenderItem.renderInFrame = false;
            AtomicBoolean called = new AtomicBoolean();
            TileItemSelectorRenderer.runRenderInFrame(() -> {
                assertTrue(RenderItem.renderInFrame);
                called.set(true);
            });
            assertTrue(called.get());
            assertEquals(false, RenderItem.renderInFrame);

            RenderItem.renderInFrame = true;
            assertThrows(IllegalStateException.class, () -> TileItemSelectorRenderer.runRenderInFrame(() -> {
                assertTrue(RenderItem.renderInFrame);
                throw new IllegalStateException("render failure");
            }));
            assertEquals(true, RenderItem.renderInFrame);
            TileItemSelectorRenderer.runRenderInFrame(() -> {});
            assertEquals(true, RenderItem.renderInFrame);
        } finally {
            RenderItem.renderInFrame = previous;
        }
    }

    @Test
    void blockRendererDelegatesRenderIdAndInventoryFlag() {
        TileItemSelectorBlockRenderer blockRenderer = new TileItemSelectorBlockRenderer(321);
        assertEquals(321, blockRenderer.getRenderId());
        assertTrue(blockRenderer.shouldRender3DInInventory(321));
        assertEquals(0, new TileItemSelectorBlockRenderer(0).getRenderId());
    }

    @Test
    void selectionHandlerIgnoresNullEvents() {
        new ItemSelectorSelectionHandler().onDrawBlockHighlight(null);
    }
}
