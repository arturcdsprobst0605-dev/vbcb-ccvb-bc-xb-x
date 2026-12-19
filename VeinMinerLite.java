package dev.veinminerlite;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VeinMinerLite implements ModInitializer {
    public static final String MOD_ID = "veinminerlite";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        VeinConfig.get();      // cria o arquivo de config na primeira execução
        PlayerToggles.load();
        VeinMiner.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("veinminer")
                        .then(Commands.literal("toggle").executes(VeinMinerLite::toggle))
                        .then(Commands.literal("status").executes(VeinMinerLite::status))));
    }

    private static int toggle(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        boolean enabled = PlayerToggles.toggle(player.getUUID());
        ctx.getSource().sendSuccess(() -> Component.literal("Veinminer " + (enabled ? "ligado" : "desligado") + " para você."), false);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        VeinConfig cfg = VeinConfig.get();
        boolean personal = !PlayerToggles.isDisabled(player.getUUID());
        String msg = "Veinminer: " + (cfg.enabled ? "ativo no servidor" : "desativado no servidor")
                + ", " + (personal ? "ligado" : "desligado") + " para você"
                + (cfg.requireSneak ? " (agache para usar)" : "")
                + ". Máx. " + cfg.maxBlocks + " blocos.";
        ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }
}
