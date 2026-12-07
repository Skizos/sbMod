package io.github.skizos.sbmod.config.categories;

import com.google.gson.annotations.Expose;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorButton;
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption;
import io.github.skizos.sbmod.config.SbModConfig;

public class GuiCategory {
    @ConfigOption(name = "Edit GUI Locations", desc = "Drag overlays to move them. Scroll to scale. Right click to reset.")
    @ConfigEditorButton(runnableId = SbModConfig.RUN_EDIT_GUI_LOCATIONS, buttonText = "Edit")
    public transient boolean editButton = false;

    @Expose
    @ConfigOption(name = "Only on SkyBlock", desc = "Hide all overlays when you are not on Hypixel SkyBlock.")
    @ConfigEditorBoolean
    public boolean onlyOnSkyblock = true;

    @Expose
    @ConfigOption(name = "Text Shadow", desc = "Draw overlay text with a shadow.")
    @ConfigEditorBoolean
    public boolean textShadow = true;

    @Expose
    @ConfigOption(name = "Background", desc = "Draw a translucent background behind overlays.")
    @ConfigEditorBoolean
    public boolean background = false;
}
