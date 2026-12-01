package com.timka.goscraft.client;

import com.timka.goscraft.network.NetworkHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import xaero.map.WorldMapSession;
import xaero.map.highlight.AbstractHighlighter;
import xaero.map.highlight.HighlighterRegistry;

import java.util.List;

public class XaeroIntegration {

    public static void registerHighlighter(HighlighterRegistry registry) {
        registry.register(new NationChunkHighlighter());
    }

    public static void refreshMap() {
        try {
            WorldMapSession session = WorldMapSession.getCurrentSession();
            if (session != null && session.getMapProcessor() != null) {
                session.getMapProcessor().getMapWorld().clearAllCachedHighlightHashes();
            }
        } catch (Throwable ignored) {}
    }

    public static class NationChunkHighlighter extends AbstractHighlighter {
        public NationChunkHighlighter() {
            super(true);
        }

        @Override
        public int calculateRegionHash(ResourceKey<Level> dim, int regionX, int regionZ) {
            if (dim != Level.OVERWORLD) return 0;
            int hash = 1;
            int startChunkX = regionX << 5;
            int startChunkZ = regionZ << 5;
            for (int dx = 0; dx < 32; dx++) {
                for (int dz = 0; dz < 32; dz++) {
                    long key = ((long) (startChunkX + dx) & 0xffffffffL) | (((long) (startChunkZ + dz) & 0xffffffffL) << 32);
                    String ownerId = NetworkHandler.CLIENT_CHUNK_OWNERS.get(key);
                    if (ownerId != null) {
                        NetworkHandler.ClientNationInfo info = NetworkHandler.CLIENT_NATIONS.get(ownerId);
                        hash = 31 * hash + ownerId.hashCode() + (info != null ? info.color : 0);
                    }
                }
            }
            return hash;
        }

        @Override
        public boolean regionHasHighlights(ResourceKey<Level> dim, int regionX, int regionZ) {
            return dim == Level.OVERWORLD && !NetworkHandler.CLIENT_CHUNK_OWNERS.isEmpty();
        }

        @Override
        public boolean chunkIsHighlit(ResourceKey<Level> dim, int chunkX, int chunkZ) {
            if (dim != Level.OVERWORLD) return false;
            long key = ((long) chunkX & 0xffffffffL) | (((long) chunkZ & 0xffffffffL) << 32);
            return NetworkHandler.CLIENT_CHUNK_OWNERS.containsKey(key);
        }

        @Override
        public int[] getChunkHighlitColor(ResourceKey<Level> dim, int chunkX, int chunkZ) {
            long key = ((long) chunkX & 0xffffffffL) | (((long) chunkZ & 0xffffffffL) << 32);
            String ownerId = NetworkHandler.CLIENT_CHUNK_OWNERS.get(key);
            if (ownerId == null) return null;
            NetworkHandler.ClientNationInfo info = NetworkHandler.CLIENT_NATIONS.get(ownerId);
            int rgb = info != null ? info.color : 0x3B82F6;
            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;
            return new int[]{r, g, b, 115, r, g, b, 210};
        }

        @Override
        public Component getBlockHighlightSubtleTooltip(ResourceKey<Level> dim, int chunkX, int chunkZ) {
            long key = ((long) chunkX & 0xffffffffL) | (((long) chunkZ & 0xffffffffL) << 32);
            String ownerId = NetworkHandler.CLIENT_CHUNK_OWNERS.get(key);
            if (ownerId == null) return null;
            NetworkHandler.ClientNationInfo info = NetworkHandler.CLIENT_NATIONS.get(ownerId);
            if (info == null) return null;
            return Component.literal("§6⚑ Государство: §e" + info.name + (info.isAI ? " §7[ИИ]" : ""));
        }

        @Override
        public Component getBlockHighlightBluntTooltip(ResourceKey<Level> dim, int chunkX, int chunkZ) {
            return getBlockHighlightSubtleTooltip(dim, chunkX, chunkZ);
        }

        @Override
        public void addMinimapBlockHighlightTooltips(List<Component> list, ResourceKey<Level> dim, int chunkX, int chunkZ, int width) {
            Component tip = getBlockHighlightSubtleTooltip(dim, chunkX, chunkZ);
            if (tip != null) list.add(tip);
        }
    }
}
