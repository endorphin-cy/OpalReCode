package wtf.opal.client.feature.helper.impl.player;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import wtf.opal.client.feature.helper.IHelper;
import wtf.opal.event.EventDispatcher;
import wtf.opal.event.impl.game.packet.ReceivePacketEvent;
import wtf.opal.event.impl.game.server.ServerDisconnectEvent;
import wtf.opal.event.subscriber.Subscribe;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static wtf.opal.client.Constants.mc;

public final class TotemPopTracker implements IHelper {

    // Vanilla uses this status for "use totem of undying" (byte 35) across modern versions.
    private static final int TOTEM_STATUS = 35;

    private final Map<UUID, Integer> popsByUuid = new HashMap<>();

    private TotemPopTracker() {
    }

    @Subscribe
    public void onReceivePacket(final ReceivePacketEvent event) {
        if (mc.world == null) return;
        if (!(event.getPacket() instanceof EntityStatusS2CPacket status)) return;
        if (((int) status.getStatus() & 0xFF) != TOTEM_STATUS) return;

        final Entity e = status.getEntity(mc.world);
        if (!(e instanceof PlayerEntity player)) return;

        popsByUuid.merge(player.getUuid(), 1, Integer::sum);
    }

    @Subscribe
    public void onDisconnect(final ServerDisconnectEvent event) {
        popsByUuid.clear();
    }

    public int getPops(final PlayerEntity player) {
        if (player == null) return 0;
        return popsByUuid.getOrDefault(player.getUuid(), 0);
    }

    private static TotemPopTracker instance;

    public static TotemPopTracker get() {
        return instance;
    }

    public static void setInstance() {
        instance = new TotemPopTracker();
        EventDispatcher.subscribe(instance);
    }
}

