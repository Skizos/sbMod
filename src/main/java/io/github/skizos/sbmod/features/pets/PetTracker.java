package io.github.skizos.sbmod.features.pets;

import io.github.skizos.sbmod.SbMod;
import io.github.skizos.sbmod.config.categories.PetCategory;
import io.github.skizos.sbmod.util.SkyblockUtils;
import io.github.skizos.sbmod.util.TextUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tracks the active pet from chat messages and the Pets menu. */
public class PetTracker {
    public static final PetTracker INSTANCE = new PetTracker();

    private static final Pattern SUMMON = Pattern.compile("^You summoned your (.+)!$");
    private static final Pattern DESPAWN = Pattern.compile("^You despawned your (.+)!$");
    private static final Pattern AUTOPET = Pattern.compile("^Autopet equipped your \\[Lvl (\\d+)] (.+?)! VIEW RULE$");
    private static final Pattern LEVEL_UP = Pattern.compile("^Your (.+) leveled up to level (\\d+)!$");
    private static final Pattern MENU_NAME = Pattern.compile("^\\[Lvl (\\d+)] (.+)$");
    private static final Pattern PROGRESS = Pattern.compile("Progress to Level (\\d+)");
    private static final Pattern CUR_NEEDED = Pattern.compile("([\\d,.]+[kKmMbB]?)/([\\d,.]+[kKmMbB]?)");
    private static final Pattern TOTAL_XP = Pattern.compile("Total XP: ([\\d,.]+[kKmMbB]?)");
    private static final Pattern COLOR_BEFORE_LEVEL = Pattern.compile("]\\s*§([0-9a-fA-F])");

    private static final long MENU_READ_INTERVAL_MS = 1000;
    private static final long MIN_RATE_WINDOW_MS = 60_000;

    private String name;
    private PetLevels.Rarity rarity;
    private int level = -1;
    private double totalXp = -1;
    private String heldItem;

    private long baselineTime;
    private double baselineXp = -1;
    private double xpPerHour = -1;

    private long lastMenuRead;
    private boolean loaded;

    private PetTracker() {
    }

    // ---- state accessors for the overlay ----

    public boolean hasPet() {
        if (!loaded) {
            loaded = true;
            loadFromConfig();
        }
        return name != null;
    }

    public String getName() {
        return name;
    }

    public PetLevels.Rarity getRarity() {
        return rarity != null ? rarity : PetLevels.Rarity.COMMON;
    }

    public int getLevel() {
        if (totalXp >= 0) return PetLevels.levelFromTotalXp(getRarity(), name, totalXp);
        return level;
    }

    /** Total XP, or -1 when unknown. */
    public double getTotalXp() {
        return totalXp;
    }

    public String getHeldItem() {
        return heldItem;
    }

    /** Estimated XP per hour, or -1 when there is not enough data yet. */
    public double getXpPerHour() {
        return xpPerHour;
    }

    // ---- events ----

    /** Normal (non action bar) chat message. */
    public void onChat(Component message) {
        String formatted = TextUtils.toLegacy(message);
        String plain = TextUtils.strip(formatted).trim();

        Matcher m = AUTOPET.matcher(plain);
        if (m.find()) {
            setPet(m.group(2), rarityBefore(formatted, m.group(2)), Integer.parseInt(m.group(1)));
            return;
        }
        m = SUMMON.matcher(plain);
        if (m.find()) {
            setPet(m.group(1), rarityBefore(formatted, m.group(1)), -1);
            return;
        }
        m = DESPAWN.matcher(plain);
        if (m.find()) {
            clearPet();
            return;
        }
        m = LEVEL_UP.matcher(plain);
        if (m.find()) {
            onLevelUp(m.group(1), Integer.parseInt(m.group(2)), rarityBefore(formatted, m.group(1)));
        }
    }

