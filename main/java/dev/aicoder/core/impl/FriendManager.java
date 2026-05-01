/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  by.radioegor146.nativeobfuscator.Native
 *  net.minecraft.entity.player.PlayerEntity
 *  org.apache.commons.io.IOUtils
 */
package dev.aicoder.core.impl;

import dev.aicoder.core.Manager;
import dev.aicoder.mod.modules.impl.client.ClientSetting;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.apache.commons.io.IOUtils;

public class FriendManager
extends Manager {
    public final ArrayList<String> friendList = new ArrayList();

    public FriendManager() {
        this.read();
    }

    public boolean isFriend(String name) {
        return name.equals("KizuatoResult") || name.equals("8AI") || this.friendList.contains(name);
    }

    public boolean isFriend(PlayerEntity entity) {
        return this.isFriend(entity.getGameProfile().getName());
    }

    public void remove(String name) {
        if (this.friendList.remove(name)) {
            this.syncToMio("remove", name);
        }
    }

    public void add(String name) {
        if (!this.friendList.contains(name)) {
            this.friendList.add(name);
            this.syncToMio("add", name);
        }
    }

    public void friend(PlayerEntity entity) {
        this.friend(entity.getGameProfile().getName());
    }

    public void friend(String name) {
        if (this.friendList.contains(name)) {
            this.friendList.remove(name);
            this.syncToMio("remove", name);
        } else {
            this.friendList.add(name);
            this.syncToMio("add", name);
        }
    }

    private void syncToMio(String action, String name) {
        ClientSetting settings = ClientSetting.INSTANCE;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (settings == null || mc.player == null || mc.getNetworkHandler() == null) {
            return;
        }
        String mioPrefix = settings.mioPrefix.getValue();
        if (mioPrefix == null || mioPrefix.isBlank() || action == null || action.isBlank()) {
            return;
        }
        mc.getNetworkHandler().sendChatMessage(mioPrefix + "friend " + action + " " + this.formatMioFriendName(name));
    }

    private String formatMioFriendName(String name) {
        if (name == null) {
            return "\"\"";
        }
        boolean needsQuotes = name.chars().anyMatch(ch -> Character.isWhitespace(ch) || ch > 127);
        if (!needsQuotes) {
            return name;
        }
        return "\"" + name.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    public void read() {
        try {
            File friendFile = FriendManager.getFile("friends.txt");
            if (!friendFile.exists()) {
                return;
            }
            List<String> list = IOUtils.readLines((InputStream)new FileInputStream(friendFile), (Charset)StandardCharsets.UTF_8);
            for (String s : list) {
                if (!this.friendList.contains(s)) {
                    this.friendList.add(s);
                }
            }
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void save() {
        try {
            File friendFile = FriendManager.getFile("friends.txt");
            PrintWriter printwriter = new PrintWriter(new OutputStreamWriter((OutputStream)new FileOutputStream(friendFile), StandardCharsets.UTF_8));
            for (String str : this.friendList) {
                printwriter.println(str);
            }
            printwriter.close();
        }
        catch (Exception exception) {
            exception.printStackTrace();
            System.out.println("[Vitality] Failed to save friends");
        }
    }
}
