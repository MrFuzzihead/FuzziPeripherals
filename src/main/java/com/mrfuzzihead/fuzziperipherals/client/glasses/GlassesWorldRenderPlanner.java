package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldAppearance.Batch;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesDrawOrder;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Basis;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Vec3;

/**
 * Pure world-space render planner. Resolves wearer/anchor/hierarchy transforms, culls by dimension and range/fade,
 * resolves billboards, and partitions drawables into deterministic opaque, translucent and depth-disabled batches.
 * No OpenGL or Minecraft dependencies and no hit-testing or input.
 */
public final class GlassesWorldRenderPlanner {

    private static final RenderPlan EMPTY = new RenderPlan(
        Collections.emptyList(),
        Collections.emptyList(),
        Collections.emptyList());

    private GlassesWorldRenderPlanner() {}

    public static final class CameraContext {

        public final Vec3 cameraPosition;
        public final Basis cameraBasis;
        public final Vec3 wearerEye;
        public final Basis wearerHeadBasis;

        public CameraContext(Vec3 cameraPosition, Basis cameraBasis, Vec3 wearerEye, Basis wearerHeadBasis) {
            this.cameraPosition = cameraPosition == null ? new Vec3(0.0D, 0.0D, 0.0D) : cameraPosition;
            this.cameraBasis = cameraBasis == null ? Basis.identity() : cameraBasis;
            this.wearerEye = wearerEye == null ? new Vec3(0.0D, 0.0D, 0.0D) : wearerEye;
            this.wearerHeadBasis = wearerHeadBasis == null ? Basis.identity() : wearerHeadBasis;
        }

        public CameraContext(Vec3 cameraPosition, Basis cameraBasis, Vec3 wearerEye, float wearerYaw,
            float wearerPitch) {
            this(cameraPosition, cameraBasis, wearerEye, GlassesWorldGeometry.headBasis(wearerYaw, wearerPitch));
        }
    }

    /** Interpolated entries for one surface, in draw surface order. */
    public static final class SurfaceView {

        public final GlassesSurfaceType surfaceType;
        public final List<GlassesWorldEntry> entries;

        public SurfaceView(GlassesSurfaceType surfaceType, List<GlassesWorldEntry> entries) {
            this.surfaceType = surfaceType == null ? GlassesSurfaceType.GLOBAL : surfaceType;
            this.entries = entries == null ? Collections.emptyList() : entries;
        }
    }

    /** One resolved, culled drawable ready for rendering. */
    public static final class DrawItem {

        public final GlassesSurfaceType surfaceType;
        public final GlassesWorldEntry entry;
        public final Batch batch;
        /** Effective opacity including inherited group opacity and range/fade alpha. */
        public final float opacity;
        public final float fadeAlpha;
        public final double distance;
        /** World-space node origin (use camera-relative subtraction before GL floats). */
        public final Vec3 origin;
        /** World-space node basis. */
        public final Basis basis;
        /** Effective scale: geometry scale for boxes/lines, blocks-per-pixel for frames. */
        public final double scale;
        /** World-space geometry: 8 box corners, 2 line endpoints, or 4 frame corners. */
        public final Vec3[] geometry;
        /** World-space bounding center used for range and depth sorting. */
        public final Vec3 center;

        private DrawItem(GlassesSurfaceType surfaceType, GlassesWorldEntry entry, Batch batch, float opacity,
            float fadeAlpha, double distance, Vec3 origin, Basis basis, double scale, Vec3[] geometry, Vec3 center) {
            this.surfaceType = surfaceType;
            this.entry = entry;
            this.batch = batch;
            this.opacity = opacity;
            this.fadeAlpha = fadeAlpha;
            this.distance = distance;
            this.origin = origin;
            this.basis = basis;
            this.scale = scale;
            this.geometry = geometry;
            this.center = center;
        }
    }

    /** Deterministic render batches; render opaque, then translucent, then depth-disabled. */
    public static final class RenderPlan {

        public final List<DrawItem> opaque;
        public final List<DrawItem> translucent;
        public final List<DrawItem> depthDisabled;
        public final List<DrawItem> all;

