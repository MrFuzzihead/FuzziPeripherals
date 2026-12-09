package com.mrfuzzihead.fuzziperipherals.core.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Alias;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.MultipleReturn;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;
import com.mrfuzzihead.fuzziperipherals.core.doc.MethodDoc;

class MethodComposerTest {

    public static final class Target {
    }

    @PeripheralTypeId("sample")
    public static final class SampleAdapter implements IPeripheralAdapter {

        @Override
        public Class<?> getTargetClass() {
            return Target.class;
        }

        @Override
        public String getSourceId() {
            return "sample";
        }

        @ScriptCallable(name = "getSide", description = "side", returnTypes = { ReturnType.STRING })
        public String getSide(Target target, @Env("side") int side) {
            return "s" + side;
        }

        @ScriptCallable(returnTypes = { ReturnType.NUMBER })
        public int add(@Arg(name = "a") int a, @Arg(name = "b", isNullable = true) Integer b) {
            return b == null ? a : a + b;
        }

        @ScriptCallable(returnTypes = { ReturnType.STRING })
        public String optional(@Arg(name = "first") String first, @Optionals @Arg(name = "second") String second) {
            return first + (second == null ? "" : second);
        }
    }

    public static final class DuplicateAdapter implements IPeripheralAdapter {

        @Override
        public Class<?> getTargetClass() {
            return Target.class;
        }

        @Override
        public String getSourceId() {
            return "duplicate";
        }

        @ScriptCallable(name = "same")
        public String first() {
            return "a";
        }

        @ScriptCallable(name = "same")
        public String second() {
            return "b";
        }
    }

    public static final class AliasAdapter implements IPeripheralAdapter {

        @Override
        public Class<?> getTargetClass() {
            return Target.class;
        }

        @Override
        public String getSourceId() {
            return "alias";
        }

        @ScriptCallable(name = "primary", returnTypes = { ReturnType.STRING })
        @Alias({ "alternate", "legacy" })
        public String primary() {
            return "value";
        }

        @ScriptCallable(returnTypes = { ReturnType.STRING, ReturnType.STRING })
        @MultipleReturn
        public List<String> many() {
            return Arrays.asList("one", "two");
        }

        @ScriptCallable(returnTypes = { ReturnType.NUMBER, ReturnType.NUMBER })
        @MultipleReturn
        public int[] manyPrimitive() {
            return new int[] { 3, 4 };
        }
    }

    public static final class GroupedAdapter implements IPeripheralAdapter {

        @Override
        public Class<?> getTargetClass() {
            return Target.class;
        }

        @Override
        public String getSourceId() {
            return "grouped";
        }

        @ScriptCallable
        @FeatureGroup("test.disabled")
        public String grouped() {
            return "grouped";
        }

        @ScriptCallable
        public String always() {
            return "always";
        }
    }

    public static final class EmptyAdapter implements IPeripheralAdapter {

        @Override
        public Class<?> getTargetClass() {
            return Target.class;
        }

        @Override
        public String getSourceId() {
            return "empty";
        }
    }

    @Test
    void composesMethodsInStableSortedOrder() {
        ComposedAdapter composed = MethodComposer.compose(new SampleAdapter());
        assertEquals("sample", composed.getSourceId());
        assertEquals("sample", composed.getType());
        assertEquals(
            Arrays.asList("add", "getSide", "optional"),
            Arrays.asList(
                composed.getMethods()
                    .getNames()));
        assertEquals(
            3,
            composed.getDocs()
                .size());
    }

