package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.util.List;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.core.doc.MethodDoc;

/**
 * The immutable result of scanning one adapter: a method map, documentation and the type it exposes.
 */
public final class ComposedAdapter {

    private final IPeripheralAdapter adapter;
    private final String sourceId;
    private final String type;
    private final String featureGroup;
    private final java.util.Set<String> additionalTypes;
    private final IndexedMethodMap methods;
    private final List<MethodDoc> docs;

    ComposedAdapter(IPeripheralAdapter adapter, String sourceId, String type, String featureGroup,
        java.util.Set<String> additionalTypes, IndexedMethodMap methods, List<MethodDoc> docs) {
        this.adapter = adapter;
        this.sourceId = sourceId;
        this.type = type;
        this.featureGroup = featureGroup;
        this.additionalTypes = java.util.Collections.unmodifiableSet(new java.util.LinkedHashSet<>(additionalTypes));
        this.methods = methods;
        this.docs = java.util.Collections.unmodifiableList(new java.util.ArrayList<>(docs));
    }

    public IPeripheralAdapter getAdapter() {
        return adapter;
    }

    public String getSourceId() {
        return sourceId;
    }

    public String getType() {
        return type;
    }

    public String getFeatureGroup() {
        return featureGroup;
    }

    public java.util.Set<String> getAdditionalTypes() {
        return additionalTypes;
    }

    public IndexedMethodMap getMethods() {
        return methods;
    }

    public List<MethodDoc> getDocs() {
        return docs;
    }
}
