package com.timka.goscraft.network;

import com.timka.goscraft.GosCraftMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.*;

public class NetworkHandler {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GosCraftMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    // Клиентский кэш всех государств и чанков (используется в GUI и Xaero World Map)
    public static final Map<String, ClientNationInfo> CLIENT_NATIONS = new LinkedHashMap<>();
    public static final Map<Long, String> CLIENT_CHUNK_OWNERS = new HashMap<>();

    public static class ClientNationInfo {
        public final String id;
        public final String name;
        public final int color;
        public final boolean isAI;
        public final String leaderName;
        public final long capitalChunk;
        public final int treasury;
        public final int citizens;
        public final String tributeTo;
        public final Set<Long> chunks = new HashSet<>();
        public final Set<String> wars = new HashSet<>();

        public ClientNationInfo(String id, String name, int color, boolean isAI, String leaderName, long capitalChunk, int treasury, int citizens, String tributeTo) {
            this.id = id;
            this.name = name;
            this.color = color;
            this.isAI = isAI;
            this.leaderName = leaderName;
            this.capitalChunk = capitalChunk;
            this.treasury = treasury;
            this.citizens = citizens;
            this.tributeTo = tributeTo;
        }
    }

    public static void register() {
        int id = 0;
        INSTANCE.messageBuilder(SyncNationsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncNationsPacket::encode)
                .decoder(SyncNationsPacket::decode)
                .consumerMainThread(SyncNationsPacket::handle)
                .add();

        INSTANCE.messageBuilder(OpenGuiPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenGuiPacket::encode)
                .decoder(OpenGuiPacket::decode)
                .consumerMainThread(OpenGuiPacket::handle)
                .add();

        INSTANCE.messageBuilder(ClientActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ClientActionPacket::encode)
                .decoder(ClientActionPacket::decode)
                .consumerMainThread(ClientActionPacket::handle)
                .add();
    }

    public static void sendToServer(Object msg) {
        INSTANCE.sendToServer(msg);
    }

    public static void sendToPlayer(ServerPlayer player, Object msg) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }
}
