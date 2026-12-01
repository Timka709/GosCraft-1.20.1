package com.timka.goscraft.network;

import com.timka.goscraft.data.GosWorldData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ClientActionPacket {
    // 0 = Создать страну, 1 = Клик по чанку (приват/расприват/захват), 2 = Объявить войну, 3 = Победа: Дань, 4 = Победа: Уничтожить
    public final int actionType;
    public final String textParam;
    public final int intParam;
    public final long longParam;

    public ClientActionPacket(int actionType, String textParam, int intParam, long longParam) {
        this.actionType = actionType;
        this.textParam = textParam != null ? textParam : "";
        this.intParam = intParam;
        this.longParam = longParam;
    }

    public static void encode(ClientActionPacket pkt, FriendlyByteBuf buf) {
        buf.writeInt(pkt.actionType);
        buf.writeUtf(pkt.textParam);
        buf.writeInt(pkt.intParam);
        buf.writeLong(pkt.longParam);
    }

    public static ClientActionPacket decode(FriendlyByteBuf buf) {
        return new ClientActionPacket(buf.readInt(), buf.readUtf(), buf.readInt(), buf.readLong());
    }

    public static void handle(ClientActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            GosWorldData data = GosWorldData.get(player.serverLevel());

            switch (pkt.actionType) {
                case 0 -> {
                    String name = pkt.textParam.trim();
                    if (name.length() < 2) {
                        player.sendSystemMessage(Component.literal("§cНазвание государства должно быть не короче 2 букв!"));
                        return;
                    }
                    ChunkPos center = new ChunkPos(pkt.longParam);
                    if (data.createPlayerNation(player, name, pkt.intParam, center)) {
                        player.server.getPlayerList().broadcastSystemMessage(
                                Component.literal("§6★ Основано новое государство: §e" + name + " §6(Правитель: §f" + player.getName().getString() + "§6)!"), false
                        );
                        NetworkHandler.sendToPlayer(player, new OpenGuiPacket(1, player.blockPosition()));
                    } else {
                        player.sendSystemMessage(Component.literal("§cНевозможно основать государство здесь (земля занята или вы уже в стране)."));
                    }
                }
                case 1 -> data.toggleChunkClaim(player, new ChunkPos(pkt.longParam));
                case 2 -> data.declareWar(player, pkt.textParam);
                case 3 -> data.resolveWarVictory(player, pkt.textParam, true);
                case 4 -> data.resolveWarVictory(player, pkt.textParam, false);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
