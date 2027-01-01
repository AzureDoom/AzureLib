package mod.azure.azurelib.util.client;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
import it.unimi.dsi.fastutil.ints.IntIntImmutablePair;
import it.unimi.dsi.fastutil.ints.IntIntPair;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.nio.FloatBuffer;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.cache.object.GeoCube;
import mod.azure.azurelib.model.AzBone;

/**
 * Helper class for various methods and functions useful while rendering
 */
public final class RenderUtils {

    private static final Matrix4f INVERT_SCRATCH = new Matrix4f();

    private static final Quaternion QX = new Quaternion(0, 0, 0, 1);

    private static final Quaternion QY = new Quaternion(0, 0, 0, 1);

    private static final Quaternion QZ = new Quaternion(0, 0, 0, 1);

    private static final Matrix4f POSE_ROTATION = new Matrix4f();

    private static final Matrix3f NORMAL_ROTATION = new Matrix3f();

    private static final FloatBuffer POSE_ROTATION_BUFFER = FloatBuffer.wrap(new float[16]);

    private static final FloatBuffer NORMAL_ROTATION_BUFFER = FloatBuffer.wrap(new float[9]);

    public static void translateMatrixToBone(PoseStack poseStack, AzBone bone) {
        poseStack.translate(-bone.getPosX() / 16f, bone.getPosY() / 16f, bone.getPosZ() / 16f);
    }

    public static void rotateMatrixAroundBone(PoseStack poseStack, AzBone bone) {
        var rz = bone.getRotZ();
        var ry = bone.getRotY();
        var rx = bone.getRotX();

        if (rz != 0f) {
            setQuatFromRotZ(QZ, rz);
            rotatePose(poseStack, QZ);
        }
        if (ry != 0f) {
            setQuatFromRotY(QY, ry);
            rotatePose(poseStack, QY);
        }
        if (rx != 0f) {
            setQuatFromRotX(QX, rx);
            rotatePose(poseStack, QX);
        }
    }

    public static void rotateMatrixAroundCube(PoseStack poseStack, GeoCube cube) {
        Vec3 rotation = cube.rotation();

        if (rotation.z() != 0f) {
            setQuatFromRotZ(QZ, (float) rotation.z());
            rotatePose(poseStack, QZ);
        }
        if (rotation.y() != 0f) {
            setQuatFromRotY(QY, (float) rotation.y());
            rotatePose(poseStack, QY);
        }
        if (rotation.x() != 0f) {
            setQuatFromRotX(QX, (float) rotation.x());
            rotatePose(poseStack, QX);
        }
    }

    public static void scaleMatrixForBone(PoseStack poseStack, AzBone bone) {
        var x = bone.getScaleX();
        var y = bone.getScaleY();
        var z = bone.getScaleZ();

        if (x == 1f && y == 1f && z == 1f) {
            return;
        }

        poseStack.scale(x, y, z);
    }

    public static void translateToPivotPoint(PoseStack poseStack, GeoCube cube) {
        Vec3 pivot = cube.pivot();
        poseStack.translate(pivot.x() / 16f, pivot.y() / 16f, pivot.z() / 16f);
    }

    public static void translateToPivotPoint(PoseStack poseStack, AzBone bone) {
        poseStack.translate(bone.getPivotX() / 16f, bone.getPivotY() / 16f, bone.getPivotZ() / 16f);
    }

    public static void translateAwayFromPivotPoint(PoseStack poseStack, GeoCube cube) {
        Vec3 pivot = cube.pivot();

        poseStack.translate(-pivot.x() / 16f, -pivot.y() / 16f, -pivot.z() / 16f);
    }

    public static void translateAwayFromPivotPoint(PoseStack poseStack, AzBone bone) {
        poseStack.translate(-bone.getPivotX() / 16f, -bone.getPivotY() / 16f, -bone.getPivotZ() / 16f);
    }

    public static void translateAndRotateMatrixForBone(PoseStack poseStack, AzBone bone) {
        translateToPivotPoint(poseStack, bone);
        rotateMatrixAroundBone(poseStack, bone);
    }

