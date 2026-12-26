/**
 * This class is a fork of the matching class found in the Geckolib repository. Original source:
 * https://github.com/bernie-g/geckolib Copyright © 2024 Bernie-G. Licensed under the MIT License.
 * https://github.com/bernie-g/geckolib/blob/main/LICENSE
 */
package mod.azure.azurelib.common.cache.texture;

import com.mojang.blaze3d.pipeline.RenderCall;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.common.animation.AzAnimationClock;

public class AnimatableTexture extends SimpleTexture {

    protected AnimationContents animationContents;

    protected boolean isAnimated;

    public AnimatableTexture(ResourceLocation location) {
        super(location);
    }

    public static void ensureLoaded(ResourceLocation location) {
        var mc = Minecraft.getInstance();
        var manager = mc.getTextureManager();
        AbstractTexture texture = manager.getTexture(location, MissingTextureAtlasSprite.getTexture());
        if (
            texture instanceof AnimatableTexture || (texture != MissingTextureAtlasSprite.getTexture()
                && texture.getClass() != SimpleTexture.class)
        ) {
            return;
        }
        try {
            Resource resource = mc.getResourceManager().getResourceOrThrow(location);
            if (resource.metadata().getSection(AnimationMetadataSection.SERIALIZER).isPresent()) {
                manager.register(location, new AnimatableTexture(location));
            } else if (texture == MissingTextureAtlasSprite.getTexture()) {
                manager.getTexture(location);
            }
        } catch (IOException ignored) {}
    }

    @Override
    public void load(ResourceManager manager) throws IOException {
        AnimationContents next = null;
        {
            Resource resource = manager.getResourceOrThrow(this.location);
            AnimationMetadataSection metadata = resource.metadata()
                .getSection(AnimationMetadataSection.SERIALIZER)
                .orElse(null);
            if (metadata != null) {
                NativeImage image = NativeImage.read(resource.open());
                next = new AnimationContents(image, metadata);
                if (!next.isValid()) {
                    image.close();
                    next = null;
                }
            }
        }
        AnimationContents loaded = next;
        onRenderThread(() -> {
            if (this.animationContents != null && this.animationContents.isValid()) {
                this.animationContents.animatedTexture.close();
            }
            this.animationContents = loaded;
            this.isAnimated = loaded != null;
            if (loaded != null) {
                loaded.animatedTexture.uploadCurrentFrame();
            }
        });
        if (loaded == null) {
            super.load(manager);
        }
        ResourceLocation glowPath = AzAbstractTexture.appendToPath(this.location, "_glowmask");
        RenderSystem.recordRenderCall(() -> {
            var tm = Minecraft.getInstance().getTextureManager();
            if (tm.getTexture(glowPath, MissingTextureAtlasSprite.getTexture()) instanceof AutoGlowingTexture) {
                tm.register(glowPath, new AutoGlowingTexture(this.location, glowPath));
            }
        });
    }

    public boolean isAnimated() {
        return this.isAnimated;
    }

    int sheetWidth() {
        return this.animationContents.animatedTexture.baseImage.getWidth();
    }

    int sheetHeight() {
        return this.animationContents.animatedTexture.baseImage.getHeight();
    }

    void setEmissiveMapTexture(EmissiveMapTexture texture, NativeImage image) {
        if (this.animationContents != null) {
            this.animationContents.animatedTexture.setEmissiveMapTexture(texture, image);
        }
    }

    private static final ClassValue<Method> SET_ANIMATION_FRAME = new ClassValue<>() {

        @Override
        protected Method computeValue(@NotNull Class<?> type) {
            try {
                return type.getMethod("setAnimationFrame", int.class);
            } catch (NoSuchMethodException e) {
                return null;
            }
        }
    };

    public static void setAndUpdate(ResourceLocation texturePath) {
        setAndUpdate(texturePath, (int) AzAnimationClock.getCurrentTick());
    }

    public static void setAndUpdate(ResourceLocation texturePath, int frameTick) {
        if (texturePath == null) {
            return;
        }
        ensureLoaded(texturePath);
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(texturePath);
        if (texture instanceof AnimatableTexture animated) {
            animated.setAnimationFrame(frameTick);
        } else {
            Method method = SET_ANIMATION_FRAME.get(texture.getClass());
            if (method != null) {
                try {
                    method.invoke(texture, frameTick);
                } catch (ReflectiveOperationException ignored) {}
            }
        }
        RenderSystem.setShaderTexture(0, texture.getId());
    }

    public void setAnimationFrame(int tick) {
        onRenderThread(() -> {
            if (this.animationContents != null) {
                this.animationContents.animatedTexture.setCurrentFrame(tick);
            }
        });
    }

