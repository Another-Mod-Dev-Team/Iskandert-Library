package net.unfamily.iskalib.text;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.List;

/**
 * Data-driven localized message: chat / action bar / title.
 * JSON object schema matches Iskandert's Utilities {@code MessageSpec}
 * ({@code target}, {@code distance}, {@code color}, {@code in}, {@code text}).
 *
 * <p>Since Library {@code 1.16.0.0.0}. TITLE is delivered as real title packets
 * (Utilities previously fell back to chat).
 */
public final class MessageSpec {
    public enum Channel {
        CHAT,
        ACTION_BAR,
        TITLE
    }

    public enum TextMode {
        /** Object form: always {@link Component#translatable(String)}. */
        TRANSLATABLE_KEY,
        /** Legacy string: dotted-no-spaces = lang key, else literal. */
        FLEXIBLE
    }

    private final String target;
    private final double distance;
    private final int rgb;
    private final boolean applyColor;
    private final Channel channel;
    private final String text;
    private final TextMode textMode;
    @Nullable
    private final Component component;

    public MessageSpec(
            String target,
            double distance,
            int rgb,
            boolean applyColor,
            Channel channel,
            String text,
            TextMode textMode,
            @Nullable Component component
    ) {
        this.target = target == null ? "@a" : target;
        this.distance = Math.max(0.0, distance);
        this.rgb = rgb & 0xFFFFFF;
        this.applyColor = applyColor;
        this.channel = channel == null ? Channel.CHAT : channel;
        this.text = text == null ? "" : text;
        this.textMode = textMode == null ? TextMode.TRANSLATABLE_KEY : textMode;
        this.component = component;
    }

    public String target() {
        return target;
    }

    public double distance() {
        return distance;
    }

    public int rgb() {
        return rgb;
    }

    public boolean applyColor() {
        return applyColor;
    }

    public Channel channel() {
        return channel;
    }

    public String text() {
        return text;
    }

    public TextMode textMode() {
        return textMode;
    }

    @Nullable
    public Component component() {
        return component;
    }

    /**
     * Object-form parse. Defaults match Utilities: {@code target=@a}, {@code in=chat},
     * {@code color=#FFFFFF}. Invalid hex → white + warn. Unknown {@code in} → chat + warn.
     */
    public static MessageSpec fromJson(JsonObject obj, Logger logger, String contextId) {
        String target = obj.has("target") ? obj.get("target").getAsString() : "@a";
        double distance = obj.has("distance") ? obj.get("distance").getAsDouble() : 0.0;
        String in = obj.has("in") ? obj.get("in").getAsString() : "chat";
        Channel channel = parseChannel(in, logger, contextId, Channel.CHAT);
        String color = obj.has("color") ? obj.get("color").getAsString() : "#FFFFFF";
        int rgb = parseRgb(color, logger, contextId);
        String text = obj.has("text") ? obj.get("text").getAsString() : "";
        return new MessageSpec(target, distance, rgb, true, channel, text, TextMode.TRANSLATABLE_KEY, null);
    }

