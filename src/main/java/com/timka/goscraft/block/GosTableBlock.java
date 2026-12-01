package com.timka.goscraft.block;

import com.timka.goscraft.data.GosWorldData;
import com.timka.goscraft.network.NetworkHandler;
import com.timka.goscraft.network.OpenGuiPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class GosTableBlock extends Block {
    public GosTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            GosWorldData data = GosWorldData.get((ServerLevel) level);
            data.syncToAll(serverPlayer.server);
            boolean hasNation = data.getNationByPlayer(serverPlayer.getUUID()) != null;
            NetworkHandler.sendToPlayer(serverPlayer, new OpenGuiPacket(hasNation ? 1 : 0, pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
