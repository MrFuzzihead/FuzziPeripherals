package com.mrfuzzihead.fuzziperipherals.core.generic;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntityNote;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

/**
 * Stateful access to the vanilla note block.
 *
 * <p>
 * CC's speaker already owns arbitrary sound playback, so this adapter keeps the vanilla note block's
 * instrument/note model: the note is stored on the block, the instrument comes from the block below it,
 * and playing uses vanilla's block event, including the "air above" rule. The numeric and string
 * instrument methods follow Plethora/AdvancedPeripherals; the note setters and aliases cover
 * OpenPeripheral-Integration and Peripherals++ migrations.
 * </p>
 */
@Asynchronous
@PeripheralTypeId("note_block")
@FeatureGroup("fuzziperipherals-vanilla-note-block")
public final class NoteBlockAdapter implements IPeripheralAdapter {

    private static final String[] INSTRUMENTS = new String[] { "harp", "basedrum", "snare", "hat", "bass" };

    @Override
    public Class<?> getTargetClass() {
        return TileEntityNote.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_vanilla_note_block";
    }

    @Override
    public Set<String> getAdditionalTypes() {
        Set<String> types = new LinkedHashSet<>();
        types.add("noteBlock");
        return types;
    }

    @ScriptCallable(
        name = "getNote",
        description = "Get the stored note, from 0 to 24.",
        returnTypes = { ReturnType.NUMBER })
    public int getNote(TileEntityNote noteBlock) {
        return noteBlock.note;
    }

    @ScriptCallable(
        name = "setNote",
        description = "Set the stored note, from 0 to 24. Returns false when a Forge note-change handler cancels it.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setNote(TileEntityNote noteBlock, @Arg(name = "note", description = "Note from 0 to 24.") int note)
        throws LuaException {
        if (note < 0 || note > 24) {
            throw new LuaException("Note must be between 0 and 24");
        }
        World world = noteBlock.getWorldObj();
        if (world == null || world.isRemote) {
            return false;
        }
        byte oldNote = noteBlock.note;
        if (oldNote == (byte) note) {
            return true;
        }
        noteBlock.note = (byte) note;
        if (!ForgeHooks.onNoteChange(noteBlock, oldNote)) {
            return false;
        }
        noteBlock.markDirty();
        return true;
    }

    @ScriptCallable(
        name = "changeNote",
        description = "Advance the stored note by one, wrapping from 24 back to 0.",
        returnTypes = { ReturnType.NUMBER })
    public int changeNote(TileEntityNote noteBlock) {
        World world = noteBlock.getWorldObj();
        if (world != null && !world.isRemote) {
            noteBlock.changePitch();
        }
        return noteBlock.note;
    }

    @ScriptCallable(
        name = "getInstrumentId",
        description = "Get the vanilla instrument id from the block below: 0 harp, 1 basedrum, 2 snare, 3 hat, 4 bass.",
        returnTypes = { ReturnType.NUMBER })
    public int getInstrumentId(TileEntityNote noteBlock) {
        World world = noteBlock.getWorldObj();
        if (world == null) {
            return 0;
        }
        Material material = world.getBlock(noteBlock.xCoord, noteBlock.yCoord - 1, noteBlock.zCoord)
            .getMaterial();
        if (material == Material.rock) {
            return 1;
        }
        if (material == Material.sand) {
            return 2;
        }
        if (material == Material.glass) {
            return 3;
        }
        if (material == Material.wood) {
            return 4;
        }
        return 0;
    }

    @ScriptCallable(
        name = "getInstrument",
        description = "Get the vanilla instrument name from the block below: harp, basedrum, snare, hat or bass.",
        returnTypes = { ReturnType.STRING })
    public String getInstrument(TileEntityNote noteBlock) {
        return INSTRUMENTS[getInstrumentId(noteBlock)];
    }

    @ScriptCallable(
        name = "playNote",
        description = "Play the stored note with the vanilla instrument. Returns false when the block above is not air.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean playNote(TileEntityNote noteBlock) {
        World world = noteBlock.getWorldObj();
        if (world == null || world.isRemote) {
            return false;
        }
        if (world.getBlock(noteBlock.xCoord, noteBlock.yCoord + 1, noteBlock.zCoord)
            .getMaterial() != Material.air) {
            return false;
        }
        noteBlock.triggerNote(world, noteBlock.xCoord, noteBlock.yCoord, noteBlock.zCoord);
        return true;
    }

    @ScriptCallable(
        name = "setPitch",
        description = "OpenPeripheral-compatible alias for setNote(note).",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setPitch(TileEntityNote noteBlock, @Arg(name = "note", description = "Note from 0 to 24.") int note)
        throws LuaException {
        return setNote(noteBlock, note);
    }

    @ScriptCallable(
        name = "incrementPitch",
        description = "OpenPeripheral-compatible alias for changeNote().",
        returnTypes = { ReturnType.NUMBER })
    public int incrementPitch(TileEntityNote noteBlock) {
        return changeNote(noteBlock);
    }

    @ScriptCallable(
        name = "triggerNote",
        description = "OpenPeripheral-compatible alias for playNote().",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean triggerNote(TileEntityNote noteBlock) {
        return playNote(noteBlock);
    }
}
