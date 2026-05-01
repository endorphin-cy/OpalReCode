package dev.aicoder.api.utils.skia.font;

public enum FontType {
    TTF,
    OTF,
    UNKNOWN;

    public static FontType fromString(String value) {
        return switch (value == null ? "" : value.toLowerCase()) {
            case "ttf" -> TTF;
            case "otf" -> OTF;
            default -> UNKNOWN;
        };
    }
}
