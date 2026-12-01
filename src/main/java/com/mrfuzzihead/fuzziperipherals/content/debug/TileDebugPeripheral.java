package com.mrfuzzihead.fuzziperipherals.content.debug;

import net.minecraft.tileentity.TileEntity;

/**
 * The target the debug adapter adapts. It deliberately carries no state and no inventory: the provider claims the
 * block only because an adapter exists, which is the Phase 1 claim rule in miniature.
 */
public class TileDebugPeripheral extends TileEntity {
}
