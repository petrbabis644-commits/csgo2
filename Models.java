package net.jjfrags.csgocases;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** All game data: enums, items, cases, rolling and saving. */
public final class Models {
    private Models() {}

    // ------------------------------------------------------------------ rarity colours
    public static final int[] RARITY_COLORS = {
            0xFF9AA5B5, // 0 common
            0xFF4B8BF5, // 1 uncommon
            0xFF9B59F0, // 2 rare
            0xFFEB4B6B, // 3 epic
            0xFFFFC83D  // 4 legendary (rarest)
    };
    public static final String[] RARITY_NAMES = {"Common", "Uncommon", "Rare", "Epic", "Legendary"};

    // ------------------------------------------------------------------ weapons
    /** BLADE and GUN can drop from cases. MOUNT (bow, crossbow) are only display platforms for gun skins. */
    public enum Category {BLADE, GUN, MOUNT}

    /** Name kept for old save files. Despite the name it covers blades, guns and the two mounts. */
    public enum KnifeType {
        KARAMBIT("Karambit", "Karambit", Category.BLADE, 1.4),
        BUTTERFLY("Butterfly Knife", "Butterfly", Category.BLADE, 1.2),
        BAYONET("Bayonet", "Bayonet", Category.BLADE, 1.0),
        TALON("Talon Knife", "Talon", Category.BLADE, 1.6),
        AWP("AWP", "AWP", Category.GUN, 1.8),
        AK47("AK-47", "AK-47", Category.GUN, 1.3),
        M4("M4", "M4", Category.GUN, 1.0),
        NEGEV("Negev", "Negev", Category.GUN, 0.8),
        BOW("Bow", "Bow", Category.MOUNT, 1.0),
        CROSSBOW("Crossbow", "Crossbow", Category.MOUNT, 1.0);

        public final String full;
        public final String shortName;
        public final Category category;
        public final double priceMult;

        KnifeType(String full, String shortName, Category category, double priceMult) {
            this.full = full;
            this.shortName = shortName;
            this.category = category;
            this.priceMult = priceMult;
        }

        public boolean isGun() {
            return category == Category.GUN;
        }
    }

    public static final KnifeType[] BLADES = {KnifeType.KARAMBIT, KnifeType.BUTTERFLY, KnifeType.BAYONET, KnifeType.TALON};
    public static final KnifeType[] GUNS = {KnifeType.AWP, KnifeType.AK47, KnifeType.M4, KnifeType.NEGEV};
    public static final KnifeType[] ALL_WEAPONS = {
            KnifeType.KARAMBIT, KnifeType.BUTTERFLY, KnifeType.BAYONET, KnifeType.TALON,
            KnifeType.AWP, KnifeType.AK47, KnifeType.M4, KnifeType.NEGEV};

    /** The mutation (finish). value = base sell price in coins before the weapon multiplier. */
    public enum Finish {
        RUBY("Ruby", 38, 2, 40),
        EMERALD("Emerald", 38, 2, 40),
        BLACK_ICE("Black Ice", 20, 3, 120),
        ICED_OUT("Iced Out", 4, 4, 500); // rarest

        public final String label;
        public final int weight;
        public final int rarity;
        public final int value;

        Finish(String label, int weight, int rarity, int value) {
            this.label = label;
            this.weight = weight;
            this.rarity = rarity;
            this.value = value;
        }
    }

    // ------------------------------------------------------------------ stickers
    public enum StickerTier {
        PAPER("Paper", 55, 0, 5),
        GLITTER("Glitter", 25, 1, 12),
        FOIL("Foil", 12, 2, 30),
        HOLO("Holo", 6, 3, 80),
        TITAN_HOLO("Titan Holo", 2, 4, 300); // rarest

        public final String label;
        public final int weight;
        public final int rarity;
        public final int value;

        StickerTier(String label, int weight, int rarity, int value) {
            this.label = label;
            this.weight = weight;
            this.rarity = rarity;
            this.value = value;
        }
    }

