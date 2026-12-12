package com.grailwar.entity.servant.fate_apocrypha;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Siegfried - Saber of Black.
 * Armor of Fafnir, Balmung, Dragon Slayer.
 * Bathed in dragon blood, invulnerable except back.
 */
public class SiegfriedEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int DRAGON_BLUE = 0xFF1E4A8A, DRAGON_GOLD = 0xFF1E90FF, FAFNIR_GOLD = 0xFFFFD700, BALMUNG_SILVER = 0xFFC0C0C0;

    private int combo;
    private int comboTimer;
    private static final TagKey<EntityType<?>> DRAGONS = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("grailwar", "dragons"));
    private int goldenRuleTicks;
    private int dragonSlayerTicks;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(0.7, 0, 0.4), new Vec3(0, 0, 1), 130, 1.1f, DRAGON_BLUE, DRAGON_GOLD);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.2f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(-0.7, 0, 0.4), new Vec3(0, 0.1, 1), 120, 1.0f, DRAGON_BLUE, DRAGON_GOLD);
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 7) {
            Vec3 c = local(0, 0, 4.0);
            VfxMath.slash(position().add(0, 1.6, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 180, 3.8f, DRAGON_BLUE, BALMUNG_SILVER, 14).send(level());
            slam(c, 3.8, 2.0f, 1.4, DRAGON_BLUE, 0.6f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Golden Rule increases the rate at which combat builds up magical energy. */
    private final ServantAction goldenRule = act("skill1", 20).rooted().cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.siegfried.golden_rule");
            sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        }
        if (t == 10) {
            goldenRuleTicks = 300;
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_GLOW, 20, 0.25f, 0.25f, FAFNIR_GOLD, 16);
            sound(GWSounds.BUFF, 1.2f, 1.15f);
        }
    });

    /** Disengage removes harmful effects and restores health. */
    private final ServantAction disengage = act("skill2", 18).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.siegfried.disengage");
            sound(GWSounds.MAGIC_CAST, 1.0f, 1.2f);
        }
        if (t == 9) {
            getActiveEffects().stream().map(MobEffectInstance::getEffect)
                    .filter(effect -> !effect.value().isBeneficial()).toList().forEach(this::removeEffect);
            heal(getMaxHealth() * 0.2f);
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_GLOW, 16, 0.2f, 0.2f, DRAGON_GOLD, 15);
            sound(GWSounds.BUFF, 1.2f, 1.25f);
        }
    });

    /** Dragon Slayer increases damage against entities with the dragon trait. */
    private final ServantAction dragonSlayer = act("skill3", 18).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.siegfried.dragon_slayer");
            sound(GWSounds.ROAR, 1.8f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(DRAGON_GOLD, FAFNIR_GOLD).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            dragonSlayerTicks = 300;
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.25f).b(12).colors(DRAGON_GOLD, DRAGON_BLUE).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.2f);
        }
    });

    /** Balmung - Full Release: The sword that twilight of the gods. */
    private final ServantAction np = act("np", 78).rooted().cinematic().clash(25, 40, 0xFF4BD6B9).onTick(this::npTick);

    public SiegfriedEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.SIEGFRIED;
    }

    protected float magicPower() {
        return attackDamage() * 1.4f;
    }

    @Override
    public void addNp(float amount) {
        super.addNp(amount * (goldenRuleTicks > 0 ? 1.5f : 1f));
    }

    @Override
    protected float modifyIncomingDamage(DamageSource source, float amount) {
        Entity direct = source.getDirectEntity();
        if (direct == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        Vec3 approach = direct.position().subtract(position()).multiply(1, 0, 1);
        // Minecraft damage does not identify a precise body part: a narrow rear cone approximates the leaf mark.
        boolean exposedBack = approach.lengthSqr() > 1.0e-4 && approach.normalize().dot(forward()) < -0.8;
        return exposedBack ? amount : amount * 0.3f;
    }

    @Override
    public boolean strike(LivingEntity target, float damage, DamageSource source, double knock, boolean pierceIFrames) {
        if (target.getType().is(DRAGONS)) damage *= dragonSlayerTicks > 0 ? 1.75f : 1.25f;
        return super.strike(target, damage, source, knock, pierceIFrames);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (goldenRuleTicks > 0) goldenRuleTicks--;
        if (dragonSlayerTicks > 0) dragonSlayerTicks--;
        // Dragon particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.6 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(DRAGON_BLUE, DRAGON_GOLD).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (getHealth() < getMaxHealth() * 0.65f && ready(disengage) && random.nextInt(80) == 0) return disengage;
        if (goldenRuleTicks == 0 && ready(goldenRule) && random.nextInt(100) == 0) return goldenRule;
        if (dist < 14 && ready(dragonSlayer) && random.nextInt(100) == 0) return dragonSlayer;
        if (dist <= 4.2 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 35;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return np;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.siegfried", DRAGON_BLUE, DRAGON_GOLD, 75);
            sound(GWSounds.NP_CHARGE, 1.6f, 0.9f);
        }
        if (tick == 10) {
            Vfx.of(VfxKind.GATHER, local(0.36, 1.55, 0.45)).a(2.0f).b(3)
                    .colors(DRAGON_BLUE, DRAGON_GOLD).life(17).variant(Vfx.P_GLOW).send(level());
        }
        if (tick == 15 || tick == 21) {
            Vec3 gem = local(0.36, 1.55, 0.45);
            Vfx.flare(level(), gem, 0.42f + (tick - 15) * 0.035f, 0xFF41D6FF, 9);
            Vfx.of(VfxKind.LIGHTNING, gem.add(dirLocal(-0.8, 0.5, 0)))
                    .dir(dirLocal(1.45, -0.25, 0.4)).a(0.045f).b(0.3f)
                    .colors(0xFF42CDFF, 0xFFE4FCFF).life(8).variant(2).send(level());
        }
        if (tick != 25) return;
        Vec3 from = local(0, 1.2, 0.7);
        Vec3 direction = aimDir();
        Vec3 end = from.add(direction.scale(40));
        var block = level().clip(new net.minecraft.world.level.ClipContext(from, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (block.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) end = block.getLocation();
        Vfx.slash(level(), from.add(direction.scale(2.0)), dirLocal(0, 0.5, 1), 4.6f, 190, -35,
                0xFF7DDEDF, 0xFFFFD4A0, 16);
        Vfx.slash(level(), from.add(direction.scale(4.0)), dirLocal(0, 0.5, 1), 6.0f, 150, -35,
                0xFF48BFE9, 0xFFFFCE70, 13);
        Vfx.slash(level(), from.add(direction.scale(7.0)), dirLocal(0, 0.5, 1), 7.0f, 130, -35,
                0xFF5DCCF0, 0xFFFFDDA0, 10);
        Vfx.of(VfxKind.BEAM, from).dir(end.subtract(from)).a(2.3f).b(7).c(4)
                .colors(0xFF74CFE0, 0xFFFFD8AE).life(21).range(100).send(level());
        for (int i = 0; i < 3; i++) {
            Vfx.of(VfxKind.SPIRAL, from).dir(end.subtract(from)).a(0.4f + i * 0.32f).b(5)
                    .colors(DRAGON_BLUE, DRAGON_GOLD).life(20).variant(Vfx.P_GLOW).send(level());
        }
        Vfx.burst(level(), end, Vfx.P_SHARD, 28, 0.5f, 0.33f, DRAGON_GOLD, 23);
        sound(GWSounds.NP_RELEASE, 2.0f, 0.95f);
        for (LivingEntity enemy : enemiesInCapsule(from, end, 2.0)) {
            if (strike(enemy, magicPower() * 4.3f, npSource(), 1.2, true)) hitSpark(enemy, DRAGON_BLUE);
        }
    }
}
