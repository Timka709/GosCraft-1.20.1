package com.timka.goscraft.client;

import com.timka.goscraft.GoscraftMod;
import com.timka.goscraft.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import xaero.map.WorldMap;
import xaero.map.highlight.HighlighterRegistry;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class ClientSetup {
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GoscraftMod.PERSON.get(), PersonRenderer::new);
        if (ModList.get().isLoaded("xaeroworldmap")) {
            try {
                Object wm = WorldMap.INSTANCE;
                if (wm != null) {
                    for (Method m : wm.getClass().getMethods()) {
                        if (HighlighterRegistry.class.isAssignableFrom(m.getReturnType()) && m.getParameterCount() == 0) {
                            XaeroIntegration.registerHighlighter((HighlighterRegistry) m.invoke(wm));
                            return;
                        }
                    }
                    for (Field f : wm.getClass().getDeclaredFields()) {
                        if (HighlighterRegistry.class.isAssignableFrom(f.getType())) {
                            f.setAccessible(true);
                            XaeroIntegration.registerHighlighter((HighlighterRegistry) f.get(wm));
                            return;
                        }
                    }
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
