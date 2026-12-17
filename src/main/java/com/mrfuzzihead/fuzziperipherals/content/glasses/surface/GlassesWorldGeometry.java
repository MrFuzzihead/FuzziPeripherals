package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

/**
 * Pure world-space geometry helpers shared by the client planner/renderer and unit tests. This class has no OpenGL or
 * Minecraft dependencies.
 */
public final class GlassesWorldGeometry {

    private static final double EPSILON = 1.0E-9D;

    private GlassesWorldGeometry() {}

    /** Immutable double-precision 3D vector used for world and camera-relative coordinates. */
    public static final class Vec3 {

        public final double x;
        public final double y;
        public final double z;

        public Vec3(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public Vec3 add(Vec3 other) {
            return new Vec3(x + other.x, y + other.y, z + other.z);
        }

        public Vec3 subtract(Vec3 other) {
            return new Vec3(x - other.x, y - other.y, z - other.z);
        }

        public Vec3 multiply(double scalar) {
            return new Vec3(x * scalar, y * scalar, z * scalar);
        }

        public double dot(Vec3 other) {
            return x * other.x + y * other.y + z * other.z;
        }

        public Vec3 cross(Vec3 other) {
            return new Vec3(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x);
        }

        public double lengthSquared() {
            return x * x + y * y + z * z;
        }

        public double length() {
            return Math.sqrt(lengthSquared());
        }

        public Vec3 normalize() {
            double length = length();
            if (length <= EPSILON) {
                return new Vec3(0.0D, 0.0D, 0.0D);
            }
            return new Vec3(x / length, y / length, z / length);
        }

        public double distanceTo(Vec3 other) {
            return subtract(other).length();
        }

        public float[] toFloatArray() {
            return new float[] { (float) x, (float) y, (float) z };
        }

        @Override
        public String toString() {
            return "Vec3(" + x + ", " + y + ", " + z + ")";
        }
    }

    /**
     * Orthonormal local-to-world basis. The columns map local +X, +Y and +Z respectively. For camera bases extracted
     * from GL_MODELVIEW, {@link #forward} is the eye-space +Z (back/toward-viewer) axis.
     */
    public static final class Basis {

        public final Vec3 right;
        public final Vec3 up;
        public final Vec3 forward;

        public Basis(Vec3 right, Vec3 up, Vec3 forward) {
            this.right = right.normalize();
            this.up = up.normalize();
            this.forward = forward.normalize();
        }

        public static Basis identity() {
            return new Basis(new Vec3(1.0D, 0.0D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), new Vec3(0.0D, 0.0D, 1.0D));
        }

        /** Transform a local vector into the parent/world frame. */
        public Vec3 transform(Vec3 local) {
            return transform(local.x, local.y, local.z);
        }

        public Vec3 transform(double localX, double localY, double localZ) {
            return new Vec3(
                right.x * localX + up.x * localY + forward.x * localZ,
                right.y * localX + up.y * localY + forward.y * localZ,
                right.z * localX + up.z * localY + forward.z * localZ);
        }

        /** Compose this parent basis with a child basis expressed in this basis's local coordinates. */
        public Basis multiply(Basis child) {
            return new Basis(transform(child.right), transform(child.up), transform(child.forward));
        }

        /** Rotate local right/up around the local forward (+Z) axis by the supplied angle in degrees. */
        public Basis roll(float rollDegrees) {
            double radians = Math.toRadians(rollDegrees);
            double cos = Math.cos(radians);
            double sin = Math.sin(radians);
            Vec3 rolledRight = right.multiply(cos)
                .add(up.multiply(sin));
            Vec3 rolledUp = up.multiply(cos)
                .subtract(right.multiply(sin));
            return new Basis(rolledRight, rolledUp, forward);
        }

        public boolean isOrthonormal(double tolerance) {
            return Math.abs(right.length() - 1.0D) <= tolerance && Math.abs(up.length() - 1.0D) <= tolerance
                && Math.abs(forward.length() - 1.0D) <= tolerance
                && Math.abs(right.dot(up)) <= tolerance
                && Math.abs(right.dot(forward)) <= tolerance
                && Math.abs(up.dot(forward)) <= tolerance;
        }
    }

    /** Projection result in normalized device coordinates. */
    public static final class ProjectedPoint {

        public final double ndcX;
        public final double ndcY;
        public final double ndcZ;
        public final double depth;
        public final boolean visible;

        private ProjectedPoint(double ndcX, double ndcY, double ndcZ, double depth, boolean visible) {
            this.ndcX = ndcX;
            this.ndcY = ndcY;
            this.ndcZ = ndcZ;
            this.depth = depth;
            this.visible = visible;
        }

