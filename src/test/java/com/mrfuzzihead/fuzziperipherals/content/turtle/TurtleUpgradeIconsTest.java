package com.mrfuzzihead.fuzziperipherals.content.turtle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeIcons.Stitcher;

/** Verifies the six peripheral turtle upgrades use dedicated block-atlas sprites. */
class TurtleUpgradeIconsTest {

    @Test
    void upgradeIconsComeFromDedicatedBlockAtlasSprites() {
        Map<String, IIcon> stitched = new HashMap<>();
        IIconRegister register = mock(IIconRegister.class);
        when(register.registerIcon(anyString())).thenAnswer(invocation -> {
            String name = invocation.getArgument(0);
            IIcon icon = mock(IIcon.class);
            stitched.put(name, icon);
            return icon;
        });

        TurtleUpgradeIcons.registerIcons(register);

        verify(register).registerIcon(TurtleUpgradeIcons.FEEDER);
        verify(register).registerIcon(TurtleUpgradeIcons.GARDENER);
        verify(register).registerIcon(TurtleUpgradeIcons.CHUNK_LOADER);
        verify(register).registerIcon(TurtleUpgradeIcons.COMPASS);
        verify(register).registerIcon(TurtleUpgradeIcons.SIGN_READER);
        verify(register).registerIcon(TurtleUpgradeIcons.RIDABLE);

        assertSame(stitched.get(TurtleUpgradeIcons.FEEDER), new TurtleUpgradeFeeder().getIcon(null, null));
        assertSame(stitched.get(TurtleUpgradeIcons.GARDENER), new TurtleUpgradeGardener().getIcon(null, null));
        assertSame(stitched.get(TurtleUpgradeIcons.CHUNK_LOADER), new TurtleUpgradeChunkLoader().getIcon(null, null));
        assertSame(stitched.get(TurtleUpgradeIcons.COMPASS), new TurtleUpgradeCompass().getIcon(null, null));
        assertSame(stitched.get(TurtleUpgradeIcons.SIGN_READER), new TurtleUpgradeSignReader().getIcon(null, null));
        assertSame(stitched.get(TurtleUpgradeIcons.RIDABLE), new TurtleUpgradeRidable().getIcon(null, null));
    }

    @Test
    void stitcherRegistersIconsOnlyForBlocksAtlas() {
        TextureMap blocksAtlas = mock(TextureMap.class);
        when(blocksAtlas.getTextureType()).thenReturn(0);
        when(blocksAtlas.registerIcon(anyString())).thenAnswer(invocation -> mock(IIcon.class));

        Stitcher stitcher = new Stitcher();
        stitcher.onTextureStitch(new TextureStitchEvent.Pre(blocksAtlas));
        verify(blocksAtlas, times(6)).registerIcon(anyString());

        TextureMap itemsAtlas = mock(TextureMap.class);
        when(itemsAtlas.getTextureType()).thenReturn(1);
        stitcher.onTextureStitch(new TextureStitchEvent.Pre(itemsAtlas));
        verify(itemsAtlas, never()).registerIcon(anyString());
    }

    @Test
    void dedicatedSpritesAreBundledAs16x16ArgbTextures() throws IOException {
        String[] sprites = { TurtleUpgradeIcons.FEEDER, TurtleUpgradeIcons.GARDENER, TurtleUpgradeIcons.CHUNK_LOADER,
            TurtleUpgradeIcons.COMPASS, TurtleUpgradeIcons.SIGN_READER, TurtleUpgradeIcons.RIDABLE };
        for (String sprite : sprites) {
            String path = "/assets/" + sprite.substring(0, sprite.indexOf(':'))
                + "/textures/blocks/"
                + sprite.substring(sprite.indexOf(':') + 1)
                + ".png";
            try (InputStream stream = TurtleUpgradeIconsTest.class.getResourceAsStream(path)) {
                assertNotNull(stream, "missing " + path);
                BufferedImage image = ImageIO.read(stream);
                assertNotNull(image, "unreadable " + path);
                assertEquals(16, image.getWidth(), path);
                assertEquals(16, image.getHeight(), path);
                assertTrue(
                    image.getColorModel()
                        .hasAlpha(),
                    path + " must keep alpha");
            }
        }
    }
}
