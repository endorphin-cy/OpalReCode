package wtf.opal.client.renderer.image;

import org.lwjgl.BufferUtils;
import org.lwjgl.PointerBuffer;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.utility.misc.system.IOUtility;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.nanovg.NanoVG.*;
import static wtf.opal.client.Constants.VG;

public final class NVGImageRenderer {

    private final ByteBuffer imageData;

    // Static image (PNG/JPG/etc.)
    private final int imageHandle;

    // Animated GIF support
    private final boolean animated;
    private final int[] frameHandles;
    private final int[] frameEndMs; // cumulative end time per frame (ms)
    private final int totalDurationMs;
    private final long startTimeNs;

    public NVGImageRenderer(final InputStream inputStream, final int flags) {
        this.imageData = IOUtility.ioResourceToByteBuffer(inputStream, 512 * 1024);

        if (this.imageData != null && isGif(this.imageData)) {
            final GifData gifData = decodeGif(this.imageData);

            if (gifData != null && gifData.frameCount > 0) {
                this.animated = true;
                this.imageHandle = 0;
                this.frameHandles = new int[gifData.frameCount];
                this.frameEndMs = new int[gifData.frameCount];

                int duration = 0;
                for (int i = 0; i < gifData.frameCount; i++) {
                    final int delay = sanitizeDelayMs(gifData.frameDelaysMs[i]);
                    duration += delay;
                    this.frameEndMs[i] = duration;

                    // We premultiply GIF RGBA below; tell NanoVG so blending/filtering is correct.
                    this.frameHandles[i] = nvgCreateImageRGBA(
                            VG,
                            gifData.width,
                            gifData.height,
                            flags | NVG_IMAGE_PREMULTIPLIED,
                            gifData.framesRgba[i]
                    );
                }

                this.totalDurationMs = Math.max(duration, 1);
                this.startTimeNs = System.nanoTime();
            } else {
                // Fallback to static load if gif decode fails
                this.animated = false;
                this.frameHandles = null;
                this.frameEndMs = null;
                this.totalDurationMs = 0;
                this.startTimeNs = 0L;
                this.imageHandle = nvgCreateImageMem(VG, flags, this.imageData);
            }
        } else {
            this.animated = false;
            this.frameHandles = null;
            this.frameEndMs = null;
            this.totalDurationMs = 0;
            this.startTimeNs = 0L;
            this.imageHandle = nvgCreateImageMem(VG, flags, this.imageData);
        }
    }

    public NVGImageRenderer(final InputStream inputStream) {
        this(inputStream, 0);
    }

    private static boolean isGif(final ByteBuffer data) {
        if (data == null || data.capacity() < 6) return false;
        // "GIF87a" or "GIF89a"
        return data.get(0) == 'G'
                && data.get(1) == 'I'
                && data.get(2) == 'F'
                && data.get(3) == '8'
                && (data.get(4) == '7' || data.get(4) == '9')
                && data.get(5) == 'a';
    }

    private static int sanitizeDelayMs(final int delayMs) {
        // Some encoders emit 0; keep it visibly animated but not too fast.
        if (delayMs <= 0) return 50;
        return Math.max(delayMs, 10);
    }

    private int getCurrentHandle() {
        if (!animated) return imageHandle;
        final int idx = getCurrentFrameIndex();
        return (idx >= 0 && idx < frameHandles.length) ? frameHandles[idx] : frameHandles[0];
    }

    private int getCurrentFrameIndex() {
        if (!animated || frameHandles == null || frameHandles.length == 0) return 0;

        final long elapsedNs = System.nanoTime() - startTimeNs;
        final int elapsedMs = (int) ((elapsedNs / 1_000_000L) % totalDurationMs);

        // frameEndMs is cumulative; pick first frame whose end time exceeds elapsedMs.
        for (int i = 0; i < frameEndMs.length; i++) {
            if (elapsedMs < frameEndMs[i]) return i;
        }
        return 0;
    }

    public void drawImage(final float x, final float y, final float width, final float height) {
        final int handle = getCurrentHandle();
        nvgSave(VG);
        nvgGlobalCompositeOperation(VG, NVG_SOURCE_OVER);
        nvgImagePattern(
                VG,
                x,
                y,
                width,
                height,
                0,
                handle,
                1,
                NVGRenderer.NVG_PAINT
        );

        nvgBeginPath(VG);
        nvgRect(
                VG,
                x,
                y,
                width,
                height
        );
        nvgImagePattern(
                VG,
                x,
                y,
                width,
                height,
                0,
                handle,
                1,
                NVGRenderer.NVG_PAINT
        );
        nvgFillPaint(VG, NVGRenderer.NVG_PAINT);
        nvgFill(VG);
        nvgClosePath(VG);
        nvgRestore(VG);
    }

    public void drawRoundedImage(final float x, final float y, final float width, final float height, final float radius) {
        final int handle = getCurrentHandle();
        nvgSave(VG);
        nvgGlobalCompositeOperation(VG, NVG_SOURCE_OVER);
        nvgBeginPath(VG);
        nvgRoundedRect(VG, x, y, width, height, radius);
        nvgImagePattern(
                VG,
                x,
                y,
                width,
                height,
                0,
                handle,
                1,
                NVGRenderer.NVG_PAINT
        );
        nvgFillPaint(VG, NVGRenderer.NVG_PAINT);
        nvgFill(VG);
        nvgClosePath(VG);
        nvgRestore(VG);
    }

