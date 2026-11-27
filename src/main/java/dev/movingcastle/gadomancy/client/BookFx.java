package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.client.effect.ClientEffects;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * The Book of Knowledge's effects (original {@code TileKnowledgeBook.doResearchEffects} and the finish packet's
 * {@code UtilsFX.doSparkleEffectsAround}, LGPL), drawn with the host's rune and sparkle particles and its page and quill sounds.
 * {@link #researching} is called by {@link KnowledgeBookRenderer} once per game tick while the book is on screen and researching with
 * cognitio; {@link #noteFinished} is the client side of block event 4.
 */
public final class BookFx {
    /** The original's red rune colours (UtilsFX.RUNE_COLORS_RED). */
    private static final int[] RUNES = {0xB60707, 0xEE3702, 0xF37B20, 0xFF6722, 0xFF6D30, 0xFF0000};
    /** Whether a book's last sound was a page turn (the original never played two in a row), per book position, client only. */
    private static final Map<Level, Map<BlockPos, Boolean>> TURNED = new WeakHashMap<>();

    private BookFx() {
    }

    /** Every 16 ticks twenty runes round the pedestal below; every 32 ticks, three times in five, a quill scratch or a page turn. */
    public static void researching(Level level, BlockPos pos, long tick) {
        if (!(level instanceof ClientLevel) || Minecraft.getInstance().isPaused()) {
            return;
        }
        RandomSource r = level.random;
        if ((tick & 15L) == 0L) {
            for (int i = 0; i < 20; i++) {
                int c = RUNES[r.nextInt(RUNES.length)];
                float gravity = -0.01F - (r.nextBoolean() ? (r.nextBoolean() ? 0.02F : 0.01F) : 0.0F);
                ClientEffects.blockRunes(level, pos.getX() + offset(r), pos.getY() - 1 + offset(r), pos.getZ() + offset(r),
                        (c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F, r.nextInt(10) + 30, gravity);
            }
        }
        if ((tick & 31L) == 0L) {
            Map<BlockPos, Boolean> turned = TURNED.computeIfAbsent(level, k -> new java.util.HashMap<>());
            int roll = r.nextInt(5);
            if (roll == 0 && !turned.getOrDefault(pos, false)) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, TTSounds.PAGE.get(), SoundSource.BLOCKS, 0.4F, 1.0F,
                        false);
                turned.put(pos.immutable(), true);
            } else if (roll <= 3) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, TTSounds.WRITE.get(), SoundSource.BLOCKS, 0.2F, 1.0F,
                        false);
                turned.remove(pos);
            }
        }
    }

    /** Block event 4, the note is complete: ten sparkles on the book's block and on each of its six neighbours. */
    public static void noteFinished(Level level, BlockPos pos) {
        if (!(level instanceof ClientLevel)) {
            return;
        }
        RandomSource r = level.random;
        sparkle(level, pos, r);
        for (Direction dir : Direction.values()) {
            sparkle(level, pos.relative(dir), r);
        }
    }

    private static void sparkle(Level level, BlockPos pos, RandomSource r) {
        for (int i = 0; i < 10; i++) {
            float c = 0.8F + r.nextFloat() * 0.2F;
            ClientEffects.drawSimpleSparkle(level, r, pos.getX() + r.nextFloat(), pos.getY() + r.nextFloat(), pos.getZ() + r.nextFloat(), 0.0, 0.0,
                    0.0, 0.5F + r.nextFloat() * 0.3F, c, c, 0.7F + r.nextFloat() * 0.3F, r.nextInt(10), 1.0F, 0.0F, 4);
        }
    }

    private static float offset(RandomSource r) {
        return r.nextFloat() * (r.nextBoolean() ? 1.0F : -1.0F) / 2.0F;
    }
}
