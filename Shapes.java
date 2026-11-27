package net.jjfrags.csgocases;

/**
 * Pixel art for the guns and the Bow / Crossbow mounts. No Minecraft code in here on purpose.
 * Letters: B body, E highlight, F dark body, T dark metal, H grip/stock (thick),
 * G accent (magazine, scope), P small accent, '.' empty.
 */
public final class Shapes {
    private Shapes() {}

    public static final class Spec {
        public final String[] art;
        public final double[][] slots; // two sticker centres in cell units
        public final double bodyT;     // thickness of the flat body parts

        Spec(String[] art, double[][] slots, double bodyT) {
            this.art = art;
            this.slots = slots;
            this.bodyT = bodyT;
        }
    }

    private static final Spec AWP_SPEC = new Spec(new String[]{
            "..........GGGGGGGGGGG.............",
            "..........GGGGGGGGGGG.............",
            "...........TT.....TT..............",
            "..HHHHHHHEEEEEEEEEEEEEE........FFF",
            "T.HHHHHHHBBBBBBBBBBBBBBTTTTTTTTFFF",
            "THHHHHHHHBBBBBBBBBBBBBBTTTTTTTTFFF",
            "THHHHHHHHFFFFFFFFFFFFFF..T..T..FFF",
            "THHHHHHHHHHH.GGGG........T..T.....",
            "THHHHHHHHHHH.GGGG........T..T.....",
            ".........HHH.............T..T.....",
            ".........HHH......................",
            ".................................."
    }, new double[][]{{13.0, 4.9}, {19.0, 4.9}}, 1.8);

    private static final Spec AK47_SPEC = new Spec(new String[]{
            "..................................",
            "..........T.......................",
            ".........FFFFFFFFFTTTTTTTTT....T..",
            "........EEEEEEEEEEEEEEEEEE.....T..",
            "THHHHHHHBBBBBBBBBBBBBBBBBBTTTTTTTT",
            "THHHHHHHBBBBBBBBBBBBBBBBBBTTTTTTTT",
            "THHHHHHHFFFFFFFFFFFFFFFFFF........",
            "THHHHHHH..HHH..GGG................",
            "..........HHH..GGG................",
            ".........HHH...GGG................",
            ".........HHH....GGG...............",
            "................GGG...............",
            ".................GGG..............",
            ".................GGG.............."
    }, new double[][]{{12.0, 4.6}, {21.5, 4.6}}, 1.8);

    private static final Spec M4_SPEC = new Spec(new String[]{
            "..................................",
            "..................................",
            ".........TTTTTTTT.........T.......",
            "TT......EEEEEEEEEEEEEEEEE.T....FFF",
            "TTHHHHHHBBBBBBBBBBBBBBBBBTTTTTTFFF",
            "TTHHHHHHBBBBBBBBBBBBBBBBBTTTTTTFFF",
            "TTHHHHHHFFFFFFFFFFFFFFFFF......FFF",
            "TT.......HHH.GGG..................",
            ".........HHH.GGG..................",
            ".........HHH.GGG..................",
            ".............GGG..................",
            ".............GGG..................",
            "..................................",
            ".................................."
    }, new double[][]{{11.5, 4.6}, {20.0, 4.6}}, 1.8);

    private static final Spec NEGEV_SPEC = new Spec(new String[]{
            "..................................",
            "..........TTTTTT..................",
            "..........T....T..................",
            "........FFFFFFFFFF................",
            ".......EEEEEEEEEEEEEEEEEEEE.......",
            "THHHHHHBBBBBBBBBBBBBBBBBBBBTTTTTTT",
            "THHHHHHBBBBBBBBBBBBBBBBBBBBTTTTTTT",
            "THHHHHHBBBBBBBBBBBBFFFFFFFF.......",
            "THHHHHHFFFFFFFFFFFF....T..T.......",
            ".......HH.GGGGGGGG.....T..T.......",
            ".......HH.GGGGGGGGPP...T..T.......",
            ".......HH.GGGGGGGGPP...T..T.......",
            ".......HH.GGGGGGGG................",
            "..........GGGGGGGG................",
            ".................................."
    }, new double[][]{{12.5, 6.0}, {22.5, 5.6}}, 1.8);

    private static final Spec BOW_SPEC = new Spec(new String[]{
            "...BB.........",
            "..T.BB........",
            ".E..BB........",
            ".E...BB.......",
            ".E...BB.......",
            ".E....BB......",
            ".E....BB......",
            ".E.....BB.....",
            ".E.....BB.....",
            ".E.....BB.....",
            ".E.....EEEEE..",
            ".E.....BBBBB..",
            ".E.....BBBBB..",
            ".E.....BBBBBP.",
            ".E.....TTTTT..",
            ".E.....TTTTT..",
            ".E.....BBBBB..",
            ".E.....BBBBB..",
            ".E.....BBBBB..",
            ".E.....BBBBB..",
            ".E.....BBBBB..",
            ".E.....BB.....",
            ".E.....BB.....",
            ".E....BB......",
            ".E....BB......",
            ".E...BB.......",
            ".E...BB.......",
            ".E..BB........",
            "..T.BB........",
            "...BB........."
    }, new double[][]{{9.0, 11.9}, {9.0, 18.3}}, 1.4);

    private static final Spec CROSSBOW_SPEC = new Spec(new String[]{
            "..................................",
            ".................................T",
            "................................TT",
            "...............................TT.",
            "..............................TT..",
            ".............................TT...",
            "...........................ETT....",
            "..........................ETT.....",
            "...PPPPPPPPPPPPPPPPPPPP..ETT......",
            "TTEEEEEEEEEEEEEEEEEEEEEEBBT.......",
            "TTBBBBBBBBBBBBBBBBBBBBBBBBB.......",
            "TTBBBBBBBBBBBBBBBBBBBBBBBBB.......",
            "TTBBBBBBBBBBBBBBBBBBBBBBBBB.......",
            "TTFFFFFFFFFFFFFFFFFFFFFFBBT.......",
            ".........HHHH............ETT......",
            ".........HHHH.............ETT.....",
            ".........HHHH..............ETT....",
            ".........HHHH................TT...",
            "..............................TT..",
            "...............................TT.",
            "................................TT",
            ".................................T"
    }, new double[][]{{6.0, 11.0}, {14.0, 11.0}}, 1.8);

    /** Returns the art for a model name (enum name), or null if it is not defined here. */
    public static Spec of(String name) {
        switch (name) {
            case "AWP": return AWP_SPEC;
            case "AK47": return AK47_SPEC;
            case "M4": return M4_SPEC;
            case "NEGEV": return NEGEV_SPEC;
            case "BOW": return BOW_SPEC;
            case "CROSSBOW": return CROSSBOW_SPEC;
            default: return null;
        }
    }
}