    /** 8x8 pixel art. Letters map to colours in Gfx.letterColor. */
    public enum StickerDesign {
        SKULL("Skull", new String[]{
                ".WWWWWW.",
                "WWWWWWWW",
                "WKKWWKKW",
                "WKKWWKKW",
                "WWWKKWWW",
                ".WWWWWW.",
                ".WKWKWK.",
                "..WWWW.."}),
        HEART("Heart", new String[]{
                ".RR..RR.",
                "RWRRRRRR",
                "RRRRRRRR",
                "RRRRRRRR",
                ".RRRRRR.",
                "..RRRR..",
                "...RR...",
                "........"}),
        STAR("Star", new String[]{
                "...YY...",
                "...YY...",
                "YYYYYYYY",
                ".YYYYYY.",
                "..YYYY..",
                ".YYYYYY.",
                ".YY..YY.",
                "YY....YY"}),
        FLAME("Flame", new String[]{
                "...O....",
                "..OO.O..",
                "..OOOO..",
                ".OOYOOO.",
                ".OOYYOO.",
                "OOYYYYOO",
                "OOYYYYOO",
                ".OOYYOO."}),
        CROWN("Crown", new String[]{
                "Y..YY..Y",
                "YY.YY.YY",
                "YYYYYYYY",
                "YYYYYYYY",
                "YRYYYYRY",
                "YYYBBYYY",
                "YYYYYYYY",
                "........"}),
        BOLT("Bolt", new String[]{
                ".....YY.",
                "....YY..",
                "...YY...",
                "..YYYYY.",
                "....YY..",
                "...YY...",
                "..YY....",
                ".Y......"}),
        DIAMOND("Diamond", new String[]{
                "..CCCC..",
                ".CWCCCC.",
                "CCCCCCCC",
                ".CCCCCC.",
                "..CCCC..",
                "...CC...",
                "........",
                "........"}),
        EYE("Eye", new String[]{
                "........",
                ".WWWWWW.",
                "WWBBBBWW",
                "WBBKKBBW",
                "WBBKKBBW",
                "WWBBBBWW",
                ".WWWWWW.",
                "........"}),
        SMILEY("Smiley", new String[]{
                ".YYYYYY.",
                "YYYYYYYY",
                "YKKYYKKY",
                "YKKYYKKY",
                "YYYYYYYY",
                "YKYYYYKY",
                "YYKKKKYY",
                ".YYYYYY."}),
        BOMB("Bomb", new String[]{
                ".....R..",
                "....R...",
                "..DDDD..",
                ".DDDDDD.",
                "DDDWDDDD",
                "DDDDDDDD",
                ".DDDDDD.",
                "..DDDD.."}),
        CLOVER("Clover", new String[]{
                ".GG..GG.",
                "GGGGGGGG",
                "GGGGGGGG",
                ".GGGGGG.",
                "GGGGGGGG",
                "GGGGGGGG",
                ".GG..GG.",
                "...GG..."}),
        CAT("Cat", new String[]{
                "O......O",
                "OO....OO",
                "OOOOOOOO",
                "OKOOOOKO",
                "OOOPPOOO",
                "OOOOOOOO",
                ".OOOOOO.",
                "........"});

        public final String label;
        public final String[] art;

        StickerDesign(String label, String[] art) {
            this.label = label;
            this.art = art;
        }
    }

    // ------------------------------------------------------------------ items
    public static final class Sticker {
        public long id;
        public StickerDesign design;
        public StickerTier tier;

        public Sticker() {}

        public Sticker(long id, StickerDesign design, StickerTier tier) {
            this.id = id;
            this.design = design;
            this.tier = tier;
        }

        public String displayName() {
            return design.label + " (" + tier.label + ")";
        }

        public int rarity() {
            return tier.rarity;
        }
    }

    public static final class Knife {
        public long id;
        public KnifeType type;
        public Finish finish;
        public Sticker[] applied = new Sticker[4];

        public Knife() {}

        public Knife(long id, KnifeType type, Finish finish) {
            this.id = id;
            this.type = type;
            this.finish = finish;
        }

        public String displayName() {
            return type.full + " | " + finish.label;
        }

        public int rarity() {
            return finish.rarity;
        }

        public int stickerCount() {
            int n = 0;
            for (Sticker s : applied) if (s != null) n++;
            return n;
        }
    }

