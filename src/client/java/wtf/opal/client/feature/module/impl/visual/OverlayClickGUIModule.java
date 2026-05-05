package wtf.opal.client.feature.module.impl.visual;

import org.lwjgl.glfw.GLFW;
import wtf.opal.client.OpalClient;
import wtf.opal.client.binding.type.InputType;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.screen.click.overlay.OverlayClickGUI;
import wtf.opal.event.impl.render.RenderBloomEvent;
import wtf.opal.event.subscriber.Subscribe;

import static wtf.opal.client.Constants.mc;

public final class OverlayClickGUIModule extends Module {

    private final OverlayClickGUI overlayClickGUI = new OverlayClickGUI();

    public OverlayClickGUIModule() {
        super("Overlay Click GUI", "A display for adjusting overlay positions.", ModuleCategory.VISUAL);
        OpalClient.getInstance().getBindRepository().getBindingService().register(GLFW.GLFW_KEY_RIGHT_ALT, this, InputType.KEYBOARD);
    }

    @Override
    protected void onEnable() {
        mc.setScreen(this.overlayClickGUI);
    }

    @Override
    protected void onDisable() {
        if (mc.currentScreen == this.overlayClickGUI) {
            this.overlayClickGUI.close();
        }
    }

    @Subscribe
    public void onBloomRender(final RenderBloomEvent event) {
        if (mc.currentScreen == this.overlayClickGUI) {
            this.overlayClickGUI.render(event.drawContext(), -1, -1, event.tickDelta());
        }
    }

}
