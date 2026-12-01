package com.timka.goscraft.client;

import com.timka.goscraft.entity.PersonEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class PersonRenderer extends MobRenderer<PersonEntity, PlayerModel<PersonEntity>> {
    private static final ResourceLocation MALE_TEX = new ResourceLocation("minecraft", "textures/entity/player/wide/steve.png");
    private static final ResourceLocation FEMALE_TEX = new ResourceLocation("minecraft", "textures/entity/player/slim/alex.png");

    private final PlayerModel<PersonEntity> wideModel;
    private final PlayerModel<PersonEntity> slimModel;

    public PersonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        this.wideModel = this.model;
        this.slimModel = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public ResourceLocation getTextureLocation(PersonEntity entity) {
        if (entity.isFemale()) {
            this.model = slimModel;
            return FEMALE_TEX;
        } else {
            this.model = wideModel;
            return MALE_TEX;
        }
    }
}
