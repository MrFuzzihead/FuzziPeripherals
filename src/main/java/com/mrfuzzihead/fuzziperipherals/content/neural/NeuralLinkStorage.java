package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.mrfuzzihead.fuzziperipherals.Config;

/**
 * Bounded schema-1 storage for the physical Neural Link module inside the module entry's data compound. Controller
 * data stores a list of remote endpoint links; endpoint data stores the single controller endpoint record. Missing data
 * is treated as empty, while unsupported or malformed containers remain inert so newer schemas are never overwritten.
 */
public final class NeuralLinkStorage {

    public static final int SCHEMA_VERSION = 1;
    public static final int MAX_ENDPOINTS_HARD_LIMIT = 32;
    public static final int MAX_LINK_NAME_LENGTH = 32;

    public static final String SCHEMA_TAG = "schema";
    public static final String LINKS_TAG = "links";
    public static final String ENDPOINT_TAG = "endpoint";

    private static final String LINK_ID_TAG = "linkId";
    private static final String ENDPOINT_UUID_TAG = "endpointUuid";
    private static final String ENDPOINT_HOST_ID_TAG = "endpointHostId";
    private static final String ENDPOINT_COMPUTER_ID_TAG = "endpointComputerId";
    private static final String NAME_TAG = "name";
    private static final String CONTROLLER_OWNER_TAG = "controllerOwner";
    private static final String CONTROLLER_HOST_ID_TAG = "controllerHostId";
    private static final String CONTROLLER_COMPUTER_ID_TAG = "controllerComputerId";

    private static final String DEFAULT_LINK_NAME = "Host";

    private NeuralLinkStorage() {}

    /** Immutable controller-side link record to one remote mob neural host endpoint. */
    public static final class LinkRecord {

        private final UUID linkId;
        private final UUID endpointUuid;
        private final UUID endpointHostId;
        private final int endpointComputerId;
        private final String name;

        public LinkRecord(UUID linkId, UUID endpointUuid, UUID endpointHostId, int endpointComputerId, String name) {
            this.linkId = linkId;
            this.endpointUuid = endpointUuid;
            this.endpointHostId = endpointHostId;
            this.endpointComputerId = endpointComputerId;
            this.name = name;
        }

        public UUID getLinkId() {
            return linkId;
        }

        public UUID getEndpointUuid() {
            return endpointUuid;
        }

        public UUID getEndpointHostId() {
            return endpointHostId;
        }

        public int getEndpointComputerId() {
            return endpointComputerId;
        }

        public String getName() {
            return name;
        }
    }

    /** Immutable endpoint-side record of the controller authorized to reach this mob host. */
    public static final class EndpointRecord {

        private final UUID linkId;
        private final UUID endpointHostId;
        private final UUID controllerOwner;
        private final UUID controllerHostId;
        private final int controllerComputerId;

        public EndpointRecord(UUID linkId, UUID endpointHostId, UUID controllerOwner, UUID controllerHostId,
            int controllerComputerId) {
            this.linkId = linkId;
            this.endpointHostId = endpointHostId;
            this.controllerOwner = controllerOwner;
            this.controllerHostId = controllerHostId;
            this.controllerComputerId = controllerComputerId;
        }

        public UUID getLinkId() {
            return linkId;
        }

        public UUID getEndpointHostId() {
            return endpointHostId;
        }

        public UUID getControllerOwner() {
            return controllerOwner;
        }

        public UUID getControllerHostId() {
            return controllerHostId;
        }

        public int getControllerComputerId() {
            return controllerComputerId;
        }
    }

    public static int maxEndpoints() {
        return Math.max(1, Math.min(MAX_ENDPOINTS_HARD_LIMIT, Config.neuralLinkMaxEndpoints));
    }

    public static boolean hasPhysicalModule(ItemStack neuralStack) {
        if (neuralStack == null) {
            return false;
        }
        ItemStack moduleStack = NeuralModuleStorage.getStack(neuralStack, NeuralLinkModuleDefinition.ID);
        return NeuralModuleItems.matchesModule(moduleStack, NeuralLinkModuleDefinition.ID);
    }

    public static List<LinkRecord> readLinks(ItemStack neuralStack) {
        if (!hasPhysicalModule(neuralStack)) {
            return new ArrayList<>();
        }
        return readLinks(NeuralModuleStorage.getData(neuralStack, NeuralLinkModuleDefinition.ID));
    }

