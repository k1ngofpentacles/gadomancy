package dev.movingcastle.gadomancy.manipulator;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.nodes.NodeModifier;
import com.leclowndu93150.thaumaturge.api.nodes.NodeType;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.aura.node.NodeData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/**
 * The seven things a manipulation run can do to a node (original {@code RegisteredManipulations}, weights 4 / 5 / 4 / 5 / 3 / 2 / 1) and the weighted
 * draw with the quality rule (original {@code NodeManipulatorResultHandler.getRandomResult}). Every line is the original's, on the host node: its base
 * list is the node's capacity per aspect and its list is the stock (TC4's {@code getAspectsBase} and {@code getAspects}).
 *
 * <p>Aspect results work on {@link Mut} copies of the two lists (TC4's lists are mutable, the host's are not) and write them back through
 * {@link BlockEntityNode#applyNodeData} when the result applied; type and modifier go through the host's setters and {@code nodeChange()}.
 * The host keeps no zero entries, so an {@code add} of 0 is skipped where TC4 would have stored an empty entry.
 */
public final class ManipulationResults {
    public enum Kind {
        POSITIVE, NEGATIVE, NEUTRAL
    }

    /** A result: a weight, a kind, whether it may be drawn for this node, and the change itself (true when it applied). */
    public record Result(String name, int weight, Kind kind, Applicable canAffect, Effect affect) {
    }

    @FunctionalInterface
    public interface Applicable {
        boolean test(BlockEntityNode node);
    }

    @FunctionalInterface
    public interface Effect {
        boolean apply(ServerLevel level, RandomSource random, BlockEntityNode node);
    }

    /** The original's list, in its order ({@code possibleResults}). */
    public static final Result BREAK_COMPOUNDS = new Result("break_compounds", 4, Kind.NEGATIVE, n -> true, ManipulationResults::breakCompounds);
    public static final Result COMBINE_ASPECTS = new Result("combine_aspects", 5, Kind.POSITIVE, n -> true, ManipulationResults::combineAspects);
    public static final Result INCREASE_MODIFIER = new Result("increase_modifier", 4, Kind.POSITIVE, n -> n.getNodeModifier() != NodeModifier.BRIGHT,
            ManipulationResults::increaseModifier);
    public static final Result DECREASE_MODIFIER = new Result("decrease_modifier", 5, Kind.NEGATIVE, n -> n.getNodeModifier() != NodeModifier.FADING,
            ManipulationResults::decreaseModifier);
    public static final Result SWITCH_TYPE = new Result("switch_type", 2, Kind.NEUTRAL, n -> true, ManipulationResults::switchType);
    /**
     * TODO(G4-3): makes the node a growing node. The original's {@code affect} only does anything on its extended node tile (our growing nodes are G4-3);
     * for any other node it returns false, which re-rolls. Until G4-3 this is that: it keeps its weight and never applies.
     */
    public static final Result APPLY_GROWING = new Result("apply_growing", 1, Kind.POSITIVE, n -> true, (level, random, node) -> false);
    public static final Result GAIN_PRIMAL = new Result("gain_primal", 3, Kind.POSITIVE, n -> true, ManipulationResults::gainPrimal);

    public static final List<Result> ALL = List.of(BREAK_COMPOUNDS, COMBINE_ASPECTS, INCREASE_MODIFIER, DECREASE_MODIFIER, SWITCH_TYPE, APPLY_GROWING,
            GAIN_PRIMAL);

    /** Safety net (the original loops without end): a node nothing can change is left alone after this many draws. Never reached by a real node. */
    private static final int MAX_DRAWS = 5000;

    private ManipulationResults() {
    }

    // ------------------------------------------------------------------ the draw

