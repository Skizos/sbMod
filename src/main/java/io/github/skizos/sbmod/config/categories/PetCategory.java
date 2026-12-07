package io.github.skizos.sbmod.config.categories;

import com.google.gson.annotations.Expose;
import io.github.skizos.sbmod.core.Position;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorDraggableList;
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PetCategory {
    @Expose
    @ConfigOption(name = "Pet XP Overlay", desc = "Show your active pet, its level progress and XP rate on screen.")
    @ConfigEditorBoolean
    public boolean overlayEnabled = true;

    // Indices into PetXpOverlay.LINES. Keep in sync with exampleText below.
    @Expose
    @ConfigOption(name = "Overlay Lines", desc = "§eDrag text to change the order of the overlay.\n§7Equip a pet to show the overlay.")
    @ConfigEditorDraggableList(exampleText = {
        "§a[Lvl 57] §6Blaze",
        "§bXP: §e123,456§7/§e200,000 §7(61.7%)",
        "§bXP/h: §e45,210",
        "§bTotal XP: §e5,623,910",
        "§bUntil next level: §e1h41m",
        "§bUntil max level: §e2d3h",
        "§bHeld Item: §9Mining Exp Boost",
    })
    public List<Integer> lines = new ArrayList<>(Arrays.asList(0, 1, 2, 4, 6));

    @Expose
    @ConfigOption(name = "Hide When No Pet", desc = "Hide the overlay if no active pet is known.")
    @ConfigEditorBoolean
    public boolean hideWhenNoPet = true;

    @Expose
    @ConfigOption(name = "Level Up Message", desc = "Show a title on screen when your pet levels up.")
    @ConfigEditorBoolean
    public boolean levelUpTitle = true;

    @Expose
    public Position position = new Position(10, 60);

    /** Persisted tracker state (last known pet) so the overlay survives restarts. */
    @Expose
    public String lastPetName = null;
    @Expose
    public String lastPetRarity = null;
    @Expose
    public double lastPetTotalXp = -1;
    @Expose
    public String lastPetHeldItem = null;
}
