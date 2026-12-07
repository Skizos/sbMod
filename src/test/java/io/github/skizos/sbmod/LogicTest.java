package io.github.skizos.sbmod;

import io.github.skizos.sbmod.config.ConfigManager;
import io.github.skizos.sbmod.features.pets.PetLevels;
import io.github.skizos.sbmod.features.pets.PetLevels.Rarity;
import io.github.skizos.sbmod.features.pets.PetTracker;
import io.github.skizos.sbmod.features.skills.SkillTracker;
import io.github.skizos.sbmod.util.SkyblockUtils;
import io.github.skizos.sbmod.util.TextUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LogicTest {
    @TempDir
    static Path dir;

    @BeforeAll
    static void setUp() {
        SbMod.configManager = new ConfigManager(dir.resolve("config.json"));
    }

    @Test
    void petXpTotalsMatchHypixel() {
        // Known max-level totals from the SkyBlock wiki.
        assertEquals(5_624_785, PetLevels.totalXpToMax(Rarity.COMMON, "Rock"));
        assertEquals(25_353_230, PetLevels.totalXpToMax(Rarity.LEGENDARY, "Blaze"));
        assertEquals(210_255_385, PetLevels.totalXpToMax(Rarity.LEGENDARY, "Golden Dragon"));
        assertEquals(100, PetLevels.levelFromTotalXp(Rarity.LEGENDARY, "Blaze", 30_000_000));
        assertEquals(1, PetLevels.levelFromTotalXp(Rarity.LEGENDARY, "Blaze", 0));
        // Legendary level 1 -> 2 costs 660 XP.
        assertEquals(2, PetLevels.levelFromTotalXp(Rarity.LEGENDARY, "Blaze", 660));
        PetLevels.Progress p = PetLevels.progress(Rarity.LEGENDARY, "Blaze", 1000);
        assertEquals(2, p.level);
        assertEquals(340, p.current, 1e-9);
        assertEquals(730, p.needed, 1e-9);
    }

    @Test
    void numberParsingAndFormatting() {
        assertEquals(1234.5, SkyblockUtils.parseNumber("1,234.5"), 1e-9);
        assertEquals(2_700, SkyblockUtils.parseNumber("2.7k"), 1e-9);
        assertEquals(3_000_000, SkyblockUtils.parseNumber("3M"), 1e-9);
        assertTrue(Double.isNaN(SkyblockUtils.parseNumber("abc")));
        assertEquals("1,234,567", SkyblockUtils.commas(1_234_567));
        assertEquals("2d3h", SkyblockUtils.duration(2 * 86400 + 3 * 3600 + 59));
        assertEquals("5m13s", SkyblockUtils.duration(313));
    }

    @Test
    void componentToLegacyKeepsColours() {
        Component c = Component.literal("You summoned your ")
            .withStyle(ChatFormatting.GREEN)
            .append(Component.literal("Blaze").withStyle(ChatFormatting.GOLD))
            .append(Component.literal("!").withStyle(ChatFormatting.GREEN));
        String legacy = TextUtils.toLegacy(c);
        assertTrue(legacy.contains("§6Blaze"), legacy);
        assertEquals("You summoned your Blaze!", TextUtils.strip(legacy));
    }

    @Test
    void skillTrackerReadsActionBar() {
        SkillTracker t = SkillTracker.INSTANCE;
        t.reset();
        t.onActionBar(Component.literal("§c1500/1500❤     §3+3.2 Farming (1,234.5/5,000)     §b500/500✎ Mana"));
        SkillTracker.SkillData d = t.getLastSkill();
        assertNotNull(d);
        assertEquals("Farming", d.name);
        assertEquals(3.2, d.lastGain, 1e-9);
        assertEquals(1234.5, d.currentXp, 1e-9);
        assertEquals(5000, d.neededXp, 1e-9);

        t.onActionBar(Component.literal("+12 Mining (45.6%)"));
        assertEquals("Mining", t.getLastSkill().name);
        assertEquals(45.6, t.getLastSkill().percent, 1e-9);
        assertFalse(t.getLastSkill().hasXpValues());
    }

    @Test
    void petTrackerReadsChat() {
        PetTracker t = PetTracker.INSTANCE;
        t.onChat(Component.literal("You summoned your ").withStyle(ChatFormatting.GREEN)
            .append(Component.literal("Blaze").withStyle(ChatFormatting.GOLD))
            .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
        assertTrue(t.hasPet());
        assertEquals("Blaze", t.getName());
        assertEquals(Rarity.LEGENDARY, t.getRarity());

        t.onChat(Component.literal("Autopet equipped your ").withStyle(ChatFormatting.GREEN)
            .append(Component.literal("[Lvl 57] ").withStyle(ChatFormatting.GRAY))
            .append(Component.literal("Rock").withStyle(ChatFormatting.DARK_PURPLE))
            .append(Component.literal("! VIEW RULE").withStyle(ChatFormatting.GREEN)));
        assertEquals("Rock", t.getName());
        assertEquals(Rarity.EPIC, t.getRarity());
        assertEquals(57, t.getLevel());

        t.onChat(Component.literal("You despawned your Rock!"));
        assertFalse(t.hasPet());
    }
}
