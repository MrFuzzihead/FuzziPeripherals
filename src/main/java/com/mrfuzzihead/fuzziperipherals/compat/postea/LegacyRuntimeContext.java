package com.mrfuzzihead.fuzziperipherals.compat.postea;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameData;

/** Runtime state filled by Postea world-id resolvers during world load. */
final class LegacyRuntimeContext {

    static final class TargetItem {

        final Item item;
        final int meta;
        final boolean preserveMeta;

        TargetItem(Item item, int meta, boolean preserveMeta) {
            this.item = item;
            this.meta = meta;
            this.preserveMeta = preserveMeta;
        }

        ItemStack create(int oldDamage) {
            return new ItemStack(item, 1, preserveMeta ? oldDamage : meta);
        }
    }

    static final class RackModuleDescriptor {

        final LegacyNbt.RackModuleKind kind;
        final ItemStack displayStack;
        final String legacyChildTypeKey;

        RackModuleDescriptor(LegacyNbt.RackModuleKind kind, ItemStack displayStack, String legacyChildTypeKey) {
            this.kind = kind;
            this.displayStack = displayStack == null ? null : displayStack.copy();
            this.legacyChildTypeKey = legacyChildTypeKey;
        }
    }

    private final Map<String, Integer> legacyBlockIds = new ConcurrentHashMap<>();
    private final Map<String, Integer> legacyItemIds = new ConcurrentHashMap<>();
    private final Map<String, TargetItem> targetItemsByName = new ConcurrentHashMap<>();
    private final Map<String, RackModuleDescriptor> rackDescriptorsByName = new ConcurrentHashMap<>();
    private final LegacyStacks.ItemResolver itemResolver = new LegacyStacks.ItemResolver() {

        @Override
        public ItemStack resolveNamed(String name, int damage) {
            if (name == null || name.isEmpty()) {
                return null;
            }
            TargetItem mapped = targetItemsByName.get(name);
            if (mapped != null) {
                return mapped.create(damage);
            }
            Item live = findLiveItem(name);
            return live == null ? null : new ItemStack(live, 1, damage);
        }

        @Override
        public ItemStack resolveLegacyId(int oldId, int damage) {
            TargetItem mapped = findTargetByLegacyId(oldId);
            return mapped == null ? null : mapped.create(damage);
        }
    };

    void clearTestState() {
        legacyBlockIds.clear();
        legacyItemIds.clear();
        targetItemsByName.clear();
        rackDescriptorsByName.clear();
    }

    void registerLegacyBlockId(String oldName, int id) {
        if (oldName == null) {
            return;
        }
        if (id >= 0) {
            legacyBlockIds.put(oldName, id);
        } else {
            legacyBlockIds.remove(oldName);
        }
    }

    void registerLegacyItemId(String oldName, int id) {
        if (oldName == null) {
            return;
        }
        if (id >= 0) {
            legacyItemIds.put(oldName, id);
        } else {
            legacyItemIds.remove(oldName);
        }
    }

    Integer legacyBlockId(String oldName) {
        return oldName == null ? null : legacyBlockIds.get(oldName);
    }

    Integer legacyItemId(String oldName) {
        return oldName == null ? null : legacyItemIds.get(oldName);
    }

    void registerTargetItem(String legacyName, Item item, int meta, boolean preserveMeta) {
        if (legacyName == null || item == null) {
            return;
        }
        targetItemsByName.put(legacyName, new TargetItem(item, meta, preserveMeta));
    }

    void registerRackDescriptor(String legacyBlockName, LegacyNbt.RackModuleKind kind, ItemStack displayStack,
        String legacyChildTypeKey) {
        if (legacyBlockName == null || kind == null || displayStack == null) {
            return;
        }
        rackDescriptorsByName.put(legacyBlockName, new RackModuleDescriptor(kind, displayStack, legacyChildTypeKey));
    }

    LegacyStacks.ItemResolver itemResolver() {
        return itemResolver;
    }

    Map<Integer, LegacyNbt.RackModuleEntry> rackModules() {
        Map<Integer, LegacyNbt.RackModuleEntry> result = new LinkedHashMap<>();
        Set<Integer> ambiguous = new HashSet<>();
        for (Map.Entry<String, RackModuleDescriptor> entry : rackDescriptorsByName.entrySet()) {
            Integer oldId = legacyBlockIds.get(entry.getKey());
            if (oldId == null) {
                continue;
            }
            RackModuleDescriptor descriptor = entry.getValue();
            LegacyNbt.RackModuleEntry module = new LegacyNbt.RackModuleEntry(
                descriptor.kind,
                descriptor.displayStack,
                descriptor.legacyChildTypeKey);
            LegacyNbt.RackModuleEntry previous = result.get(oldId);
            if (previous != null && !sameRackEntry(previous, module)) {
                ambiguous.add(oldId);
            } else {
                result.put(oldId, module);
            }
        }
        for (Integer id : ambiguous) {
            result.remove(id);
        }
        return result;
    }

    Set<Integer> currentTurtleItemIds() {
        return currentItemIds(
            "ComputerCraft:CC-Turtle",
            "ComputerCraft:CC-TurtleExpanded",
            "ComputerCraft:CC-TurtleAdvanced");
    }

    Set<Integer> currentPocketItemIds() {
        return currentItemIds("ComputerCraft:pocketComputer");
    }

    private Set<Integer> currentItemIds(String... names) {
        Set<Integer> ids = new HashSet<>();
        for (String name : names) {
            Integer id = legacyItemIds.get(name);
            if (id != null && id > 0) {
                ids.add(id);
            }
            // Custom data written in the current world uses live numeric ids, while older saves may still hold a
            // world-specific id resolved from the saved id map. Recognize both.
            try {
                int liveId = GameData.getItemRegistry()
                    .getId(name);
                if (liveId > 0) {
                    ids.add(liveId);
                }
            } catch (RuntimeException | LinkageError ignored) {
                // The live registry is unavailable in isolated unit tests; resolver-captured ids still apply.
            }
        }
        return ids;
    }

    private TargetItem findTargetByLegacyId(int oldId) {
        TargetItem found = null;
        for (Map.Entry<String, Integer> entry : legacyItemIds.entrySet()) {
            if (entry.getValue() == null || entry.getValue()
                .intValue() != oldId) {
                continue;
            }
            TargetItem target = targetItemsByName.get(entry.getKey());
            if (target == null) {
                continue;
            }
            if (found != null && found.item != target.item) {
                return null;
            }
            found = target;
        }
        return found;
    }

    private static boolean sameRackEntry(LegacyNbt.RackModuleEntry first, LegacyNbt.RackModuleEntry second) {
        if (first.kind != second.kind) {
            return false;
        }
        if (first.displayStack == null || second.displayStack == null) {
            return first.displayStack == second.displayStack;
        }
        return first.displayStack.getItem() == second.displayStack.getItem()
            && first.displayStack.getItemDamage() == second.displayStack.getItemDamage();
    }

    private static Item findLiveItem(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        try {
            Object value = GameData.getItemRegistry()
                .getObject(name);
            return value instanceof Item ? (Item) value : null;
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }
}
