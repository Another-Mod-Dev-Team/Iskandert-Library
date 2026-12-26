package net.unfamily.iskalib.command;

import com.google.gson.JsonObject;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Single-axis claim coordinate. Accepts an absolute int or {@code ~} / {@code ~N}.
 *
 * <p>Tab completion uses the client's looked-at block. Chunk and cubic spaces convert
 * that block to chunk / 16³ cube indices. If no block is targeted, completion suggests
 * {@code ~}. {@code ~} is relative to the command source (block, chunk, or cube).</p>
 */
public final class ClaimCoordArgument implements ArgumentType<ClaimCoordArgument.Coord> {
    public enum Space {
        BLOCK,
        CHUNK,
        CUBIC
    }

    public enum Axis {
        X,
        Y,
        Z
    }

    public record Coord(boolean relative, int value) {}

    public static final Info INFO = new Info();

    private static final DynamicCommandExceptionType ERROR_BAD =
            new DynamicCommandExceptionType(raw -> Component.translatable("commands.iska_lib.claim.bad_coord", raw));

    private final Space space;
    private final Axis axis;

    public ClaimCoordArgument(Space space, Axis axis) {
        this.space = space;
        this.axis = axis;
    }

    public static ClaimCoordArgument block(Axis axis) {
        return new ClaimCoordArgument(Space.BLOCK, axis);
    }

    public static ClaimCoordArgument chunk(Axis axis) {
        return new ClaimCoordArgument(Space.CHUNK, axis);
    }

    public static ClaimCoordArgument cubic(Axis axis) {
        return new ClaimCoordArgument(Space.CUBIC, axis);
    }

    public static int getBlock(CommandContext<CommandSourceStack> ctx, String name, Axis axis) {
        return resolve(ctx.getArgument(name, Coord.class), ctx.getSource(), Space.BLOCK, axis);
    }

    public static int getChunk(CommandContext<CommandSourceStack> ctx, String name, Axis axis) {
        return resolve(ctx.getArgument(name, Coord.class), ctx.getSource(), Space.CHUNK, axis);
    }

    public static int getCubic(CommandContext<CommandSourceStack> ctx, String name, Axis axis) {
        return resolve(ctx.getArgument(name, Coord.class), ctx.getSource(), Space.CUBIC, axis);
    }

    public Space space() {
        return space;
    }

    public Axis axis() {
        return axis;
    }

    @Override
    public Coord parse(StringReader reader) throws CommandSyntaxException {
        int start = reader.getCursor();
        boolean relative = false;
        if (reader.canRead() && reader.peek() == '~') {
            relative = true;
            reader.skip();
        }
        if (!relative && (!reader.canRead() || (reader.peek() != '-' && !Character.isDigit(reader.peek())))) {
            reader.setCursor(start);
            throw ERROR_BAD.createWithContext(reader, reader.getRemaining());
        }
        int value = 0;
        if (reader.canRead() && (reader.peek() == '-' || Character.isDigit(reader.peek()))) {
            value = reader.readInt();
        } else if (!relative) {
            reader.setCursor(start);
            throw ERROR_BAD.createWithContext(reader, reader.getRemaining());
        }
        return new Coord(relative, value);
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        if (!(context.getSource() instanceof SharedSuggestionProvider provider)) {
            return Suggestions.empty();
        }
        Collection<SharedSuggestionProvider.TextCoordinates> relevant = provider.getRelevantCoordinates();
        if (relevant.isEmpty()) {
            builder.suggest("~");
            return builder.buildFuture();
        }
        SharedSuggestionProvider.TextCoordinates coords = relevant.iterator().next();
        String raw = switch (axis) {
            case X -> coords.x;
            case Y -> coords.y;
            case Z -> coords.z;
        };
        if (raw == null || raw.isEmpty() || raw.charAt(0) == '~' || raw.charAt(0) == '^') {
            builder.suggest("~");
            return builder.buildFuture();
        }
        try {
            int block = Integer.parseInt(raw);
            int suggested = space == Space.BLOCK ? block : (block >> 4);
            builder.suggest(Integer.toString(suggested));
        } catch (NumberFormatException ignored) {
            builder.suggest("~");
        }
        return builder.buildFuture();
    }

    @Override
    public Collection<String> getExamples() {
        return List.of("0", "~", "~1", "~-2");
    }

    static int resolve(Coord coord, CommandSourceStack source, Space space, Axis axis) {
        if (!coord.relative()) {
            return coord.value();
        }
        int origin = sourceAxis(source, space, axis);
        return origin + coord.value();
    }

    private static int sourceAxis(CommandSourceStack source, Space space, Axis axis) {
        Vec3 pos = source.getPosition();
        int block = switch (axis) {
            case X -> Mth.floor(pos.x);
            case Y -> Mth.floor(pos.y);
            case Z -> Mth.floor(pos.z);
        };
        return space == Space.BLOCK ? block : (block >> 4);
    }

    public static final class Info implements ArgumentTypeInfo<ClaimCoordArgument, Info.Template> {
        @Override
        public void serializeToNetwork(Template template, FriendlyByteBuf buffer) {
            buffer.writeEnum(template.space);
            buffer.writeEnum(template.axis);
        }

        @Override
        public Template deserializeFromNetwork(FriendlyByteBuf buffer) {
            return new Template(buffer.readEnum(Space.class), buffer.readEnum(Axis.class));
        }

        @Override
        public void serializeToJson(Template template, JsonObject json) {
            json.addProperty("space", template.space.name());
            json.addProperty("axis", template.axis.name());
        }

        @Override
        public Template unpack(ClaimCoordArgument argument) {
            return new Template(argument.space, argument.axis);
        }

        public record Template(Space space, Axis axis) implements ArgumentTypeInfo.Template<ClaimCoordArgument> {
            @Override
            public ClaimCoordArgument instantiate(CommandBuildContext context) {
                return new ClaimCoordArgument(space, axis);
            }

            @Override
            public ArgumentTypeInfo<ClaimCoordArgument, ?> type() {
                return INFO;
            }
        }
    }
}
