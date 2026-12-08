package com.mrfuzzihead.fuzziperipherals.content.binnie;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import binnie.extrabees.apiary.TileExtraBeeAlveary;

/** Structure-safe Binnie Extra Bees alveary state; never touches an unformed controller. */
@Asynchronous
@PeripheralTypeId("binnie_alveary")
@FeatureGroup("fuzziperipherals-binnie")
public final class BinnieAlvearyAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileExtraBeeAlveary.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_binnie_alveary";
    }

    @ScriptCallable(
        name = "isAssembled",
        description = "Whether the alveary multiblock is assembled.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isAssembled(TileExtraBeeAlveary alveary) {
        return alveary.getMultiblockLogic() != null && alveary.getMultiblockLogic()
            .getController() != null;
    }

    @ScriptCallable(
        name = "getAlvearyBlockCount",
        description = "Number of blocks in the assembled alveary.",
        returnTypes = { ReturnType.NUMBER })
    public int getAlvearyBlockCount(TileExtraBeeAlveary alveary) {
        if (!isAssembled(alveary)) {
            return 0;
        }
        java.util.List<net.minecraft.tileentity.TileEntity> blocks = alveary.getAlvearyBlocks();
        return blocks == null ? 0 : blocks.size();
    }

    @ScriptCallable(
        name = "getBeeModifierCount",
        description = "Number of active bee modifiers.",
        returnTypes = { ReturnType.NUMBER })
    public int getBeeModifierCount(TileExtraBeeAlveary alveary) {
        if (!isAssembled(alveary) || alveary.getBeeModifiers() == null) {
            return 0;
        }
        int count = 0;
        for (Object ignored : alveary.getBeeModifiers()) {
            count++;
        }
        return count;
    }
}
