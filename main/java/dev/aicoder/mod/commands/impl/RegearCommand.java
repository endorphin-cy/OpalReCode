package dev.aicoder.mod.commands.impl;

import dev.aicoder.api.utils.player.RegearKitManager;
import dev.aicoder.core.impl.CommandManager;
import dev.aicoder.mod.commands.Command;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RegearCommand extends Command {
    public RegearCommand() {
        super("regear", "save <name> | load <name> | delete <name> | list | current | clear");
    }

    @Override
    public void runCommand(String[] parameters) {
        if (parameters.length < 1) {
            this.sendUsage();
            return;
        }
        switch (parameters[0].toLowerCase()) {
            case "save":
            case "create": {
                if (parameters.length != 2) {
                    CommandManager.sendMessage("\u00a7cUsage: .regear save <name>");
                    return;
                }
                this.saveKit(parameters[1]);
                return;
            }
            case "load":
            case "set": {
                if (parameters.length != 2) {
                    CommandManager.sendMessage("\u00a7cUsage: .regear load <name>");
                    return;
                }
                this.setKit(parameters[1]);
                return;
            }
            case "delete":
            case "del": {
                if (parameters.length != 2) {
                    CommandManager.sendMessage("\u00a7cUsage: .regear delete <name>");
                    return;
                }
                this.deleteKit(parameters[1]);
                return;
            }
            case "list": {
                this.listKits();
                return;
            }
            case "current": {
                this.getCurrentKit();
                return;
            }
            case "clear": {
                this.clearCurrent();
                return;
            }
        }
        this.sendUsage();
    }

    @Override
    public String[] getAutocorrect(int count, List<String> separated) {
        if (count == 1) {
            return new String[]{"save", "load", "delete", "list", "current", "clear"};
        }
        if (count != 2 || separated.size() <= 1) {
            return null;
        }
        String action = separated.get(1).toLowerCase();
        if ("save".equals(action) || "create".equals(action)) {
            return new String[]{"<kit_name>"};
        }
        if (!"load".equals(action) && !"set".equals(action) && !"delete".equals(action) && !"del".equals(action)) {
            return null;
        }
        try {
            return RegearKitManager.listKitNames().toArray(new String[0]);
        }
        catch (Exception ignored) {
            return new String[]{"<kit_name>"};
        }
    }

    private void saveKit(String name) {
        if ("pointer".equalsIgnoreCase(name)) {
            CommandManager.sendMessage("\u00a7c'pointer' is reserved.");
            return;
        }
        if (mc.player == null) {
            CommandManager.sendMessage("\u00a7cNot in game.");
            return;
        }
        try {
            Map<String, String> kits = RegearKitManager.loadKits();
            if (kits.containsKey(name)) {
                CommandManager.sendMessage("\u00a7cKit '" + name + "' already exists.");
                return;
            }
            kits.put(name, RegearKitManager.serializeCurrentInventory());
            RegearKitManager.saveKits(kits);
            CommandManager.sendMessage("\u00a7aKit '" + name + "' saved.");
        }
        catch (Exception e) {
            CommandManager.sendMessage("\u00a7cError saving kit: " + e.getMessage());
        }
    }

    private void setKit(String name) {
        try {
            Map<String, String> kits = RegearKitManager.loadKits();
            if (!kits.containsKey(name) || "pointer".equalsIgnoreCase(name)) {
                CommandManager.sendMessage("\u00a7cKit '" + name + "' not found.");
                return;
            }
            kits.put("pointer", name);
            RegearKitManager.saveKits(kits);
            CommandManager.sendMessage("\u00a7aKit '" + name + "' loaded. Enable ChestStealer in Regear mode to use it.");
        }
        catch (Exception e) {
            CommandManager.sendMessage("\u00a7cError loading kit: " + e.getMessage());
        }
    }

    private void deleteKit(String name) {
        try {
            Map<String, String> kits = RegearKitManager.loadKits();
            if (!kits.containsKey(name) || "pointer".equalsIgnoreCase(name)) {
                CommandManager.sendMessage("\u00a7cKit '" + name + "' not found.");
                return;
            }
            kits.remove(name);
            if (name.equalsIgnoreCase(kits.getOrDefault("pointer", "none"))) {
                kits.put("pointer", "none");
            }
            RegearKitManager.saveKits(kits);
            CommandManager.sendMessage("\u00a7aKit '" + name + "' deleted.");
        }
        catch (Exception e) {
            CommandManager.sendMessage("\u00a7cError deleting kit: " + e.getMessage());
        }
    }

    private void listKits() {
        try {
            List<String> names = RegearKitManager.listKitNames();
            if (names.isEmpty()) {
                CommandManager.sendMessage("\u00a7cNo kits saved.");
                return;
            }
            CommandManager.sendMessage("\u00a76Saved kits:");
            for (String name : names) {
                CommandManager.sendMessage("\u00a7e- " + name);
            }
            this.getCurrentKit();
        }
        catch (Exception e) {
            CommandManager.sendMessage("\u00a7cError listing kits: " + e.getMessage());
        }
    }

    private void getCurrentKit() {
        try {
            CommandManager.sendMessage("\u00a77Current kit: \u00a7a" + RegearKitManager.getCurrentKitName());
        }
        catch (Exception e) {
            CommandManager.sendMessage("\u00a7cError reading current kit: " + e.getMessage());
        }
    }

    private void clearCurrent() {
        try {
            Map<String, String> kits = RegearKitManager.loadKits();
            kits.put("pointer", "none");
            RegearKitManager.saveKits(kits);
            CommandManager.sendMessage("\u00a7aCurrent kit cleared.");
        }
        catch (Exception e) {
            CommandManager.sendMessage("\u00a7cError clearing current kit: " + e.getMessage());
        }
    }
}
