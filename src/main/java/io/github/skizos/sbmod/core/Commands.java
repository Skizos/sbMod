package io.github.skizos.sbmod.core;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.notenoughupdates.moulconfig.gui.GuiContext;
import io.github.notenoughupdates.moulconfig.gui.GuiElementComponent;
import io.github.notenoughupdates.moulconfig.gui.MoulConfigEditor;
import io.github.notenoughupdates.moulconfig.platform.MoulConfigScreenComponent;
import io.github.skizos.sbmod.BuildInfo;
import io.github.skizos.sbmod.SbMod;
import io.github.skizos.sbmod.config.SbModConfig;
import io.github.skizos.sbmod.features.skills.SkillTracker;
import io.github.skizos.sbmod.updater.AutoUpdater;
import io.github.skizos.sbmod.util.ChatUtils;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

/**
 * /sbmod                 open config
 * /sbmod search <text>   open config filtered by a search
 * /sbmod gui             edit overlay positions
 * /sbmod update          check for updates
 * /sbmod resetskills     reset skill XP session stats
 */
public final class Commands {
    private Commands() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        for (String name : new String[]{BuildInfo.MOD_ID, "sbm"}) {
            dispatcher.register(build(name));
        }
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> build(String name) {
        return literal(name)
            .executes(ctx -> {
                openConfig(null);
                return 1;
            })
            .then(literal("search").then(argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                openConfig(StringArgumentType.getString(ctx, "text"));
                return 1;
            })))
            .then(literal("gui").executes(ctx -> {
                SbMod.openScreen(new PositionEditorScreen());
                return 1;
            }))
            .then(literal("update").executes(ctx -> {
                ChatUtils.info("Checking for updates...");
                AutoUpdater.INSTANCE.checkUpdate(true);
                return 1;
            }))
            .then(literal("installupdate").executes(ctx -> {
                AutoUpdater.INSTANCE.queueUpdate();
                return 1;
            }))
            .then(literal("resetskills").executes(ctx -> {
                SkillTracker.INSTANCE.reset();
                ChatUtils.info("Skill XP session reset.");
                return 1;
            }));
    }

    public static void openConfig(String search) {
        MoulConfigEditor<SbModConfig> editor = new MoulConfigEditor<>(SbMod.configManager.processor());
        if (search != null) editor.search(search);
        SbMod.openScreen(new MoulConfigScreenComponent(Component.empty(), new GuiContext(new GuiElementComponent(editor)), null));
    }
}
