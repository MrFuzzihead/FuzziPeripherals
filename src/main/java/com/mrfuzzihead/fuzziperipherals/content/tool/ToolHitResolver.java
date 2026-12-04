package com.mrfuzzihead.fuzziperipherals.content.tool;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import dan200.computercraft.shared.util.WorldUtil;

/** Resolves the block or entity a manipulator action would hit. */
public interface ToolHitResolver {

    ToolHitResolver DEFAULT = new ToolHitResolver() {

        @Override
        public MovingObjectPosition find(World world, double x, double y, double z, ForgeDirection facing,
            double range) {
            Vec3 origin = Vec3.createVectorHelper(x, y, z);
            Vec3 blockCenter = origin.addVector(facing.offsetX * 0.51, facing.offsetY * 0.51, facing.offsetZ * 0.51);
            Vec3 target = blockCenter.addVector(facing.offsetX * range, facing.offsetY * range, facing.offsetZ * range);

            MovingObjectPosition blockHit = world.rayTraceBlocks(origin, target, true);
            Vec3 direction = Vec3.createVectorHelper(
                target.xCoord - origin.xCoord,
                target.yCoord - origin.yCoord,
                target.zCoord - origin.zCoord);
            Entity entity = WorldUtil.rayTraceEntities(world, origin, direction, 1.0D);
            return entity != null ? new MovingObjectPosition(entity) : blockHit;
        }
    };

    MovingObjectPosition find(World world, double x, double y, double z, ForgeDirection facing, double range);
}
