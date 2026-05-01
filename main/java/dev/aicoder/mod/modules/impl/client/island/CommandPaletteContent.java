package dev.aicoder.mod.modules.impl.client.island;

import dev.aicoder.Endorphins;
import dev.aicoder.Vitality;
import dev.aicoder.mod.commands.Command;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CommandPaletteContent implements IslandContent {
    private static final int MAX_SUGGESTIONS = 6;

    private final StringBuilder input = new StringBuilder();
    private final List<String> suggestions = new ArrayList<>();
    private int selectedIndex;
    private boolean open;
    private ErrorMessageContent errorContent;

    public void setErrorContent(ErrorMessageContent errorContent) {
        this.errorContent = errorContent;
    }

    public boolean onKeyPressed(int key) {
        if (key == GLFW.GLFW_KEY_PERIOD) {
            open = !open;
            if (!open) {
                reset();
            }
            return true;
        }
        if (!open) {
            return false;
        }
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE -> {
                open = false;
                reset();
                return true;
            }
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (!input.isEmpty()) {
                    input.deleteCharAt(input.length() - 1);
                    updateSuggestions();
                }
                return true;
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                execute();
                return true;
            }
            case GLFW.GLFW_KEY_UP -> {
                if (!suggestions.isEmpty()) {
                    selectedIndex = Math.max(0, selectedIndex - 1);
                }
                return true;
            }
            case GLFW.GLFW_KEY_DOWN -> {
                if (!suggestions.isEmpty()) {
                    selectedIndex = Math.min(suggestions.size() - 1, selectedIndex + 1);
                }
                return true;
            }
            case GLFW.GLFW_KEY_TAB -> {
                applySuggestion();
                return true;
            }
            case GLFW.GLFW_KEY_SPACE -> {
                input.append(' ');
                updateSuggestions();
                return true;
            }
            default -> {
                Character typed = mapKey(key);
                if (typed != null) {
                    input.append(typed);
                    updateSuggestions();
                    return true;
                }
                return true;
            }
        }
    }

    @Override
    public int getPriority() {
        return 200;
    }

    @Override
    public boolean shouldDisplay() {
        return open;
    }

    @Override
    public float getWidth() {
        float width = 360.0f;
        width = Math.max(width, IslandManager.textWidth("> " + input) + 32.0f);
        for (String suggestion : suggestions) {
            width = Math.max(width, IslandManager.textWidth(suggestion) + 32.0f);
        }
        return width;
    }

    @Override
    public float getHeight() {
        return 62.0f + Math.max(1, suggestions.size()) * 18.0f;
    }

    @Override
    public void render(float x, float y) {
        IslandManager.drawText("Command Palette", x + 14.0f, y + 12.0f, Color.WHITE, true);
        IslandManager.drawText("> " + input, x + 14.0f, y + 31.0f, new Color(225, 225, 225, 255), false);
        if (suggestions.isEmpty()) {
            IslandManager.drawText("Type a command", x + 14.0f, y + 48.0f, new Color(150, 150, 150, 255), false);
            return;
        }
        float rowY = y + 50.0f;
        for (int i = 0; i < suggestions.size(); i++) {
            Color color = i == selectedIndex ? IslandManager.getThemeColor() : new Color(180, 180, 180, 255);
            IslandManager.drawText(suggestions.get(i), x + 14.0f, rowY, color, false);
            rowY += 18.0f;
        }
    }

    private void applySuggestion() {
        if (suggestions.isEmpty() || selectedIndex < 0 || selectedIndex >= suggestions.size()) {
            return;
        }
        input.setLength(0);
        input.append(suggestions.get(selectedIndex)).append(' ');
        updateSuggestions();
    }

    private void execute() {
        String raw = input.toString().trim();
        if (raw.isEmpty()) {
            return;
        }
        String commandLine = raw.startsWith(Vitality.getPrefix()) ? raw : Vitality.getPrefix() + raw;
        String[] split = commandLine.split("\\s+");
        try {
            Endorphins.COMMAND.command(split);
            if (errorContent != null) {
                errorContent.pushCommandOutput("Executed " + split[0].substring(Vitality.getPrefix().length()), 1800L);
            }
        } catch (Exception exception) {
            if (errorContent != null) {
                errorContent.show("Command failed: " + exception.getMessage(), 2600L);
            }
        }
        open = false;
        reset();
    }

    private void reset() {
        input.setLength(0);
        suggestions.clear();
        selectedIndex = 0;
    }

    private void updateSuggestions() {
        suggestions.clear();
        selectedIndex = 0;
        String raw = input.toString().trim();
        if (raw.isEmpty() || Endorphins.COMMAND == null) {
            return;
        }
        String normalized = raw.startsWith(Vitality.getPrefix()) ? raw.substring(Vitality.getPrefix().length()) : raw;
        String[] parts = normalized.split("\\s+");
        Map<String, Command> commandMap = Endorphins.COMMAND.getCommands();
        if (parts.length <= 1 && !normalized.contains(" ")) {
            for (String name : commandMap.keySet()) {
                if (name.startsWith(parts[0].toLowerCase())) {
                    suggestions.add(name);
                    if (suggestions.size() >= MAX_SUGGESTIONS) {
                        break;
                    }
                }
            }
            return;
        }
        Command command = commandMap.get(parts[0].toLowerCase());
        if (command == null) {
            return;
        }
        List<String> args = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            args.add(parts[i]);
        }
        String[] auto = command.getAutocorrect(Math.max(0, args.size() - 1), args);
        if (auto == null) {
            return;
        }
        for (String suggestion : auto) {
            suggestions.add(parts[0] + " " + suggestion);
            if (suggestions.size() >= MAX_SUGGESTIONS) {
                break;
            }
        }
    }

    private Character mapKey(int key) {
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
            return (char) ('a' + (key - GLFW.GLFW_KEY_A));
        }
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
            return (char) ('0' + (key - GLFW.GLFW_KEY_0));
        }
        return switch (key) {
            case GLFW.GLFW_KEY_MINUS -> '-';
            case GLFW.GLFW_KEY_EQUAL -> '=';
            case GLFW.GLFW_KEY_SLASH -> '/';
            case GLFW.GLFW_KEY_COMMA -> ',';
            default -> null;
        };
    }
}
