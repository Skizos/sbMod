package io.github.skizos.sbmod.updater;

import io.github.skizos.sbmod.BuildInfo;
import io.github.skizos.sbmod.SbMod;
import io.github.skizos.sbmod.util.ChatUtils;
import moe.nea.libautoupdate.CurrentVersion;
import moe.nea.libautoupdate.GithubReleaseUpdateSource;
import moe.nea.libautoupdate.PotentialUpdate;
import moe.nea.libautoupdate.UpdateContext;
import moe.nea.libautoupdate.UpdateTarget;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Auto updates from GitHub releases using libautoupdate (same library as NEU and SkyHanni).
 *
 * <p>Release flow: bump {@code mod_version} in gradle.properties and push a tag {@code v<version>}.
 * The release workflow builds the jar and attaches it to a GitHub release. Clients compare the
 * latest release tag with {@code v<version>} baked into {@link BuildInfo}.
 *
 * <p>The new jar is downloaded next to the old one and swapped in by a small helper process
 * when Minecraft exits (Windows locks loaded jars, so it cannot be replaced while running).
 */
public final class AutoUpdater {
    public static final AutoUpdater INSTANCE = new AutoUpdater();

    public enum State { NONE, CHECKING, AVAILABLE, DOWNLOADING, DOWNLOADED }

    private final UpdateContext context;
    private volatile State state = State.NONE;
    private volatile PotentialUpdate potentialUpdate;
    private boolean checkedThisSession;

    private AutoUpdater() {
        String[] repo = BuildInfo.UPDATE_REPO.split("/", 2);
        context = new UpdateContext(
            new GithubReleaseUpdateSource(repo[0], repo.length > 1 ? repo[1] : BuildInfo.MOD_ID),
            UpdateTarget.deleteAndSaveInTheSameFolder(AutoUpdater.class),
            CurrentVersion.ofTag("v" + BuildInfo.VERSION),
            BuildInfo.MOD_ID
        );
    }

    /** Remove leftovers from a previous update. Call once at startup. */
    public void cleanup() {
        try {
            context.cleanup();
        } catch (Exception e) {
            SbMod.LOGGER.warn("Updater cleanup failed", e);
        }
    }

    public State state() {
        return state;
    }

    /** Check once per game session, a few seconds after first joining a server. */
    public void onJoinServer() {
        if (checkedThisSession || !SbMod.config().about.autoUpdates) return;
        checkedThisSession = true;
        CompletableFuture.delayedExecutor(5, TimeUnit.SECONDS).execute(() -> checkUpdate(false));
    }

    public void checkUpdate(boolean manual) {
        if (state == State.CHECKING || state == State.DOWNLOADING) return;
        if (state == State.DOWNLOADED) {
            if (manual) ChatUtils.info("An update is already downloaded. Restart Minecraft to apply it.");
            return;
        }
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            if (manual) ChatUtils.info("Updates are disabled in a development environment.");
            return;
        }
        state = State.CHECKING;
        context.checkUpdate(SbMod.config().about.streamName()).whenComplete((update, error) -> {
            if (error != null) {
                state = State.NONE;
                SbMod.LOGGER.error("Update check failed", error);
                if (manual) ChatUtils.error("Update check failed: " + error.getMessage());
                return;
            }
            potentialUpdate = update;
            if (update != null && update.isUpdateAvailable()) {
                state = State.AVAILABLE;
                ChatUtils.clickable(
                    "§aA new version is available: §e" + update.getUpdate().getVersionName() + " §7(click to install)",
                    "§aClick to download the update.\n§7It is applied when you close Minecraft.",
                    "/" + BuildInfo.MOD_ID + " installupdate");
            } else {
                state = State.NONE;
                if (manual) ChatUtils.info("You are on the latest version (§e" + BuildInfo.VERSION + "§7).");
            }
        });
    }

    public void queueUpdate() {
        PotentialUpdate update = potentialUpdate;
        if (state != State.AVAILABLE || update == null) {
            ChatUtils.error("No update available. Use /" + BuildInfo.MOD_ID + " update to check.");
            return;
        }
        state = State.DOWNLOADING;
        ChatUtils.info("Downloading update...");
        CompletableFuture.runAsync(() -> {
            try {
                update.prepareUpdate();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }).whenComplete((ignored, error) -> {
            if (error != null) {
                state = State.AVAILABLE;
                SbMod.LOGGER.error("Update download failed", error);
                ChatUtils.error("Update download failed: " + error.getMessage());
                return;
            }
            Minecraft.getInstance().execute(() -> {
                update.executePreparedUpdate(); // registers the swap-on-exit hook
                state = State.DOWNLOADED;
                ChatUtils.info("§aUpdate downloaded. Restart Minecraft to apply it.");
            });
        });
    }
}