    public static void prepMatrixForBone(PoseStack poseStack, AzBone bone) {
        translateMatrixToBone(poseStack, bone);
        translateToPivotPoint(poseStack, bone);
        rotateMatrixAroundBone(poseStack, bone);
        scaleMatrixForBone(poseStack, bone);
        translateAwayFromPivotPoint(poseStack, bone);
    }

    /**
     * Inverts {@code inputMatrix} and multiplies it by {@code baseMatrix}, returning the result as a new
     * {@link Matrix4f}. Uses a static scratch buffer for the inversion to avoid per-call heap allocation.
     */
    public static Matrix4f invertAndMultiplyMatrices(Matrix4f baseMatrix, Matrix4f inputMatrix) {
        INVERT_SCRATCH.load(inputMatrix);
        INVERT_SCRATCH.invert();
        INVERT_SCRATCH.multiply(baseMatrix);
        return new Matrix4f(INVERT_SCRATCH);
    }

    /**
     * Rotates the given pose stack to align with the facing direction and orientation of the provided animatable
     * entity.
     *
     * @param poseStack   The pose stack to apply the rotations to.
     * @param animatable  The entity whose rotation values will be used for transformation.
     * @param partialTick The partial tick time used to interpolate the entity's rotation.
     */
    public static void faceRotation(PoseStack poseStack, Entity animatable, float partialTick) {
        poseStack.mulPose(
            Vector3f.YP.rotationDegrees(Mth.lerp(partialTick, animatable.yRotO, animatable.getYRot()) - 90)
        );
        poseStack.mulPose(Vector3f.ZP.rotationDegrees(Mth.lerp(partialTick, animatable.xRotO, animatable.getXRot())));
    }

    /**
     * Returns a new {@link Matrix4f} equal to {@code matrix} translated by {@code vector}. The original matrix is not
     * mutated.
     */
    public static Matrix4f translateMatrix(Matrix4f matrix, Vector3f vector) {
        Matrix4f copy = matrix.copy();
        copy.translate(vector);
        return copy;
    }

    /**
     * Translates {@code matrix} in-place by {@code vector} and returns it. Use this instead of {@link #translateMatrix}
     * when you already own the matrix and don't need the original preserved, to avoid the extra allocation.
     */
    public static Matrix4f translateMatrixInPlace(Matrix4f matrix, Vector3f vector) {
        matrix.translate(vector);
        return matrix;
    }

    private static void rotatePose(PoseStack poseStack, Quaternion q) {
        var i = q.i();
        var j = q.j();
        var k = q.k();
        var r = q.r();
        var ii = 2f * i * i;
        var jj = 2f * j * j;
        var kk = 2f * k * k;
        var ij = i * j;
        var jk = j * k;
        var ki = k * i;
        var ir = i * r;
        var jr = j * r;
        var kr = k * r;

        setRotation(0, 0, 1f - jj - kk);
        setRotation(1, 1, 1f - kk - ii);
        setRotation(2, 2, 1f - ii - jj);
        setRotation(1, 0, 2f * (ij + kr));
        setRotation(0, 1, 2f * (ij - kr));
        setRotation(2, 0, 2f * (ki - jr));
        setRotation(0, 2, 2f * (ki + jr));
        setRotation(2, 1, 2f * (jk + ir));
        setRotation(1, 2, 2f * (jk - ir));
        POSE_ROTATION_BUFFER.put(15, 1f);

        POSE_ROTATION.load(POSE_ROTATION_BUFFER);
        NORMAL_ROTATION.load(NORMAL_ROTATION_BUFFER);

        var last = poseStack.last();
        last.pose().multiply(POSE_ROTATION);
        last.normal().mul(NORMAL_ROTATION);
    }

    private static void setRotation(int row, int column, float value) {
        POSE_ROTATION_BUFFER.put(column * 4 + row, value);
        NORMAL_ROTATION_BUFFER.put(column * 3 + row, value);
    }

    private static void setQuatFromRotX(Quaternion q, float angleRad) {
        float h = angleRad * 0.5f;
        float s = Mth.sin(h);
        float c = Mth.cos(h);
        q.set(s, 0f, 0f, c);
    }

    private static void setQuatFromRotY(Quaternion q, float angleRad) {
        float h = angleRad * 0.5f;
        float s = Mth.sin(h);
        float c = Mth.cos(h);
        q.set(0f, s, 0f, c);
    }

