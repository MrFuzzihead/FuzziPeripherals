package com.mrfuzzihead.fuzziperipherals.network.neural;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/**
 * S2C feedback for server-authorized neural control self-actions. The owner's client needs a direct visual cue because
 * vanilla server-side swing packets are broadcast only to tracking players and server-side item use does not start
 * the local client item-use animation.
 */
public final class NeuralControlFeedbackMessage implements IMessage {

    public static final int ACTION_SWING = 0;
    public static final int ACTION_USE = 1;
    public static final int ACTION_STOP_USE = 2;
    public static final int MAX_DURATION = 1200;

    private int action;
    private int duration;

    public NeuralControlFeedbackMessage() {}

    public NeuralControlFeedbackMessage(int action, int duration) {
        validate(action, duration);
        this.action = action;
        this.duration = duration;
    }

    public int getAction() {
        return action;
    }

    public int getDuration() {
        return duration;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer == null || buffer.readableBytes() != 5) {
            throw new IllegalArgumentException("neural control feedback must contain exactly five bytes");
        }
        action = buffer.readUnsignedByte();
        duration = buffer.readInt();
        validate(action, duration);
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        if (buffer == null) {
            throw new IllegalArgumentException("neural control feedback buffer is null");
        }
        validate(action, duration);
        buffer.writeByte(action);
        buffer.writeInt(duration);
    }

    private static void validate(int action, int duration) {
        if (action < ACTION_SWING || action > ACTION_STOP_USE) {
            throw new IllegalArgumentException("unsupported neural control feedback action " + action);
        }
        if (action == ACTION_USE) {
            if (duration < 1 || duration > MAX_DURATION) {
                throw new IllegalArgumentException("neural control use feedback duration out of range: " + duration);
            }
        } else if (duration != 0) {
            throw new IllegalArgumentException("neural control feedback action " + action + " must have zero duration");
        }
    }
}
