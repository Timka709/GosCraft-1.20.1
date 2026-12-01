package com.timka.goscraft.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.ChunkPos;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class Nation {
    public static final int MAX_CHUNKS = 24;

    public final String id;
    public String name;
    public int color;
    public boolean isAI;
    public UUID leaderUuid;
    public String leaderName;
    public long capitalChunk;
    public int treasury;
    public int citizensCount;
    public String tributeToNationId = ""; // Если платит дань победителю

    public final Set<Long> claimedChunks = new HashSet<>();
    public final Set<UUID> members = new HashSet<>();
    public final Set<String> wars = new HashSet<>();

    public Nation(String id, String name, int color, boolean isAI, UUID leaderUuid, String leaderName, long capitalChunk) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.isAI = isAI;
        this.leaderUuid = leaderUuid;
        this.leaderName = leaderName;
        this.capitalChunk = capitalChunk;
        this.treasury = isAI ? 25 : 0;
        this.citizensCount = isAI ? 3 : 0;
        this.claimedChunks.add(capitalChunk);
        if (leaderUuid != null) {
            this.members.add(leaderUuid);
        }
    }

    public boolean canClaimMore() {
        return claimedChunks.size() < MAX_CHUNKS;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("name", name);
        tag.putInt("color", color);
        tag.putBoolean("isAI", isAI);
        if (leaderUuid != null) tag.putUUID("leaderUuid", leaderUuid);
        tag.putString("leaderName", leaderName);
        tag.putLong("capitalChunk", capitalChunk);
        tag.putInt("treasury", treasury);
        tag.putInt("citizensCount", citizensCount);
        tag.putString("tributeTo", tributeToNationId);

        ListTag chunksTag = new ListTag();
        for (long c : claimedChunks) chunksTag.add(LongTag.valueOf(c));
        tag.put("chunks", chunksTag);

        ListTag membersTag = new ListTag();
        for (UUID u : members) membersTag.add(StringTag.valueOf(u.toString()));
        tag.put("members", membersTag);

        ListTag warsTag = new ListTag();
        for (String w : wars) warsTag.add(StringTag.valueOf(w));
        tag.put("wars", warsTag);

        return tag;
    }

    public static Nation load(CompoundTag tag) {
        String id = tag.getString("id");
        String name = tag.getString("name");
        int color = tag.getInt("color");
        boolean isAI = tag.getBoolean("isAI");
        UUID leaderUuid = tag.hasUUID("leaderUuid") ? tag.getUUID("leaderUuid") : null;
        String leaderName = tag.getString("leaderName");
        long capitalChunk = tag.getLong("capitalChunk");

        Nation n = new Nation(id, name, color, isAI, leaderUuid, leaderName, capitalChunk);
        n.treasury = tag.getInt("treasury");
        n.citizensCount = tag.getInt("citizensCount");
        n.tributeToNationId = tag.getString("tributeTo");
        n.claimedChunks.clear();

        ListTag chunksTag = tag.getList("chunks", Tag.TAG_LONG);
        for (int i = 0; i < chunksTag.size(); i++) {
            n.claimedChunks.add(((LongTag) chunksTag.get(i)).getAsLong());
        }

        n.members.clear();
        ListTag membersTag = tag.getList("members", Tag.TAG_STRING);
        for (int i = 0; i < membersTag.size(); i++) {
            try {
                n.members.add(UUID.fromString(membersTag.getString(i)));
            } catch (Exception ignored) {}
        }

        ListTag warsTag = tag.getList("wars", Tag.TAG_STRING);
        for (int i = 0; i < warsTag.size(); i++) {
            n.wars.add(warsTag.getString(i));
        }

        return n;
    }

    public ChunkPos getCapitalPos() {
        return new ChunkPos(capitalChunk);
    }
}
