package net.unfamily.iskalib.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.unfamily.iskalib.claim.ClaimStageRuleHooks;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Unquoted claim lock-rule id. Allows {@code :} and {@code /} so pack ids such as {@code pack:mine_gate} work.
 */
public final class ClaimRuleIdArgument implements ArgumentType<String> {
    private static final Collection<String> EXAMPLES = List.of("pack:mine_gate", "mine_gate");

    public static final ArgumentTypeInfo<ClaimRuleIdArgument, ?> INFO =
            SingletonArgumentInfo.contextFree(ClaimRuleIdArgument::ruleId);

    private ClaimRuleIdArgument() {}

    public static ClaimRuleIdArgument ruleId() {
        return new ClaimRuleIdArgument();
    }

    public static String getRuleId(CommandContext<?> context, String name) {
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
                    .createWithContext(reader, "Expected a claim rule id");
        }
        return value;
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase();
        for (String id : ClaimStageRuleHooks.knownRuleIds()) {
            if (id != null && id.toLowerCase().startsWith(remaining)) {
                builder.suggest(id);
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
                || c == '_' || c == '-' || c == '.' || c == ':' || c == '/';
    }
}
