package com.mrfuzzihead.fuzziperipherals.core.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IPeripheralTargeted;

class AdapterPeripheralTest {

    private static AdapterPeripheral peripheral() {
        ComposedAdapter composed = MethodComposer.compose(new MethodComposerTest.SampleAdapter());
        return new AdapterPeripheral(Collections.singletonList(composed), new MethodComposerTest.Target(), 4);
    }

    @Test
    void exposesComposedMethodsPlusDocs() {
        AdapterPeripheral peripheral = peripheral();
        List<String> names = Arrays.asList(peripheral.getMethodNames());
        assertTrue(names.contains("getSide"));
        assertTrue(names.contains("add"));
        assertTrue(names.contains("optional"));
        assertTrue(names.contains("getAdvancedMethodsData"));
        assertEquals("sample", peripheral.getType());
        assertTrue(
            peripheral.getAdditionalTypes()
                .isEmpty());
    }

    @Test
    void dispatchesByIndexAndReturnsLuaValues() throws Exception {
        AdapterPeripheral peripheral = peripheral();
        List<String> names = Arrays.asList(peripheral.getMethodNames());

        Object[] side = peripheral.callMethod(null, null, names.indexOf("getSide"), new Object[0]);
        assertEquals("s4", side[0]);

        Object[] add = peripheral.callMethod(null, null, names.indexOf("add"), new Object[] { 2, 3 });
        assertEquals(5, add[0]);
    }

    @Test
    void docsTableContainsArgumentsAndReturnTypes() throws Exception {
        AdapterPeripheral peripheral = peripheral();
        int docsIndex = Arrays.asList(peripheral.getMethodNames())
            .indexOf("getAdvancedMethodsData");
        Object[] result = peripheral.callMethod(null, null, docsIndex, new Object[0]);
        Map<?, ?> docs = (Map<?, ?>) result[0];
        Map<?, ?> add = (Map<?, ?>) docs.get("add");
        assertNotNull(add);
        assertEquals("number", ((Map<?, ?>) add.get("returnTypes")).get(1));
        Map<?, ?> args = (Map<?, ?>) add.get("args");
        assertTrue(args.containsKey("a"));
    }

    @Test
    void equalityTracksTargetAndVisibleMethodSet() {
        ComposedAdapter composed = MethodComposer.compose(new MethodComposerTest.SampleAdapter());
        Object target = new MethodComposerTest.Target();
        AdapterPeripheral first = new AdapterPeripheral(Collections.singletonList(composed), target, 0);
        AdapterPeripheral second = new AdapterPeripheral(Collections.singletonList(composed), target, 5);
        AdapterPeripheral otherTarget = new AdapterPeripheral(
            Collections.singletonList(composed),
            new MethodComposerTest.Target(),
            0);

        assertTrue(first.equals(second));
        assertFalse(first.equals(otherTarget));
        assertTrue(first instanceof IPeripheralTargeted);
        assertEquals(target, first.getTarget());
    }

    @PeripheralTypeId("async")
    public static final class AsyncAdapter implements IPeripheralAdapter {

        @Override
        public Class<?> getTargetClass() {
            return MethodComposerTest.Target.class;
        }

        @Override
        public String getSourceId() {
            return "async";
        }

        @ScriptCallable(asynchronous = true, returnTypes = { ReturnType.STRING })
        public String waitForIt(MethodComposerTest.Target target) {
            return "done";
        }

        @ScriptCallable(name = "directWait", asynchronous = false, returnTypes = { ReturnType.STRING })
        public MethodResult directWait(MethodComposerTest.Target target) {
            return MethodResult.of("done");
        }
    }

    @Test
    void directMethodResultIsPreservedAsTheLegacySentinel() throws Exception {
        ComposedAdapter composed = MethodComposer.compose(new AsyncAdapter());
        AdapterPeripheral peripheral = new AdapterPeripheral(
            Collections.singletonList(composed),
            new MethodComposerTest.Target(),
            0);
        int index = Arrays.asList(peripheral.getMethodNames())
            .indexOf("directWait");
        Object[] result = peripheral.callMethod(null, null, index, new Object[0]);
        assertEquals(1, result.length);
        assertTrue(result[0] instanceof MethodResult);
    }

    @Test
    void asynchronousMethodsSuspendThroughTheMainThreadTask() throws Exception {
        ComposedAdapter composed = MethodComposer.compose(new AsyncAdapter());
        AdapterPeripheral peripheral = new AdapterPeripheral(
            Collections.singletonList(composed),
            new MethodComposerTest.Target(),
            0);
        ILuaContext context = mock(ILuaContext.class);
        MethodResult expected = MethodResult.of("done");
        when(context.executeMainThreadTask(any(ILuaTask.class))).thenReturn(expected);

        int index = Arrays.asList(peripheral.getMethodNames())
            .indexOf("waitForIt");
        Object result = peripheral.callMethodResult(null, context, index, new Object[0]);
        assertTrue(result instanceof MethodResult);
    }

}
