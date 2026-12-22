package com.mrfuzzihead.fuzziperipherals.network.binding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.INetHandler;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindings;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.Unpooled;

class WornBindingRequestMessageTest {

    @AfterEach
    void resetHands() {
        HeldHands.resetForTest();
        HeldBindings.resetForTest();
    }

    @Test
    void roundTripsAndRejectsMalformedVersions() throws Exception {
        WornBindingRequestMessage message = new WornBindingRequestMessage();
        assertEquals(WornBindingRequestMessage.PROTOCOL_VERSION, message.getVersion());
        assertTrue(message.isSupportedVersion());
        assertThrows(IllegalArgumentException.class, () -> message.fromBytes(Unpooled.buffer()));
        assertThrows(
            IllegalArgumentException.class,
            () -> message.fromBytes(
                Unpooled.buffer()
                    .writeByte(1)
                    .writeByte(0)));
        assertThrows(
            IllegalArgumentException.class,
            () -> message.fromBytes(
                Unpooled.buffer()
                    .writeByte(99)));
        assertThrows(IllegalArgumentException.class, () -> message.fromBytes(null));
        assertThrows(IllegalArgumentException.class, () -> message.toBytes(null));
        message.toBytes(Unpooled.buffer());
        Field version = WornBindingRequestMessage.class.getDeclaredField("version");
        version.setAccessible(true);
        version.setInt(message, WornBindingRequestMessage.PROTOCOL_VERSION + 1);
        assertFalse(message.isSupportedVersion());
    }

    @Test
    void handlerRequiresSupportedServerPlayerAndSneakingEmptyHands() {
        BindingNetwork.WornBindingRequestHandler handler = new BindingNetwork.WornBindingRequestHandler();
        WornBindingRequestMessage message = new WornBindingRequestMessage();
        assertNull(handler.onMessage(null, context(null, Side.SERVER)));
        assertNull(handler.onMessage(message, null));
        assertNull(handler.onMessage(message, context(null, Side.CLIENT)));

        NetHandlerPlayServer net = mock(NetHandlerPlayServer.class);
        assertNull(handler.onMessage(message, context(net, Side.SERVER)));

        net.playerEntity = player(false, null);
        assertNull(handler.onMessage(message, context(net, Side.SERVER)));

        EntityPlayerMP sneaking = player(true, null);
        net.playerEntity = sneaking;
        assertNull(handler.onMessage(message, context(net, Side.SERVER)));
        assertTrue(HeldBindings.shouldRequestWornPair(sneaking));
        assertFalse(HeldBindings.shouldRequestWornPair(player(true, new ItemStack(Items.stick))));
        BindingNetwork.sendWornBindingRequest();
    }

    private static EntityPlayerMP player(boolean sneaking, ItemStack main) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = mock(InventoryPlayer.class);
        player.inventory.mainInventory = new ItemStack[36];
        player.worldObj = mock(World.class);
        org.mockito.Mockito.when(player.isSneaking())
            .thenReturn(sneaking);
        org.mockito.Mockito.when(player.getCurrentEquippedItem())
            .thenReturn(main);
        org.mockito.Mockito.when(player.getUniqueID())
            .thenReturn(UUID.randomUUID());
        return player;
    }

    private static MessageContext context(INetHandler handler, Side side) {
        try {
            Constructor<MessageContext> constructor = MessageContext.class
                .getDeclaredConstructor(INetHandler.class, Side.class);
            constructor.setAccessible(true);
            return constructor.newInstance(handler, side);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not create MessageContext", e);
        }
    }
}
