package com.mrfuzzihead.fuzziperipherals.compat.postea;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.gtnewhorizons.postea.api.ChunkTransformContext;
import com.gtnewhorizons.postea.api.VersionedStackTransformer;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

/** Stamped Postea transformer for ComputerCraft turtle/pocket upgrade ids stored in saved NBT. */
final class LegacyUpgradeTransformer extends VersionedStackTransformer {

    static final String KEY = "fuzziperipherals:legacy_upgrades";
    static final int VERSION = 1;

    private final Map<Integer, Integer> turtleMappings;
    private final Map<Integer, Integer> pocketMappings;
    private final LegacyRuntimeContext runtime;
    private final boolean verbose;

    LegacyUpgradeTransformer(Map<Integer, Integer> turtleMappings, Map<Integer, Integer> pocketMappings,
        LegacyRuntimeContext runtime, boolean verbose) {
        this.turtleMappings = turtleMappings;
        this.pocketMappings = pocketMappings;
        this.runtime = runtime;
        this.verbose = verbose;
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public int currentVersion() {
        return VERSION;
    }

    @Override
    public void transformChunk(ChunkTransformContext ctx) {
        int stored = ctx.storedVersion();
        ensureSupportedVersion(stored);
        if (stored != VERSION) {
            NBTTagList tileEntities = ctx.tileEntityTags();
            for (int i = 0; i < tileEntities.tagCount(); i++) {
                NBTTagCompound tile = tileEntities.getCompoundTagAt(i);
                if (LegacyUpgradeNbt.rewriteTileEntity(tile, turtleMappings) && verbose) {
                    FuzziPeripherals.LOG.info(
                        "Postea migration: rewrote legacy turtle upgrades in tile entity at {} {} {}",
                        tile.getInteger("x"),
                        tile.getInteger("y"),
                        tile.getInteger("z"));
                }
            }
        }
        super.transformChunk(ctx);
    }

    @Override
    protected Consumer<NBTTagCompound> stackTransform(int storedVersion) {
        ensureSupportedVersion(storedVersion);
        if (storedVersion == VERSION) {
            return null;
        }
        final Set<Integer> turtleItemIds = runtime.currentTurtleItemIds();
        final Set<Integer> pocketItemIds = runtime.currentPocketItemIds();
        return new Consumer<NBTTagCompound>() {

            @Override
            public void accept(NBTTagCompound stack) {
                boolean changed = LegacyUpgradeNbt
                    .rewriteStack(stack, turtleMappings, pocketMappings, turtleItemIds, pocketItemIds);
                if (changed && verbose) {
                    FuzziPeripherals.LOG.info("Postea migration: rewrote legacy ComputerCraft upgrade id in an item");
                }
            }
        };
    }

    private static void ensureSupportedVersion(int storedVersion) {
        if (storedVersion > VERSION) {
            throw new IllegalStateException(
                "Postea migration " + KEY
                    + " cannot downgrade saved data from version "
                    + storedVersion
                    + " to supported version "
                    + VERSION);
        }
    }
}
