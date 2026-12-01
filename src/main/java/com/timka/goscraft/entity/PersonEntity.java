package com.timka.goscraft.entity;

import com.timka.goscraft.data.GosWorldData;
import com.timka.goscraft.data.Nation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PersonEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> IS_FEMALE =
            SynchedEntityData.defineId(PersonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> NATION_ID =
            SynchedEntityData.defineId(PersonEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> PERSON_NAME =
            SynchedEntityData.defineId(PersonEntity.class, EntityDataSerializers.STRING);

    private static final List<String> MALE_NAMES = List.of(
            "Александр", "Дмитрий", "Максим", "Артём", "Иван", "Михаил", "Даниил", "Егор"
    );
    private static final List<String> FEMALE_NAMES = List.of(
            "Анна", "Мария", "Елена", "София", "Дарья", "Алина", "Виктория", "Екатерина"
    );

    public PersonEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(IS_FEMALE, false);
        this.entityData.define(NATION_ID, "");
        this.entityData.define(PERSON_NAME, "Житель");
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.35D));
        this.goalSelector.addGoal(2, new TemptGoal(this, 1.1D, Ingredient.of(Items.EMERALD, Items.BREAD), false));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        boolean female = level.getRandom().nextBoolean();
        setFemale(female);
        String name = female
                ? FEMALE_NAMES.get(level.getRandom().nextInt(FEMALE_NAMES.size()))
                : MALE_NAMES.get(level.getRandom().nextInt(MALE_NAMES.size()));
        setPersonName(name);
        updateDisplayLabel();
        return super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
    }

    public boolean isFemale() {
        return this.entityData.get(IS_FEMALE);
    }

    public void setFemale(boolean female) {
        this.entityData.set(IS_FEMALE, female);
    }

    public String getNationId() {
        return this.entityData.get(NATION_ID);
    }

    public void setNationId(String id) {
        this.entityData.set(NATION_ID, id);
        updateDisplayLabel();
    }

    public void setPersonName(String name) {
        this.entityData.set(PERSON_NAME, name);
    }

    public void updateDisplayLabel() {
        String genderTag = isFemale() ? "§d[Ж] " : "§9[М] ";
        String status = getNationId().isEmpty() ? "§7(Свободен)" : "§a(Гражданин)";
        this.setCustomName(Component.literal(genderTag + "§f" + this.entityData.get(PERSON_NAME) + " " + status));
        this.setCustomNameVisible(true);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!this.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
            GosWorldData data = GosWorldData.get((ServerLevel) this.level());
            Nation playerNation = data.getNationByPlayer(serverPlayer.getUUID());

            if (!getNationId().isEmpty()) {
                Nation owner = data.nations.get(getNationId());
                String nName = owner != null ? owner.name : "Неизвестно";
                serverPlayer.sendSystemMessage(Component.literal("§e" + this.entityData.get(PERSON_NAME) + "§f: Я уже являюсь гражданином государства §a" + nName + "§f."));
                return InteractionResult.SUCCESS;
            }

            if (stack.is(Items.EMERALD) || stack.is(Items.BREAD)) {
                if (playerNation == null) {
                    serverPlayer.sendSystemMessage(Component.literal("§cСначала создайте своё государство через Государственный стол, чтобы приглашать людей!"));
                    return InteractionResult.FAIL;
                }
                if (!serverPlayer.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                setNationId(playerNation.id);
                playerNation.citizensCount++;
                data.setDirty();
                data.syncToAll(serverPlayer.server);

                serverPlayer.sendSystemMessage(Component.literal("§a✔ " + this.entityData.get(PERSON_NAME) + " (" + (isFemale() ? "Женщина" : "Мужчина") + ") присоединился к вашему государству «" + playerNation.name + "»!"));
                return InteractionResult.SUCCESS;
            } else {
                serverPlayer.sendSystemMessage(Component.literal("§7Дайте человеку §aИзумруд §7или §eХлеб§7, чтобы приманить его в своё государство."));
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("IsFemale", isFemale());
        tag.putString("NationId", getNationId());
        tag.putString("PersonName", this.entityData.get(PERSON_NAME));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFemale(tag.getBoolean("IsFemale"));
        setNationId(tag.getString("NationId"));
        if (tag.contains("PersonName")) setPersonName(tag.getString("PersonName"));
        updateDisplayLabel();
    }

    public static boolean checkPersonSpawnRules(EntityType<PersonEntity> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getRawBrightness(pos, 0) > 8 && random.nextInt(12) == 0;
    }
}
