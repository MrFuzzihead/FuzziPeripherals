package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.core.doc.DocRegistry;
import com.mrfuzzihead.fuzziperipherals.core.doc.MethodDoc;
import com.mrfuzzihead.fuzziperipherals.core.util.MainThread;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.AttachedComputerSet;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralTargeted;

/**
 * The adapter engine's {@link IPeripheral}: it presents the composed methods of one or more adapters for one target
 * object.
 *
 * <p>
 * The object is cheap and disposable. It is rebuilt per resolution, and {@link #equals(IPeripheral)} compares the
 * target, the type and the visible method set so ComputerCraft keeps its existing attachment while the method set is
 * unchanged. The method array is cached at construction, as {@code PeripheralWrapper} caches it at attach.
 * </p>
 */
public final class AdapterPeripheral implements IPeripheral, IPeripheralTargeted {

    private static final String DOCS_METHOD = "getAdvancedMethodsData";
    private static volatile IMount docsMount;
    private static volatile boolean docsMountTried;

    private final Object target;
    private final int side;
    private final String type;
    private final String[] additionalTypes;
    private final String[] methodNames;
    private final List<LuaMethod> methods;
    private final List<MethodDoc> docs;
    private final List<com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter> adapterInstances;
    private final boolean docsEnabled;
    private final AttachedComputerSet computers = new AttachedComputerSet();
    private final Map<IComputerAccess, String> mounts = new ConcurrentHashMap<>();

    public AdapterPeripheral(List<ComposedAdapter> adapters, Object target, int side) {
        if (adapters.isEmpty()) {
            throw new AdapterCompositionException("AdapterPeripheral needs at least one adapter");
        }
        this.target = target;
        this.side = side;
        this.type = adapters.get(0)
            .getType();

        Set<String> extraTypes = new LinkedHashSet<>();
        Map<String, LuaMethod> byName = new LinkedHashMap<>();
        List<MethodDoc> allDocs = new ArrayList<>();
        List<com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter> adapterInstances = new ArrayList<>();

        for (ComposedAdapter adapter : adapters) {
            if (!adapter.getType()
                .equals(type)) {
                extraTypes.add(adapter.getType());
            }
            extraTypes.addAll(adapter.getAdditionalTypes());
            adapterInstances.add(adapter.getAdapter());
            for (String methodName : adapter.getMethods()
                .getNames()) {
                if (DOCS_METHOD.equals(methodName)) {
                    throw new AdapterCompositionException(
                        "Adapter " + adapter.getSourceId() + " declares the reserved method '" + DOCS_METHOD + "'");
                }
                LuaMethod previous = byName.put(
                    methodName,
                    adapter.getMethods()
                        .get(
                            adapter.getMethods()
                                .indexOf(methodName)));
                if (previous != null) {
                    throw new AdapterCompositionException(
                        "Two adapters for " + target.getClass()
                            .getName()
                            + " expose method '"
                            + methodName
                            + "' ("
                            + previous.getSourceId()
                            + " and "
                            + adapter.getSourceId()
                            + "); rename one in the adapter, do not catch the collision");
                }
            }
            allDocs.addAll(adapter.getDocs());
        }

        List<String> names = new ArrayList<>(byName.keySet());
        Collections.sort(names);
        this.docsEnabled = Config.docsEnabled;
        this.methods = new ArrayList<>(names.size());
        for (String name : names) {
            methods.add(byName.get(name));
        }
        if (docsEnabled) {
            names.add(DOCS_METHOD);
        }
        this.methodNames = names.toArray(new String[0]);

        this.additionalTypes = extraTypes.toArray(new String[0]);
        this.docs = Collections.unmodifiableList(allDocs);
        this.adapterInstances = Collections.unmodifiableList(adapterInstances);
    }

    @Override
    public String getType() {
        return type;
    }

    @Override
    public Set<String> getAdditionalTypes() {
        Set<String> result = new LinkedHashSet<>();
        Collections.addAll(result, additionalTypes);
        return result;
    }

    @Override
    public String[] getMethodNames() {
        return methodNames;
    }

    @Override
    public Object callMethodResult(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        if (method < 0 || method >= methodNames.length) {
            throw new LuaException("No such method index " + method);
        }
        if (docsEnabled && DOCS_METHOD.equals(methodNames[method])) {
            return new Object[] { DocRegistry.toLua(docs) };
        }

        LuaMethod luaMethod = methods.get(method);
        InvocationContext invocation = new InvocationContext(computer, context, target, side);
        if (luaMethod.isAsynchronous() && context != null) {
            final Object[] callArgs = args == null ? new Object[0] : args;
            return MainThread.execute(context, new ILuaTask() {

                @Override
                public Object[] execute() throws LuaException {
                    try {
                        return luaMethod.invoke(invocation, callArgs);
                    } catch (InterruptedException e) {
                        Thread.currentThread()
                            .interrupt();
                        throw new LuaException("Interrupted");
                    }
                }
            });
        }
        return luaMethod.invoke(invocation, args == null ? new Object[0] : args);
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        Object result = callMethodResult(computer, context, method, args);
        if (result instanceof Object[]) {
            return (Object[]) result;
        }
        if (result instanceof MethodResult) {
            // The legacy bridge recognises a single-element MethodResult sentinel. GenericCombinedPeripheral
            // dispatches through callMethod, so async methods have to keep this shape.
            return new Object[] { result };
        }
        return new Object[] { result };
    }

    @Override
    public void attach(IComputerAccess computer) {
        for (com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter adapter : adapterInstances) {
            adapter.attach(target, computer);
        }
        computers.add(computer);
        if (!docsEnabled) {
            return;
        }
        IMount mount = docsMount();
        if (mount != null) {
            try {
                String location = computer.mount("fuzzip", mount);
                if (location != null) {
                    mounts.put(computer, location);
                }
            } catch (RuntimeException ignored) {
                // A detach can race an attach; mounting docs is optional.
            }
        }
    }

    @Override
    public void detach(IComputerAccess computer) {
        for (com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter adapter : adapterInstances) {
            adapter.detach(target, computer);
        }
        String location = mounts.remove(computer);
        if (location != null) {
            try {
                // Do not call getAttachmentName here: it throws once the computer is detached.
                computer.unmount(location);
            } catch (RuntimeException ignored) {
                // The filesystem may already be gone during shutdown.
            }
        }
        computers.remove(computer);
    }

    @Override
    public boolean equals(IPeripheral other) {
        if (!(other instanceof AdapterPeripheral)) {
            return false;
        }
        AdapterPeripheral that = (AdapterPeripheral) other;
        return that.target == this.target && that.type.equals(this.type)
            && java.util.Arrays.equals(that.methodNames, this.methodNames)
            && java.util.Arrays.equals(that.additionalTypes, this.additionalTypes);
    }

    @Override
    public Object getTarget() {
        return target;
    }

    private static IMount docsMount() {
        if (!docsMountTried) {
            synchronized (AdapterPeripheral.class) {
                if (!docsMountTried) {
                    docsMount = ComputerCraftAPI.createResourceMount(FuzziPeripherals.class, "fuzziperipherals", "lua");
                    docsMountTried = true;
                }
            }
        }
        return docsMount;
    }
}
