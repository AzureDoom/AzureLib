package mod.azure.azurelib.cache.texture;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureObject;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.Resource;
import net.minecraft.client.resources.ResourceManager;
import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.client.resources.data.TextureMetadataSection;
import net.minecraft.util.ResourceLocation;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.util.AzureLibUtil;
import mod.azure.azurelib.util.client.RenderUtils;

/**
 * Wrapper for {@link SimpleTexture SimpleTexture} implementation allowing for animated textures for AzureLib models.
 * <p>
 * On modern versions AzureLib swaps plain textures for this class through a {@code TextureManager} mixin. On 1.6.4 the
 * swap happens lazily in {@link #ensureLoaded(ResourceLocation)}, which every AzureLib render pipeline calls (via
 * {@link #setAndUpdate(ResourceLocation)}) before drawing: textures with an {@code animation} section in their
 * {@code .mcmeta} are loaded as an {@link AnimatableTexture}, everything else is left to vanilla.
 */
public class AnimatableTexture extends SimpleTexture {

    private final ResourceLocation location;

    /** Per-location result of the "is this an animated texture?" check. Cleared on resource reload. */
    private static final Map<ResourceLocation, Boolean> ANIMATION_CACHE = new HashMap<>();

    private static final Map<Class<?>, Method> SET_ANIMATION_FRAME = new HashMap<>();

    protected AnimationContents animationContents = null;

    protected boolean isAnimated = false;

    public AnimatableTexture(final ResourceLocation location) {
        super(location);
        this.location = location;
    }

    /**
     * Forget which textures were found to be animated. Called after every resource reload.
     */
    public static void onResourceReload() {
        ANIMATION_CACHE.clear();
    }

    /**
     * Make sure the texture at the given location is loaded, and loaded as an {@link AnimatableTexture} if its
     * {@code .mcmeta} declares an animation.
     */
    public static void ensureLoaded(ResourceLocation location) {
        Boolean cached = ANIMATION_CACHE.get(location);

        if (cached != null)
            return;

        TextureManager textureManager = Minecraft.getMinecraft().getTextureManager();
        TextureObject current = textureManager.getTexture(location);

        if (current instanceof AnimatableTexture) {
            ANIMATION_CACHE.put(location, ((AnimatableTexture) current).isAnimated());
            return;
        }

        if (current != null && current.getClass() != SimpleTexture.class) {
            // Someone else manages this texture (dynamic, atlas, another mod's custom type); leave it alone.
            ANIMATION_CACHE.put(location, false);
            return;
        }

        if (!hasAnimationMetadata(location)) {
            ANIMATION_CACHE.put(location, false);
            return;
        }

        AnimatableTexture animatableTexture = new AnimatableTexture(location);

        if (current != null)
            GeoAbstractTexture.deleteTexture(textureManager, location);

        if (!textureManager.loadTexture(location, animatableTexture)) {
            AzureLib.LOGGER.error("Failed to load texture {}", location);
            ANIMATION_CACHE.put(location, false);
            return;
        }

        ANIMATION_CACHE.put(location, animatableTexture.isAnimated());
    }

