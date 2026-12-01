package com.timka.goscraft.client;

import com.timka.goscraft.network.ClientActionPacket;
import com.timka.goscraft.network.NetworkHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;

import java.util.List;

public class CreateNationScreen extends Screen {
    private final BlockPos tablePos;
    private EditBox nameBox;
    private int selectedColorIndex = 0;

    private static final List<Integer> COLORS = List.of(
            0x2563EB, 0xDC2626, 0x16A34A, 0xD97706, 0x7C3AED, 0x0891B2
    );
    private static final List<String> COLOR_NAMES = List.of(
            "Синий", "Красный", "Зелёный", "Золотой", "Фиолетовый", "Бирюзовый"
    );

    public CreateNationScreen(BlockPos tablePos) {
        super(Component.literal("Основание государства"));
        this.tablePos = tablePos;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        this.nameBox = new EditBox(this.font, cx - 100, cy - 35, 200, 20, Component.literal("Название"));
        this.nameBox.setMaxLength(24);
        this.nameBox.setValue("Новая Империя");
        this.addRenderableWidget(this.nameBox);

        this.addRenderableWidget(Button.builder(
                Component.literal("Цвет флага: " + COLOR_NAMES.get(selectedColorIndex)),
                btn -> {
                    selectedColorIndex = (selectedColorIndex + 1) % COLORS.size();
                    btn.setMessage(Component.literal("Цвет флага: " + COLOR_NAMES.get(selectedColorIndex)));
                }
        ).bounds(cx - 100, cy - 5, 200, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§a★ Основать государство"),
                btn -> {
                    ChunkPos chunk = new ChunkPos(tablePos);
                    NetworkHandler.sendToServer(new ClientActionPacket(
                            0, nameBox.getValue(), COLORS.get(selectedColorIndex), chunk.toLong()
                    ));
                    this.onClose();
                }
        ).bounds(cx - 100, cy + 28, 200, 22).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int cy = this.height / 2;

        g.fill(cx - 125, cy - 75, cx + 125, cy + 65, 0xDD0F172A);
        g.renderOutline(cx - 125, cy - 75, 250, 140, 0xFFEAB308);
        g.drawCenteredString(this.font, "§6§lГОСУДАРСТВЕННЫЙ СТОЛ", cx, cy - 62, 0xFFFFFF);
        g.drawCenteredString(this.font, "§7Введите название вашей страны:", cx, cy - 48, 0xCCCCCC);

        int previewColor = 0xFF000000 | COLORS.get(selectedColorIndex);
        g.fill(cx + 105, cy - 5, cx + 118, cy + 15, previewColor);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
