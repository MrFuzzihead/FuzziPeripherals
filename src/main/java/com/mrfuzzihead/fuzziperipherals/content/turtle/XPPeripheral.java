package com.mrfuzzihead.fuzziperipherals.content.turtle;

import java.util.List;
import java.util.Random;

import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleSide;

/** XP storage, collection and enchanting on a turtle upgrade. */
public class XPPeripheral implements IPeripheral {

    private static final int MAX_LEVEL = 30;
    private static final double COLLECT_RANGE = 2.0D;
    private static final String[] METHODS = new String[] { "add", "getXP", "getLevels", "collect", "setAutoCollect",
        "enchant" };

    private final ITurtleAccess turtle;
    private final TurtleSide side;
    private final SeededRandom random = new SeededRandom();
    private int experience;
    private int experienceRemainder;
    private int experienceLevel;
    private boolean autoCollect;
    private int ticker;
    private boolean changed;

    public XPPeripheral(ITurtleAccess turtle, TurtleSide side) {
        this.turtle = turtle;
        this.side = side;
        NBTTagCompound tag = turtle.getUpgradeNBTData(side);
        experience = tag.getInteger("experience");
        experienceRemainder = tag.getInteger("experienceRemainder");
        experienceLevel = tag.getInteger("experienceLevel");
        autoCollect = tag.getBoolean("autoCollect");
        random.setSeed(tag.getLong("randomSeed") != 0L ? tag.getLong("randomSeed") : turtle.getWorld().rand.nextLong());
        ticker = random.nextInt(20);
    }

    public void update() {
        if (autoCollect && ++ticker >= 20) {
            ticker = 0;
            addExperience(collect());
            changed = true;
        }
        if (changed) {
            NBTTagCompound tag = turtle.getUpgradeNBTData(side);
            tag.setInteger("experience", experience);
            tag.setInteger("experienceRemainder", experienceRemainder);
            tag.setInteger("experienceLevel", experienceLevel);
            tag.setBoolean("autoCollect", autoCollect);
            tag.setLong("randomSeed", random.getSeed());
            turtle.updateUpgradeNBTData(side);
            changed = false;
        }
    }

    @Override
    public String getType() {
        return "xp";
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException {
        if (!Config.turtleXpEnabled) {
            throw new LuaException("XP turtle upgrade is disabled");
        }
        switch (method) {
            case 0:
                return new Object[] { addFromBottles(integer(args, 0, Integer.MAX_VALUE)) };
            case 1:
                return new Object[] { experience };
            case 2:
                return new Object[] { experienceLevel };
            case 3: {
                int collected = collect();
                addExperience(collected);
                changed = true;
                return new Object[] { collected };
            }
            case 4:
                autoCollect = args != null && args.length > 0 && args[0] instanceof Boolean ? (Boolean) args[0]
                    : !autoCollect;
                changed = true;
                return new Object[] { autoCollect };
            case 5:
                return new Object[] { enchant(integer(args, 0, 0)) };
            default:
                return new Object[0];
        }
    }

    private int addFromBottles(int requested) throws LuaException {
        IInventory inventory = turtle.getInventory();
        int slot = turtle.getSelectedSlot();
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack == null || !stack.isItemEqual(new ItemStack(Items.experience_bottle))) {
            return 0;
        }
        int amount = Math.min(requested, stack.stackSize);
        int gained = 0;
        for (int i = 0; i < amount; i++) {
            gained += 3 + random.nextInt(5) + random.nextInt(5);
        }
        addExperience(gained);
        stack.stackSize -= amount;
        inventory.setInventorySlotContents(slot, stack.stackSize <= 0 ? null : stack);
        changed = true;
        return gained;
    }

