package net.unfamily.iskalib.integration.emberquests;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.tysontheember.embersquesting.reward.Reward;
import dev.tysontheember.embersquesting.reward.RewardType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public record IskaEmberStageReward(String stage, String scope, String mode) implements Reward {
    public static final MapCodec<IskaEmberStageReward> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.STRING.fieldOf("stage").forGetter(IskaEmberStageReward::stage),
                    Codec.STRING.optionalFieldOf("scope", "player").forGetter(IskaEmberStageReward::scope),
                    Codec.STRING.optionalFieldOf("mode", "add").forGetter(IskaEmberStageReward::mode))
            .apply(instance, IskaEmberStageReward::new));

    static RewardType<IskaEmberStageReward> TYPE;

    public IskaEmberStageReward {
        scope = EmberQuestsHelper.normalizeScope(scope);
        mode = EmberQuestsHelper.normalizeMode(mode);
        stage = stage == null ? "" : stage;
    }

    @Override
    public RewardType<?> type() {
        return TYPE;
    }

    @Override
    public void give(ServerPlayer player) {
        EmberQuestsHelper.setStage(player, stage, scope, !"remove".equals(mode));
    }

    @Override
    public Component describe() {
        return Component.literal(("remove".equals(mode) ? "Remove " : "Add ") + scope + " stage " + stage);
    }

    @Override
    public Auto auto() {
        return Auto.CLAIM;
    }
}
