package com.timka.goscraft.command;

import com.mojang.brigadier.CommandDispatcher;
import com.timka.goscraft.data.GosWorldData;
import com.timka.goscraft.network.NetworkHandler;
import com.timka.goscraft.network.OpenGuiPacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class GosCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("gos")
                .executes(ctx -> openMenu(ctx.getSource()))
                .then(Commands.literal("menu").executes(ctx -> openMenu(ctx.getSource())))
        );
    }

    private static int openMenu(CommandSourceStack source) {
        if (source.getEntity() instanceof ServerPlayer player) {
            GosWorldData data = GosWorldData.get(player.serverLevel());
            data.syncToAll(player.server);
            if (data.getNationByPlayer(player.getUUID()) == null) {
                player.sendSystemMessage(Component.literal("§cУ вас ещё нет государства! Скрафтите и поставьте §eГосударственный стол§c, чтобы основать страну."));
                return 0;
            }
            NetworkHandler.sendToPlayer(player, new OpenGuiPacket(1, player.blockPosition()));
            return 1;
        }
        return 0;
    }
}
