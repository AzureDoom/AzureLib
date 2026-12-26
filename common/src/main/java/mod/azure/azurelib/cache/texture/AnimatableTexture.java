package mod.azure.azurelib.cache.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.animation.AzAnimationClock;
import mod.azure.azurelib.cache.texture.util.Frame;

public class AnimatableTexture implements TextureHandle {

    public static final TextureProvider<Contents, AnimatableTexture> PROVIDER = new Provider();

    private static final Map<Identifier, TextureHandle> CHECKED = new ConcurrentHashMap<>();

    protected final Identifier location;

    protected final NativeImage sourceImage;

    protected final AnimationContents animationContents;

    protected final boolean isAnimated;

    protected final boolean interpolateAlpha;

    protected final int frameWidth;

    protected final int frameHeight;

    protected final TextureResources resources;

    private boolean closed;

    protected AnimatableTexture(
        Identifier location,
        NativeImage sheet,
        @Nullable AnimationMetadataSection animation,
        boolean interpolateAlpha
    ) {
        this.location = location;
        this.sourceImage = sheet;
        this.interpolateAlpha = interpolateAlpha;

        AnimationContents contents = animation == null ? null : new AnimationContents(sheet, animation);

        if (contents != null && !contents.isValid())
            contents = null;

        this.animationContents = contents;
        this.isAnimated = contents != null;
        this.frameWidth = this.isAnimated ? contents.frameSize.width() : sheet.getWidth();
        this.frameHeight = this.isAnimated ? contents.frameSize.height() : sheet.getHeight();

        NativeImage upload = new NativeImage(this.frameWidth, this.frameHeight, true);

        try {
            if (this.isAnimated) {
                contents.animatedTexture.writeCurrentFrame(upload);
            } else {
                upload.copyFrom(sheet);
            }

            this.resources = TextureResources.from2dImage(location::toString, upload);
        } finally {
            upload.close();
        }
    }

    public static boolean hasAnimation(ResourceManager manager, Identifier location) {
        return manager.getResource(location).map(resource -> {
            try {
                return resource.metadata().getSection(AnimationMetadataSection.TYPE).isPresent();
            } catch (IOException e) {
                return false;
            }
        }).orElse(false);
    }

    public static void ensureLoaded(Identifier location) {
        var mc = Minecraft.getInstance();
        var manager = mc.getTextureManager();
        var texture = manager.getTexture(location);

        if (texture instanceof AnimatableTexture || CHECKED.get(location) == texture)
            return;

        if (hasAnimation(mc.getResourceManager(), location)) {
            CHECKED.remove(location);
            manager.registerProvider(location, PROVIDER);
        } else {
            CHECKED.put(location, texture);
        }
    }

    static void ensureAzureLibTexture(Identifier location) {
        var mc = Minecraft.getInstance();
        var manager = mc.getTextureManager();

        if (manager.getTexture(location) instanceof AnimatableTexture)
            return;

        if (mc.getResourceManager().getResource(location).isPresent()) {
            CHECKED.remove(location);
            manager.registerProvider(location, PROVIDER);
        }
    }

    public static void setAndUpdate(Identifier texturePath) {
        setAndUpdate(texturePath, (int) AzAnimationClock.getCurrentTick());
    }

    public static void setAndUpdate(Identifier texturePath, int frameTick) {
        if (texturePath == null)
            return;

        ensureLoaded(texturePath);
        updateFrame(texturePath, frameTick);
    }

    static void updateFrame(Identifier texturePath) {
        updateFrame(texturePath, (int) AzAnimationClock.getCurrentTick());
    }

    static void updateFrame(Identifier texturePath, int frameTick) {
        if (texturePath == null)
            return;

        var texture = Minecraft.getInstance().getTextureManager().getTexture(texturePath);

        if (texture instanceof AnimatableTexture animatableTexture)
            animatableTexture.setAnimationFrame(frameTick);
    }

    public Identifier location() {
        return this.location;
    }

    public int sheetWidth() {
        return this.sourceImage.getWidth();
    }

    public int sheetHeight() {
        return this.sourceImage.getHeight();
    }

