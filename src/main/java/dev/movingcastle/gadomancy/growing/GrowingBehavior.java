package dev.movingcastle.gadomancy.growing;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import dev.movingcastle.gadomancy.manipulator.ManipulationResults;
import dev.movingcastle.gadomancy.manipulator.ManipulationResults.Mut;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

/**
 * Saturation, acceptance and happiness of a growing node: the original's {@code GrowingNodeBehavior} lines 37-129 and 234-267, state in
 * {@link GrowingState}. Every number is the original's (g4 Q2 c: see {@link Food}).
 */
public final class GrowingBehavior {
    /** The original's {@code SATURATION_CAP}. */
    public static final double SATURATION_CAP = 110.0;
    /** The original's {@code HAPPINESS_CAP}: above it the vortex explosion starts. */
    public static final double HAPPINESS_CAP = 400.0;
    /** The mean saturation above which the node is saturated for good: 110 x 8.5 / 10 (the original's {@code satCmp}). */
    public static final double SATURATED_AT = SATURATION_CAP * 8.5 / 10.0;
    /** Saturation every other aspect loses per feed. */
    private static final double OVERALL_REDUCTION = 0.06666666666666667;
    /** The primal factor: a feed of a primal aspect gains x1.4, a compound x1.0 (the original). */
    private static final double PRIMAL_FACTOR = 1.4;
    /** Added to the gain when the same aspect is fed twice in a row. */
    private static final double SAME_AS_LAST = 0.4;

    /**
     * What a growing node eats and the saturation each kind of food adds (before the primal factor and the same-as-last bonus). The original's gains
     * (g4 Q2 c): orb 0.7, wisp 0.8, wisp essence 1.2 (the host has no such item), mana bean and crystal essence 1.4. Both the vis crystal and the
     * essentia crystal stand for the original's crystal essence.
     */
    public enum Food {
        ORB(0.7), WISP(0.8), MANA_BEAN(1.4), VIS_CRYSTAL(1.4), ESSENTIA_CRYSTAL(1.4);

        public final double gain;

        Food(double gain) {
            this.gain = gain;
        }
    }

    private GrowingBehavior() {
    }

    /**
     * The saturation one feed adds (the original's {@code getSaturation}). It also records the feed: the last aspect fed becomes this one and the streak
     * counts up when it was the last one already. Called by {@link #addAspect} after {@link #accepts} has been asked.
     */
    public static double saturationOf(GrowingState s, Food food, Holder<IAspect> aspect) {
        ResourceLocation id = idOf(aspect);
        double mult = food.gain;
        if (s.lastFed != null && s.lastFed.equals(id)) {
            mult += SAME_AS_LAST;
            s.lastFedRow++;
        }
        s.lastFed = id;
        double sat = aspect.value().isPrimal() ? PRIMAL_FACTOR : 1.0;
        return sat * mult;
    }

    /**
     * Whether the node takes this aspect now (the original's {@code doesAccept}): never when saturated; an aspect it has no saturation for yet is always
     * taken (and happiness drops to a fifteenth); otherwise with chance {@code 1 - saturation / 110}, and a taken feed adds to happiness, more for a streak and
     * minus ten times for a switch of aspect.
     */
    public static boolean accepts(GrowingState s, RandomSource random, Holder<IAspect> aspect) {
        if (s.saturated) {
            return false;
        }
        ResourceLocation id = idOf(aspect);
        Double sat = s.saturation.get(id);
        if (sat != null) {
            double percentageToSaturation = sat / SATURATION_CAP;
            boolean mayAdd = (double) random.nextFloat() > percentageToSaturation;
            if (mayAdd) {
                double inc = 1.0 / (1.0 - percentageToSaturation);
                if (s.lastFed != null) {
                    if (id.equals(s.lastFed)) {
                        inc *= Math.log(s.lastFedRow > 0 ? s.lastFedRow : 1) / 6.0 + 1.0;
                    } else {
                        inc *= -10.0;
                        s.lastFedRow = 0;
                    }
                }
                s.happiness += inc;
                if (s.happiness < 0.0) {
                    s.happiness = 0.0;
                }
            }
            return mayAdd;
        }
        s.happiness /= 15.0;
        return true;
    }

    /**
     * An accepted feed (the original's {@code addAspect}): saturation, then the aspect's base grows by 1 (no cap other than saturation), then the overall
     * saturation and happiness are looked at. Returns true when the happiness went over the cap and a vortex explosion should start (the happiness is already
     * a tenth). Does nothing when saturated for good.
     */
    public static boolean addAspect(GrowingState s, BlockEntityNode node, Food food, Holder<IAspect> aspect) {
        if (s.saturated) {
            return false;
        }
        addSaturation(s, idOf(aspect), saturationOf(s, food, aspect));
        Mut base = Mut.of(node.getAspectsBase());
        Mut stock = Mut.of(node.getAspects());
        base.add(aspect, 1);
        ManipulationResults.write(node, base, stock);
        return computeOverallSaturation(s);
    }

    /** The original's {@code addSaturation}: the fed aspect gains, every other loses a fifteenth of a point (not below 0). */
    private static void addSaturation(GrowingState s, ResourceLocation aspect, double increased) {
        s.saturation.merge(aspect, increased, Double::sum);
        for (Map.Entry<ResourceLocation, Double> e : s.saturation.entrySet()) {
            if (!e.getKey().equals(aspect)) {
                e.setValue(Math.max(0.0, e.getValue() - OVERALL_REDUCTION));
            }
        }
    }

    /** The original's {@code computeOverallSaturation}; true when the explosion must start. */
    private static boolean computeOverallSaturation(GrowingState s) {
        if (s.saturated) {
            return false;
        }
        double complete = 0.0;
        for (double v : s.saturation.values()) {
            complete += v;
        }
        double percent = complete / (double) s.saturation.size();
        boolean explode = false;
        if (s.happiness > HAPPINESS_CAP) {
            s.happiness /= 10.0;
            explode = true;
        }
        if (percent > SATURATED_AT) {
            s.saturated = true;
        }
        return explode;
    }

    /** True when {@code mayZapNow} would pass for this roll (the original: happiness above {@code nextInt(160000)}). */
    public static boolean mayZapNow(GrowingState s, RandomSource random) {
        return s.happiness > (double) random.nextInt(160000);
    }

    /** The original's {@code getZapDamage}: 2 up to 30 % of the cap, then 5, 8 and 12 above 60 % and 90 %. */
    public static float zapDamage(GrowingState s) {
        float perc = (float) s.happiness / 400.0F;
        return (double) perc > 0.3 ? ((double) perc > 0.6 ? ((double) perc > 0.9 ? 12.0F : 8.0F) : 5.0F) : 2.0F;
    }

    static ResourceLocation idOf(Holder<IAspect> aspect) {
        return aspect.unwrapKey().orElseThrow().location();
    }

}
