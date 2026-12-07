package io.github.skizos.sbmod.core;

import io.github.skizos.sbmod.SbMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Drag overlays to move them, scroll over one to scale it, right click to reset it. */
public class PositionEditorScreen extends Screen {
    private HudOverlay dragging;
    private double grabX, grabY;

    public PositionEditorScreen() {
        super(Component.literal("Edit GUI Locations"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        for (HudOverlay overlay : OverlayManager.INSTANCE.overlays()) {
            if (overlay.isEnabled()) overlay.render(g, lines(overlay), true);
        }
        g.centeredText(font, "§eDrag to move · Scroll to scale · Right click to reset", width / 2, 8, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        HudOverlay hovered = overlayAt(event.x(), event.y());
        if (hovered == null) return super.mouseClicked(event, doubleClick);
        if (event.button() == 1) {
            hovered.getPosition().reset();
            return true;
        }
        if (event.button() == 0) {
            List<String> lines = lines(hovered);
            Position p = hovered.getPosition();
            dragging = hovered;
            grabX = event.x() - p.absX(width, hovered.width(lines));
            grabY = event.y() - p.absY(height, hovered.height(lines));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        List<String> lines = lines(dragging);
        dragging.getPosition().setAbs(width, height, (int) (event.x() - grabX), (int) (event.y() - grabY),
            dragging.width(lines), dragging.height(lines));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        HudOverlay hovered = overlayAt(mouseX, mouseY);
        if (hovered == null || vertical == 0) return false;
        Position p = hovered.getPosition();
        p.scale = Math.max(0.5f, Math.min(4f, Math.round((p.scale + (vertical > 0 ? 0.1f : -0.1f)) * 10) / 10f));
        return true;
    }

    @Override
    public void removed() {
        SbMod.configManager.save();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private HudOverlay overlayAt(double mouseX, double mouseY) {
        List<HudOverlay> list = OverlayManager.INSTANCE.overlays();
        for (int i = list.size() - 1; i >= 0; i--) {
            HudOverlay o = list.get(i);
            if (o.isEnabled() && o.contains(width, height, lines(o), mouseX, mouseY)) return o;
        }
        return null;
    }

    private static List<String> lines(HudOverlay overlay) {
        List<String> real = overlay.getLines();
        return real.isEmpty() ? overlay.getExampleLines() : real;
    }
}
