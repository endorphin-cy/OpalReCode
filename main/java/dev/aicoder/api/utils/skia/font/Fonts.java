package dev.aicoder.api.utils.skia.font;

import io.github.humbleui.skija.Font;

public class Fonts {
    private static final String MISANS = "MiSans-Regular.ttf";
    private static final String PRODUCT_SANS_MEDIUM = "productsans-medium.ttf";
    private static final String ICON = "icon.ttf";

    public static void loadAll() {
        FontHelper.preloadFonts(MISANS, PRODUCT_SANS_MEDIUM, ICON);
    }

    public static Font getMiSans(float size) {
        return FontHelper.load(MISANS, size);
    }

    public static Font getProductSansMedium(float size) {
        return FontHelper.load(PRODUCT_SANS_MEDIUM, size);
    }

    public static Font getNavenIcon(float size) {
        return FontHelper.load(ICON, size);
    }
}
