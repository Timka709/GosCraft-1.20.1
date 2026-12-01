package com.timka.goscraft.network;

import com.timka.goscraft.client.ClientSetup;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class OpenGuiPacket {
    public final int screenType; // 0 = Создать страну, 1 = Главное меню (/gos menu)
    public final BlockPos pos;

    public OpenGuiPacket(int screenType, BlockPos pos) {
        this.screenType = screenType;
        this.pos = pos;
    }

    public static void encode(OpenGuiPacket pkt, FriendlyByteBuf buf) {
        buf.writeInt(pkt.screenType);
        buf.writeBlockPos(pkt.pos);
    }

    public static OpenGuiPacket decode(FriendlyByteBuf buf) {
        return new OpenGuiPacket(buf.readInt(), buf.readBlockPos());
    }

    public static void handle(OpenGuiPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSetup.openScreen(pkt.screenType, pkt.pos))
        );
        ctx.get().setPacketHandled(true);
    }
}
