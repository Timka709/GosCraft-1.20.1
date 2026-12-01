package com.timka.goscraft.client;

import com.timka.goscraft.data.Nation;
import com.timka.goscraft.network.ClientActionPacket;
import com.timka.goscraft.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;

public class GosMenuScreen extends Screen {
    private static final int GRID_RADIUS = 5; // Сетка 11x11 чанков вокруг игрока
    private static final int CELL_SIZE = 15;

    private NetworkHandler.ClientNationInfo myNation;
    private ChunkPos playerChunk;

    public GosMenuScreen() {
        super(Component.literal("Управление государством"));
    }

    @Override
    protected void init() {
        refreshData();
    }

    public void refreshData() {
        this.clearWidgets();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        this.playerChunk = new ChunkPos(mc.player.blockPosition());
        String myName = mc.player.getName().getString();
        this.myNation = null;

        for (NetworkHandler.ClientNationInfo n : NetworkHandler.CLIENT_NATIONS.values()) {
            if (!n.isAI && n.leaderName.equals(myName)) {
                this.myNation = n;
                break;
            }
        }

        int cx = this.width / 2;
        int cy = this.height / 2;

        // Список других государств справа для объявления войны
        int listX = cx + 15;
        int listY = cy - 62;
        int count = 0;

        for (NetworkHandler.ClientNationInfo other : NetworkHandler.CLIENT_NATIONS.values()) {
            if (myNation != null && other.id.equals(myNation.id)) continue;
            if (count >= 5) break;

            boolean atWar = myNation != null && myNation.wars.contains(other.id);
            boolean isVassal = myNation != null && myNation.id.equals(other.tributeTo);

            String btnLabel;
            if (isVassal) btnLabel = "§aПлатит дань";
            else if (atWar) btnLabel = "§cИдёт война!";
            else btnLabel = "§6⚔ Война";

            Button warBtn = Button.builder(Component.literal(btnLabel), b -> {
                if (!atWar && !isVassal) {
                    NetworkHandler.sendToServer(new ClientActionPacket(2, other.id, 0, 0));
                }
            }).bounds(listX + 115, listY + count * 26, 72, 20).build();

            warBtn.active = !atWar && !isVassal;
            this.addRenderableWidget(warBtn);
            count++;
        }

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(cx - 45, cy + 88, 90, 20).build());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && playerChunk != null && myNation != null) {
            int mapStartX = this.width / 2 - 185;
            int mapStartY = this.height / 2 - 65;
            int gridSize = GRID_RADIUS * 2 + 1;

            int gx = (int) ((mouseX - mapStartX) / CELL_SIZE);
            int gz = (int) ((mouseY - mapStartY) / CELL_SIZE);

            if (gx >= 0 && gx < gridSize && gz >= 0 && gz < gridSize) {
                int targetChunkX = playerChunk.x + (gx - GRID_RADIUS);
                int targetChunkZ = playerChunk.z + (gz - GRID_RADIUS);
                ChunkPos target = new ChunkPos(targetChunkX, targetChunkZ);
                NetworkHandler.sendToServer(new ClientActionPacket(1, "", 0, target.toLong()));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int cy = this.height / 2;

        g.fill(cx - 205, cy - 105, cx + 205, cy + 115, 0xE60F172A);
        g.renderOutline(cx - 205, cy - 105, 410, 220, 0xFFEAB308);

        if (myNation != null) {
            g.drawString(this.font, "§6§l" + myNation.name + " §7| Чанков: §a" + myNation.chunks.size() + "/" + Nation.MAX_CHUNKS + " §7| Граждан: §b" + myNation.citizens + " §7| Казна: §e" + myNation.treasury, cx - 195, cy - 95, 0xFFFFFF);
        } else {
            g.drawString(this.font, "§cУ вас нет государства", cx - 195, cy - 95, 0xFFFFFF);
        }

        g.drawString(this.font, "§eКарта территорий (клик = приват/снятие):", cx - 195, cy - 78, 0xFFFFFF);
        g.drawString(this.font, "§eДругие государства мира:", cx + 15, cy - 78, 0xFFFFFF);

        // Отрисовка сетки 11x11 чанков
        if (playerChunk != null) {
            int mapStartX = cx - 185;
            int mapStartY = cy - 65;
            int gridSize = GRID_RADIUS * 2 + 1;

            for (int gx = 0; gx < gridSize; gx++) {
                for (int gz = 0; gz < gridSize; gz++) {
                    int cX = playerChunk.x + (gx - GRID_RADIUS);
                    int cZ = playerChunk.z + (gz - GRID_RADIUS);
                    long key = ChunkPos.asLong(cX, cZ);

                    String ownerId = NetworkHandler.CLIENT_CHUNK_OWNERS.get(key);
                    int cellColor = 0xFF334155; // Свободная земля
                    if (ownerId != null) {
                        NetworkHandler.ClientNationInfo owner = NetworkHandler.CLIENT_NATIONS.get(ownerId);
                        cellColor = owner != null ? (0xFF000000 | owner.color) : 0xFFEF4444;
                    }

                    int x1 = mapStartX + gx * CELL_SIZE;
                    int y1 = mapStartY + gz * CELL_SIZE;
                    g.fill(x1 + 1, y1 + 1, x1 + CELL_SIZE - 1, y1 + CELL_SIZE - 1, cellColor);

                    // Центр (где стоит игрок)
                    if (gx == GRID_RADIUS && gz == GRID_RADIUS) {
                        g.renderOutline(x1, y1, CELL_SIZE, CELL_SIZE, 0xFFFFFFFF);
                    }
                }
            }
        }

        // Подписи других стран справа
        int listX = cx + 15;
        int listY = cy - 58;
        int count = 0;
        for (NetworkHandler.ClientNationInfo other : NetworkHandler.CLIENT_NATIONS.values()) {
            if (myNation != null && other.id.equals(myNation.id)) continue;
            if (count >= 5) break;
            String tag = other.isAI ? "§7[ИИ] " : "";
            g.drawString(this.font, tag + "§f" + other.name, listX, listY + count * 26, 0xFFFFFF);
            count++;
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
