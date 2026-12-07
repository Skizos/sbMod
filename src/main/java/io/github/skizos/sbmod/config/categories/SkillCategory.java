package io.github.skizos.sbmod.config.categories;

import com.google.gson.annotations.Expose;
import io.github.skizos.sbmod.core.Position;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorSlider;
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption;

public class SkillCategory {
    @Expose
    @ConfigOption(name = "Skill XP Overlay", desc = "Track skill XP gained (read from the action bar) and XP/hour.")
    @ConfigEditorBoolean
    public boolean overlayEnabled = true;

    @Expose
    @ConfigOption(name = "Pause After", desc = "Pause the XP/hour timer after this many seconds without gaining XP.")
    @ConfigEditorSlider(minValue = 10, maxValue = 300, minStep = 10)
    public int pauseAfterSeconds = 60;

    @Expose
    public Position position = new Position(10, 120);
}