        public static ProjectedPoint invisible(double depth) {
            return new ProjectedPoint(0.0D, 0.0D, 0.0D, depth, false);
        }

        public double toScreenX(int width) {
            return (ndcX + 1.0D) * 0.5D * width;
        }

        public double toScreenY(int height) {
            return (1.0D - ndcY) * 0.5D * height;
        }
    }

    /**
     * Minecraft wearer head basis: yaw 0 faces +Z, positive yaw turns toward -X, positive pitch looks down. Columns
     * are local right, up and forward in world coordinates.
     */
    public static Basis headBasis(float yawDegrees, float pitchDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        double sinYaw = Math.sin(yaw);
        double cosYaw = Math.cos(yaw);
        double sinPitch = Math.sin(pitch);
        double cosPitch = Math.cos(pitch);
        Vec3 right = new Vec3(-cosYaw, 0.0D, -sinYaw);
        Vec3 up = new Vec3(-sinYaw * sinPitch, cosPitch, cosYaw * sinPitch);
        Vec3 forward = new Vec3(-sinYaw * cosPitch, -sinPitch, cosYaw * cosPitch);
        return new Basis(right, up, forward);
    }

    /**
     * Fixed world orientation from yaw/pitch/roll, with roll applied about local +Z. Unlike the wearer head basis this
     * is a proper rotation basis that is the identity at yaw/pitch/roll zero, so world-anchored local axes align with
     * world axes when unrotated.
     */
    public static Basis fixedOrientation(float yawDegrees, float pitchDegrees, float rollDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        double sinYaw = Math.sin(yaw);
        double cosYaw = Math.cos(yaw);
        double sinPitch = Math.sin(pitch);
        double cosPitch = Math.cos(pitch);
        Vec3 right = new Vec3(cosYaw, 0.0D, sinYaw);
        Vec3 up = new Vec3(-sinYaw * sinPitch, cosPitch, cosYaw * sinPitch);
        Vec3 forward = new Vec3(-sinYaw * cosPitch, -sinPitch, cosYaw * cosPitch);
        return new Basis(right, up, forward).roll(rollDegrees);
    }

    /**
     * Extract a camera basis from the upper-left 3x3 of a column-major OpenGL modelview matrix. The rows of the
     * upper-left 3x3 are the camera right, up and back axes in world coordinates.
     */
    public static Basis cameraBasisFromModelview(float[] columnMajor) {
        if (columnMajor == null || columnMajor.length < 16) {
            return Basis.identity();
        }
        Vec3 right = new Vec3(columnMajor[0], columnMajor[4], columnMajor[8]);
        Vec3 up = new Vec3(columnMajor[1], columnMajor[5], columnMajor[9]);
        Vec3 back = new Vec3(columnMajor[2], columnMajor[6], columnMajor[10]);
        return new Basis(right, up, back);
    }

    /** Billboard basis from camera right/up/back, applying the authored roll about local +Z. */
    public static Basis billboardBasis(Basis cameraBasis, float rollDegrees) {
        if (cameraBasis == null) {
            return Basis.identity()
                .roll(rollDegrees);
        }
        return new Basis(cameraBasis.right, cameraBasis.up, cameraBasis.forward).roll(rollDegrees);
    }

    /** Anchor offset for an extent: 0 start, 1 center (-extent/2), 2 end (-extent). */
    public static double anchorOffset(int anchor, double extent) {
        if (anchor == 1) {
            return -extent * 0.5D;
        }
        if (anchor == 2) {
            return -extent;
        }
        return 0.0D;
    }

    /** Frame physical width in blocks: pixel width multiplied by blocks-per-pixel scale. */
    public static double framePhysicalWidth(GlassesWorldEntry frame) {
        return frame == null ? 0.0D : frame.width * (double) frame.scale;
    }

    /** Frame physical height in blocks: pixel height multiplied by blocks-per-pixel scale. */
    public static double framePhysicalHeight(GlassesWorldEntry frame) {
        return frame == null ? 0.0D : frame.height * (double) frame.scale;
    }

    /** Map a frame-local pixel coordinate into blocks relative to the frame node origin. */
    public static Vec3 frameLocalPoint(double pixelX, double pixelY, double blocksPerPixel) {
        return new Vec3(pixelX * blocksPerPixel, pixelY * blocksPerPixel, 0.0D);
    }

    /** Map a frame-local pixel coordinate using the frame's own blocks-per-pixel scale. */
    public static Vec3 frameLocalPoint(double pixelX, double pixelY, GlassesWorldEntry frame) {
        return frameLocalPoint(pixelX, pixelY, frame == null ? 0.0D : frame.scale);
    }