    private static void onRenderThread(RenderCall renderCall) {
        if (RenderSystem.isOnRenderThreadOrInit()) {
            renderCall.execute();
        } else {
            RenderSystem.recordRenderCall(renderCall);
        }
    }

    @Override
    public void close() {
        onRenderThread(() -> {
            if (this.animationContents != null) {
                this.animationContents.animatedTexture.close();
                this.animationContents = null;
            }
            this.isAnimated = false;
        });
    }

    private record Frame(
        int index,
        int time
    ) {}

    private static final class EmissiveAttachment {

        private final EmissiveMapTexture texture;

        private final NativeImage image;

        private int allocatedId = -1;

        private EmissiveAttachment(EmissiveMapTexture texture, NativeImage image) {
            this.texture = texture;
            this.image = image;
        }
    }

    protected class AnimationContents {

        protected final FrameSize frameSize;

        protected final Texture animatedTexture;

        private AnimationContents(NativeImage image, AnimationMetadataSection metadata) {
            this.frameSize = metadata.calculateFrameSize(image.getWidth(), image.getHeight());
            this.animatedTexture = generateAnimatedTexture(image, metadata);
        }

        private boolean isValid() {
            return this.animatedTexture != null;
        }

        private Texture generateAnimatedTexture(NativeImage image, AnimationMetadataSection metadata) {
            int width = this.frameSize.width();
            int height = this.frameSize.height();
            if (width <= 0 || height <= 0 || image.getWidth() % width != 0 || image.getHeight() % height != 0) {
                AzureLib.LOGGER.error("Invalid frame size for texture {}", AnimatableTexture.this.location);
                return null;
            }
            int columns = image.getWidth() / width;
            int frameCount = columns * (image.getHeight() / height);
            List<Frame> frames = new ArrayList<>();
            metadata.forEachFrame((frame, time) -> frames.add(new Frame(frame, time)));
            if (frames.isEmpty()) {
                for (int index = 0; index < frameCount; index++) {
                    frames.add(new Frame(index, metadata.getDefaultFrameTime()));
                }
            }
            frames.removeIf(frame -> {
                boolean invalid = frame.time() <= 0 || frame.index() < 0 || frame.index() >= frameCount;
                if (invalid) {
                    AzureLib.LOGGER.warn(
                        "Invalid animation frame {} for texture {}",
                        frame,
                        AnimatableTexture.this.location
                    );
                }
                return invalid;
            });
            return frames.size() <= 1
                ? null
                : new Texture(
                    image,
                    frames.toArray(new Frame[0]),
                    columns,
                    metadata.isInterpolatedFrames()
                );
        }

        public class Texture implements AutoCloseable {

            private final NativeImage baseImage;

            private final Frame[] frames;

            private final int framePanelSize;

            private final boolean interpolating;

            private final NativeImage interpolatedFrame;

            private final long totalFrameTime;

            protected int glowMaskTextureId = -1;

            protected NativeImage glowmaskImage;

            private AutoGlowingTexture glowMaskTexture;

            private int allocatedBaseId = -1;

            private int allocatedGlowmaskId = -1;

            private int currentFramePosition;

            private int currentSubframe;

            private long lastAnimationTick = -1;

            private final Map<ResourceLocation, EmissiveAttachment> emissiveAttachments = new HashMap<>();

            private Texture(NativeImage baseImage, Frame[] frames, int columns, boolean interpolating) {
                this.baseImage = baseImage;
                this.frames = frames;
                this.framePanelSize = columns;
                this.interpolating = interpolating;
                this.interpolatedFrame = interpolating
                    ? new NativeImage(frameSize.width(), frameSize.height(), false)
                    : null;
                long time = 0;
                for (Frame frame : frames) {
                    time += frame.time();
                }
                this.totalFrameTime = time;
            }

            public void setGlowMaskTexture(AutoGlowingTexture texture, NativeImage baseImage, NativeImage glowMask) {
                if (this.glowmaskImage != null && this.glowmaskImage != glowMask) {
                    this.glowmaskImage.close();
                }
                this.glowMaskTexture = texture;
                this.glowMaskTextureId = texture.getId();
                this.glowmaskImage = glowMask;
                this.baseImage.copyFrom(baseImage);
                this.allocatedBaseId = -1;
                this.allocatedGlowmaskId = -1;
                uploadCurrentFrame();
            }

