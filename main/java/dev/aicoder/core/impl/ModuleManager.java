/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  by.radioegor146.nativeobfuscator.Native
 *  net.minecraft.client.gui.DrawContext
 *  net.minecraft.client.sound.PositionedSoundInstance
 *  net.minecraft.client.sound.SoundInstance
 *  net.minecraft.client.util.math.MatrixStack
 *  net.minecraft.entity.effect.StatusEffect
 *  net.minecraft.entity.effect.StatusEffectInstance
 *  net.minecraft.registry.entry.RegistryEntry
 *  net.minecraft.sound.SoundEvents
 *  org.lwjgl.glfw.GLFW
 *  org.lwjgl.opengl.GL11
 */
package dev.aicoder.core.impl;

import dev.aicoder.Endorphins;
import dev.aicoder.api.events.impl.Render2DEvent;
import dev.aicoder.api.events.impl.Render3DEvent;
import dev.aicoder.api.utils.Wrapper;
import dev.aicoder.api.utils.path.BaritoneUtil;
import dev.aicoder.api.utils.render.Render2DUtil;
import dev.aicoder.api.utils.render.TextUtil;
import dev.aicoder.mod.Mod;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.impl.client.AntiCheat;
import dev.aicoder.mod.modules.impl.client.BaritoneModule;
import dev.aicoder.mod.modules.impl.client.ClickGui;
import dev.aicoder.mod.modules.impl.client.DynamicIsland;
import dev.aicoder.mod.modules.impl.client.ClientSetting;
import dev.aicoder.mod.modules.impl.client.GUICharacter;
import dev.aicoder.mod.modules.impl.client.ColorsModule;
import dev.aicoder.mod.modules.impl.client.Fonts;
import dev.aicoder.mod.modules.impl.client.HUD;
import dev.aicoder.mod.modules.impl.client.ItemsCounter;
import dev.aicoder.mod.modules.impl.client.IslandMusic;
import dev.aicoder.mod.modules.impl.client.TextRadar;
import dev.aicoder.mod.modules.impl.combat.AntiCrawl;
import dev.aicoder.mod.modules.impl.combat.AntiPhase;
import dev.aicoder.mod.modules.impl.combat.AntiRegear;
import dev.aicoder.mod.modules.impl.combat.AntiSlowFalling;
import dev.aicoder.mod.modules.impl.combat.AntiWeak;
import dev.aicoder.mod.modules.impl.combat.Aura;
import dev.aicoder.mod.modules.impl.combat.AutoAnchor;
import dev.aicoder.mod.modules.impl.combat.AutoCrystal;
import dev.aicoder.mod.modules.impl.combat.AutoMend;
import dev.aicoder.mod.modules.impl.combat.AutoPush;
import dev.aicoder.mod.modules.impl.combat.AutoRegear;
import dev.aicoder.mod.modules.impl.combat.AutoTrap;
import dev.aicoder.mod.modules.impl.combat.AutoWeb;
import dev.aicoder.mod.modules.impl.combat.Blocker;
import dev.aicoder.mod.modules.impl.combat.Breaker;
import dev.aicoder.mod.modules.impl.combat.Burrow;
import dev.aicoder.mod.modules.impl.combat.CevBreaker;
import dev.aicoder.mod.modules.impl.combat.Criticals;
import dev.aicoder.mod.modules.impl.combat.HoleFiller;
import dev.aicoder.mod.modules.impl.combat.Offhand;
import dev.aicoder.mod.modules.impl.combat.Panic;
import dev.aicoder.mod.modules.impl.combat.PistonCrystal;
import dev.aicoder.mod.modules.impl.combat.Quiver;
import dev.aicoder.mod.modules.impl.combat.SelfTrap;
import dev.aicoder.mod.modules.impl.combat.Surround;
import dev.aicoder.mod.modules.impl.exploit.AntiHunger;
import dev.aicoder.mod.modules.impl.exploit.AntiPacket;
import dev.aicoder.mod.modules.impl.exploit.Blink;
import dev.aicoder.mod.modules.impl.exploit.BowBomb;
import dev.aicoder.mod.modules.impl.exploit.ChorusControl;
import dev.aicoder.mod.modules.impl.exploit.ChunkESP;
import dev.aicoder.mod.modules.impl.exploit.Clip;
import dev.aicoder.mod.modules.impl.exploit.InfiniteTrident;
import dev.aicoder.mod.modules.impl.exploit.MaceSpoof;
import dev.aicoder.mod.modules.impl.exploit.NoResourcePack;
import dev.aicoder.mod.modules.impl.exploit.PacketControl;
import dev.aicoder.mod.modules.impl.exploit.Phase;
import dev.aicoder.mod.modules.impl.exploit.PingSpoof;
import dev.aicoder.mod.modules.impl.exploit.RocketExtend;
import dev.aicoder.mod.modules.impl.exploit.ServerLagger;
import dev.aicoder.mod.modules.impl.exploit.SkinFlicker;
import dev.aicoder.mod.modules.impl.exploit.TeleportLogger;
import dev.aicoder.mod.modules.impl.exploit.XCarry;
import dev.aicoder.mod.modules.impl.misc.AutoEZ;
import dev.aicoder.mod.modules.impl.misc.AutoKit;
import dev.aicoder.mod.modules.impl.misc.AutoLog;
import dev.aicoder.mod.modules.impl.misc.AutoReconnect;
import dev.aicoder.mod.modules.impl.misc.BedCrafter;
// import dev.luminous.mod.modules.impl.misc.Bot;
import dev.aicoder.mod.modules.impl.misc.ChatAppend;
import dev.aicoder.mod.modules.impl.misc.ChestStealer;
import dev.aicoder.mod.modules.impl.misc.ExtraTab;
import dev.aicoder.mod.modules.impl.misc.FakePlayer;
import dev.aicoder.mod.modules.impl.misc.AutoTK;
import dev.aicoder.mod.modules.impl.misc.Friend;
import dev.aicoder.mod.modules.impl.misc.LavaFiller;
import dev.aicoder.mod.modules.impl.misc.NoSound;
import dev.aicoder.mod.modules.impl.misc.NoTerrainScreen;
import dev.aicoder.mod.modules.impl.misc.Nuker;
import dev.aicoder.mod.modules.impl.misc.PacketLogger;
import dev.aicoder.mod.modules.impl.misc.Punctuation;
import dev.aicoder.mod.modules.impl.misc.ShulkerViewer;
import dev.aicoder.mod.modules.impl.misc.Spammer;
import dev.aicoder.mod.modules.impl.misc.Tips;
import dev.aicoder.mod.modules.impl.movement.AntiVoid;
import dev.aicoder.mod.modules.impl.movement.AutoWalk;
import dev.aicoder.mod.modules.impl.movement.ArmorFly;
import dev.aicoder.mod.modules.impl.movement.BlockStrafe;
import dev.aicoder.mod.modules.impl.movement.ElytraFly;
import dev.aicoder.mod.modules.impl.movement.EntityControl;
import dev.aicoder.mod.modules.impl.movement.FastFall;
import dev.aicoder.mod.modules.impl.movement.FastSwim;
import dev.aicoder.mod.modules.impl.movement.FastWeb;
import dev.aicoder.mod.modules.impl.movement.Flatten;
import dev.aicoder.mod.modules.impl.movement.Fly;
import dev.aicoder.mod.modules.impl.movement.HoleSnap;
import dev.aicoder.mod.modules.impl.movement.MovementSync;
import dev.aicoder.mod.modules.impl.movement.NoJumpDelay;
import dev.aicoder.mod.modules.impl.movement.NoSlow;
import dev.aicoder.mod.modules.impl.movement.PacketFly;
import dev.aicoder.mod.modules.impl.movement.SafeWalk;
import dev.aicoder.mod.modules.impl.movement.Scaffold;
import dev.aicoder.mod.modules.impl.movement.Speed;
import dev.aicoder.mod.modules.impl.movement.Sprint;
import dev.aicoder.mod.modules.impl.movement.Step;
import dev.aicoder.mod.modules.impl.movement.Strafe;
import dev.aicoder.mod.modules.impl.movement.VClip;
import dev.aicoder.mod.modules.impl.movement.Velocity;
import dev.aicoder.mod.modules.impl.player.AirPlace;
import dev.aicoder.mod.modules.impl.player.AntiEffects;
import dev.aicoder.mod.modules.impl.player.AutoArmor;
import dev.aicoder.mod.modules.impl.player.AutoPearl;
import dev.aicoder.mod.modules.impl.player.AutoPot;
import dev.aicoder.mod.modules.impl.player.AutoTool;
import dev.aicoder.mod.modules.impl.player.FreeLook;
import dev.aicoder.mod.modules.impl.player.Freecam;
import dev.aicoder.mod.modules.impl.player.InteractTweaks;
import dev.aicoder.mod.modules.impl.player.NoFall;
import dev.aicoder.mod.modules.impl.player.PacketEat;
import dev.aicoder.mod.modules.impl.player.PacketMine;
import dev.aicoder.mod.modules.impl.player.Replenish;
import dev.aicoder.mod.modules.impl.player.Sorter;
import dev.aicoder.mod.modules.impl.player.TimerModule;
import dev.aicoder.mod.modules.impl.player.Yaw;
import dev.aicoder.mod.modules.impl.render.Ambience;
import dev.aicoder.mod.modules.impl.render.AspectRatio;
import dev.aicoder.mod.modules.impl.render.BreakESP;
import dev.aicoder.mod.modules.impl.render.CameraClip;
import dev.aicoder.mod.modules.impl.render.Chams;
import dev.aicoder.mod.modules.impl.render.Crosshair;
import dev.aicoder.mod.modules.impl.render.ESP;
import dev.aicoder.mod.modules.impl.render.Fov;
import dev.aicoder.mod.modules.impl.render.HighLight;
import dev.aicoder.mod.modules.impl.render.HoleESP;
import dev.aicoder.mod.modules.impl.render.Hotbar;
import dev.aicoder.mod.modules.impl.render.KillEffect;
import dev.aicoder.mod.modules.impl.render.LogoutSpots;
import dev.aicoder.mod.modules.impl.render.MotionCamera;
import dev.aicoder.mod.modules.impl.render.NameTags;
import dev.aicoder.mod.modules.impl.render.NoRender;
import dev.aicoder.mod.modules.impl.render.PhaseESP;
import dev.aicoder.mod.modules.impl.render.PlaceRender;
import dev.aicoder.mod.modules.impl.render.PopChams;
import dev.aicoder.mod.modules.impl.render.ShaderModule;
import dev.aicoder.mod.modules.impl.render.TotemParticle;
import dev.aicoder.mod.modules.impl.render.Tracers;
import dev.aicoder.mod.modules.impl.render.Trajectories;
import dev.aicoder.mod.modules.impl.render.ViewModel;
import dev.aicoder.mod.modules.impl.render.Xray;
import dev.aicoder.mod.modules.impl.render.Zoom;
import dev.aicoder.mod.modules.impl.render.TargetESP;
import dev.aicoder.mod.modules.impl.render.TargetHud;
import dev.aicoder.mod.modules.impl.render.WaterMark;
import dev.aicoder.mod.modules.settings.Setting;
import dev.aicoder.mod.modules.settings.impl.BindSetting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import org.lwjgl.opengl.GL11;

