package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Safe atlas availability/binding and cached fallback tests without a live client. */
class GlassesUiTexturesTest {

    @AfterEach
    void resetCache() {
        GlassesUiTextures.resetForTest();
    }

    @Test
    void availableResourceAndTextureManagerBindAtlas() throws Exception {
        IResourceManager resources = mock(IResourceManager.class);
        TextureManager textures = mock(TextureManager.class);
        IResource resource = mock(IResource.class);
        when(resources.getResource(GlassesUiTextures.ATLAS)).thenReturn(resource);
        when(resource.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[] { 1, 2, 3 }));

        assertTrue(GlassesUiTextures.isAvailable(resources));
        assertTrue(GlassesUiTextures.bind(textures));
        verify(textures).bindTexture(GlassesUiTextures.ATLAS);
    }

    @Test
    void missingResourceOrNullInputsFailClosed() throws Exception {
        assertFalse(GlassesUiTextures.isAvailable((IResourceManager) null));
        assertFalse(GlassesUiTextures.bind((TextureManager) null));
        assertFalse(GlassesUiTextures.bind((net.minecraft.client.Minecraft) null));

        GlassesUiTextures.resetForTest();
        IResourceManager resources = mock(IResourceManager.class);
        TextureManager textures = mock(TextureManager.class);
        when(resources.getResource(GlassesUiTextures.ATLAS)).thenThrow(new IOException("missing"));

        assertFalse(GlassesUiTextures.isAvailable(resources));
        assertFalse(GlassesUiTextures.bind(textures));
        verify(textures, never()).bindTexture(GlassesUiTextures.ATLAS);
    }

    @Test
    void nullResourceAndNullStreamFailClosed() throws Exception {
        IResourceManager resources = mock(IResourceManager.class);
        when(resources.getResource(GlassesUiTextures.ATLAS)).thenReturn(null);
        assertFalse(GlassesUiTextures.isAvailable(resources));

        GlassesUiTextures.resetForTest();
        IResource resource = mock(IResource.class);
        when(resources.getResource(GlassesUiTextures.ATLAS)).thenReturn(resource);
        when(resource.getInputStream()).thenReturn(null);
        assertFalse(GlassesUiTextures.isAvailable(resources));
    }

    @Test
    void bindFailureCachesUnavailableUntilReset() throws Exception {
        IResourceManager resources = mock(IResourceManager.class);
        TextureManager textures = mock(TextureManager.class);
        IResource resource = mock(IResource.class);
        when(resources.getResource(GlassesUiTextures.ATLAS)).thenReturn(resource);
        when(resource.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[] { 1 }));
        doThrow(new RuntimeException("bad texture")).when(textures)
            .bindTexture(GlassesUiTextures.ATLAS);

        assertTrue(GlassesUiTextures.isAvailable(resources));
        assertFalse(GlassesUiTextures.bind(textures));
        assertFalse(GlassesUiTextures.isAvailable(resources), "bind failure caches fallback");

        GlassesUiTextures.resetForTest();
        assertTrue(GlassesUiTextures.isAvailable(resources), "reset allows rechecking after resource reload");
    }
}