    private static void setQuatFromRotZ(Quaternion q, float angleRad) {
        float h = angleRad * 0.5f;
        float s = Mth.sin(h);
        float c = Mth.cos(h);
        q.set(0f, 0f, s, c);
    }

    /**
     * Gets the actual dimensions of a texture resource from a given path.<br>
     * Not performance-efficient, and should not be relied upon
     *
     * @param texture The path of the texture resource to check
     * @return The dimensions (width x height) of the texture, or null if unable to find or read the file
     */
    @Nullable
    public static IntIntPair getTextureDimensions(ResourceLocation texture) {
        if (texture == null)
            return null;

        AbstractTexture originalTexture = null;
        Minecraft mc = Minecraft.getInstance();

        try {
            originalTexture = mc.submit(() -> mc.getTextureManager().getTexture(texture)).get();
        } catch (Exception e) {
            AzureLib.LOGGER.warn("Failed to load image for id {}", texture);
            e.printStackTrace();
        }

        if (originalTexture == null)
            return null;

        NativeImage image = null;

        try {
            image = originalTexture instanceof DynamicTexture dynamicTexture
                ? dynamicTexture.getPixels()
                : NativeImage.read(mc.getResourceManager().getResource(texture).getInputStream());
        } catch (Exception e) {
            AzureLib.LOGGER.error("Failed to read image for id {}", texture);
            e.printStackTrace();
        }

        return image == null ? null : IntIntImmutablePair.of(image.getWidth(), image.getHeight());
    }

    public static double getCurrentSystemTick() {
        return System.nanoTime() / 1E6 / 50d;
    }

    /**
     * Calculates and retrieves the current game tick. The value is determined by multiplying the current rendering time
     * by 20.
     *
     * @return The current tick as a double value.
     */
    public static double getCurrentTick() {
        return Blaze3D.getTime() * 20d;
    }

    /**
     * Returns a float equivalent of a boolean.<br>
     * Output table:
     * <ul>
     * <li>true -> 1</li>
     * <li>false -> 0</li>
     * </ul>
     */
    public static float booleanToFloat(boolean input) {
        return input ? 1f : 0f;
    }

    /**
     * Converts a given double array to its {@link Vec3} equivalent
     */
    public static Vec3 arrayToVec(double[] array) {
        return new Vec3(array[0], array[1], array[2]);
    }

    /**
     * Rotates a {@link AzBone} to match a provided {@link ModelPart}'s rotations.<br>
     * Usually used for items or armor rendering to match the rotations of other non-geo model parts.
     */
    public static void matchModelPartRot(ModelPart from, AzBone to) {
        to.updateRotation(-from.xRot, -from.yRot, from.zRot);
    }

    /**
     * If a {@link GeoCube} is a 2d plane the {@link mod.azure.azurelib.cache.object.GeoQuad Quad's} normal is inverted
     * in an intersecting plane,it can cause issues with shaders and other lighting tasks.<br>
     * This performs a pseudo-ABS function to help resolve some of those issues.
     */
    public static void fixInvertedFlatCube(GeoCube cube, Vector3f normal) {
        fixInvertedFlatCube(cube.normalFlips(), normal);
    }

    /**
     * {@link #fixInvertedFlatCube(GeoCube, Vector3f)} with the cube's flip flags already worked out; see
     * {@link GeoCube#normalFlips()}.
     */
    public static void fixInvertedFlatCube(int normalFlips, Vector3f normal) {
        if (normalFlips == 0)
            return;

        if (normal.x() < 0 && (normalFlips & GeoCube.FLIP_X) != 0)
            normal.mul(-1, 1, 1);

        if (normal.y() < 0 && (normalFlips & GeoCube.FLIP_Y) != 0)
            normal.mul(1, -1, 1);

        if (normal.z() < 0 && (normalFlips & GeoCube.FLIP_Z) != 0)
            normal.mul(1, 1, -1);
    }

    /**
     * Converts a {@link Direction} to a rotational float for rotation purposes
     */
    public static float getDirectionAngle(Direction direction) {
        return switch (direction) {
            case SOUTH -> 90f;
            case NORTH -> 270f;
            case EAST -> 180f;
            default -> 0f;
        };
    }

    private RenderUtils() {
        throw new UnsupportedOperationException();
    }
}
