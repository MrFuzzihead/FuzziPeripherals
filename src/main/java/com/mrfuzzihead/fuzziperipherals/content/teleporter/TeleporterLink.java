package com.mrfuzzihead.fuzziperipherals.content.teleporter;

import net.minecraft.nbt.NBTTagCompound;

/** One named destination stored by a teleporter anchor. */
public final class TeleporterLink {

    private int dimension;
    private int x;
    private int y;
    private int z;
    private String name;

    TeleporterLink(int dimension, int x, int y, int z, String name) {
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.name = name == null || name.trim()
            .isEmpty() ? defaultName() : name.trim();
    }

    public int getDimension() {
        return dimension;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public String getName() {
        return name;
    }

    void setName(String name) {
        if (name != null && !name.trim()
            .isEmpty()) {
            this.name = name.trim();
        }
    }

    boolean matches(int dimension, int x, int y, int z) {
        return this.dimension == dimension && this.x == x && this.y == y && this.z == z;
    }

    NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("dim", dimension);
        tag.setInteger("x", x);
        tag.setInteger("y", y);
        tag.setInteger("z", z);
        tag.setString("name", name);
        return tag;
    }

    static TeleporterLink readFromNBT(NBTTagCompound tag) {
        if (!tag.hasKey("dim") || !tag.hasKey("x") || !tag.hasKey("y") || !tag.hasKey("z")) {
            return null;
        }
        return new TeleporterLink(
            tag.getInteger("dim"),
            tag.getInteger("x"),
            tag.getInteger("y"),
            tag.getInteger("z"),
            tag.hasKey("name") ? tag.getString("name") : null);
    }

    private String defaultName() {
        return dimension + ":" + x + "," + y + "," + z;
    }
}
