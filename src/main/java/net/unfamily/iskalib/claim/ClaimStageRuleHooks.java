package net.unfamily.iskalib.claim;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/**
 * Optional bridge so {@code /iska_lib_claim rule} can list and validate Another Stages lock rules.
 * Library registers the {@code rule} literal for every install; without a listener the command fails closed.
 */
public final class ClaimStageRuleHooks {
    private ClaimStageRuleHooks() {}

    public interface Listener {
        /** Lock-rule ids currently loaded from Another Stages JSON / Kube. */
        Collection<String> knownRuleIds();

        /** True when {@code ruleId} is a loaded Another Stages claim lock rule. */
        boolean isKnownRule(String ruleId);

        /**
         * True when a claim bound to a stage rule is hidden from map overlays.
         * Default false: claims stay visible.
         */
        default boolean isClaimMapHidden(String claimId) {
            return false;
        }
    }

    private static volatile @Nullable Listener listener;

    @Nullable
    public static Listener getListener() {
        return listener;
    }

    public static void setListener(@Nullable Listener newListener) {
        listener = newListener;
    }

    public static boolean available() {
        return listener != null;
    }

    public static Collection<String> knownRuleIds() {
        Listener current = listener;
        if (current == null) {
            return List.of();
        }
        Collection<String> ids = current.knownRuleIds();
        return ids == null ? List.of() : ids;
    }

    public static boolean isKnownRule(@Nullable String ruleId) {
        if (ruleId == null || ruleId.isBlank()) {
            return false;
        }
        Listener current = listener;
        return current != null && current.isKnownRule(ruleId.trim());
    }

    public static boolean isClaimMapHidden(@Nullable String claimId) {
        if (claimId == null || claimId.isBlank()) {
            return false;
        }
        Listener current = listener;
        return current != null && current.isClaimMapHidden(claimId.trim());
    }
}
