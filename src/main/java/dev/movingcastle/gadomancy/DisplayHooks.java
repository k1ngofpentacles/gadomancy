package dev.movingcastle.gadomancy;

import java.util.function.BooleanSupplier;

/**
 * G P4: the one switch of the two book-display recipes (sticky jar page, armour disguise pages; originals {@code RecipeVisualStickyJar} and
 * {@code InfusionVisualDisguiseArmor}, Gadomancy 1.7.10, LGPL, credit Makeo and the Gadomancy team). Common code asks {@link #onRenderThread()}
 * and answers a display value only when it is true; the client sets it ({@code GClient.clientSetup}) to the render thread test. The server
 * thread (the integrated server shares the JVM) and every crafting call never see it true, so matching and results stay as they are.
 */
public final class DisplayHooks {
    private static final BooleanSupplier NEVER = () -> false;
    private static volatile BooleanSupplier renderThread = NEVER;

    private DisplayHooks() {
    }

    public static boolean onRenderThread() {
        return renderThread.getAsBoolean();
    }

    /** Client setup only; tests set it and restore {@code null} (back to never). */
    public static void setRenderThreadTest(BooleanSupplier test) {
        renderThread = test == null ? NEVER : test;
    }
}
