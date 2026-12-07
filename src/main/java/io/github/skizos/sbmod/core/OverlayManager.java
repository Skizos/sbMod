package io.github.skizos.sbmod.core;

import io.github.skizos.sbmod.SbMod;
import io.github.skizos.sbmod.util.SkyblockUtils;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Holds all overlays and draws them as one Fabric HUD element. */
public final class OverlayManager {
    public static final OverlayManager INSTANCE = new OverlayManager();

    private final List<HudOverlay> overlays = new ArrayList<>();

    private OverlayManager() {
    }

    public void add(HudOverlay overlay) {
        overlays.add(overlay);
    }

    public List<HudOverlay> overlays() {
        return Collections.unmodifiableList(overlays);
    }

    public void render(GuiGraphicsExtractor g, DeltaTracker tickCounter) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof PositionEditorScreen) return; // the editor draws them itself
        if (SbMod.config().gui.onlyOnSkyblock && !SkyblockUtils.isOnSkyblock()) return;
        for (HudOverlay overlay : overlays) {
            if (!overlay.isEnabled()) continue;
            try {
                overlay.render(g, overlay.getLines(), false);
            } catch (Exception e) {
                SbMod.LOGGER.error("Overlay {} failed to render", overlay.getName(), e);
            }
        }
    }
}
