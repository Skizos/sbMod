package io.github.skizos.sbmod.features.skills;

import io.github.skizos.sbmod.SbMod;
import io.github.skizos.sbmod.util.SkyblockUtils;
import io.github.skizos.sbmod.util.TextUtils;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads skill XP gains from the action bar and keeps per-skill session stats. */
public class SkillTracker {
    public static final SkillTracker INSTANCE = new SkillTracker();

    private static final Pattern GAIN = Pattern.compile("\\+([\\d,.]+) ([A-Za-z]+) \\((.+?)\\)");

    /** Per-skill tracked data. */
    public static class SkillData {
        public final String name;
        public double lastGain;
        public double currentXp = Double.NaN;
        public double neededXp = Double.NaN;
        public double percent = Double.NaN;
        public double sessionGained;
        public long activeMillis;
        public long lastGainTime;

        SkillData(String name) {
            this.name = name;
        }

        public boolean hasXpValues() {
            return !Double.isNaN(currentXp) && !Double.isNaN(neededXp) && neededXp > 0;
        }

        public boolean hasPercent() {
            return !Double.isNaN(percent);
        }

        public boolean isPaused() {
            long pauseMs = SbMod.config().skills.pauseAfterSeconds * 1000L;
            return System.currentTimeMillis() - lastGainTime > pauseMs;
        }

        /** XP per hour over the active (unpaused) time, or 0 if not enough data yet. */
        public double xpPerHour() {
            if (activeMillis <= 0) return 0;
            return sessionGained / (activeMillis / 3600000.0);
        }
    }

    private final Map<String, SkillData> skills = new HashMap<String, SkillData>();
    private SkillData lastSkill;

    private SkillTracker() {
    }

    /** Action bar message (where Hypixel shows "+3.2 Farming (1,234/5,000)"). */
    public void onActionBar(Component message) {
        String text = TextUtils.strip(message.getString());
        Matcher m = GAIN.matcher(text);
        if (!m.find()) return;

        double gain = SkyblockUtils.parseNumber(m.group(1));
        if (Double.isNaN(gain) || gain <= 0) return;
        String name = m.group(2);
        String detail = m.group(3).trim();

        SkillData data = skills.get(name);
        if (data == null) {
            data = new SkillData(name);
            skills.put(name, data);
        }

        long now = System.currentTimeMillis();
        long pauseMs = SbMod.config().skills.pauseAfterSeconds * 1000L;
        if (data.lastGainTime > 0) {
            long delta = now - data.lastGainTime;
            if (delta <= pauseMs) data.activeMillis += delta;
        }
        data.lastGainTime = now;
        data.lastGain = gain;
        data.sessionGained += gain;

        if (detail.endsWith("%")) {
            double p = SkyblockUtils.parseNumber(detail.substring(0, detail.length() - 1));
            if (!Double.isNaN(p)) {
                data.percent = p;
                data.currentXp = Double.NaN;
                data.neededXp = Double.NaN;
            }
        } else {
            int slash = detail.indexOf('/');
            if (slash > 0) {
                double cur = SkyblockUtils.parseNumber(detail.substring(0, slash));
                double need = SkyblockUtils.parseNumber(detail.substring(slash + 1));
                if (!Double.isNaN(cur) && !Double.isNaN(need) && need > 0) {
                    data.currentXp = cur;
                    data.neededXp = need;
                    data.percent = cur / need * 100.0;
                }
            }
        }
        lastSkill = data;
    }

    /** The most recently trained skill, or null if nothing has been tracked. */
    public SkillData getLastSkill() {
        return lastSkill;
    }

    /** Clears all session data. */
    public void reset() {
        skills.clear();
        lastSkill = null;
    }
}
