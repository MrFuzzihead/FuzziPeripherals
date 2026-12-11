package com.mrfuzzihead.fuzziperipherals.content.enderstorage;

import java.util.Locale;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Alias;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.MultipleReturn;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import codechicken.enderstorage.common.TileFrequencyOwner;
import dan200.computercraft.api.lua.LuaException;

/** EnderStorage chest/tank frequency and colour access, compatible with OpenPeripheral. */
@PeripheralTypeId("ender_frequency")
@FeatureGroup("fuzziperipherals-enderstorage")
public final class EnderStorageFrequencyAdapter implements IPeripheralAdapter {

    private static final String[] COLOR_NAMES = new String[] { "white", "orange", "magenta", "light_blue", "yellow",
        "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black" };

    @Override
    public Class<?> getTargetClass() {
        return TileFrequencyOwner.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_enderstorage_frequency";
    }

    @ScriptCallable(name = "getFrequency", description = "EnderStorage frequency.", returnTypes = { ReturnType.NUMBER })
    public int getFrequency(TileFrequencyOwner owner) {
        return owner.freq;
    }

    @ScriptCallable(
        name = "setFrequency",
        description = "Set the EnderStorage frequency.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setFrequency(TileFrequencyOwner owner,
        @Arg(name = "frequency", description = "Frequency from 0 to 4095.") int frequency) throws LuaException {
        checkFrequency(frequency);
        owner.setFreq(frequency);
        return true;
    }

    @MultipleReturn
    @Alias("getColours")
    @ScriptCallable(
        name = "getColors",
        description = "Get the three ComputerCraft colour bitmasks.",
        returnTypes = { ReturnType.NUMBER, ReturnType.NUMBER, ReturnType.NUMBER })
    public int[] getColors(TileFrequencyOwner owner) {
        return new int[] { 1 << (owner.freq >> 8 & 0xF), 1 << (owner.freq >> 4 & 0xF), 1 << (owner.freq & 0xF) };
    }

    @MultipleReturn
    @ScriptCallable(
        name = "getColorNames",
        description = "Get the three EnderStorage colour names.",
        returnTypes = { ReturnType.STRING, ReturnType.STRING, ReturnType.STRING })
    public String[] getColorNames(TileFrequencyOwner owner) {
        return new String[] { COLOR_NAMES[owner.freq >> 8 & 0xF], COLOR_NAMES[owner.freq >> 4 & 0xF],
            COLOR_NAMES[owner.freq & 0xF] };
    }

    @Alias("setColours")
    @ScriptCallable(
        name = "setColors",
        description = "Set the three ComputerCraft colour bitmasks.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setColors(TileFrequencyOwner owner,
        @Arg(name = "left", description = "First ComputerCraft colour bitmask.") int left,
        @Arg(name = "middle", description = "Second ComputerCraft colour bitmask.") int middle,
        @Arg(name = "right", description = "Third ComputerCraft colour bitmask.") int right) throws LuaException {
        return setFrequency(owner, frequency(colorIndex(left), colorIndex(middle), colorIndex(right)));
    }

    @ScriptCallable(
        name = "setColorNames",
        description = "Set the three EnderStorage colour names.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setColorNames(TileFrequencyOwner owner,
        @Arg(name = "left", description = "First colour name.") String left,
        @Arg(name = "middle", description = "Second colour name.") String middle,
        @Arg(name = "right", description = "Third colour name.") String right) throws LuaException {
        return setFrequency(owner, frequency(colorIndex(left), colorIndex(middle), colorIndex(right)));
    }

    static int frequency(int left, int middle, int right) {
        return ((left & 0xF) << 8) | ((middle & 0xF) << 4) | (right & 0xF);
    }

    static int colorIndex(int bitmask) throws LuaException {
        if (bitmask <= 0 || bitmask > 1 << 15 || (bitmask & (bitmask - 1)) != 0) {
            throw new LuaException("Expected a ComputerCraft colour bitmask, got " + bitmask);
        }
        return Integer.numberOfTrailingZeros(bitmask);
    }

    static int colorIndex(String name) throws LuaException {
        if (name == null) {
            throw new LuaException("Colour name must not be nil");
        }
        String normalized = name.trim()
            .toLowerCase(Locale.ENGLISH)
            .replace("_", "")
            .replace(" ", "");
        for (int i = 0; i < COLOR_NAMES.length; i++) {
            if (COLOR_NAMES[i].replace("_", "")
                .equals(normalized)) {
                return i;
            }
        }
        throw new LuaException("Unknown EnderStorage colour '" + name + "'");
    }

    private static void checkFrequency(int frequency) throws LuaException {
        if (frequency < 0 || frequency > 0xFFF) {
            throw new LuaException("Frequency must be between 0 and 4095");
        }
    }
}
