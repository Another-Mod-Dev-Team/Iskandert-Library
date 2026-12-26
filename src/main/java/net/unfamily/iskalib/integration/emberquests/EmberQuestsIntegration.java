package net.unfamily.iskalib.integration.emberquests;

import dev.tysontheember.embersquesting.quest.Quest;
import dev.tysontheember.embersquesting.quest.QuestBook;
import dev.tysontheember.embersquesting.quest.Task;
import dev.tysontheember.embersquesting.quest.Tasks;
import dev.tysontheember.embersquesting.reward.Rewards;
import dev.tysontheember.embersquesting.server.QuestApi;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.unfamily.iskalib.stage.StageHooks;
import net.unfamily.iskalib.team.ShopTeamManager;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ember's Questing task/reward types analogous to the FTB Quests integration.
 */
public final class EmberQuestsIntegration {
    private static boolean initialized;

    private static final StageHooks.Listener STAGE_LISTENER = new StageHooks.Listener() {
        @Override
        public void onPlayerStageChanged(ServerPlayer player, String stage, boolean value) {
            recheck(player, stage);
        }

        @Override
        public void onWorldStageChanged(MinecraftServer server, String stage, boolean value) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                recheck(player, stage);
            }
        }

        @Override
        public void onTeamStageChanged(MinecraftServer server, String teamName, String stage, boolean value) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ShopTeamManager manager = ShopTeamManager.getInstance((ServerLevel) player.level());
                if (teamName.equals(manager.getPlayerTeamKey(player))) {
                    recheck(player, stage);
                }
            }
        }
    };

    private EmberQuestsIntegration() {}

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        IskaEmberStageTask.TYPE = Tasks.register("iska_lib:iska_stage", IskaEmberStageTask.CODEC);
        IskaEmberStageReward.TYPE = Rewards.register("iska_lib:iska_stage", IskaEmberStageReward.CODEC);
        IskaEmberCurrencyTask.TYPE = Tasks.register("iska_lib:iska_currency", IskaEmberCurrencyTask.CODEC);
        IskaEmberCurrencyReward.TYPE = Rewards.register("iska_lib:iska_currency", IskaEmberCurrencyReward.CODEC);
        StageHooks.addListener(STAGE_LISTENER);
        initialized = true;
    }

    private static void recheck(ServerPlayer player, @Nullable String changedStage) {
        if (player == null) {
            return;
        }
        QuestBook book;
        try {
            book = QuestApi.book();
        } catch (Throwable ignored) {
            return;
        }
        if (book == null || book.quests() == null) {
            return;
        }
        for (Quest quest : book.quests().values()) {
            if (quest == null) {
                continue;
            }
            List<Task> tasks = quest.tasks();
            if (tasks == null) {
                continue;
            }
            for (int i = 0; i < tasks.size(); i++) {
                Task task = tasks.get(i);
                if (!(task instanceof IskaEmberStageTask stageTask)) {
                    continue;
                }
                if (changedStage != null && !changedStage.equals(stageTask.stage())) {
                    continue;
                }
                try {
                    long next = stageTask.tick(player, 0L);
                    QuestApi.setTaskProgress(player, quest.id(), i, next);
                } catch (Throwable ignored) {
                    // Quest may be inactive for this player.
                }
            }
        }
    }
}
