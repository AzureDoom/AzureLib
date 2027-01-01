package mod.azure.azurelib.render.vertex;

import mod.azure.azurelib.util.math.Matrix3f;
import mod.azure.azurelib.util.math.Matrix4f;
import mod.azure.azurelib.util.math.Vector3f;
import mod.azure.azurelib.util.math.Vector4f;

/**
 * A vertex sink mirroring the 1.18 {@code com.mojang.blaze3d.vertex.VertexConsumer} API. Vertices can either be
 * submitted in one call with
 * {@link #vertex(float, float, float, float, float, float, float, float, float, int, int, float, float, float)} or
 * built element-by-element and finished with {@link #endVertex()}.
 */
public abstract class VertexConsumer {

    public abstract VertexConsumer vertex(double x, double y, double z);

    public abstract VertexConsumer color(int red, int green, int blue, int alpha);

    public abstract VertexConsumer uv(float u, float v);

    public abstract VertexConsumer overlayCoords(int u, int v);

    public abstract VertexConsumer uv2(int u, int v);

    public abstract VertexConsumer normal(float x, float y, float z);

    public abstract void endVertex();

    public void vertex(
        float x,
        float y,
        float z,
        float red,
        float green,
        float blue,
        float alpha,
        float texU,
        float texV,
        int overlayUV,
        int lightmapUV,
        float normalX,
        float normalY,
        float normalZ
    ) {
        this.vertex(x, y, z);
        this.color(red, green, blue, alpha);
        this.uv(texU, texV);
        this.overlayCoords(overlayUV);
        this.uv2(lightmapUV);
        this.normal(normalX, normalY, normalZ);
        this.endVertex();
    }

    public VertexConsumer color(float red, float green, float blue, float alpha) {
        return this.color((int) (red * 255.0F), (int) (green * 255.0F), (int) (blue * 255.0F), (int) (alpha * 255.0F));
    }

    public VertexConsumer uv2(int lightmapUV) {
        return this.uv2(lightmapUV & 0xFFFF, lightmapUV >> 16 & 0xFFFF);
    }

    public VertexConsumer overlayCoords(int overlayUV) {
        return this.overlayCoords(overlayUV & 0xFFFF, overlayUV >> 16 & 0xFFFF);
    }

    public VertexConsumer vertex(Matrix4f matrix, float x, float y, float z) {
        Vector4f vector = new Vector4f(x, y, z, 1.0F);
        vector.transform(matrix);
        return this.vertex(vector.x(), vector.y(), vector.z());
    }

    public VertexConsumer normal(Matrix3f matrix, float x, float y, float z) {
        Vector3f vector = new Vector3f(x, y, z);
        vector.transform(matrix);
        return this.normal(vector.x(), vector.y(), vector.z());
    }
}
