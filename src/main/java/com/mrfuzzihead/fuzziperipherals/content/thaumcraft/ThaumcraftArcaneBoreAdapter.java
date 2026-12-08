package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.items.equipment.ItemElementalPickaxe;
import thaumcraft.common.tiles.TileArcaneBore;

/** Arcane bore tool, focus, radius and enchantment state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_bore")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftArcaneBoreAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileArcaneBore.class;
    }

    @Override
    public String getSourceId() {
        return "thaumcraf_bore";
    }

    @ScriptCallable(
        name = "hasPickaxe",
        description = "Whether the bore has a pickaxe.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasPickaxe(TileArcaneBore bore) {
        return bore.hasPickaxe;
    }

    @ScriptCallable(
        name = "hasFocus",
        description = "Whether the bore has an excavation focus.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasFocus(TileArcaneBore bore) {
        return bore.hasFocus;
    }

    @ScriptCallable(
        name = "isPickaxeBroken",
        description = "Whether the installed pickaxe is broken.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPickaxeBroken(TileArcaneBore bore) {
        ItemStack pick = pick(bore);
        return pick != null && pick.getItemDamage() + 1 >= pick.getMaxDamage();
    }

    @ScriptCallable(
        name = "isWorking",
        description = "Whether the bore is powered and has valid tools.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isWorking(TileArcaneBore bore) {
        ItemStack pick = pick(bore);
        return bore.gettingPower() && bore.hasFocus
            && bore.hasPickaxe
            && pick != null
            && pick.isItemStackDamageable()
            && !isPickaxeBroken(bore);
    }

    @ScriptCallable(name = "getRadius", description = "Digging radius.", returnTypes = { ReturnType.NUMBER })
    public int getRadius(TileArcaneBore bore) {
        return 1 + (bore.area + bore.maxRadius) * 2;
    }

    @ScriptCallable(name = "getSpeed", description = "Bore speed value.", returnTypes = { ReturnType.NUMBER })
    public int getSpeed(TileArcaneBore bore) {
        return bore.speed;
    }

    @ScriptCallable(
        name = "hasNativeClusters",
        description = "Whether the bore uses an elemental pickaxe.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasNativeClusters(TileArcaneBore bore) {
        ItemStack pick = pick(bore);
        return pick != null && pick.getItem() instanceof ItemElementalPickaxe;
    }

    @ScriptCallable(
        name = "getFortune",
        description = "Fortune level of the installed pickaxe.",
        returnTypes = { ReturnType.NUMBER })
    public int getFortune(TileArcaneBore bore) {
        ItemStack pick = pick(bore);
        return pick == null ? 0 : EnchantmentHelper.getEnchantmentLevel(Enchantment.fortune.effectId, pick);
    }

    @ScriptCallable(
        name = "hasSilkTouch",
        description = "Whether the installed pickaxe has Silk Touch.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasSilkTouch(TileArcaneBore bore) {
        ItemStack pick = pick(bore);
        return pick != null && EnchantmentHelper.getEnchantmentLevel(Enchantment.silkTouch.effectId, pick) > 0;
    }

    private static ItemStack pick(TileArcaneBore bore) {
        return bore instanceof IInventory ? ((IInventory) bore).getStackInSlot(1) : null;
    }
}
