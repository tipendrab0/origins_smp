package com.server.origins.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;

/**
 * Utility for working with Adventure Component and MiniMessage strings.
 *
 * <p>MiniMessage allows human-readable formatting like:
 * {@code "<red>Error:</red> <gray>Something went wrong</gray>"}
 */
public final class TextUtil {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private TextUtil() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static @NotNull Component parse(@NotNull String miniMessage) {
        return MINI_MESSAGE.deserialize(miniMessage);
    }

    public static @NotNull String toLegacy(@NotNull Component component) {
        return LegacyComponentSerializer.legacySection().serialize(component);
    }

    public static @NotNull String toPlain(@NotNull Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}