    private int collect() {
        World world = turtle.getWorld();
        Vec3 position = Vec3
            .createVectorHelper(turtle.getPosition().posX, turtle.getPosition().posY, turtle.getPosition().posZ);
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            position.xCoord - COLLECT_RANGE,
            position.yCoord - COLLECT_RANGE,
            position.zCoord - COLLECT_RANGE,
            position.xCoord + 1.0D + COLLECT_RANGE,
            position.yCoord + 1.0D + COLLECT_RANGE,
            position.zCoord + 1.0D + COLLECT_RANGE);
        int total = 0;
        for (EntityXPOrb orb : (List<EntityXPOrb>) world.getEntitiesWithinAABB(EntityXPOrb.class, area)) {
            total += orb.getXpValue();
            orb.setDead();
        }
        return total;
    }

    private boolean enchant(int levels) throws LuaException {
        if (levels < 1 || levels > MAX_LEVEL) {
            throw new LuaException("invalid level count " + levels + " (expected 1-" + MAX_LEVEL + ")");
        }
        IInventory inventory = turtle.getInventory();
        int slot = turtle.getSelectedSlot();
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack == null) {
            throw new LuaException("There is no item in the selected slot");
        }
        if (!stack.isItemEnchantable() || experienceLevel < levels) {
            return false;
        }
        List<EnchantmentData> enchantments = EnchantmentHelper.buildEnchantmentList(random, stack, levels);
        if (enchantments == null || enchantments.isEmpty()) {
            return false;
        }
        ItemStack enchanted = stack.copy();
        if (enchanted.isItemEqual(new ItemStack(Items.book))) {
            enchanted = new ItemStack(Items.enchanted_book, stack.stackSize);
            NBTTagCompound tag = stack.stackTagCompound == null ? new NBTTagCompound()
                : (NBTTagCompound) stack.stackTagCompound.copy();
            NBTTagList stored = new NBTTagList();
            for (EnchantmentData data : enchantments) {
                NBTTagCompound enchantment = new NBTTagCompound();
                enchantment.setShort("id", (short) data.enchantmentobj.effectId);
                enchantment.setShort("lvl", (short) data.enchantmentLevel);
                stored.appendTag(enchantment);
            }
            tag.setTag("StoredEnchantments", stored);
            enchanted.stackTagCompound = tag;
        } else {
            for (EnchantmentData data : enchantments) {
                enchanted.addEnchantment(data.enchantmentobj, data.enchantmentLevel);
            }
        }
        addLevels(-levels, true);
        inventory.setInventorySlotContents(slot, enchanted);
        changed = true;
        return true;
    }

    private void addExperience(int amount) {
        if (amount <= 0) {
            return;
        }
        int max = Integer.MAX_VALUE - experience;
        amount = Math.min(amount, max);
        experience += amount;
        experienceRemainder += amount;
        while (experienceRemainder < 0 || experienceRemainder >= levelXP(experienceLevel)) {
            addLevels(experienceRemainder < 0 ? -1 : 1, false);
            experienceRemainder -= levelXP(experienceLevel) * (experienceRemainder < 0 ? -1 : 1);
        }
    }

    private void addLevels(int levels, boolean updateExperience) {
        experienceLevel = Math.max(0, experienceLevel + levels);
        if (updateExperience) {
            experience = calculateLevelXP(experienceLevel) + experienceRemainder;
        }
    }

    private static int levelXP(int level) {
        return level >= 30 ? 62 + (level - 30) * 7 : level >= 15 ? 17 + (level - 15) * 3 : 17;
    }

    private static int calculateLevelXP(int level) {
        int total = 0;
        for (int current = 1; current <= level; current++) {
            total += levelXP(current);
        }
        return total;
    }

    private static int integer(Object[] args, int index, int fallback) throws LuaException {
        if (args == null || index >= args.length || !(args[index] instanceof Number)) {
            return fallback;
        }
        Number number = (Number) args[index];
        int value = number.intValue();
        if (number.doubleValue() != value) {
            throw new LuaException("Expected an integer");
        }
        return value;
    }

    @Override
    public void attach(IComputerAccess computer) {}

    @Override
    public void detach(IComputerAccess computer) {}

    @Override
    public boolean equals(IPeripheral other) {
        return this == other;
    }

    private static final class SeededRandom extends Random {

        private long seed;

        @Override
        public void setSeed(long seed) {
            super.setSeed(seed);
            this.seed = seed;
        }

        long getSeed() {
            return seed;
        }
    }
}
