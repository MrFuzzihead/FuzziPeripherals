package com.mrfuzzihead.fuzziperipherals.content.cofh;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.thermaldynamics.block.Attachment;
import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import cofh.thermaldynamics.duct.attachments.filter.FilterLogic;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import cofh.thermaldynamics.duct.attachments.servo.ServoItem;

/** Read-only Thermal Dynamics duct connections, attachments and filters. */
@Asynchronous
@PeripheralTypeId("thermal_duct")
@FeatureGroup("fuzziperipherals-cofh")
public final class ThermalDuctAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileTDBase.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thermal_duct";
    }

    @ScriptCallable(name = "getDuctType", description = "Duct transfer type.", returnTypes = { ReturnType.STRING })
    public String getDuctType(TileTDBase duct) {
        return duct.getDuctType() == null || duct.getDuctType().ductType == null ? ""
            : duct.getDuctType().ductType.name();
    }

    @ScriptCallable(name = "getDuctName", description = "Duct unlocalized name.", returnTypes = { ReturnType.STRING })
    public String getDuctName(TileTDBase duct) {
        return duct.getDuctType() == null ? "" : duct.getDuctType().unlocalizedName;
    }

    @ScriptCallable(name = "getPathWeight", description = "Duct path weight.", returnTypes = { ReturnType.NUMBER })
    public int getPathWeight(TileTDBase duct) {
        return duct.getDuctType() == null ? 0 : duct.getDuctType().pathWeight;
    }

    @ScriptCallable(
        name = "isInput",
        description = "Whether the duct is an input.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isInput(TileTDBase duct) {
        return duct.isInput;
    }

    @ScriptCallable(
        name = "isOutput",
        description = "Whether the duct is an output.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isOutput(TileTDBase duct) {
        return duct.isOutput;
    }

    @ScriptCallable(name = "isNode", description = "Whether the duct is a node.", returnTypes = { ReturnType.BOOLEAN })
    public boolean isNode(TileTDBase duct) {
        return duct.isNode;
    }

    @ScriptCallable(
        name = "getConnection",
        description = "Connection and neighbor type on one side.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getConnection(TileTDBase duct, @Arg(name = "side", description = "Side 0-5.") int side) {
        Map<Object, Object> result = new LinkedHashMap<>();
        if (side < 0 || side >= 6) {
            return result;
        }
        result.put("connected", duct.isSideConnected((byte) side));
        result.put("blocked", duct.isBlockedSide(side));
        if (duct.connectionTypes != null && side < duct.connectionTypes.length && duct.connectionTypes[side] != null) {
            result.put("connection", duct.connectionTypes[side].name());
        }
        if (duct.neighborTypes != null && side < duct.neighborTypes.length && duct.neighborTypes[side] != null) {
            result.put("neighbor", duct.neighborTypes[side].name());
        }
        return result;
    }

    @ScriptCallable(
        name = "getAttachments",
        description = "Attachment summaries, optionally limited to one side.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getAttachments(TileTDBase duct,
        @Optionals @Arg(name = "side", description = "Optional side 0-5.") Integer side) {
        List<Map<Object, Object>> result = new ArrayList<>();
        if (duct.attachments == null) {
            return result;
        }
        for (int i = 0; i < duct.attachments.length; i++) {
            if (side != null && side != i) {
                continue;
            }
            Attachment attachment = duct.attachments[i];
            if (attachment != null) {
                result.add(describeAttachment(attachment, i));
            }
        }
        return result;
    }

    private static Map<Object, Object> describeAttachment(Attachment attachment, int side) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("side", side);
        result.put("name", attachment.getName());
        result.put("id", attachment.getId());
        result.put("slots", attachment.getInvSlotCount());
        result.put("redstoneOutput", attachment.getRSOutput());
        if (attachment instanceof Relay) {
            Relay relay = (Relay) attachment;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("type", relay.type);
            data.put("powerLevel", relay.powerLevel);
            data.put("invert", relay.invert);
            data.put("threshold", relay.threshold);
            result.put("relay", data);
        }
        if (attachment instanceof ServoItem) {
            ServoItem servo = (ServoItem) attachment;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("speed", servo.getSpeed());
            data.put("maxRange", servo.getMaxRange());
            data.put("stuffed", servo.isStuffed());
            result.put("servo", data);
        }
        if (attachment instanceof ConnectionBase) {
            FilterLogic filter = ((ConnectionBase) attachment).getFilter();
            if (filter != null) {
                result.put("filter", describeFilter(filter));
            }
        }
        return result;
    }

    private static Map<Object, Object> describeFilter(FilterLogic filter) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("items", filter.getFilterStacks());
        result.put("maxStock", filter.getMaxStock());
        result.put("fluid", filter.isFluid());
        result.put("item", filter.isItem());
        List<Map<Object, Object>> flags = new ArrayList<>();
        for (int i = 0; i < filter.numFlags(); i++) {
            Map<Object, Object> flag = new LinkedHashMap<>();
            flag.put("name", filter.flagType(i));
            flag.put("value", filter.getFlag(i));
            flags.add(flag);
        }
        result.put("flags", flags);
        Map<Object, Object> levels = new LinkedHashMap<>();
        for (int i = 0; i < filter.getNumLevels(); i++) {
            levels.put(i + 1, filter.getLevel(i));
        }
        result.put("levels", levels);
        return result;
    }
}
