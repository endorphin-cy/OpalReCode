/*
 * Decompiled with CFR 0.152.
 */
package dev.aicoder.mod.commands.impl;

import dev.aicoder.Endorphins;
import dev.aicoder.core.Manager;
import dev.aicoder.core.impl.ConfigManager;
import dev.aicoder.mod.commands.Command;
import dev.aicoder.mod.modules.impl.client.Fonts;
import java.io.File;
import java.util.List;

public class LoadCommand
extends Command {
    public LoadCommand() {
        super("load", "[config]");
    }

    @Override
    public void runCommand(String[] parameters) {
        if (parameters.length == 0) {
            this.sendUsage();
            return;
        }
        this.sendChatMessage("\u00a7fLoading..");
        ConfigManager.options = Manager.getFile("cfg" + File.separator + parameters[0] + ".cfg");
        Endorphins.CONFIG = new ConfigManager();
        Endorphins.CONFIG.load();
        ConfigManager.options = Manager.getFile("options.txt");
        Endorphins.save();
        Fonts.INSTANCE.refresh();
    }

    @Override
    public String[] getAutocorrect(int count, List<String> seperated) {
        return null;
    }
}

