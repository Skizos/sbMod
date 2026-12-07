package io.github.skizos.sbmod.config.categories;

import com.google.gson.annotations.Expose;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorButton;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorDropdown;
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption;
import io.github.skizos.sbmod.config.SbModConfig;

public class AboutCategory {
    @Expose
    @ConfigOption(name = "Check for Updates", desc = "Check GitHub for a new version when you join a server.")
    @ConfigEditorBoolean
    public boolean autoUpdates = true;

    @Expose
    @ConfigOption(name = "Update Stream", desc = "§aFull releases§7: stable versions only.\n§ePre-releases§7: also beta versions.")
    @ConfigEditorDropdown(values = {"Full releases", "Pre-releases"})
    public int updateStream = 0;

    @ConfigOption(name = "Check Now", desc = "Check for an update right now.")
    @ConfigEditorButton(runnableId = SbModConfig.RUN_CHECK_UPDATE, buttonText = "Check")
    public transient boolean checkNowButton = false;

    @ConfigOption(name = "Install Update", desc = "Download the update that was found. It is applied when Minecraft closes.")
    @ConfigEditorButton(runnableId = SbModConfig.RUN_INSTALL_UPDATE, buttonText = "Install")
    public transient boolean installButton = false;

    /** libautoupdate stream name for the dropdown choice. */
    public String streamName() {
        return updateStream == 1 ? "pre" : "full";
    }
}
