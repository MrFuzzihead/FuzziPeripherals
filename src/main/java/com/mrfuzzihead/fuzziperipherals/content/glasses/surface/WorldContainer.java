package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;

import dan200.computercraft.api.lua.LuaException;

/** Common base for world objects that may own children: roots, anchors and groups. */
public abstract class WorldContainer extends GlassesWorldObject {

    protected WorldContainer(GlassesSurface surface, int id, int parentId, int type, double x, double y, double z) {
        super(surface, id, parentId, type, x, y, z);
    }

    @ScriptCallable(name = "addGroup", description = "Add a child world group.", returnTypes = {})
    public WorldGroup addGroup(@Arg(name = "x") double x, @Arg(name = "y") double y, @Arg(name = "z") double z)
        throws LuaException {
        return surface.addWorldGroupInParent(getId(), x, y, z);
    }

    @ScriptCallable(name = "addGroupWithId", description = "Add or update a child world group by id.", returnTypes = {})
    public WorldGroup addGroupWithId(@Arg(name = "id") int id, @Arg(name = "x") double x, @Arg(name = "y") double y,
        @Arg(name = "z") double z) throws LuaException {
        return surface.upsertWorldGroupInParent(getId(), id, x, y, z);
    }

    @ScriptCallable(name = "addBox", description = "Add a world box.", returnTypes = {})
    public WorldBox addBox(@Arg(name = "x") double x, @Arg(name = "y") double y, @Arg(name = "z") double z,
        @Arg(name = "width") double width, @Arg(name = "height") double height, @Arg(name = "depth") double depth,
        @Optionals @Arg(name = "color") Integer color, @Optionals @Arg(name = "opacity") Double opacity)
        throws LuaException {
        return surface.addWorldBoxInParent(getId(), x, y, z, width, height, depth, color, opacity);
    }

    @ScriptCallable(name = "addBoxWithId", description = "Add or update a world box by id.", returnTypes = {})
    public WorldBox addBoxWithId(@Arg(name = "id") int id, @Arg(name = "x") double x, @Arg(name = "y") double y,
        @Arg(name = "z") double z, @Arg(name = "width") double width, @Arg(name = "height") double height,
        @Arg(name = "depth") double depth, @Optionals @Arg(name = "color") Integer color,
        @Optionals @Arg(name = "opacity") Double opacity) throws LuaException {
        return surface.upsertWorldBoxInParent(getId(), id, x, y, z, width, height, depth, color, opacity);
    }

    @ScriptCallable(name = "addLine", description = "Add a world line.", returnTypes = {})
    public WorldLine addLine(@Arg(name = "x1") double x1, @Arg(name = "y1") double y1, @Arg(name = "z1") double z1,
        @Arg(name = "x2") double x2, @Arg(name = "y2") double y2, @Arg(name = "z2") double z2,
        @Optionals @Arg(name = "color") Integer color, @Optionals @Arg(name = "thickness") Double thickness)
        throws LuaException {
        return surface.addWorldLineInParent(getId(), x1, y1, z1, x2, y2, z2, color, thickness);
    }

    @ScriptCallable(name = "addLineWithId", description = "Add or update a world line by id.", returnTypes = {})
    public WorldLine addLineWithId(@Arg(name = "id") int id, @Arg(name = "x1") double x1, @Arg(name = "y1") double y1,
        @Arg(name = "z1") double z1, @Arg(name = "x2") double x2, @Arg(name = "y2") double y2,
        @Arg(name = "z2") double z2, @Optionals @Arg(name = "color") Integer color,
        @Optionals @Arg(name = "thickness") Double thickness) throws LuaException {
        return surface.upsertWorldLineInParent(getId(), id, x1, y1, z1, x2, y2, z2, color, thickness);
    }

    @ScriptCallable(name = "addFrame", description = "Add a world frame.", returnTypes = {})
    public WorldFrame addFrame(@Arg(name = "x") double x, @Arg(name = "y") double y, @Arg(name = "z") double z,
        @Arg(name = "width") double widthPx, @Arg(name = "height") double heightPx,
        @Optionals @Arg(name = "scale") Double scale, @Optionals @Arg(name = "color") Integer color,
        @Optionals @Arg(name = "opacity") Double opacity) throws LuaException {
        return surface.addWorldFrameInParent(getId(), x, y, z, widthPx, heightPx, scale, color, opacity);
    }

    @ScriptCallable(name = "addFrameWithId", description = "Add or update a world frame by id.", returnTypes = {})
    public WorldFrame addFrameWithId(@Arg(name = "id") int id, @Arg(name = "x") double x, @Arg(name = "y") double y,
        @Arg(name = "z") double z, @Arg(name = "width") double widthPx, @Arg(name = "height") double heightPx,
        @Optionals @Arg(name = "scale") Double scale, @Optionals @Arg(name = "color") Integer color,
        @Optionals @Arg(name = "opacity") Double opacity) throws LuaException {
        return surface.upsertWorldFrameInParent(getId(), id, x, y, z, widthPx, heightPx, scale, color, opacity);
    }
}
