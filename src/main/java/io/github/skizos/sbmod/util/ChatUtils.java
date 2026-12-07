package io.github.skizos.sbmod.util;

import io.github.skizos.sbmod.BuildInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

public final class ChatUtils {
    public static final String PREFIX = "§b[" + BuildInfo.MOD_NAME + "] §r";

    private ChatUtils() {
    }

    public static void info(String message) {
        send(Component.literal(PREFIX + "§7" + message));
    }

    public static void error(String message) {
        send(Component.literal(PREFIX + "§c" + message));
    }

    /** A chat line that runs {@code command} (with leading slash) when clicked. */
    public static void clickable(String message, String hover, String command) {
        MutableComponent c = Component.literal(PREFIX + message);
        c.withStyle(style -> style
            .withClickEvent(new ClickEvent.RunCommand(command))
            .withHoverEvent(new HoverEvent.ShowText(Component.literal(hover))));
        send(c);
    }

    private static void send(Component component) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.sendSystemMessage(component);
        });
    }
}
