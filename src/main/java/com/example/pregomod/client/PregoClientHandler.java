package com.example.pregomod.client;

import com.example.pregomod.PregoMod;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Tudo aqui roda SOMENTE no cliente. O "glowing" é aplicado apenas na cópia local
 * das entidades, então só quem está usando o Prego vê o brilho.
 */
@Mod.EventBusSubscriber(modid = PregoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class PregoClientHandler {

    /** Alcance máximo (em blocos) para ver o brilho. */
    private static final double RANGE = 64.0;
    /** Bit 6 do "shared flags" de Entity = glowing. */
    private static final int GLOWING_FLAG = 6;

    private static final Set<Entity> AFFECTED = Collections.newSetFromMap(new WeakHashMap<>());
    private static ClientLevel lastLevel = null;

    // Entity.setSharedFlag(int, boolean) é protegido: acessamos por reflexão.
    private static Method setFlagMethod = null;
    private static boolean searched = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player self = mc.player;

        if (level == null || self == null) {
            AFFECTED.clear();
            lastLevel = null;
            return;
        }
        if (level != lastLevel) { // trocou de mundo/dimensão
            AFFECTED.clear();
            lastLevel = level;
        }

        if (!isWearingPrego(self)) {
            for (Entity e : AFFECTED) restore(e);
            AFFECTED.clear();
            return;
        }

        double maxSqr = RANGE * RANGE;
        for (Entity e : level.entitiesForRendering()) {
            if (e == self) continue;
            if (e.distanceToSqr(self) <= maxSqr) {
                setGlowing(e, true); // reaplicado todo tick (o servidor pode sobrescrever)
                AFFECTED.add(e);
            } else if (AFFECTED.remove(e)) {
                restore(e);
            }
        }
    }

    /** Devolve o estado "real": só continua brilhando se tiver o efeito Glowing de verdade. */
    private static void restore(Entity e) {
        boolean realGlow = e instanceof LivingEntity le && le.hasEffect(MobEffects.GLOWING);
        setGlowing(e, realGlow);
    }

    private static void setGlowing(Entity e, boolean value) {
        if (!searched) {
            searched = true;
            setFlagMethod = findSetSharedFlag();
            if (setFlagMethod == null) {
                LogUtils.getLogger().error("[Prego] Nao encontrei Entity.setSharedFlag; o brilho nao vai funcionar.");
            }
        }
        if (setFlagMethod == null) return;
        try {
            setFlagMethod.invoke(e, GLOWING_FLAG, value);
        } catch (ReflectiveOperationException ex) {
            LogUtils.getLogger().error("[Prego] Falha ao aplicar glowing", ex);
            setFlagMethod = null;
        }
    }

    /** Procura o método void (int, boolean) de Entity, pelo nome (SRG ou mapeado) ou, se único, pela assinatura. */
    private static Method findSetSharedFlag() {
        Method onlyCandidate = null;
        int candidates = 0;
        for (Method m : Entity.class.getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (Modifier.isStatic(m.getModifiers()) || m.getReturnType() != void.class) continue;
            if (p.length != 2 || p[0] != int.class || p[1] != boolean.class) continue;
            if (m.getName().equals("m_20115_") || m.getName().equals("setSharedFlag")) {
                m.setAccessible(true);
                return m;
            }
            onlyCandidate = m;
            candidates++;
        }
        if (candidates == 1) {
            onlyCandidate.setAccessible(true);
            return onlyCandidate;
        }
        return null;
    }

    /** True se o Prego estiver no slot "head" do Curios. */
    private static boolean isWearingPrego(Player player) {
        return CuriosApi.getCuriosInventory(player).resolve()
                .flatMap(handler -> handler.getStacksHandler("head"))
                .map(stacksHandler -> {
                    var stacks = stacksHandler.getStacks();
                    for (int i = 0; i < stacks.getSlots(); i++) {
                        if (stacks.getStackInSlot(i).is(PregoMod.PREGO.get())) return true;
                    }
                    return false;
                })
                .orElse(false);
    }
}
