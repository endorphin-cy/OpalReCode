package dev.aicoder.api.utils.skia;

import dev.aicoder.Endorphins;
import dev.aicoder.api.utils.nanovg.NanoVGContext;
import dev.aicoder.api.utils.skia.context.SkiaContext;
import dev.aicoder.api.utils.skia.font.Fonts;
import dev.aicoder.api.utils.skia.image.ImageHelper;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.ClipMode;
import io.github.humbleui.skija.FilterTileMode;
import io.github.humbleui.skija.Font;
import io.github.humbleui.skija.FontMetrics;
import io.github.humbleui.skija.ImageFilter;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import net.minecraft.client.MinecraftClient;

import java.awt.Color;
import java.io.File;

import static org.lwjgl.nanovg.NanoVG.*;

public class Skia {
    private static final MinecraftClient MC = MinecraftClient.getInstance();
    private static final ImageHelper IMAGE_HELPER = new ImageHelper();
    private static final ImageFilter SHADOW_FILTER = ImageFilter.makeBlur(3.0f, 3.0f, FilterTileMode.DECAL);

    public static Canvas getCanvas() {
        return SkiaContext.getCanvas();
    }

    public static void save() {
        if (NanoVGContext.isFrameActive()) {
            nvgSave(NanoVGContext.getContext());
            return;
        }
        if (getCanvas() != null) {
            getCanvas().save();
        }
    }

    public static void restore() {
        if (NanoVGContext.isFrameActive()) {
            nvgRestore(NanoVGContext.getContext());
            return;
        }
        if (getCanvas() != null) {
            getCanvas().restore();
        }
    }

    public static void clip(float x, float y, float width, float height, float radius) {
        if (NanoVGContext.isFrameActive()) {
            long vg = NanoVGContext.getContext();
            nvgIntersectScissor(vg, x, y, width, height);
            return;
        }
        if (getCanvas() == null) {
            return;
        }
        getCanvas().clipRRect(RRect.makeXYWH(x, y, width, height, radius), ClipMode.INTERSECT, true);
    }

    public static void drawRect(float x, float y, float width, float height, Color color) {
        if (NanoVGContext.isFrameActive()) {
            long vg = NanoVGContext.getContext();
            try (org.lwjgl.nanovg.NVGColor nvgColor = org.lwjgl.nanovg.NVGColor.malloc()) {
                nvgBeginPath(vg);
                nvgRect(vg, x, y, width, height);
                nvgFillColor(vg, NanoVGContext.color(color, nvgColor));
                nvgFill(vg);
            }
            return;
        }
        if (getCanvas() == null) {
            return;
        }
        try (Paint paint = getPaint(color)) {
            getCanvas().drawRect(Rect.makeXYWH(x, y, width, height), paint);
        }
    }

    public static void drawRoundedRect(float x, float y, float width, float height, float radius, Color color) {
        if (NanoVGContext.isFrameActive()) {
            long vg = NanoVGContext.getContext();
            try (org.lwjgl.nanovg.NVGColor nvgColor = org.lwjgl.nanovg.NVGColor.malloc()) {
                nvgBeginPath(vg);
                nvgRoundedRect(vg, x, y, width, height, radius);
                nvgFillColor(vg, NanoVGContext.color(color, nvgColor));
                nvgFill(vg);
            }
            return;
        }
        if (getCanvas() == null) {
            return;
        }
        try (Paint paint = getPaint(color)) {
            getCanvas().drawRRect(RRect.makeXYWH(snapFill(x), snapFill(y), width, height, radius), paint);
        }
    }

    public static void drawRoundedRectOutline(float x, float y, float width, float height, float radius, float strokeWidth, Color color) {
        if (NanoVGContext.isFrameActive()) {
            long vg = NanoVGContext.getContext();
            try (org.lwjgl.nanovg.NVGColor nvgColor = org.lwjgl.nanovg.NVGColor.malloc()) {
                nvgBeginPath(vg);
                nvgRoundedRect(vg, x, y, width, height, radius);
                nvgStrokeWidth(vg, strokeWidth);
                nvgStrokeColor(vg, NanoVGContext.color(color, nvgColor));
                nvgStroke(vg);
            }
            return;
        }
        if (getCanvas() == null) {
            return;
        }
        try (Paint paint = getPaint(color)) {
            paint.setMode(PaintMode.STROKE);
            paint.setStrokeWidth(strokeWidth);
            float inset = strokeWidth * 0.5f;
            getCanvas().drawRRect(
                    RRect.makeXYWH(
                            snapStroke(x + inset),
                            snapStroke(y + inset),
                            Math.max(0.0f, width - strokeWidth),
                            Math.max(0.0f, height - strokeWidth),
                            Math.max(0.0f, radius - inset)
                    ),
                    paint
            );
        }
    }

