package net.unfamily.iskalib.integration.emberquests;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.tysontheember.embersquesting.quest.Task;
import dev.tysontheember.embersquesting.quest.TaskType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

public record IskaEmberCurrencyTask(String currency, double amount, boolean consume) implements Task {
    public static final MapCodec<IskaEmberCurrencyTask> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.STRING.optionalFieldOf("currency", "null_coin").forGetter(IskaEmberCurrencyTask::currency),
                    Codec.DOUBLE.optionalFieldOf("amount", 1.0).forGetter(IskaEmberCurrencyTask::amount),
                    Codec.BOOL.optionalFieldOf("consume", true).forGetter(IskaEmberCurrencyTask::consume))
            .apply(instance, IskaEmberCurrencyTask::new));

    static TaskType<IskaEmberCurrencyTask> TYPE;

    public IskaEmberCurrencyTask {
        currency = currency == null || currency.isBlank() ? "null_coin" : currency;
        amount = amount <= 0.0 ? 1.0 : amount;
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
        return consume ? Set.of(Hook.TICK, Hook.SUBMIT) : Set.of(Hook.TICK);
    }

    @Override
    public long tick(ServerPlayer player, long current) {
        if (consume) {
            return current;
        }
        return EmberQuestsHelper.knownCurrency(currency, amount)
                && EmberQuestsHelper.balance(player, currency) >= amount
                ? 1L
                : 0L;
    }

    @Override
    public boolean submittable() {
        return consume;
    }

    @Override
    public boolean canSubmit(ServerPlayer player, long current) {
        return consume
                && EmberQuestsHelper.knownCurrency(currency, amount)
                && EmberQuestsHelper.balance(player, currency) >= amount;
    }

    @Override
    public long submit(ServerPlayer player, long current) {
        if (!canSubmit(player, current)) {
            return current;
        }
        return EmberQuestsHelper.removeCurrency(player, currency, amount) ? 1L : current;
    }

    @Override
    public Component describe() {
        return Component.literal((consume ? "Pay " : "Have ") + amount + " " + currency);
    }
}