    // ------------------------------------------------------------------ cases
    public static final class CaseDef {
        public final String id;
        public final String name;
        public final String desc;
        public final int color;
        public final int price;            // coins to open
        public final KnifeType[] weapons;  // what can drop (null for the sticker capsule)
        public final int[] finishWeights;  // aligned with Finish.values()
        public final int stickerChance;    // 0-100: percent of opens that give a sticker
        public final int[] stickerWeights; // aligned with StickerTier.values()

        CaseDef(String id, String name, String desc, int color, int price, KnifeType[] weapons,
                int[] finishWeights, int stickerChance, int[] stickerWeights) {
            this.id = id;
            this.name = name;
            this.desc = desc;
            this.color = color;
            this.price = price;
            this.weapons = weapons;
            this.finishWeights = finishWeights;
            this.stickerChance = stickerChance;
            this.stickerWeights = stickerWeights;
        }

        public boolean isStickerCapsule() {
            return weapons == null;
        }
    }

    private static final int[] FINISH_STD = {38, 38, 20, 4};
    private static final int[] FINISH_PREMIUM = {20, 20, 38, 22};
    private static final int[] STICKER_STD = {55, 25, 12, 6, 2};
    private static final int[] STICKER_PREMIUM = {10, 25, 30, 22, 13};

    public static final List<CaseDef> CASES = List.of(
            new CaseDef("knives", "Knife Crate",
                    "All knives and mutations: Ruby, Emerald, Black Ice, Iced Out.",
                    0xFFB06CF0, 120, BLADES, FINISH_STD, 0, STICKER_STD),
            new CaseDef("guns", "Guns Crate",
                    "AWP, AK-47, M4 and Negev gun drops.",
                    0xFF4B8BF5, 120, GUNS, FINISH_STD, 0, STICKER_STD),
            new CaseDef("stickers", "Sticker Case",
                    "Stickers only. Titan Holo is the rarest.",
                    0xFF35C4D8, 25, null, FINISH_STD, 100, STICKER_STD)
    );

    public static int cheapestCase() {
        int m = Integer.MAX_VALUE;
        for (CaseDef c : CASES) m = Math.min(m, c.price);
        return m;
    }

