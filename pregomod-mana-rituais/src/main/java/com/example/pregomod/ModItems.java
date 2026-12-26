package com.example.pregomod;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, PregoMod.MOD_ID);

    public static final RegistryObject<Item> FOX_MASK = ITEMS.register("mascara_raposa_ciano",
            () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> MAGMA_CORE = ITEMS.register("nucleo_slime_magma",
            () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> PRIMORDIAL_FLAME = ITEMS.register("chama_primordial",
            () -> new PrimordialFlameItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .food(new FoodProperties.Builder().nutrition(4).saturationMod(0.6F).alwaysEat().build())));

    public static final RegistryObject<Item> PINGO_EGG = ITEMS.register("pingo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.PINGO, 0x392D4D, 0xE8641B, new Item.Properties()));

    public static final RegistryObject<Item> CHALK = ITEMS.register("giz",
            () -> new ChalkItem(new Item.Properties().durability(64)));

    private ModItems() {}
}
