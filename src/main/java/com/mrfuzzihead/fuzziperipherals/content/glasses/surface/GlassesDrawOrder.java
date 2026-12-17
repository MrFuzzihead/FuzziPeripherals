package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Single source of truth for the draw order shared by client rendering and server-side hit dispatch.
 *
 * <p>
 * Within one surface, each group's direct children paint in ascending {@code (z, id)} order and a group's whole
 * subtree paints at the group's own position in its parent's order. Across surfaces, the global surface paints first
 * and the private surface paints last, so private content is visually on top of global content.
 * </p>
 */
public final class GlassesDrawOrder {

    /** Cross-surface paint order; later entries are painted on top. */
    public static final List<GlassesSurfaceType> SURFACE_ORDER = Collections
        .unmodifiableList(Arrays.asList(GlassesSurfaceType.GLOBAL, GlassesSurfaceType.PRIVATE));

    /** Object paint order inside one group; later entries are painted on top. Ties on {@code z} go to higher ids. */
    public static final Comparator<GlassesObjectEntry> OBJECT_ORDER = (first,
        second) -> compareDrawn(first.z, first.id, second.z, second.id);

    private GlassesDrawOrder() {}

    /** Shared draw-order comparison for two objects identified by {@code (z, id)}. */
    public static int compareDrawn(float firstZ, int firstId, float secondZ, int secondId) {
        int byZ = Float.compare(firstZ, secondZ);
        return byZ != 0 ? byZ : Integer.compare(firstId, secondId);
    }

    /** Rank of a surface type in the cross-surface paint order; unknown types paint last. */
    public static int surfaceRank(GlassesSurfaceType type) {
        if (type == null) {
            return SURFACE_ORDER.size();
        }
        int rank = SURFACE_ORDER.indexOf(type);
        return rank < 0 ? SURFACE_ORDER.size() : rank;
    }

    /** Copy of the supplied surfaces sorted by {@link #surfaceRank(GlassesSurfaceType)}. */
    public static List<GlassesSurface> surfacesInDrawOrder(List<GlassesSurface> surfaces) {
        List<GlassesSurface> ordered = new ArrayList<>(surfaces == null ? 0 : surfaces.size());
        if (surfaces != null) {
            ordered.addAll(surfaces);
        }
        ordered.sort(Comparator.comparingInt(surface -> surfaceRank(surface == null ? null : surface.getType())));
        return ordered;
    }
}
