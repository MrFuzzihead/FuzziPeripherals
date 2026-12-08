package com.mrfuzzihead.fuzziperipherals.content.buildcraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.Entity;

import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadataProvider;

import buildcraft.api.robots.DockingStation;
import buildcraft.api.robots.EntityRobotBase;
import buildcraft.robotics.EntityRobot;

/** Read-only BuildCraft robot metadata for sensor entity results. */
public final class BuildCraftRobotMetadata implements EntityMetadataProvider {

    @Override
    public void addDetails(Entity entity, Map<Object, Object> details) {
        if (!(entity instanceof EntityRobotBase)) {
            return;
        }
        EntityRobotBase robot = (EntityRobotBase) entity;
        Map<Object, Object> data = new LinkedHashMap<>();
        data.put("id", robot.getRobotId());
        data.put("energy", robot.getEnergy());
        data.put("moving", robot.isMoving());
        data.put("containsItems", robot.containsItems());
        data.put("hasFreeSlot", robot.hasFreeSlot());
        DockingStation station = robot.getDockingStation();
        if (station != null) {
            Map<Object, Object> docking = new LinkedHashMap<>();
            docking.put("x", station.x());
            docking.put("y", station.y());
            docking.put("z", station.z());
            docking.put(
                "side",
                station.side() == null ? ""
                    : station.side()
                        .name());
            data.put("station", docking);
        }
        if (robot.getBoard() != null) {
            data.put(
                "board",
                robot.getBoard()
                    .getNBTHandler()
                    .getClass()
                    .getSimpleName());
        }
        if (entity instanceof EntityRobot) {
            EntityRobot concrete = (EntityRobot) entity;
            data.put("itemInUse", concrete.itemInUse);
        }
        details.put("robot", data);
    }
}
