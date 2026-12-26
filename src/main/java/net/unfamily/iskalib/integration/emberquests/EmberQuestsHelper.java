package net.unfamily.iskalib.integration.emberquests;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.unfamily.iskalib.shop.ShopCurrencyHooks;
import net.unfamily.iskalib.stage.StageRegistry;
import net.unfamily.iskalib.team.ShopTeamManager;

final class EmberQuestsHelper {
    private EmberQuestsHelper() {}

    static String normalizeScope(String value) {
        return "world".equals(value) || "team".equals(value) ? value : "player";
    }

    static String normalizeMode(String value) {
        return "remove".equals(value) ? "remove" : "add";
    }

    static boolean hasStage(ServerPlayer player, String stage, String scope) {
        if (player == null || stage == null || stage.isBlank() || player.level().getServer() == null) {
            return false;
        }
        StageRegistry registry = StageRegistry.getInstance(player.level().getServer());
        return switch (normalizeScope(scope)) {
            case "world" -> registry.hasWorldStage(stage);
            case "team" -> registry.hasPlayerTeamStage(player, stage);
            default -> registry.hasPlayerStage(player, stage);
        };
    }

    static void setStage(ServerPlayer player, String stage, String scope, boolean value) {
        if (player == null || stage == null || stage.isBlank() || player.level().getServer() == null) {
            return;
        }
        StageRegistry registry = StageRegistry.getInstance(player.level().getServer());
        switch (normalizeScope(scope)) {
            case "world" -> registry.setWorldStage(stage, value);
            case "team" -> registry.setPlayerTeamStage(player, stage, value);
            default -> registry.setPlayerStage(player, stage, value);
        }
    }

    static boolean knownCurrency(String currency, double amount) {
        return currency != null
                && !currency.isBlank()
                && amount > 0.0
                && ShopCurrencyHooks.getListener().getCurrencyInfo(currency).isPresent();
    }

    static double balance(ServerPlayer player, String currency) {
        if (player == null || !(player.level() instanceof ServerLevel level)) {
            return 0.0;
        }
        ShopTeamManager manager = ShopTeamManager.getInstance(level);
        String teamKey = manager.getPlayerTeamKey(player);
        return teamKey == null ? 0.0 : manager.getTeamCurrencyBalance(teamKey, currency);
    }

    static boolean addCurrency(ServerPlayer player, String currency, double amount) {
        if (player == null || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        ShopTeamManager manager = ShopTeamManager.getInstance(level);
        String teamKey = manager.getPlayerTeamKey(player);
        return teamKey != null && manager.addTeamCurrency(teamKey, currency, amount);
    }

    static boolean removeCurrency(ServerPlayer player, String currency, double amount) {
        if (player == null || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        ShopTeamManager manager = ShopTeamManager.getInstance(level);
        String teamKey = manager.getPlayerTeamKey(player);
        return teamKey != null && manager.removeTeamCurrency(teamKey, currency, amount);
    }
}