            private void setEmissiveMapTexture(EmissiveMapTexture texture, NativeImage image) {
                ResourceLocation key = texture.generatedLocation();
                EmissiveAttachment attachment = this.emissiveAttachments.get(key);
                if (
                    attachment != null && attachment.texture == texture && attachment.image == image
                        && attachment.allocatedId == texture.getId()
                ) {
                    return;
                }
                attachment = new EmissiveAttachment(texture, image);
                this.emissiveAttachments.put(key, attachment);
                texture.registerAnimatedCoverage(image, frameSize.width(), frameSize.height());
                uploadEmissive(attachment);
            }

            public void setCurrentFrame(int tick) {
                long ticks = Math.floorMod(tick, this.totalFrameTime);
                if (ticks == this.lastAnimationTick) {
                    return;
                }
                this.lastAnimationTick = ticks;
                int previousPosition = this.currentFramePosition;
                int previousSubframe = this.currentSubframe;
                long elapsed = 0;
                for (int i = 0; i < this.frames.length; i++) {
                    Frame frame = this.frames[i];
                    if (ticks < elapsed + frame.time()) {
                        this.currentFramePosition = i;
                        this.currentSubframe = (int) (ticks - elapsed);
                        break;
                    }
                    elapsed += frame.time();
                }
                if (
                    previousPosition != this.currentFramePosition
                        || (this.interpolating && previousSubframe != this.currentSubframe)
                ) {
                    uploadCurrentFrame();
                }
            }

            private int prepare(int id, int allocatedId) {
                if (id != allocatedId) {
                    TextureUtil.prepareImage(id, 0, frameSize.width(), frameSize.height());
                } else {
                    RenderSystem.bindTexture(id);
                }
                return id;
            }

            private void uploadCurrentFrame() {
                this.allocatedBaseId = prepare(AnimatableTexture.this.getId(), this.allocatedBaseId);
                upload(this.baseImage, false);
                if (this.glowmaskImage != null && this.glowMaskTexture != null) {
                    this.glowMaskTextureId = this.glowMaskTexture.getId();
                    this.allocatedGlowmaskId = prepare(this.glowMaskTextureId, this.allocatedGlowmaskId);
                    upload(this.glowmaskImage, false);
                }
                Iterator<EmissiveAttachment> iterator = this.emissiveAttachments.values().iterator();
                while (iterator.hasNext()) {
                    EmissiveAttachment attachment = iterator.next();
                    if (!attachment.texture.isCurrentImage(attachment.image)) {
                        iterator.remove();
                    } else {
                        uploadEmissive(attachment);
                    }
                }
            }

            private void uploadEmissive(EmissiveAttachment attachment) {
                attachment.allocatedId = prepare(attachment.texture.getId(), attachment.allocatedId);
                upload(attachment.image, true);
            }

            private void upload(NativeImage sheet, boolean interpolateAlpha) {
                Frame frame = this.frames[this.currentFramePosition];
                int next = this.frames[(this.currentFramePosition + 1) % this.frames.length].index();
                int width = frameSize.width();
                int height = frameSize.height();
                int x0 = (frame.index() % this.framePanelSize) * width;
                int y0 = (frame.index() / this.framePanelSize) * height;
                if (!this.interpolating || this.currentSubframe == 0 || frame.index() == next) {
                    sheet.upload(0, 0, 0, x0, y0, width, height, false, false, false, false);
                    return;
                }
                int x1 = (next % this.framePanelSize) * width;
                int y1 = (next / this.framePanelSize) * height;
                double progress = 1D - (double) this.currentSubframe / frame.time();
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int a = sheet.getPixelRGBA(x0 + x, y0 + y);
                        int b = sheet.getPixelRGBA(x1 + x, y1 + y);
                        int alpha = interpolateAlpha ? interpolate(progress, a >>> 24, b >>> 24) : a >>> 24;
                        int blue = interpolate(progress, a >> 16 & 255, b >> 16 & 255);
                        int green = interpolate(progress, a >> 8 & 255, b >> 8 & 255);
                        int red = interpolate(progress, a & 255, b & 255);
                        this.interpolatedFrame.setPixelRGBA(x, y, alpha << 24 | blue << 16 | green << 8 | red);
                    }
                }
                this.interpolatedFrame.upload(0, 0, 0, 0, 0, width, height, false, false, false, false);
            }

            private int interpolate(double progress, int previous, int next) {
                return (int) (progress * previous + (1D - progress) * next);
            }

            @Override
            public void close() {
                this.baseImage.close();
                if (this.interpolatedFrame != null) {
                    this.interpolatedFrame.close();
                }
                if (this.glowmaskImage != null) {
                    this.glowmaskImage.close();
                }
                this.emissiveAttachments.clear();
            }
        }
    }
}
