package net.mysterria.titles.domain.storage.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonIOException;
import com.google.gson.JsonSyntaxException;
import net.mysterria.titles.domain.storage.model.StoredPlayerData;
import net.mysterria.titles.domain.title.model.PlayerTitleData;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class JsonPlayerDataStore {

    private final Path dataFolder;
    private final Logger logger;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    // One thread keeps writes in submission order and stops two writes sharing a .tmp file.
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "MysterriaTitles-IO");
        thread.setDaemon(true);
        return thread;
    });

    // Snapshots that did not reach the disk, tried again with the next autosave. IO thread only.
    private final Map<UUID, PlayerTitleData> failed = new HashMap<>();

    public JsonPlayerDataStore(Path dataFolder, Logger logger) {
        this.dataFolder = dataFolder;
        this.logger = logger;
        try {
            Files.createDirectories(dataFolder);
        } catch (IOException e) {
            logger.severe("Could not create player data folder: " + e.getMessage());
        }
    }

    public CompletableFuture<PlayerTitleData> read(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> readSync(uuid), executor);
    }

    private PlayerTitleData readSync(UUID uuid) {
        PlayerTitleData unsaved = failed.get(uuid);
        if (unsaved != null) {
            return unsaved.snapshot();
        }
        Path file = pathFor(uuid);
        if (!Files.exists(file)) {
            return new PlayerTitleData(uuid);
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            StoredPlayerData stored = gson.fromJson(reader, StoredPlayerData.class);
            if (stored == null) {
                return new PlayerTitleData(uuid);
            }
            Set<String> unlocked = stored.getUnlocked() != null ? new HashSet<>(stored.getUnlocked()) : new HashSet<>();
            Map<String, Integer> progress = stored.getProgress() != null ? new HashMap<>(stored.getProgress()) : new HashMap<>();
            return new PlayerTitleData(uuid, unlocked, stored.getActiveTitle(), progress);
        } catch (IOException | JsonSyntaxException e) {
            logger.warning("Corrupt player data for " + uuid + ": " + e.getMessage());
            backupCorruptFile(file);
            return new PlayerTitleData(uuid);
        }
    }

    private void backupCorruptFile(Path file) {
        try {
            Path backup = file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis());
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
        }
    }

    public CompletableFuture<Void> write(PlayerTitleData data) {
        return CompletableFuture.runAsync(() -> writeSync(data), executor);
    }

    private void writeSync(PlayerTitleData data) {
        Path file = pathFor(data.getUuid());
        StoredPlayerData stored = new StoredPlayerData(
                data.getUuid().toString(),
                data.getActiveTitle().orElse(null),
                data.getUnlockedTitles(),
                data.getProgressSnapshot(),
                System.currentTimeMillis()
        );
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            // Closed before the move: until then a full disk or a crash leaves the old file as it was.
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                gson.toJson(stored, writer);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            failed.remove(data.getUuid());
        } catch (IOException | JsonIOException e) {
            failed.put(data.getUuid(), data);
            logger.warning("Failed to write player data for " + data.getUuid() + ", trying again with the next autosave: " + e.getMessage());
        }
    }

    public CompletableFuture<Void> writeAll(Collection<PlayerTitleData> data) {
        return CompletableFuture.runAsync(() -> {
            for (PlayerTitleData unsaved : List.copyOf(failed.values())) {
                writeSync(unsaved);
            }
            for (PlayerTitleData d : data) {
                writeSync(d);
            }
        }, executor);
    }

    private Path pathFor(UUID uuid) {
        return dataFolder.resolve(uuid + ".json");
    }

    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                logger.warning("Player data writes still pending at shutdown.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