    public static List<LinkRecord> readLinks(NBTTagCompound data) {
        List<LinkRecord> result = new ArrayList<>();
        if (!isSupportedLinksContainer(data)) {
            return result;
        }
        if (!data.hasKey(LINKS_TAG, 9)) {
            return result;
        }
        NBTTagList links = data.getTagList(LINKS_TAG, 10);
        int max = maxEndpoints();
        Set<UUID> seenLinkIds = new HashSet<>();
        Set<UUID> seenEndpointUuids = new HashSet<>();
        for (int i = 0; i < links.tagCount() && result.size() < max; i++) {
            LinkRecord record = parseLink(links.getCompoundTagAt(i));
            if (record == null) {
                continue;
            }
            if (seenLinkIds.contains(record.getLinkId()) || seenEndpointUuids.contains(record.getEndpointUuid())) {
                continue;
            }
            seenLinkIds.add(record.getLinkId());
            seenEndpointUuids.add(record.getEndpointUuid());
            result.add(record);
        }
        return result;
    }

    public static EndpointRecord readEndpoint(ItemStack neuralStack) {
        if (!hasPhysicalModule(neuralStack)) {
            return null;
        }
        return readEndpoint(NeuralModuleStorage.getData(neuralStack, NeuralLinkModuleDefinition.ID));
    }

    public static EndpointRecord readEndpoint(NBTTagCompound data) {
        if (!isSupportedEndpointContainer(data)) {
            return null;
        }
        if (!data.hasKey(ENDPOINT_TAG, 10)) {
            return null;
        }
        return parseEndpoint(data.getCompoundTag(ENDPOINT_TAG));
    }

    public static boolean writeLinks(ItemStack neuralStack, List<LinkRecord> links) {
        if (neuralStack == null || links == null || !hasPhysicalModule(neuralStack)) {
            return false;
        }
        NBTTagCompound existing = NeuralModuleStorage.getData(neuralStack, NeuralLinkModuleDefinition.ID);
        if (existing != null && !isSupportedLinksContainer(existing)) {
            return false;
        }
        if (links.isEmpty()) {
            return NeuralModuleStorage.setData(neuralStack, NeuralLinkModuleDefinition.ID, null);
        }
        NBTTagCompound encoded = encodeLinks(links);
        if (encoded == null) {
            return false;
        }
        return NeuralModuleStorage.setData(neuralStack, NeuralLinkModuleDefinition.ID, encoded);
    }

    public static boolean writeEndpoint(ItemStack neuralStack, EndpointRecord endpoint) {
        if (neuralStack == null || !hasPhysicalModule(neuralStack)) {
            return false;
        }
        NBTTagCompound existing = NeuralModuleStorage.getData(neuralStack, NeuralLinkModuleDefinition.ID);
        if (existing != null && !isSupportedEndpointContainer(existing)) {
            return false;
        }
        if (endpoint == null) {
            return NeuralModuleStorage.setData(neuralStack, NeuralLinkModuleDefinition.ID, null);
        }
        NBTTagCompound encoded = encodeEndpoint(endpoint);
        if (encoded == null) {
            return false;
        }
        return NeuralModuleStorage.setData(neuralStack, NeuralLinkModuleDefinition.ID, encoded);
    }

    /** Returns the schema-1 controller data compound, or null for empty/invalid input. */
    public static NBTTagCompound encodeLinks(List<LinkRecord> links) {
        if (links == null || links.isEmpty() || links.size() > maxEndpoints()) {
            return null;
        }
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger(SCHEMA_TAG, SCHEMA_VERSION);
        NBTTagList list = new NBTTagList();
        Set<UUID> seenLinkIds = new HashSet<>();
        Set<UUID> seenEndpointUuids = new HashSet<>();
        for (LinkRecord record : links) {
            String normalizedName = validateLink(record);
            if (normalizedName == null) {
                return null;
            }
            if (seenLinkIds.contains(record.getLinkId()) || seenEndpointUuids.contains(record.getEndpointUuid())) {
                return null;
            }
            seenLinkIds.add(record.getLinkId());
            seenEndpointUuids.add(record.getEndpointUuid());
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString(
                LINK_ID_TAG,
                record.getLinkId()
                    .toString());
            tag.setString(
                ENDPOINT_UUID_TAG,
                record.getEndpointUuid()
                    .toString());
            tag.setString(
                ENDPOINT_HOST_ID_TAG,
                record.getEndpointHostId()
                    .toString());
            tag.setInteger(ENDPOINT_COMPUTER_ID_TAG, record.getEndpointComputerId());
            tag.setString(NAME_TAG, normalizedName);
            list.appendTag(tag);
        }
        data.setTag(LINKS_TAG, list);
        return data;
    }

    /** Returns the schema-1 endpoint data compound, or null for null/invalid input. */
    public static NBTTagCompound encodeEndpoint(EndpointRecord endpoint) {
        if (endpoint == null || !isValidEndpoint(endpoint)) {
            return null;
        }
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger(SCHEMA_TAG, SCHEMA_VERSION);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(
            LINK_ID_TAG,
            endpoint.getLinkId()
                .toString());
        tag.setString(
            ENDPOINT_HOST_ID_TAG,
            endpoint.getEndpointHostId()
                .toString());
        tag.setString(
            CONTROLLER_OWNER_TAG,
            endpoint.getControllerOwner()
                .toString());
        tag.setString(
            CONTROLLER_HOST_ID_TAG,
            endpoint.getControllerHostId()
                .toString());
        tag.setInteger(CONTROLLER_COMPUTER_ID_TAG, endpoint.getControllerComputerId());
        data.setTag(ENDPOINT_TAG, tag);
        return data;
    }

