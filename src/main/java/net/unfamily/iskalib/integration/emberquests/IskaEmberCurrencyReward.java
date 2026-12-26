package net.unfamily.iskalib.integration.emberquests;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.tysontheember.embersquesting.reward.Reward;
import dev.tysontheember.embersquesting.reward.RewardType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public record IskaEmberCurrencyReward(String currency, double amount, boolean remove) implements Reward {
    public static final MapCodec<IskaEmberCurrencyReward> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.STRING.optionalFieldOf("currency", "null_coin").forGetter(IskaEmberCurrencyReward::currency),
                    Codec.DOUBLE.optionalFieldOf("amount", 1.0).forGetter(IskaEmberCurrencyReward::amount),
                    Codec.BOOL.optionalFieldOf("remove", false).forGetter(IskaEmberCurrencyReward::remove))
            .apply(instance, IskaEmberCurrencyReward::new));

    static RewardType<IskaEmberCurrencyReward> TYPE;

    public IskaEmberCurrencyReward {
        currency = currency == null || currency.isBlank() ? "null_coin" : currency;
        amount = amount <= 0.0 ? 1.0 : amount;
    }

    @Override
    public RewardType<?> type() {
        return TYPE;
    }

    @Override
    public void give(ServerPlayer player) {
        if (!EmberQuestsHelper.knownCurrency(currency, amount)) {
            return;
        }
        if (remove) {
            EmberQuestsHelper.removeCurrency(player, currency, amount);
        } else {
            EmberQuestsHelper.addCurrency(player, currency, amount);
        }
    }

    @Override
    public Component describe() {
        return Component.literal((remove ? "Take " : "Give ") + amount + " " + currency);
    }

    @Override
    public Auto auto() {
        return Auto.CLAIM;
    }

    @Override
    public boolean team() {
        return true;
    }
}
