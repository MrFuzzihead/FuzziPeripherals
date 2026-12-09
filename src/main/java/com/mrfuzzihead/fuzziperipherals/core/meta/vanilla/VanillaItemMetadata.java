package com.mrfuzzihead.fuzziperipherals.core.meta.vanilla;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.oredict.OreDictionary;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

/** OpenPeripheral-compatible metadata for vanilla items. */
public final class VanillaItemMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        if (stack == null || stack.getItem() == null) {
            return;
        }
        Item item = stack.getItem();
        safe(() -> addEnchantments(item, stack, details));
        safe(() -> addFluidContainer(item, stack, details));
        safe(() -> addBurnTime(stack, details));
        safe(() -> addOreDictionary(stack, details));
        safe(() -> addFingerprint(stack, details));
        safe(() -> addTool(item, stack, details));
        safe(() -> addArmor(item, stack, details));
        safe(() -> addSword(item, stack, details));
        safe(() -> addPotion(item, stack, details));
    }

    private static void safe(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException | LinkageError ignored) {
            // Optional metadata must not break an inventory method or another provider.
        }
    }

    static void addEnchantments(Item item, ItemStack stack, Map<Object, Object> details) {
        NBTTagList stored = null;
        if (item instanceof ItemEnchantedBook) {
            stored = ((ItemEnchantedBook) item).func_92110_g(stack);
        }
        if (stored != null) {
            details.put("enchanted_book", enchantments(stored));
        }
        NBTTagList enchantments = stack.getEnchantmentTagList();
        if (enchantments != null) {
            details.put("ench", enchantments(enchantments));
        }
    }

    static List<Map<Object, Object>> enchantments(NBTTagList list) {
        List<Map<Object, Object>> result = new ArrayList<>();
        if (list == null) {
            return result;
        }
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            int id = tag.getShort("id");
            if (id < 0 || id >= Enchantment.enchantmentsList.length) {
                continue;
            }
            Enchantment enchantment = Enchantment.enchantmentsList[id];
            if (enchantment == null) {
                continue;
            }
            int level = tag.getShort("lvl");
            Map<Object, Object> entry = new LinkedHashMap<>();
            entry.put("name", enchantment.getName());
            entry.put("level", level);
            entry.put("fullName", enchantment.getTranslatedName(level));
            result.add(entry);
        }
        return result;
    }

    static void addFluidContainer(Item item, ItemStack stack, Map<Object, Object> details) {
        if (!(item instanceof IFluidContainerItem)) {
            return;
        }
        IFluidContainerItem container = (IFluidContainerItem) item;
        FluidStack fluid = container.getFluid(stack);
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("contents", fluid);
        result.put("capacity", container.getCapacity(stack));
        details.put("fluid_container", result);
    }

    static void addBurnTime(ItemStack stack, Map<Object, Object> details) {
        int burnTime = TileEntityFurnace.getItemBurnTime(stack);
        if (burnTime > 0) {
            details.put("burn_time", burnTime);
        }
    }

    static void addOreDictionary(ItemStack stack, Map<Object, Object> details) {
        try {
            int[] oreIds = OreDictionary.getOreIDs(stack);
            if (oreIds == null || oreIds.length == 0) {
                return;
            }
            Map<Object, Object> result = new LinkedHashMap<>();
            for (int oreId : oreIds) {
                result.put(OreDictionary.getOreName(oreId), true);
            }
            details.put("ore_dict", result);
        } catch (RuntimeException | LinkageError ignored) {
            // The ore dictionary may not be bootstrapped in a headless JVM.
        }
    }

    static void addFingerprint(ItemStack stack, Map<Object, Object> details) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null) {
            details.put("nbt_hash", Integer.toHexString(tag.hashCode()));
        }
    }

    static void addTool(Item item, ItemStack stack, Map<Object, Object> details) {
        Set<String> tools = item.getToolClasses(stack);
        if (tools != null && !tools.isEmpty()) {
            Map<Object, Object> result = new LinkedHashMap<>();
            for (String tool : tools) {
                result.put(tool, item.getHarvestLevel(stack, tool));
            }
            details.put("tool_class", result);
        }
        if (item instanceof ItemTool) {
            Map<Object, Object> result = new LinkedHashMap<>();
            result.put("material", ((ItemTool) item).getToolMaterialName());
            details.put("tool", result);
        }
    }

    static void addArmor(Item item, ItemStack stack, Map<Object, Object> details) {
        if (!(item instanceof ItemArmor)) {
            return;
        }
        ItemArmor armor = (ItemArmor) item;
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("material", armor.getArmorMaterial());
        result.put("type", armorType(armor.armorType));
        int color = armor.getColor(stack);
        if (color >= 0) {
            result.put("color", color);
        }
        details.put("armor", result);
    }

    static String armorType(int type) {
        switch (type) {
            case 0:
                return "helmet";
            case 1:
                return "plate";
            case 2:
                return "legs";
            case 3:
                return "boots";
            default:
                return "unknown";
        }
    }

    static void addSword(Item item, ItemStack stack, Map<Object, Object> details) {
        if (!(item instanceof ItemSword)) {
            return;
        }
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("material", ((ItemSword) item).getToolMaterialName());
        details.put("sword", result);
    }

    static void addPotion(Item item, ItemStack stack, Map<Object, Object> details) {
        if (!(item instanceof ItemPotion)) {
            return;
        }
        ItemPotion potion = (ItemPotion) item;
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("splash", ItemPotion.isSplash(stack.getItemDamage()));
        List<Map<Object, Object>> effects = new ArrayList<>();
        List<PotionEffect> active = potion.getEffects(stack);
        if (active != null) {
            for (PotionEffect effect : active) {
                Map<Object, Object> entry = new LinkedHashMap<>();
                entry.put("duration", effect.getDuration() / 20);
                entry.put("amplifier", effect.getAmplifier());
                entry.put("effect", potionInfo(effect.getPotionID()));
                effects.add(entry);
            }
        }
        result.put("effects", effects);
        details.put("potion", result);
    }

    static Map<Object, Object> potionInfo(int potionId) {
        if (potionId < 0 || potionId >= Potion.potionTypes.length) {
            return null;
        }
        Potion potion = Potion.potionTypes[potionId];
        if (potion == null) {
            return null;
        }
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("name", potion.getName());
        result.put("instant", potion.isInstant());
        result.put("color", potion.getLiquidColor());
        return result;
    }
}
