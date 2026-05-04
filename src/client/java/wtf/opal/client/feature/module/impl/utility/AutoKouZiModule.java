package wtf.opal.client.feature.module.impl.utility;

import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.StringProperty;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.event.impl.game.PreGameTickEvent;
import wtf.opal.event.impl.game.server.ServerDisconnectEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.utility.misc.time.Stopwatch;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import static wtf.opal.client.Constants.mc;

public final class AutoKouZiModule extends Module {

    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final String RESOURCE_PATH = "/wtf/opal/client/feature/module/impl/utility/CiHui.txt";

    private final NumberProperty delay = new NumberProperty("Delay", "s", 3.0, 0.0, 20.0, 0.1);
    private final StringProperty message = new StringProperty("Message", "1");
    private final NumberProperty randomLength = new NumberProperty("Random Length", 0.0, 0.0, 20.0, 1.0);

    private final BooleanProperty whisperMode = new BooleanProperty("Whisper Mode", false);
    private final StringProperty targetPlayer = new StringProperty("Target Player", "").hideIf(() -> !whisperMode.getValue());
    private final StringProperty whisperCmd = new StringProperty("Whisper Cmd", "msg").hideIf(() -> !whisperMode.getValue());
    private final BooleanProperty randomWhisper = new BooleanProperty("Random Whisper", false).hideIf(() -> !whisperMode.getValue());
    private final BooleanProperty checkSelf = new BooleanProperty("Check Self", false).hideIf(() -> !whisperMode.getValue() || !randomWhisper.getValue());

    private final BooleanProperty commandMode = new BooleanProperty("Command Mode", false);
    private final BooleanProperty autoDisable = new BooleanProperty("Auto Disable", true);

    private final ArrayList<String> messages = new ArrayList<>();
    private final Random random = new Random();
    private final Stopwatch timer = new Stopwatch();

    public AutoKouZiModule() {
        super("AutoKouZi", "Automatically sends messages from a word list.", ModuleCategory.UTILITY);
        addProperties(
                delay,
                message,
                randomLength,
                whisperMode,
                targetPlayer,
                whisperCmd,
                randomWhisper,
                checkSelf,
                commandMode,
                autoDisable
        );
        loadMessages();
    }

    @Override
    protected void onEnable() {
        if (mc.player == null || mc.getNetworkHandler() == null) {
            sendTip("Error: not in game");
            setEnabled(false);
            return;
        }

        if (whisperMode.getValue() && !randomWhisper.getValue() && targetPlayer.getValue().trim().isEmpty()) {
            sendTip("Error: whisper mode needs a target player");
            setEnabled(false);
            return;
        }

        timer.reset();
        sendTip("Enabled");
    }

    @Override
    protected void onDisable() {
        sendTip("Disabled");
    }

    @Subscribe
    public void onPreGameTick(final PreGameTickEvent event) {
        if (!isEnabled() || mc.player == null || mc.getNetworkHandler() == null) {
            return;
        }

        final long delayMs = Math.max(0L, Math.round(delay.getValue() * 1000.0D));
        if (!timer.hasTimeElapsed(delayMs, true)) {
            return;
        }

        try {
            String content = getRandomMessage();

            final int extraLength = randomLength.getValue().intValue();
            if (extraLength > 0) {
                final String suffix = generateRandomString(extraLength);
                if (!suffix.isEmpty()) {
                    content = content + " " + suffix;
                }
            }

            if (whisperMode.getValue()) {
                final String target = getTargetPlayer();
                if (target == null || target.isEmpty()) {
                    sendTip("Error: cannot resolve target player");
                    return;
                }
                content = "/" + whisperCmd.getValue().trim() + " " + target + " " + content;
            }

            sendMessage(content);
        } catch (final Exception exception) {
            sendTip("Failed: " + exception.getMessage());
        }
    }

    @Subscribe
    public void onServerDisconnect(final ServerDisconnectEvent event) {
        if (autoDisable.getValue()) {
            setEnabled(false);
        }
    }

    private void loadMessages() {
        messages.clear();

        if (loadMessagesFromResource()) {
            return;
        }

        final Path fallback = Path.of(System.getProperty("user.home"), "Downloads", "CiHui.txt");
        if (Files.isRegularFile(fallback)) {
            try (BufferedReader reader = Files.newBufferedReader(fallback, StandardCharsets.UTF_8)) {
                readMessages(reader);
                return;
            } catch (final IOException ignored) {
            }
        }

        messages.add(message.getValue());
    }

    private boolean loadMessagesFromResource() {
        try (InputStream inputStream = AutoKouZiModule.class.getResourceAsStream(RESOURCE_PATH)) {
            if (inputStream == null) {
                return false;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                readMessages(reader);
                return !messages.isEmpty();
            }
        } catch (final IOException ignored) {
            return false;
        }
    }

    private void readMessages(final BufferedReader reader) throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            String value = line.trim();
            if (value.startsWith("\uFEFF")) {
                value = value.substring(1).trim();
            }
            if (!value.isEmpty() && !value.startsWith("#")) {
                messages.add(value);
            }
        }
    }

    private String getRandomMessage() {
        if (!messages.isEmpty()) {
            return messages.get(random.nextInt(messages.size()));
        }
        return message.getValue();
    }

    private String getTargetPlayer() {
        if (!randomWhisper.getValue()) {
            return targetPlayer.getValue().trim();
        }

        final Collection<PlayerListEntry> playerList = mc.getNetworkHandler().getPlayerList();
        final ArrayList<PlayerListEntry> candidates = new ArrayList<>(playerList);
        if (checkSelf.getValue() && mc.player != null) {
            candidates.removeIf(entry -> Objects.equals(entry.getProfile().getName(), mc.player.getGameProfile().getName()));
        }

        if (candidates.isEmpty()) {
            return null;
        }

        return candidates.get(random.nextInt(candidates.size())).getProfile().getName();
    }

    public void sendMessage(final String content) {
        final String trimmed = content.trim();
        if (trimmed.isEmpty()) {
            return;
        }

        if (commandMode.getValue() || trimmed.startsWith("/")) {
            final String command = trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
            mc.getNetworkHandler().sendChatCommand(command);
            return;
        }

        mc.getNetworkHandler().sendChatMessage(trimmed);
    }

    private String generateRandomString(final int length) {
        if (length <= 0) {
            return "";
        }

        final StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(CHARACTERS.charAt(random.nextInt(CHARACTERS.length())));
        }
        return builder.toString();
    }

    private void sendTip(final String text) {
        if (mc.player != null) {
            mc.player.sendMessage(Text.literal("[AutoKouZi] " + text), false);
        }
    }

    public void addMessage(final String msg) {
        if (!messages.contains(msg)) {
            messages.add(msg);
        }
    }

    public void clearMessages() {
        messages.clear();
    }

    public ArrayList<String> getMessages() {
        return new ArrayList<>(messages);
    }

}
