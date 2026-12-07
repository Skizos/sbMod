package io.github.skizos.sbmod.config;

import com.google.gson.annotations.Expose;
import io.github.notenoughupdates.moulconfig.Config;
import io.github.notenoughupdates.moulconfig.annotations.Category;
import io.github.notenoughupdates.moulconfig.common.text.StructuredText;
import io.github.skizos.sbmod.BuildInfo;
import io.github.skizos.sbmod.SbMod;
import io.github.skizos.sbmod.config.categories.AboutCategory;
import io.github.skizos.sbmod.config.categories.GuiCategory;
import io.github.skizos.sbmod.config.categories.PetCategory;
import io.github.skizos.sbmod.config.categories.SkillCategory;
import io.github.skizos.sbmod.core.PositionEditorScreen;
import io.github.skizos.sbmod.updater.AutoUpdater;

/** Root MoulConfig object. Each {@code @Category} field is a tab in the config GUI. */
public class SbModConfig extends Config {
    // Runnable ids for @ConfigEditorButton
    public static final int RUN_EDIT_GUI_LOCATIONS = 0;
    public static final int RUN_CHECK_UPDATE = 1;
    public static final int RUN_INSTALL_UPDATE = 2;

    @Expose
    @Category(name = "About", desc = "Version info and auto updates")
    public AboutCategory about = new AboutCategory();

    @Expose
    @Category(name = "GUI", desc = "Move and toggle on-screen overlays")
    public GuiCategory gui = new GuiCategory();

    @Expose
    @Category(name = "Pets", desc = "Pet XP overlay")
    public PetCategory pets = new PetCategory();

    @Expose
    @Category(name = "Skills", desc = "Skill XP tracker overlay")
    public SkillCategory skills = new SkillCategory();

    @Override
    public StructuredText getTitle() {
        return StructuredText.of("§b" + BuildInfo.MOD_NAME + " §7v" + BuildInfo.VERSION);
    }

    @Override
    public void saveNow() {
        SbMod.configManager.save();
    }

    @Override
    public void executeRunnable(int runnableId) {
        switch (runnableId) {
            case RUN_EDIT_GUI_LOCATIONS -> SbMod.openScreen(new PositionEditorScreen());
            case RUN_CHECK_UPDATE -> AutoUpdater.INSTANCE.checkUpdate(true);
            case RUN_INSTALL_UPDATE -> AutoUpdater.INSTANCE.queueUpdate();
            default -> SbMod.LOGGER.warn("Unknown runnable id {}", runnableId);
        }
    }
}
