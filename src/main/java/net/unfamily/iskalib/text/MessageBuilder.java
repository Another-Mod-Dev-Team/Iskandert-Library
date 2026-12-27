package net.unfamily.iskalib.text;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Fluent builder for {@link MessageSpec}. KubeJS: {@code IskaLib.message()…}.
 * Color on a natively styled {@link Component} always wins over {@link #color(String)}.
 */
public final class MessageBuilder {
    @Nullable
    private Component component;
    private String text = "";
    @Nullable
    private Integer rgb;
    private MessageSpec.Channel channel = MessageSpec.Channel.CHAT;
    @Nullable
    private String target;
    private double distance;

    public MessageBuilder text(@Nullable Component component) {
        this.component = component;
        this.text = "";
        return this;
    }

    public MessageBuilder text(@Nullable String text) {
        this.component = null;
        this.text = text == null ? "" : text;
        return this;
    }

    /** Hex {@code #RRGGBB}. Applied only when the text is a plain string or an uncolored Component. */
    public MessageBuilder color(@Nullable String hex) {
        if (hex == null || hex.isBlank()) {
            this.rgb = null;
            return this;
        }
        this.rgb = MessageSpec.parseRgb(hex, null, "IskaLib.message().color");
        return this;
    }

    /** {@code chat} (default), {@code action_bar} / {@code actionbar}, or {@code title}. */
    public MessageBuilder display(@Nullable String channel) {
        this.channel = MessageSpec.parseChannel(channel, null, "IskaLib.message().display", MessageSpec.Channel.CHAT);
        return this;
    }

    /** Player selector. Omit = the subject passed to {@link #send(Object)} / the rule subject. */
    public MessageBuilder target(@Nullable String selector) {
        this.target = selector;
        return this;
    }

    public MessageBuilder distance(double distance) {
        this.distance = Math.max(0.0, distance);
        return this;
    }

    public MessageSpec toSpec() {
        boolean apply = rgb != null;
        int color = rgb == null ? 0xFFFFFF : rgb;
        String tgt = (target == null || target.isBlank()) ? "@s" : target.trim();
        if (component != null) {
            return new MessageSpec(tgt, distance, color, apply, channel, "", MessageSpec.TextMode.FLEXIBLE, component);
        }
        MessageSpec.TextMode mode = MessageSpec.TextMode.FLEXIBLE;
        return new MessageSpec(tgt, distance, color, apply, channel, text, mode, null);
    }

    /** Tooltip / name presentation: text + color only (channel and target ignored). */
    public Component toTooltipComponent() {
        MessageSpec spec = toSpec();
        return spec.resolveComponent();
    }

    public void send(@Nullable Object player) {
        ServerPlayer sp = unwrap(player);
        if (sp == null) {
            return;
        }
        toSpec().sendTo(sp);
    }

    @Nullable
    private static ServerPlayer unwrap(@Nullable Object player) {
        if (player instanceof ServerPlayer sp) {
            return sp;
        }
        if (player instanceof Player p && p instanceof ServerPlayer sp) {
            return sp;
        }
        return null;
    }
}
