package com.grailwar.entity.servant.fate_zero;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.misc.SpartoiEntity;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Rider — Iskandar (Alexander the Great). King of Conquerors.
 * Via Expugnatio (Gordius Wheel), Ionioi Hetairoi (Army of the King), Charisma, Divinity.
 */
public class IskandarEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int GOLD = 0xFFF0C040, RED = 0xFFC03020, BRONZE = 0xFFB8860B, WHITE = 0xFFFFFFFF, SILVER = 0xFFC0C0C0;

    private int combo;
    private int comboTimer;
    private final List<SpartoiEntity> army = new java.util.ArrayList<>();
    private int armyUntil;

    private final ServantAction slash1 = act("attack1", 14).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.0f);
        if (t == 6) swing(4.2, 90, 1.1f, 0.6, new Vec3(1, 0.2, 0.3), new Vec3(0, 0, 1), 170, 1.3f, GOLD, RED);
    });
    private final ServantAction slash2 = act("attack2", 14).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 6) swing(4.2, 90, 1.1f, 0.6, new Vec3(-1, -0.3, 0.3), new Vec3(0, 0.2, 1), 160, 1.2f, GOLD, RED);
    });
    private final ServantAction charge = act("attack3", 22).rooted().cooldown(10).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) {
            sound(GWSounds.SWING_HEAVY, 1f, 0.9f);
            Vec3 d = aim().subtract(position());
            double len = Math.min(d.horizontalDistance(), 6) * 0.3;
            Vec3 h = new Vec3(d.x, 0, d.z).normalize().scale(len);
            setDeltaMovement(h.x, 0.35, h.z);
        }
        if (t == 12) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.5, 0), dirLocal(0, 1, 0.3), dirLocal(0, 0, 1), 180, 4.5f, GOLD, RED, 12).send(level());
            slam(c, 4.5, 2.0f, 1.5, GOLD, 0.6f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
            sound(GWSounds.WAR_HORN, 1f, 1.1f);
        }
    });

    /** Gordius Wheel: the lightning chariot tramples all. */
    private final ServantAction gordiusWheel = act("skill1", 30).cooldown(180).freeFacing().onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.iskandar.gordius");
            sound(GWSounds.WAR_HORN, 2f, 0.8f);
            sound(GWSounds.THUNDER, 1.5f, 1f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1, 0)).a(6).b(1).color(GOLD).life(16).send(level());
            Vfx.burst(level(), position().add(0, 1.5, 0), Vfx.P_SPARK, 40, 0.5f, 0.7f, GOLD, 20);
        }
        if (t >= 4 && t <= 24) {
            setNoGravity(true);
            Vec3 d = aimDir();
            if (d.horizontalDistance() < 0.1) d = forward();
            dashTo(aim(), 3.5);
            if (t % 2 == 0) {
                FxUtil.particle(level(), GWParticles.SPARK.get().opt(GOLD, 0.5f, 12, -0.02f, 0.85f, FxOptions.GLOWY | FxOptions.ANIMATED),
                        getX(), getY() + 1, getZ(), 8, 0.5, 0.6, 0.5, 0.05);
                FxUtil.particle(level(), GWParticles.SMOKE.get().opt(RED, 0.4f, 8, 0, 0.8f, FxOptions.SHRINK),
                        getX(), getY() + 0.5, getZ(), 6, 0.4, 0.3, 0.4, 0.03);
            }
            // Trample damage along path
            if (t % 3 == 0) {
                for (LivingEntity e : enemiesNear(position().add(0, 1, 0), 4.5)) {
                    if (strike(e, attackDamage() * 1.2f, meleeSource(), 1.5, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0));
                    }
                }
            }
        }
        if (t == 26) {
            setNoGravity(false);
            setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
            sound(GWSounds.BIG_IMPACT, 1.5f, 1f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(8).b(1).color(RED).life(14).send(level());
        }
    });

    /** Charisma: empowers self and nearby allies. */
    private final ServantAction charisma = act("skill2", 24).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.iskandar.charisma");
            sound(GWSounds.BARRIER, 1.4f, 1.1f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1, false, false));
            Vfx.of(VfxKind.AURA, position()).a(2f).color(GOLD).life(600).follow(this).variant(Vfx.P_GLOW).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(3f).color(GOLD).life(600).follow(this).send(level());
        }
        // Empower nearby allied servants
        if (t % 8 == 0) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(16),
                    ent -> ent instanceof com.grailwar.entity.servant.ServantEntity s && s.isContracted() && s.getOwnerUUID().equals(getOwnerUUID()))) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0, false, false));
                Vfx.burst(level(), e.position().add(0, 1, 0), Vfx.P_SPARK, 8, 0.2f, 0.2f, GOLD, 16);
            }
        }
    });

    /** Ionioi Hetairoi: summons the Army of the King. */
    private final ServantAction ionioiHetairoi = act("skill3", 50).rooted().cooldown(600).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.iskandar.ionioi");
            sound(GWSounds.WAR_HORN, 2.5f, 0.7f);
            sound(GWSounds.HOLY_CHOIR, 1.5f, 1.2f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(20f).b(2).d(15).colors(GOLD, RED).life(60).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x40F0C040).life(300).follow(this).send(level());
        }
        if (t == 20) {
            // Summon 20 Spartoi warriors
            clearArmy();
            armyUntil = tickCount + 300;
            for (int i = 0; i < 20; i++) {
                double ang = Math.toRadians(i * 18);
                double r = 6 + (i / 10) * 4;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                SpartoiEntity sp = new SpartoiEntity(level(), this);
                sp.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, random.nextFloat() * 360, 0);
                sp.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.army.warrior", i + 1));
                level().addFreshEntity(sp);
                army.add(sp);
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1f).b(3).colors(GOLD, RED).life(20).send(level());
            }
            sound(GWSounds.WAR_HORN, 1.5f, 1.3f);
        }
        if (t == 25) {
            // Order them to charge
            if (tg != null) {
                for (SpartoiEntity sp : army) {
                    if (sp.isAlive()) sp.setTarget(tg);
                }
            }
        }
    });

    /** Ionioi Hetairoi (NP version): the full Army of the King. */
    private final ServantAction np = act("np", 200).rooted().cinematic().clash(60, 80, 0xFFF0C040).onTick(this::npTick);

    /** Via Expugnatio - Gordius Wheel (Ultimate): The chariot's true lightning form. */
    private final ServantAction gordiusUltimate = act("skill4", 40).cooldown(240).freeFacing().onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.iskandar.gordius_ultimate");
            sound(GWSounds.WAR_HORN, 2.5f, 0.6f);
            sound(GWSounds.THUNDER, 2f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(8f).b(5).color(GOLD).life(20).variant(Vfx.P_EMBER).follow(this).send(level());
        }
        if (t >= 6 && t <= 30) {
            setNoGravity(true);
            Vec3 d = aimDir();
            if (d.horizontalDistance() < 0.1) d = forward();
            dashTo(aim(), 4.5);
            if (t % 2 == 0) {
                FxUtil.particle(level(), GWParticles.SPARK.get().opt(GOLD, 0.6f, 14, -0.02f, 0.9f, FxOptions.GLOWY | FxOptions.ANIMATED),
                        getX(), getY() + 1, getZ(), 12, 0.6, 0.8, 0.6, 0.05);
                FxUtil.particle(level(), GWParticles.SMOKE.get().opt(RED, 0.5f, 10, 0, 0.85f, FxOptions.SHRINK),
                        getX(), getY() + 0.5, getZ(), 8, 0.5, 0.4, 0.5, 0.03);
            }
            if (t % 2 == 0) {
                for (LivingEntity e : enemiesNear(position().add(0, 1, 0), 5.5)) {
                    if (strike(e, attackDamage() * 1.5f, meleeSource(), 2.0, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 1.0, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                    }
                }
            }
        }
        if (t == 32) {
            setNoGravity(false);
            setDeltaMovement(getDeltaMovement().multiply(0.15, 1, 0.15));
            sound(GWSounds.BIG_IMPACT, 2f, 0.9f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(12).b(1).color(RED).life(18).send(level());
            Vfx.flash(level(), position(), 1.5f, 100, 0xFFFFF0C0, 20);
        }
    });

    /** King's Charisma (Ultimate): The conqueror's presence empowers all allies to legend. */
    private final ServantAction charismaUltimate = act("skill5", 28).rooted().cooldown(400).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.iskandar.charisma_ultimate");
            sound(GWSounds.HOLY_CHOIR, 2f, 1.1f);
            sound(GWSounds.BARRIER, 1.6f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(16f).b(4).d(20).colors(GOLD, RED).life(30).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 14) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 800, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 800, 2));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 800, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800, 1));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 800, 3));
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 800, 0));
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(24),
                    ent -> ent instanceof com.grailwar.entity.servant.ServantEntity s && s.isContracted() && s.getOwnerUUID().equals(getOwnerUUID()))) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0));
                Vfx.burst(level(), e.position().add(0, 1, 0), Vfx.P_SPARK, 12, 0.3f, 0.3f, GOLD, 20);
            }
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(5f).color(0x40F0C040).life(800).follow(this).send(level());
            Vfx.of(VfxKind.AURA, position()).a(3f).color(GOLD).life(800).follow(this).variant(Vfx.P_GLOW).send(level());
            Vfx.burst(level(), position().add(0, 1.8, 0), Vfx.P_FEATHER, 40, 0.5f, 0.4f, GOLD, 25);
            Vfx.flash(level(), position(), 1.2f, 80, 0xFFFFF0C0, 15);
            sound(GWSounds.BUFF, 2f, 1.2f);
        }
    });

    /** Army of the King - Vanguard: Summons elite Spartoi champions. */
    private final ServantAction ionioiVanguard = act("skill6", 35).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.iskandar.vanguard");
            sound(GWSounds.WAR_HORN, 2f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).colors(GOLD, BRONZE).life(20).variant(Vfx.P_EMBER).send(level());
        }
        if (t == 18) {
            clearArmy();
            armyUntil = tickCount + 240;
            for (int i = 0; i < 12; i++) {
                double ang = Math.toRadians(i * 30);
                double r = 5 + random.nextDouble() * 3;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                SpartoiEntity sp = new SpartoiEntity(level(), this);
                sp.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, random.nextFloat() * 360, 0);
                sp.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.army.champion", i + 1));
                // Champion stats
                sp.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(120.0);
                sp.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(20.0);
                sp.heal(120.0f);
                level().addFreshEntity(sp);
                army.add(sp);
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1.5f).b(5).colors(GOLD, BRONZE).life(25).send(level());
            }
            sound(GWSounds.WAR_HORN, 1.8f, 1.2f);
            if (tg != null) {
                for (SpartoiEntity sp : army) {
                    if (sp.isAlive()) sp.setTarget(tg);
                }
            }
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(8).b(1).color(GOLD).life(16).send(level());
        }
    });

    public IskandarEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ISKANDAR;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Clean up dead army members
        army.removeIf(sp -> !sp.isAlive());
        if (armyUntil > 0 && tickCount >= armyUntil) clearArmy();
    }

    private void clearArmy() {
        for (SpartoiEntity soldier : army) if (soldier.isAlive()) soldier.discard();
        army.clear();
        armyUntil = 0;
    }

    @Override
    public void remove(RemovalReason reason) {
        clearArmy();
        super.remove(reason);
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 10 && dist < 30 && ready(gordiusUltimate) && random.nextInt(180) == 0) return gordiusUltimate;
        if (dist < 20 && ready(charismaUltimate) && (getHealth() < getMaxHealth() * 0.5f || army.size() < 3 || random.nextInt(200) == 0)) return charismaUltimate;
        if (dist > 10 && dist < 25 && ready(gordiusWheel) && random.nextInt(50) == 0) return gordiusWheel;
        if (dist < 18 && ready(charisma) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(100) == 0)) return charisma;
        if (ready(ionioiVanguard) && army.size() < 3 && random.nextInt(100) == 0) return ionioiVanguard;
        if (ready(ionioiHetairoi) && army.size() < 5 && random.nextInt(120) == 0) return ionioiHetairoi;
        if (dist <= 4.2 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 45;
            int c = combo++ % 3;
            return c == 0 ? slash1 : c == 1 ? slash2 : charge;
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
            // Phase 0: Charge - The King of Conquerors calls his army
            Vfx.npTitle(level(), position(), "grailwar.np.iskandar", GOLD, RED, 200);
            speak("grailwar.speech.iskandar.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.6f);
            sound(GWSounds.WAR_HORN, 2.2f, 0.7f);

            // Cinematic charge sequence
            Vfx.timeDilation(level(), position(), 1f, 70, 0.4f, 0.7f, 0.5f);
            Vfx.chromaticAberration(level(), position(), 0.5f, 60, 0.3f, 0.15f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x18F0C040).life(40).follow(this).send(level());

            // Lightning crackles around the chariot
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(10f).b(6).color(GOLD).life(40).variant(Vfx.P_EMBER).follow(this).send(level());
            Vfx.burst(level(), position().add(0, 2, 0), Vfx.P_EMBER, 40, 0.8f, 1.2f, GOLD, 30);
            Vfx.burst(level(), position().add(0, 2, 0), Vfx.P_SPARK, 30, 0.5f, 0.4f, RED, 25);
            Vfx.of(VfxKind.LIGHTNING, position().add(0, 2.5, 0)).dir(new Vec3(0, -5, 0)).a(0.15f).b(8).colors(GOLD, WHITE).life(12).range(64).send(level());
        }
        if (t == 12) {
            // War horn echoes across the battlefield
            sound(GWSounds.WAR_HORN, 3f, 0.6f);
            sound(GWSounds.THUNDER, 2f, 0.8f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1, 0)).a(15).b(1).color(GOLD).life(30).send(level());
            Vfx.flash(level(), position().add(0, 2, 0), 1f, 80, 0xFFFFF0C0, 15);
        }
        if (t >= 4 && t < 60 && t % 3 == 0) {
            // Lightning gathering
            Vfx.of(VfxKind.GATHER, position().add((random.nextDouble() - 0.5) * 8, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 8))
                    .a(5f + t * 0.05f).b(3).color(t % 6 == 0 ? GOLD : WHITE).life(10).variant(Vfx.P_EMBER).send(level());
        }
        if (t == 20) {
            Vfx.shake(level(), position(), 0.5f, 50, 40);
            Vfx.screenDistort(level(), position(), 1.0f, 25, 0.6f, 0.5f, 0.5f, 0);
        }
        if (t == 40) {
            sound(GWSounds.WAR_HORN, 2.5f, 0.8f);
            Vfx.timeDilation(level(), position(), 0.7f, 20, 0.6f, 0.8f, 0.5f);
        }
        if (t == 60) {
            speak("grailwar.speech.iskandar.np2");
            // Phase 1: Name card - Ionioi Hetairoi
            Vfx.npCinematic(level(), position(), 1, 25, true, true, ServantType.ISKANDAR.ordinal(), this);
        }
        if (t == 65) {
            // Phase 2: Reality Marble deploys - The endless plains
            Vfx.of(VfxKind.IONIOI_FIELD, position()).a(50).life(300).range(192).send(level());
            Vfx.of(VfxKind.REALITY_MARBLE, position()).dir(forward()).a(25f).b(3).colors(0xFFD4B88A, 0xFFF0D8A0).life(240).follow(this).range(192).send(level());
            Vfx.of(VfxKind.VAULT_STORM, position()).a(12f).colors(0xFFE8C060, 0xFFFFF0C0).life(60).range(160).send(level());

            // The vast army forms in ranked rows behind the King
            clearArmy();
            armyUntil = tickCount + 300;
            for (int i = 0; i < 100; i++) {
                int row = i / 15, column = i % 15;
                Vec3 raw = local((column - 7.0) * 1.8, 0, -8 - row * 2.2);
                Vec3 spawnPos = groundAt(raw.x, raw.z, raw.y);
                SpartoiEntity sp = new SpartoiEntity(level(), this);
                sp.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, getYRot(), 0);
                if (level().addFreshEntity(sp)) {
                    army.add(sp);
                    sp.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.army.warrior", i + 1));
                }
            }

            sound(GWSounds.WAR_HORN, 3f, 0.7f);
            sound(GWSounds.HOLY_CHOIR, 2f, 0.9f);
            Vfx.burst(level(), position().add(0, 0.5, -2), Vfx.P_SMOKE, 60, 0.5f, 1.0f, 0xFFD5B887, 40);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(GOLD).life(40).send(level());
            Vfx.shake(level(), position(), 1.2f, 100, 50);
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.5f, 128, 0xFFFFF0C0, 30);
        }
        if (t >= 70 && t <= 180) {
            // Army charges in waves
            if (tg != null && t % 8 == 0) {
                for (SpartoiEntity sp : army) {
                    if (sp.isAlive()) sp.setTarget(tg);
                }
            }

            // Ongoing effects
            if (t % 4 == 0) {
                Vec3 o = position();
                Vec3 d = forward();
                for (int i = 1; i <= 5; i++) {
                    Vec3 p = o.add(d.scale(i * 6 + (t - 70) * 0.8)).add(0, 0.1, 0);
                    Vfx.of(VfxKind.SHOCKWAVE, p).dir(d).a(4 + random.nextFloat() * 3).b(1).color(GOLD).life(12).send(level());
                    Vfx.burst(level(), p, Vfx.P_EMBER, 12, 0.4f, 0.3f, GOLD, 16);
                }
            }
            if (t % 12 == 0) {
                sound(GWSounds.WAR_HORN, 1.2f, 0.9f + random.nextFloat() * 0.3f);
            }
        }
        if (t == 90) {
            // Phase 3: The charge impacts
            Vfx.npCinematic(level(), position(), 3, 15, true, false, ServantType.ISKANDAR.ordinal(), this);
            Vec3 o = position().add(forward().scale(20));
            Vfx.shockwave(level(), o, 15, GOLD, 40, true);
            Vfx.of(VfxKind.CRITICAL_HIT, o).a(2f).b(6).color(WHITE).life(8).send(level());
            Vfx.of(VfxKind.TORRENT, position()).dir(forward().scale(80)).a(3.5f).colors(GOLD, RED).life(40).variant(1).range(256).send(level());
        }
        if (t == 120) {
            // Phase 4: The King leads from the front
            sound(GWSounds.WAR_HORN, 2.8f, 0.65f);
            sound(GWSounds.BIG_IMPACT, 2f, 0.7f);
            Vec3 o = position().add(forward().scale(30));
            Vfx.of(VfxKind.FLARE, o.add(0, 3, 0)).a(3f).color(GOLD).life(50).send(level());
            Vfx.of(VfxKind.LORDLESS_CAMELOT, o.add(0, -2, 0)).dir(forward()).a(12f).colors(SILVER, GOLD).life(40).range(200).send(level());
        }
        if (t >= 130 && t <= 180 && t % 5 == 0) {
            // Area damage along the charge path
            Vec3 o = position().add(forward().scale(15 + (t - 130) * 2.5));
            for (LivingEntity e : enemiesNear(o, 8)) {
                if (strike(e, attackDamage() * 2.5f, npSource(), 1.5, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 2.0, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                }
            }
        }
        if (t == 160) {
            // Finale
            Vfx.npCinematic(level(), position(), 4, 40, false, false, ServantType.ISKANDAR.ordinal(), this);
            Vec3 o = position().add(forward().scale(50));
            Vfx.of(VfxKind.CELESTIAL_CROSS, o.add(0, -1.5, 0)).dir(forward()).a(20).colors(GOLD, WHITE).life(40).range(256).send(level());
            Vfx.impactFrame(level(), o.add(0, 0.5, 0), Vfx.INK_GOLD, 8);
            Vfx.shockwave(level(), o, 25, GOLD, 60, true);
            Vfx.burst(level(), o, Vfx.P_FEATHER, 80, 1.0f, 0.8f, WHITE, 40);
            Vfx.burst(level(), o, Vfx.P_EMBER, 50, 1.2f, 0.6f, GOLD, 35);
        }
    }
}
