package net.unfamily.iskalib.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.unfamily.iskalib.rift.RiftDebugPose;
import net.unfamily.iskalib.rift.RiftDebugStore;

/**
 * Debug spawn/clear for the client rift test renderer. Not a progression command.
 */
public final class RiftDebugCommand {
    private RiftDebugCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("iska_lib_rift")
                .requires(source -> source.permissions().hasPermission(
                        new Permission.HasCommandLevel(PermissionLevel.byId(2))))
                .then(Commands.literal("spawn")
                        .executes(ctx -> spawn(ctx, 0))
                        .then(Commands.argument("corruption", IntegerArgumentType.integer(0, 100))
                                .executes(ctx -> spawn(ctx, IntegerArgumentType.getInteger(ctx, "corruption")))))
                .then(Commands.literal("corrupt")
                        .then(Commands.argument("corruption", IntegerArgumentType.integer(0, 100))
                                .executes(RiftDebugCommand::corrupt)))
                .then(Commands.literal("clear").executes(RiftDebugCommand::clear)));
    }

    private static int spawn(CommandContext<CommandSourceStack> context, int corruptionPercent) {
        CommandSourceStack source = context.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("commands.iska_lib.rift.player_only"));
            return 0;
        }
        RiftDebugPose pose = RiftDebugStore.spawnInFrontOf(player, corruptionPercent / 100.0f);
        source.sendSuccess(
                () -> Component.translatable(
                        "commands.iska_lib.rift.spawned",
                        String.format("%.1f", pose.x()),
                        String.format("%.1f", pose.y()),
                        String.format("%.1f", pose.z()),
                        corruptionPercent),
                true);
        return 1;
    }

    private static int corrupt(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        int corruptionPercent = IntegerArgumentType.getInteger(context, "corruption");
        int updated = RiftDebugStore.setCorruption(source.getServer(), corruptionPercent / 100.0f);
        source.sendSuccess(
                () -> Component.translatable("commands.iska_lib.rift.corrupted", updated, corruptionPercent),
                true);
        return updated;
    }

    private static int clear(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        int removed = RiftDebugStore.clear(source.getServer());
        source.sendSuccess(() -> Component.translatable("commands.iska_lib.rift.cleared", removed), true);
        return removed;
    }
}
