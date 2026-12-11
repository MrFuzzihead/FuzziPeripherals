package com.mrfuzzihead.fuzziperipherals.content.mystcraft;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.xcompwiz.mystcraft.api.APIInstanceProvider;
import com.xcompwiz.mystcraft.api.exception.APIUndefined;
import com.xcompwiz.mystcraft.api.exception.APIVersionRemoved;
import com.xcompwiz.mystcraft.api.exception.APIVersionUndefined;
import com.xcompwiz.mystcraft.api.hook.LinkPropertyAPI;
import com.xcompwiz.mystcraft.api.hook.LinkingAPI;
import com.xcompwiz.mystcraft.api.hook.PageAPI;
import com.xcompwiz.mystcraft.api.hook.SymbolAPI;

/** Late-bound Mystcraft v2 API instances, supplied through the Mystcraft API IMC hook. */
public final class MystcraftAccess {

    public static LinkingAPI linkingApi;
    public static LinkPropertyAPI linkPropertiesApi;
    public static PageAPI pageApi;
    public static SymbolAPI symbolApi;

    private MystcraftAccess() {}

    @SuppressWarnings("unchecked")
    private static <T> T getApi(APIInstanceProvider provider, String api) {
        try {
            return (T) provider.getAPIInstance(api);
        } catch (APIUndefined e) {
            FuzziPeripherals.LOG.warn("Mystcraft API {} is not provided; related metadata is disabled", api);
        } catch (APIVersionUndefined e) {
            FuzziPeripherals.LOG.warn("Mystcraft API {} version is unavailable; related metadata is disabled", api);
        } catch (APIVersionRemoved e) {
            FuzziPeripherals.LOG.warn("Mystcraft API {} version is unsupported; related metadata is disabled", api);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Could not obtain Mystcraft API " + api, e);
        }
        return null;
    }

    /** Called reflectively by Mystcraft's "API" IMC message. */
    public static void init(APIInstanceProvider provider) {
        if (provider == null) {
            return;
        }
        linkingApi = getApi(provider, "linking-1");
        linkPropertiesApi = getApi(provider, "linkingprop-1");
        pageApi = getApi(provider, "page-1");
        symbolApi = getApi(provider, "symbol-1");
    }
}
