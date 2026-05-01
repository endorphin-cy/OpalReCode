package wtf.opal.client.feature.module.impl.utility;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.StringProperty;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.event.impl.game.PreGameTickEvent;
import wtf.opal.event.impl.game.player.interaction.AttackEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.utility.player.PlayerUtility;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static wtf.opal.client.Constants.mc;

/**
 * Client-side fake player for testing/visuals. Based on the legacy implementation in /main.
 */
public final class FakePlayerModule extends Module {

    private static final int FAKE_ENTITY_ID = -777_777;
    private static final UUID FAKE_UUID = UUID.fromString("66666666-6666-6666-6666-666666666666");

    private final StringProperty name = new StringProperty("Name", "FakePlayer");
    private final BooleanProperty copyInventory = new BooleanProperty("Copy inventory", true);
    private final BooleanProperty autoTotemHands = new BooleanProperty("AutoTotem", true);
    private final BooleanProperty damage = new BooleanProperty("Damage", true);

    private final BooleanProperty record = new BooleanProperty("Record", false);
    private final BooleanProperty play = new BooleanProperty("Play", false);

    private OtherClientPlayerEntity fakePlayer;
    private final List<PlayerState> recorded = new ArrayList<>();
    private boolean lastRecordValue;
    private int playbackIndex;

    public FakePlayerModule() {
        super("Fake Player", "Spawns a client-side fake player entity.", ModuleCategory.UTILITY);
        addProperties(name, copyInventory, autoTotemHands, damage, record, play);
    }

    @Override
    public String getSuffix() {
        return name.getValue();
    }

    @Override
    protected void onEnable() {
        if (mc.world == null || mc.player == null) {
            setEnabled(false);
            return;
        }

        this.fakePlayer = new OtherClientPlayerEntity(
                mc.world,
                new GameProfile(FAKE_UUID, name.getValue())
        );
        this.fakePlayer.setId(FAKE_ENTITY_ID);
        this.fakePlayer.copyPositionAndRotation(mc.player);
        this.fakePlayer.setYaw(mc.player.getYaw());
        this.fakePlayer.setPitch(mc.player.getPitch());
        this.fakePlayer.setHeadYaw(mc.player.getHeadYaw());
        this.fakePlayer.setBodyYaw(mc.player.getBodyYaw());
        this.fakePlayer.setSneaking(mc.player.isSneaking());
        this.fakePlayer.setPose(mc.player.getPose());

        if (copyInventory.getValue()) {
            this.fakePlayer.getInventory().clone(mc.player.getInventory());
            this.fakePlayer.setHealth(mc.player.getHealth());
            this.fakePlayer.setAbsorptionAmount(mc.player.getAbsorptionAmount());
        }

        mc.world.addEntity(this.fakePlayer);
    }

    @Override
    protected void onDisable() {
        if (mc.world != null && this.fakePlayer != null) {
            mc.world.removeEntity(this.fakePlayer.getId(), Entity.RemovalReason.DISCARDED);
        }
        this.fakePlayer = null;
        this.recorded.clear();
        this.playbackIndex = 0;
        this.lastRecordValue = false;
    }

    @Subscribe
    public void onPreTick(final PreGameTickEvent event) {
        if (mc.world == null || mc.player == null) {
            // World got unloaded while enabled.
            setEnabled(false);
            return;
        }
        if (this.fakePlayer == null || this.fakePlayer.getEntityWorld() != mc.world) {
            setEnabled(false);
            return;
        }

        if (autoTotemHands.getValue()) {
            ensureTotemInHand(Hand.MAIN_HAND);
            ensureTotemInHand(Hand.OFF_HAND);
        }

        // Rising edge: clear record buffer when user toggles record on.
        final boolean recordNow = record.getValue();
        if (recordNow && !lastRecordValue) {
            recorded.clear();
            playbackIndex = 0;
        }
        lastRecordValue = recordNow;

        if (recordNow) {
            recorded.add(PlayerState.capture(mc.player));
        }

        if (play.getValue() && !recorded.isEmpty()) {
            playbackIndex++;
            if (playbackIndex >= recorded.size()) {
                playbackIndex = 0;
            }
            applyState(recorded.get(playbackIndex));
        }
    }

    @Subscribe
    public void onAttack(final AttackEvent event) {
        if (!damage.getValue()) return;
        if (mc.player == null || mc.world == null) return;
        if (fakePlayer == null) return;

        if (event.getTarget() == null || event.getTarget().getId() != fakePlayer.getId()) {
            return;
        }

        final float amount = (float) Math.max(1.0, PlayerUtility.getStackAttackDamage(mc.player.getMainHandStack()));

        // Client-side fake player doesn't have a server world; simulate damage locally.
        fakePlayer.setHealth(Math.max(0.0F, fakePlayer.getHealth() - amount));
        fakePlayer.animateDamage(amount);

        if (fakePlayer.getHealth() <= 0.0F) {
            mc.world.removeEntity(fakePlayer.getId(), Entity.RemovalReason.KILLED);
            fakePlayer = null;
            // Disable module to avoid leaving it in a broken state.
            setEnabled(false);
        }
    }

    private void ensureTotemInHand(final Hand hand) {
        if (fakePlayer == null) return;
        final ItemStack stack = fakePlayer.getStackInHand(hand);
        if (stack.getItem() != Items.TOTEM_OF_UNDYING) {
            fakePlayer.setStackInHand(hand, new ItemStack((ItemConvertible) Items.TOTEM_OF_UNDYING));
        }
    }

    private void applyState(final PlayerState s) {
        if (fakePlayer == null) return;

        fakePlayer.setYaw(s.yaw);
        fakePlayer.setPitch(s.pitch);
        fakePlayer.setHeadYaw(s.headYaw);
        fakePlayer.setBodyYaw(s.bodyYaw);

        final Vec3d pos = new Vec3d(s.x, s.y, s.z);
        fakePlayer.updateTrackedPositionAndAngles(pos, s.yaw, s.pitch);
        fakePlayer.updateTrackedPosition(pos);
    }

    private record PlayerState(double x, double y, double z, float yaw, float pitch, float headYaw, float bodyYaw) {
        static PlayerState capture(final net.minecraft.entity.player.PlayerEntity p) {
            return new PlayerState(
                    p.getX(),
                    p.getY(),
                    p.getZ(),
                    p.getYaw(),
                    p.getPitch(),
                    p.getHeadYaw(),
                    p.getBodyYaw()
            );
        }
    }
}
