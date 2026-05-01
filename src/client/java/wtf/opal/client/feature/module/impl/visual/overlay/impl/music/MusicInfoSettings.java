package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import wtf.opal.client.feature.helper.impl.render.ScaleProperty;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.GroupProperty;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;

public final class MusicInfoSettings {

    private final BooleanProperty enabled;
    private final ScreenPositionProperty screenPosition;
    private final NumberProperty xOffset;
    private final NumberProperty yOffset;
    private final ScaleProperty scale;
    private final BooleanProperty showTimeInfo;
    private final BooleanProperty showProgressBar;
    private final BooleanProperty showLyrics;
    private final BooleanProperty showSecondaryLyric;

    MusicInfoSettings(final OverlayModule module) {
        this.enabled = new BooleanProperty("Enabled", true);
        this.screenPosition = new ScreenPositionProperty("Screen Position", 0.02F, 0.12F);
        this.xOffset = new NumberProperty("X offset", 0, -500, 500, 1);
        this.yOffset = new NumberProperty("Y offset", 0, -500, 500, 1);
        this.scale = ScaleProperty.newNVGElement();
        this.showTimeInfo = new BooleanProperty("Time info", true);
        this.showProgressBar = new BooleanProperty("Progress bar", true);
        this.showLyrics = new BooleanProperty("Lyrics", true);
        this.showSecondaryLyric = new BooleanProperty("Secondary lyric", true).hideIf(() -> !showLyrics.getValue());

        module.addProperties(new GroupProperty(
                "Music info",
                this.enabled,
                this.screenPosition,
                this.xOffset,
                this.yOffset,
                this.scale.get(),
                this.showTimeInfo,
                this.showProgressBar,
                this.showLyrics,
                this.showSecondaryLyric
        ));
    }

    public boolean isEnabled() {
        return this.enabled.getValue();
    }

    public ScreenPositionProperty getScreenPosition() {
        return this.screenPosition;
    }

    public float getXOffset() {
        return this.xOffset.getValue().floatValue();
    }

    public float getYOffset() {
        return this.yOffset.getValue().floatValue();
    }

    public float getScale() {
        return this.scale.getScale();
    }

    public boolean isShowTimeInfo() {
        return this.showTimeInfo.getValue();
    }

    public boolean isShowProgressBar() {
        return this.showProgressBar.getValue();
    }

    public boolean isShowLyrics() {
        return this.showLyrics.getValue();
    }

    public boolean isShowSecondaryLyric() {
        return this.showSecondaryLyric.getValue();
    }
}
