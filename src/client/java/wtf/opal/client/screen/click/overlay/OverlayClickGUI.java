package wtf.opal.client.screen.click.overlay;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import wtf.opal.client.OpalClient;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.screen.click.dropdown.panel.property.PropertyProvider;
import wtf.opal.utility.misc.Multithreading;

import java.util.concurrent.TimeUnit;

import static wtf.opal.client.Constants.mc;

public final class OverlayClickGUI extends Screen {

    private PropertyProvider propertyProvider;

    public OverlayClickGUI() {
        super(Text.empty());
    }

    @Override
    public void renderBackground(final DrawContext context, final int mouseX, final int mouseY, final float deltaTicks) {
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {
        final boolean frameStarted = NVGRenderer.beginFrame();

        if (this.propertyProvider != null) {
            this.propertyProvider.setX(18.0F);
            this.propertyProvider.setY(18.0F);
            this.propertyProvider.setWidth(Math.min(240.0F, mc.getWindow().getScaledWidth() - 36.0F));
            this.propertyProvider.render(context, mouseX, mouseY, delta);
        }

        if (frameStarted) {
            NVGRenderer.endFrameAndReset(true);
        }
    }

    @Override
    public boolean mouseClicked(final Click click, final boolean doubled) {
        if (this.propertyProvider != null) {
            this.propertyProvider.mouseClicked(click.x(), click.y(), click.button());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(final Click click) {
        if (this.propertyProvider != null) {
            this.propertyProvider.mouseReleased(click.x(), click.y(), click.button());
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double horizontalAmount, final double verticalAmount) {
        if (this.propertyProvider != null) {
            this.propertyProvider.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }
        return true;
    }

    @Override
    public boolean keyPressed(final KeyInput keyInput) {
        super.keyPressed(keyInput);
        if (this.propertyProvider != null) {
            this.propertyProvider.keyPressed(keyInput);
        }
        return true;
    }

    @Override
    public boolean charTyped(final CharInput charInput) {
        if (this.propertyProvider != null) {
            this.propertyProvider.charTyped((char) charInput.codepoint(), charInput.modifiers());
        }
        return true;
    }

    @Override
    protected void init() {
        final OverlayModule overlayModule = OpalClient.getInstance().getModuleRepository().getModule(OverlayModule.class);
        this.propertyProvider = new PropertyProvider(overlayModule, () -> true, null);
        this.propertyProvider.init();
    }

    @Override
    public void close() {
        if (this.propertyProvider != null) {
            this.propertyProvider.close();
        }
        Multithreading.schedule(
                () -> OpalClient.getInstance().getModuleRepository().getModule(wtf.opal.client.feature.module.impl.visual.OverlayClickGUIModule.class).setEnabled(false),
                100, TimeUnit.MILLISECONDS
        );
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