    public static void drawCircle(float x, float y, float radius, Color color) {
        if (NanoVGContext.isFrameActive()) {
            long vg = NanoVGContext.getContext();
            try (org.lwjgl.nanovg.NVGColor nvgColor = org.lwjgl.nanovg.NVGColor.malloc()) {
                nvgBeginPath(vg);
                nvgCircle(vg, x, y, radius);
                nvgFillColor(vg, NanoVGContext.color(color, nvgColor));
                nvgFill(vg);
            }
            return;
        }
        if (getCanvas() == null) {
            return;
        }
        try (Paint paint = getPaint(color)) {
            getCanvas().drawCircle(x, y, radius, paint);
        }
    }

    public static void drawLine(float x, float y, float endX, float endY, float width, Color color) {
        if (NanoVGContext.isFrameActive()) {
            long vg = NanoVGContext.getContext();
            try (org.lwjgl.nanovg.NVGColor nvgColor = org.lwjgl.nanovg.NVGColor.malloc()) {
                nvgBeginPath(vg);
                nvgMoveTo(vg, x, y);
                nvgLineTo(vg, endX, endY);
                nvgStrokeWidth(vg, width);
                nvgStrokeColor(vg, NanoVGContext.color(color, nvgColor));
                nvgStroke(vg);
            }
            return;
        }
        if (getCanvas() == null) {
            return;
        }
        try (Paint paint = getPaint(color)) {
            paint.setMode(PaintMode.STROKE);
            paint.setStrokeWidth(width);
            paint.setAntiAlias(true);
            getCanvas().drawLine(x, y, endX, endY, paint);
        }
    }

    public static void drawRoundedGuiBlur(float x, float y, float width, float height, float radius, float alpha) {
        if (NanoVGContext.isFrameActive()) {
            return;
        }
        if (Endorphins.BLUR != null) {
            Endorphins.BLUR.applyBlur(14.0f * alpha, x, y, width, height);
        }
    }

    public static void drawRoundedGuiBlur(float x, float y, float width, float height, float radius) {
        drawRoundedGuiBlur(x, y, width, height, radius, 1.0f);
    }

    public static void drawShadow(float x, float y, float width, float height, float radius) {
        drawShadow(x, y, width, height, radius, new Color(0, 0, 0, 90));
    }

    public static void drawShadow(float x, float y, float width, float height, float radius, Color color) {
        if (getCanvas() == null) {
            return;
        }
        try (Paint paint = getPaint(color)) {
            paint.setImageFilter(SHADOW_FILTER);
            getCanvas().drawRRect(RRect.makeXYWH(x, y, width, height, radius), paint);
        }
    }

    public static void drawImage(File file, float x, float y, float width, float height) {
        if (NanoVGContext.isFrameActive()) {
            if (file == null || !file.exists()) {
                return;
            }
            long vg = NanoVGContext.getContext();
            try (org.lwjgl.nanovg.NVGPaint paint = org.lwjgl.nanovg.NVGPaint.malloc()) {
                int image = NanoVGContext.getImageFromFile(file.getAbsolutePath());
                nvgBeginPath(vg);
                nvgRect(vg, x, y, width, height);
                nvgImagePattern(vg, x, y, width, height, 0.0f, image, 1.0f, paint);
                nvgFillPaint(vg, paint);
                nvgFill(vg);
            }
            return;
        }
        if (getCanvas() == null || file == null || !IMAGE_HELPER.load(file)) {
            return;
        }
        getCanvas().drawImageRect(IMAGE_HELPER.get(file.getAbsolutePath()), Rect.makeXYWH(x, y, width, height));
    }

    public static void drawResourceImage(String resourcePath, float x, float y, float width, float height) {
        if (resourcePath == null) {
            return;
        }
        if (NanoVGContext.isFrameActive()) {
            long vg = NanoVGContext.getContext();
            try (org.lwjgl.nanovg.NVGPaint paint = org.lwjgl.nanovg.NVGPaint.malloc()) {
                int image = NanoVGContext.getImage(resourcePath);
                nvgBeginPath(vg);
                nvgRoundedRect(vg, x, y, width, height, 0.0f);
                nvgImagePattern(vg, x, y, width, height, 0.0f, image, 1.0f, paint);
                nvgFillPaint(vg, paint);
                nvgFill(vg);
            }
            return;
        }
        if (getCanvas() == null || !IMAGE_HELPER.loadResource(resourcePath)) {
            return;
        }
        getCanvas().drawImageRect(IMAGE_HELPER.get(resourcePath), Rect.makeXYWH(x, y, width, height));
    }

