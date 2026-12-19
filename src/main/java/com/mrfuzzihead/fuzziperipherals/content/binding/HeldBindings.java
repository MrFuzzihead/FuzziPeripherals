package com.mrfuzzihead.fuzziperipherals.content.binding;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Generic held-item binding dispatcher.
 *
 * <p>
 * Bindable items implement {@link BindableItem}; the dispatcher resolves main/offhand stacks through {@link HeldHands}
 * and tries block binding first, then held pairing while sneaking, then worn-source pairing for a held target. It does
 * not know what a computer, keyboard or neural interface is.
 * </p>
 */
public final class HeldBindings {

    private static final Set<Item> REGISTERED = Collections.newSetFromMap(new IdentityHashMap<Item, Boolean>());
    private static final Map<Class<?>, Boolean> RIGHT_CLICK_OVERRIDES = new ConcurrentHashMap<>();

    private HeldBindings() {}

    /** Register a bindable item and request Backhand offhand priority when available. */
    public static void registerBindable(Item item) {
        if (item == null || !(item instanceof BindableItem)) {
            return;
        }
        boolean added;
        synchronized (REGISTERED) {
            added = REGISTERED.add(item);
        }
        if (added) {
            HeldHands.registerOffhandPriority(item.getClass());
        }
    }

    public static void resetForTest() {
        synchronized (REGISTERED) {
            REGISTERED.clear();
        }
        HeldHands.resetForTest();
    }

    public static boolean tryBindBlock(ItemStack stack, EntityPlayer player, World world, int x, int y, int z) {
        if (!isServerInteraction(player, world) || stack == null) {
            return false;
        }
        return tryBindBlockStack(stack, player, world, x, y, z);
    }

    /** Try block binding with the active hand first and the other hand second. */
    public static boolean tryBindBlockFromHands(EntityPlayer player, World world, int x, int y, int z) {
        if (!isServerInteraction(player, world)) {
            return false;
        }
        for (HeldStack held : HeldHands.heldStacks(player)) {
            if (tryBindBlockStack(held.getStack(), player, world, x, y, z)) {
                return true;
            }
        }
        return false;
    }

    /** Try held pairing while sneaking, including a held target with a worn bindable source. */
    public static boolean tryPair(EntityPlayer player, World world) {
        if (!isServerInteraction(player, world) || !player.isSneaking()) {
            return false;
        }
        List<HeldStack> held = HeldHands.heldStacks(player);
        if (held.size() != 2) {
            return false;
        }
        HeldStack first = held.get(0);
        HeldStack second = held.get(1);
        if (tryPairStack(first.getStack(), player, world, second)) {
            return true;
        }
        if (tryPairStack(second.getStack(), player, world, first)) {
            return true;
        }
        if (tryPairWorn(player, world, held)) {
            return true;
        }
        // Worn-to-worn pairing is a fallback for empty hands or harmless held items. Defer when either hand holds an
        // item with its own right-click behavior (for example a permission card), so its callback still runs.
        if (hasUsableRightClickItem(held)) {
            return false;
        }
        return tryPairWornToWorn(player, world);
    }

