package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Immutable server-authoritative snapshot for the worn Neural Links screen. Contains only bounded display data and
 * link identifiers; every open, pair and unpair action is revalidated live on the server before it has any effect.
 */
public final class NeuralLinkSnapshot {

    public static final int STATUS_READY = 0;
    public static final int STATUS_UNLOADED = 1;
    public static final int STATUS_UNAVAILABLE = 2;

    public static final int MAX_LINKS = 32;
    public static final int MAX_CANDIDATES = 8;
    public static final int MAX_NAME_BYTES = 96;

    private final int revision;
    private final List<LinkedHost> linkedHosts;
    private final List<NearbyHost> nearbyHosts;

    public NeuralLinkSnapshot(int revision, List<LinkedHost> linkedHosts, List<NearbyHost> nearbyHosts) {
        this.revision = revision;
        this.linkedHosts = immutableLinkedHosts(linkedHosts);
        this.nearbyHosts = immutableNearbyHosts(nearbyHosts);
    }

    public int getRevision() {
        return revision;
    }

    public List<LinkedHost> getLinkedHosts() {
        return linkedHosts;
    }

    public List<NearbyHost> getNearbyHosts() {
        return nearbyHosts;
    }

    private static List<LinkedHost> immutableLinkedHosts(List<LinkedHost> input) {
        if (input == null || input.isEmpty()) {
            return Collections.emptyList();
        }
        List<LinkedHost> copy = new ArrayList<>(Math.min(input.size(), MAX_LINKS));
        for (LinkedHost entry : input) {
            if (entry != null && copy.size() < MAX_LINKS) {
                copy.add(entry);
            }
        }
        return Collections.unmodifiableList(copy);
    }

    private static List<NearbyHost> immutableNearbyHosts(List<NearbyHost> input) {
        if (input == null || input.isEmpty()) {
            return Collections.emptyList();
        }
        List<NearbyHost> copy = new ArrayList<>(Math.min(input.size(), MAX_CANDIDATES));
        for (NearbyHost entry : input) {
            if (entry != null && copy.size() < MAX_CANDIDATES) {
                copy.add(entry);
            }
        }
        return Collections.unmodifiableList(copy);
    }

    public static final class LinkedHost {

        private final UUID linkId;
        private final UUID endpointUuid;
        private final int entityId;
        private final int status;
        private final String name;

        public LinkedHost(UUID linkId, UUID endpointUuid, int entityId, int status, String name) {
            if (linkId == null || endpointUuid == null) {
                throw new IllegalArgumentException("Link and endpoint identities are required");
            }
            if (status < STATUS_READY || status > STATUS_UNAVAILABLE) {
                throw new IllegalArgumentException("Unknown link status: " + status);
            }
            if (name == null) {
                throw new IllegalArgumentException("Link name is required");
            }
            this.linkId = linkId;
            this.endpointUuid = endpointUuid;
            this.entityId = entityId;
            this.status = status;
            this.name = name;
        }

        public UUID getLinkId() {
            return linkId;
        }

        public UUID getEndpointUuid() {
            return endpointUuid;
        }

        public int getEntityId() {
            return entityId;
        }

        public int getStatus() {
            return status;
        }

        public String getName() {
            return name;
        }
    }

    public static final class NearbyHost {

        private final int entityId;
        private final String name;

        public NearbyHost(int entityId, String name) {
            if (entityId <= 0) {
                throw new IllegalArgumentException("Nearby host entity id must be positive");
            }
            if (name == null) {
                throw new IllegalArgumentException("Nearby host name is required");
            }
            this.entityId = entityId;
            this.name = name;
        }

        public int getEntityId() {
            return entityId;
        }

        public String getName() {
            return name;
        }
    }
}
