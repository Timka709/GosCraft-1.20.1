package com.timka.goscraft.events;

import com.timka.goscraft.GosCraftMod;
import com.timka.goscraft.data.GosWorldData;
import com.timka.goscraft.data.Nation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GosCraftMod.MODID)
public class TerritoryProtectionEvents {

    private static boolean canModify(Player player, ChunkPos pos) {
        if (player.isCreative()) return true;
        if (!(player.level() instanceof ServerLevel level)) return true;

        GosWorldData data = GosWorldData.get(level);
        Nation owner = data.getNationAt(pos);
        if (owner == null) return true;

        if (owner.members.contains(player.getUUID())) return true;

        Nation playerNation = data.getNationByPlayer(player.getUUID());
        if (playerNation != null && owner.wars.contains(playerNation.id)) {
            return true; // Во время войны можно захватывать и разрушать укрепления врага
        }

        player.displayClientMessage(Component.literal("§cЭта земля принадлежит государству «" + owner.name + "»!"), true);
        return false;
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!canModify(event.getPlayer(), new ChunkPos(event.getPos()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (!canModify(player, new ChunkPos(event.getPos()))) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!canModify(event.getEntity(), new ChunkPos(event.getPos()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEnterChunk(EntityEvent.EnteringSection event) {
        if (event.didChunkChange() && event.getEntity() instanceof ServerPlayer player) {
            ServerLevel level = player.serverLevel();
            GosWorldData data = GosWorldData.get(level);
            Nation oldN = data.getNationAt(new ChunkPos(event.getOldPos().x(), event.getOldPos().z()));
            Nation newN = data.getNationAt(new ChunkPos(event.getNewPos().x(), event.getNewPos().z()));

            String oldId = oldN != null ? oldN.id : "";
            String newId = newN != null ? newN.id : "";

            if (!oldId.equals(newId)) {
                if (newN != null) {
                    String tag = newN.isAI ? " §7[ИИ]" : "";
                    player.displayClientMessage(Component.literal("§6⚑ Территория государства: §e" + newN.name + tag), true);
                } else {
                    player.displayClientMessage(Component.literal("§7🌲 Дикие земли (Ничейная территория)"), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            GosWorldData.get(player.serverLevel()).syncToAll(player.server);
        }
    }
}
