package io.github.skizos.sbmod.features.pets;

import io.github.skizos.sbmod.SbMod;
import io.github.skizos.sbmod.core.HudOverlay;
import io.github.skizos.sbmod.core.Position;
import io.github.skizos.sbmod.util.SkyblockUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class PetXpOverlay extends HudOverlay {
    /** Line ids, matching the exampleText order in PetCategory. */
    private static final int NAME = 0, XP = 1, XP_PER_HOUR = 2, TOTAL_XP = 3, UNTIL_NEXT = 4, UNTIL_MAX = 5, HELD_ITEM = 6;

    @Override
    public String getName() {
        return "Pet XP";
    }

    @Override
    public Position getPosition() {
        return SbMod.config().pets.position;
    }

    @Override
    public boolean isEnabled() {
        return SbMod.config().pets.overlayEnabled;
    }

    @Override
    public List<String> getExampleLines() {
        return Arrays.asList(
            "§a[Lvl 57] §6Blaze",
            "§bXP: §e123,456§7/§e200,000 §7(61.7%)",
            "§bXP/h: §e45,210",
            "§bUntil next level: §e1h41m");
    }

    @Override
    public List<String> getLines() {
        PetTracker t = PetTracker.INSTANCE;
        if (!t.hasPet()) {
            if (SbMod.config().pets.hideWhenNoPet) return new ArrayList<>();
            List<String> none = new ArrayList<>();
            none.add("§7No pet active");
            return none;
        }
        PetLevels.Rarity rarity = t.getRarity();
        String name = t.getName();
        double total = t.getTotalXp();
        boolean known = total >= 0;
        double rate = t.getXpPerHour();
        PetLevels.Progress p = known ? PetLevels.progress(rarity, name, total) : null;
        int level = t.getLevel();

        List<String> out = new ArrayList<>();
        for (int id : SbMod.config().pets.lines) {
            String line = null;
            switch (id) {
                case NAME:
                    line = "§a[Lvl " + (level > 0 ? level : "?") + "] " + rarity.code() + name;
                    break;
                case XP:
                    if (!known) line = "§bXP: §7open the Pets menu";
                    else if (p.maxed) line = "§bXP: §6MAX LEVEL";
                    else line = "§bXP: §e" + SkyblockUtils.commas(p.current) + "§7/§e" + SkyblockUtils.commas(p.needed)
                        + " §7(" + String.format(Locale.ROOT, "%.1f", p.fraction * 100) + "%)";
                    break;
                case XP_PER_HOUR:
                    line = "§bXP/h: §e" + (rate >= 0 ? SkyblockUtils.commas(rate) : "§7calculating...");
                    break;
                case TOTAL_XP:
                    if (known) line = "§bTotal XP: §e" + SkyblockUtils.commas(total);
                    break;
                case UNTIL_NEXT:
                    if (known && !p.maxed) {
                        line = "§bUntil next level: §e" + eta(p.needed - p.current, rate);
                    }
                    break;
                case UNTIL_MAX:
                    if (known) {
                        double left = PetLevels.totalXpToMax(rarity, name) - total;
                        line = "§bUntil max level: §e" + (left <= 0 ? "§6Done" : eta(left, rate));
                    }
                    break;
                case HELD_ITEM:
                    if (t.getHeldItem() != null) line = "§bHeld Item: §9" + t.getHeldItem();
                    break;
                default:
                    break;
            }
            if (line != null) out.add(line);
        }
        return out;
    }

    private static String eta(double xpLeft, double rate) {
        if (rate <= 0) return "§7?";
        return SkyblockUtils.duration((long) (xpLeft / rate * 3600));
    }
}
