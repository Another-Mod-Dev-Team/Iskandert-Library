package net.unfamily.iskalib.kubejs;

import net.unfamily.iskalib.text.MessageBuilder;

/** KubeJS binding {@code IskaLib}. */
public enum IskaLibBinding {
    INSTANCE;

    public MessageBuilder message() {
        return new MessageBuilder();
    }
}
