package com.mrfuzzihead.fuzziperipherals.core.meta.vanilla;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import org.junit.jupiter.api.Test;

class VanillaItemMetadataTest {

    private final VanillaItemMetadata provider = new VanillaItemMetadata();

    @Test
    void readsEnchantmentTags() {
        ItemStack sword = new ItemStack(new ItemSword(Item.ToolMaterial.IRON));
        net.minecraft.nbt.NBTTagList list = new net.minecraft.nbt.NBTTagList();
        net.minecraft.nbt.NBTTagCompound entry = new net.minecraft.nbt.NBTTagCompound();
        entry.setShort("id", (short) 0);
        entry.setShort("lvl", (short) 3);
        list.appendTag(entry);
        sword.setTagInfo("ench", list);
        Map<Object, Object> details = details(sword);
        assertNotNull(details.get("ench"));
        assertTrue(details.get("ench") instanceof List);
    }

    @Test
    void readsFluidContainers() {
        TestFluidContainer item = new TestFluidContainer();
        ItemStack stack = new ItemStack(item);
        Map<Object, Object> details = details(stack);
        Map<?, ?> container = (Map<?, ?>) details.get("fluid_container");
        assertNotNull(container);
        assertEquals(1000, container.get("capacity"));
        assertNull(container.get("contents"));
    }

    @Test
    void readsFingerprintAndToolData() {
        ItemStack tagged = new ItemStack(new ItemSword(Item.ToolMaterial.IRON));
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("marker", "value");
        tagged.setTagCompound(tag);
        Map<Object, Object> taggedDetails = details(tagged);
        assertNotNull(taggedDetails.get("nbt_hash"));

        ItemStack tool = new ItemStack(new TestTool());
        Map<Object, Object> toolDetails = details(tool);
        assertNotNull(toolDetails.get("tool_class"));
        assertNotNull(toolDetails.get("tool"));
        assertEquals("IRON", ((Map<?, ?>) toolDetails.get("tool")).get("material"));
    }

    @Test
    void readsArmorSwordAndPotionData() {
        Map<Object, Object> armor = details(new ItemStack(new ItemArmor(ItemArmor.ArmorMaterial.IRON, 2, 0)));
        assertEquals(ItemArmor.ArmorMaterial.IRON, ((Map<?, ?>) armor.get("armor")).get("material"));
        assertEquals("helmet", ((Map<?, ?>) armor.get("armor")).get("type"));

        Map<Object, Object> sword = details(new ItemStack(new ItemSword(Item.ToolMaterial.IRON)));
        assertEquals("IRON", ((Map<?, ?>) sword.get("sword")).get("material"));

        Map<Object, Object> potion = details(new ItemStack(new ItemPotion()));
        Map<?, ?> potionData = (Map<?, ?>) potion.get("potion");
        assertNotNull(potionData);
        assertTrue(potionData.containsKey("splash"));
        assertTrue(potionData.get("effects") instanceof List);
        assertNull(VanillaItemMetadata.potionInfo(-1));
    }

    private Map<Object, Object> details(ItemStack stack) {
        Map<Object, Object> details = new LinkedHashMap<>();
        provider.addDetails(stack, details);
        return details;
    }

    private static final class TestTool extends net.minecraft.item.ItemTool {

        TestTool() {
            super(2.0F, Item.ToolMaterial.IRON, Collections.<net.minecraft.block.Block>emptySet());
        }

        @Override
        public Set<String> getToolClasses(ItemStack stack) {
            return Collections.singleton("pickaxe");
        }

        @Override
        public int getHarvestLevel(ItemStack stack, String toolClass) {
            return 3;
        }
    }

    private static final class TestFluidContainer extends Item implements IFluidContainerItem {

        @Override
        public FluidStack getFluid(ItemStack container) {
            return null;
        }

        @Override
        public int getCapacity(ItemStack container) {
            return 1000;
        }

        @Override
        public int fill(ItemStack container, FluidStack resource, boolean doFill) {
            return 0;
        }

        @Override
        public FluidStack drain(ItemStack container, int maxDrain, boolean doDrain) {
            return null;
        }
    }
}
