package io.github.skizos.sbmod.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.Optional;

public final class TextUtils {
    private static final char[] COLOR_CODES = "0123456789abcdef".toCharArray();

    private TextUtils() {
    }

    /**
     * Convert a component back into legacy "§"-coded text. Hypixel's text arrives as styled
     * components on modern versions; this lets parsing code read colours (e.g. pet rarity) as codes.
     */
    public static String toLegacy(Component component) {
        StringBuilder sb = new StringBuilder();
        component.visit((style, text) -> {
            if (!text.isEmpty()) {
                sb.append(styleCodes(style)).append(text);
            }
            return Optional.empty();
        }, Style.EMPTY);
        return sb.toString();
    }

    private static String styleCodes(Style style) {
        StringBuilder codes = new StringBuilder("§r");
        TextColor color = style.getColor();
        if (color != null) {
            for (char c : COLOR_CODES) {
                TextColor legacy = TextColor.fromLegacyFormat(ChatFormatting.getByCode(c));
                if (legacy != null && legacy.getValue() == color.getValue()) {
                    codes.append('§').append(c);
                    break;
                }
            }
        }
        if (style.isBold()) codes.append("§l");
        if (style.isItalic()) codes.append("§o");
        if (style.isUnderlined()) codes.append("§n");
        if (style.isStrikethrough()) codes.append("§m");
        if (style.isObfuscated()) codes.append("§k");
        return codes.toString();
    }

    /** Remove all "§x" formatting codes. */
    public static String strip(String s) {
        if (s == null) return "";
        String stripped = ChatFormatting.stripFormatting(s);
        return stripped == null ? "" : stripped;
    }
}
