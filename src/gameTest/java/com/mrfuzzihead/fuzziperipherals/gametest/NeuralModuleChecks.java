package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.BaublesNeuralCompat;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputerApi;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleContext;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleDefinition;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleInvalidationReason;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleLifecycle;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleStorage;
import com.mrfuzzihead.fuzziperipherals.content.neural.PlayerNeuralHost;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * K0 server-thread checks: register a test module definition and adapter through the public internal K0 seam,
 * install entries on a real worn neural interface item, and verify discovery, typed invocation, context data,
 * persistence, removal, unwear/rewear, and config gating through a real NeuralComputer and FakePlayer.
 */
final class NeuralModuleChecks {

    private static final String ALPHA = "fuzziperipherals:k0_gametest_alpha";
    private static final String BETA = "fuzziperipherals:k0_gametest_beta";

    private NeuralModuleChecks() {}

    static void run(WorldServer world) {
        if (world == null || ContentRegistry.neuralInterface == null || !Config.neuralEnabled) {
            return;
        }

        boolean oldCore = Config.coreEnabled;
        boolean oldAdapters = Config.adaptersEnabled;
        boolean oldNeural = Config.neuralEnabled;
        int oldMaxModules = Config.neuralMaxModules;
        int oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        String[] oldAllowlist = Config.neuralModuleAllowlist;
        String[] oldDenylist = Config.neuralModuleDenylist;

        FakePlayer owner = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "K0NeuralOwner"));
        K0ModuleAdapter adapter = new K0ModuleAdapter();
        K0ModuleDefinition alpha = new K0ModuleDefinition(ALPHA);
        K0ModuleDefinition beta = new K0ModuleDefinition(BETA);
        boolean adapterRegistered = false;
        boolean alphaRegistered = false;
        boolean betaRegistered = false;
        NeuralComputerApi api = null;

        try {
            Config.coreEnabled = true;
            Config.adaptersEnabled = true;
            Config.neuralEnabled = true;
            Config.neuralMaxModules = 5;
            Config.neuralMaxModuleDataBytes = 4096;
            Config.neuralModuleAllowlist = new String[0];
            Config.neuralModuleDenylist = new String[0];

            NeuralHostManager.resetForTest();
            if (!AdapterRegistry.isRegistered(adapter.getSourceId())) {
                AdapterRegistry.register(adapter);
                adapterRegistered = true;
            }
            NeuralModuleRegistry.register(alpha);
            alphaRegistered = true;
            NeuralModuleRegistry.register(beta);
            betaRegistered = true;

            ItemStack stack = new ItemStack(ContentRegistry.neuralInterface);
            BaublesNeuralCompat.setNeural(owner, stack);
            owner.inventory.mainInventory[0] = null;
            NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));

            NBTTagCompound alphaData = dataValue("alpha-initial");
            NBTTagCompound betaData = dataValue("beta-initial");
            GameTestChecks
                .check("K0 installs alpha module entry", NeuralModuleStorage.install(stack, ALPHA, null, alphaData));
            GameTestChecks
                .check("K0 installs beta module entry", NeuralModuleStorage.install(stack, BETA, null, betaData));
            GameTestChecks.check(
                "K0 storage preserves ordered module entries",
                Arrays.asList(ALPHA, BETA)
                    .equals(NeuralModuleStorage.listModules(stack)));

            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks
                .check("K0 worn neural activates a host", NeuralHostManager.hasActiveHost(owner.getUniqueID()));
            PlayerNeuralHost host = NeuralHostManager.getActiveHost(owner.getUniqueID());
            NeuralComputer computer = NeuralHostManager.getActiveComputer(owner.getUniqueID());
            GameTestChecks.check("K0 active computer is a real NeuralComputer", computer instanceof NeuralComputer);
            if (host == null || computer == null) {
                return;
            }
            GameTestChecks.check(
                "K0 live computer is in the CC registry",
                ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()) == computer);

            StubComputerAccess access = new StubComputerAccess(computer.getID());
            api = new NeuralComputerApi(access);
            api.startup();
            List<String> apiMethods = Arrays.asList(api.getMethodNames());
            GameTestChecks.check(
                "K0 neural API exposes listModules/hasModule/getModule",
                apiMethods.contains("listModules") && apiMethods.contains("hasModule")
                    && apiMethods.contains("getModule"));
            GameTestChecks.check(
                "K0 neural API keeps existing host methods",
                apiMethods.contains("getComputerId") && apiMethods.contains("getOwner")
                    && apiMethods.contains("getCapabilities"));
            GameTestChecks.check(
                "K0 neural API reports modules capability",
                Boolean.TRUE.equals(((Map<?, ?>) callApi(api, "getCapabilities")).get("modules")));

            Map<?, ?> listed = (Map<?, ?>) callApi(api, "listModules");
            GameTestChecks.check("K0 listModules returns a table", listed != null);
            if (listed != null) {
                GameTestChecks.check(
                    "K0 listModules returns deterministic IDs in slot order",
                    listed.size() == 2 && ALPHA.equals(listed.get(1)) && BETA.equals(listed.get(2)));
            }
            GameTestChecks
                .check("K0 hasModule recognizes alpha", Boolean.TRUE.equals(callApi(api, "hasModule", ALPHA)));
            GameTestChecks.check("K0 hasModule recognizes beta", Boolean.TRUE.equals(callApi(api, "hasModule", BETA)));
            GameTestChecks.check(
                "K0 hasModule rejects unknown ID",
                Boolean.FALSE.equals(callApi(api, "hasModule", "fuzziperipherals:k0_missing")));
            GameTestChecks.check(
                "K0 hasModule rejects exact-case mismatch",
                Boolean.FALSE.equals(callApi(api, "hasModule", ALPHA.toUpperCase(java.util.Locale.ENGLISH))));
            GameTestChecks
                .check("K0 getModule returns alpha handle", callApi(api, "getModule", ALPHA) instanceof ILuaObject);
            GameTestChecks
                .check("K0 getModule returns beta handle", callApi(api, "getModule", BETA) instanceof ILuaObject);
            GameTestChecks.check(
                "K0 getModule returns nil for unknown ID",
                callApi(api, "getModule", "fuzziperipherals:k0_missing") == null);

            ILuaObject alphaHandle = (ILuaObject) callApi(api, "getModule", ALPHA);
            ILuaObject betaHandle = (ILuaObject) callApi(api, "getModule", BETA);
            GameTestChecks.check(
                "K0 alpha handle exposes fixed adapter methods",
                alphaHandle != null && Arrays.asList(alphaHandle.getMethodNames())
                    .containsAll(Arrays.asList("ping", "getComputerId", "describeContext", "readData", "writeData")));
            if (alphaHandle == null || betaHandle == null) {
                return;
            }

            GameTestChecks.check(
                "K0 typed ping invokes through adapter",
                ("pong:" + ALPHA).equals(callModule(alphaHandle, "ping")));
            GameTestChecks.check(
                "K0 typed getComputerId receives the attached computer",
                Integer.valueOf(computer.getID())
                    .equals(callModule(alphaHandle, "getComputerId")));
            Map<?, ?> contextInfo = (Map<?, ?>) callModule(alphaHandle, "describeContext");
            GameTestChecks.check(
                "K0 context exposes module and host identity",
                contextInfo != null && ALPHA.equals(contextInfo.get("module"))
                    && host.getHostId()
                        .equals(contextInfo.get("host")));
            GameTestChecks.check(
                "K0 context exposes owner and owner id",
                contextInfo != null && host.getOwner()
                    .equals(contextInfo.get("owner"))
                    && owner.getUniqueID()
                        .toString()
                        .equals(contextInfo.get("ownerId")));
            GameTestChecks.check(
                "K0 context exposes computer and world",
                contextInfo != null && Integer.valueOf(computer.getID())
                    .equals(contextInfo.get("computerId"))
                    && Integer.valueOf(world.provider.dimensionId)
                        .equals(contextInfo.get("world")));
            GameTestChecks
                .check("K0 context reads installed data", "alpha-initial".equals(callModule(alphaHandle, "readData")));
            GameTestChecks.check(
                "K0 typed writeData persists into item NBT",
                Boolean.TRUE.equals(callModule(alphaHandle, "writeData", "persisted")) && "persisted".equals(
                    NeuralModuleStorage.getData(stack, ALPHA)
                        .getString("value")));
            GameTestChecks.check(
                "K0 oversize module data write is rejected",
                Boolean.FALSE.equals(callModule(alphaHandle, "writeData", repeat('x', 5000))));
            GameTestChecks.check(
                "K0 rejected data write preserves previous value",
                "persisted".equals(callModule(alphaHandle, "readData")));

            // Unwear invalidates handles and keeps the data on the item NBT across rewear.
            BaublesNeuralCompat.setNeural(owner, null);
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K0 unwear removes the live host and computer",
                !NeuralHostManager.hasActiveHost(owner.getUniqueID())
                    && ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()) == null);
            GameTestChecks.check("K0 unwear invalidates alpha handle", throwsLuaException(alphaHandle, "ping"));
            GameTestChecks.check("K0 unwear invalidates beta handle", throwsLuaException(betaHandle, "ping"));
            GameTestChecks.check(
                "K0 unwear preserves module entries on the item",
                Arrays.asList(ALPHA, BETA)
                    .equals(NeuralModuleStorage.listModules(stack)));
            GameTestChecks.check(
                "K0 alpha data survives unwear",
                alpha.targets.get(0).lastReason == NeuralModuleInvalidationReason.UNWORN && "persisted".equals(
                    NeuralModuleStorage.getData(stack, ALPHA)
                        .getString("value")));

            BaublesNeuralCompat.setNeural(owner, stack);
            NeuralHostManager.scan(Collections.singletonList(owner));
            PlayerNeuralHost freshHost = NeuralHostManager.getActiveHost(owner.getUniqueID());
            NeuralComputer freshComputer = NeuralHostManager.getActiveComputer(owner.getUniqueID());
            GameTestChecks.check(
                "K0 rewear activates a fresh host and computer",
                freshHost != null && freshHost != host && freshComputer != null && freshComputer != computer);
            if (freshHost == null || freshComputer == null) {
                return;
            }
            ILuaObject freshAlpha = freshHost.getModule(ALPHA, new StubComputerAccess(freshComputer.getID()));
            ILuaObject freshBeta = freshHost.getModule(BETA, new StubComputerAccess(freshComputer.getID()));
            GameTestChecks.check(
                "K0 rewear yields fresh working handles",
                freshAlpha != null && freshAlpha != alphaHandle
                    && freshBeta != null
                    && freshBeta != betaHandle
                    && ("pong:" + ALPHA).equals(callModule(freshAlpha, "ping"))
                    && ("pong:" + BETA).equals(callModule(freshBeta, "ping")));
            GameTestChecks.check(
                "K0 module data survives unwear/rewear",
                "persisted".equals(callModule(freshAlpha, "readData"))
                    && "beta-initial".equals(callModule(freshBeta, "readData")));

            // Denylist and allowlist gating apply to a live host and can reactivate with a fresh handle.
            Config.neuralModuleDenylist = new String[] { BETA };
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K0 denylist hides the denied module",
                Collections.singletonList(ALPHA)
                    .equals(freshHost.listModules()) && !freshHost.hasModule(BETA)
                    && freshHost.getModule(BETA, new StubComputerAccess(freshComputer.getID())) == null);
            GameTestChecks
                .check("K0 denylist invalidates the old module handle", throwsLuaException(freshBeta, "ping"));
            GameTestChecks.check(
                "K0 denylist invalidation reports DISABLED",
                beta.targets.get(beta.targets.size() - 1).lastReason == NeuralModuleInvalidationReason.DISABLED);
            Config.neuralModuleDenylist = new String[0];
            NeuralHostManager.scan(Collections.singletonList(owner));
            ILuaObject reenabledBeta = freshHost.getModule(BETA, new StubComputerAccess(freshComputer.getID()));
            GameTestChecks.check(
                "K0 clearing denylist reactivates with a fresh handle and data",
                reenabledBeta != null && reenabledBeta != freshBeta
                    && ("pong:" + BETA).equals(callModule(reenabledBeta, "ping"))
                    && "beta-initial".equals(callModule(reenabledBeta, "readData")));

            Config.neuralModuleAllowlist = new String[] { ALPHA };
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K0 allowlist permits only listed modules",
                Collections.singletonList(ALPHA)
                    .equals(freshHost.listModules()) && !freshHost.hasModule(BETA)
                    && freshHost.getModule(BETA, new StubComputerAccess(freshComputer.getID())) == null);
            GameTestChecks
                .check("K0 allowlist invalidates the excluded handle", throwsLuaException(reenabledBeta, "ping"));
            Config.neuralModuleAllowlist = new String[0];
            NeuralHostManager.scan(Collections.singletonList(owner));
            ILuaObject allowedAgainBeta = freshHost.getModule(BETA, new StubComputerAccess(freshComputer.getID()));
            GameTestChecks.check(
                "K0 clearing allowlist reactivates the module",
                allowedAgainBeta != null && ("pong:" + BETA).equals(callModule(allowedAgainBeta, "ping")));

            // Removal from item storage + scan invalidates the old handle and updates discovery.
            GameTestChecks.check("K0 removes alpha module entry", NeuralModuleStorage.remove(stack, ALPHA));
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K0 removal updates discovery to beta only",
                Collections.singletonList(BETA)
                    .equals(freshHost.listModules()) && !freshHost.hasModule(ALPHA)
                    && freshHost.getModule(ALPHA, new StubComputerAccess(freshComputer.getID())) == null);
            GameTestChecks.check("K0 removal invalidates the removed handle", throwsLuaException(freshAlpha, "ping"));
            GameTestChecks.check(
                "K0 removal reports REMOVED",
                alpha.targets.get(1).lastReason == NeuralModuleInvalidationReason.REMOVED);
            GameTestChecks.check(
                "K0 removal prunes alpha data from item storage",
                NeuralModuleStorage.getData(stack, ALPHA) == null && !NeuralModuleStorage.hasModule(stack, ALPHA));
            GameTestChecks.check(
                "K0 removal keeps the remaining module handle active",
                freshHost.getModule(BETA, new StubComputerAccess(freshComputer.getID())) == allowedAgainBeta
                    && ("pong:" + BETA).equals(callModule(allowedAgainBeta, "ping")));

            // Reinstall yields a new handle without disturbing the surviving module.
            GameTestChecks.check(
                "K0 reinstalls alpha module entry",
                NeuralModuleStorage.install(stack, ALPHA, null, dataValue("reinstalled")));
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K0 reinstall appends alpha in slot order",
                Arrays.asList(BETA, ALPHA)
                    .equals(freshHost.listModules()));
            ILuaObject reinstalledAlpha = freshHost.getModule(ALPHA, new StubComputerAccess(freshComputer.getID()));
            GameTestChecks.check(
                "K0 reinstall returns a fresh working handle",
                reinstalledAlpha != null && reinstalledAlpha != freshAlpha
                    && ("pong:" + ALPHA).equals(callModule(reinstalledAlpha, "ping"))
                    && "reinstalled".equals(callModule(reinstalledAlpha, "readData")));

            api.shutdown();
            api = null;

            // Final unwear invalidates all handles; reset in finally cleans the manager and registry state.
            BaublesNeuralCompat.setNeural(owner, null);
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K0 final unwear invalidates remaining handles",
                throwsLuaException(reinstalledAlpha, "ping") && throwsLuaException(allowedAgainBeta, "ping"));
        } catch (Exception e) {
            System.out.println(GameTestMod.PREFIX + " FAIL K0 neural module checks threw " + e);
            GameTestChecks.check("K0 neural module checks complete without exception", false);
        } finally {
            if (api != null) {
                api.shutdown();
            }
            NeuralHostManager.resetForTest();
            BaublesNeuralCompat.setNeural(owner, null);
            if (owner.inventory != null && owner.inventory.mainInventory != null
                && owner.inventory.mainInventory.length > 0) {
                owner.inventory.mainInventory[0] = null;
            }
            if (alphaRegistered) {
                NeuralModuleRegistry.unregister(ALPHA);
            }
            if (betaRegistered) {
                NeuralModuleRegistry.unregister(BETA);
            }
            if (adapterRegistered) {
                AdapterRegistry.unregister(adapter.getSourceId());
            }
            Config.coreEnabled = oldCore;
            Config.adaptersEnabled = oldAdapters;
            Config.neuralEnabled = oldNeural;
            Config.neuralMaxModules = oldMaxModules;
            Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
            Config.neuralModuleAllowlist = oldAllowlist;
            Config.neuralModuleDenylist = oldDenylist;
        }
    }

    private static NBTTagCompound dataValue(String value) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("value", value);
        return data;
    }

    private static String repeat(char c, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            builder.append(c);
        }
        return builder.toString();
    }

    private static Object callApi(NeuralComputerApi api, String method, Object... args) throws Exception {
        int index = Arrays.asList(api.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            return null;
        }
        Object[] result = api.callMethod(null, index, args);
        return result != null && result.length > 0 ? result[0] : null;
    }

    private static Object callModule(ILuaObject object, String method, Object... args) throws Exception {
        int index = Arrays.asList(object.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            throw new IllegalArgumentException("Missing method " + method);
        }
        Object result = object.callMethodResult(null, index, args);
        if (result instanceof Object[]) {
            Object[] values = (Object[]) result;
            return values.length == 0 ? null : values[0];
        }
        return result;
    }

    private static boolean throwsLuaException(ILuaObject object, String method, Object... args) {
        try {
            callModule(object, method, args);
            return false;
        } catch (LuaException e) {
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static final class K0ModuleDefinition implements NeuralModuleDefinition {

        private final String id;
        private final List<K0ModuleTarget> targets = new ArrayList<>();

        private K0ModuleDefinition(String id) {
            this.id = id;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public boolean isSupported(NeuralModuleContext context) {
            return context != null && context.isActive();
        }

        @Override
        public Object createTarget(NeuralModuleContext context) {
            K0ModuleTarget target = new K0ModuleTarget(this, context);
            targets.add(target);
            return target;
        }
    }

    private static final class K0ModuleTarget implements NeuralModuleLifecycle {

        private final NeuralModuleContext context;
        private int invalidationCount;
        private NeuralModuleInvalidationReason lastReason;

        private K0ModuleTarget(K0ModuleDefinition definition, NeuralModuleContext context) {
            this.context = context;
        }

        @Override
        public void onActivate(NeuralModuleContext activationContext) {}

        @Override
        public void onInvalidate(NeuralModuleContext invalidationContext, NeuralModuleInvalidationReason reason) {
            invalidationCount++;
            lastReason = reason;
        }
    }

    public static final class K0ModuleAdapter implements IPeripheralAdapter {

        @Override
        public String getSourceId() {
            return "fuzziperipherals_k0_gametest_module";
        }

        @Override
        public Class<?> getTargetClass() {
            return K0ModuleTarget.class;
        }

        @ScriptCallable(
            name = "ping",
            description = "Return a deterministic pong containing the module id.",
            returnTypes = { ReturnType.STRING })
        public String ping(K0ModuleTarget target) {
            return "pong:" + target.context.getModuleId();
        }

        @ScriptCallable(
            name = "getComputerId",
            description = "Return the calling computer id from the attached computer.",
            returnTypes = { ReturnType.NUMBER })
        public int getComputerId(K0ModuleTarget target, @Env("computer") IComputerAccess computer) {
            return computer == null ? -1 : computer.getID();
        }

        @ScriptCallable(
            name = "describeContext",
            description = "Return deterministic module host, owner, computer and world identity.",
            returnTypes = { ReturnType.TABLE })
        public Map<String, Object> describeContext(K0ModuleTarget target) {
            NeuralModuleContext context = target.context;
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("module", context.getModuleId());
            info.put(
                "host",
                context.getHost() == null ? null
                    : context.getHost()
                        .getHostId());
            info.put("owner", context.getOwner());
            info.put("ownerId", context.getOwnerId());
            info.put(
                "computerId",
                context.getComputer() == null ? -1
                    : context.getComputer()
                        .getID());
            info.put("world", context.getWorld() == null ? null : context.getWorld().provider.dimensionId);
            return info;
        }

        @ScriptCallable(
            name = "readData",
            description = "Read the bounded module data value.",
            returnTypes = { ReturnType.STRING })
        public String readData(K0ModuleTarget target) {
            NBTTagCompound data = target.context.getData();
            return data == null ? null : data.getString("value");
        }

        @ScriptCallable(
            name = "writeData",
            description = "Write a bounded module data value to the item NBT.",
            returnTypes = { ReturnType.BOOLEAN })
        public boolean writeData(K0ModuleTarget target,
            @Arg(name = "value", description = "Value to store.") String value) {
            NBTTagCompound data = new NBTTagCompound();
            data.setString("value", value);
            return target.context.setData(data);
        }
    }

    private static final class StubComputerAccess implements IComputerAccess {

        private final int id;

        private StubComputerAccess(int id) {
            this.id = id;
        }

        @Override
        public String mount(String name, IMount mount) {
            return name;
        }

        @Override
        public String mount(String name, IMount mount, String location) {
            return location;
        }

        @Override
        public String mountWritable(String name, IWritableMount mount) {
            return name;
        }

        @Override
        public String mountWritable(String name, IWritableMount mount, String location) {
            return location;
        }

        @Override
        public void unmount(String location) {}

        @Override
        public int getID() {
            return id;
        }

        @Override
        public void queueEvent(String event, Object[] args) {}

        @Override
        public String getAttachmentName() {
            return "k0-neural-module-test";
        }
    }
}
