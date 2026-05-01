package dev.aicoder.mod.modules.impl.misc;

import dev.aicoder.Vitality;
import dev.aicoder.core.impl.FriendManager;
import dev.aicoder.mod.modules.Module;
import java.util.ArrayList;

public class AutoTK extends Module {
    private final ArrayList<String> savedFriends = new ArrayList<>();

    public AutoTK() {
        super("AutoTK", "Automatically clear friends when enabled and restore when disabled", Category.Misc);
    }

    @Override
    public void onEnable() {
        FriendManager friendManager = Vitality.FRIEND;
        if (friendManager != null) {
            savedFriends.clear();
            savedFriends.addAll(friendManager.friendList);
            friendManager.friendList.clear();
            friendManager.save();
        }
    }

    @Override
    public void onDisable() {
        FriendManager friendManager = Vitality.FRIEND;
        if (friendManager != null) {
            friendManager.friendList.clear();
            friendManager.friendList.addAll(savedFriends);
            friendManager.save();
            savedFriends.clear();
        }
    }
}