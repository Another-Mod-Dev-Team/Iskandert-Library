package net.unfamily.iskalib.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.unfamily.iskalib.claim.AdminClaim;
import net.unfamily.iskalib.claim.AdminClaimApi;
import net.unfamily.iskalib.claim.AdminClaimChunkloads;
import net.unfamily.iskalib.claim.AdminClaimSavedData;
import net.unfamily.iskalib.claim.AdminClaimShape;
import net.unfamily.iskalib.claim.ClaimColors;
import net.unfamily.iskalib.claim.ClaimMapVisibility;
import net.unfamily.iskalib.claim.ClaimShowHidden;
import net.unfamily.iskalib.claim.ClaimStageRuleHooks;
import net.unfamily.iskalib.claim.CubicClaimSupport;
import net.minecraft.server.level.ServerPlayer;
import net.unfamily.iskalib.command.ClaimCoordArgument.Axis;

import java.util.List;

/**
 * Admin-only internal claims. Players cannot create claims.
 */
public final class ClaimCommand {
    private static final SuggestionProvider<CommandSourceStack> CLAIM_IDS = (ctx, builder) -> {
        MinecraftServer server = ctx.getSource().getServer();
        if (server != null) {
            for (AdminClaim claim : AdminClaimSavedData.get(server).all()) {
                builder.suggest(claim.id());
            }
        }
        return builder.buildFuture();
    };

    private static final SuggestionProvider<CommandSourceStack> FLAG_NAMES = (ctx, builder) -> {
        builder.suggest("protectVanillaExplosions");
        builder.suggest("protectLibraryExplosions");
        builder.suggest("chunkloaded");
        builder.suggest("chunkloadable");
        return builder.buildFuture();
    };

