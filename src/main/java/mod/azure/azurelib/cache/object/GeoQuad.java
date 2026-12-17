/**
 * This class is a fork of the matching class found in the Geckolib repository. Original source:
 * https://github.com/bernie-g/geckolib Copyright © 2024 Bernie-G. Licensed under the MIT License.
 * https://github.com/bernie-g/geckolib/blob/main/LICENSE
 */
package mod.azure.azurelib.cache.object;

import net.minecraft.util.EnumFacing;

import java.util.Objects;

import mod.azure.azurelib.loading.json.raw.FaceUV;
import mod.azure.azurelib.util.math.Vector3f;

/**
 * Quad data holder
 */
public final class GeoQuad {

    private final GeoVertex[] vertices;

    private final Vector3f normal;

    private final EnumFacing direction;

    private static final float UV_EPSILON = 1.0E-5f;

    public GeoQuad(GeoVertex[] vertices, Vector3f normal, EnumFacing direction) {
        this.vertices = vertices;
        this.normal = normal;
        this.direction = direction;
    }

    public GeoVertex[] vertices() {
        return this.vertices;
    }

    public Vector3f normal() {
        return this.normal;
    }

    public EnumFacing direction() {
        return this.direction;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof GeoQuad))
            return false;
        GeoQuad other = (GeoQuad) o;
        return Objects.equals(this.vertices, other.vertices)
            && Objects.equals(this.normal, other.normal)
            && Objects.equals(this.direction, other.direction);
    }

    @Override
    public int hashCode() {
        int result = 0;
        result = 31 * result + Objects.hashCode(this.vertices);
        result = 31 * result + Objects.hashCode(this.normal);
        result = 31 * result + Objects.hashCode(this.direction);
        return result;
    }

    @Override
    public String toString() {
        return "GeoQuad[vertices=" + this.vertices + ", normal=" + this.normal + ", direction=" + this.direction + "]";
    }

    public static GeoQuad build(
        GeoVertex[] vertices,
        double[] uvCoords,
        double[] uvSize,
        FaceUV.Rotation uvRotation,
        float texWidth,
        float texHeight,
        boolean mirror,
        EnumFacing direction
    ) {
        return build(
            vertices,
            (float) uvCoords[0],
            (float) uvCoords[1],
            (float) uvSize[0],
            (float) uvSize[1],
            uvRotation,
            texWidth,
            texHeight,
            mirror,
            direction
        );
    }

    public static GeoQuad build(
        GeoVertex[] vertices,
        float u,
        float v,
        float uSize,
        float vSize,
        FaceUV.Rotation uvRotation,
        float texWidth,
        float texHeight,
        boolean mirror,
        EnumFacing direction
    ) {
        float uWidth = (u + uSize) / texWidth;
        float vHeight = (v + vSize) / texHeight;
        u /= texWidth;
        v /= texHeight;
        Vector3f normal = new Vector3f(
            direction.getDirectionVec().getX(),
            direction.getDirectionVec().getY(),
            direction.getDirectionVec().getZ()
        );

        if (!mirror) {
            float tempWidth = uWidth;
            uWidth = u;
            u = tempWidth;
        } else {
            normal.mul(-1, 1, 1);
        }

        float[] uvs = uvRotation.rotateUvs(u, v, uWidth, vHeight);
        vertices[0] = vertices[0].withUVs(uvs[0], uvs[1]);
        vertices[1] = vertices[1].withUVs(uvs[2], uvs[3]);
        vertices[2] = vertices[2].withUVs(uvs[4], uvs[5]);
        vertices[3] = vertices[3].withUVs(uvs[6], uvs[7]);

        return new GeoQuad(vertices, normal, direction);
    }

    public GeoQuad inverted() {
        GeoVertex[] reversed = new GeoVertex[] { vertices[0], vertices[3], vertices[2], vertices[1] };

        return new GeoQuad(reversed, new Vector3f(-normal.x(), -normal.y(), -normal.z()), direction);
    }

    public static GeoQuad clipToTexture(GeoQuad quad) {
        if (quad == null) {
            return null;
        }

        GeoVertex[] vertices = quad.vertices();
        float minU = Float.POSITIVE_INFINITY, maxU = Float.NEGATIVE_INFINITY;
        float minV = Float.POSITIVE_INFINITY, maxV = Float.NEGATIVE_INFINITY;

        for (GeoVertex vertex : vertices) {
            minU = Math.min(minU, vertex.texU());
            maxU = Math.max(maxU, vertex.texU());
            minV = Math.min(minV, vertex.texV());
            maxV = Math.max(maxV, vertex.texV());
        }

        if (
            minU >= -UV_EPSILON && maxU <= 1f + UV_EPSILON && minV >= -UV_EPSILON && maxV <= 1f + UV_EPSILON
        ) {
            return quad;
        }

        float clipMinU = Math.max(minU, 0f), clipMaxU = Math.min(maxU, 1f);
        float clipMinV = Math.max(minV, 0f), clipMaxV = Math.min(maxV, 1f);

        if (!rangeVisible(minU, maxU, clipMinU, clipMaxU) || !rangeVisible(minV, maxV, clipMinV, clipMaxV)) {
            return null;
        }

        GeoVertex v0 = vertices[0];
        GeoVertex v1 = vertices[1];
        GeoVertex v3 = vertices[3];
        float du1 = v1.texU() - v0.texU(), dv1 = v1.texV() - v0.texV();
        float du2 = v3.texU() - v0.texU(), dv2 = v3.texV() - v0.texV();
        float det = du1 * dv2 - dv1 * du2;
        GeoVertex[] clipped = new GeoVertex[vertices.length];

        if (Math.abs(det) < 1.0E-12f) {
            for (int i = 0; i < vertices.length; i++) {
                GeoVertex vertex = vertices[i];
                clipped[i] = vertex.withUVs(
                    clamp(vertex.texU(), clipMinU, clipMaxU),
                    clamp(vertex.texV(), clipMinV, clipMaxV)
                );
            }

            return new GeoQuad(clipped, quad.normal(), quad.direction());
        }

        Vector3f p0 = v0.position();
        Vector3f p1 = v1.position();
        Vector3f p3 = v3.position();

        for (int i = 0; i < vertices.length; i++) {
            GeoVertex vertex = vertices[i];
            float u = clamp(vertex.texU(), clipMinU, clipMaxU);
            float v = clamp(vertex.texV(), clipMinV, clipMaxV);
            float du = u - v0.texU(), dv = v - v0.texV();
            float a = (du * dv2 - dv * du2) / det;
            float b = (dv * du1 - du * dv1) / det;
            Vector3f position = new Vector3f(
                p0.x() + a * (p1.x() - p0.x()) + b * (p3.x() - p0.x()),
                p0.y() + a * (p1.y() - p0.y()) + b * (p3.y() - p0.y()),
                p0.z() + a * (p1.z() - p0.z()) + b * (p3.z() - p0.z())
            );

            clipped[i] = new GeoVertex(position, u, v);
        }

        return new GeoQuad(clipped, quad.normal(), quad.direction());
    }

    private static boolean rangeVisible(float min, float max, float clipMin, float clipMax) {
        if (max - min <= UV_EPSILON) {
            return min >= -UV_EPSILON && max <= 1f + UV_EPSILON;
        }

        return clipMax - clipMin > UV_EPSILON;
    }

    private static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }
}
