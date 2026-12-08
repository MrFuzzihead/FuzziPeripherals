package com.mrfuzzihead.fuzziperipherals.content.ic2;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import ic2.api.item.ElectricItem;
import ic2.api.item.IElectricItem;

/** Adds the OpenPeripheral-compatible {@code electric} item metadata table. */
public final class IC2ElectricItemMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        if (!(stack.getItem() instanceof IElectricItem)) {
            return;
        }
        IElectricItem item = (IElectricItem) stack.getItem();
        Map<Object, Object> electric = new LinkedHashMap<>();
        electric.put("tier", item.getTier(stack));
        electric.put("maxCharge", item.getMaxCharge(stack));
        electric.put("transferLimit", item.getTransferLimit(stack));
        electric.put("canProvideEnergy", item.canProvideEnergy(stack));
        if (ElectricItem.manager != null) {
            electric.put("charge", ElectricItem.manager.getCharge(stack));
        }
        details.put("electric", electric);
    }
}
