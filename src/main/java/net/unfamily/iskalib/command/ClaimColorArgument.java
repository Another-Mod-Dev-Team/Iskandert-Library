package net.unfamily.iskalib.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.unfamily.iskalib.claim.ClaimColors;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Unquoted claim overlay color: hex ({@code #RRGGBB}) or a vanilla name ({@code dark_red}).
 */
public final class ClaimColorArgument implements ArgumentType<String> {
    private static final Collection<String> EXAMPLES = List.of("dark_red", "red", "#3A7BD5", "0xFF0000");

    public static final ArgumentTypeInfo<ClaimColorArgument, ?> INFO =
            SingletonArgumentInfo.contextFree(ClaimColorArgument::color);

    private ClaimColorArgument() {}

    public static ClaimColorArgument color() {
        return new ClaimColorArgument();
    }

    public static String getColor(CommandContext<?> context, String name) {
        return context.getArgument(name, String.class);
    }

    @Override
    public String parse(StringReader reader) throws CommandSyntaxException {
        int start = reader.getCursor();
        while (reader.canRead() && isAllowed(reader.peek())) {
            reader.skip();
        }
        String value = reader.getString().substring(start, reader.getCursor());
        if (value.isEmpty()) {
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherParseException()
                    .createWithContext(reader, "Expected a claim color");
        }
        return value;
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase();
        for (String suggestion : ClaimColors.suggestions()) {
            if (suggestion.toLowerCase().startsWith(remaining)) {
                builder.suggest(suggestion);
            }
        }
        return builder.buildFuture();
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }

    private static boolean isAllowed(char c) {
        return (c >= 'a' && c <= 'z')
                || (c >= 'A' && c <= 'Z')
                || (c >= '0' && c <= '9')
                || c == '_' || c == '-' || c == '#';
    }
}
