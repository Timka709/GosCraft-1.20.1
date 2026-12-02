package com.timka.goscraft.client;

import com.timka.goscraft.GoscraftMod;
import com.timka.goscraft.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import xaero.map.WorldMap;

public class ClientSetup {
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GoscraftMod.PERSON.get(), PersonRenderer::new);
        if (ModList.get().isLoaded("xaeroworldmap")) {
            try {
                if (WorldMap.INSTANCE != null && WorldMap.INSTANCE.getHighlighterRegistry() != null) {
                    XaeroIntegration.registerHighlighter(WorldMap.INSTANCE.getHighlighterRegistry());
                }
            } catch (Throwable ignored) {}
        }
    }

    public static void openScreen(int screenType, BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (screenType == 0) {
            mc.setScreen(new CreateNationScreen(pos));
        } else {
            mc.setScreen(new GosMenuScreen());
        }
    }

    public static void onNationsSynced(String defeatedNationId) {
        if (ModList.get().isLoaded("xaeroworldmap")) {
            XaeroIntegration.refreshMap();
        }
        Minecraft mc = Minecraft.getInstance();
        if (!defeatedNationId.isEmpty() && NetworkHandler.CLIENT_NATIONS.containsKey(defeatedNationId)) {
            mc.setScreen(new WarVictoryScreen(defeatedNationId));
        } else if (mc.screen instanceof GosMenuScreen menu) {
            menu.refreshData();
        }
    }
}
