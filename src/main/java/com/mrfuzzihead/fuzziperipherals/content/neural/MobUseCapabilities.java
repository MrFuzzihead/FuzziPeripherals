package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.Arrays;
import java.util.List;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * K5a internal mob item-use capability registry. Vanilla 1.7.10 item-use callbacks and item-use state are declared on
 * {@code EntityPlayer}, so mob hosts cannot reuse the player item-use pipeline. Instead, mob use is routed through
 * explicit item/host capability handlers that operate on an {@link EntityLiving} and mirror the duration semantics of
 * player use: a duration covering the handler completion point finishes synchronously, while a shorter duration
 * completes (or stops without effect) on a later server tick.
 */
final class MobUseCapabilities {

    interface Handler {

        boolean supports(EntityLiving host, ItemStack stack);

        int maxUseDuration(EntityLiving host, ItemStack stack);

        int completionDuration(EntityLiving host, ItemStack stack, int maxDuration);

        /**
         * Applies the bounded use effect for {@code elapsedTicks}. Returns true when an item effect occurred and false
         * when the duration was too short to complete (for example food released before its use duration).
         */
        boolean finish(EntityLiving host, ItemStack stack, int elapsedTicks);
    }

    private static final List<Handler> HANDLERS = Arrays.<Handler>asList(new FoodHandler(), new BowHandler());

    private MobUseCapabilities() {}

    static Handler handlerFor(EntityLiving host, ItemStack stack) {
        if (host == null || stack == null || stack.getItem() == null) {
            return null;
        }
        for (Handler handler : HANDLERS) {
            if (handler.supports(host, stack)) {
                return handler;
            }
        }
        return null;
    }

    static int balancedUseDuration(int preferred, int fallback) {
        return preferred > 0 ? preferred : fallback;
    }

    private static final class FoodHandler implements Handler {

        @Override
        public boolean supports(EntityLiving host, ItemStack stack) {
            return stack.getItem() instanceof ItemFood;
        }

        @Override
        public int maxUseDuration(EntityLiving host, ItemStack stack) {
            return balancedUseDuration(stack.getMaxItemUseDuration(), 32);
        }

        @Override
        public int completionDuration(EntityLiving host, ItemStack stack, int maxDuration) {
            return maxDuration;
        }

        @Override
        public boolean finish(EntityLiving host, ItemStack stack, int elapsedTicks) {
            int required = maxUseDuration(host, stack);
            if (elapsedTicks < required) {
                return false;
            }
            ItemFood food = (ItemFood) stack.getItem();
            int healAmount = Math.max(0, food.func_150905_g(stack));
            stack.stackSize--;
            host.setCurrentItemOrArmor(0, stack.stackSize <= 0 ? null : stack);
            if (healAmount > 0) {
                host.heal(healAmount);
            }
            World world = host.worldObj;
            if (world != null) {
                float pitch = 0.9F;
                try {
                    if (world.rand != null) {
                        pitch = world.rand.nextFloat() * 0.1F + 0.9F;
                    }
                } catch (RuntimeException ignored) {
                    pitch = 0.9F;
                }
                try {
                    world.playSoundAtEntity(host, "random.eat", 0.5F, pitch);
                } catch (RuntimeException ignored) {
                    // Eating sound is cosmetic; consumption/healing already happened.
                }
            }
            return true;
        }
    }

    private static final class BowHandler implements Handler {

        @Override
        public boolean supports(EntityLiving host, ItemStack stack) {
            return stack.getItem() instanceof ItemBow;
        }

        @Override
        public int maxUseDuration(EntityLiving host, ItemStack stack) {
            return balancedUseDuration(stack.getMaxItemUseDuration(), 72000);
        }

        @Override
        public int completionDuration(EntityLiving host, ItemStack stack, int maxDuration) {
            // Bows report a 72000-tick maximum but charge saturates after 20 ticks (ItemBow divides charge by 20).
            return Math.min(maxDuration, 20);
        }

        @Override
        public boolean finish(EntityLiving host, ItemStack stack, int elapsedTicks) {
            int charge = Math.min(Math.max(elapsedTicks, 0), 20);
            float power = charge / 20.0F;
            power = (power * power + power * 2.0F) / 3.0F;
            if (power < 0.1F) {
                return false;
            }
            if (power > 1.0F) {
                power = 1.0F;
            }
            World world = host.worldObj;
            if (world == null || world.isRemote) {
                return false;
            }
            double difficultyDamage = 0.0D;
            try {
                if (world.difficultySetting != null) {
                    difficultyDamage = world.difficultySetting.getDifficultyId() * 0.11D;
                }
            } catch (RuntimeException ignored) {
                difficultyDamage = 0.0D;
            }
            EntityArrow arrow = new EntityArrow(world, host, power * 2.0F);
            arrow.setDamage(power * 2.0D + difficultyDamage);
            if (host instanceof EntitySkeleton && ((EntitySkeleton) host).getSkeletonType() == 1) {
                arrow.setFire(100);
            }
            try {
                host.playSound("random.bow", 1.0F, 1.0F);
            } catch (RuntimeException ignored) {
                // Bow sound is cosmetic.
            }
            world.spawnEntityInWorld(arrow);
            if (stack.getMaxDamage() > 0) {
                stack.damageItem(1, host);
                if (stack.stackSize <= 0) {
                    host.setCurrentItemOrArmor(0, null);
                }
            }
            return true;
        }
    }
}