        private RenderPlan(List<DrawItem> opaque, List<DrawItem> translucent, List<DrawItem> depthDisabled) {
            this.opaque = Collections.unmodifiableList(opaque);
            this.translucent = Collections.unmodifiableList(translucent);
            this.depthDisabled = Collections.unmodifiableList(depthDisabled);
            List<DrawItem> combined = new ArrayList<>(opaque.size() + translucent.size() + depthDisabled.size());
            combined.addAll(opaque);
            combined.addAll(translucent);
            combined.addAll(depthDisabled);
            this.all = Collections.unmodifiableList(combined);
        }

        public boolean isEmpty() {
            return all.isEmpty();
        }

        public int size() {
            return all.size();
        }
    }

    private static final class Transform {

        private final Vec3 origin;
        private final Basis basis;
        private final double scale;

        private Transform(Vec3 origin, Basis basis, double scale) {
            this.origin = origin;
            this.basis = basis;
            this.scale = scale;
        }
    }

    public static RenderPlan emptyPlan() {
        return EMPTY;
    }

    public static RenderPlan planTyped(List<GlassesTypedSnapshot> snapshots, float interpolationAlpha,
        CameraContext camera, int dimension, int maxRange, int fade, int maxWorldObjects) {
        List<SurfaceView> views = new ArrayList<>();
        if (snapshots != null) {
            for (GlassesTypedSnapshot snapshot : snapshots) {
                if (snapshot != null && !snapshot.worldObjects.isEmpty()) {
                    views.add(new SurfaceView(snapshot.surfaceType, snapshot.worldObjects));
                }
            }
        }
        return plan(views, camera, dimension, maxRange, fade, maxWorldObjects);
    }

    public static RenderPlan plan(GlassesSurfaceType surfaceType, List<GlassesWorldEntry> entries, CameraContext camera,
        int dimension, int maxRange, int fade, int maxWorldObjects) {
        if (entries == null || entries.isEmpty()) {
            return EMPTY;
        }
        return plan(
            Collections.singletonList(new SurfaceView(surfaceType, entries)),
            camera,
            dimension,
            maxRange,
            fade,
            maxWorldObjects);
    }

    public static RenderPlan plan(List<SurfaceView> surfaces, CameraContext camera, int dimension, int maxRange,
        int fade, int maxWorldObjects) {
        if (surfaces == null || surfaces.isEmpty() || camera == null) {
            return EMPTY;
        }
        List<SurfaceView> ordered = new ArrayList<>(surfaces.size());
        for (SurfaceView view : surfaces) {
            if (view != null && view.entries != null && !view.entries.isEmpty()) {
                ordered.add(view);
            }
        }
        if (ordered.isEmpty()) {
            return EMPTY;
        }
        ordered.sort(Comparator.comparingInt(view -> GlassesDrawOrder.surfaceRank(view.surfaceType)));
        PlannerRun run = new PlannerRun(camera, dimension, maxRange, fade, maxWorldObjects);
        for (SurfaceView view : ordered) {
            run.planSurface(view);
        }
        return run.finish();
    }

    private static final class PlannerRun {

        private final CameraContext camera;
        private final int dimension;
        private final int maxRange;
        private final int fade;
        private final int maxWorldObjects;
        private final List<DrawItem> opaque = new ArrayList<>();
        private final List<DrawItem> translucent = new ArrayList<>();
        private final List<DrawItem> depthDisabled = new ArrayList<>();
        private int drawableCount;

        private PlannerRun(CameraContext camera, int dimension, int maxRange, int fade, int maxWorldObjects) {
            this.camera = camera;
            this.dimension = dimension;
            this.maxRange = maxRange;
            this.fade = fade;
            this.maxWorldObjects = maxWorldObjects;
        }

        private void planSurface(SurfaceView view) {
            Map<Integer, GlassesWorldEntry> byId = new LinkedHashMap<>();
            for (GlassesWorldEntry entry : view.entries) {
                if (entry != null) {
                    byId.put(entry.id, entry);
                }
            }
            Map<Integer, List<GlassesWorldEntry>> children = new HashMap<>();
            List<GlassesWorldEntry> roots = new ArrayList<>();
            for (GlassesWorldEntry entry : byId.values()) {
                if (entry.parentId == 0) {
                    roots.add(entry);
                } else if (byId.containsKey(entry.parentId)) {
                    children.computeIfAbsent(entry.parentId, key -> new ArrayList<>())
                        .add(entry);
                }
            }
            Comparator<GlassesWorldEntry> order = (first, second) -> GlassesDrawOrder
                .compareDrawn(first.order, first.id, second.order, second.id);
            roots.sort(order);
            for (List<GlassesWorldEntry> list : children.values()) {
                list.sort(order);
            }
            for (GlassesWorldEntry root : roots) {
                if (capReached()) {
                    return;
                }
                planNode(view.surfaceType, root, children, null, 1.0F);
            }
        }