    private static boolean hasAnimationMetadata(ResourceLocation texture) {
        try {
            Resource resource = Minecraft.getMinecraft().getResourceManager().getResource(texture);
            try (InputStream stream = resource.getInputStream()) {
                return resource.hasMetadata() && resource.getMetadata("animation") != null;
            }
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void loadTexture(ResourceManager manager) throws IOException {
        if (this.glTextureId != -1) {
            GL11.glDeleteTextures(this.glTextureId);
            this.glTextureId = -1;
        }

        BufferedImage image;
        AnimationMetadataSection animMeta = null;
        boolean blur = false;
        boolean clamp = false;

        Resource resource = manager.getResource(this.location);

        try (InputStream stream = resource.getInputStream()) {
            image = ImageIO.read(stream);

            if (resource.hasMetadata()) {
                animMeta = (AnimationMetadataSection) resource.getMetadata("animation");
                TextureMetadataSection textureMeta = (TextureMetadataSection) resource.getMetadata("texture");

                if (textureMeta != null) {
                    blur = textureMeta.getTextureBlur();
                    clamp = textureMeta.getTextureClamp();
                }
            }
        }

        if (image == null) {
            throw new IOException("Invalid texture image: " + this.location);
        }

        AnimationContents previous = this.animationContents;
        this.animationContents = null;
        this.isAnimated = false;

        if (animMeta != null) {
            AnimationContents contents = new AnimationContents(image, animMeta);

            if (contents.isValid()) {
                this.animationContents = contents;
                this.isAnimated = true;
            }
        }

        if (!this.isAnimated) {
            // Not (validly) animated: behave exactly like a SimpleTexture.
            TextureUtil.uploadTextureImageAllocate(getGlTextureId(), image, blur, clamp);
            return;
        }

        this.animationContents.animatedTexture.uploadFrame(this.animationContents.animatedTexture.currentFrame);

        ResourceLocation glowPath = GeoAbstractTexture.appendToPath(this.location, "_glowmask");
        TextureManager textureManager = Minecraft.getMinecraft().getTextureManager();

        if (previous != null && textureManager.getTexture(glowPath) instanceof AutoGlowingTexture) {
            // The glowmask was built against the previous animation contents, rebuild it against these.
            GeoAbstractTexture.deleteTexture(textureManager, glowPath);
            textureManager.loadTexture(glowPath, new AutoGlowingTexture(this.location, glowPath));
        }
    }

    public boolean isAnimated() {
        return this.isAnimated;
    }

    int frameWidth() {
        return this.animationContents == null ? 0 : this.animationContents.frameWidth;
    }

    int frameHeight() {
        return this.animationContents == null ? 0 : this.animationContents.frameHeight;
    }

    void setGlowMaskTexture(AutoGlowingTexture texture, BufferedImage baseImage, BufferedImage glowMask) {
        if (this.animationContents != null)
            this.animationContents.animatedTexture.setGlowMaskTexture(texture, baseImage, glowMask);
    }

    void setEmissiveMapTexture(EmissiveMapTexture texture, BufferedImage image) {
        if (this.animationContents != null) {
            this.animationContents.animatedTexture.setEmissiveMapTexture(texture, image);
        }
    }

    void forceFrameUpload() {
        if (this.animationContents != null) {
            this.animationContents.animatedTexture.invalidateAllocations();
            this.animationContents.animatedTexture.uploadFrame(this.animationContents.animatedTexture.currentFrame);
        }
    }

    public static void setAndUpdate(ResourceLocation texturePath) {
        setAndUpdate(texturePath, (int) RenderUtils.getCurrentTick());
    }

    /**
     * Ensures the texture is loaded (as an {@link AnimatableTexture} when animated) and advances its animation to the
     * given tick.
     */
    public static void setAndUpdate(ResourceLocation texturePath, int frameTick) {
        if (texturePath == null)
            return;

        ensureLoaded(texturePath);
        TextureObject texture = Minecraft.getMinecraft().getTextureManager().getTexture(texturePath);

        if (texture instanceof AnimatableTexture) {
            ((AnimatableTexture) texture).setAnimationFrame(frameTick);
        } else if (texture != null) {
            Method method = SET_ANIMATION_FRAME.computeIfAbsent(texture.getClass(), type -> {
                try {
                    return type.getMethod("setAnimationFrame", int.class);
                } catch (NoSuchMethodException e) {
                    return null;
                }
            });

            if (method != null) {
                try {
                    method.invoke(texture, frameTick);
                } catch (ReflectiveOperationException ignored) {}
            }
        }
    }

    public void setAnimationFrame(int tick) {
        if (this.animationContents != null)
            this.animationContents.animatedTexture.setCurrentFrame(tick);
    }

    private static final class Frame {

        private final int index;

        private final int time;

        private Frame(int index, int time) {
            this.index = index;
            this.time = time;
        }

        int index() {
            return this.index;
        }

        int time() {
            return this.time;
        }
    }

    protected class AnimationContents {

        protected final int frameWidth;

        protected final int frameHeight;

        protected final Texture animatedTexture;

        private AnimationContents(BufferedImage image, AnimationMetadataSection animMeta) {
            int width = image.getWidth();
            int height = image.getHeight();
            int metaWidth = animMeta.getFrameWidth();
            int metaHeight = animMeta.getFrameHeight();

            // Same rules as 1.18's AnimationMetadataSection#getFrameSize
            if (metaWidth != -1) {
                this.frameWidth = metaWidth;
                this.frameHeight = metaHeight != -1 ? metaHeight : height;
            } else if (metaHeight != -1) {
                this.frameWidth = width;
                this.frameHeight = metaHeight;
            } else {
                int size = Math.min(width, height);
                this.frameWidth = size;
                this.frameHeight = size;
            }

            this.animatedTexture = generateAnimatedTexture(image, animMeta);
        }

        private boolean isValid() {
            return this.animatedTexture != null;
        }

        private Texture generateAnimatedTexture(BufferedImage image, AnimationMetadataSection animMeta) {
            if (
                this.frameWidth <= 0 || this.frameHeight <= 0 || !AzureLibUtil.isMultipleOf(
                    image.getWidth(),
                    this.frameWidth
                ) || !AzureLibUtil.isMultipleOf(image.getHeight(), this.frameHeight)
            ) {
                AzureLib.LOGGER.error(
                    "Image {} size {},{} is not multiple of frame size {},{}",
                    AnimatableTexture.this.location,
                    image.getWidth(),
                    image.getHeight(),
                    this.frameWidth,
                    this.frameHeight
                );
                return null;
            }

            int columns = image.getWidth() / this.frameWidth;
            int rows = image.getHeight() / this.frameHeight;
            int frameCount = columns * rows;
            List<Frame> frames = new ArrayList<>();

            for (int i = 0; i < animMeta.getFrameCount(); i++) {
                frames.add(new Frame(animMeta.getFrameIndex(i), animMeta.getFrameTimeSingle(i)));
            }

            if (frames.isEmpty()) {
                for (int frame = 0; frame < frameCount; ++frame) {
                    frames.add(new Frame(frame, animMeta.getFrameTime()));
                }
            } else {
                int index = 0;
                Set<Integer> unusedFrames = new HashSet<>();

                for (Frame frame : frames) {
                    if (frame.time <= 0) {
                        AzureLib.LOGGER.warn(
                            "Invalid frame duration on sprite {} frame {}: {}",
                            AnimatableTexture.this.location,
                            index,
                            frame.time
                        );
                        unusedFrames.add(frame.index);
                    } else if (frame.index < 0 || frame.index >= frameCount) {
                        AzureLib.LOGGER.warn(
                            "Invalid frame index on sprite {} frame {}: {}",
                            AnimatableTexture.this.location,
                            index,
                            frame.index
                        );
                        unusedFrames.add(frame.index);
                    }

                    index++;
                }

                if (!unusedFrames.isEmpty())
                    AzureLib.LOGGER.warn(
                        "Unused frames in sprite {}: {}",
                        AnimatableTexture.this.location,
                        Arrays.toString(unusedFrames.toArray())
                    );
            }

            frames.removeIf(frame -> frame.time <= 0 || frame.index < 0 || frame.index >= frameCount);

            return frames.isEmpty()
                ? null
                : new Texture(image, frames.toArray(new Frame[0]), columns, false); // 1.6.4 animation metadata has no
            // "interpolate" flag
        }

        public class Texture {

            private BufferedImage baseImage;

            private final Frame[] frames;

            private final int framePanelSize;

            private final boolean interpolating;

            private final int totalFrameTime;

            protected int glowMaskTextureId = -1;

            protected BufferedImage glowmaskImage = null;

            protected BufferedImage glowmaskInterpolatedFrame = null;

            private final Map<ResourceLocation, EmissiveFrame> emissiveFrames = new HashMap<>();

            private final class EmissiveFrame {

                final EmissiveMapTexture texture;

                final BufferedImage image;

                final int[] pixels;

                int allocatedId = -1;

                EmissiveFrame(EmissiveMapTexture texture, BufferedImage image) {
                    this.texture = texture;
                    this.image = image;
                    this.pixels = argbPixels(image);
                }
            }

            private int currentFrame;

            private int currentSubframe;

            private final int[] frameBuffer;

            private final int[] nextFrameBuffer;

            private int[] basePixels;

            private int[] glowmaskPixels;

            private int allocatedBaseId = -1;

            private int allocatedGlowmaskId = -1;

            private Texture(BufferedImage baseImage, Frame[] frames, int framePanelSize, boolean interpolating) {
                this.baseImage = baseImage;
                this.frames = frames;
                this.framePanelSize = framePanelSize;
                this.interpolating = interpolating;
                this.frameBuffer = new int[AnimationContents.this.frameWidth * AnimationContents.this.frameHeight];
                this.nextFrameBuffer = interpolating ? new int[this.frameBuffer.length] : null;

                int time = 0;

                for (Frame frame : this.frames) {
                    time += frame.time;
                }

                this.totalFrameTime = time;
                this.currentFrame = this.frames[0].index;
            }

            private int getFrameX(int frameIndex) {
                return frameIndex % this.framePanelSize;
            }

            private int getFrameY(int frameIndex) {
                return frameIndex / this.framePanelSize;
            }

            public void setGlowMaskTexture(
                AutoGlowingTexture texture,
                BufferedImage baseImage,
                BufferedImage glowMask
            ) {
                this.glowMaskTextureId = texture.getGlTextureId();
                this.glowmaskImage = glowMask;
                this.glowmaskInterpolatedFrame = null;
                this.baseImage = baseImage;
                this.basePixels = null;
                this.glowmaskPixels = null;
                this.allocatedBaseId = -1;
                this.allocatedGlowmaskId = -1;
            }

            void setEmissiveMapTexture(EmissiveMapTexture texture, BufferedImage image) {
                if (
                    image.getWidth() != this.baseImage.getWidth()
                        || image.getHeight() != this.baseImage.getHeight()
                ) {
                    return;
                }
                ResourceLocation location = texture.generatedLocation();
                EmissiveFrame existing = this.emissiveFrames.get(location);
                if (existing != null && existing.texture == texture && existing.image == image) {
                    return;
                }
                EmissiveFrame frame = new EmissiveFrame(texture, image);
                this.emissiveFrames.put(location, frame);
                texture.registerAnimatedCoverage(
                    image,
                    AnimationContents.this.frameWidth,
                    AnimationContents.this.frameHeight
                );
                uploadEmissive(frame, this.currentFrame);
            }

            private void uploadEmissive(EmissiveFrame frame, int frameIndex) {
                int id = frame.texture.getGlTextureId();
                int width = AnimationContents.this.frameWidth;
                int height = AnimationContents.this.frameHeight;
                if (frame.allocatedId != id) {
                    TextureUtil.allocateTexture(id, width, height);
                    frame.allocatedId = id;
                }
                copyFrame(frame.pixels, frame.image.getWidth(), frameIndex, this.frameBuffer);
                TextureUtil.uploadTexture(id, this.frameBuffer, width, height);
            }

            private int[] basePixels() {
                if (this.basePixels == null) {
                    this.basePixels = argbPixels(this.baseImage);
                }

                return this.basePixels;
            }

            private int[] glowmaskPixels() {
                if (this.glowmaskPixels == null) {
                    this.glowmaskPixels = argbPixels(this.glowmaskImage);
                }

                return this.glowmaskPixels;
            }

            private int[] argbPixels(BufferedImage image) {
                int width = image.getWidth();
                int height = image.getHeight();
                return image.getRGB(0, 0, width, height, null, 0, width);
            }

            private void copyFrame(int[] sheet, int sheetWidth, int frameIndex, int[] dest) {
                int frameWidth = AnimationContents.this.frameWidth;
                int frameHeight = AnimationContents.this.frameHeight;
                int originX = getFrameX(frameIndex) * frameWidth;
                int originY = getFrameY(frameIndex) * frameHeight;

                for (int y = 0; y < frameHeight; y++) {
                    System.arraycopy(sheet, (originY + y) * sheetWidth + originX, dest, y * frameWidth, frameWidth);
                }
            }

            private void upload(int textureId, int[] pixels, boolean glowmask) {
                int frameWidth = AnimationContents.this.frameWidth;
                int frameHeight = AnimationContents.this.frameHeight;

                if (glowmask ? this.allocatedGlowmaskId != textureId : this.allocatedBaseId != textureId) {
                    TextureUtil.allocateTexture(textureId, frameWidth, frameHeight);

                    if (glowmask) {
                        this.allocatedGlowmaskId = textureId;
                    } else {
                        this.allocatedBaseId = textureId;
                    }
                }

                TextureUtil.uploadTexture(textureId, pixels, frameWidth, frameHeight);
            }

            void invalidateAllocations() {
                this.allocatedBaseId = -1;
                this.allocatedGlowmaskId = -1;
                for (EmissiveFrame frame : this.emissiveFrames.values()) {
                    frame.allocatedId = -1;
                }
            }

            void uploadFrame(int frameIndex) {
                copyFrame(basePixels(), this.baseImage.getWidth(), frameIndex, this.frameBuffer);
                upload(AnimatableTexture.this.getGlTextureId(), this.frameBuffer, false);

                if (this.glowmaskImage != null && this.glowMaskTextureId != -1) {
                    copyFrame(glowmaskPixels(), this.glowmaskImage.getWidth(), frameIndex, this.frameBuffer);
                    upload(this.glowMaskTextureId, this.frameBuffer, true);
                }
                java.util.Iterator<EmissiveFrame> iterator = this.emissiveFrames.values().iterator();
                while (iterator.hasNext()) {
                    EmissiveFrame frame = iterator.next();
                    if (!frame.texture.isCurrentImage(frame.image)) {
                        iterator.remove();
                    } else {
                        uploadEmissive(frame, frameIndex);
                    }
                }
            }

            public void setCurrentFrame(int ticks) {
                int elapsed = Math.floorMod(ticks, this.totalFrameTime);
                int lastFrame = this.currentFrame;
                for (Frame frame : this.frames) {
                    if (elapsed < frame.time) {
                        this.currentFrame = frame.index;
                        this.currentSubframe = elapsed;
                        break;
                    }
                    elapsed -= frame.time;
                }
                if (this.currentFrame != lastFrame) {
                    uploadFrame(this.currentFrame);
                }
            }

            private Frame frameForIndex(int frameIndex) {
                for (Frame frame : this.frames) {
                    if (frame.index == frameIndex)
                        return frame;
                }

                return this.frames[0];
            }

            private int framePosition(Frame target) {
                for (int i = 0; i < this.frames.length; i++) {
                    if (this.frames[i] == target)
                        return i;
                }

                return 0;
            }

            private void generateInterpolatedFrame(int textureId, int[] sheet, int sheetWidth, boolean glowmask) {
                Frame frame = frameForIndex(this.currentFrame);
                double frameProgress = 1 - (double) this.currentSubframe / (double) frame.time();
                int nextFrameIndex = this.frames[(framePosition(frame) + 1) % this.frames.length].index();

                if (frame.index() == nextFrameIndex) {
                    return;
                }

                copyFrame(sheet, sheetWidth, frame.index(), this.frameBuffer);
                copyFrame(sheet, sheetWidth, nextFrameIndex, this.nextFrameBuffer);

                for (int i = 0; i < this.frameBuffer.length; i++) {
                    int prevFramePixel = this.frameBuffer[i];
                    int nextFramePixel = this.nextFrameBuffer[i];
                    int blendedRed = interpolate(frameProgress, prevFramePixel >> 16 & 255, nextFramePixel >> 16 & 255);
                    int blendedGreen = interpolate(frameProgress, prevFramePixel >> 8 & 255, nextFramePixel >> 8 & 255);
                    int blendedBlue = interpolate(frameProgress, prevFramePixel & 255, nextFramePixel & 255);

                    this.frameBuffer[i] =
                        prevFramePixel & 0xFF000000 | blendedRed << 16 | blendedGreen << 8 | blendedBlue;
                }

                upload(textureId, this.frameBuffer, glowmask);
            }

            private int interpolate(double frameProgress, double prevColour, double nextColour) {
                return (int) (frameProgress * prevColour + (1 - frameProgress) * nextColour);
            }
        }
    }
}