    public static void drawResourceImageContained(String resourcePath, float x, float y, float width, float height) {
        if (resourcePath == null) {
            return;
        }
        if (!IMAGE_HELPER.loadResource(resourcePath)) {
            drawResourceImage(resourcePath, x, y, width, height);
            return;
        }
        int imageWidth = IMAGE_HELPER.getWidth(resourcePath);
        int imageHeight = IMAGE_HELPER.getHeight(resourcePath);
        if (imageWidth <= 0 || imageHeight <= 0) {
            drawResourceImage(resourcePath, x, y, width, height);
            return;
        }
        float scale = Math.min(width / imageWidth, height / imageHeight);
        float drawWidth = imageWidth * scale;
        float drawHeight = imageHeight * scale;
        float drawX = x + (width - drawWidth) * 0.5f;
        float drawY = y + (height - drawHeight) * 0.5f;
        drawResourceImage(resourcePath, drawX, drawY, drawWidth, drawHeight);
    }

    public static void drawRoundedImage(File file, float x, float y, float width, float height, float radius) {
        if (NanoVGContext.isFrameActive()) {
            if (file == null || !file.exists()) {
                return;
            }
            long vg = NanoVGContext.getContext();
            try (org.lwjgl.nanovg.NVGPaint paint = org.lwjgl.nanovg.NVGPaint.malloc()) {
                int image = NanoVGContext.getImageFromFile(file.getAbsolutePath());
                nvgBeginPath(vg);
                nvgRoundedRect(vg, x, y, width, height, radius);
                nvgImagePattern(vg, x, y, width, height, 0.0f, image, 1.0f, paint);
                nvgFillPaint(vg, paint);
                nvgFill(vg);
            }
            return;
        }
        if (getCanvas() == null) {
            return;
        }
        save();
        clip(x, y, width, height, radius);
        drawImage(file, x, y, width, height);
        restore();
    }

    public static void drawText(String text, float x, float y, Color color, Font font) {
        if (text == null) {
            return;
        }
        if (NanoVGContext.isFrameActive()) {
            long vg = NanoVGContext.getContext();
            try (org.lwjgl.nanovg.NVGColor nvgColor = org.lwjgl.nanovg.NVGColor.malloc()) {
                nvgBeginPath(vg);
                nvgFontFaceId(vg, NanoVGContext.getRegularFont());
                nvgFontSize(vg, font != null ? getFontHeight(font) : 16.0f);
                nvgTextAlign(vg, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
                nvgFillColor(vg, NanoVGContext.color(color, nvgColor));
                nvgText(vg, x, y, stripFormatting(text));
            }
            return;
        }
        if (getCanvas() == null || font == null) {
            return;
        }
        try (Paint paint = getPaint(color)) {
            getCanvas().drawString(stripFormatting(text), x, y - font.getMetrics().getAscent(), font, paint);
        }
    }

    public static void drawSystemText(String text, float x, float y, Color color, String fontPath, float size) {
        if (text == null) {
            return;
        }
        if (NanoVGContext.isFrameActive()) {
            long vg = NanoVGContext.getContext();
            try (org.lwjgl.nanovg.NVGColor nvgColor = org.lwjgl.nanovg.NVGColor.malloc()) {
                nvgBeginPath(vg);
                nvgFontFaceId(vg, NanoVGContext.getFontByPath("system:" + fontPath, fontPath));
                nvgFontSize(vg, size);
                nvgTextAlign(vg, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
                nvgFillColor(vg, NanoVGContext.color(color, nvgColor));
                nvgText(vg, x, y, stripFormatting(text));
            }
            return;
        }
        drawText(text, x, y, color, dev.aicoder.api.utils.skia.font.FontHelper.loadSystem(fontPath, size));
    }

    public static float getStringWidth(String text, Font font) {
        if (text == null || font == null) {
            return 0.0f;
        }
        return font.measureTextWidth(stripFormatting(text));
    }

    public static float getFontHeight(Font font) {
        if (font == null) {
            return 9.0f;
        }
        FontMetrics metrics = font.getMetrics();
        return metrics.getDescent() - metrics.getAscent();
    }

    public static String getLimitText(String text, Font font, float width) {
        if (text == null || text.isEmpty() || getStringWidth(text, font) <= width) {
            return text;
        }
        String value = text;
        float dots = getStringWidth("...", font);
        while (!value.isEmpty() && getStringWidth(value, font) + dots > width) {
            value = value.substring(0, value.length() - 1);
        }
        return value + "...";
    }

    public static Font getDefaultFont(float size, boolean bold) {
        return bold ? Fonts.getProductSansMedium(size) : Fonts.getMiSans(size);
    }

    public static Paint getPaint(Color color) {
        Paint paint = new Paint();
        paint.setARGB(color.getAlpha(), color.getRed(), color.getGreen(), color.getBlue());
        paint.setAntiAlias(true);
        return paint;
    }

    private static String stripFormatting(String text) {
        return text == null ? "" : text.replaceAll("\u00a7.", "");
    }

    private static float snapFill(float value) {
        return Math.round(value * 2.0f) * 0.5f;
    }

    private static float snapStroke(float value) {
        return Math.round(value) + 0.5f;
    }
}