    private ClaimCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("iska_lib_claim")
                        .requires(source -> source.permissions().hasPermission(
                                new Permission.HasCommandLevel(PermissionLevel.byId(2))))
                        .then(createSubtree())
                        .then(Commands.literal("remove")
                                .then(claimIdArgument().executes(ClaimCommand::remove)))
                        .then(Commands.literal("list").executes(ClaimCommand::list))
                        .then(Commands.literal("info")
                                .then(claimIdArgument().executes(ClaimCommand::info)))
                        .then(Commands.literal("get").executes(ClaimCommand::get))
                        .then(Commands.literal("show")
                                .executes(ClaimCommand::showToggle)
                                .then(Commands.argument("value", BoolArgumentType.bool())
                                        .executes(ClaimCommand::showSet)))
                        .then(Commands.literal("flag")
                                .then(claimIdArgument()
                                        .then(Commands.argument("flag", StringArgumentType.word())
                                                .suggests(FLAG_NAMES)
                                                .then(Commands.argument("value", BoolArgumentType.bool())
                                                        .executes(ClaimCommand::flag)))))
                        .then(Commands.literal("rule")
                                .then(claimIdArgument()
                                        .then(Commands.literal("clear").executes(ClaimCommand::clearRule))
                                        .then(Commands.argument("ruleId", ClaimRuleIdArgument.ruleId())
                                                .executes(ClaimCommand::bindRule))))
                        .then(modifySubtree()));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> claimIdArgument() {
        return Commands.argument("id", StringArgumentType.word()).suggests(CLAIM_IDS);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> modifySubtree() {
        return Commands.literal("modify")
                .then(claimIdArgument()
                        .then(Commands.literal("color")
                                .then(Commands.argument("color", ClaimColorArgument.color())
                                        .executes(ClaimCommand::modifyColor)))
                        .then(Commands.literal("rule")
                                .then(Commands.literal("clear").executes(ClaimCommand::clearRule))
                                .then(Commands.argument("ruleId", ClaimRuleIdArgument.ruleId())
                                        .executes(ClaimCommand::bindRule)))
                        .then(Commands.argument("flag", StringArgumentType.word())
                                .suggests(FLAG_NAMES)
                                .then(Commands.argument("value", BoolArgumentType.bool())
                                        .executes(ClaimCommand::flag))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> createSubtree() {
        return Commands.literal("create")
                .then(Commands.argument("id", StringArgumentType.word())
                        .then(chunkShape(false))
                        .then(boxShape(false))
                        .then(cubicShape(false))
                        .then(Commands.literal("rule")
                                .then(Commands.argument("ruleId", ClaimRuleIdArgument.ruleId())
                                        .then(chunkShape(true))
                                        .then(boxShape(true))
                                        .then(cubicShape(true)))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> chunkShape(boolean withRule) {
        return Commands.literal("chunk")
                .then(Commands.argument("x1", ClaimCoordArgument.chunk(Axis.X))
                        .then(Commands.argument("z1", ClaimCoordArgument.chunk(Axis.Z))
                                .then(Commands.argument("x2", ClaimCoordArgument.chunk(Axis.X))
                                        .then(withOptionalColor(
                                                Commands.argument("z2", ClaimCoordArgument.chunk(Axis.Z))
                                                        .executes(withRule
                                                                ? ClaimCommand::createChunkRuled
                                                                : ClaimCommand::createChunk),
                                                withRule
                                                        ? ClaimCommand::createChunkRuled
                                                        : ClaimCommand::createChunk)))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> boxShape(boolean withRule) {
        return Commands.literal("box")
                .then(Commands.argument("x1", ClaimCoordArgument.block(Axis.X))
                        .then(Commands.argument("y1", ClaimCoordArgument.block(Axis.Y))
                                .then(Commands.argument("z1", ClaimCoordArgument.block(Axis.Z))
                                        .then(Commands.argument("x2", ClaimCoordArgument.block(Axis.X))
                                                .then(Commands.argument("y2", ClaimCoordArgument.block(Axis.Y))
                                                        .then(withOptionalColor(
                                                                Commands.argument("z2", ClaimCoordArgument.block(Axis.Z))
                                                                        .executes(withRule
                                                                                ? ClaimCommand::createBoxRuled
                                                                                : ClaimCommand::createBox),
                                                                withRule
                                                                        ? ClaimCommand::createBoxRuled
                                                                        : ClaimCommand::createBox)))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> cubicShape(boolean withRule) {
        return Commands.literal("cubic")
                .then(Commands.argument("x1", ClaimCoordArgument.cubic(Axis.X))
                        .then(Commands.argument("y1", ClaimCoordArgument.cubic(Axis.Y))
                                .then(Commands.argument("z1", ClaimCoordArgument.cubic(Axis.Z))
                                        .then(Commands.argument("x2", ClaimCoordArgument.cubic(Axis.X))
                                                .then(Commands.argument("y2", ClaimCoordArgument.cubic(Axis.Y))
                                                        .then(withOptionalColor(
                                                                Commands.argument("z2", ClaimCoordArgument.cubic(Axis.Z))
                                                                        .executes(withRule
                                                                                ? ClaimCommand::createCubicRuled
                                                                                : ClaimCommand::createCubic),
                                                                withRule
                                                                        ? ClaimCommand::createCubicRuled
                                                                        : ClaimCommand::createCubic)))))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ClaimCoordArgument.Coord> withOptionalColor(
            RequiredArgumentBuilder<CommandSourceStack, ClaimCoordArgument.Coord> lastCoord,
            com.mojang.brigadier.Command<CommandSourceStack> execute) {
        return lastCoord.then(Commands.literal("color")
                .then(Commands.argument("color", ClaimColorArgument.color()).executes(execute)));
    }

    private static int createChunk(CommandContext<CommandSourceStack> context) {
        return create(context, AdminClaimShape.CHUNK, "",
                ClaimCoordArgument.getChunk(context, "x1", Axis.X), 0,
                ClaimCoordArgument.getChunk(context, "z1", Axis.Z),
                ClaimCoordArgument.getChunk(context, "x2", Axis.X), 0,
                ClaimCoordArgument.getChunk(context, "z2", Axis.Z));
    }

    private static int createChunkRuled(CommandContext<CommandSourceStack> context) {
        return create(context, AdminClaimShape.CHUNK, ClaimRuleIdArgument.getRuleId(context, "ruleId"),
                ClaimCoordArgument.getChunk(context, "x1", Axis.X), 0,
                ClaimCoordArgument.getChunk(context, "z1", Axis.Z),
                ClaimCoordArgument.getChunk(context, "x2", Axis.X), 0,
                ClaimCoordArgument.getChunk(context, "z2", Axis.Z));
    }

    private static int createBox(CommandContext<CommandSourceStack> context) {
        return create(context, AdminClaimShape.BOX, "",
                ClaimCoordArgument.getBlock(context, "x1", Axis.X),
                ClaimCoordArgument.getBlock(context, "y1", Axis.Y),
                ClaimCoordArgument.getBlock(context, "z1", Axis.Z),
                ClaimCoordArgument.getBlock(context, "x2", Axis.X),
                ClaimCoordArgument.getBlock(context, "y2", Axis.Y),
                ClaimCoordArgument.getBlock(context, "z2", Axis.Z));
    }

    private static int createBoxRuled(CommandContext<CommandSourceStack> context) {
        return create(context, AdminClaimShape.BOX, ClaimRuleIdArgument.getRuleId(context, "ruleId"),
                ClaimCoordArgument.getBlock(context, "x1", Axis.X),
                ClaimCoordArgument.getBlock(context, "y1", Axis.Y),
                ClaimCoordArgument.getBlock(context, "z1", Axis.Z),
                ClaimCoordArgument.getBlock(context, "x2", Axis.X),
                ClaimCoordArgument.getBlock(context, "y2", Axis.Y),
                ClaimCoordArgument.getBlock(context, "z2", Axis.Z));
    }

    private static int createCubic(CommandContext<CommandSourceStack> context) {
        if (!CubicClaimSupport.isAvailable()) {
            context.getSource().sendFailure(Component.translatable("commands.iska_lib.claim.cubic_unavailable"));
            return 0;
        }
        return create(context, AdminClaimShape.CUBIC, "",
                ClaimCoordArgument.getCubic(context, "x1", Axis.X),
                ClaimCoordArgument.getCubic(context, "y1", Axis.Y),
                ClaimCoordArgument.getCubic(context, "z1", Axis.Z),
                ClaimCoordArgument.getCubic(context, "x2", Axis.X),
                ClaimCoordArgument.getCubic(context, "y2", Axis.Y),
                ClaimCoordArgument.getCubic(context, "z2", Axis.Z));
    }

    private static int createCubicRuled(CommandContext<CommandSourceStack> context) {
        if (!CubicClaimSupport.isAvailable()) {
            context.getSource().sendFailure(Component.translatable("commands.iska_lib.claim.cubic_unavailable"));
            return 0;
        }
        return create(context, AdminClaimShape.CUBIC, ClaimRuleIdArgument.getRuleId(context, "ruleId"),
                ClaimCoordArgument.getCubic(context, "x1", Axis.X),
                ClaimCoordArgument.getCubic(context, "y1", Axis.Y),
                ClaimCoordArgument.getCubic(context, "z1", Axis.Z),
                ClaimCoordArgument.getCubic(context, "x2", Axis.X),
                ClaimCoordArgument.getCubic(context, "y2", Axis.Y),
                ClaimCoordArgument.getCubic(context, "z2", Axis.Z));
    }

    private static int create(
            CommandContext<CommandSourceStack> context,
            AdminClaimShape shape,
            String stageRule,
            int x1, int y1, int z1, int x2, int y2, int z2) {
        CommandSourceStack source = context.getSource();
        String id = StringArgumentType.getString(context, "id");
        MinecraftServer server = source.getServer();
        AdminClaimSavedData data = AdminClaimSavedData.get(server);
        if (data.get(id) != null) {
            source.sendFailure(Component.translatable("commands.iska_lib.claim.exists", id));
            return 0;
        }
        if (stageRule != null && !stageRule.isBlank()) {
            int check = validateRule(source, stageRule);
            if (check == 0) {
                return 0;
            }
        }
        ColorArg color = optionalColor(context, source);
        if (color.bad()) {
            return 0;
        }
        Identifier dim = source.getLevel().dimension().identifier();
        AdminClaim claim = new AdminClaim(
                id, dim, shape, x1, y1, z1, x2, y2, z2, true, true, false, true);
        if (stageRule != null && !stageRule.isBlank()) {
            claim.setStageRule(stageRule);
        }
        if (color.present()) {
            claim.setColor(color.argb());
        }
        data.put(claim);
        AdminClaimChunkloads.refresh(server);
        net.unfamily.iskalib.network.IskaLibNetworking.syncAll(server);
        source.sendSuccess(() -> Component.translatable("commands.iska_lib.claim.created", id, shape.name().toLowerCase()), true);
        return 1;
    }

    private record ColorArg(boolean present, boolean bad, int argb) {
        static ColorArg absent() {
            return new ColorArg(false, false, 0);
        }

        static ColorArg fail() {
            return new ColorArg(true, true, 0);
        }

        static ColorArg of(int argb) {
            return new ColorArg(true, false, argb);
        }
    }

    private static ColorArg optionalColor(CommandContext<CommandSourceStack> context, CommandSourceStack source) {
        try {
            String raw = ClaimColorArgument.getColor(context, "color");
            try {
                return ColorArg.of(ClaimColors.parse(raw));
            } catch (IllegalArgumentException ignored) {
                source.sendFailure(Component.translatable("commands.iska_lib.claim.bad_color", raw));
                return ColorArg.fail();
            }
        } catch (IllegalArgumentException ignored) {
            return ColorArg.absent();
        }
    }

    private static int remove(CommandContext<CommandSourceStack> context) {
        String id = StringArgumentType.getString(context, "id");
        MinecraftServer server = context.getSource().getServer();
        if (!AdminClaimSavedData.get(server).remove(id)) {
            context.getSource().sendFailure(Component.translatable("commands.iska_lib.claim.missing", id));
            return 0;
        }
        AdminClaimChunkloads.refresh(server);
        net.unfamily.iskalib.network.IskaLibNetworking.syncAll(server);
        context.getSource().sendSuccess(() -> Component.translatable("commands.iska_lib.claim.removed", id), true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        var claims = AdminClaimApi.all(context.getSource().getServer());
        if (claims.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.iska_lib.claim.list.empty"), false);
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.translatable("commands.iska_lib.claim.list.header", claims.size()), false);
        for (AdminClaim claim : claims) {
            context.getSource().sendSuccess(() -> Component.literal(format(claim)), false);
        }
        return claims.size();
    }

    private static int info(CommandContext<CommandSourceStack> context) {
        String id = StringArgumentType.getString(context, "id");
        AdminClaim claim = AdminClaimSavedData.get(context.getSource().getServer()).get(id);
        if (claim == null) {
            context.getSource().sendFailure(Component.translatable("commands.iska_lib.claim.missing", id));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.literal(format(claim)), false);
        return 1;
    }

    private static int get(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Vec3 pos = source.getPosition();
        BlockPos block = new BlockPos(Mth.floor(pos.x), Mth.floor(pos.y), Mth.floor(pos.z));
        Identifier dim = source.getLevel().dimension().identifier();
        List<AdminClaim> matches = AdminClaimSavedData.get(source.getServer()).matching(dim, block);
        if (matches.isEmpty()) {
            source.sendFailure(Component.translatable("commands.iska_lib.claim.get.empty"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.iska_lib.claim.get.header", matches.size()), false);
        for (AdminClaim claim : matches) {
            source.sendSuccess(() -> Component.literal(claim.id()), false);
        }
        return matches.size();
    }

    private static int flag(CommandContext<CommandSourceStack> context) {
        String id = StringArgumentType.getString(context, "id");
        String flag = StringArgumentType.getString(context, "flag");
        boolean value = BoolArgumentType.getBool(context, "value");
        MinecraftServer server = context.getSource().getServer();
        AdminClaim claim = AdminClaimSavedData.get(server).get(id);
        if (claim == null) {
            context.getSource().sendFailure(Component.translatable("commands.iska_lib.claim.missing", id));
            return 0;
        }
        switch (flag) {
            case "protectVanillaExplosions" -> claim.setProtectVanillaExplosions(value);
            case "protectLibraryExplosions" -> claim.setProtectLibraryExplosions(value);
            case "chunkloaded" -> claim.setChunkloaded(value);
            case "chunkloadable" -> claim.setChunkloadable(value);
            default -> {
                context.getSource().sendFailure(Component.translatable("commands.iska_lib.claim.bad_flag", flag));
                return 0;
            }
        }
        AdminClaimSavedData.get(server).put(claim);
        AdminClaimChunkloads.refresh(server);
        net.unfamily.iskalib.network.IskaLibNetworking.syncAll(server);
        context.getSource().sendSuccess(
                () -> Component.translatable("commands.iska_lib.claim.flag_set", id, flag, value), true);
        return 1;
    }

    private static int modifyColor(CommandContext<CommandSourceStack> context) {
        String id = StringArgumentType.getString(context, "id");
        CommandSourceStack source = context.getSource();
        ColorArg color = optionalColor(context, source);
        if (!color.present() || color.bad()) {
            if (!color.present()) {
                source.sendFailure(Component.translatable("commands.iska_lib.claim.bad_color", ""));
            }
            return 0;
        }
        MinecraftServer server = source.getServer();
        AdminClaim claim = AdminClaimSavedData.get(server).get(id);
        if (claim == null) {
            source.sendFailure(Component.translatable("commands.iska_lib.claim.missing", id));
            return 0;
        }
        claim.setColor(color.argb());
        AdminClaimSavedData.get(server).put(claim);
        net.unfamily.iskalib.network.IskaLibNetworking.syncAll(server);
        String hex = ClaimColors.formatHex(color.argb());
        source.sendSuccess(() -> Component.translatable("commands.iska_lib.claim.color_set", id, hex), true);
        return 1;
    }

    private static int bindRule(CommandContext<CommandSourceStack> context) {
        String id = StringArgumentType.getString(context, "id");
        String ruleId = ClaimRuleIdArgument.getRuleId(context, "ruleId");
        CommandSourceStack source = context.getSource();
        if (validateRule(source, ruleId) == 0) {
            return 0;
        }
        MinecraftServer server = source.getServer();
        AdminClaim claim = AdminClaimSavedData.get(server).get(id);
        if (claim == null) {
            source.sendFailure(Component.translatable("commands.iska_lib.claim.missing", id));
            return 0;
        }
        claim.setStageRule(ruleId);
        AdminClaimSavedData.get(server).put(claim);
        net.unfamily.iskalib.network.IskaLibNetworking.syncAll(server);
        source.sendSuccess(() -> Component.translatable("commands.iska_lib.claim.rule_set", id, ruleId), true);
        return 1;
    }

    private static int clearRule(CommandContext<CommandSourceStack> context) {
        String id = StringArgumentType.getString(context, "id");
        CommandSourceStack source = context.getSource();
        if (!ClaimStageRuleHooks.available()) {
            source.sendFailure(Component.translatable("commands.iska_lib.claim.rule_needs_as"));
            return 0;
        }
        MinecraftServer server = source.getServer();
        AdminClaim claim = AdminClaimSavedData.get(server).get(id);
        if (claim == null) {
            source.sendFailure(Component.translatable("commands.iska_lib.claim.missing", id));
            return 0;
        }
        claim.setStageRule("");
        AdminClaimSavedData.get(server).put(claim);
        net.unfamily.iskalib.network.IskaLibNetworking.syncAll(server);
        source.sendSuccess(() -> Component.translatable("commands.iska_lib.claim.rule_cleared", id), true);
        return 1;
    }

    private static int showToggle(CommandContext<CommandSourceStack> context) {
        return show(context, null);
    }

    private static int showSet(CommandContext<CommandSourceStack> context) {
        return show(context, BoolArgumentType.getBool(context, "value"));
    }

    private static int show(CommandContext<CommandSourceStack> context, Boolean value) {
        CommandSourceStack source = context.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("commands.iska_lib.claim.show.need_player"));
            return 0;
        }
        boolean next = value != null ? value : !ClaimShowHidden.isEnabled(player);
        ClaimShowHidden.setEnabled(player, next);
        net.unfamily.iskalib.network.IskaLibNetworking.syncTo(player);
        source.sendSuccess(
                () -> Component.translatable(
                        next ? "commands.iska_lib.claim.show.on" : "commands.iska_lib.claim.show.off"),
                false);
        return 1;
    }

    private static int validateRule(CommandSourceStack source, String ruleId) {
        if (!ClaimStageRuleHooks.available()) {
            source.sendFailure(Component.translatable("commands.iska_lib.claim.rule_needs_as"));
            return 0;
        }
        if (!ClaimStageRuleHooks.isKnownRule(ruleId)) {
            source.sendFailure(Component.translatable("commands.iska_lib.claim.rule_unknown", ruleId));
            return 0;
        }
        return 1;
    }

    private static String format(AdminClaim claim) {
        String rule = claim.stageRule();
        return claim.id()
                + " "
                + claim.shape().name().toLowerCase()
                + " "
                + claim.dimension()
                + " ["
                + claim.minX()
                + ","
                + claim.minY()
                + ","
                + claim.minZ()
                + "]-["
                + claim.maxX()
                + ","
                + claim.maxY()
                + ","
                + claim.maxZ()
                + "] vanillaExp="
                + claim.protectVanillaExplosions()
                + " libExp="
                + claim.protectLibraryExplosions()
                + " chunkloaded="
                + claim.chunkloaded()
                + " chunkloadable="
                + claim.chunkloadable()
                + " stageRule="
                + (rule == null || rule.isBlank() ? "-" : rule)
                + " color="
                + ClaimColors.formatHex(claim.color())
                + " mapVisible="
                + !ClaimMapVisibility.hiddenFromMaps(claim);
    }
}
