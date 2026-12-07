package io.github.skizos.sbmod.features.pets;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** SkyBlock pet XP table and level maths. */
public final class PetLevels {
    public enum Rarity {
        COMMON(0, 'f'), UNCOMMON(6, 'a'), RARE(11, '9'), EPIC(16, '5'), LEGENDARY(20, '6'), MYTHIC(20, 'd');

        public final int offset;
        public final char color;

        Rarity(int offset, char color) {
            this.offset = offset;
            this.color = color;
        }

        public String code() {
            return "§" + color;
        }

        /** Rarity for a colour code char, or null if it is not a rarity colour. */
        public static Rarity fromColor(char c) {
            c = Character.toLowerCase(c);
            for (Rarity r : values()) if (r.color == c) return r;
            return null;
        }

        public static Rarity fromName(String name) {
            if (name == null) return null;
            try {
                return valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }

    /** XP needed for each level step, indexed from 0 (level 1 to 2 for a common pet is index 0). */
    private static final int[] XP = {
        100, 110, 120, 130, 145, 160, 175, 190, 210, 230, 250, 275, 300, 330, 360, 400, 440, 490, 540, 600,
        660, 730, 800, 880, 960, 1050, 1150, 1260, 1380, 1510, 1650, 1800, 1960, 2130, 2310, 2500, 2700, 2920,
        3160, 3420, 3700, 4000, 4350, 4750, 5200, 5700, 6300, 7000, 7800, 8700, 9700, 10800, 12000, 13300,
        14700, 16200, 17800, 19500, 21300, 23200, 25200, 27400, 29800, 32400, 35200, 38200, 41400, 44800,
        48400, 52200, 56200, 60400, 64800, 69400, 74200, 79200, 84700, 90700, 97200, 104200, 111700, 119700,
        128200, 137200, 146700, 156700, 167700, 179700, 192700, 206700, 221700, 237700, 254700, 272700,
        291700, 311700, 333700, 357700, 383700, 411700, 441700, 476700, 516700, 561700, 611700, 666700,
        726700, 791700, 861700, 936700, 1016700, 1101700, 1191700, 1286700, 1386700, 1496700, 1616700,
        1746700, 1886700
    };

    private static final int DEFAULT_MAX = 100;
    private static final int XP_PER_LEVEL_ABOVE_100 = 1886700;
    private static final Map<String, Integer> MAX_LEVEL_OVERRIDES = new HashMap<>();

    static {
        MAX_LEVEL_OVERRIDES.put("golden dragon", 200);
    }

    private PetLevels() {
    }

    public static int maxLevel(String petName) {
        if (petName == null) return DEFAULT_MAX;
        Integer o = MAX_LEVEL_OVERRIDES.get(petName.trim().toLowerCase(Locale.ROOT));
        return o != null ? o : DEFAULT_MAX;
    }

    /**
     * XP needed to go from {@code level} to {@code level + 1}. Past level 100 (Golden Dragon)
     * the costs follow NEU's custom table: 0 for 100->101, 5,555 for 101->102, then 1,886,700.
     */
    private static long stepXp(Rarity rarity, int level) {
        if (level == DEFAULT_MAX) return 0;
        if (level == DEFAULT_MAX + 1) return 5_555;
        if (level > DEFAULT_MAX) return XP_PER_LEVEL_ABOVE_100;
        return XP[rarity.offset + level - 1];
    }

    /** Total XP at which the pet reaches {@code level} (level 1 = 0). */
    public static long xpForLevel(Rarity rarity, int level) {
        long total = 0;
        for (int l = 1; l < level; l++) total += stepXp(rarity, l);
        return total;
    }

    public static long totalXpToMax(Rarity rarity, String petName) {
        return xpForLevel(rarity, maxLevel(petName));
    }

    public static int levelFromTotalXp(Rarity rarity, String petName, double totalXp) {
        int max = maxLevel(petName);
        int level = 1;
        double remaining = totalXp;
        while (level < max) {
            long step = stepXp(rarity, level);
            if (remaining < step) break;
            remaining -= step;
            level++;
        }
        return level;
    }

    /** XP into the current level, XP needed for the level, and fraction 0..1 (1 at max). */
    public static final class Progress {
        public final int level;
        public final double current;
        public final double needed;
        public final double fraction;
        public final boolean maxed;

        Progress(int level, double current, double needed, double fraction, boolean maxed) {
            this.level = level;
            this.current = current;
            this.needed = needed;
            this.fraction = fraction;
            this.maxed = maxed;
        }
    }

    public static Progress progress(Rarity rarity, String petName, double totalXp) {
        int level = levelFromTotalXp(rarity, petName, totalXp);
        if (level >= maxLevel(petName)) return new Progress(level, 0, 0, 1, true);
        double current = totalXp - xpForLevel(rarity, level);
        double needed = stepXp(rarity, level);
        return new Progress(level, current, needed, Math.max(0, Math.min(1, current / needed)), false);
    }
}
