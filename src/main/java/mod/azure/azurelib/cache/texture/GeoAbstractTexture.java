package mod.azure.azurelib.cache.texture;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.ResourceManager;
import net.minecraft.util.ResourceLocation;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.imageio.ImageIO;

import mod.azure.azurelib.platform.Services;

/**
 * Abstract texture wrapper for AzureLib textures. On 1.6.4 all texture loading already happens on the client thread,
 * so the upload task returned by {@link #loadTexture(ResourceManager, Minecraft)} is executed immediately.
 */
public abstract class GeoAbstractTexture extends AbstractTexture {

    /**
     * Generates the texture instance for the given path with the given appendix if it hasn't already been generated
     */
    protected static void generateTexture(
        ResourceLocation texturePath,
        Consumer<TextureManager> textureManagerConsumer
    ) {
        TextureManager textureManager = Minecraft.getMinecraft().getTextureManager();
        TextureObject existing = textureManager.getTexture(texturePath);

        if (!(existing instanceof GeoAbstractTexture))
            textureManagerConsumer.accept(textureManager);
    }

    static void deleteTexture(TextureManager textureManager, ResourceLocation location) {
        TextureObject texture = textureManager.getTexture(location);

        if (texture != null) {
            GL11.glDeleteTextures(texture.getGlTextureId());
        }
    }

    protected void deleteGlTexture() {
        if (this.glTextureId != -1) {
            GL11.glDeleteTextures(this.glTextureId);
            this.glTextureId = -1;
        }
    }

    @Override
    public final void loadTexture(ResourceManager resourceManager) throws IOException {
        Runnable uploadTask = loadTexture(resourceManager, Minecraft.getMinecraft());

        if (uploadTask != null)
            uploadTask.run();
    }

    /**
     * Debugging function to write out the generated glowmap image to disk
     */
    protected void printDebugImageToDisk(ResourceLocation id, BufferedImage newImage) {
        try {
            File file = new File(Services.PLATFORM.getGameDir().toFile(), "GeoTexture Debug Printouts");

            if (!file.exists()) {
                file.mkdirs();
            } else if (!file.isDirectory()) {
                file.delete();
                file.mkdirs();
            }

            file = new File(file, id.getResourcePath().replace('/', '.'));

            if (!file.exists())
                file.createNewFile();

            ImageIO.write(newImage, "png", file);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Called at {@link AbstractTexture#loadTexture} time to prepare the texture. Return a task that performs the GL
     * upload, or {@code null} if there's nothing to upload.
     */
    @Nullable
    protected abstract Runnable loadTexture(ResourceManager resourceManager, Minecraft mc) throws IOException;

    /**
     * No-frills helper method for uploading {@link BufferedImage images} into memory for use
     */
    public static void uploadSimple(int texture, BufferedImage image, boolean blur, boolean clamp) {
        TextureUtil.uploadTextureImageAllocate(texture, image, blur, clamp);
    }

    public static ResourceLocation appendToPath(ResourceLocation location, String suffix) {
        String path = location.getResourcePath();
        int i = path.lastIndexOf('.');

        return new ResourceLocation(location.getResourceDomain(), path.substring(0, i) + suffix + path.substring(i));
    }
}