    /** Whether both hands are empty and the player is sneaking, allowing worn-to-worn pairing on right-click air. */
    public static boolean shouldRequestWornPair(EntityPlayer player) {
        if (player == null || !player.isSneaking()) {
            return false;
        }
        for (HeldStack held : HeldHands.heldStacks(player)) {
            if (!held.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Direct item-callback pairing: pair this stack with the other hand while sneaking. */
    public static boolean tryPair(ItemStack source, EntityPlayer player, World world) {
        if (!isServerInteraction(player, world) || !player.isSneaking() || source == null) {
            return false;
        }
        HeldStack target = HeldHands.opposite(player, source);
        return tryPairStack(source, player, world, target);
    }

    /** Client-side prediction for a sneaking block right-click handled by {@link #canBindBlock} or held pairing. */
    public static boolean shouldConsumeClientBlock(EntityPlayer player, ItemStack source, World world, int x, int y,
        int z) {
        if (player == null || world == null || source == null || !player.isSneaking()) {
            return false;
        }
        if (!(source.getItem() instanceof BindableItem)) {
            return false;
        }
        BindableItem bindable = (BindableItem) source.getItem();
        if (bindable.canBindBlock(source, player, world, x, y, z)) {
            return true;
        }
        HeldStack target = HeldHands.opposite(player, source);
        return target != null && !target.isEmpty() && bindable.canBindHeld(source, player, target);
    }

    /** Client-side prediction for a sneaking right-click-air / pairing callback. */
    public static boolean shouldConsumeClientPair(EntityPlayer player, ItemStack source) {
        if (player == null || source == null || !player.isSneaking() || !(source.getItem() instanceof BindableItem)) {
            return false;
        }
        HeldStack target = HeldHands.opposite(player, source);
        return target != null && !target.isEmpty()
            && ((BindableItem) source.getItem()).canBindHeld(source, player, target);
    }

    private static boolean tryBindBlockStack(ItemStack stack, EntityPlayer player, World world, int x, int y, int z) {
        if (stack == null || !(stack.getItem() instanceof BindableItem)) {
            return false;
        }
        BindableItem bindable = (BindableItem) stack.getItem();
        return bindable.canBindBlock(stack, player, world, x, y, z)
            && bindable.bindBlock(stack, player, world, x, y, z);
    }

    private static boolean tryPairStack(ItemStack source, EntityPlayer player, World world, HeldStack target) {
        if (source == null || target == null || target.isEmpty() || !(source.getItem() instanceof BindableItem)) {
            return false;
        }
        BindableItem bindable = (BindableItem) source.getItem();
        return bindable.canBindHeld(source, player, target) && bindable.bindHeld(source, player, world, target);
    }

    private static boolean tryPairWorn(EntityPlayer player, World world, List<HeldStack> held) {
        List<BindableItem> bindables = registeredBindables();
        if (bindables.isEmpty()) {
            return false;
        }
        for (BindableItem bindable : bindables) {
            ItemStack worn = bindable.wornStack(player);
            if (worn == null) {
                continue;
            }
            for (HeldStack target : held) {
                if (target.getStack() == null || target.getStack() == worn) {
                    continue;
                }
                if (bindable.canBindHeld(worn, player, target)) {
                    return bindable.bindHeld(worn, player, world, target);
                }
            }
        }
        return false;
    }

    /** Sneak-right-click with empty hands pairs one worn bindable source with another worn bindable target. */
    private static boolean tryPairWornToWorn(EntityPlayer player, World world) {
        List<BindableItem> bindables = registeredBindables();
        if (bindables.size() < 2) {
            return false;
        }
        for (int sourceIndex = 0; sourceIndex < bindables.size(); sourceIndex++) {
            BindableItem source = bindables.get(sourceIndex);
            ItemStack sourceWorn = source.wornStack(player);
            if (sourceWorn == null) {
                continue;
            }
            for (int targetIndex = 0; targetIndex < bindables.size(); targetIndex++) {
                if (sourceIndex == targetIndex) {
                    continue;
                }
                BindableItem target = bindables.get(targetIndex);
                ItemStack targetWorn = target.wornStack(player);
                if (targetWorn == null || targetWorn == sourceWorn) {
                    continue;
                }
                HeldStack targetStack = new HeldStack(HeldHand.MAIN_HAND, targetWorn);
                if (source.canBindHeld(sourceWorn, player, targetStack)) {
                    return source.bindHeld(sourceWorn, player, world, targetStack);
                }
            }
        }
        return false;
    }

    private static boolean hasUsableRightClickItem(List<HeldStack> held) {
        for (HeldStack heldStack : held) {
            if (isUsableRightClickItem(heldStack.getStack())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isUsableRightClickItem(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        Item item = stack.getItem();
        if (item instanceof BindableItem) {
            return true;
        }
        return overridesRightClick(item);
    }

    /**
     * Detects items that define their own server right-click callback. Both the MCP and SRG method names are checked
     * because the published jar is reobfuscated.
     */
    private static boolean overridesRightClick(Item item) {
        Class<?> type = item.getClass();
        Boolean cached = RIGHT_CLICK_OVERRIDES.get(type);
        if (cached != null) {
            return cached;
        }
        boolean overrides = false;
        try {
            for (Method method : type.getMethods()) {
                String name = method.getName();
                if (!"onItemRightClick".equals(name) && !"func_77615_a".equals(name)) {
                    continue;
                }
                Class<?>[] parameters = method.getParameterTypes();
                if (parameters.length == 3 && parameters[0] == ItemStack.class
                    && parameters[1] == World.class
                    && parameters[2] == EntityPlayer.class
                    && method.getReturnType() == ItemStack.class
                    && method.getDeclaringClass() != Item.class) {
                    overrides = true;
                    break;
                }
            }
        } catch (RuntimeException | LinkageError ignored) {
            overrides = false;
        }
        RIGHT_CLICK_OVERRIDES.put(type, overrides);
        return overrides;
    }

    private static List<BindableItem> registeredBindables() {
        synchronized (REGISTERED) {
            if (REGISTERED.isEmpty()) {
                return Collections.emptyList();
            }
            List<BindableItem> bindables = new ArrayList<>(REGISTERED.size());
            for (Item item : REGISTERED) {
                bindables.add((BindableItem) item);
            }
            return bindables;
        }
    }

    private static boolean isServerInteraction(EntityPlayer player, World world) {
        return player != null && world != null && !world.isRemote;
    }
}