    /**
     * Frame corners relative to the frame node origin, in blocks, in bottom-left, bottom-right, top-right, top-left
     * order. The frame's own blocks-per-pixel scale is included; a parent scale is not.
     */
    public static Vec3[] frameLocalCorners(GlassesWorldEntry frame) {
        if (frame == null) {
            return new Vec3[0];
        }
        double width = framePhysicalWidth(frame);
        double height = framePhysicalHeight(frame);
        double left = anchorOffset(frame.anchorX, width);
        double bottom = anchorOffset(frame.anchorY, height);
        return new Vec3[] { new Vec3(left, bottom, 0.0D), new Vec3(left + width, bottom, 0.0D),
            new Vec3(left + width, bottom + height, 0.0D), new Vec3(left, bottom + height, 0.0D) };
    }

    /** Frame corners in world coordinates, applying an extra parent scale if needed. */
    public static Vec3[] frameWorldCorners(GlassesWorldEntry frame, Basis basis, Vec3 origin, double parentScale) {
        Vec3[] local = frameLocalCorners(frame);
        Vec3[] world = new Vec3[local.length];
        for (int i = 0; i < local.length; i++) {
            world[i] = origin.add(basis.transform(local[i].multiply(parentScale)));
        }
        return world;
    }

    /** Local bounds of a box as {minX, minY, minZ, maxX, maxY, maxZ}, including anchors, in unscaled blocks. */
    public static double[] boxLocalBounds(GlassesWorldEntry box) {
        if (box == null) {
            return new double[] { 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D };
        }
        double minX = anchorOffset(box.anchorX, box.width);
        double minY = anchorOffset(box.anchorY, box.height);
        double minZ = anchorOffset(box.anchorZ, box.depth);
        return new double[] { minX, minY, minZ, minX + box.width, minY + box.height, minZ + box.depth };
    }

    /**
     * Eight local box corners in unscaled blocks. Corner index bits are 1=X, 2=Y, 4=Z, so index 0 is
     * (minX, minY, minZ) and index 7 is (maxX, maxY, maxZ).
     */
    public static Vec3[] boxLocalCorners(GlassesWorldEntry box) {
        double[] bounds = boxLocalBounds(box);
        Vec3[] corners = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            double x = (i & 1) == 0 ? bounds[0] : bounds[3];
            double y = (i & 2) == 0 ? bounds[1] : bounds[4];
            double z = (i & 4) == 0 ? bounds[2] : bounds[5];
            corners[i] = new Vec3(x, y, z);
        }
        return corners;
    }

    /** World-space box corners, applying the node basis, world origin and effective scale. */
    public static Vec3[] boxWorldCorners(GlassesWorldEntry box, Basis basis, Vec3 origin, double scale) {
        Vec3[] local = boxLocalCorners(box);
        Vec3[] world = new Vec3[local.length];
        for (int i = 0; i < local.length; i++) {
            world[i] = origin.add(basis.transform(local[i].multiply(scale)));
        }
        return world;
    }

    /**
     * Line endpoints relative to the line node origin in unscaled blocks. The line's position is its start point;
     * anchors shift both endpoints by the anchored bounding extent, matching 2D anchor behavior.
     */
    public static Vec3[] lineLocalEndpoints(GlassesWorldEntry line) {
        if (line == null) {
            return new Vec3[] { new Vec3(0.0D, 0.0D, 0.0D), new Vec3(0.0D, 0.0D, 0.0D) };
        }
        double endX = line.x2 - line.x;
        double endY = line.y2 - line.y;
        double endZ = line.z2 - line.z;
        Vec3 shift = new Vec3(
            anchorOffset(line.anchorX, Math.abs(endX)),
            anchorOffset(line.anchorY, Math.abs(endY)),
            anchorOffset(line.anchorZ, Math.abs(endZ)));
        return new Vec3[] { shift, new Vec3(endX, endY, endZ).add(shift) };
    }

    /** World-space line endpoints. */
    public static Vec3[] lineWorldEndpoints(GlassesWorldEntry line, Basis basis, Vec3 origin, double scale) {
        Vec3[] local = lineLocalEndpoints(line);
        return new Vec3[] { origin.add(basis.transform(local[0].multiply(scale))),
            origin.add(basis.transform(local[1].multiply(scale))) };
    }

