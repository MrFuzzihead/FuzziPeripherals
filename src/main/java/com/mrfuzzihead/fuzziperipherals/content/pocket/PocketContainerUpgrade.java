package com.mrfuzzihead.fuzziperipherals.content.pocket;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.pocket.IPocketAccess;
import dan200.computercraft.api.pocket.IPocketUpgrade;
import dan200.computercraft.shared.pocket.PocketUpgrades;

/** Pocket computer upgrade that aggregates other pocket upgrades. */
public final class PocketContainerUpgrade implements IPocketUpgrade {

    public static final int UPGRADE_ID = 20;

    @Override
    public int getUpgradeID() {
        return UPGRADE_ID;
    }

    @Override
    public String getUnlocalisedAdjective() {
        return "upgrade.fuzziperipherals.peripheral_container.adjective";
    }

    @Override
    public ItemStack getCraftingItem() {
        return ContentRegistry.peripheralRack == null ? null : new ItemStack(ContentRegistry.peripheralRack);
    }

    @Override
    public IPeripheral createPeripheral(IPocketAccess access) {
        Map<Integer, IPeripheral> contained = new LinkedHashMap<>();
        for (int id : PocketContainerNbt.get(access.getStack())) {
            IPocketUpgrade upgrade = PocketUpgrades.getUpgrade(id);
            if (upgrade == null || id == UPGRADE_ID) {
                continue;
            }
            IPeripheral peripheral = upgrade.createPeripheral(access);
            if (peripheral != null) {
                contained.put(id, peripheral);
            }
        }
        return new PocketPeripheralContainerPeripheral(contained);
    }

    @Override
    public void update(IPocketAccess access, IPeripheral peripheral) {
        if (!(peripheral instanceof PocketPeripheralContainerPeripheral)) {
            return;
        }
        PocketPeripheralContainerPeripheral container = (PocketPeripheralContainerPeripheral) peripheral;
        for (int id : PocketContainerNbt.get(access.getStack())) {
            IPocketUpgrade upgrade = PocketUpgrades.getUpgrade(id);
            if (upgrade != null) {
                upgrade.update(
                    access,
                    container.getContained()
                        .get(id));
            }
        }
    }
}
