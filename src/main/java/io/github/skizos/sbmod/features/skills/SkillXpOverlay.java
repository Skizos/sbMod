package io.github.skizos.sbmod.features.skills;

import io.github.skizos.sbmod.SbMod;
import io.github.skizos.sbmod.core.HudOverlay;
import io.github.skizos.sbmod.core.Position;
import io.github.skizos.sbmod.util.SkyblockUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class SkillXpOverlay extends HudOverlay {
    @Override
    public String getName() {
        return "Skill XP";
    }

    @Override
    public Position getPosition() {
        return SbMod.config().skills.position;
    }

    @Override
    public boolean isEnabled() {
        return SbMod.config().skills.overlayEnabled;
    }

    @Override
    public List<String> getLines() {
        SkillTracker.SkillData d = SkillTracker.INSTANCE.getLastSkill();
        if (d == null) return Collections.emptyList();

        List<String> lines = new ArrayList<String>();
        lines.add("§3" + d.name + " §7(last +" + trim(d.lastGain) + ")");

        if (d.hasXpValues()) {
            lines.add("§bXP: §e" + SkyblockUtils.commas(d.currentXp) + "§7/§e" + SkyblockUtils.commas(d.neededXp)
                    + " §7(" + trim(d.percent) + "%)");
        } else if (d.hasPercent()) {
            lines.add("§bXP: §e" + trim(d.percent) + "%");
        }

        double xph = d.xpPerHour();
        lines.add("§bXP/h: §e" + (xph > 0 ? SkyblockUtils.commas(xph) : "--"));
        lines.add("§bSession: §e" + SkyblockUtils.commas(d.sessionGained));

        if (xph > 0 && d.hasXpValues() && d.neededXp > d.currentXp) {
            long secs = (long) ((d.neededXp - d.currentXp) / xph * 3600.0);
            lines.add("§bTime to level: §e" + SkyblockUtils.duration(secs));
        }
        if (d.isPaused()) lines.add("§7(paused)");
        return lines;
    }

    @Override
    public List<String> getExampleLines() {
        return Arrays.asList(
                "§3Farming §7(last +3.2)",
                "§bXP: §e1,234§7/§e5,000 §7(24.7%)",
                "§bXP/h: §e1,250,000",
                "§bSession: §e48,200",
                "§bTime to level: §e12m4s");
    }

    private static String trim(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.format(java.util.Locale.ROOT, "%.1f", v);
    }
}
