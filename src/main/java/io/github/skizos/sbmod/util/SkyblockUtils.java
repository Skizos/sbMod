package io.github.skizos.sbmod.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class SkyblockUtils {
    private static final DecimalFormat COMMAS = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.ROOT));

    private SkyblockUtils() {
    }

    public static boolean isOnHypixel() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getConnection() == null) return false;
        String brand = mc.getConnection().serverBrand();
        return brand != null && brand.toLowerCase(Locale.ROOT).contains("hypixel");
    }

    /** True when the sidebar scoreboard title says SKYBLOCK. */
    public static boolean isOnSkyblock() {
        if (!isOnHypixel()) return false;
        Objective sidebar = Minecraft.getInstance().level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        if (sidebar == null) return false;
        String title = TextUtils.strip(sidebar.getDisplayName().getString()).toUpperCase(Locale.ROOT);
        return title.contains("SKYBLOCK") || title.contains("SKIBLOCK");
    }

    public static String commas(double value) {
        synchronized (COMMAS) {
            return COMMAS.format(value);
        }
    }

    /** Format a duration like {@code 2d3h}, {@code 1h41m}, {@code 5m13s}. */
    public static String duration(long seconds) {
        if (seconds < 0 || seconds == Long.MAX_VALUE) return "∞";
        long d = seconds / 86400, h = seconds % 86400 / 3600, m = seconds % 3600 / 60, s = seconds % 60;
        if (d > 0) return d + "d" + h + "h";
        if (h > 0) return h + "h" + m + "m";
        if (m > 0) return m + "m" + s + "s";
        return s + "s";
    }

    /** Parse "1,234.5" / "1.2k" / "3M" into a number. Returns NaN on failure. */
    public static double parseNumber(String s) {
        if (s == null) return Double.NaN;
        String t = s.trim().replace(",", "").toLowerCase(Locale.ROOT);
        double mult = 1;
        if (t.endsWith("k")) { mult = 1e3; t = t.substring(0, t.length() - 1); }
        else if (t.endsWith("m")) { mult = 1e6; t = t.substring(0, t.length() - 1); }
        else if (t.endsWith("b")) { mult = 1e9; t = t.substring(0, t.length() - 1); }
        try {
            return Double.parseDouble(t) * mult;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
