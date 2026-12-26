package net.unfamily.iskalib.integration.emberquests;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.tysontheember.embersquesting.quest.Task;
import dev.tysontheember.embersquesting.quest.TaskType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

public record IskaEmberStageTask(String stage, String scope, boolean is) implements Task {
    public static final MapCodec<IskaEmberStageTask> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.STRING.fieldOf("stage").forGetter(IskaEmberStageTask::stage),
                    Codec.STRING.optionalFieldOf("scope", "player").forGetter(IskaEmberStageTask::scope),
                    Codec.BOOL.optionalFieldOf("is", true).forGetter(IskaEmberStageTask::is))
            .apply(instance, IskaEmberStageTask::new));

    static TaskType<IskaEmberStageTask> TYPE;

    public IskaEmberStageTask {
        scope = EmberQuestsHelper.normalizeScope(scope);
        stage = stage == null ? "" : stage;
    }

    @Override
    public TaskType<?> type() {
        return TYPE;
    }

    @Override
    public long target() {
        return 1L;
    }

    @Override
    public Set<Hook> hooks() {
        return Set.of(Hook.TICK);
    }

    @Override
    public long tick(ServerPlayer player, long current) {
        if (stage.isBlank()) {
            return current;
        }
        boolean has = EmberQuestsHelper.hasStage(player, stage, scope);
        return is == has ? 1L : 0L;
    }

    @Override
    public Component describe() {
        return Component.literal((is ? "Has " : "Missing ") + scope + " stage " + stage);
    }
}