    /** Returns a non-empty control-character-free display name, trimmed and capped at 32 characters. */
    public static String sanitizeLinkName(String raw) {
        if (raw == null) {
            return DEFAULT_LINK_NAME;
        }
        StringBuilder cleaned = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (!Character.isISOControl(c)) {
                cleaned.append(c);
            }
        }
        String trimmed = cleaned.toString()
            .trim();
        if (trimmed.isEmpty()) {
            return DEFAULT_LINK_NAME;
        }
        String truncated = trimmed.length() > MAX_LINK_NAME_LENGTH ? trimmed.substring(0, MAX_LINK_NAME_LENGTH)
            .trim() : trimmed;
        return truncated.isEmpty() ? DEFAULT_LINK_NAME : truncated;
    }

    private static boolean isSupportedLinksContainer(NBTTagCompound data) {
        if (!hasSchema1(data)) {
            return false;
        }
        return !data.hasKey(LINKS_TAG) || data.hasKey(LINKS_TAG, 9);
    }

    private static boolean isSupportedEndpointContainer(NBTTagCompound data) {
        if (!hasSchema1(data)) {
            return false;
        }
        return !data.hasKey(ENDPOINT_TAG) || data.hasKey(ENDPOINT_TAG, 10);
    }

    private static boolean hasSchema1(NBTTagCompound data) {
        return data != null && data.hasKey(SCHEMA_TAG, 3) && data.getInteger(SCHEMA_TAG) == SCHEMA_VERSION;
    }

    private static LinkRecord parseLink(NBTTagCompound tag) {
        if (tag == null) {
            return null;
        }
        UUID linkId = readUuid(tag, LINK_ID_TAG);
        UUID endpointUuid = readUuid(tag, ENDPOINT_UUID_TAG);
        UUID endpointHostId = readUuid(tag, ENDPOINT_HOST_ID_TAG);
        if (linkId == null || endpointUuid == null || endpointHostId == null) {
            return null;
        }
        if (!tag.hasKey(ENDPOINT_COMPUTER_ID_TAG, 3)) {
            return null;
        }
        int endpointComputerId = tag.getInteger(ENDPOINT_COMPUTER_ID_TAG);
        if (endpointComputerId <= 0) {
            return null;
        }
        if (!tag.hasKey(NAME_TAG, 8)) {
            return null;
        }
        String name = validateLinkName(tag.getString(NAME_TAG));
        if (name == null) {
            return null;
        }
        return new LinkRecord(linkId, endpointUuid, endpointHostId, endpointComputerId, name);
    }

    private static EndpointRecord parseEndpoint(NBTTagCompound tag) {
        if (tag == null) {
            return null;
        }
        UUID linkId = readUuid(tag, LINK_ID_TAG);
        UUID endpointHostId = readUuid(tag, ENDPOINT_HOST_ID_TAG);
        UUID controllerOwner = readUuid(tag, CONTROLLER_OWNER_TAG);
        UUID controllerHostId = readUuid(tag, CONTROLLER_HOST_ID_TAG);
        if (linkId == null || endpointHostId == null || controllerOwner == null || controllerHostId == null) {
            return null;
        }
        if (!tag.hasKey(CONTROLLER_COMPUTER_ID_TAG, 3)) {
            return null;
        }
        int controllerComputerId = tag.getInteger(CONTROLLER_COMPUTER_ID_TAG);
        if (controllerComputerId <= 0) {
            return null;
        }
        return new EndpointRecord(linkId, endpointHostId, controllerOwner, controllerHostId, controllerComputerId);
    }

    private static String validateLink(LinkRecord record) {
        if (record == null || record.getLinkId() == null
            || record.getEndpointUuid() == null
            || record.getEndpointHostId() == null
            || record.getEndpointComputerId() <= 0) {
            return null;
        }
        return validateLinkName(record.getName());
    }

    private static boolean isValidEndpoint(EndpointRecord record) {
        return record.getLinkId() != null && record.getEndpointHostId() != null
            && record.getControllerOwner() != null
            && record.getControllerHostId() != null
            && record.getControllerComputerId() > 0;
    }

    private static String validateLinkName(String raw) {
        if (raw == null) {
            return null;
        }
        for (int i = 0; i < raw.length(); i++) {
            if (Character.isISOControl(raw.charAt(i))) {
                return null;
            }
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_LINK_NAME_LENGTH) {
            return null;
        }
        return trimmed;
    }

    private static UUID readUuid(NBTTagCompound tag, String key) {
        if (!tag.hasKey(key, 8)) {
            return null;
        }
        String raw = tag.getString(key);
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(trimmed);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
