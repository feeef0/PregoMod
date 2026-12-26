package com.example.pregomod;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PregoMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("pregomod",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.pregomod"))
                    .icon(() -> new ItemStack(ModItems.PRIMORDIAL_FLAME.get()))
                    .displayItems((params, output) -> {
                        output.accept(PregoMod.PREGO.get());
                        output.accept(ModItems.FOX_MASK.get());
                        output.accept(ModItems.MAGMA_CORE.get());
                        output.accept(ModItems.PRIMORDIAL_FLAME.get());
                        output.accept(ModItems.PINGO_EGG.get());
                        output.accept(ModItems.CHALK.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