    public int frameWidth() {
        return this.frameWidth;
    }

    public int frameHeight() {
        return this.frameHeight;
    }

    public boolean isAnimated() {
        return this.isAnimated;
    }

    public GpuTexture getTexture() {
        return this.resources.texture();
    }

    @Override
    public @NonNull GpuSampler sampler() {
        return this.resources.sampler();
    }

    @Override
    public @NonNull GpuTextureView textureView() {
        return this.resources.textureView();
    }

    public void setAnimationFrame(int tick) {
        if (this.animationContents != null)
            this.animationContents.animatedTexture.setCurrentFrame(tick);
    }

    public void close() {
        if (this.closed)
            return;

        this.closed = true;

        if (this.animationContents != null)
            this.animationContents.animatedTexture.close();

        this.sourceImage.close();
        this.resources.close();
    }

    protected void dumpContents(Identifier id, Path path) {
        this.resources.dumpContents(id, path);
    }

    protected static NativeImage readImage(Resource resource) throws IOException {
        try (InputStream input = resource.open()) {
            return NativeImage.read(input);
        }
    }

    protected static NativeImage emptyImage() {
        return new NativeImage(1, 1, true);
    }

    protected static NativeImage missingImage() {
        NativeImage image = new NativeImage(16, 16, false);

        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                image.setPixel(x, y, (x < 8) ^ (y < 8) ? 0xFFF800F8 : 0xFF000000);
            }
        }

        return image;
    }

    private static void onRenderThread(Runnable renderCall) {
        if (RenderSystem.isOnRenderThread()) {
            renderCall.run();
        } else {
            RenderSystem.queueFencedTask(renderCall);
        }
    }

    private void upload(NativeImage image) {
        GpuTexture target = this.resources.texture();

        if (this.closed || target == null || target.isClosed())
            return;

        RenderSystem.getDevice()
            .createCommandEncoder()
            .writeToTexture(target, image.getPixelBytes(), 0, 0, 0, 0, this.frameWidth, this.frameHeight);
    }

    public static class Contents implements TextureProvider.IntermediaryResources {

        private NativeImage image;

        private final AnimationMetadataSection animation;

        public Contents(@Nullable NativeImage image, @Nullable AnimationMetadataSection animation) {
            this.image = image;
            this.animation = animation;
        }

        public @Nullable AnimationMetadataSection animation() {
            return this.animation;
        }

        public @Nullable NativeImage take() {
            NativeImage taken = this.image;
            this.image = null;
            return taken;
        }

        @Override
        public void close() {
            if (this.image != null) {
                this.image.close();
                this.image = null;
            }
        }
    }

    protected abstract static class BaseProvider<T extends AnimatableTexture> implements TextureProvider<Contents, T> {

        @Override
        public void releaseTexture(@NonNull T texture) {
            texture.close();
        }

        @Override
        public void dumpContents(@NonNull Identifier id, @NonNull Path path, @NonNull T texture) {
            texture.dumpContents(id, path);
        }
    }

    private static final class Provider extends BaseProvider<AnimatableTexture> {

        @Override
        public @NonNull Contents prepareState(
            @NonNull ResourceManager manager,
            @NonNull Identifier id
        ) throws IOException {
            Resource resource = manager.getResourceOrThrow(id);
            AnimationMetadataSection animation = resource.metadata()
                .getSection(AnimationMetadataSection.TYPE)
                .orElse(null);
            NativeImage image = readImage(resource);

            try {
                AutoGlowingTexture.stripGlowPixels(manager, resource, id, image);
            } catch (RuntimeException e) {
                image.close();
                throw e;
            }

            return new Contents(image, animation);
        }

        @Override
        public @NonNull Contents missingState() {
            return new Contents(missingImage(), null);
        }

        @Override
        public @NonNull AnimatableTexture createTexture(@NonNull Contents contents, @NonNull Identifier id) {
            NativeImage image = contents.take();

            if (image == null)
                return new AnimatableTexture(id, missingImage(), null, false);

            return new AnimatableTexture(id, image, contents.animation(), false);
        }
    }

    protected class AnimationContents {

        protected final FrameSize frameSize;

        protected final Texture animatedTexture;

        private AnimationContents(NativeImage image, AnimationMetadataSection animMeta) {
            this.frameSize = animMeta.calculateFrameSize(image.getWidth(), image.getHeight());
            this.animatedTexture = generateAnimatedTexture(image, animMeta);
        }

        private boolean isValid() {
            return this.animatedTexture != null;
        }

        private Texture generateAnimatedTexture(NativeImage image, AnimationMetadataSection animMeta) {
            if (this.frameSize.width() <= 0 || this.frameSize.height() <= 0)
                return null;

            if (
                !Mth.isMultipleOf(image.getWidth(), this.frameSize.width()) || !Mth.isMultipleOf(
                    image.getHeight(),
                    this.frameSize.height()
                )
            ) {
                AzureLib.LOGGER.error(
                    "Image {} size {},{} is not multiple of frame size {},{}",
                    AnimatableTexture.this.location,
                    image.getWidth(),
                    image.getHeight(),
                    this.frameSize.width(),
                    this.frameSize.height()
                );

                return null;
            }

            int columns = image.getWidth() / this.frameSize.width();
            int rows = image.getHeight() / this.frameSize.height();
            int frameCount = columns * rows;
            List<Frame> frames = new ObjectArrayList<>();

            animMeta.frames()
                .ifPresent(
                    animationFrames -> animationFrames.forEach(
                        animationFrame -> frames.add(
                            new Frame(animationFrame.index(), animationFrame.time().orElse(animMeta.defaultFrameTime()))
                        )
                    )
                );

            if (frames.isEmpty()) {
                for (int frame = 0; frame < frameCount; ++frame) {
                    frames.add(new Frame(frame, animMeta.defaultFrameTime()));
                }
            } else {
                int index = 0;
                IntSet validFrames = new IntOpenHashSet();

                for (Iterator<Frame> iterator = frames.iterator(); iterator.hasNext(); index++) {
                    Frame frame = iterator.next();
                    boolean validFrame = true;

                    if (frame.time() <= 0) {
                        AzureLib.LOGGER.warn(
                            "Invalid frame duration on sprite {} frame {}: {}",
                            AnimatableTexture.this.location,
                            index,
                            frame.time()
                        );
                        validFrame = false;
                    }

                    if (frame.index() < 0 || frame.index() >= frameCount) {
                        AzureLib.LOGGER.warn(
                            "Invalid frame index on sprite {} frame {}: {}",
                            AnimatableTexture.this.location,
                            index,
                            frame.index()
                        );
                        validFrame = false;
                    }

                    if (validFrame) {
                        validFrames.add(frame.index());
                    } else {
                        iterator.remove();
                    }
                }

                int[] unusedFrames = IntStream.range(0, frameCount)
                    .filter(frame -> !validFrames.contains(frame))
                    .toArray();

                if (!(unusedFrames.length == 0)) {
                    AzureLib.LOGGER.warn(
                        "Unused frames in sprite {}: {}",
                        AnimatableTexture.this.location,
                        Arrays.toString(unusedFrames)
                    );
                }
            }

            frames.removeIf(frame -> frame.time() <= 0 || frame.index() < 0 || frame.index() >= frameCount);

            if (frames.size() <= 1)
                return null;

            return new Texture(image, frames.toArray(new Frame[0]), columns, animMeta.interpolatedFrames());
        }

        protected class Texture implements AutoCloseable {

            protected final NativeImage sheet;

            protected final Frame[] frames;

            protected final int framePanelSize;

            protected final boolean interpolating;

            protected final NativeImage frameBuffer;

            protected final NativeImage interpolatedFrame;

            protected final long totalFrameTime;

            protected int currentSubframe;

            private int currentFramePosition;

            private long lastAnimationTick = -1;

            private Texture(NativeImage sheet, Frame[] frames, int framePanelSize, boolean interpolating) {
                this.sheet = sheet;
                this.frames = frames;
                this.framePanelSize = framePanelSize;
                this.interpolating = interpolating;
                this.frameBuffer = newFrameImage();
                this.interpolatedFrame = interpolating ? newFrameImage() : null;
                long time = 0;

                for (Frame frame : this.frames) {
                    time += frame.time();
                }

                this.totalFrameTime = time;
            }

            private NativeImage newFrameImage() {
                return new NativeImage(
                    AnimationContents.this.frameSize.width(),
                    AnimationContents.this.frameSize.height(),
                    true
                );
            }

            private int getFrameX(int frameIndex) {
                return frameIndex % this.framePanelSize;
            }

            private int getFrameY(int frameIndex) {
                return frameIndex / this.framePanelSize;
            }

            private void blitFrame(NativeImage target, int frameIndex) {
                this.sheet.copyRect(
                    target,
                    getFrameX(frameIndex) * AnimationContents.this.frameSize.width(),
                    getFrameY(frameIndex) * AnimationContents.this.frameSize.height(),
                    0,
                    0,
                    AnimationContents.this.frameSize.width(),
                    AnimationContents.this.frameSize.height(),
                    false,
                    false
                );
            }

            private void writeCurrentFrame(NativeImage target) {
                blitFrame(target, this.frames[this.currentFramePosition].index());
            }

            public void setCurrentFrame(int ticks) {
                onRenderThread(() -> {
                    if (AnimatableTexture.this.closed)
                        return;

                    long tick = Math.floorMod(ticks, this.totalFrameTime);

                    if (tick == this.lastAnimationTick)
                        return;

                    this.lastAnimationTick = tick;
                    int previousPosition = this.currentFramePosition;
                    int previousSubframe = this.currentSubframe;
                    long elapsed = 0;

                    for (int i = 0; i < this.frames.length; i++) {
                        var frame = this.frames[i];

                        if (tick < elapsed + frame.time()) {
                            this.currentFramePosition = i;
                            this.currentSubframe = (int) (tick - elapsed);
                            break;
                        }

                        elapsed += frame.time();
                    }

                    if (
                        previousPosition != this.currentFramePosition || (this.interpolating
                            && previousSubframe != this.currentSubframe)
                    )
                        uploadCurrentFrame();
                });
            }

            private void uploadCurrentFrame() {
                var frame = this.frames[this.currentFramePosition];
                int next = this.frames[(this.currentFramePosition + 1) % this.frames.length].index();

                if (!this.interpolating || this.currentSubframe == 0 || frame.index() == next) {
                    blitFrame(this.frameBuffer, frame.index());
                    AnimatableTexture.this.upload(this.frameBuffer);
                    return;
                }

                boolean interpolateAlpha = AnimatableTexture.this.interpolateAlpha;
                double progress = 1D - (double) this.currentSubframe / frame.time();

                for (int y = 0; y < frameSize.height(); y++) {
                    for (int x = 0; x < frameSize.width(); x++) {
                        int a = getPixel(frame.index(), x, y);
                        int b = getPixel(next, x, y);
                        int alpha = interpolateAlpha ? interpolate(progress, a >>> 24, b >>> 24) : a >>> 24;
                        int red = interpolate(progress, a >>> 16 & 255, b >>> 16 & 255);
                        int green = interpolate(progress, a >>> 8 & 255, b >>> 8 & 255);
                        int blue = interpolate(progress, a & 255, b & 255);
                        this.interpolatedFrame.setPixel(x, y, alpha << 24 | red << 16 | green << 8 | blue);
                    }
                }

                AnimatableTexture.this.upload(this.interpolatedFrame);
            }

            private int getPixel(int frameIndex, int x, int y) {
                return this.sheet.getPixel(
                    x + getFrameX(frameIndex) * AnimationContents.this.frameSize.width(),
                    y + getFrameY(frameIndex) * AnimationContents.this.frameSize.height()
                );
            }

            private int interpolate(double frameProgress, double prevColor, double nextColor) {
                return (int) (frameProgress * prevColor + (1 - frameProgress) * nextColor);
            }

            @Override
            public void close() {
                this.frameBuffer.close();

                if (this.interpolatedFrame != null) {
                    this.interpolatedFrame.close();
                }
            }
        }
    }
}
