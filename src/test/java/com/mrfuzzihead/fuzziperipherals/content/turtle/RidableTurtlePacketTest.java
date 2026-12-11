package com.mrfuzzihead.fuzziperipherals.content.turtle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import io.netty.buffer.Unpooled;

class RidableTurtlePacketTest {

    @Test
    void roundTripsMovementRequest() {
        RidableTurtlePacket packet = new RidableTurtlePacket(42, RidableTurtleEntity.ACTION_TURN_LEFT, -7);
        io.netty.buffer.ByteBuf buffer = Unpooled.buffer();
        packet.toBytes(buffer);
        RidableTurtlePacket decoded = new RidableTurtlePacket();
        decoded.fromBytes(buffer);
        assertEquals(42, decoded.getEntityId());
        assertEquals(RidableTurtleEntity.ACTION_TURN_LEFT, decoded.getAction());
        assertEquals(-7, decoded.getDimension());
    }
}
