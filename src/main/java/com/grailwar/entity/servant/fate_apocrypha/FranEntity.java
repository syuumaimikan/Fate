package com.grailwar.entity.servant.fate_apocrypha;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Frankenstein (Berserker) - The Monster.
 * Blasted Tree, Galvanism, Monstrous Strength.
 * Artificial life, electricity, self-destruction.
 */
public class FranEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int FRANKENSTEIN_RED = 0xFF8B1A1A, FRANKENSTEIN_BLACK = 0xFF1A1A1A, ELECTRIC_BLUE = 0xFF00FFFF, GALVANISM_YELLOW = 0xFFFFD700;

    private int combo;
    private int comboTimer;
    private int galvanismStacks = 0;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 3) swing(3.5, 80, 1.2f, 0.55, new Vec3(0.7, 0, 0.3), new Vec3(0, 0, 1), 120, 1.1f, FRANKENSTEIN_RED, ELECTRIC_BLUE);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.2f);
        if (t == 3) swing(3.5, 80, 1.2f, 0.55, new Vec3(-0.7, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, FRANKENSTEIN_RED, ELECTRIC_BLUE);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 6) {
            Vec3 c = local(0, 0, 4.0);
            VfxMath.slash(position().add(0, 1.5, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 170, 3.5f, FRANKENSTEIN_RED, GALVANISM_YELLOW, 14).send(level());
            slam(c, 3.5, 1.8f, 1.3, FRANKENSTEIN_RED, 0.55f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Galvanism: Absorbs electricity, powers up. */
    private final ServantAction galvanism = act("skill1", 18).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.fran.galvanism");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(ELECTRIC_BLUE).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 9) {
            galvanismStacks = Math.min(10, galvanismStacks + 2);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, galvanismStacks / 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, galvanismStacks / 3 + 1));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, galvanismStacks / 3));
            heal(getMaxHealth() * 0.1f * galvanismStacks);
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.25f).b(12).colors(ELECTRIC_BLUE, GALVANISM_YELLOW).life(12).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
            speak("grailwar.speech.fran.charged");
        }
    });

    /** Monstrous Strength: Temporary rank-up of Strength. */
    private final ServantAction monstrousStrength = act("skill2", 20).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.fran.monstrous");
            sound(GWSounds.ROAR, 1.8f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(FRANKENSTEIN_RED, GALVANISM_YELLOW).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.3f).b(15).colors(FRANKENSTEIN_RED, ELECTRIC_BLUE).life(15).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.1f);
        }
    });

    /** Blasted Tree: Self-destructive lightning release. */
    private final ServantAction blastedTree = act("skill3", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.fran.blasted_tree");
            sound(GWSounds.NP_CHARGE, 2f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(8f).b(4).color(ELECTRIC_BLUE).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12) {
            // Release all galvanism stacks
            int stacks = galvanismStacks;
            galvanismStacks = 0;
            sound(GWSounds.LASER, 2f, 1.2f);
            sound(GWSounds.EXPLOSION, 2f, 1f);
            for (LivingEntity e : enemiesNear(position(), 10 + stacks * 2)) {
                float mult = 1.5f + stacks * 0.3f;
                if (strike(e, magicPower() * mult, magicSource(null), 0.8f + stacks * 0.1f, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1));
                }
            }
            // Self damage
            hurt(level().damageSources().magic(), getMaxHealth() * 0.15f);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(ELECTRIC_BLUE, GALVANISM_YELLOW).life(40).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(12 + stacks * 2).b(1).color(ELECTRIC_BLUE).life(25).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.2f, 128, ELECTRIC_BLUE, 40);
        }
    });

    /** Blasted Tree - Full Release: The tree of lightning that burns the world. */
    private final ServantAction np = act("np", 110).rooted().cinematic().onTick(this::npTick);

    public FranEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.FRAN;
    }

    protected float magicPower() {
        return attackDamage() * (1.3f + galvanismStacks * 0.15f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Electric particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(ELECTRIC_BLUE, GALVANISM_YELLOW).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(galvanism) && galvanismStacks < 8 && random.nextInt(80) == 0) return galvanism;
        if (dist < 10 && ready(monstrousStrength) && random.nextInt(100) == 0) return monstrousStrength;
        if (galvanismStacks > 3 && dist < 14 && ready(blastedTree) && random.nextInt(120) == 0) return blastedTree;
        if (dist <= 3.8 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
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

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.fran", ELECTRIC_BLUE, FRANKENSTEIN_RED, 110);
            speak("grailwar.speech.fran.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(14f).b(3).d(16).colors(ELECTRIC_BLUE, GALVANISM_YELLOW).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x3000FFFF).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.fran.np2");
        if (t == 25) {
            int stacks = galvanismStacks;
            galvanismStacks = 0;
            sound(GWSounds.LASER, 3f, 0.8f);
            sound(GWSounds.EXPLOSION, 2.5f, 0.7f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(60).colors(ELECTRIC_BLUE, GALVANISM_YELLOW).life(80).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(25).b(1).color(ELECTRIC_BLUE).life(40).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.6f, 128, ELECTRIC_BLUE, 60);
            Vfx.shake(level(), position(), 2.2f, 128, 60);
            // Blasted Tree - massive lightning
            for (LivingEntity e : enemiesNear(position(), 25)) {
                float mult = 3.0f + stacks * 0.2f;
                if (strike(e, magicPower() * mult, npSource(), 1.8f + stacks * 0.1f, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.5, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                }
            }
            // Lightning bolts everywhere
            for (int i = 0; i < 30; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 5 + random.nextDouble() * 20;
                Vec3 p = position().add(Math.cos(ang) * r, 1 + random.nextDouble() * 3, Math.sin(ang) * r);
                Vfx.of(VfxKind.BEAM, p).dir(new Vec3(0, -1, 0)).a(0.3f).b(4).colors(ELECTRIC_BLUE, GALVANISM_YELLOW).life(12).variant(1).send(level());
            }
            // Self damage
            hurt(level().damageSources().magic(), getMaxHealth() * 0.2f);
        }
        if (t >= 35 && t <= 100 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 28)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                }
            }
        }
    }
}