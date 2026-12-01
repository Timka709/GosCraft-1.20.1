package com.timka.goscraft.network;

import com.timka.goscraft.client.ClientSetup;
import com.timka.goscraft.data.Nation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

public class SyncNationsPacket {
    public final List<NetworkHandler.ClientNationInfo> list;
    public final String defeatedNationIdForVictoryPopup;

    public SyncNationsPacket(Collection<Nation> nations, String defeatedNationId) {
        this.list = new ArrayList<>();
        for (Nation n : nations) {
            NetworkHandler.ClientNationInfo info = new NetworkHandler.ClientNationInfo(
                    n.id, n.name, n.color, n.isAI, n.leaderName, n.capitalChunk, n.treasury, n.citizensCount, n.tributeToNationId
            );
            info.chunks.addAll(n.claimedChunks);
            info.wars.addAll(n.wars);
            this.list.add(info);
        }
        this.defeatedNationIdForVictoryPopup = defeatedNationId != null ? defeatedNationId : "";
    }

    private SyncNationsPacket(List<NetworkHandler.ClientNationInfo> list, String defeated) {
        this.list = list;
        this.defeatedNationIdForVictoryPopup = defeated;
    }

    public static void encode(SyncNationsPacket pkt, FriendlyByteBuf buf) {
        buf.writeUtf(pkt.defeatedNationIdForVictoryPopup);
        buf.writeInt(pkt.list.size());
        for (NetworkHandler.ClientNationInfo n : pkt.list) {
            buf.writeUtf(n.id);
            buf.writeUtf(n.name);
            buf.writeInt(n.color);
            buf.writeBoolean(n.isAI);
            buf.writeUtf(n.leaderName);
            buf.writeLong(n.capitalChunk);
            buf.writeInt(n.treasury);
            buf.writeInt(n.citizens);
            buf.writeUtf(n.tributeTo);

            buf.writeInt(n.chunks.size());
            for (long c : n.chunks) buf.writeLong(c);

            buf.writeInt(n.wars.size());
            for (String w : n.wars) buf.writeUtf(w);
        }
    }

    public static SyncNationsPacket decode(FriendlyByteBuf buf) {
        String defeated = buf.readUtf();
        int count = buf.readInt();
        List<NetworkHandler.ClientNationInfo> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            NetworkHandler.ClientNationInfo n = new NetworkHandler.ClientNationInfo(
                    buf.readUtf(), buf.readUtf(), buf.readInt(), buf.readBoolean(),
                    buf.readUtf(), buf.readLong(), buf.readInt(), buf.readInt(), buf.readUtf()
            );
            int cSize = buf.readInt();
            for (int j = 0; j < cSize; j++) n.chunks.add(buf.readLong());
            int wSize = buf.readInt();
            for (int j = 0; j < wSize; j++) n.wars.add(buf.readUtf());
            list.add(n);
        }
        return new SyncNationsPacket(list, defeated);
    }

    public static void handle(SyncNationsPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            NetworkHandler.CLIENT_NATIONS.clear();
            NetworkHandler.CLIENT_CHUNK_OWNERS.clear();
            for (NetworkHandler.ClientNationInfo n : pkt.list) {
                NetworkHandler.CLIENT_NATIONS.put(n.id, n);
                for (long c : n.chunks) {
                    NetworkHandler.CLIENT_CHUNK_OWNERS.put(c, n.id);
                }
            }
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSetup.onNationsSynced(pkt.defeatedNationIdForVictoryPopup));
        });
        ctx.get().setPacketHandled(true);
    }
}
