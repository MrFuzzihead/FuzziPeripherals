package com.mrfuzzihead.fuzziperipherals.core.converter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraftforge.fluids.FluidTankInfo;

import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;

import dan200.computercraft.api.lua.LuaException;

class LuaTypeConverterTest {

    private enum Colour {
        RED,
        DARK_BLUE
    }

    @Test
    void convertsScalarsStrictly() throws Exception {
        assertEquals(42, LuaTypeConverter.fromLua(42.0, int.class, "n", false));
        assertEquals(42L, LuaTypeConverter.fromLua(42.0, long.class, "n", false));
        assertEquals("x", LuaTypeConverter.fromLua("x", String.class, "s", false));
        assertEquals(Boolean.TRUE, LuaTypeConverter.fromLua(true, boolean.class, "b", false));
        assertThrows(LuaException.class, () -> LuaTypeConverter.fromLua(42.5, int.class, "n", false));
        assertThrows(LuaException.class, () -> LuaTypeConverter.fromLua("42", int.class, "n", false));
    }

    @Test
    void nullableNilIsOnlyAcceptedWhenDeclared() throws Exception {
        assertNull(LuaTypeConverter.fromLua(null, String.class, "s", true));
        assertThrows(LuaException.class, () -> LuaTypeConverter.fromLua(null, String.class, "s", false));
        assertThrows(LuaException.class, () -> LuaTypeConverter.fromLua(null, int.class, "n", false));
    }

    @Test
    void enumsAreCaseInsensitive() throws Exception {
        assertEquals(Colour.DARK_BLUE, LuaTypeConverter.fromLua("dark_blue", Colour.class, "c", false));
        assertEquals(Colour.RED, LuaTypeConverter.fromLua("RED", Colour.class, "c", false));
        assertThrows(LuaException.class, () -> LuaTypeConverter.fromLua("green", Colour.class, "c", false));
    }

    @Test
    void uuidsRoundTrip() throws Exception {
        UUID uuid = UUID.randomUUID();
        assertEquals(uuid, LuaTypeConverter.fromLua(uuid.toString(), UUID.class, "id", false));
        assertEquals(uuid.toString(), LuaTypeConverter.toLua(uuid));
    }

    @Test
    void toLuaTurnsIterablesIntoOneBasedTables() {
        Map<Object, Object> table = (Map<Object, Object>) LuaTypeConverter.toLua(Arrays.asList("a", "b"));
        assertEquals("a", table.get(1));
        assertEquals("b", table.get(2));

        Map<Object, Object> nested = new LinkedHashMap<>();
        nested.put("values", Arrays.asList(1, 2));
        Map<Object, Object> converted = (Map<Object, Object>) LuaTypeConverter.toLua(nested);
        assertEquals(1, ((Map<?, ?>) converted.get("values")).get(1));
    }

    @Test
    void collectionConversionAcceptsSequenceTables() throws Exception {
        Map<Object, Object> lua = new LinkedHashMap<>();
        lua.put(1.0, "a");
        lua.put(2.0, "b");
        List<?> list = (List<?>) LuaTypeConverter.fromLua(lua, List.class, "items", false);
        assertEquals(Arrays.asList("a", "b"), list);
    }

    @Test
    void convertsProfilesAndTanks() {
        UUID id = UUID.randomUUID();
        GameProfile profile = new GameProfile(id, "Tester");
        Map<Object, Object> convertedProfile = (Map<Object, Object>) LuaTypeConverter.toLua(profile);
        assertEquals(id.toString(), convertedProfile.get("id"));
        assertEquals("Tester", convertedProfile.get("name"));

        FluidTankInfo tank = new FluidTankInfo(null, 1000);
        Map<Object, Object> convertedTank = (Map<Object, Object>) LuaTypeConverter.toLua(tank);
        assertEquals(1000, convertedTank.get("capacity"));
        assertNull(convertedTank.get("fluid"));
    }

    @Test
    void recursionGuardStopsSelfReferentialTables() {
        Map<Object, Object> map = new LinkedHashMap<>();
        map.put("self", map);
        Map<Object, Object> converted = (Map<Object, Object>) LuaTypeConverter.toLua(map);
        assertNull(converted.get("self"));
    }

    @Test
    void typeNamesAreLuaFacing() {
        assertEquals("number", LuaTypeConverter.typeName(int.class));
        assertEquals("string", LuaTypeConverter.typeName(String.class));
        assertEquals("table", LuaTypeConverter.typeName(Map.class));
        assertEquals("string", LuaTypeConverter.typeName(Colour.class));
    }
}
