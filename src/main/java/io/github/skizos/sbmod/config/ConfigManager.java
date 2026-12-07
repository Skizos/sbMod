package io.github.skizos.sbmod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.notenoughupdates.moulconfig.processor.ConfigProcessorDriver;
import io.github.notenoughupdates.moulconfig.processor.MoulConfigProcessor;
import io.github.skizos.sbmod.SbMod;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Loads/saves {@link SbModConfig} as JSON and builds the MoulConfig processor for the GUI. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder()
        .excludeFieldsWithoutExposeAnnotation()
        .setPrettyPrinting()
        .create();

    private final Path file;
    private SbModConfig config = new SbModConfig();
    private MoulConfigProcessor<SbModConfig> processor;
    private volatile boolean dirty;

    public ConfigManager(Path file) {
        this.file = file;
    }

    public SbModConfig config() {
        return config;
    }

    public void load() {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                SbModConfig loaded = GSON.fromJson(reader, SbModConfig.class);
                if (loaded != null) config = loaded;
            } catch (Exception e) {
                SbMod.LOGGER.error("Failed to load config, backing it up and using defaults", e);
                try {
                    Files.copy(file, file.resolveSibling("config.json.broken"), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                }
            }
        }
        processor = null;
        save();
    }

    /** The processed config tree for the MoulConfig editor (built lazily, once). */
    public MoulConfigProcessor<SbModConfig> processor() {
        if (processor == null) {
            MoulConfigProcessor<SbModConfig> p = MoulConfigProcessor.withDefaults(config);
            new ConfigProcessorDriver(p).processConfig(config);
            processor = p;
        }
        return processor;
    }

    /** Ask for a save soon (batched by {@link #tick()}). Cheap to call often. */
    public void markDirty() {
        dirty = true;
    }

    private int ticks;

    /** Call every client tick: writes the file at most every 10 seconds when something changed. */
    public void tick() {
        if (++ticks < 200) return;
        ticks = 0;
        if (dirty) save();
    }

    public synchronized void save() {
        dirty = false;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(config, writer);
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            SbMod.LOGGER.error("Failed to save config", e);
        }
    }
}
