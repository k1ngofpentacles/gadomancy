package dev.movingcastle.gadomancy.aura;

import java.util.Objects;

/** Holder of the installed {@link AuraEffectDispatch} (one, replaceable; {@link AuraEffectDispatch#NONE} until G1-3). */
public final class AuraEffectHooks {
    private static volatile AuraEffectDispatch dispatch = AuraEffectDispatch.NONE;

    private AuraEffectHooks() {
    }

    public static AuraEffectDispatch dispatch() {
        return dispatch;
    }

    /** Replaces the installed dispatch; pass {@link AuraEffectDispatch#NONE} to remove it. */
    public static void install(AuraEffectDispatch next) {
        dispatch = Objects.requireNonNull(next);
    }
}
