package com.mrfuzzihead.fuzziperipherals.core.doc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import org.junit.jupiter.api.Test;

class DocRegistryTest {

    @Test
    void buildsOpenPeripheralShapedTable() {
        MethodDoc method = new MethodDoc(
            "getSide",
            "side of the block",
            "test",
            "group",
            Collections.singletonList("string"),
            Collections.singletonList(new ArgDoc("side", "string", false, "the side")));

        Map<Object, Object> table = DocRegistry.toLua(Collections.singletonList(method));
        Map<?, ?> doc = (Map<?, ?>) table.get("getSide");
        assertEquals("side of the block", doc.get("description"));
        assertEquals("test", doc.get("source"));
        assertEquals("group", doc.get("featureGroup"));
        assertEquals("string", ((Map<?, ?>) doc.get("returnTypes")).get(1));
        assertTrue(((Map<?, ?>) doc.get("args")).containsKey("side"));
    }

    @Test
    void textFormIncludesArgsAndReturns() {
        MethodDoc method = new MethodDoc(
            "getSide",
            "side",
            "test",
            "",
            Collections.singletonList("string"),
            Arrays.asList(new ArgDoc("index", "number", true, "")));
        String line = DocRegistry.toLines("sample", Collections.singletonList(method))
            .get(1);
        assertTrue(line.contains("getSide(index: number?)"));
        assertTrue(line.contains("-> string"));
        assertTrue(line.contains("-- side"));
    }
}