    public void drawImage(final float x, final float y, final float width, final float height, final int colorOverlay) {
        final int handle = getCurrentHandle();
        nvgSave(VG);
        nvgGlobalCompositeOperation(VG, NVG_SOURCE_OVER);
        nvgImagePattern(
                VG,
                x,
                y,
                width,
                height,
                0,
                handle,
                1,
                NVGRenderer.NVG_PAINT
        );

        nvgBeginPath(VG);
        nvgRect(
                VG,
                x,
                y,
                width,
                height
        );
        nvgImagePattern(
                VG,
                x,
                y,
                width,
                height,
                0,
                handle,
                1,
                NVGRenderer.NVG_PAINT
        );
        NVGRenderer.applyColor(colorOverlay, NVGRenderer.NVG_COLOR_1);
        NVGRenderer.NVG_PAINT.innerColor(NVGRenderer.NVG_COLOR_1);

        nvgFillPaint(VG, NVGRenderer.NVG_PAINT);
        nvgFill(VG);
        nvgClosePath(VG);
        nvgRestore(VG);
    }

    private static final class GifData {
        final int width;
        final int height;
        final int frameCount;
        final int[] frameDelaysMs;
        final ByteBuffer[] framesRgba;

        private GifData(final int width, final int height, final int frameCount, final int[] frameDelaysMs, final ByteBuffer[] framesRgba) {
            this.width = width;
            this.height = height;
            this.frameCount = frameCount;
            this.frameDelaysMs = frameDelaysMs;
            this.framesRgba = framesRgba;
        }
    }

    private static GifData decodeGif(final ByteBuffer encodedGif) {
        // stb_image: stbi_load_gif_from_memory(buffer, len, &delays, &x, &y, &frames, &comp, req_comp)
        final PointerBuffer delaysPtr = BufferUtils.createPointerBuffer(1);
        final IntBuffer w = BufferUtils.createIntBuffer(1);
        final IntBuffer h = BufferUtils.createIntBuffer(1);
        final IntBuffer frames = BufferUtils.createIntBuffer(1);
        final IntBuffer comp = BufferUtils.createIntBuffer(1);

        ByteBuffer pixels = null;
        long delaysNative = 0L;

        try {
            pixels = STBImage.stbi_load_gif_from_memory(encodedGif, delaysPtr, w, h, frames, comp, 4);
            if (pixels == null) {
                return null;
            }

            final int width = w.get(0);
            final int height = h.get(0);
            final int frameCount = frames.get(0);
            if (width <= 0 || height <= 0 || frameCount <= 0) {
                return null;
            }

            delaysNative = delaysPtr.get(0);
            final int[] frameDelaysMs = new int[frameCount];
            if (delaysNative != 0L) {
                final IntBuffer delaysBuf = MemoryUtil.memIntBuffer(delaysNative, frameCount);
                for (int i = 0; i < frameCount; i++) {
                    frameDelaysMs[i] = delaysBuf.get(i);
                }
            } else {
                for (int i = 0; i < frameCount; i++) frameDelaysMs[i] = 50;
            }

            final int frameSize = width * height * 4;
            final ByteBuffer[] framesRgba = new ByteBuffer[frameCount];
            final long baseAddr = MemoryUtil.memAddress(pixels);

            for (int i = 0; i < frameCount; i++) {
                final long addr = baseAddr + (long) i * frameSize;
                // Copy per-frame bytes into a direct ByteBuffer so we can safely free stb memory.
                final ByteBuffer copy = BufferUtils.createByteBuffer(frameSize);
                final ByteBuffer view = MemoryUtil.memByteBuffer(addr, frameSize);
                copy.put(view);
                copy.flip();
                premultiplyAlphaInPlace(copy);
                framesRgba[i] = copy;
            }

            return new GifData(width, height, frameCount, frameDelaysMs, framesRgba);
        } catch (final Throwable t) {
            t.printStackTrace();
            return null;
        } finally {
            if (pixels != null) {
                STBImage.stbi_image_free(pixels);
            }
            if (delaysNative != 0L) {
                STBImage.nstbi_image_free(delaysNative);
            }
        }
    }

    /**
     * NanoVG's default blending expects premultiplied alpha. If we upload straight-alpha RGBA and sample with linear
     * filtering, edges can show a dark fringe ("one extra layer"). Premultiplying fixes that.
     */
    private static void premultiplyAlphaInPlace(final ByteBuffer rgba) {
        if (rgba == null) return;
        final int len = rgba.remaining();
        final int base = rgba.position();
        for (int i = 0; i + 3 < len; i += 4) {
            final int r = rgba.get(base + i) & 0xFF;
            final int g = rgba.get(base + i + 1) & 0xFF;
            final int b = rgba.get(base + i + 2) & 0xFF;
            final int a = rgba.get(base + i + 3) & 0xFF;

            if (a == 0) {
                rgba.put(base + i, (byte) 0);
                rgba.put(base + i + 1, (byte) 0);
                rgba.put(base + i + 2, (byte) 0);
                continue;
            }
            if (a == 255) {
                continue;
            }

            final int pr = (r * a + 127) / 255;
            final int pg = (g * a + 127) / 255;
            final int pb = (b * a + 127) / 255;

            rgba.put(base + i, (byte) pr);
            rgba.put(base + i + 1, (byte) pg);
            rgba.put(base + i + 2, (byte) pb);
        }
    }

}