public class ModuleManager
implements Wrapper {
    private final ArrayList<Module> modules = new ArrayList();
    private final ArrayList<ToggleBanner> toggleBanners = new ArrayList();
    private boolean notificationMouseWasDown = false;
    private boolean interactiveToggleInBanner = false;

    public ArrayList<Module> getModules() {
        return this.modules;
    }

    public ModuleManager() {
        this.init();
    }

    public void init() {
        if (BaritoneUtil.loaded) {
            this.addModule(new BaritoneModule());
        }
        this.addModule(new Panic());
        this.addModule(new AutoKit());
        this.addModule(new Fonts());
        this.addModule(new NoTerrainScreen());
        this.addModule(new AutoCrystal());
        this.addModule(new Ambience());
        this.addModule(new AntiHunger());
        this.addModule(new AntiVoid());
        this.addModule(new AutoWalk());
        this.addModule(new ArmorFly());
        this.addModule(new VClip());
        this.addModule(new ExtraTab());
        this.addModule(new AntiWeak());
        this.addModule(new AntiSlowFalling());
        this.addModule(new BedCrafter());
        this.addModule(new Friend());
        this.addModule(new AspectRatio());
        this.addModule(new ChunkESP());
        this.addModule(new Aura());
        this.addModule(new PistonCrystal());
        this.addModule(new AutoAnchor());
        this.addModule(new PhaseESP());
        this.addModule(new AutoArmor());
        this.addModule(new Breaker());
        this.addModule(new AutoLog());
        this.addModule(new AutoEZ());
        this.addModule(new SelfTrap());
        this.addModule(new Sorter());
        this.addModule(new AutoMend());
        this.addModule(new AutoPot());
        this.addModule(new AutoPush());
        this.addModule(new Offhand());
        this.addModule(new Nuker());
        this.addModule(new AutoTrap());
        this.addModule(new AutoWeb());
        this.addModule(new Blink());
        this.addModule(new ChorusControl());
        this.addModule(new BlockStrafe());
        this.addModule(new FastSwim());
        this.addModule(new Blocker());
        this.addModule(new Quiver());
        this.addModule(new BowBomb());
        this.addModule(new BreakESP());
        this.addModule(new Burrow());
        this.addModule(new Punctuation());
        this.addModule(new MaceSpoof());
        this.addModule(new CameraClip());
        this.addModule(new ChatAppend());
        this.addModule(new ChestStealer());
        this.addModule(new ClickGui());
        this.addModule(new DynamicIsland());
        this.addModule(new GUICharacter());
        IslandMusic islandMusic = new IslandMusic();
        this.addModule(islandMusic);
        this.addModule(new InfiniteTrident());
        this.addModule(new ColorsModule());
        this.addModule(new AutoRegear());
        this.addModule(new LavaFiller());
        this.addModule(new AntiPhase());
        this.addModule(new Clip());
        this.addModule(new AntiCheat());
        this.addModule(new ItemsCounter());
        this.addModule(new Fov());
        this.addModule(new Criticals());
        this.addModule(new CevBreaker());
        this.addModule(new Crosshair());
        this.addModule(new Chams());
        this.addModule(new AntiPacket());
        this.addModule(new AutoReconnect());
        this.addModule(new ESP());
        this.addModule(new HoleESP());
        this.addModule(new Tracers());
        this.addModule(new MovementSync());
        this.addModule(new ElytraFly());
        this.addModule(new PacketLogger());
        this.addModule(new TeleportLogger());
        this.addModule(new SkinFlicker());
        this.addModule(new EntityControl());
        this.addModule(new NameTags());
        this.addModule(new ShulkerViewer());
        this.addModule(new PingSpoof());
        this.addModule(new FakePlayer());
        this.addModule(new Spammer());
        this.addModule(new MotionCamera());
        this.addModule(new HighLight());
        this.addModule(new Hotbar());
        this.addModule(new FastFall());
        this.addModule(new FastWeb());
        this.addModule(new Flatten());
        this.addModule(new Fly());
        this.addModule(new Yaw());
        this.addModule(new Freecam());
        this.addModule(new FreeLook());
        this.addModule(new TimerModule());
        this.addModule(new Tips());
        this.addModule(new ClientSetting());
        islandMusic.enable();
        this.addModule(new TextRadar());
        this.addModule(new HUD());
        this.addModule(new NoResourcePack());
        this.addModule(new RocketExtend());
        this.addModule(new HoleFiller());
        this.addModule(new HoleSnap());
        this.addModule(new LogoutSpots());
        this.addModule(new AutoTool());
        this.addModule(new Trajectories());
        this.addModule(new KillEffect());
        this.addModule(new AutoPearl());
        this.addModule(new AntiEffects());
        this.addModule(new NoFall());
        this.addModule(new NoRender());
        this.addModule(new NoSlow());
        this.addModule(new NoSound());
        this.addModule(new AirPlace());
        this.addModule(new Xray());
        this.addModule(new PacketEat());
        this.addModule(new PacketFly());
        this.addModule(new PacketMine());
        this.addModule(new PacketControl());
        this.addModule(new Phase());
        this.addModule(new PlaceRender());
        this.addModule(new InteractTweaks());
        this.addModule(new PopChams());
        this.addModule(new Replenish());
        this.addModule(new ServerLagger());
        this.addModule(new Scaffold());
        this.addModule(new ShaderModule());
        this.addModule(new AntiCrawl());
        this.addModule(new AntiRegear());
        this.addModule(new SafeWalk());
        this.addModule(new NoJumpDelay());
        this.addModule(new Speed());
        this.addModule(new Sprint());
        this.addModule(new Strafe());
        this.addModule(new Step());
        this.addModule(new Surround());
        this.addModule(new TotemParticle());
        this.addModule(new Velocity());
        this.addModule(new ViewModel());
        this.addModule(new XCarry());
        this.addModule(new Zoom());
        this.addModule(new AutoTK());
        this.addModule(new TargetESP());
        this.addModule(new TargetHud());
        this.addModule(new WaterMark());
        this.modules.sort(Comparator.comparing(Mod::getName));
    }

    public void onKeyReleased(int eventKey) {
        if (eventKey == -1 || eventKey == 0) {
            return;
        }
        this.handleKeyEvent(eventKey, false);
    }

    public void onKeyPressed(int eventKey) {
        if (eventKey == -1 || eventKey == 0) {
            return;
        }
        this.handleKeyEvent(eventKey, true);
    }

    private void handleKeyEvent(int key, boolean isPressed) {
        if (DynamicIsland.handleGlobalKey(key, isPressed)) {
            return;
        }
        for (Module module : this.modules) {
            BindSetting bindSetting = module.getBindSetting();
            if (bindSetting.getValue() == key) {
                if (isPressed && ModuleManager.mc.currentScreen == null) {
                    module.toggle();
                    bindSetting.holding = true;
                } else if (!isPressed && bindSetting.isHoldEnable() && bindSetting.holding) {
                    module.toggle();
                    bindSetting.holding = false;
                }
            }
            for (Setting setting : module.getSettings()) {
                BindSetting bind;
                if (!(setting instanceof BindSetting) || (bind = (BindSetting)setting).getValue() != key) continue;
                bind.setPressed(isPressed);
            }
        }
    }

    public void onLogin() {
        for (Module module : this.modules) {
            if (!module.isOn()) continue;
            module.onLogin();
        }
    }

    public void onLogout() {
        for (Module module : this.modules) {
            if (!module.isOn()) continue;
            module.onLogout();
        }
    }

    public void onRender2D(DrawContext drawContext) {
        block5: {
            for (Module module : this.modules) {
                if (!module.isOn()) continue;
                try {
                    module.onRender2D(drawContext, mc.getRenderTickCounter().getTickDelta(true));
                }
                catch (Exception e) {
                    e.printStackTrace();
                    if (!ClientSetting.INSTANCE.debug.getValue()) continue;
                    CommandManager.sendMessage("\u00a74An error has occurred (" + module.getName() + " [onRender2D]) Message: [" + e.getMessage() + "]");
                }
            }
            try {
                Endorphins.EVENT_BUS.post(Render2DEvent.get(drawContext, mc.getRenderTickCounter().getTickDelta(true)));
            }
            catch (Exception e) {
                e.printStackTrace();
                if (!ClientSetting.INSTANCE.debug.getValue()) break block5;
                CommandManager.sendMessage("\u00a74An error has occurred (Render3DEvent) Message: [" + e.getMessage() + "]");
            }
        }
        this.renderToggleBanners(drawContext);
    }

    public void render3D(MatrixStack matrices) {
        block5: {
            GL11.glEnable((int)2848);
            for (Module module : this.modules) {
                if (!module.isOn()) continue;
                try {
                    module.onRender3D(matrices);
                }
                catch (Exception e) {
                    e.printStackTrace();
                    if (!ClientSetting.INSTANCE.debug.getValue()) continue;
                    CommandManager.sendMessage("\u00a74An error has occurred (" + module.getName() + " [onRender3D]) Message: [" + e.getMessage() + "]");
                }
            }
            try {
                Endorphins.EVENT_BUS.post(Render3DEvent.get(matrices, mc.getRenderTickCounter().getTickDelta(true)));
            }
            catch (Exception e) {
                e.printStackTrace();
                if (!ClientSetting.INSTANCE.debug.getValue()) break block5;
                CommandManager.sendMessage("\u00a74An error has occurred (Render3DEvent) Message: [" + e.getMessage() + "]");
            }
        }
        GL11.glDisable((int)2848);
    }

    public void showToggleBanner(Module module, boolean enabled) {
        return;
    }

    private void renderToggleBanners(DrawContext ctx) {
        this.toggleBanners.clear();
    }

    private void renderPotionListLegacy(DrawContext ctx) {
        if (ModuleManager.mc.player == null) {
            return;
        }
        int margin = 14;
        int startX = margin + 2;
        int startY = margin + 92;
        int pillH = 14;
        int pillPad = 6;
        int idx = 0;
        for (StatusEffectInstance se : ModuleManager.mc.player.getStatusEffects()) {
            String name = ((StatusEffect)se.getEffectType().value()).getName().getString();
            int ticks = se.getDuration();
            int totalSec = Math.max(0, ticks / 20);
            int mm = totalSec / 60;
            int ss = totalSec % 60;
            String time = String.format("%d:%02d", mm, ss);
            String text = name + " " + time;
            int tw = ClickGui.getInstance().font.getValue() ? (int)FontManager.ui.getWidth(text) : (int)TextUtil.getWidth(text);
            int pillW = tw + pillPad * 2;
            int x = startX;
            int y = startY + idx * (pillH + 4);
            int keyCodec = 180;
            Render2DUtil.drawRoundedRect(ctx.getMatrices(), x, y, pillW, pillH, 4.0f, new Color(255, 255, 255, keyCodec));
            Render2DUtil.drawRoundedStroke(ctx.getMatrices(), x, y, pillW, pillH, 4.0f, new Color(220, 224, 230, 160), 48);
            int tx = x + pillPad;
            double ty = (double)y + (double)((float)pillH - (ClickGui.getInstance().font.getValue() ? FontManager.ui.getFontHeight() : TextUtil.getHeight())) / 2.0;
            TextUtil.drawString(ctx, text, tx, ty, new Color(30, 30, 30).getRGB(), ClickGui.getInstance().font.getValue());
            if (++idx < 5) continue;
            break;
        }
    }

    private void renderPotionBanners(DrawContext ctx) {
    }

    private String formatDuration(int ticks) {
        int totalSec = Math.max(0, ticks / 20);
        int mm = totalSec / 60;
        int ss = totalSec % 60;
        return String.format("%d:%02d", mm, ss);
    }

    private Module getModuleByDisplayName(String name) {
        for (Module m : this.modules) {
            if (!m.getDisplayName().equalsIgnoreCase(name) && !m.getName().equalsIgnoreCase(name)) continue;
            return m;
        }
        return null;
    }

    public void addModule(Module module) {
        this.modules.add(module);
    }

    public Module getModuleByName(String string) {
        for (Module module : this.modules) {
            if (!module.getName().equalsIgnoreCase(string)) continue;
            return module;
        }
        return null;
    }

    private static class ToggleBanner {
        public final String name;
        public final boolean enabled;
        public final long start;

        public ToggleBanner(String name, boolean enabled, long start) {
            this.name = name;
            this.enabled = enabled;
            this.start = start;
        }
    }
}
