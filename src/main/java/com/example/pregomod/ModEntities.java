package com.example.pregomod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, PregoMod.MOD_ID);

    public static final RegistryObject<EntityType<PingoEntity>> PINGO = ENTITIES.register("pingo",
            () -> EntityType.Builder.of(PingoEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build(new ResourceLocation(PregoMod.MOD_ID, "pingo").toString()));

    private ModEntities() {}
}
