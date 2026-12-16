package baubles.api;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

/**
 * Compatibility view of the Baubles 2.1+ item contract. Some 1.7.10 mods bundle an older copy of this interface without
 * {@code onPlayerLoad}; placing this current form in our jar lets Baubles Expanded's login callback resolve the method
 * even when an older embedded API appears earlier on the pack classpath.
 */
public interface IBauble {

    BaubleType getBaubleType(ItemStack itemstack);

    void onWornTick(ItemStack itemstack, EntityLivingBase player);

    void onEquipped(ItemStack itemstack, EntityLivingBase player);

    void onUnequipped(ItemStack itemstack, EntityLivingBase player);

    boolean canEquip(ItemStack itemstack, EntityLivingBase player);

    boolean canUnequip(ItemStack itemstack, EntityLivingBase player);

    default void onPlayerLoad(ItemStack itemstack, EntityLivingBase player) {}
}