        private boolean capReached() {
            return maxWorldObjects > 0 && drawableCount >= maxWorldObjects;
        }

        private void planNode(GlassesSurfaceType surfaceType, GlassesWorldEntry entry,
            Map<Integer, List<GlassesWorldEntry>> children, Transform parent, float inheritedOpacity) {
            if (entry == null || !entry.visible || capReached()) {
                return;
            }
            if (entry.type == GlassesWorldEntry.WORLD_ROOT) {
                Basis head = camera.wearerHeadBasis;
                Vec3 origin = camera.wearerEye.add(head.transform(entry.x, entry.y, entry.z));
                Basis basis = head.multiply(GlassesWorldGeometry.fixedOrientation(entry.yaw, entry.pitch, entry.roll));
                Transform transform = new Transform(origin, basis, entry.scale);
                float opacity = GlassesWorldAppearance.clamp01(inheritedOpacity * entry.opacity);
                planChildren(surfaceType, entry, children, transform, opacity);
                return;
            }
            if (entry.type == GlassesWorldEntry.WORLD_ANCHOR) {
                if (entry.dimension != dimension) {
                    return;
                }
                Basis basis = GlassesWorldGeometry.fixedOrientation(entry.yaw, entry.pitch, entry.roll);
                Transform transform = new Transform(new Vec3(entry.x, entry.y, entry.z), basis, entry.scale);
                float opacity = GlassesWorldAppearance.clamp01(inheritedOpacity * entry.opacity);
                planChildren(surfaceType, entry, children, transform, opacity);
                return;
            }
            if (entry.type == GlassesWorldEntry.WORLD_GROUP) {
                if (parent == null) {
                    return;
                }
                Vec3 local = parent.basis.transform(entry.x, entry.y, entry.z)
                    .multiply(parent.scale);
                Vec3 origin = parent.origin.add(local);
                Basis basis = parent.basis
                    .multiply(GlassesWorldGeometry.fixedOrientation(entry.yaw, entry.pitch, entry.roll));
                Transform transform = new Transform(origin, basis, parent.scale * entry.scale);
                float opacity = GlassesWorldAppearance.clamp01(inheritedOpacity * entry.opacity);
                planChildren(surfaceType, entry, children, transform, opacity);
                return;
            }
            if (parent == null) {
                return;
            }
            if (entry.type == GlassesWorldEntry.WORLD_BOX) {
                planBox(surfaceType, entry, parent, inheritedOpacity);
            } else if (entry.type == GlassesWorldEntry.WORLD_LINE) {
                planLine(surfaceType, entry, parent, inheritedOpacity);
            } else if (entry.type == GlassesWorldEntry.WORLD_FRAME) {
                planFrame(surfaceType, entry, parent, inheritedOpacity);
            }
        }

        private void planChildren(GlassesSurfaceType surfaceType, GlassesWorldEntry container,
            Map<Integer, List<GlassesWorldEntry>> children, Transform transform, float opacity) {
            List<GlassesWorldEntry> list = children.get(container.id);
            if (list == null) {
                return;
            }
            for (GlassesWorldEntry child : list) {
                if (capReached()) {
                    return;
                }
                planNode(surfaceType, child, children, transform, opacity);
            }
        }

        private void planBox(GlassesSurfaceType surfaceType, GlassesWorldEntry entry, Transform parent,
            float inheritedOpacity) {
            Vec3 origin = childOrigin(entry, parent);
            Basis basis = childBasis(entry, parent);
            double scale = parent.scale * entry.scale;
            Vec3[] corners = GlassesWorldGeometry.boxWorldCorners(entry, basis, origin, scale);
            Vec3 center = average(corners);
            emit(surfaceType, entry, origin, basis, scale, corners, center, inheritedOpacity);
        }

        private void planLine(GlassesSurfaceType surfaceType, GlassesWorldEntry entry, Transform parent,
            float inheritedOpacity) {
            Vec3 origin = childOrigin(entry, parent);
            Basis basis = childBasis(entry, parent);
            double scale = parent.scale * entry.scale;
            Vec3[] endpoints = GlassesWorldGeometry.lineWorldEndpoints(entry, basis, origin, scale);
            Vec3 center = endpoints[0].add(endpoints[1])
                .multiply(0.5D);
            emit(surfaceType, entry, origin, basis, scale, endpoints, center, inheritedOpacity);
        }

