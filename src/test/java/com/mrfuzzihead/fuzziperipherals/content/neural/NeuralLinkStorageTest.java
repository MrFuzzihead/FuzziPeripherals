package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkStorage.LinkRecord;

class NeuralLinkStorageTest {

    private static final UUID LINK_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID LINK_B = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID ENDPOINT_A = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID ENDPOINT_B = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID HOST_A = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID HOST_B = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID OWNER_A = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID CONTROLLER_HOST = UUID.fromString("66666666-6666-6666-6666-666666666666");

    private int oldMaxEndpoints;
    private int oldMaxDataBytes;

    @BeforeEach
    void setUp() {
        oldMaxEndpoints = Config.neuralLinkMaxEndpoints;
        oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        Config.neuralLinkMaxEndpoints = 8;
        Config.neuralMaxModuleDataBytes = 4096;
    }

    @AfterEach
    void tearDown() {
        Config.neuralLinkMaxEndpoints = oldMaxEndpoints;
        Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
    }

    @Test
    void controllerLinksRoundTripWithDefensiveCopiesAndEncoding() {
        ItemStack stack = neuralWithLinkModule();
        LinkRecord first = link(LINK_A, ENDPOINT_A, HOST_A, 12, "  Meadow Cow  ");
        LinkRecord second = link(LINK_B, ENDPOINT_B, HOST_B, 13, "Barn");

        assertTrue(NeuralLinkStorage.writeLinks(stack, Arrays.asList(first, second)));
        List<LinkRecord> loaded = NeuralLinkStorage.readLinks(stack);
        assertEquals(2, loaded.size());
        assertEquals(
            LINK_A,
            loaded.get(0)
                .getLinkId());
        assertEquals(
            ENDPOINT_A,
            loaded.get(0)
                .getEndpointUuid());
        assertEquals(
            HOST_A,
            loaded.get(0)
                .getEndpointHostId());
        assertEquals(
            12,
            loaded.get(0)
                .getEndpointComputerId());
        assertEquals(
            "Meadow Cow",
            loaded.get(0)
                .getName());
        assertEquals(
            LINK_B,
            loaded.get(1)
                .getLinkId());

        loaded.clear();
        assertEquals(
            2,
            NeuralLinkStorage.readLinks(stack)
                .size(),
            "read list is a defensive copy");

        NBTTagCompound data = NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID);
        assertNotNull(data);
        assertEquals(NeuralLinkStorage.SCHEMA_VERSION, data.getInteger(NeuralLinkStorage.SCHEMA_TAG));
        NBTTagCompound encoded = NeuralLinkStorage.encodeLinks(Collections.singletonList(first));
        assertNotNull(encoded);
        assertEquals(
            "Meadow Cow",
            encoded.getTagList(NeuralLinkStorage.LINKS_TAG, 10)
                .getCompoundTagAt(0)
                .getString("name"));
        assertNull(NeuralLinkStorage.encodeLinks(null));
        assertNull(NeuralLinkStorage.encodeLinks(Collections.<LinkRecord>emptyList()));
        assertEquals(new ArrayList<NeuralLinkStorage.LinkRecord>(), NeuralLinkStorage.readLinks((NBTTagCompound) null));
    }

    @Test
    void endpointRoundTripsWithEncodingAndDefensiveRead() {
        ItemStack stack = neuralWithLinkModule();
        NeuralLinkStorage.EndpointRecord endpoint = endpoint(LINK_A, ENDPOINT_A, OWNER_A, CONTROLLER_HOST, 42);

        assertTrue(NeuralLinkStorage.writeEndpoint(stack, endpoint));
        NeuralLinkStorage.EndpointRecord loaded = NeuralLinkStorage.readEndpoint(stack);
        assertNotNull(loaded);
        assertEquals(LINK_A, loaded.getLinkId());
        assertEquals(ENDPOINT_A, loaded.getEndpointHostId());
        assertEquals(OWNER_A, loaded.getControllerOwner());
        assertEquals(CONTROLLER_HOST, loaded.getControllerHostId());
        assertEquals(42, loaded.getControllerComputerId());

        NBTTagCompound data = NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID);
        assertNotNull(NeuralLinkStorage.encodeEndpoint(endpoint));
        assertEquals(NeuralLinkStorage.SCHEMA_VERSION, data.getInteger(NeuralLinkStorage.SCHEMA_TAG));
        assertNull(NeuralLinkStorage.encodeEndpoint(null));
        assertNull(NeuralLinkStorage.readEndpoint((NBTTagCompound) null));
        assertTrue(
            NeuralLinkStorage.readLinks(stack)
                .isEmpty(),
            "endpoint container has no controller links");
    }

    @Test
    void absentDataReadsEmptyAndWritesClearWithoutAffectingPhysicalModule() {
        ItemStack stack = neuralWithLinkModule();
        assertTrue(NeuralLinkStorage.hasPhysicalModule(stack));
        assertTrue(
            NeuralLinkStorage.readLinks(stack)
                .isEmpty());
        assertNull(NeuralLinkStorage.readEndpoint(stack));

        assertTrue(
            NeuralLinkStorage.writeLinks(stack, Collections.singletonList(link(LINK_A, ENDPOINT_A, HOST_A, 7, "Cow"))));
        assertNotNull(NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID));
        assertTrue(NeuralLinkStorage.writeLinks(stack, Collections.<NeuralLinkStorage.LinkRecord>emptyList()));
        assertNull(NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID));
        assertTrue(NeuralLinkStorage.hasPhysicalModule(stack));

        assertTrue(NeuralLinkStorage.writeEndpoint(stack, endpoint(LINK_A, ENDPOINT_A, OWNER_A, CONTROLLER_HOST, 42)));
        assertTrue(NeuralLinkStorage.writeEndpoint(stack, null));
        assertNull(NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID));
        assertTrue(NeuralLinkStorage.hasPhysicalModule(stack));
    }

    @Test
    void physicalModuleRequirementAppliesToReadsAndWrites() {
        ItemStack bare = new ItemStack(new ItemNeuralInterface());
        assertFalse(NeuralLinkStorage.hasPhysicalModule(bare));
        assertTrue(
            NeuralLinkStorage.readLinks(bare)
                .isEmpty());
        assertNull(NeuralLinkStorage.readEndpoint(bare));
        assertFalse(NeuralLinkStorage.writeLinks(bare, Collections.<NeuralLinkStorage.LinkRecord>emptyList()));
        assertFalse(NeuralLinkStorage.writeEndpoint(bare, null));
        assertFalse(
            NeuralLinkStorage.writeLinks(bare, Collections.singletonList(link(LINK_A, ENDPOINT_A, HOST_A, 7, "Cow"))));
        assertFalse(NeuralLinkStorage.writeEndpoint(bare, endpoint(LINK_A, ENDPOINT_A, OWNER_A, CONTROLLER_HOST, 42)));

        ItemStack wrongModule = new ItemStack(new ItemNeuralInterface());
        assertTrue(
            NeuralModuleStorage
                .install(wrongModule, NeuralLinkModuleDefinition.ID, TestNeuralModuleItems.neuralControlStack(), null));
        assertFalse(NeuralLinkStorage.hasPhysicalModule(wrongModule));
        assertFalse(
            NeuralLinkStorage
                .writeLinks(wrongModule, Collections.singletonList(link(LINK_A, ENDPOINT_A, HOST_A, 7, "Cow"))));

        ItemStack twoSize = neuralWithLinkModule();
        ItemStack twoSizeModule = TestNeuralModuleItems.neuralLinkStack();
        twoSizeModule.stackSize = 2;
        assertTrue(NeuralModuleStorage.setStack(twoSize, NeuralLinkModuleDefinition.ID, twoSizeModule));
        assertFalse(NeuralLinkStorage.hasPhysicalModule(twoSize));
    }

    @Test
    void duplicateAndCapRejectionIsAtomic() {
        ItemStack stack = neuralWithLinkModule();
        LinkRecord valid = link(LINK_A, ENDPOINT_A, HOST_A, 7, "First");
        assertTrue(NeuralLinkStorage.writeLinks(stack, Collections.singletonList(valid)));
        String before = NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
            .toString();

        assertFalse(
            NeuralLinkStorage.writeLinks(stack, Arrays.asList(valid, link(LINK_A, ENDPOINT_B, HOST_B, 8, "DupLink"))));
        assertFalse(
            NeuralLinkStorage
                .writeLinks(stack, Arrays.asList(valid, link(LINK_B, ENDPOINT_A, HOST_B, 8, "DupEndpoint"))));
        assertEquals(
            before,
            NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
                .toString());

        Config.neuralLinkMaxEndpoints = 2;
        LinkRecord second = link(LINK_B, ENDPOINT_B, HOST_B, 8, "Second");
        LinkRecord third = link(
            UUID.fromString("77777777-7777-7777-7777-777777777777"),
            UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"),
            HOST_B,
            9,
            "Third");
        assertTrue(NeuralLinkStorage.writeLinks(stack, Arrays.asList(valid, second)));
        String twoBefore = NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
            .toString();
        assertFalse(NeuralLinkStorage.writeLinks(stack, Arrays.asList(valid, second, third)));
        assertEquals(
            twoBefore,
            NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
                .toString());
        assertNull(NeuralLinkStorage.encodeLinks(Arrays.asList(valid, second, third)));

        Config.neuralLinkMaxEndpoints = 100;
        assertEquals(32, NeuralLinkStorage.maxEndpoints());
        Config.neuralLinkMaxEndpoints = 0;
        assertEquals(1, NeuralLinkStorage.maxEndpoints());
    }

    @Test
    void invalidRecordsAndNamesAreRejectedWithoutMutation() {
        ItemStack stack = neuralWithLinkModule();
        LinkRecord valid = link(LINK_A, ENDPOINT_A, HOST_A, 7, "Valid");
        assertTrue(NeuralLinkStorage.writeLinks(stack, Collections.singletonList(valid)));
        String before = NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
            .toString();

        List<NeuralLinkStorage.LinkRecord> invalidLinks = Arrays.asList(
            null,
            link(null, ENDPOINT_A, HOST_A, 7, "Null id"),
            link(LINK_B, null, HOST_A, 7, "Null endpoint"),
            link(LINK_B, ENDPOINT_B, null, 7, "Null host"),
            link(LINK_B, ENDPOINT_B, HOST_B, 0, "Bad computer"),
            link(LINK_B, ENDPOINT_B, HOST_B, -1, "Bad computer"),
            link(LINK_B, ENDPOINT_B, HOST_B, 8, null),
            link(LINK_B, ENDPOINT_B, HOST_B, 8, "   "),
            link(LINK_B, ENDPOINT_B, HOST_B, 8, "bad\nname"),
            link(LINK_B, ENDPOINT_B, HOST_B, 8, repeat('x', 33)));
        for (NeuralLinkStorage.LinkRecord invalid : invalidLinks) {
            assertFalse(NeuralLinkStorage.writeLinks(stack, Collections.singletonList(invalid)));
            assertNull(NeuralLinkStorage.encodeLinks(Collections.singletonList(invalid)));
        }
        assertEquals(
            before,
            NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
                .toString());

        List<NeuralLinkStorage.EndpointRecord> invalidEndpoints = Arrays.asList(
            endpoint(null, ENDPOINT_A, OWNER_A, CONTROLLER_HOST, 1),
            endpoint(LINK_A, null, OWNER_A, CONTROLLER_HOST, 1),
            endpoint(LINK_A, ENDPOINT_A, null, CONTROLLER_HOST, 1),
            endpoint(LINK_A, ENDPOINT_A, OWNER_A, null, 1),
            endpoint(LINK_A, ENDPOINT_A, OWNER_A, CONTROLLER_HOST, 0),
            endpoint(LINK_A, ENDPOINT_A, OWNER_A, CONTROLLER_HOST, -1));
        for (NeuralLinkStorage.EndpointRecord invalid : invalidEndpoints) {
            assertFalse(NeuralLinkStorage.writeEndpoint(stack, invalid));
            assertNull(NeuralLinkStorage.encodeEndpoint(invalid));
        }
        assertEquals(
            before,
            NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
                .toString());
    }

    @Test
    void readSkipsMalformedAndDuplicateEntriesAndCapsCount() {
        configData(
            rawLinksData(
                rawLink(LINK_A.toString(), ENDPOINT_A.toString(), HOST_A.toString(), 7, "First"),
                rawLink(LINK_A.toString(), ENDPOINT_B.toString(), HOST_B.toString(), 8, "DupId"),
                rawLink("not-a-uuid", ENDPOINT_A.toString(), HOST_A.toString(), 7, "BadId"),
                rawLink(LINK_B.toString(), ENDPOINT_A.toString(), HOST_A.toString(), 7, "DupEndpoint"),
                rawLink(LINK_B.toString(), ENDPOINT_B.toString(), HOST_B.toString(), 0, "ZeroComputer"),
                rawLink(LINK_B.toString(), ENDPOINT_B.toString(), HOST_B.toString(), 8, "bad\u0001name"),
                rawLink(LINK_B.toString(), ENDPOINT_B.toString(), HOST_B.toString(), 8, repeat('y', 33)),
                rawLink(LINK_B.toString(), ENDPOINT_B.toString(), HOST_B.toString(), 8, "ValidTwo")));
        Config.neuralLinkMaxEndpoints = 1;
        List<NeuralLinkStorage.LinkRecord> capped = NeuralLinkStorage
            .readLinks(NeuralModuleStorage.getData(configStack, NeuralLinkModuleDefinition.ID));
        assertEquals(1, capped.size());
        assertEquals(
            "First",
            capped.get(0)
                .getName());

        Config.neuralLinkMaxEndpoints = 8;
        List<NeuralLinkStorage.LinkRecord> all = NeuralLinkStorage
            .readLinks(NeuralModuleStorage.getData(configStack, NeuralLinkModuleDefinition.ID));
        assertEquals(2, all.size());
        assertEquals(
            "First",
            all.get(0)
                .getName());
        assertEquals(
            "ValidTwo",
            all.get(1)
                .getName());
    }

    @Test
    void unsupportedAndMalformedContainersAreInertAndCannotBeOverwrittenOrCleared() {
        ItemStack stack = neuralWithLinkModule();
        NBTTagCompound newer = new NBTTagCompound();
        newer.setInteger(NeuralLinkStorage.SCHEMA_TAG, 2);
        newer.setString("future", "preserved");
        assertTrue(NeuralModuleStorage.setData(stack, NeuralLinkModuleDefinition.ID, newer));
        String before = NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
            .toString();

        assertTrue(
            NeuralLinkStorage.readLinks(stack)
                .isEmpty());
        assertNull(NeuralLinkStorage.readEndpoint(stack));
        assertFalse(
            NeuralLinkStorage.writeLinks(stack, Collections.singletonList(link(LINK_A, ENDPOINT_A, HOST_A, 7, "Cow"))));
        assertFalse(NeuralLinkStorage.writeLinks(stack, Collections.<NeuralLinkStorage.LinkRecord>emptyList()));
        assertFalse(NeuralLinkStorage.writeEndpoint(stack, endpoint(LINK_A, ENDPOINT_A, OWNER_A, CONTROLLER_HOST, 42)));
        assertFalse(NeuralLinkStorage.writeEndpoint(stack, null));
        assertEquals(
            before,
            NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
                .toString());

        NBTTagCompound malformed = new NBTTagCompound();
        malformed.setInteger(NeuralLinkStorage.SCHEMA_TAG, 1);
        malformed.setString(NeuralLinkStorage.LINKS_TAG, "not-a-list");
        assertTrue(NeuralModuleStorage.setData(stack, NeuralLinkModuleDefinition.ID, malformed));
        String malformedBefore = NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
            .toString();
        assertTrue(
            NeuralLinkStorage.readLinks(stack)
                .isEmpty());
        assertFalse(NeuralLinkStorage.writeLinks(stack, Collections.<NeuralLinkStorage.LinkRecord>emptyList()));
        assertEquals(
            malformedBefore,
            NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
                .toString());

        NBTTagCompound badEndpoint = new NBTTagCompound();
        badEndpoint.setInteger(NeuralLinkStorage.SCHEMA_TAG, 1);
        badEndpoint.setString(NeuralLinkStorage.ENDPOINT_TAG, "not-a-compound");
        assertTrue(NeuralModuleStorage.setData(stack, NeuralLinkModuleDefinition.ID, badEndpoint));
        assertNull(NeuralLinkStorage.readEndpoint(stack));
        assertFalse(NeuralLinkStorage.writeEndpoint(stack, null));

        NBTTagCompound missingSchema = new NBTTagCompound();
        assertTrue(NeuralModuleStorage.setData(stack, NeuralLinkModuleDefinition.ID, missingSchema));
        assertTrue(
            NeuralLinkStorage.readLinks(stack)
                .isEmpty());
        assertNull(NeuralLinkStorage.readEndpoint(stack));
        assertFalse(NeuralLinkStorage.writeLinks(stack, Collections.<NeuralLinkStorage.LinkRecord>emptyList()));
        assertFalse(NeuralLinkStorage.writeEndpoint(stack, null));
    }

    @Test
    void dataSizeLimitRejectsOversizedWritesAtomically() {
        ItemStack fresh = neuralWithLinkModule();
        LinkRecord valid = link(LINK_A, ENDPOINT_A, HOST_A, 7, "Cow");
        int encodedSize = NeuralModuleStorage
            .serializedSize(NeuralLinkStorage.encodeLinks(Collections.singletonList(valid)));
        assertTrue(encodedSize > 0);
        Config.neuralMaxModuleDataBytes = encodedSize - 1;
        assertFalse(NeuralLinkStorage.writeLinks(fresh, Collections.singletonList(valid)));
        assertNull(NeuralModuleStorage.getData(fresh, NeuralLinkModuleDefinition.ID));

        Config.neuralMaxModuleDataBytes = 4096;
        ItemStack stack = neuralWithLinkModule();
        assertTrue(NeuralLinkStorage.writeLinks(stack, Collections.singletonList(valid)));
        String before = NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
            .toString();
        LinkRecord longerName = link(LINK_A, ENDPOINT_A, HOST_A, 7, repeat('n', 32));
        int longerSize = NeuralModuleStorage
            .serializedSize(NeuralLinkStorage.encodeLinks(Collections.singletonList(longerName)));
        assertTrue(longerSize > encodedSize);
        Config.neuralMaxModuleDataBytes = (encodedSize + longerSize) / 2;
        assertFalse(NeuralLinkStorage.writeLinks(stack, Collections.singletonList(longerName)));
        assertEquals(
            before,
            NeuralModuleStorage.getData(stack, NeuralLinkModuleDefinition.ID)
                .toString());

        NeuralLinkStorage.EndpointRecord endpoint = endpoint(LINK_A, ENDPOINT_A, OWNER_A, CONTROLLER_HOST, 42);
        int endpointSize = NeuralModuleStorage.serializedSize(NeuralLinkStorage.encodeEndpoint(endpoint));
        Config.neuralMaxModuleDataBytes = endpointSize - 1;
        assertFalse(NeuralLinkStorage.writeEndpoint(stack, endpoint));

        Config.neuralMaxModuleDataBytes = Math.max(encodedSize, endpointSize);
        assertTrue(NeuralLinkStorage.writeEndpoint(stack, endpoint));
        assertNotNull(NeuralLinkStorage.readEndpoint(stack));
    }

    @Test
    void sanitizeLinkNameStripsControlsTrimsTruncatesAndFallsBack() {
        assertEquals("Host", NeuralLinkStorage.sanitizeLinkName(null));
        assertEquals("Host", NeuralLinkStorage.sanitizeLinkName(""));
        assertEquals("Host", NeuralLinkStorage.sanitizeLinkName("  \t\n "));
        assertEquals("Meadow Cow", NeuralLinkStorage.sanitizeLinkName("  Meadow\u0000 Cow  "));
        assertEquals(
            32,
            NeuralLinkStorage.sanitizeLinkName(repeat('x', 64))
                .length());
        assertEquals("Host", NeuralLinkStorage.sanitizeLinkName("\u0001\u0002"));
    }

    private ItemStack configStack;

    private ItemStack neuralWithLinkModule() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        assertTrue(
            NeuralModuleStorage
                .install(stack, NeuralLinkModuleDefinition.ID, TestNeuralModuleItems.neuralLinkStack(), null));
        return stack;
    }

    private void configData(NBTTagCompound data) {
        configStack = neuralWithLinkModule();
        assertTrue(NeuralModuleStorage.setData(configStack, NeuralLinkModuleDefinition.ID, data));
    }

    private static NeuralLinkStorage.LinkRecord link(UUID linkId, UUID endpointUuid, UUID endpointHostId,
        int endpointComputerId, String name) {
        return new NeuralLinkStorage.LinkRecord(linkId, endpointUuid, endpointHostId, endpointComputerId, name);
    }

    private static NeuralLinkStorage.EndpointRecord endpoint(UUID linkId, UUID endpointHostId, UUID controllerOwner,
        UUID controllerHostId, int controllerComputerId) {
        return new NeuralLinkStorage.EndpointRecord(
            linkId,
            endpointHostId,
            controllerOwner,
            controllerHostId,
            controllerComputerId);
    }

    private static NBTTagCompound rawLinksData(NBTTagCompound... rawLinks) {
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger(NeuralLinkStorage.SCHEMA_TAG, NeuralLinkStorage.SCHEMA_VERSION);
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound rawLink : rawLinks) {
            list.appendTag(rawLink);
        }
        data.setTag(NeuralLinkStorage.LINKS_TAG, list);
        return data;
    }

    private static NBTTagCompound rawLink(String linkId, String endpointUuid, String endpointHostId,
        int endpointComputerId, String name) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("linkId", linkId);
        tag.setString("endpointUuid", endpointUuid);
        tag.setString("endpointHostId", endpointHostId);
        tag.setInteger("endpointComputerId", endpointComputerId);
        tag.setString("name", name);
        return tag;
    }

    private static String repeat(char c, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            builder.append(c);
        }
        return builder.toString();
    }
}