    /**
     * Original {@code getRandomResult}: every result that can affect the node is a candidate, but a negative one stays only if a roll of 0 to 99 reaches
     * {@code round(percChance / 5)} (one roll per negative result); the survivors are drawn by weight. Null when none is left.
     */
    @Nullable
    public static Result draw(RandomSource random, BlockEntityNode node, int percChance) {
        int positiveChance = Math.round(percChance / 5.0F);
        List<Result> local = new ArrayList<>();
        for (Result result : ALL) {
            if (result.canAffect().test(node)) {
                if (result.kind() != Kind.NEGATIVE || random.nextInt(100) >= positiveChance) {
                    local.add(result);
                }
            }
        }
        if (local.isEmpty()) {
            return null;
        }
        int total = 0;
        for (Result result : local) {
            total += result.weight();
        }
        // net.minecraft.util.WeightedRandom.getRandomItem: one roll below the total, walked down the list
        int roll = random.nextInt(total);
        for (Result result : local) {
            roll -= result.weight();
            if (roll < 0) {
                return result;
            }
        }
        return null;
    }

    /**
     * Original {@code scheduleManipulation}: draws until a result applies to the node, applies it, and returns it. {@code percChance} is the quality
     * number, {@code (int)(overSized / 50 * 100)}.
     */
    @Nullable
    public static Result applyOne(ServerLevel level, RandomSource random, BlockEntityNode node, int percChance) {
        for (int i = 0; i < MAX_DRAWS; i++) {
            Result result = draw(random, node, percChance);
            if (result != null && result.affect().apply(level, random, node)) {
                return result;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ the seven results

    /** First compound in the base list splits into its two components, each with the compound's base amount (the stock gets the same, as the original). */
    private static boolean breakCompounds(ServerLevel level, RandomSource random, BlockEntityNode node) {
        Mut base = Mut.of(node.getAspectsBase());
        Mut stock = Mut.of(node.getAspects());
        for (Holder<IAspect> a : base.aspects()) {
            if (!a.value().isPrimal()) {
                List<Holder<IAspect>> parts = a.value().components();
                if (parts.size() < 2) {
                    continue;
                }
                int initial = base.amount(a);
                stock.removeAll(a);
                base.removeAll(a);
                base.add(parts.get(0), initial);
                stock.add(parts.get(0), initial);
                base.add(parts.get(1), initial);
                stock.add(parts.get(1), initial);
                write(node, base, stock);
                return true;
            }
        }
        return false;
    }

    /** Original {@code resultCombineAspects}, including its draw order and its quirks (two aspects: that pair; more: one pair, searched from random starts). */
    private static boolean combineAspects(ServerLevel level, RandomSource random, BlockEntityNode node) {
        Mut base = Mut.of(node.getAspectsBase());
        Mut stock = Mut.of(node.getAspects());
        if (base.size() < 2) {
            return false;
        }
        if (base.size() == 2) {
            Holder<IAspect> a = base.aspects().get(0);
            Holder<IAspect> b = base.aspects().get(1);
            if (combination(level, a, b) == null) {
                return false;
            }
            int addition = random.nextInt(4);
            combine(level, base, a, b, addition);
            combine(level, stock, a, b, addition);
            write(node, base, stock);
            return true;
        }
        int actuallyCombined = 0;
        int combineCount = random.nextInt(1) + 1; // the original's draw; always 1
        search:
        while (base.size() >= 2) {
            int randIndexForA = random.nextInt(base.size());
            int i = 0;
            while (true) {
                if (i >= base.size()) {
                    combineCount--;
                    break;
                }
                int indexA = (i + randIndexForA) % base.size();
                Holder<IAspect> a = base.aspects().get(indexA);
                int randIndexForB = random.nextInt(base.size());
                boolean found = false;
                for (int j = 0; j < base.size(); j++) {
                    int indexB = (j + randIndexForB) % base.size();
                    Holder<IAspect> b = base.aspects().get(indexB);
                    if (combination(level, a, b) != null) {
                        int addition = random.nextInt(4);
                        combine(level, base, a, b, addition);
                        combine(level, stock, a, b, addition);
                        combineCount--;
                        actuallyCombined++;
                        found = true;
                        break;
                    }
                    if (base.size() <= 2) {
                        break search;
                    }
                }
                if (found) {
                    break;
                }
                i++;
            }
            if (combineCount <= 0) {
                break;
            }
        }
        if (actuallyCombined > 0) {
            write(node, base, stock);
            return true;
        }
        return false;
    }

    /** FADING to PALE to none to BRIGHT (none becomes BRIGHT directly, as the original). The draw never offers it for a BRIGHT node. */
    private static boolean increaseModifier(ServerLevel level, RandomSource random, BlockEntityNode node) {
        NodeModifier modifier = node.getNodeModifier();
        if (modifier == null) {
            node.setNodeModifier(NodeModifier.BRIGHT);
        } else {
            switch (modifier) {
                case BRIGHT:
                    return false;
                case PALE:
                    node.setNodeModifier(null);
                    break;
                case FADING:
                    node.setNodeModifier(NodeModifier.PALE);
                    break;
                default:
                    return false;
            }
        }
        node.nodeChange();
        return true;
    }

    /** BRIGHT to none to PALE to FADING (none becomes PALE). The draw never offers it for a FADING node. */
    private static boolean decreaseModifier(ServerLevel level, RandomSource random, BlockEntityNode node) {
        NodeModifier modifier = node.getNodeModifier();
        if (modifier == null) {
            node.setNodeModifier(NodeModifier.PALE);
        } else {
            switch (modifier) {
                case BRIGHT:
                    node.setNodeModifier(null);
                    break;
                case PALE:
                    node.setNodeModifier(NodeModifier.FADING);
                    break;
                case FADING:
                    return false;
                default:
                    return false;
            }
        }
        node.nodeChange();
        return true;
    }

    /**
     * Starting from a random primal, the first one the base list lacks gains {@code visSize / (size * 2)} in the base list and the stock, where
     * {@code visSize} is the sum of the base amounts and {@code size} the number of aspects in it (TC4's {@code visSize()} and {@code size()}). No gain
     * (a gain of 0, or no missing primal) means nothing applies.
     */
    private static boolean gainPrimal(ServerLevel level, RandomSource random, BlockEntityNode node) {
        Mut base = Mut.of(node.getAspectsBase());
        Mut stock = Mut.of(node.getAspects());
        int visSize = base.visSize();
        int size = base.size();
        int count = TTAspects.PRIMALS.size();
        int index = random.nextInt(count);
        for (int i = 0; i < count; i++) {
            ResourceKey<IAspect> key = TTAspects.PRIMALS.get((index + i) % count);
            Holder<IAspect> rand = Aspects.resolve(level, key);
            if (rand == null) {
                continue;
            }
            if (base.amount(rand) <= 0) {
                if (size == 0) {
                    return false; // the original would divide by zero; a node has no empty base list
                }
                int randGain = visSize / (size * 2);
                if (randGain > 0) {
                    base.add(rand, randGain);
                    stock.add(rand, randGain);
                    write(node, base, stock);
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    /** {@code nextInt(40)}: 39 hungry, 38 tainted, 35 to 37 unstable, 30 to 34 dark, 25 to 29 pure, 15 to 24 normal, below that the type stays. */
    private static boolean switchType(ServerLevel level, RandomSource random, BlockEntityNode node) {
        NodeType newType = node.getNodeType();
        int roll = random.nextInt(40);
        if (roll > 38) {
            newType = NodeType.HUNGRY; // TODO(G4-3): not when the node is already a growing node (the original keeps those from turning hungry)
        } else if (roll > 37) {
            newType = NodeType.TAINTED;
        } else if (roll > 34) {
            newType = NodeType.UNSTABLE;
        } else if (roll > 29) {
            newType = NodeType.DARK;
        } else if (roll > 24) {
            newType = NodeType.PURE;
        } else if (roll > 14) {
            newType = NodeType.NORMAL;
        }
        boolean changed = newType != node.getNodeType();
        if (changed) {
            node.setNodeType(newType);
            node.nodeChange();
        }
        return changed;
    }

    // ------------------------------------------------------------------ combining (original NodeManipulatorResultHandler)

    /** The compound whose two components are {@code a} and {@code b} in either order, or null (original {@code getCombination}). */
    @Nullable
    public static Holder<IAspect> combination(ServerLevel level, Holder<IAspect> a, Holder<IAspect> b) {
        for (Holder.Reference<IAspect> aspect : level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).listElements().toList()) {
            List<Holder<IAspect>> parts = aspect.value().components();
            if (parts.size() == 2 && (parts.get(0).equals(a) && parts.get(1).equals(b) || parts.get(0).equals(b) && parts.get(1).equals(a))) {
                return aspect;
            }
        }
        return null;
    }

    /** Both aspects lose the lower of their two amounts and the compound gains that plus {@code addition} (original {@code combine}). */
    private static void combine(ServerLevel level, Mut list, Holder<IAspect> a, Holder<IAspect> b, int addition) {
        Holder<IAspect> combination = combination(level, a, b);
        if (combination == null) {
            return;
        }
        int lower = Math.min(list.amount(a), list.amount(b));
        list.remove(a, lower);
        list.remove(b, lower);
        list.add(combination, lower + addition);
    }

    // ------------------------------------------------------------------ writing back

    /**
     * Writes both lists. The stock is cut down to the base first: the original's combine takes the lower amount of the <i>stock</i> from the stock and of the
     * <i>base</i> from the base, so a stock could end above its base (TC4 allowed it), and the host's invariant is that a stock never exceeds its base.
     */
    private static void write(BlockEntityNode node, Mut base, Mut stock) {
        stock.clampTo(base);
        node.applyNodeData(new NodeData(node.getNodeType(), Optional.ofNullable(node.getNodeModifier()), stock.toList(), base.toList()));
    }

    /** A TC4-style mutable aspect list (insertion ordered) over the host's immutable one. */
    static final class Mut {
        private final Map<Holder<IAspect>, Integer> map = new LinkedHashMap<>();

        static Mut of(AspectList list) {
            Mut m = new Mut();
            for (AspectInstance entry : list.entries()) {
                m.map.merge(entry.aspect(), entry.amount(), Integer::sum);
            }
            return m;
        }

        List<Holder<IAspect>> aspects() {
            return new ArrayList<>(map.keySet());
        }

        int size() {
            return map.size();
        }

        int amount(Holder<IAspect> aspect) {
            return map.getOrDefault(aspect, 0);
        }

        int visSize() {
            int sum = 0;
            for (int v : map.values()) {
                sum += v;
            }
            return sum;
        }

        void add(Holder<IAspect> aspect, int amount) {
            if (amount > 0) {
                map.merge(aspect, amount, Integer::sum);
            }
        }

        /** TC4 {@code remove(aspect, amount)}: an entry at or below 0 is dropped. */
        void remove(Holder<IAspect> aspect, int amount) {
            Integer have = map.get(aspect);
            if (have == null) {
                return;
            }
            int left = have - amount;
            if (left <= 0) {
                map.remove(aspect);
            } else {
                map.put(aspect, left);
            }
        }

        void removeAll(Holder<IAspect> aspect) {
            map.remove(aspect);
        }

        /** Cuts every amount down to the other list's amount of the same aspect (an aspect the other lacks goes). */
        void clampTo(Mut cap) {
            map.entrySet().removeIf(e -> cap.amount(e.getKey()) <= 0);
            map.replaceAll((k, v) -> Math.min(v, cap.amount(k)));
        }

        AspectList toList() {
            AspectList list = AspectList.EMPTY;
            for (Map.Entry<Holder<IAspect>, Integer> e : map.entrySet()) {
                list = list.add(e.getKey(), e.getValue());
            }
            return list;
        }
    }
}
