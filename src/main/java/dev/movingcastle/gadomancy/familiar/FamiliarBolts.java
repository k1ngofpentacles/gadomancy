package dev.movingcastle.gadomancy.familiar;

/**
 * The familiar's bolt colours: one table, shared by the server (the placeholder bolt, {@link FamiliarController}) and the chief's look
 * work. The original's five bolt types and the colours Thaumcraft 4's {@code FXLightningBolt.java:191-232} gives them (red, green, blue
 * floats): 1 shock (0.6, 0.6, 0.1), 3 poison (0.1, 1.0, 0.1), 4 fire (0.6, 0.1, 0.1), 5 weakness (0.6, 0.2, 0.6), 6 the default
 * (0.75, 1.0, 1.0) (the original's bolt type ids are kept in {@link #id}).
 */
public final class FamiliarBolts {
    /** One entry per attack type; {@code id} is the original's bolt type number. */
    public enum Kind {
        SHOCK(1, 0.6F, 0.6F, 0.1F),
        POISON(3, 0.1F, 1.0F, 0.1F),
        FIRE(4, 0.6F, 0.1F, 0.1F),
        WEAKNESS(5, 0.6F, 0.2F, 0.6F),
        DEFAULT(6, 0.75F, 1.0F, 1.0F);

        public final int id;
        public final float red;
        public final float green;
        public final float blue;

        Kind(int id, float red, float green, float blue) {
            this.id = id;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        /** The colour as a 0xRRGGBB int (each float scaled to 255 and rounded). */
        public int rgb() {
            return (Math.round(red * 255) << 16) | (Math.round(green * 255) << 8) | Math.round(blue * 255);
        }

        /** The kind for an original bolt type id (the default for any other). */
        public static Kind byId(int id) {
            for (Kind k : values()) {
                if (k.id == id) {
                    return k;
                }
            }
            return DEFAULT;
        }

        public static Kind of(FamiliarAugment element) {
            if (element == null) {
                return DEFAULT;
            }
            return switch (element) {
                case SHOCK -> SHOCK;
                case POISON -> POISON;
                case FIRE -> FIRE;
                case WEAKNESS -> WEAKNESS;
                default -> DEFAULT;
            };
        }
    }

    /** Width passed to the host's arc bolt (the host's wisp zap uses 0.6). Placeholder until the look work. */
    public static final float WIDTH = 0.6F;

    /** Height of the bolt's start above the wearer's feet (the original's {@code fam.posY + 1.22F}, {@code FamiliarHandlerClient.java:38}). */
    public static final double ORIGIN_HEIGHT = 1.22;

    private FamiliarBolts() {
    }
}
