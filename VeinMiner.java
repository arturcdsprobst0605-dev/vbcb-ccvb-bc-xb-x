package dev.veinminerlite;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Lógica principal: depois que um bloco é quebrado, quebra os vizinhos iguais. */
public final class VeinMiner {
    /** Evita recursão: destroyBlock() dispara o mesmo evento de novo. */
    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

    private VeinMiner() {}

    public static void register() {
        PlayerBlockBreakEvents.AFTER.register(VeinMiner::onBreak);
    }

    private static void onBreak(Level level, Player player, BlockPos origin, BlockState state, BlockEntity blockEntity) {
        if (ACTIVE.get()) return;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel)) return;
        if (blockEntity != null) return; // nunca em blocos com inventário/dados

        VeinConfig cfg = VeinConfig.get();
        if (!cfg.enabled || PlayerToggles.isDisabled(sp.getUUID())) return;
        if (cfg.requireSneak && !sp.isShiftKeyDown()) return;
        if (sp.isCreative() && !cfg.allowInCreative) return;

        ItemStack tool = sp.getMainHandItem();
        if (tool.isEmpty() || !cfg.matches(tool, state)) return;

        List<BlockPos> targets = collect(level, origin, state, cfg);
        if (targets.isEmpty()) return;

        int savedDamage = tool.getDamageValue();
        ACTIVE.set(true);
        try {
            for (BlockPos pos : targets) {
                if (tool.isEmpty() || sp.getMainHandItem() != tool) break; // quebrou ou trocou de item
                BlockState target = level.getBlockState(pos);
                if (target.isAir()) continue;
                if (cfg.requireCorrectTool && !tool.isCorrectToolForDrops(target)) continue;
                if (cfg.stopBeforeToolBreaks && cfg.consumeDurability && tool.isDamageableItem()
                        && tool.getMaxDamage() - tool.getDamageValue() <= 1) {
                    break;
                }
                sp.gameMode.destroyBlock(pos);
                if (!cfg.consumeDurability && !tool.isEmpty()) {
                    tool.setDamageValue(savedDamage);
                }
            }
        } finally {
            ACTIVE.set(false);
        }
    }

    private static List<BlockPos> collect(Level level, BlockPos origin, BlockState state, VeinConfig cfg) {
        String baseKey = baseKey(state.getBlock(), cfg);
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        seen.add(origin);

        while (!queue.isEmpty() && found.size() < cfg.maxBlocks) {
            BlockPos current = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        if (!cfg.diagonal && Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != 1) continue;
                        if (found.size() >= cfg.maxBlocks) return found;

                        BlockPos next = current.offset(dx, dy, dz);
                        if (!seen.add(next)) continue;
                        if (Math.abs(next.getX() - origin.getX()) > cfg.maxDistance
                                || Math.abs(next.getY() - origin.getY()) > cfg.maxDistance
                                || Math.abs(next.getZ() - origin.getZ()) > cfg.maxDistance) continue;
                        if (!level.hasChunkAt(next)) continue;

                        BlockState ns = level.getBlockState(next);
                        if (ns.isAir()) continue;
                        if (!baseKey(ns.getBlock(), cfg).equals(baseKey)) continue;
                        if (level.getBlockEntity(next) != null) continue;

                        found.add(next);
                        queue.add(next);
                    }
                }
            }
        }
        return found;
    }

    private static String baseKey(Block block, VeinConfig cfg) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        String path = id.getPath();
        if (cfg.connectVariants && path.startsWith("deepslate_")) {
            path = path.substring("deepslate_".length());
        }
        return id.getNamespace() + ":" + path;
    }
}
