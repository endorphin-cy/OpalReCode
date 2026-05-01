package dev.aicoder.mod.modules.impl.render;

import dev.aicoder.Endorphins;
import dev.aicoder.api.events.eventbus.EventListener;
import dev.aicoder.api.events.impl.ClientTickEvent;
import dev.aicoder.api.utils.render.animation.CaptureMark;
import dev.aicoder.api.utils.render.animation.PlayerHalo;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.settings.impl.BooleanSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

public class TargetESP extends Module {
    public static TargetESP INSTANCE;
    public final BooleanSetting nurikZapen = this.add(new BooleanSetting("NurikZapen", true));
    public final BooleanSetting halo = this.add(new BooleanSetting("Halo", true).setParent());
    public final SliderSetting haloSize = this.add(new SliderSetting("HaloSize", 0.9, 0.3, 2.0, 0.05, this.halo::isOpen));
    public final SliderSetting haloHeight = this.add(new SliderSetting("HaloHeight", 0.3, -0.2, 1.2, 0.01, this.halo::isOpen));
    public final SliderSetting haloBob = this.add(new SliderSetting("HaloBob", 0.05, 0.0, 0.3, 0.01, this.halo::isOpen));
    public final SliderSetting haloSpinSpeed = this.add(new SliderSetting("HaloSpin", 3.0, -12.0, 12.0, 0.1, this.halo::isOpen));
    public final BooleanSetting players = this.add(new BooleanSetting("Players", true));

    public TargetESP() {
        super("TargetESP", Module.Category.Render);
        this.setChinese("目标ESP");
        INSTANCE = this;
    }

    @EventListener
    public void onTick(ClientTickEvent event) {
        if (nullCheck()) {
            return;
        }
        CaptureMark.tick();
    }

    @Override
    public void onRender3D(MatrixStack matrixStack) {
        if (nullCheck()) {
            return;
        }

        for (Entity entity : Endorphins.THREAD.getEntities()) {
            if (entity instanceof PlayerEntity && entity != mc.player && players.getValue()) {
                if (nurikZapen.getValue()) {
                    CaptureMark.render(entity);
                }
            }
        }
    }
}
