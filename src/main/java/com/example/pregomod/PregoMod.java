package com.example.pregomod;

import com.example.pregomod.network.ModNetwork;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(PregoMod.MOD_ID)
public class PregoMod {
    public static final String MOD_ID = "pregomod";

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    // O slot "head" do Curios é definido pela tag data/curios/tags/items/head.json
    public static final RegistryObject<Item> PREGO =
            ITEMS.register("prego", () -> new Item(new Item.Properties().stacksTo(1)));

    public PregoMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, PregoConfig.SPEC);
        ModNetwork.register();
    }
}