        private void planFrame(GlassesSurfaceType surfaceType, GlassesWorldEntry entry, Transform parent,
            float inheritedOpacity) {
            Vec3 origin = childOrigin(entry, parent);
            boolean billboard = entry.billboardMode == 1;
            Basis basis = billboard ? GlassesWorldGeometry.billboardBasis(camera.cameraBasis, entry.roll)
                : childBasis(entry, parent);
            double pixelScale = parent.scale * entry.scale;
            Vec3[] corners = GlassesWorldGeometry.frameWorldCorners(entry, basis, origin, parent.scale);
            Vec3 center = average(corners);
            emit(surfaceType, entry, origin, basis, pixelScale, corners, center, inheritedOpacity);
        }

        private void emit(GlassesSurfaceType surfaceType, GlassesWorldEntry entry, Vec3 origin, Basis basis,
            double scale, Vec3[] geometry, Vec3 center, float inheritedOpacity) {
            double distance = center.distanceTo(camera.cameraPosition);
            float fadeAlpha = GlassesWorldGeometry.rangeFadeAlpha(distance, maxRange, fade);
            if (fadeAlpha <= 0.0F) {
                return;
            }
            float opacity = GlassesWorldAppearance.composedOpacity(entry.opacity, inheritedOpacity, fadeAlpha);
            if (opacity <= 0.0F) {
                return;
            }
            Batch batch = GlassesWorldAppearance.batchFor(entry, opacity);
            DrawItem item = new DrawItem(
                surfaceType,
                entry,
                batch,
                opacity,
                fadeAlpha,
                distance,
                origin,
                basis,
                scale,
                geometry,
                center);
            if (batch == Batch.OPAQUE) {
                opaque.add(item);
            } else if (batch == Batch.TRANSLUCENT) {
                translucent.add(item);
            } else {
                depthDisabled.add(item);
            }
            drawableCount++;
        }

        private Vec3 childOrigin(GlassesWorldEntry entry, Transform parent) {
            return parent.origin.add(
                parent.basis.transform(entry.x, entry.y, entry.z)
                    .multiply(parent.scale));
        }

        private Basis childBasis(GlassesWorldEntry entry, Transform parent) {
            return parent.basis.multiply(GlassesWorldGeometry.fixedOrientation(entry.yaw, entry.pitch, entry.roll));
        }

        private RenderPlan finish() {
            Comparator<DrawItem> byOrder = (first, second) -> {
                int bySurface = Integer.compare(
                    GlassesDrawOrder.surfaceRank(first.surfaceType),
                    GlassesDrawOrder.surfaceRank(second.surfaceType));
                if (bySurface != 0) {
                    return bySurface;
                }
                return GlassesDrawOrder
                    .compareDrawn(first.entry.order, first.entry.id, second.entry.order, second.entry.id);
            };
            opaque.sort(byOrder);
            depthDisabled.sort(byOrder);
            translucent.sort((first, second) -> {
                int bySurface = Integer.compare(
                    GlassesDrawOrder.surfaceRank(first.surfaceType),
                    GlassesDrawOrder.surfaceRank(second.surfaceType));
                if (bySurface != 0) {
                    return bySurface;
                }
                int byDistance = Double.compare(second.distance, first.distance);
                if (byDistance != 0) {
                    return byDistance;
                }
                return GlassesDrawOrder
                    .compareDrawn(first.entry.order, first.entry.id, second.entry.order, second.entry.id);
            });
            if (opaque.isEmpty() && translucent.isEmpty() && depthDisabled.isEmpty()) {
                return EMPTY;
            }
            return new RenderPlan(opaque, translucent, depthDisabled);
        }

        private static Vec3 average(Vec3[] points) {
            if (points == null || points.length == 0) {
                return new Vec3(0.0D, 0.0D, 0.0D);
            }
            double x = 0.0D;
            double y = 0.0D;
            double z = 0.0D;
            for (Vec3 point : points) {
                x += point.x;
                y += point.y;
                z += point.z;
            }
            double inverse = 1.0D / points.length;
            return new Vec3(x * inverse, y * inverse, z * inverse);
        }
    }
}
