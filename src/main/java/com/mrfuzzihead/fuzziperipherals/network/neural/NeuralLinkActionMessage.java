package com.mrfuzzihead.fuzziperipherals.network.neural;

import java.util.UUID;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/**
 * C2S request for the owner-only worn Neural Links screen. Every action is revalidated live by the server service;
 * malformed or unsupported payloads are decoded as invalid so the handler safely ignores them.
 */
public final class NeuralLinkActionMessage implements IMessage {

    public static final int PROTOCOL_VERSION = 1;

    public static final int ACTION_OPEN = 0;
    public static final int ACTION_PAIR = 1;
    public static final int ACTION_UNPAIR = 2;
    public static final int ACTION_OPEN_TERMINAL = 3;

    private int version = PROTOCOL_VERSION;
    private int action = ACTION_OPEN;
    private int entityId;
    private UUID linkId;
    private boolean supportedVersion = true;
    private boolean valid;

    public NeuralLinkActionMessage() {}

    public NeuralLinkActionMessage(int action, int entityId, UUID linkId) {
        switch (action) {
            case ACTION_OPEN:
                this.entityId = 0;
                this.linkId = null;
                break;
            case ACTION_PAIR:
                if (entityId <= 0) {
                    throw new IllegalArgumentException("Neural link pair requires a positive entity id");
                }
                this.entityId = entityId;
                this.linkId = null;
                break;
            case ACTION_UNPAIR:
            case ACTION_OPEN_TERMINAL:
                if (linkId == null
                    || (linkId.getMostSignificantBits() == 0L && linkId.getLeastSignificantBits() == 0L)) {
                    throw new IllegalArgumentException("Neural link action requires a non-zero link id");
                }
                this.entityId = 0;
                this.linkId = linkId;
                break;
            default:
                throw new IllegalArgumentException("Unknown neural link action " + action);
        }
        this.action = action;
        this.version = PROTOCOL_VERSION;
        this.supportedVersion = true;
        this.valid = true;
    }

    public static NeuralLinkActionMessage open() {
        return new NeuralLinkActionMessage(ACTION_OPEN, 0, null);
    }

    public static NeuralLinkActionMessage pair(int entityId) {
        return new NeuralLinkActionMessage(ACTION_PAIR, entityId, null);
    }

    public static NeuralLinkActionMessage unpair(UUID linkId) {
        return new NeuralLinkActionMessage(ACTION_UNPAIR, 0, linkId);
    }

    public static NeuralLinkActionMessage openTerminal(UUID linkId) {
        return new NeuralLinkActionMessage(ACTION_OPEN_TERMINAL, 0, linkId);
    }

    public int getVersion() {
        return version;
    }

    public int getAction() {
        return action;
    }

    public int getEntityId() {
        return entityId;
    }

    public UUID getLinkId() {
        return linkId;
    }

    public boolean isSupportedVersion() {
        return supportedVersion;
    }

    public boolean isValid() {
        return valid;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        valid = false;
        supportedVersion = false;
        entityId = 0;
        linkId = null;
        if (buffer == null || buffer.readableBytes() < 2) {
            return;
        }
        try {
            int decodedVersion = buffer.readUnsignedByte();
            version = decodedVersion;
            if (decodedVersion != PROTOCOL_VERSION) {
                return;
            }
            supportedVersion = true;
            int decodedAction = buffer.readUnsignedByte();
            int decodedEntityId = 0;
            UUID decodedLinkId = null;
            switch (decodedAction) {
                case ACTION_OPEN:
                    if (buffer.readableBytes() != 0) {
                        return;
                    }
                    break;
                case ACTION_PAIR:
                    if (buffer.readableBytes() != 4) {
                        return;
                    }
                    decodedEntityId = buffer.readInt();
                    if (decodedEntityId <= 0) {
                        return;
                    }
                    break;
                case ACTION_UNPAIR:
                case ACTION_OPEN_TERMINAL:
                    if (buffer.readableBytes() != 16) {
                        return;
                    }
                    long most = buffer.readLong();
                    long least = buffer.readLong();
                    if (most == 0L && least == 0L) {
                        return;
                    }
                    decodedLinkId = new UUID(most, least);
                    break;
                default:
                    return;
            }
            action = decodedAction;
            entityId = decodedEntityId;
            linkId = decodedLinkId;
            valid = true;
        } catch (RuntimeException ignored) {
            valid = false;
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        if (buffer == null) {
            throw new IllegalArgumentException("neural link action buffer is null");
        }
        if (!valid) {
            throw new IllegalArgumentException("neural link action is invalid");
        }
        buffer.writeByte(PROTOCOL_VERSION);
        buffer.writeByte(action);
        switch (action) {
            case ACTION_OPEN:
                break;
            case ACTION_PAIR:
                if (entityId <= 0) {
                    throw new IllegalArgumentException("Neural link pair requires a positive entity id");
                }
                buffer.writeInt(entityId);
                break;
            case ACTION_UNPAIR:
            case ACTION_OPEN_TERMINAL:
                if (linkId == null) {
                    throw new IllegalArgumentException("Neural link action requires a link id");
                }
                buffer.writeLong(linkId.getMostSignificantBits());
                buffer.writeLong(linkId.getLeastSignificantBits());
                break;
            default:
                throw new IllegalArgumentException("Unknown neural link action " + action);
        }
    }
}
