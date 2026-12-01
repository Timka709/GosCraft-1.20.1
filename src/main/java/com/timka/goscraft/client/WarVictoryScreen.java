package com.timka.goscraft.client;

import com.timka.goscraft.network.ClientActionPacket;
import com.timka.goscraft.network.NetworkHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class WarVictoryScreen extends Screen {
    private final String defeatedNationId;

    public WarVictoryScreen(String defeatedNationId) {
        super(Component.literal("Победа в войне!"));
        this.defeatedNationId = defeatedNationId;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        this.addRenderableWidget(Button.builder(
                Component.literal("§6👑 Обложить данью (будет платить ресурсы в казну)"),
                b -> {
                    NetworkHandler.sendToServer(new ClientActionPacket(3, defeatedNationId, 0, 0));
                    this.onClose();
                }
        ).bounds(cx - 140, cy - 10, 280, 24).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§4💀 Уничтожить государство (стереть с карты)"),
                b -> {
                    NetworkHandler.sendToServer(new ClientActionPacket(4, defeatedNationId, 0, 0));
                    this.onClose();
                }
        ).bounds(cx - 140, cy + 22, 280, 24).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int cy = this.height / 2;

        NetworkHandler.ClientNationInfo loser = NetworkHandler.CLIENT_NATIONS.get(defeatedNationId);
        String loserName = loser != null ? loser.name : "Вражеское государство";

        g.fill(cx - 160, cy - 65, cx + 160, cy + 60, 0xEE0F172A);
        g.renderOutline(cx - 160, cy - 65, 320, 125, 0xFFEAB308);
        g.drawCenteredString(this.font, "§6§lПОБЕДА В ВОЙНЕ!", cx, cy - 52, 0xFFFFFF);
        g.drawCenteredString(this.font, "§fСтолица государства §e" + loserName + " §fзахвачена!", cx, cy - 34, 0xCCCCCC);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
