package com.grailwar.entity.servant.tsukihime_knk;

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
 * Araya Souren - Caster / Origin Awakener.
 * Boundary manipulation, Origin detection, Stigmata, Enlightenment.
 * Master of the Unified Language, seeks the Root through the Araya family's accumulation.
 */
public class ArayaSourenEntity extends ServantEntity {
    public static final int BOUNDARY_WHITE = 0xFFFFFFFF, ORIGIN_GOLD = 0xFFFFD700, STIGMATA_RED = 0xFF8B0000, ENLIGHTENMENT_BLUE = 0xFF4169E1, VOID_BLACK = 0xFF0A0A0A;

    private int combo;
    private int comboTimer;
    private int boundaryLayers = 3;
    private boolean enlightenmentActive = false;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.3f);
        if (t == 2 && tg != null) {
            // Boundary slash - cuts through space
            VfxMath.slash(position().add(0, 1.6, 0), dirLocal(0.6, 0, 0.3), dirLocal(0, 0, 1), 100, 2.5f, BOUNDARY_WHITE, ORIGIN_GOLD, 8).send(level());
            strike(tg, attackDamage() * 1.2f, meleeSource(), 0.4, true); // pierceIFrames = true (boundary ignores defense)
        }
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.4f);
        if (t == 2 && tg != null) {
            // Stigmata strike
            VfxMath.slash(position().add(0, 1.6, 0), dirLocal(-0.6, 0, 0.3), dirLocal(0, 0.1, 1), 110, 2.8f, STIGMATA_RED, BOUNDARY_WHITE, 9).send(level());
            strike(tg, attackDamage() * 1.3f, meleeSource(), 0.5, true);
        }
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 4 && tg != null) {
            // Origin contact - instant kill attempt on weak enemies
            Vec3 c = local(0, 0, 3.5);
            slam(c, 3.0, 2.0f, 1.2, ORIGIN_GOLD, 0.6f);
            sound(GWSounds.RUPTURE, 1.0f, 1.2f);
        }
    });

    /** Boundary Manipulation: Creates impassable walls, separates space. */
    private final ServantAction boundaryField = act("skill1", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.araya.boundary");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.6, 0)).a(8f).b(4).color(BOUNDARY_WHITE).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.SEAL, 1.8f, 1.2f);
            Vec3 targetPos = tg.position().add(0, tg.getBbHeight() * 0.5, 0);
            // Create boundary walls around target
            for (int i = 0; i < 6; i++) {
                double ang = i * Math.PI * 2 / 6;
                Vec3 wallPos = targetPos.add(Math.cos(ang) * 3, 1, Math.sin(ang) * 3);
                Vfx.of(VfxKind.SHIELD, wallPos).a(4f).b(2).colors(BOUNDARY_WHITE, ENLIGHTENMENT_BLUE).life(300).send(level());
            }
            for (LivingEntity e : enemiesNear(targetPos, 5)) {
                if (strike(e, magicPower() * 2.2f, magicSource(null), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 4));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                }
            }
            boundaryLayers = Math.min(5, boundaryLayers + 1);
        }
    });

    /** Origin Detection: Sees the Origin of all things, exploits weaknesses. */
    private final ServantAction originSight = act("skill2", 25).rooted().cooldown(140).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.araya.origin");
            sound(GWSounds.NP_CHARGE, 1.6f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(15).colors(ORIGIN_GOLD, BOUNDARY_WHITE).life(22).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.CRITICAL_HIT, 1.8f, 1.3f);
            Vec3 targetPos = tg.position().add(0, tg.getBbHeight() * 0.5, 0);
            // Origin line visual
            Vfx.of(VfxKind.BEAM, position().add(0, 1.7, 0)).dir(targetPos.subtract(position().add(0, 1.7, 0)).normalize().scale(5)).a(0.4f).b(5).colors(ORIGIN_GOLD, STIGMATA_RED).life(12).variant(2).send(level());
            for (LivingEntity e : enemiesNear(targetPos, 6)) {
                if (strike(e, magicPower() * 3.0f, magicSource(null), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 500, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 500, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 500, 2));
                }
            }
            boundaryLayers = Math.min(5, boundaryLayers + 1);
        }
    });

    /** Enlightenment: Unified Language, transcends magecraft. */
    private final ServantAction enlightenment = act("skill3", 30).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.araya.enlightenment");
            sound(GWSounds.HOLY_CHOIR, 1.8f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(15f).color(0x404169E1).life(100).follow(this).send(level());
        }
        if (t == 15) {
            this.enlightenmentActive = true;
            heal(getMaxHealth() * 0.3f);
            boundaryLayers = 5;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 600, 3));
            for (LivingEntity e : enemiesNear(position(), 20)) {
                e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 500, 2));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 500, 3));
                e.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 500, 2));
            }
            for (LivingEntity e : alliesNear(position(), 20)) {
                e.heal(e.getMaxHealth() * 0.2f);
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
                e.addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 2));
                e.removeAllEffects();
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.5f).b(25).colors(ENLIGHTENMENT_BLUE, ORIGIN_GOLD).life(25).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
            speak("grailwar.speech.araya.enlightenment_active");
        }
    });

    /** Araya's Stigmata - Boundless Boundary: Opens path to the Root. */
    private final ServantAction np = act("np", 150).rooted().cinematic().onTick(this::npTick);

    public ArayaSourenEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ARAYA_SOUREN;
    }

    protected float magicPower() {
        return attackDamage() * (enlightenmentActive ? 2.5f : 1.6f) * (1.0f + boundaryLayers * 0.1f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Boundary particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.6 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.15, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.1f).b(1).colors(BOUNDARY_WHITE, ORIGIN_GOLD).life(25).send(level());
        }
        // Boundary layer regeneration
        if (tickCount % 300 == 0 && boundaryLayers < 5) boundaryLayers++;
        // Enlightenment visual
        if (enlightenmentActive && tickCount % 10 == 0) {
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(20f).color(0x304169E1).life(20).follow(this).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (boundaryLayers < 2 && ready(boundaryField) && random.nextInt(80) == 0) return boundaryField;
        if (dist < 15 && ready(originSight) && random.nextInt(100) == 0) return originSight;
        if (!enlightenmentActive && dist < 18 && ready(enlightenment) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(150) == 0)) return enlightenment;
        if (dist <= 4.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 25;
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
            Vfx.npTitle(level(), position(), "grailwar.np.araya_souren", BOUNDARY_WHITE, ORIGIN_GOLD, 150);
            speak("grailwar.speech.araya.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(20f).b(5).d(25).colors(BOUNDARY_WHITE, ORIGIN_GOLD).life(140).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(25f).color(0x40FFFFFF).life(300).follow(this).send(level());
        }
        if (t == 30) speak("grailwar.speech.araya.np2");
        if (t == 35) {
            boundaryLayers = 5;
            this.enlightenmentActive = true;
            sound(GWSounds.RUPTURE, 3f, 0.6f);
            sound(GWSounds.HOLY_CHOIR, 2.5f, 0.9f);
            Vfx.of(VfxKind.PILLAR, position()).a(5f).b(80).colors(BOUNDARY_WHITE, ORIGIN_GOLD).life(100).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(28).b(1).color(ENLIGHTENMENT_BLUE).life(60).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.6, 0), 2.0f, 256, BOUNDARY_WHITE, 80);
            Vfx.shake(level(), position(), 2.8f, 256, 80);
            // Boundless Boundary - opens path to Root, erases existence
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 5.5f, npSource(), 3.5, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 2.0, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 500, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 500, 4));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 500, 4));
                    e.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 500, 3));
                }
            }
            // Boundary walls expansion
            for (int i = 0; i < 12; i++) {
                double ang = i * Math.PI * 2 / 12;
                double r = 8 + random.nextDouble() * 15;
                Vec3 p = position().add(Math.cos(ang) * r, 1, Math.sin(ang) * r);
                Vfx.of(VfxKind.SHIELD, p).a(5f).b(3).colors(BOUNDARY_WHITE, ORIGIN_GOLD).life(100).send(level());
            }
        }
        if (t >= 50 && t <= 140 && t % 4 == 0) {
            for (LivingEntity e : enemiesNear(position(), 30)) {
                if (strike(e, magicPower() * 3.5f, npSource(), 2.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 150, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                }
            }
            // Ongoing boundary field
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(35f).color(0x30FFFFFF).life(20).follow(this).send(level());
        }
    }
}