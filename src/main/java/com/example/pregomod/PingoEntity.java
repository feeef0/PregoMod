package com.example.pregomod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;

/**
 * Pingo: NPC que troca a Máscara de Raposa-Ciano pelo Núcleo de Slime de Magma
 * e morre logo em seguida.
 */
public class PingoEntity extends PathfinderMob {
    private static final int LAVA_SEARCH_RADIUS = 12;

    private boolean traded = false;
    private int dyingTicks = 0;

    public PingoEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.4D));
        // Pingo se aproxima de quem segura a máscara
        this.goalSelector.addGoal(2, new TemptGoal(this, 1.1D, Ingredient.of(ModItems.FOX_MASK.get()), false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);

        if (held.is(ModItems.FOX_MASK.get())) {
            if (!this.level().isClientSide && !this.traded) {
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                ItemStack reward = new ItemStack(ModItems.MAGMA_CORE.get());
                if (!player.getInventory().add(reward)) {
                    player.drop(reward, false);
                }
                this.traded = true;
                this.dyingTicks = 40;
                this.getNavigation().stop();
                this.setNoAi(true);
                this.playSound(SoundEvents.VILLAGER_YES, 1.0F, 1.0F);
                if (this.level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            this.getX(), this.getY() + 1.0D, this.getZ(), 12, 0.4D, 0.6D, 0.4D, 0.02D);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (!this.level().isClientSide && hand == InteractionHand.MAIN_HAND && !this.traded) {
            player.displayClientMessage(Component.translatable("message.pregomod.pingo_hint"), true);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.traded) {
            this.dyingTicks--;
            if (this.dyingTicks == 10 && this.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.FLAME,
                        this.getX(), this.getY() + 1.0D, this.getZ(), 25, 0.3D, 0.6D, 0.3D, 0.05D);
            }
            if (this.dyingTicks <= 0 && this.isAlive()) {
                this.hurt(this.damageSources().genericKill(), Float.MAX_VALUE);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Traded", this.traded);
        tag.putInt("DyingTicks", this.dyingTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.traded = tag.getBoolean("Traded");
        this.dyingTicks = tag.getInt("DyingTicks");
        if (this.traded) {
            this.setNoAi(true);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    /** Spawn natural: grama com lava (rio/lago) por perto. Ovo, comando e spawner não têm restrição. */
    public static boolean checkPingoSpawn(EntityType<PingoEntity> type, ServerLevelAccessor level,
                                          MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) {
            return true;
        }
        if (!level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
            return false;
        }
        return hasLavaNearby(level, pos);
    }

    private static boolean hasLavaNearby(ServerLevelAccessor level, BlockPos origin) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -LAVA_SEARCH_RADIUS; dx <= LAVA_SEARCH_RADIUS; dx += 2) {
            for (int dz = -LAVA_SEARCH_RADIUS; dz <= LAVA_SEARCH_RADIUS; dz += 2) {
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue; // evita ler chunks fora da região durante a geração do mundo
                }
                for (int dy = -8; dy <= 3; dy += 2) {
                    p.set(x, origin.getY() + dy, z);
                    if (level.getFluidState(p).is(FluidTags.LAVA)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