    /** Called every client tick: reads the active pet from the Pets menu while it is open. */
    public void onTick(Minecraft mc) {
        if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)) return;
        long now = System.currentTimeMillis();
        if (now - lastMenuRead < MENU_READ_INTERVAL_MS) return;
        String title = TextUtils.strip(screen.getTitle().getString());
        if (!title.startsWith("Pets")) return;
        lastMenuRead = now;

        for (Slot slot : screen.getMenu().slots) {
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;
            List<String> lore = getLore(stack);
            if (!containsLine(lore, "Click to despawn!")) continue;
            readActivePet(TextUtils.toLegacy(stack.getHoverName()), lore);
            return;
        }
    }

    // ---- internals ----

    private void readActivePet(String displayName, List<String> lore) {
        String plainName = TextUtils.strip(displayName).trim();
        Matcher m = MENU_NAME.matcher(plainName);
        if (!m.find()) return;
        int menuLevel = Integer.parseInt(m.group(1));
        String petName = m.group(2).trim();
        Matcher cm = COLOR_BEFORE_LEVEL.matcher(displayName);
        PetLevels.Rarity r = cm.find() ? PetLevels.Rarity.fromColor(cm.group(1).charAt(0)) : null;
        if (r == null) r = rarity != null ? rarity : PetLevels.Rarity.COMMON;

        if (!petName.equals(name)) setPet(petName, r, menuLevel);
        else rarity = r;

        double xp = -1;
        String held = null;
        boolean sawHeld = false;
        for (int i = 0; i < lore.size(); i++) {
            String line = TextUtils.strip(lore.get(i)).trim();
            if (line.startsWith("Held Item:")) {
                held = line.substring("Held Item:".length()).trim();
                sawHeld = true;
                continue;
            }
            Matcher tm = TOTAL_XP.matcher(line);
            if (tm.find()) {
                double v = SkyblockUtils.parseNumber(tm.group(1));
                if (!Double.isNaN(v)) xp = v;
                continue;
            }
            Matcher pm = PROGRESS.matcher(line);
            if (pm.find() && xp < 0) {
                int next = Integer.parseInt(pm.group(1));
                // The progress numbers sit on one of the next few lines.
                for (int j = i + 1; j < Math.min(lore.size(), i + 4); j++) {
                    Matcher nm = CUR_NEEDED.matcher(TextUtils.strip(lore.get(j)));
                    if (nm.find()) {
                        double cur = SkyblockUtils.parseNumber(nm.group(1));
                        if (!Double.isNaN(cur)) xp = PetLevels.xpForLevel(getRarity(), next - 1) + cur;
                        break;
                    }
                }
            }
        }
        heldItem = sawHeld ? held : null;
        if (xp >= 0) recordXp(xp, System.currentTimeMillis());
        else level = menuLevel;
        persist();
    }

    private void onLevelUp(String petName, int newLevel, PetLevels.Rarity r) {
        if (name == null || !name.equals(petName)) setPet(petName, r, newLevel);
        level = newLevel;
        recordXp(PetLevels.xpForLevel(getRarity(), newLevel), System.currentTimeMillis());
        persist();
        if (SbMod.config().pets.levelUpTitle) {
            Minecraft mc = Minecraft.getInstance();
            mc.gui.hud.setTimes(5, 40, 10);
            mc.gui.hud.setTitle(Component.literal(getRarity().code() + petName + " §ais now level §e" + newLevel + "§a!"));
        }
    }

    private void setPet(String petName, PetLevels.Rarity r, int knownLevel) {
        boolean same = petName.equals(name);
        name = petName;
        if (r != null) rarity = r;
        else if (rarity == null) rarity = PetLevels.Rarity.COMMON;
        if (!same) {
            totalXp = -1;
            heldItem = null;
            resetRate();
        }
        if (knownLevel > 0) {
            level = knownLevel;
            if (totalXp >= 0 && PetLevels.levelFromTotalXp(getRarity(), name, totalXp) != knownLevel) {
                totalXp = -1;
                resetRate();
            }
        } else if (!same) {
            level = -1;
        }
        persist();
    }

    private void clearPet() {
        name = null;
        rarity = null;
        level = -1;
        totalXp = -1;
        heldItem = null;
        resetRate();
        persist();
    }

    private void resetRate() {
        baselineXp = -1;
        baselineTime = 0;
        xpPerHour = -1;
    }

    private void recordXp(double xp, long now) {
        if (totalXp >= 0 && xp == totalXp) return;
        if (baselineXp < 0 || xp < baselineXp) {
            baselineXp = xp;
            baselineTime = now;
            xpPerHour = -1;
        } else if (now - baselineTime >= MIN_RATE_WINDOW_MS && xp > baselineXp) {
            xpPerHour = (xp - baselineXp) / ((now - baselineTime) / 3_600_000.0);
        }
        totalXp = xp;
        level = PetLevels.levelFromTotalXp(getRarity(), name, xp);
    }

    /** Load the last known pet from config (call after config load; safe to call repeatedly). */
    public void loadFromConfig() {
        PetCategory c = SbMod.config().pets;
        if (name != null || c.lastPetName == null) return;
        name = c.lastPetName;
        rarity = PetLevels.Rarity.fromName(c.lastPetRarity);
        if (rarity == null) rarity = PetLevels.Rarity.COMMON;
        totalXp = c.lastPetTotalXp;
        heldItem = c.lastPetHeldItem;
        if (totalXp >= 0) level = PetLevels.levelFromTotalXp(rarity, name, totalXp);
    }

    private void persist() {
        PetCategory c = SbMod.config().pets;
        c.lastPetName = name;
        c.lastPetRarity = rarity == null ? null : rarity.name();
        c.lastPetTotalXp = totalXp;
        c.lastPetHeldItem = heldItem;
        SbMod.configManager.markDirty();
    }

    private static PetLevels.Rarity rarityBefore(String formatted, String petName) {
        int idx = formatted.indexOf(petName);
        while (idx > 0) {
            // Walk back over the colour codes directly preceding the name.
            int p = idx;
            while (p >= 2 && formatted.charAt(p - 2) == '§') {
                PetLevels.Rarity r = PetLevels.Rarity.fromColor(formatted.charAt(p - 1));
                if (r != null) return r;
                p -= 2;
            }
            idx = formatted.indexOf(petName, idx + 1);
        }
        return null;
    }

    private static List<String> getLore(ItemStack stack) {
        List<String> out = new ArrayList<>();
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return out;
        for (Component line : lore.lines()) out.add(TextUtils.toLegacy(line));
        return out;
    }

    private static boolean containsLine(List<String> lore, String text) {
        for (String l : lore) if (TextUtils.strip(l).contains(text)) return true;
        return false;
    }
}
