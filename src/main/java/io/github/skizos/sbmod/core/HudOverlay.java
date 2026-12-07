package io.github.skizos.sbmod.core;

import io.github.skizos.sbmod.SbMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/** A movable, scalable text overlay. Subclasses only provide lines. */
public abstract class HudOverlay {
    private static final int PADDING = 2;

    /** Display name in the position editor. */
    public abstract String getName();

    public abstract Position getPosition();

    /** Whether the feature is enabled in config. */
    public abstract boolean isEnabled();

    /** Lines to draw now (§ colour codes allowed), or empty to draw nothing. Called every frame. */
    public abstract List<String> getLines();

    /** Placeholder lines shown in the position editor while there is no real data. */
    public List<String> getExampleLines() {
        return List.of("§7" + getName());
    }

    public int width(List<String> lines) {
        Font font = Minecraft.getInstance().font;
        int w = 0;
        for (String line : lines) w = Math.max(w, font.width(line));
        return w + PADDING * 2;
    }

    public int height(List<String> lines) {
        return lines.size() * (Minecraft.getInstance().font.lineHeight + 1) + PADDING * 2 - 1;
    }

    public void render(GuiGraphicsExtractor g, List<String> lines, boolean editing) {
        if (lines.isEmpty()) return;
        Font font = Minecraft.getInstance().font;
        Position pos = getPosition();
        int w = width(lines), h = height(lines);
        int x = pos.absX(g.guiWidth(), w), y = pos.absY(g.guiHeight(), h);

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(pos.scale, pos.scale);
        if (editing) {
            g.fill(0, 0, w, h, 0x60FFFFFF);
        } else if (SbMod.config().gui.background) {
            g.fill(0, 0, w, h, 0x80000000);
        }
        boolean shadow = SbMod.config().gui.textShadow;
        int ty = PADDING;
        for (String line : lines) {
            g.text(font, line, PADDING, ty, 0xFFFFFFFF, shadow);
            ty += font.lineHeight + 1;
        }
        g.pose().popMatrix();
    }

    /** True when (mouseX, mouseY) is over this overlay as currently laid out. */
    public boolean contains(int screenWidth, int screenHeight, List<String> lines, double mouseX, double mouseY) {
        Position p = getPosition();
        int w = width(lines), h = height(lines);
        int x = p.absX(screenWidth, w), y = p.absY(screenHeight, h);
        return mouseX >= x && mouseX <= x + w * p.scale && mouseY >= y && mouseY <= y + h * p.scale;
    }
}
