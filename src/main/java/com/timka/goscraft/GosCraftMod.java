package com.timka.goscraft;

import com.timka.goscraft.block.GosTableBlock;
import com.timka.goscraft.client.ClientSetup;
import com.timka.goscraft.command.GosCommand;
import com.timka.goscraft.data.GosWorldData;
import com.timka.goscraft.entity.PersonEntity;
import com.timka.goscraft.network.NetworkHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(GosCraftMod.MODID)
public class GosCraftMod {
    public static final String MODID = "goscraft";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Block> GOS_TABLE = BLOCKS.register("gos_table",
            () -> new GosTableBlock(BlockBehaviour.Properties.of()
                    .strength(3.5f)
                    .sound(SoundType.WOOD)
                    .requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> GOS_TABLE_ITEM = ITEMS.register("gos_table",
            () -> new BlockItem(GOS_TABLE.get(), new Item.Properties()));

    public static final RegistryObject<EntityType<PersonEntity>> PERSON = ENTITIES.register("person",
            () -> EntityType.Builder.of(PersonEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(8)
                    .build("person"));

    public static final RegistryObject<Item> PERSON_SPAWN_EGG = ITEMS.register("person_spawn_egg",
            () -> new ForgeSpawnEggItem(PERSON, 0x3b82f6, 0xf43f5e, new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> GOS_TAB = TABS.register("goscraft_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.goscraft_tab"))
                    .icon(() -> GOS_TABLE_ITEM.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(GOS_TABLE_ITEM.get());
                        output.accept(PERSON_SPAWN_EGG.get());
                    })
                    .build());

    public GosCraftMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        ENTITIES.register(modEventBus);
        TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerAttributes);
        modEventBus.addListener(this::registerSpawnPlacements);

        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.register(ClientSetup.class));

        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(NetworkHandler::register);
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(PERSON.get(), PersonEntity.createAttributes().build());
    }

    private void registerSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(PERSON.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                PersonEntity::checkPersonSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        GosCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.getServer() != null) {
            GosWorldData.tickServer(event.getServer());
        }
    }
}