    /**
     * Dual form used by Another Stages loaders: JSON string (legacy action-bar +
     * {@link #resolveText(String)}) or object (full {@link #fromJson}).
     *
     * @return {@code null} when the element is missing / blank string
     */
    @Nullable
    public static MessageSpec parseFlexible(@Nullable JsonElement element, Logger logger, String contextId) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        if (element.isJsonPrimitive()) {
            String raw = element.getAsString();
            if (raw == null || raw.isBlank()) {
                return null;
            }
            return fromLegacyString(raw);
        }
        if (element.isJsonObject()) {
            return fromJson(element.getAsJsonObject(), logger, contextId);
        }
        logger.warn("Unsupported message value in {} (expected string or object)", contextId);
        return null;
    }

    /** Legacy AS string: action bar, {@link #resolveText(String)}, no forced color. */
    public static MessageSpec fromLegacyString(String raw) {
        String trimmed = raw == null ? "" : raw.trim();
        return new MessageSpec("@s", 0.0, 0xFFFFFF, false, Channel.ACTION_BAR, trimmed, TextMode.FLEXIBLE, null);
    }

    public static MessageSpec fromComponent(Component component, Channel channel) {
        return new MessageSpec("@s", 0.0, 0xFFFFFF, false,
                channel == null ? Channel.ACTION_BAR : channel, "", TextMode.FLEXIBLE, component);
    }

    /**
     * String feedback: dotted with no spaces → lang key (translatable); otherwise literal.
     */
    public static Component resolveText(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return Component.empty();
        }
        String trimmed = raw.trim();
        if (trimmed.indexOf(' ') < 0 && trimmed.indexOf('.') >= 0) {
            return Component.translatable(trimmed);
        }
        return Component.literal(trimmed);
    }

    public static Channel parseChannel(@Nullable String raw, @Nullable Logger logger, String contextId, Channel fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String in = raw.trim().toLowerCase(java.util.Locale.ROOT);
        return switch (in) {
            case "action_bar", "actionbar" -> Channel.ACTION_BAR;
            case "title" -> Channel.TITLE;
            case "chat" -> Channel.CHAT;
            default -> {
                if (logger != null) {
                    logger.warn("Unknown message channel '{}' in {}, defaulting to {}", raw, contextId, fallback);
                }
                yield fallback;
            }
        };
    }

    public static int parseRgb(@Nullable String hex, @Nullable Logger logger, String contextId) {
        String s = hex == null ? "" : hex.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        if (s.length() != 6) {
            if (logger != null) {
                logger.warn("Invalid color '{}' in {}, defaulting to white", hex, contextId);
            }
            return 0xFFFFFF;
        }
        try {
            return Integer.parseInt(s, 16) & 0xFFFFFF;
        } catch (Exception e) {
            if (logger != null) {
                logger.warn("Invalid color '{}' in {}, defaulting to white", hex, contextId);
            }
            return 0xFFFFFF;
        }
    }

    public MutableComponent resolveComponent() {
        MutableComponent msg;
        if (component != null) {
            msg = component.copy();
        } else if (textMode == TextMode.FLEXIBLE) {
            msg = resolveText(text).copy();
        } else {
            msg = Component.translatable(text);
        }
        if (applyColor && (component == null || component.getStyle().getColor() == null)) {
            msg.setStyle(msg.getStyle().withColor(rgb).withItalic(false));
        }
        return msg;
    }

    /** Utilities-compatible send: selector + distance from {@code origin}. */
    public void send(CommandSourceStack source, Vec3 origin, Logger logger, String contextId) {
        if (isEmpty()) {
            logger.warn("MessageSpec has empty text in {}", contextId);
            return;
        }
        MutableComponent msg = resolveComponent();
        List<ServerPlayer> players = resolveTargets(source, origin, logger, contextId);
        if (players.isEmpty()) {
            return;
        }
        for (ServerPlayer p : players) {
            deliver(p, msg, channel);
        }
    }

    /**
     * Send to {@code subject} when {@code target} is omitted / {@code @s}; otherwise
     * resolve the selector from the subject's command source (distance from subject).
     */
    public void sendTo(@Nullable ServerPlayer subject) {
        if (subject == null || isEmpty()) {
            return;
        }
        MutableComponent msg = resolveComponent();
        String t = target == null ? "" : target.trim();
        if (t.isEmpty() || "@s".equals(t)) {
            deliver(subject, msg, channel);
            return;
        }
        CommandSourceStack source = subject.createCommandSourceStack();
        List<ServerPlayer> players = resolveTargets(source, subject.position(), null, "sendTo");
        if (players.isEmpty()) {
            deliver(subject, msg, channel);
            return;
        }
        for (ServerPlayer p : players) {
            deliver(p, msg, channel);
        }
    }

    public boolean isEmpty() {
        if (component != null) {
            return false;
        }
        return text == null || text.isBlank();
    }

    public static void deliver(ServerPlayer player, Component msg) {
        deliver(player, msg, Channel.CHAT);
    }

    public static void deliver(ServerPlayer player, Component msg, Channel channel) {
        if (player == null || msg == null) {
            return;
        }
        Channel ch = channel == null ? Channel.CHAT : channel;
        switch (ch) {
            case ACTION_BAR -> player.sendSystemMessage(msg, true);
            case TITLE -> {
                player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
                player.connection.send(new ClientboundSetTitleTextPacket(msg));
            }
            case CHAT -> player.sendSystemMessage(msg, false);
        }
    }

    private List<ServerPlayer> resolveTargets(
            CommandSourceStack source,
            Vec3 origin,
            @Nullable Logger logger,
            String contextId
    ) {
        try {
            EntitySelector selector = EntityArgument.players().parse(new com.mojang.brigadier.StringReader(target));
            List<ServerPlayer> players = selector.findPlayers(source);
            if (distance <= 0.0) {
                return players;
            }
            double maxSq = distance * distance;
            return players.stream()
                    .filter(p -> p.position().distanceToSqr(origin) <= maxSq)
                    .toList();
        } catch (Exception e) {
            if (logger != null) {
                logger.error("Failed resolving target '{}' in {}: {}", target, contextId, e.getMessage());
            }
            return List.of();
        }
    }
}