    // ------------------------------------------------------------------ rolling
    private static int pickWeighted(int[] weights, Random r) {
        int total = 0;
        for (int w : weights) total += w;
        int roll = r.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) return i;
        }
        return weights.length - 1;
    }

    /** True if this open should give a sticker instead of a weapon. */
    public static boolean rollsSticker(CaseDef c, Random r) {
        return c.stickerChance > 0 && r.nextInt(100) < c.stickerChance;
    }

    public static Knife rollKnife(CaseDef c, Random r) {
        KnifeType type = c.weapons[r.nextInt(c.weapons.length)];
        Finish[] fs = Finish.values();
        Finish f = fs[pickWeighted(c.finishWeights, r)];
        return new Knife(0, type, f);
    }

    public static Sticker rollSticker(CaseDef c, Random r) {
        StickerDesign[] ds = StickerDesign.values();
        StickerTier[] ts = StickerTier.values();
        return new Sticker(0, ds[r.nextInt(ds.length)], ts[pickWeighted(c.stickerWeights, r)]);
    }

    /** One line in the "contents" list of a case. */
    public static final class Odds {
        public final String name;
        public final int rarity;
        public final double percent;

        Odds(String name, int rarity, double percent) {
            this.name = name;
            this.rarity = rarity;
            this.percent = percent;
        }
    }

    public static List<Odds> oddsFor(CaseDef c) {
        List<Odds> out = new ArrayList<>();
        double weaponShare = c.isStickerCapsule() ? 0 : (100 - c.stickerChance);
        if (weaponShare > 0) {
            int total = 0;
            for (int w : c.finishWeights) total += w;
            for (KnifeType k : c.weapons) {
                for (Finish f : Finish.values()) {
                    double p = (weaponShare / c.weapons.length) * c.finishWeights[f.ordinal()] / total;
                    out.add(new Odds(k.full + " | " + f.label, f.rarity, p));
                }
            }
        }
        if (c.stickerChance > 0) {
            int total = 0;
            for (int w : c.stickerWeights) total += w;
            for (StickerTier t : StickerTier.values()) {
                double p = c.stickerChance * (double) c.stickerWeights[t.ordinal()] / total;
                out.add(new Odds("Any sticker - " + t.label, t.rarity, p));
            }
        }
        out.sort(Comparator.comparingInt((Odds o) -> -o.rarity).thenComparing(o -> o.name));
        return out;
    }

    // ------------------------------------------------------------------ sell values
    public static int value(Knife k) {
        return (int) Math.round(k.finish.value * k.type.priceMult);
    }

    public static int value(Sticker s) {
        return s.tier.value;
    }

    // ------------------------------------------------------------------ save data
    public static final int START_COINS = 1000;

    public static final class Save {
        public long coins = START_COINS; // old save files without this field start with START_COINS
        public long nextId = 1;
        public List<Knife> knives = new ArrayList<>();
        public List<Sticker> stickers = new ArrayList<>();
        public Map<String, Long> equipped = new HashMap<>();
    }

    public static final class Store {
        private static Save save;
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

        private Store() {}

        private static Path file() {
            return FabricLoader.getInstance().getConfigDir().resolve("csgocases.json");
        }

        public static Save get() {
            if (save == null) load();
            return save;
        }

        private static void load() {
            Save loaded = null;
            try {
                Path p = file();
                if (Files.exists(p)) {
                    loaded = GSON.fromJson(Files.readString(p, StandardCharsets.UTF_8), Save.class);
                }
            } catch (Exception e) {
                System.err.println("[csgocases] Could not read save file: " + e);
            }
            if (loaded == null) loaded = new Save();
            if (loaded.knives == null) loaded.knives = new ArrayList<>();
            if (loaded.stickers == null) loaded.stickers = new ArrayList<>();
            if (loaded.equipped == null) loaded.equipped = new HashMap<>();
            for (Knife k : loaded.knives) {
                if (k.applied == null || k.applied.length != 4) {
                    Sticker[] fixed = new Sticker[4];
                    if (k.applied != null) {
                        for (int i = 0; i < Math.min(4, k.applied.length); i++) fixed[i] = k.applied[i];
                    }
                    k.applied = fixed;
                }
            }
            save = loaded;
        }

        public static void write() {
            try {
                Files.writeString(file(), GSON.toJson(get()), StandardCharsets.UTF_8);
            } catch (Exception e) {
                System.err.println("[csgocases] Could not write save file: " + e);
            }
        }

        public static long newId() {
            return get().nextId++;
        }

        /** Takes coins if there are enough. */
        public static boolean spend(long amount) {
            Save s = get();
            if (s.coins < amount) return false;
            s.coins -= amount;
            write();
            return true;
        }

        /** Safety net: with nothing to sell and no coins for the cheapest case you would be stuck. */
        public static void ensurePlayable() {
            Save s = get();
            if (s.coins < cheapestCase() && s.knives.isEmpty() && s.stickers.isEmpty()) {
                s.coins = 100;
                write();
            }
        }
    }

    public static boolean isEquipped(Knife k) {
        Long id = Store.get().equipped.get(k.type.name());
        return id != null && id == k.id;
    }

    public static void toggleEquip(Knife k) {
        Save s = Store.get();
        if (isEquipped(k)) s.equipped.remove(k.type.name());
        else s.equipped.put(k.type.name(), k.id);
        Store.write();
    }

    /** Sells every weapon and sticker whose id is in the set. Stickers on sold weapons go back to the inventory. */
    public static int sell(Set<Long> ids) {
        Save s = Store.get();
        int gained = 0;
        for (Iterator<Knife> it = s.knives.iterator(); it.hasNext(); ) {
            Knife k = it.next();
            if (!ids.contains(k.id)) continue;
            gained += value(k);
            for (Sticker st : k.applied) if (st != null) s.stickers.add(st);
            if (isEquipped(k)) s.equipped.remove(k.type.name());
            it.remove();
        }
        for (Iterator<Sticker> it = s.stickers.iterator(); it.hasNext(); ) {
            Sticker st = it.next();
            if (!ids.contains(st.id)) continue;
            gained += value(st);
            it.remove();
        }
        s.coins += gained;
        Store.write();
        return gained;
    }
}
