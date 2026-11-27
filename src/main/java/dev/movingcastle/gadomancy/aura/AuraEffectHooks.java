package dev.movingcastle.gadomancy.aura;

import java.util.Objects;

/** Holder of the installed {@link AuraEffectDispatch} (one, replaceable; {@link AuraEffectHandler} by default). */
public final class AuraEffectHooks {
    private static volatile AuraEffectDispatch dispatch = AuraEffectHandler.INSTANCE;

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
