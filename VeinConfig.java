package dev.veinminerlite;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Configuração em config/veinminerlite.json. O arquivo é relido automaticamente
 * quando é alterado, então não precisa de comando de reload.
 */
public final class VeinConfig {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("veinminerlite.json");

    private static VeinConfig current = new VeinConfig();
    private static long lastModified = Long.MIN_VALUE;
    private static long lastCheck = 0;

    // ---- opções (nomes no JSON: enabled, require_sneak, max_blocks, ...) ----
    public boolean enabled = true;
    /** Só ativa se o jogador estiver agachado (shift). */
    public boolean requireSneak = true;
    public int maxBlocks = 64;
    /** Distância máxima (por eixo) a partir do bloco quebrado. */
    public int maxDistance = 16;
    /** Considera também os 20 vizinhos diagonais (senão só os 6 adjacentes). */
    public boolean diagonal = true;
    /** Trata deepslate_iron_ore e iron_ore como o mesmo veio. */
    public boolean connectVariants = true;
    public boolean consumeDurability = true;
    public boolean stopBeforeToolBreaks = true;
    public boolean requireCorrectTool = true;
    public boolean allowInCreative = false;
    public List<Group> groups = defaultGroups();

    /** Um grupo liga ferramentas a blocos. Entradas: "minecraft:id" ou "#namespace:tag". */
    public static final class Group {
        public List<String> tools = new ArrayList<>();
        public List<String> blocks = new ArrayList<>();

        public Group() {}

        public Group(List<String> tools, List<String> blocks) {
            this.tools = tools;
            this.blocks = blocks;
        }
    }

    private static List<Group> defaultGroups() {
        List<Group> list = new ArrayList<>();
        list.add(new Group(List.of("#minecraft:pickaxes"), List.of("#c:ores", "minecraft:ancient_debris")));
        list.add(new Group(List.of("#minecraft:axes"), List.of("#minecraft:logs")));
        return list;
    }

    // ---- versão compilada (não vai para o JSON) ----
    private transient List<Compiled> compiled = List.of();

    private record Compiled(Predicate<ItemStack> tool, Predicate<BlockState> block) {}

    /** Devolve true se a ferramenta + bloco estão liberados por algum grupo. */
    public boolean matches(ItemStack tool, BlockState state) {
        for (Compiled c : compiled) {
            if (c.tool().test(tool) && c.block().test(state)) {
                return true;
            }
        }
        return false;
    }

    private void compile() {
        List<Compiled> out = new ArrayList<>();
        for (Group g : groups) {
            if (g == null || g.tools == null || g.blocks == null) continue;
            out.add(new Compiled(toolPredicate(g.tools), blockPredicate(g.blocks)));
        }
        compiled = out;
        if (maxBlocks < 1) maxBlocks = 1;
        if (maxDistance < 1) maxDistance = 1;
    }

    private static Predicate<ItemStack> toolPredicate(List<String> entries) {
        List<Predicate<ItemStack>> list = new ArrayList<>();
        for (String raw : entries) {
            boolean tag = raw.startsWith("#");
            Identifier id = Identifier.tryParse(tag ? raw.substring(1) : raw);
            if (id == null) continue;
            if (tag) {
                TagKey<net.minecraft.world.item.Item> key = TagKey.create(Registries.ITEM, id);
                list.add(stack -> stack.is(key));
            } else {
                list.add(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id));
            }
        }
        return stack -> list.stream().anyMatch(p -> p.test(stack));
    }

    private static Predicate<BlockState> blockPredicate(List<String> entries) {
        List<Predicate<BlockState>> list = new ArrayList<>();
        for (String raw : entries) {
            boolean tag = raw.startsWith("#");
            Identifier id = Identifier.tryParse(tag ? raw.substring(1) : raw);
            if (id == null) continue;
            if (tag) {
                TagKey<net.minecraft.world.level.block.Block> key = TagKey.create(Registries.BLOCK, id);
                list.add(state -> state.is(key));
            } else {
                list.add(state -> BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id));
            }
        }
        return state -> list.stream().anyMatch(p -> p.test(state));
    }

    // ---- carregamento ----

    /** Config atual; relê o arquivo se ele mudou (checa no máximo a cada 2 s). */
    public static synchronized VeinConfig get() {
        long now = System.currentTimeMillis();
        if (now - lastCheck < 2000 && lastModified != Long.MIN_VALUE) {
            return current;
        }
        lastCheck = now;
        try {
            if (!Files.exists(PATH)) {
                VeinConfig fresh = new VeinConfig();
                fresh.compile();
                try (Writer w = Files.newBufferedWriter(PATH)) {
                    GSON.toJson(fresh, w);
                }
                current = fresh;
                lastModified = Files.getLastModifiedTime(PATH).toMillis();
                return current;
            }
            long modified = Files.getLastModifiedTime(PATH).toMillis();
            if (modified != lastModified) {
                try (Reader r = Files.newBufferedReader(PATH)) {
                    VeinConfig loaded = GSON.fromJson(r, VeinConfig.class);
                    if (loaded != null) {
                        loaded.compile();
                        current = loaded;
                    }
                }
                lastModified = modified;
                VeinMinerLite.LOGGER.info("Config do Veinminer Lite carregada.");
            }
        } catch (IOException | RuntimeException e) {
            VeinMinerLite.LOGGER.error("Falha ao ler {}: {} (mantendo a config anterior)", PATH, e.toString());
            lastModified = Long.MAX_VALUE - 1; // evita repetir o erro a cada checagem
            if (current.compiled.isEmpty() && current.groups != null) {
                current.compile();
            }
        }
        return current;
    }
}
