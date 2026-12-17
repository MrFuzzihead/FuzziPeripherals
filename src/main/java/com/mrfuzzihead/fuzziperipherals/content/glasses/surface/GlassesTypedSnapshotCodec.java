package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;

/** Versioned typed-object snapshot codec for W1. */
public final class GlassesTypedSnapshotCodec {

    public static final int MAGIC = 0x474C5432; // GLT2
    public static final int VERSION_2 = 2;
    public static final int VERSION_3 = 3;
    public static final int VERSION_4 = 4;
    public static final int VERSION = VERSION_4;
    private static final int MAX_ITEM_ID_BYTES = 256;

    private GlassesTypedSnapshotCodec() {}

    public static void encode(GlassesSurface surface, int revision, ByteBuf out) {
        List<GlassesObjectEntry> objects = surface.snapshotObjects();
        List<GlassesWorldEntry> worldObjects = surface.snapshotWorldEntries();
        boolean hasWidgets = false;
        for (GlassesObjectEntry object : objects) {
            if (object.type == GlassesObjectEntry.BUTTON || object.type == GlassesObjectEntry.TEXT_FIELD) {
                hasWidgets = true;
                break;
            }
        }
        boolean hasWorld = !worldObjects.isEmpty();
        int version = hasWorld ? VERSION_4 : (hasWidgets ? VERSION_3 : VERSION_2);
        out.writeInt(MAGIC);
        out.writeShort(version);
        out.writeLong(surface.getTerminalId());
        out.writeByte(
            surface.getType()
                .ordinal());
        out.writeInt(revision);
        out.writeInt(surface.getRelativeWidth());
        out.writeInt(surface.getRelativeHeight());
        out.writeInt(objects.size());
        for (GlassesObjectEntry object : objects) {
            out.writeByte(object.type);
            out.writeInt(object.id);
            out.writeFloat(object.z);
            out.writeBoolean(object.visible);
            out.writeInt(object.color);
            out.writeFloat(object.opacity);
            out.writeByte(object.anchorX);
            out.writeByte(object.anchorY);
            out.writeInt(object.parentId);
            if (object.type == GlassesObjectEntry.TEXT) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                writeString(out, object.text == null ? "" : object.text);
            } else if (object.type == GlassesObjectEntry.BOX) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
            } else if (object.type == GlassesObjectEntry.LINE) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.x2);
                out.writeFloat(object.y2);
            } else if (object.type == GlassesObjectEntry.ITEM_ICON) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                writeString(out, object.itemId == null ? "" : object.itemId);
                out.writeInt(object.damage);
            } else if (object.type == GlassesObjectEntry.GRADIENT_BOX) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
                out.writeInt(object.color2);
                out.writeFloat(object.opacity2);
                out.writeInt(object.gradient);
            } else if (isShape(object.type)) {
                out.writeInt(object.points == null ? 0 : object.points.length);
                if (object.points != null) {
                    for (float point : object.points) {
                        out.writeFloat(point);
                    }
                }
                if (isGradientShape(object.type)) {
                    out.writeInt(object.color2);
                    out.writeFloat(object.opacity2);
                    out.writeInt(object.gradient);
                }
            } else if (object.type == GlassesObjectEntry.FLUID_ICON) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
                writeString(out, object.fluidId == null ? "" : object.fluidId);
            } else if (object.type == GlassesObjectEntry.TEXTURE) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
                writeString(out, object.textureId == null ? "" : object.textureId);
            } else if (object.type == GlassesObjectEntry.GROUP) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
                out.writeBoolean(object.clip);
            } else if (object.type == GlassesObjectEntry.BUTTON) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
                out.writeBoolean(object.disabled);
                writeString(out, object.text == null ? "" : object.text);
            } else if (object.type == GlassesObjectEntry.TEXT_FIELD) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
                out.writeBoolean(object.disabled);
                out.writeInt(object.maxLength);
                writeString(out, object.text == null ? "" : object.text);
            } else {
                throw new IllegalArgumentException("unknown glasses object type " + object.type);
            }
            out.writeFloat(object.rotation);
            out.writeBoolean(object.clickable);
        }
        if (hasWorld) {
            out.writeInt(worldObjects.size());
            for (GlassesWorldEntry object : worldObjects) {
                encodeWorldEntry(out, object);
            }
        }
    }

    private static void encodeWorldEntry(ByteBuf out, GlassesWorldEntry object) {
        out.writeByte(object.type);
        out.writeInt(object.id);
        out.writeInt(object.parentId);
        out.writeFloat(object.order);
        out.writeBoolean(object.visible);
        out.writeInt(object.color);
        out.writeInt(object.color2);
        out.writeFloat(object.opacity);
        out.writeBoolean(object.depthTested);
        out.writeInt(object.interpolationTicks);
        out.writeByte(object.dimension);
        out.writeByte(object.anchorX);
        out.writeByte(object.anchorY);
        out.writeByte(object.anchorZ);
        out.writeDouble(object.x);
        out.writeDouble(object.y);
        out.writeDouble(object.z);
        out.writeFloat(object.yaw);
        out.writeFloat(object.pitch);
        out.writeFloat(object.roll);
        out.writeFloat(object.scale);
        if (object.type == GlassesWorldEntry.WORLD_BOX) {
            out.writeFloat(object.width);
            out.writeFloat(object.height);
            out.writeFloat(object.depth);
        } else if (object.type == GlassesWorldEntry.WORLD_LINE) {
            out.writeDouble(object.x2);
            out.writeDouble(object.y2);
            out.writeDouble(object.z2);
            out.writeFloat(object.thickness);
        } else if (object.type == GlassesWorldEntry.WORLD_FRAME) {
            out.writeFloat(object.width);
            out.writeFloat(object.height);
            writeString(out, object.textureId == null ? "" : object.textureId);
            writeString(out, object.text == null ? "" : object.text);
            out.writeByte(object.billboardMode);
        } else if (object.type != GlassesWorldEntry.WORLD_ROOT && object.type != GlassesWorldEntry.WORLD_ANCHOR
            && object.type != GlassesWorldEntry.WORLD_GROUP) {
                throw new IllegalArgumentException("unknown world object type " + object.type);
            }
    }

    public static GlassesTypedSnapshot decode(ByteBuf in) {
        if (in.readableBytes() < 4) {
            throw new IllegalArgumentException("typed snapshot is too short");
        }
        if (in.readInt() != MAGIC) {
            throw new IllegalArgumentException("bad typed snapshot magic");
        }
        if (in.readableBytes() < 2) {
            throw new IllegalArgumentException("typed snapshot has no version");
        }
        int version = in.readUnsignedShort();
        if (version != VERSION_2 && version != VERSION_3 && version != VERSION_4) {
            throw new IllegalArgumentException("unsupported typed snapshot version " + version);
        }
        if (in.readableBytes() < 25) {
            throw new IllegalArgumentException("truncated typed snapshot header");
        }
        long terminalId = in.readLong();
        int typeOrdinal = in.readUnsignedByte();
        GlassesSurfaceType type = typeOrdinal == GlassesSurfaceType.PRIVATE.ordinal() ? GlassesSurfaceType.PRIVATE
            : GlassesSurfaceType.GLOBAL;
        int revision = in.readInt();
        int relativeWidth = in.readInt();
        int relativeHeight = in.readInt();
        if (relativeWidth < 0 || relativeHeight < 0
            || relativeWidth > Config.glassesMaxRelativeDimension
            || relativeHeight > Config.glassesMaxRelativeDimension) {
            throw new IllegalArgumentException("bad relative canvas dimensions");
        }
        if ((relativeWidth == 0) != (relativeHeight == 0)) {
            throw new IllegalArgumentException("relative canvas must set both dimensions or neither");
        }
        int count = in.readInt();
        if (count < 0 || count > Config.glassesMaxObjects) {
            throw new IllegalArgumentException("bad typed object count " + count);
        }
        List<GlassesObjectEntry> objects = new ArrayList<>(count);
        Set<Integer> seenIds = new HashSet<>();
        Set<Integer> previousGroups = new HashSet<>();
        Map<Integer, Integer> groupDepths = new HashMap<>();
        Map<Integer, Integer> childCounts = new HashMap<>();
        Map<Integer, Integer> groupParents = new HashMap<>();
        Set<Integer> rotatedGroups = new HashSet<>();
        int groups = 0;
        int lines = 0;
        int itemIcons = 0;
        int fluidIcons = 0;
        int textures = 0;
        int widgets = 0;
        for (int i = 0; i < count; i++) {
            if (in.readableBytes() < 24) {
                throw new IllegalArgumentException("truncated typed object");
            }
            int objectType = in.readUnsignedByte();
            int id = in.readInt();
            float z = in.readFloat();
            boolean visible = in.readBoolean();
            int color = in.readInt();
            float opacity = in.readFloat();
            int anchorX = in.readUnsignedByte();
            int anchorY = in.readUnsignedByte();
            int parentId = in.readInt();
            if (parentId < 0 || parentId > Config.glassesMaxId) {
                throw new IllegalArgumentException("bad typed parent id " + parentId);
            }
            if (anchorX > 2 || anchorY > 2) {
                throw new IllegalArgumentException("bad typed anchor");
            }
            float x = 0;
            float y = 0;
            float width = 0;
            float height = 0;
            float x2 = 0;
            float y2 = 0;
            String text = null;
            String itemId = null;
            int damage = 0;
            int color2 = color;
            float opacity2 = opacity;
            int gradient = 0;
            float[] points = null;
            String fluidId = null;
            String textureId = null;
            boolean clip = false;
            boolean disabled = false;
            int maxLength = 0;
            if (objectType == GlassesObjectEntry.TEXT) {
                require(in, 8);
                x = in.readFloat();
                y = in.readFloat();
                text = readString(in, Config.glassesMaxTextLength);
            } else if (objectType == GlassesObjectEntry.BOX) {
                require(in, 16);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
            } else if (objectType == GlassesObjectEntry.LINE) {
                require(in, 16);
                x = in.readFloat();
                y = in.readFloat();
                x2 = in.readFloat();
                y2 = in.readFloat();
                if (++lines > Config.glassesMaxLines) {
                    throw new IllegalArgumentException("typed line cap exceeded");
                }
            } else if (objectType == GlassesObjectEntry.ITEM_ICON) {
                require(in, 8);
                x = in.readFloat();
                y = in.readFloat();
                itemId = readString(in, MAX_ITEM_ID_BYTES);
                require(in, 4);
                damage = in.readInt();
                if (++itemIcons > Config.glassesMaxItemIcons) {
                    throw new IllegalArgumentException("typed item-icon cap exceeded");
                }
            } else if (objectType == GlassesObjectEntry.GRADIENT_BOX) {
                require(in, 24);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
                color2 = in.readInt();
                opacity2 = in.readFloat();
                gradient = in.readInt();
            } else if (isShape(objectType)) {
                require(in, 4);
                int pointCount = in.readInt();
                if (pointCount < 4 || pointCount % 2 != 0 || pointCount / 2 > Config.glassesMaxPolygonPoints) {
                    throw new IllegalArgumentException("bad typed shape point count");
                }
                require(in, pointCount * 4);
                points = new float[pointCount];
                for (int p = 0; p < pointCount; p++) {
                    points[p] = in.readFloat();
                }
                if (isGradientShape(objectType)) {
                    require(in, 12);
                    color2 = in.readInt();
                    opacity2 = in.readFloat();
                    gradient = in.readInt();
                }
                if (objectType == GlassesObjectEntry.LINE_STRIP
                    || objectType == GlassesObjectEntry.GRADIENT_LINE_STRIP) {
                    lines += pointCount / 2;
                    if (lines > Config.glassesMaxLines) {
                        throw new IllegalArgumentException("typed line cap exceeded");
                    }
                }
            } else if (objectType == GlassesObjectEntry.GROUP) {
                require(in, 17);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
                clip = in.readBoolean();
                if (width < 0.0F || height < 0.0F) {
                    throw new IllegalArgumentException("negative typed group bounds");
                }
            } else if (objectType == GlassesObjectEntry.FLUID_ICON) {
                require(in, 16);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
                fluidId = readString(in, MAX_ITEM_ID_BYTES);
                if (++fluidIcons > Config.glassesMaxFluidIcons) {
                    throw new IllegalArgumentException("typed fluid-icon cap exceeded");
                }
            } else if (objectType == GlassesObjectEntry.TEXTURE) {
                require(in, 16);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
                textureId = readString(in, Config.glassesMaxTexturePathLength);
                try {
                    textureId = TextureObject.validateTextureId(textureId);
                } catch (dan200.computercraft.api.lua.LuaException e) {
                    throw new IllegalArgumentException("invalid typed texture id", e);
                }
                if (width < 0.0F || height < 0.0F
                    || width > Config.glassesMaxTextureSize
                    || height > Config.glassesMaxTextureSize) {
                    throw new IllegalArgumentException("invalid typed texture size");
                }
                if (++textures > Config.glassesMaxTextureObjects) {
                    throw new IllegalArgumentException("typed texture cap exceeded");
                }
            } else if (objectType == GlassesObjectEntry.BUTTON) {
                if (version < VERSION_3) {
                    throw new IllegalArgumentException("widget objects require typed snapshot version 3");
                }
                require(in, 21);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
                disabled = readStrictBoolean(in);
                text = readWidgetString(in, Config.glassesMaxWidgetLabelLength, "Button label");
                if (width < 0.0F || height < 0.0F) {
                    throw new IllegalArgumentException("negative typed button size");
                }
                if (++widgets > Config.glassesMaxWidgets) {
                    throw new IllegalArgumentException("typed widget cap exceeded");
                }
            } else if (objectType == GlassesObjectEntry.TEXT_FIELD) {
                if (version < VERSION_3) {
                    throw new IllegalArgumentException("widget objects require typed snapshot version 3");
                }
                require(in, 25);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
                disabled = readStrictBoolean(in);
                maxLength = in.readInt();
                if (maxLength < 1 || maxLength > Math.max(1, Config.glassesMaxWidgetTextLength)) {
                    throw new IllegalArgumentException("invalid typed text field maxLength");
                }
                text = readWidgetString(in, maxLength, "Text field text");
                if (width < 0.0F || height < 0.0F) {
                    throw new IllegalArgumentException("negative typed text field size");
                }
                if (++widgets > Config.glassesMaxWidgets) {
                    throw new IllegalArgumentException("typed widget cap exceeded");
                }
            } else {
                throw new IllegalArgumentException("unknown typed object " + objectType);
            }
            if (!finite(z) || !finite(opacity)
                || !finite(x)
                || !finite(y)
                || !finite(width)
                || !finite(height)
                || !finite(x2)
                || !finite(y2)
                || !finite(opacity2)) {
                throw new IllegalArgumentException("non-finite typed object field");
            }
            if (points != null) {
                for (float point : points) {
                    if (!finite(point) || Math.abs(point) > Config.glassesMaxComposedCoordinate) {
                        throw new IllegalArgumentException("invalid typed shape point");
                    }
                }
            }
            if (Math.abs(x) > Config.glassesMaxComposedCoordinate || Math.abs(y) > Config.glassesMaxComposedCoordinate
                || Math.abs(width) > Config.glassesMaxComposedCoordinate
                || Math.abs(height) > Config.glassesMaxComposedCoordinate
                || Math.abs(x2) > Config.glassesMaxComposedCoordinate
                || Math.abs(y2) > Config.glassesMaxComposedCoordinate) {
                throw new IllegalArgumentException("typed coordinate out of range");
            }
            require(in, 5);
            float rotation = in.readFloat();
            if (!finite(rotation)) {
                throw new IllegalArgumentException("non-finite typed rotation");
            }
            boolean clickable = in.readBoolean();
            if (id <= 0 || id > Config.glassesMaxId || !seenIds.add(id)) {
                throw new IllegalArgumentException("invalid or duplicate typed object id " + id);
            }
            if (parentId != 0) {
                if (!previousGroups.contains(parentId)) {
                    throw new IllegalArgumentException("typed parent does not precede its child");
                }
                int children = childCounts.getOrDefault(parentId, 0) + 1;
                if (children > Config.glassesMaxChildrenPerGroup) {
                    throw new IllegalArgumentException("typed group child cap exceeded");
                }
                childCounts.put(parentId, children);
            }
            if (objectType == GlassesObjectEntry.GROUP) {
                if (++groups > Config.glassesMaxGroups) {
                    throw new IllegalArgumentException("typed group cap exceeded");
                }
                int depth = parentId == 0 ? 1 : groupDepths.get(parentId) + 1;
                if (depth > Config.glassesMaxGroupDepth) {
                    throw new IllegalArgumentException("typed group depth cap exceeded");
                }
                boolean rotated = rotation % 360.0F != 0.0F;
                if (clip) {
                    if (rotated) {
                        throw new IllegalArgumentException("typed clipped frame cannot rotate");
                    }
                    if (hasRotatedAncestor(parentId, groupParents, rotatedGroups)) {
                        throw new IllegalArgumentException(
                            "typed clipped frame cannot be nested under a rotated group");
                    }
                }
                if (rotated) {
                    rotatedGroups.add(id);
                }
                groupDepths.put(id, depth);
                groupParents.put(id, parentId);
                previousGroups.add(id);
            }
            objects.add(
                new GlassesObjectEntry(
                    objectType,
                    id,
                    z,
                    visible,
                    color,
                    opacity,
                    anchorX,
                    anchorY,
                    x,
                    y,
                    width,
                    height,
                    x2,
                    y2,
                    text,
                    itemId,
                    damage,
                    rotation,
                    clickable,
                    color2,
                    opacity2,
                    gradient,
                    points,
                    fluidId,
                    textureId,
                    parentId,
                    clip,
                    disabled,
                    maxLength));
        }
        List<GlassesWorldEntry> worldObjects = new ArrayList<>();
        if (version == VERSION_4) {
            require(in, 4);
            int worldCount = in.readInt();
            if (worldCount < 0 || worldCount > Config.glassesMaxWorldObjects) {
                throw new IllegalArgumentException("bad world object count " + worldCount);
            }
            if (objects.size() + worldCount > Config.glassesMaxObjects) {
                throw new IllegalArgumentException("typed object count exceeds surface cap");
            }
            Set<Integer> worldContainers = new HashSet<>();
            Map<Integer, Integer> worldDepths = new HashMap<>();
            Map<Integer, Integer> worldChildCounts = new HashMap<>();
            for (int i = 0; i < worldCount; i++) {
                worldObjects.add(decodeWorldEntry(in, seenIds, worldContainers, worldDepths, worldChildCounts));
            }
        }
        if (in.isReadable()) {
            throw new IllegalArgumentException("trailing typed snapshot bytes");
        }
        return new GlassesTypedSnapshot(
            terminalId,
            type,
            revision,
            relativeWidth,
            relativeHeight,
            objects,
            worldObjects);
    }

    private static GlassesWorldEntry decodeWorldEntry(ByteBuf in, Set<Integer> seenIds, Set<Integer> worldContainers,
        Map<Integer, Integer> worldDepths, Map<Integer, Integer> worldChildCounts) {
        require(in, 75);
        int objectType = in.readUnsignedByte();
        int id = in.readInt();
        int parentId = in.readInt();
        float order = in.readFloat();
        boolean visible = readStrictBoolean(in);
        int color = in.readInt();
        int color2 = in.readInt();
        float opacity = in.readFloat();
        boolean depthTested = readStrictBoolean(in);
        int interpolationTicks = in.readInt();
        int dimension = in.readByte();
        int anchorX = in.readUnsignedByte();
        int anchorY = in.readUnsignedByte();
        int anchorZ = in.readUnsignedByte();
        double x = in.readDouble();
        double y = in.readDouble();
        double z = in.readDouble();
        float yaw = in.readFloat();
        float pitch = in.readFloat();
        float roll = in.readFloat();
        float scale = in.readFloat();
        double x2 = 0.0D;
        double y2 = 0.0D;
        double z2 = 0.0D;
        float width = 0.0F;
        float height = 0.0F;
        float depth = 0.0F;
        float thickness = 0.0F;
        String textureId = null;
        String text = null;
        int billboardMode = 0;
        if (objectType == GlassesWorldEntry.WORLD_ROOT || objectType == GlassesWorldEntry.WORLD_ANCHOR
            || objectType == GlassesWorldEntry.WORLD_GROUP) {
            // Common fields are the entire body.
        } else if (objectType == GlassesWorldEntry.WORLD_BOX) {
            require(in, 12);
            width = in.readFloat();
            height = in.readFloat();
            depth = in.readFloat();
            if (!finite(width) || !finite(height)
                || !finite(depth)
                || width < 0.0F
                || height < 0.0F
                || depth < 0.0F
                || width > Config.glassesMaxWorldExtent
                || height > Config.glassesMaxWorldExtent
                || depth > Config.glassesMaxWorldExtent) {
                throw new IllegalArgumentException("invalid typed world box size");
            }
        } else if (objectType == GlassesWorldEntry.WORLD_LINE) {
            require(in, 28);
            x2 = in.readDouble();
            y2 = in.readDouble();
            z2 = in.readDouble();
            thickness = in.readFloat();
            if (!finite(x2) || !finite(y2)
                || !finite(z2)
                || Math.abs(x2) > Config.glassesMaxWorldExtent
                || Math.abs(y2) > Config.glassesMaxWorldExtent
                || Math.abs(z2) > Config.glassesMaxWorldExtent) {
                throw new IllegalArgumentException("invalid typed world line endpoint");
            }
            if (!finite(thickness) || thickness <= 0.0F || thickness > Config.glassesMaxWorldExtent) {
                throw new IllegalArgumentException("invalid typed world line thickness");
            }
        } else if (objectType == GlassesWorldEntry.WORLD_FRAME) {
            require(in, 8);
            width = in.readFloat();
            height = in.readFloat();
            if (!finite(width) || !finite(height)
                || width < 0.0F
                || height < 0.0F
                || width > Config.glassesMaxWorldFrameSize
                || height > Config.glassesMaxWorldFrameSize) {
                throw new IllegalArgumentException("invalid typed world frame size");
            }
            textureId = readString(in, Config.glassesMaxTexturePathLength);
            if (!textureId.isEmpty()) {
                try {
                    textureId = TextureObject.validateTextureId(textureId);
                } catch (dan200.computercraft.api.lua.LuaException e) {
                    throw new IllegalArgumentException("invalid typed world frame texture id", e);
                }
            } else {
                textureId = null;
            }
            text = readString(in, Config.glassesMaxTextLength);
            require(in, 1);
            billboardMode = in.readUnsignedByte();
            if (billboardMode != 0 && billboardMode != 1) {
                throw new IllegalArgumentException("invalid typed world frame billboard mode");
            }
        } else {
            throw new IllegalArgumentException("unknown typed world object " + objectType);
        }
        if (!finite(order) || !finite(yaw) || !finite(pitch) || !finite(roll) || !finite(scale)) {
            throw new IllegalArgumentException("non-finite typed world field");
        }
        if (scale <= 0.0F || scale > Config.glassesMaxWorldExtent) {
            throw new IllegalArgumentException("invalid typed world scale");
        }
        if (color < 0 || color > 0xFFFFFF || color2 < 0 || color2 > 0xFFFFFF) {
            throw new IllegalArgumentException("invalid typed world colour");
        }
        if (!finite(opacity) || opacity < 0.0F || opacity > 1.0F) {
            throw new IllegalArgumentException("invalid typed world opacity");
        }
        if (anchorX > 2 || anchorY > 2 || anchorZ > 2) {
            throw new IllegalArgumentException("invalid typed world anchor");
        }
        if (dimension < -128 || dimension > 127 || (objectType != GlassesWorldEntry.WORLD_ANCHOR && dimension != 0)) {
            throw new IllegalArgumentException("invalid typed world dimension");
        }
        if (interpolationTicks < 0 || interpolationTicks > Math.max(0, Config.glassesMaxWorldInterpolationTicks)) {
            throw new IllegalArgumentException("invalid typed world interpolation ticks");
        }
        if (objectType == GlassesWorldEntry.WORLD_ANCHOR) {
            if (!finite(x) || !finite(y) || !finite(z)) {
                throw new IllegalArgumentException("non-finite typed world anchor position");
            }
        } else if (!finite(x) || !finite(y)
            || !finite(z)
            || Math.abs(x) > Config.glassesMaxWorldExtent
            || Math.abs(y) > Config.glassesMaxWorldExtent
            || Math.abs(z) > Config.glassesMaxWorldExtent) {
                throw new IllegalArgumentException("invalid typed world local position");
            }
        if (id <= 0 || id > Config.glassesMaxId || !seenIds.add(id)) {
            throw new IllegalArgumentException("invalid or duplicate typed world object id " + id);
        }
        if (parentId < 0 || parentId > Config.glassesMaxId) {
            throw new IllegalArgumentException("bad typed world parent id " + parentId);
        }
        int depthLevel;
        if (objectType == GlassesWorldEntry.WORLD_ROOT || objectType == GlassesWorldEntry.WORLD_ANCHOR) {
            if (parentId != 0) {
                throw new IllegalArgumentException("typed world root or anchor must not have a parent");
            }
            depthLevel = 1;
        } else {
            if (parentId == 0 || !worldContainers.contains(parentId)) {
                throw new IllegalArgumentException("typed world parent is not an earlier world container");
            }
            int children = worldChildCounts.getOrDefault(parentId, 0) + 1;
            if (children > Config.glassesMaxChildrenPerGroup) {
                throw new IllegalArgumentException("typed world parent child cap exceeded");
            }
            worldChildCounts.put(parentId, children);
            depthLevel = worldDepths.get(parentId) + 1;
        }
        if (depthLevel > Config.glassesMaxWorldDepth) {
            throw new IllegalArgumentException("typed world depth cap exceeded");
        }
        worldDepths.put(id, depthLevel);
        if (objectType == GlassesWorldEntry.WORLD_ROOT || objectType == GlassesWorldEntry.WORLD_ANCHOR
            || objectType == GlassesWorldEntry.WORLD_GROUP) {
            worldContainers.add(id);
        }
        return new GlassesWorldEntry(
            objectType,
            id,
            parentId,
            order,
            visible,
            color,
            color2,
            opacity,
            depthTested,
            interpolationTicks,
            dimension,
            anchorX,
            anchorY,
            anchorZ,
            x,
            y,
            z,
            x2,
            y2,
            z2,
            yaw,
            pitch,
            roll,
            scale,
            width,
            height,
            depth,
            thickness,
            textureId,
            text,
            billboardMode);
    }

    private static boolean isShape(int type) {
        return type >= GlassesObjectEntry.TRIANGLE && type <= GlassesObjectEntry.GRADIENT_LINE_STRIP;
    }

    private static boolean hasRotatedAncestor(int parentId, Map<Integer, Integer> groupParents,
        Set<Integer> rotatedGroups) {
        int current = parentId;
        while (current != 0) {
            if (rotatedGroups.contains(current)) {
                return true;
            }
            Integer next = groupParents.get(current);
            if (next == null) {
                return false;
            }
            current = next;
        }
        return false;
    }

    private static boolean isGradientShape(int type) {
        return type == GlassesObjectEntry.GRADIENT_TRIANGLE || type == GlassesObjectEntry.GRADIENT_QUAD
            || type == GlassesObjectEntry.GRADIENT_POLYGON
            || type == GlassesObjectEntry.GRADIENT_LINE_STRIP;
    }

    private static boolean finite(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }

    private static boolean finite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    private static void require(ByteBuf in, int bytes) {
        if (in.readableBytes() < bytes) {
            throw new IllegalArgumentException("truncated typed snapshot body");
        }
    }

    private static void writeString(ByteBuf out, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.writeBytes(bytes);
    }

    private static String readString(ByteBuf in, int maxChars) {
        require(in, 4);
        int length = in.readInt();
        if (length < 0 || length > maxChars * 4 + 16) {
            throw new IllegalArgumentException("bad typed string length " + length);
        }
        require(in, length);
        byte[] bytes = new byte[length];
        in.readBytes(bytes);
        String value = decodeUtf8(bytes);
        if (value.length() > maxChars) {
            throw new IllegalArgumentException("typed string is too long");
        }
        return value;
    }

    private static boolean readStrictBoolean(ByteBuf in) {
        require(in, 1);
        int value = in.readUnsignedByte();
        if (value != 0 && value != 1) {
            throw new IllegalArgumentException("bad typed boolean " + value);
        }
        return value == 1;
    }

    private static String readWidgetString(ByteBuf in, int maxCodePoints, String fieldName) {
        require(in, 4);
        int length = in.readInt();
        int maxBytes = Math.max(1, Config.glassesMaxWidgetInputBytes);
        if (length < 0 || length > maxBytes || length > maxCodePoints * 4) {
            throw new IllegalArgumentException("bad typed widget string length " + length);
        }
        require(in, length);
        byte[] bytes = new byte[length];
        in.readBytes(bytes);
        String value = decodeUtf8(bytes);
        int codePoints = 0;
        for (int i = 0; i < value.length();) {
            char high = value.charAt(i);
            int codePoint;
            if (Character.isHighSurrogate(high)) {
                if (i + 1 >= value.length() || !Character.isLowSurrogate(value.charAt(i + 1))) {
                    throw new IllegalArgumentException(fieldName + " contains an unpaired surrogate");
                }
                codePoint = Character.toCodePoint(high, value.charAt(i + 1));
                i += 2;
            } else if (Character.isLowSurrogate(high)) {
                throw new IllegalArgumentException(fieldName + " contains an unpaired surrogate");
            } else {
                codePoint = high;
                i++;
            }
            if (Character.isISOControl(codePoint) || Character.getType(codePoint) == Character.CONTROL) {
                throw new IllegalArgumentException(fieldName + " contains a control character");
            }
            if (++codePoints > maxCodePoints) {
                throw new IllegalArgumentException("typed widget string is too long");
            }
        }
        return value;
    }

    private static String decodeUtf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString();
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("malformed UTF-8 typed string", e);
        }
    }
}
