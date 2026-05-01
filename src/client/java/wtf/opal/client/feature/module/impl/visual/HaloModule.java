package wtf.opal.client.feature.module.impl.visual;

import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;

public final class HaloModule extends Module {

    private final BooleanProperty players = new BooleanProperty("Players", true);

    private final NumberProperty size = new NumberProperty("Size", 0.55, 0.10, 2.50, 0.01);
    private final NumberProperty height = new NumberProperty("Height", 0.10, -0.30, 1.50, 0.01);
    private final NumberProperty bob = new NumberProperty("Bob", 0.10, 0.0, 1.50, 0.01);
    private final NumberProperty spinSpeed = new NumberProperty("Spin speed", 2.5, 0.0, 20.0, 0.1);

    public HaloModule() {
        super("Halo", "Renders a halo above players.", ModuleCategory.VISUAL);
        addProperties(players, size, height, bob, spinSpeed);
    }

    public boolean isPlayers() {
        return players.getValue();
    }

    public float getSize() {
        return size.getValue().floatValue();
    }

    public float getHeight() {
        return height.getValue().floatValue();
    }

    public float getBob() {
        return bob.getValue().floatValue();
    }

    public float getSpinSpeed() {
        return spinSpeed.getValue().floatValue();
    }
}
