package dev.veinminerlite;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Guarda quem desligou o veinminer para si (/veinminer toggle). */
public final class PlayerToggles {
    private static final Gson GSON = new Gson();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("veinminerlite-disabled.json");
    private static final Set<UUID> DISABLED = new HashSet<>();

    private PlayerToggles() {}

    public static synchronized void load() {
        DISABLED.clear();
        if (!Files.exists(PATH)) return;
        try (Reader r = Files.newBufferedReader(PATH)) {
            List<String> ids = GSON.fromJson(r, new TypeToken<List<String>>() {}.getType());
            if (ids != null) {
                for (String s : ids) {
                    try {
                        DISABLED.add(UUID.fromString(s));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            VeinMinerLite.LOGGER.warn("Não consegui ler {}: {}", PATH, e.toString());
        }
    }

    public static synchronized boolean isDisabled(UUID id) {
        return DISABLED.contains(id);
    }

    /** Alterna e devolve true se o veinminer ficou LIGADO para o jogador. */
    public static synchronized boolean toggle(UUID id) {
        boolean nowEnabled;
        if (DISABLED.remove(id)) {
            nowEnabled = true;
        } else {
            DISABLED.add(id);
            nowEnabled = false;
        }
        save();
        return nowEnabled;
    }

    private static void save() {
        List<String> ids = new ArrayList<>();
        for (UUID u : DISABLED) ids.add(u.toString());
        try (Writer w = Files.newBufferedWriter(PATH)) {
            GSON.toJson(ids, w);
        } catch (IOException e) {
            VeinMinerLite.LOGGER.warn("Não consegui salvar {}: {}", PATH, e.toString());
        }
    }
}
