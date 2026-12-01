package com.timka.goscraft.data;

import com.timka.goscraft.GosCraftMod;
import com.timka.goscraft.entity.PersonEntity;
import com.timka.goscraft.network.NetworkHandler;
import com.timka.goscraft.network.SyncNationsPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

public class GosWorldData extends SavedData {
    private static final String DATA_NAME = "goscraft_nations_data";
    public final Map<String, Nation> nations = new LinkedHashMap<>();
    public final Map<Long, String> chunkOwner = new HashMap<>();

    private static final List<String> AI_NAMES = List.of(
            "Вестгард", "Аурелия", "Северный Союз", "Вальтория",
            "Империя Зари", "Княжество Аркон", "Республика Орион", "Гранд-Ривер"
    );
    private static final List<Integer> AI_COLORS = List.of(
            0xEF4444, 0x3B82F6, 0x10B981, 0xF59E0B,
            0x8B5CF6, 0xEC4899, 0x06B6D4, 0x84CC16
    );

    public static GosWorldData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(GosWorldData::load, GosWorldData::new, DATA_NAME);
    }

    public static GosWorldData load(CompoundTag tag) {
        GosWorldData data = new GosWorldData();
        ListTag list = tag.getList("nations", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Nation n = Nation.load(list.getCompound(i));
            data.nations.put(n.id, n);
            for (long c : n.claimedChunks) {
                data.chunkOwner.put(c, n.id);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Nation n : nations.values()) {
            list.add(n.save());
        }
        tag.put("nations", list);
        return tag;
    }

    public Nation getNationByPlayer(UUID uuid) {
        for (Nation n : nations.values()) {
            if (n.members.contains(uuid)) return n;
        }
        return null;
    }

    public Nation getNationAt(ChunkPos pos) {
        String id = chunkOwner.get(pos.toLong());
        return id != null ? nations.get(id) : null;
    }

    public boolean createPlayerNation(ServerPlayer player, String name, int color, ChunkPos center) {
        if (getNationByPlayer(player.getUUID()) != null) return false;
        if (getNationAt(center) != null) return false;

        String id = "nat_" + UUID.randomUUID().toString().substring(0, 8);
        Nation n = new Nation(id, name, color, false, player.getUUID(), player.getName().getString(), center.toLong());
        nations.put(id, n);
        chunkOwner.put(center.toLong(), id);
        setDirty();
        syncToAll(player.server);
        return true;
    }

    public boolean toggleChunkClaim(ServerPlayer player, ChunkPos target) {
        Nation n = getNationByPlayer(player.getUUID());
        if (n == null || !player.getUUID().equals(n.leaderUuid)) return false;

        long key = target.toLong();
        String existingOwner = chunkOwner.get(key);

        if (n.id.equals(existingOwner)) {
            if (key == n.capitalChunk) {
                player.sendSystemMessage(Component.literal("§cНельзя расприватить чанк со столицей государства!"));
                return false;
            }
            n.claimedChunks.remove(key);
            chunkOwner.remove(key);
            setDirty();
            syncToAll(player.server);
            return true;
        } else if (existingOwner == null) {
            if (!n.canClaimMore()) {
                player.sendSystemMessage(Component.literal("§cДостигнут лимит территории (" + Nation.MAX_CHUNKS + " чанков)!"));
                return false;
            }
            n.claimedChunks.add(key);
            chunkOwner.put(key, n.id);
            setDirty();
            syncToAll(player.server);
            return true;
        } else {
            Nation enemy = nations.get(existingOwner);
            if (enemy != null && n.wars.contains(enemy.id)) {
                if (!n.canClaimMore()) {
                    player.sendSystemMessage(Component.literal("§cОсвободите слот территории (макс. 24 чанка), чтобы захватить землю врага!"));
                    return false;
                }
                enemy.claimedChunks.remove(key);
                n.claimedChunks.add(key);
                chunkOwner.put(key, n.id);

                player.server.getPlayerList().broadcastSystemMessage(
                        Component.literal("§6⚔ Государство §e" + n.name + " §6захватило землю у §c" + enemy.name + "§6!"), false
                );

                if (key == enemy.capitalChunk || enemy.claimedChunks.isEmpty()) {
                    NetworkHandler.sendToPlayer(player, new SyncNationsPacket(nations.values(), enemy.id));
                }
                setDirty();
                syncToAll(player.server);
                return true;
            }
            player.sendSystemMessage(Component.literal("§cЭта земля принадлежит другому государству! Объявите войну, чтобы захватить её."));
            return false;
        }
    }
    public void declareWar(ServerPlayer player, String targetNationId) {
        Nation attacker = getNationByPlayer(player.getUUID());
        Nation defender = nations.get(targetNationId);
        if (attacker == null || defender == null || attacker.id.equals(defender.id)) return;
        if (!player.getUUID().equals(attacker.leaderUuid)) return;

        attacker.wars.add(defender.id);
        defender.wars.add(attacker.id);
        setDirty();
        syncToAll(player.server);

        player.server.getPlayerList().broadcastSystemMessage(
                Component.literal("§4⚔ ВОЙНА! §cГосударство §e" + attacker.name + " §cобъявило войну государству §e" + defender.name + "§c!"), false
        );
    }

    public void resolveWarVictory(ServerPlayer winnerPlayer, String defeatedNationId, boolean vassalizeTribute) {
        Nation winner = getNationByPlayer(winnerPlayer.getUUID());
        Nation loser = nations.get(defeatedNationId);
        if (winner == null || loser == null) return;

        winner.wars.remove(loser.id);
        loser.wars.remove(winner.id);

        if (vassalizeTribute) {
            loser.tributeToNationId = winner.id;
            winner.treasury += 15;
            winnerPlayer.server.getPlayerList().broadcastSystemMessage(
                    Component.literal("§6👑 Государство §e" + loser.name + " §6капитулировало и теперь платит регулярную дань государству §a" + winner.name + "§6!"), false
            );
        } else {
            for (long c : loser.claimedChunks) {
                chunkOwner.remove(c);
            }
            nations.remove(loser.id);
            winnerPlayer.server.getPlayerList().broadcastSystemMessage(
                    Component.literal("§4💀 Государство §c" + loser.name + " §4было полностью уничтожено государством §e" + winner.name + "§4!"), false
            );
        }

        setDirty();
        syncToAll(winnerPlayer.server);
    }

    public static void tickServer(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        long time = overworld.getGameTime();
        GosWorldData data = get(overworld);

        if (time % 600 == 0 && data.nations.size() < 10) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (overworld.random.nextFloat() < 0.35f) {
                    data.trySpawnAINationNear(overworld, player.blockPosition());
                    break;
                }
            }
        }

        if (time % 2400 == 0) {
            for (Nation n : data.nations.values()) {
                int income = Math.max(1, n.citizensCount * 2);
                n.treasury += income;

                if (!n.tributeToNationId.isEmpty() && data.nations.containsKey(n.tributeToNationId)) {
                    Nation overlord = data.nations.get(n.tributeToNationId);
                    int tribute = Math.max(2, n.treasury / 2);
                    n.treasury -= tribute;
                    overlord.treasury += tribute;
                }
            }
            data.setDirty();
            data.syncToAll(server);
        }
    }

    private void trySpawnAINationNear(ServerLevel level, BlockPos playerPos) {
        RandomSource rand = level.random;
        int offsetX = (rand.nextBoolean() ? 1 : -1) * (160 + rand.nextInt(180));
        int offsetZ = (rand.nextBoolean() ? 1 : -1) * (160 + rand.nextInt(180));
        BlockPos target = playerPos.offset(offsetX, 0, offsetZ);
        ChunkPos center = new ChunkPos(target);

        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (getNationAt(new ChunkPos(center.x + dx, center.z + dz)) != null) return;
            }
        }

        String name = AI_NAMES.get(rand.nextInt(AI_NAMES.size())) + "-" + (10 + rand.nextInt(89));
        int color = AI_COLORS.get(rand.nextInt(AI_COLORS.size()));
        String id = "ai_" + UUID.randomUUID().toString().substring(0, 8);

        Nation aiNation = new Nation(id, name, color, true, null, "Правитель ИИ", center.toLong());

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                ChunkPos cp = new ChunkPos(center.x + dx, center.z + dz);
                if (getNationAt(cp) == null && aiNation.canClaimMore()) {
                    aiNation.claimedChunks.add(cp.toLong());
                    chunkOwner.put(cp.toLong(), id);
                }
            }
        }

        nations.put(id, aiNation);

        int sx = center.getMiddleBlockX();
        int sz = center.getMiddleBlockZ();
        int sy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
        BlockPos capPos = new BlockPos(sx, sy, sz);

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setBlockAndUpdate(capPos.offset(x, -1, z), Blocks.STONE_BRICKS.defaultBlockState());
                if (Math.abs(x) == 2 && Math.abs(z) == 2) {
                    level.setBlockAndUpdate(capPos.offset(x, 0, z), Blocks.OAK_FENCE.defaultBlockState());
                    level.setBlockAndUpdate(capPos.offset(x, 1, z), Blocks.LANTERN.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(capPos, GosCraftMod.GOS_TABLE.get().defaultBlockState());

        for (int i = 0; i < 3; i++) {
            PersonEntity citizen = GosCraftMod.PERSON.get().create(level);
            if (citizen != null) {
                citizen.moveTo(sx + (i - 1) * 1.5, sy, sz + 1.5, 0, 0);
                citizen.setNationId(id);
                level.addFreshEntity(citizen);
            }
        }

        setDirty();
        syncToAll(level.getServer());
    }

    public void syncToAll(MinecraftServer server) {
        SyncNationsPacket pkt = new SyncNationsPacket(nations.values(), "");
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            NetworkHandler.sendToPlayer(p, pkt);
        }
    }
}
