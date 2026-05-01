package dev.aicoder.api.utils.player;

import dev.aicoder.core.Manager;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PotionItem;
import net.minecraft.item.SplashPotionItem;

public final class RegearKitManager {
    private static final String POINTER_KEY = "pointer";
    private static final String NONE = "none";
    private static final String EMPTY = "minecraft:air";
    private static final File KITS_FILE = Manager.getFile("kits.cfg");

    private RegearKitManager() {
    }

    public static Map<String, String> loadKits() throws IOException {
        HashMap<String, String> kits = new HashMap<String, String>();
        if (!KITS_FILE.exists()) {
            KITS_FILE.getParentFile().mkdirs();
            KITS_FILE.createNewFile();
            kits.put(POINTER_KEY, NONE);
            saveKits(kits);
            return kits;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(KITS_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || !line.contains(":")) continue;
                String[] parts = line.split(":", 2);
                if (parts.length != 2) continue;
                kits.put(parts[0].trim(), parts[1].trim());
            }
        }
        kits.putIfAbsent(POINTER_KEY, NONE);
        return kits;
    }

    public static void saveKits(Map<String, String> kits) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(KITS_FILE))) {
            writer.write("# Endorphins Regear Kits");
            writer.newLine();
            writer.newLine();
            for (Map.Entry<String, String> entry : kits.entrySet()) {
                writer.write(entry.getKey() + ": " + entry.getValue());
                writer.newLine();
            }
        }
    }

    public static String serializeCurrentInventory() {
        MinecraftClient mc = MinecraftClient.getInstance();
        StringBuilder data = new StringBuilder();
        for (int i = 0; i < 36; ++i) {
            ItemStack stack = mc.player.getInventory().main.get(i);
            data.append(RegearKitManager.serializeStack(stack));
            if (i < 35) {
                data.append(" ");
            }
        }
        return data.toString();
    }

    public static String serializeStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return EMPTY;
        }
        if (stack.getItem() instanceof PotionItem) {
            return stack.getItem() instanceof SplashPotionItem ? "item.minecraft.splash_potion" : "item.minecraft.potion";
        }
        return stack.getItem().getTranslationKey();
    }

    public static String getCurrentKitName() throws IOException {
        return RegearKitManager.loadKits().getOrDefault(POINTER_KEY, NONE);
    }

    public static String getCurrentKitData() throws IOException {
        Map<String, String> kits = RegearKitManager.loadKits();
        String current = kits.getOrDefault(POINTER_KEY, NONE);
        if (NONE.equals(current)) {
            return null;
        }
        return kits.get(current);
    }

    public static List<String> listKitNames() throws IOException {
        ArrayList<String> names = new ArrayList<String>();
        for (String key : RegearKitManager.loadKits().keySet()) {
            if (POINTER_KEY.equalsIgnoreCase(key)) continue;
            names.add(key);
        }
        return names;
    }
}
