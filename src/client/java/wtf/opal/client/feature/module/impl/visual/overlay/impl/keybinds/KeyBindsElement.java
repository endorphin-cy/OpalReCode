package wtf.opal.client.feature.module.impl.visual.overlay.impl.keybinds;

import com.ibm.icu.impl.Pair;
import net.minecraft.client.gui.DrawContext;
import wtf.opal.client.OpalClient;
import wtf.opal.client.binding.repository.BindRepository;
import wtf.opal.client.binding.type.InputType;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.impl.visual.overlay.IOverlayElement;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.repository.FontRepository;
import wtf.opal.client.renderer.text.NVGTextRenderer;
import wtf.opal.utility.render.ColorUtility;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_CENTER;
import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_LEFT;
import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_MIDDLE;
import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_RIGHT;
import static wtf.opal.client.Constants.mc;

public final class KeyBindsElement implements IOverlayElement {

    private static final NVGTextRenderer TITLE_FONT = FontRepository.getFont("productsans-bold");
    private static final NVGTextRenderer ROW_FONT = FontRepository.getFont("productsans-medium");
    private static final NVGTextRenderer ROW_BOLD_FONT = FontRepository.getFont("productsans-bold");
    private static final NVGTextRenderer ICON_FONT = FontRepository.getFont("materialicons-regular");

    private final KeyBindsSettings settings;
    private final BindRepository bindRepository = OpalClient.getInstance().getBindRepository();

    public KeyBindsElement(final OverlayModule module) {
        this.settings = new KeyBindsSettings(module);
    }

    @Override
    public void render(final DrawContext context, final float delta, final boolean isBloom) {
        if (isBloom) return;

        final float scale = settings.getScale();
        final ScreenPositionProperty pos = settings.getScreenPosition();
        final float x = pos.getScaledX() + settings.getXOffset();
        final float y = pos.getScaledY() + settings.getYOffset();

        final List<Entry> entries = collectEntries(settings.isOnlyEnabled(), settings.getMaxEntries());

        final String header = "KeyBinds";
        final float radius = 10.0F;
        final float padding = 7.0F;
        final float headerSize = 11.5F;
        final float headerGap = 4.0F;
        final float dividerGap = 4.0F;
        final float rowSize = 9.0F;
        final float rowH = 14.0F;

        final float headerH = TITLE_FONT.getStringHeight("A", headerSize);
        final float contentH = entries.size() * rowH;

        float nameW = 0.0F;
        float keyW = 0.0F;
        for (final Entry e : entries) {
            nameW = Math.max(nameW, ROW_FONT.getStringWidth(e.name, rowSize));
            keyW = Math.max(keyW, ROW_FONT.getStringWidth(e.key, rowSize));
        }

        final float minWidth = 140.0F;
        final float gap = 16.0F;
        final float width = Math.max(minWidth, padding * 2.0F + nameW + gap + keyW);
        final float height = padding * 2.0F + headerH + headerGap + dividerGap + contentH;

        pos.setWidth(width * scale);
        pos.setHeight(height * scale);

        NVGRenderer.scale(scale, x, y, 0, 0, () -> {
            NVGRenderer.roundedRect(x, y, width, height, radius, NVGRenderer.BLUR_PAINT);
            NVGRenderer.roundedRect(x, y, width, height, radius, 0x80090909);

            // header
            TITLE_FONT.drawString(header, x + width * 0.5F, y + padding + headerH * 0.5F + 0.5F, headerSize, ColorUtility.getHudTextColor(1.0F), false, NVG_ALIGN_CENTER | NVG_ALIGN_MIDDLE);

            // small "keyboard" icon on the right
            ICON_FONT.drawString("\ue312", x + width - padding - 2.0F, y + padding + headerH * 0.5F + 0.5F, 10.5F, ColorUtility.getHudMutedTextColor(0.55F), false, NVG_ALIGN_RIGHT | NVG_ALIGN_MIDDLE);

            // divider (SessionInfo style)
            final float dividerY = y + padding + headerH + headerGap;
            NVGRenderer.rect(x + padding, dividerY, width - (padding * 2.0F), 1.0F, 0x55FFFFFF);

            float cy = dividerY + dividerGap + rowH * 0.5F;
            for (final Entry e : entries) {
                // Match SessionInfo vibe: label is softer gray; value is white/bold.
                ROW_FONT.drawString(e.name, x + padding, cy, rowSize, ColorUtility.getHudMutedTextColor(0.92F), false, NVG_ALIGN_LEFT | NVG_ALIGN_MIDDLE);
                ROW_BOLD_FONT.drawString(e.key, x + width - padding, cy, rowSize, ColorUtility.getHudTextColor(1.0F), false, NVG_ALIGN_RIGHT | NVG_ALIGN_MIDDLE);
                cy += rowH;
            }
        });
    }

    private List<Entry> collectEntries(final boolean onlyEnabled, final int max) {
        if (OpalClient.getInstance().getModuleRepository() == null) return List.of();

        final List<Entry> out = new ArrayList<>();
        for (final Module m : OpalClient.getInstance().getModuleRepository().getModules()) {
            if (m == null) continue;
            if (onlyEnabled && !m.isEnabled()) continue;

            final Optional<Pair<Integer, InputType>> bind = bindRepository.getBindingService().getKeyFromBindable(m);
            if (bind.isEmpty()) continue;

            final String key = bindRepository.getNameFromInteger(bind.get().first);
            if (key == null || key.isBlank()) continue;

            out.add(new Entry(m.getName(), key));
        }

        out.sort(Comparator.comparing(e -> e.name.toLowerCase()));
        if (out.size() > max) {
            return out.subList(0, max);
        }
        return out;
    }

    @Override
    public boolean isActive() {
        return settings.isEnabled() && !mc.getDebugHud().shouldShowDebugHud();
    }

    @Override
    public boolean isBloom() {
        return true;
    }

    private record Entry(String name, String key) {
    }
}