    @Test
    void documentsArgumentsAndReturns() {
        ComposedAdapter composed = MethodComposer.compose(new SampleAdapter());
        MethodDoc side = findDoc(composed, "getSide");
        assertTrue(
            side.getArgs()
                .isEmpty());
        assertEquals(Arrays.asList("string"), side.getReturnTypes());
        assertEquals("side", side.getDescription());

        MethodDoc add = findDoc(composed, "add");
        assertEquals(
            2,
            add.getArgs()
                .size());
        assertEquals(
            "a",
            add.getArgs()
                .get(0)
                .getName());
        assertFalse(
            add.getArgs()
                .get(0)
                .isOptional());
        assertTrue(
            add.getArgs()
                .get(1)
                .isOptional());
        assertEquals(
            "number",
            add.getArgs()
                .get(0)
                .getType());

        MethodDoc optional = findDoc(composed, "optional");
        assertFalse(
            optional.getArgs()
                .get(0)
                .isOptional());
        assertTrue(
            optional.getArgs()
                .get(1)
                .isOptional());
    }

    @Test
    void duplicateLuaNamesAreRejectedAtComposition() {
        assertThrows(AdapterCompositionException.class, () -> MethodComposer.compose(new DuplicateAdapter()));
    }

    @Test
    void adapterWithoutCallableMethodsIsRejected() {
        assertThrows(AdapterCompositionException.class, () -> MethodComposer.compose(new EmptyAdapter()));
    }

    @Test
    void invokesTargetAndEnvBindings() throws Exception {
        ComposedAdapter composed = MethodComposer.compose(new SampleAdapter());
        IndexedMethodMap methods = composed.getMethods();
        LuaMethod getSide = methods.get(methods.indexOf("getSide"));
        assertNotNull(getSide);
        Object[] result = getSide.invoke(new InvocationContext(null, null, new Target(), 3), new Object[0]);
        assertEquals("s3", result[0]);
    }

    @Test
    void invokesOptionalArguments() throws Exception {
        ComposedAdapter composed = MethodComposer.compose(new SampleAdapter());
        IndexedMethodMap methods = composed.getMethods();
        LuaMethod optional = methods.get(methods.indexOf("optional"));

        assertEquals(
            "ab",
            optional.invoke(new InvocationContext(null, null, new Target(), 0), new Object[] { "a", "b" })[0]);
        assertEquals("a", optional.invoke(new InvocationContext(null, null, new Target(), 0), new Object[] { "a" })[0]);
    }

    @Test
    void expandsAliasesAndMultipleReturns() throws Exception {
        ComposedAdapter composed = MethodComposer.compose(new AliasAdapter());
        assertEquals(
            Arrays.asList("alternate", "legacy", "many", "manyPrimitive", "primary"),
            Arrays.asList(
                composed.getMethods()
                    .getNames()));
        assertEquals(
            5,
            composed.getDocs()
                .size());
        LuaMethod many = composed.getMethods()
            .get(
                composed.getMethods()
                    .indexOf("many"));
        Object[] values = many.invoke(new InvocationContext(null, null, new Target(), 0), new Object[0]);
        assertEquals(Arrays.asList("one", "two"), Arrays.asList(values));
        LuaMethod primitive = composed.getMethods()
            .get(
                composed.getMethods()
                    .indexOf("manyPrimitive"));
        Object[] primitiveValues = primitive.invoke(new InvocationContext(null, null, new Target(), 0), new Object[0]);
        assertEquals(Arrays.asList(3, 4), Arrays.asList(primitiveValues));
    }

    @Test
    void filtersDisabledFeatureGroups() {
        FeatureGroups.reload(new String[] { "test.disabled:ComputerCraft" });
        try {
            ComposedAdapter composed = MethodComposer.compose(new GroupedAdapter());
            assertEquals(
                Collections.singletonList("always"),
                Arrays.asList(
                    composed.getMethods()
                        .getNames()));
        } finally {
            FeatureGroups.clear();
        }
    }

    private static MethodDoc findDoc(ComposedAdapter composed, String name) {
        List<MethodDoc> docs = composed.getDocs();
        for (MethodDoc doc : docs) {
            if (doc.getName()
                .equals(name)) {
                return doc;
            }
        }
        throw new AssertionError("No doc for " + name);
    }
}
