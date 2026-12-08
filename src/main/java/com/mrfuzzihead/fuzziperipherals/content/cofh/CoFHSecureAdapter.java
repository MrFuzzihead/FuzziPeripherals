package com.mrfuzzihead.fuzziperipherals.content.cofh;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.api.tileentity.ISecurable;

/** Read-only CoFH security state. */
@Asynchronous
@PeripheralTypeId("cofh_secure")
@FeatureGroup("fuzziperipherals-cofh")
public final class CoFHSecureAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return ISecurable.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_cofh_secure";
    }

    @ScriptCallable(
        name = "getAccess",
        description = "Current security access mode.",
        returnTypes = { ReturnType.STRING })
    public String getAccess(ISecurable secure) {
        return secure.getAccess() == null ? ""
            : secure.getAccess()
                .name();
    }

    @ScriptCallable(name = "getOwnerName", description = "Owner profile name.", returnTypes = { ReturnType.STRING })
    public String getOwnerName(ISecurable secure) {
        return secure.getOwnerName() == null ? "" : secure.getOwnerName();
    }

    @ScriptCallable(
        name = "getOwnerUUID",
        description = "Owner profile UUID, or empty.",
        returnTypes = { ReturnType.STRING })
    public String getOwnerUUID(ISecurable secure) {
        return secure.getOwner() == null || secure.getOwner()
            .getId() == null ? ""
                : secure.getOwner()
                    .getId()
                    .toString();
    }
}