    /** Local bounding radius of a drawable in blocks, including the object's own scale where appropriate. */
    public static double boundingRadius(GlassesWorldEntry entry) {
        if (entry == null) {
            return 0.0D;
        }
        if (entry.type == GlassesWorldEntry.WORLD_BOX) {
            return Math.sqrt(entry.width * entry.width + entry.height * entry.height + entry.depth * entry.depth) * 0.5D
                * entry.scale;
        }
        if (entry.type == GlassesWorldEntry.WORLD_FRAME) {
            double width = framePhysicalWidth(entry);
            double height = framePhysicalHeight(entry);
            return Math.hypot(width, height) * 0.5D;
        }
        if (entry.type == GlassesWorldEntry.WORLD_LINE) {
            double dx = entry.x2 - entry.x;
            double dy = entry.y2 - entry.y;
            double dz = entry.z2 - entry.z;
            return Math.sqrt(dx * dx + dy * dy + dz * dz) * 0.5D * entry.scale + entry.thickness * entry.scale * 0.5D;
        }
        return 0.0D;
    }

    /**
     * Range/fade opacity. A non-positive range disables range limiting. Within {@code range - fade} alpha is 1;
     * between that boundary and {@code range} it fades linearly to 0, and at or beyond range it is 0.
     */
    public static float rangeFadeAlpha(double distance, double maxRange, double fade) {
        if (maxRange <= 0.0D) {
            return 1.0F;
        }
        if (distance >= maxRange) {
            return 0.0F;
        }
        if (fade <= 0.0D) {
            return distance < maxRange ? 1.0F : 0.0F;
        }
        double fadeStart = Math.max(0.0D, maxRange - fade);
        if (distance <= fadeStart) {
            return 1.0F;
        }
        double alpha = (maxRange - distance) / fade;
        return (float) Math.max(0.0D, Math.min(1.0D, alpha));
    }

    /** Alias for {@link #rangeFadeAlpha(double, double, double)}. */
    public static float fadeAlpha(double distance, double maxRange, double fade) {
        return rangeFadeAlpha(distance, maxRange, fade);
    }

    /** Subtract two world positions in double precision before any float cast. */
    public static Vec3 cameraRelative(Vec3 worldPoint, Vec3 cameraPosition) {
        return new Vec3(
            worldPoint.x - cameraPosition.x,
            worldPoint.y - cameraPosition.y,
            worldPoint.z - cameraPosition.z);
    }

    /** Camera-relative subtraction that converts to float only after the double subtraction. */
    public static float[] cameraRelativeFloat(Vec3 worldPoint, Vec3 cameraPosition) {
        return new float[] { (float) (worldPoint.x - cameraPosition.x), (float) (worldPoint.y - cameraPosition.y),
            (float) (worldPoint.z - cameraPosition.z) };
    }

    /**
     * Project a world point through a pure perspective camera. The camera basis uses eye-space right/up/back axes as
     * returned by {@link #cameraBasisFromModelview(float[])}; camera-relative points in front of the camera have a
     * negative eye-space Z (positive depth).
     */
    public static ProjectedPoint project(Vec3 worldPoint, Vec3 cameraPosition, Basis cameraBasis, double fovYDegrees,
        double aspect, double near, double far) {
        Vec3 delta = cameraRelative(worldPoint, cameraPosition);
        double eyeX = delta.dot(cameraBasis.right);
        double eyeY = delta.dot(cameraBasis.up);
        double eyeZ = delta.dot(cameraBasis.forward);
        double depth = -eyeZ;
        if (depth <= EPSILON || aspect <= 0.0D || near <= 0.0D || far <= near) {
            return ProjectedPoint.invisible(depth);
        }
        double fovRadians = Math.toRadians(fovYDegrees);
        double tanHalfFov = Math.tan(fovRadians * 0.5D);
        if (!(tanHalfFov > EPSILON) || !Double.isFinite(tanHalfFov)) {
            return ProjectedPoint.invisible(depth);
        }
        double focal = 1.0D / tanHalfFov;
        double ndcX = eyeX * focal / aspect / depth;
        double ndcY = eyeY * focal / depth;
        double zNumerator = (far + near) / (near - far) * eyeZ + (2.0D * far * near) / (near - far);
        double ndcZ = zNumerator / depth;
        boolean visible = depth >= near - EPSILON && depth <= far + EPSILON
            && ndcX >= -1.0D - EPSILON
            && ndcX <= 1.0D + EPSILON
            && ndcY >= -1.0D - EPSILON
            && ndcY <= 1.0D + EPSILON
            && ndcZ >= -1.0D - EPSILON
            && ndcZ <= 1.0D + EPSILON;
        return new ProjectedPoint(ndcX, ndcY, ndcZ, depth, visible);
    }
}
