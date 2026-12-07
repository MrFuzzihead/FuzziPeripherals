package com.mrfuzzihead.fuzziperipherals.core.generic;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.tileentity.TileEntitySign;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

@Asynchronous
@PeripheralTypeId("sign")
@FeatureGroup("fuzziperipherals-vanilla")
public final class SignAdapter implements IPeripheralAdapter {

    private static final int LINES = 4;
    private static final int MAX_LINE_LENGTH = 15;

    @Override
    public Class<?> getTargetClass() {
        return TileEntitySign.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_vanilla_sign";
    }

    @ScriptCallable(
        name = "getLines",
        description = "Get the four sign lines as a 1-based table.",
        returnTypes = { ReturnType.TABLE })
    public Map<Integer, String> getLines(TileEntitySign sign) {
        Map<Integer, String> result = new LinkedHashMap<>();
        for (int i = 0; i < LINES; i++) {
            result.put(i + 1, sign.signText[i] == null ? "" : sign.signText[i]);
        }
        return result;
    }

    @ScriptCallable(name = "getLine", description = "Get one 1-based sign line.", returnTypes = { ReturnType.STRING })
    public String getLine(TileEntitySign sign, @Arg(name = "line", description = "Line from 1 to 4.") int line)
        throws LuaException {
        return sign.signText[checkLine(line)] == null ? "" : sign.signText[checkLine(line)];
    }

    @ScriptCallable(name = "setLine", description = "Set one 1-based sign line.", returnTypes = { ReturnType.BOOLEAN })
    public boolean setLine(TileEntitySign sign, @Arg(name = "line", description = "Line from 1 to 4.") int line,
        @Arg(name = "text", description = "Line text; longer text is truncated to 15 characters.") String text)
        throws LuaException {
        sign.signText[checkLine(line)] = clamp(text);
        sign.markDirty();
        return true;
    }

    @ScriptCallable(
        name = "setLines",
        description = "Set sign lines from a 1-based table.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setLines(TileEntitySign sign,
        @Arg(name = "lines", description = "Table of line number to text.") Map<Integer, String> lines)
        throws LuaException {
        for (int i = 0; i < LINES; i++) {
            String text = lines.get(i + 1);
            if (text != null) {
                sign.signText[i] = clamp(text);
            }
        }
        sign.markDirty();
        return true;
    }

    @ScriptCallable(
        name = "getText",
        description = "Get the sign text as newline-separated lines.",
        returnTypes = { ReturnType.STRING })
    public String getText(TileEntitySign sign) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < LINES; i++) {
            if (i > 0) {
                result.append('\n');
            }
            result.append(sign.signText[i] == null ? "" : sign.signText[i]);
        }
        return result.toString();
    }

    @ScriptCallable(
        name = "setText",
        description = "Set sign lines from newline-separated text.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setText(TileEntitySign sign,
        @Arg(name = "text", description = "Newline-separated sign text.") String text) {
        String[] lines = text.split("\\n", -1);
        for (int i = 0; i < LINES; i++) {
            sign.signText[i] = i < lines.length ? clamp(lines[i]) : "";
        }
        sign.markDirty();
        return true;
    }

    private static int checkLine(int line) throws LuaException {
        if (line < 1 || line > LINES) {
            throw new LuaException("line must be between 1 and " + LINES);
        }
        return line - 1;
    }

    private static String clamp(String text) {
        String value = text == null ? "" : text;
        return value.length() <= MAX_LINE_LENGTH ? value : value.substring(0, MAX_LINE_LENGTH);
    }
}
