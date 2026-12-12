package com.grailwar.entity.servant.fate_zero;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.misc.PhantomEntity;
import com.grailwar.entity.proj.MagicBoltEntity;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWEffects;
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

import javax.annotation.Nullable;
import java.util.List;

/**
 * Caster — Gilles de Rais (Bluebeard). Prelati's Spellbook summons eldritch horrors.
 * Monster Summoning, Prelati's Spellbook, Grimoire of the Sun God.
 */
public class GillesEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int DARK_BLUE = 0xFF1A1A4A, CRIMSON = 0xFF8B0000, VOID = 0xFF0A0A1A, ELDERITCH = 0xFF4A0A4A;

    private int spellTimer;
    private final List<PhantomEntity> summoned = new java.util.ArrayList<>();

    private final ServantAction bolt = act("attack1", 20).rooted().cooldown(20).onTick((t, tg) -> {
        if (t == 0) {
            sound(GWSounds.MAGIC_CAST, 1f, 1.1f);
            Vfx.of(VfxKind.GATHER, local(0, 2, 0.5)).a(2f).b(3).color(ELDERITCH).life(12).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 8 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 2, 0)).normalize();
            for (int i = 0; i < 3; i++) {
                Vec3 p = position().add(0, 2, 0).add(d.scale(i * 1.5));
                com.grailwar.entity.proj.MagicBoltEntity bolt = new com.grailwar.entity.proj.MagicBoltEntity(level(), this, com.grailwar.entity.proj.MagicBoltEntity.ARCANE, attackDamage() * 0.8f);
                bolt.setPos(p);
                bolt.setDeltaMovement(d.scale(1.2));
                level().addFreshEntity(bolt);
            }
        }
    });

    /** Summon eldritch abominations from the spellbook. */
    private final ServantAction summon = act("skill1", 30).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilles.summon");
            sound(GWSounds.MAGIC_CAST, 1.3f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(10).colors(ELDERITCH, CRIMSON).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12) {
            // Summon 3-5 phantoms
            int count = 3 + random.nextInt(3);
            for (int i = 0; i < count; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 3 + random.nextDouble() * 4;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                int variant = random.nextInt(5); // LION=0, KNIGHT=1, AMAZON=2, SWORDSMAN=3, WRAITH=4
                PhantomEntity ph = PhantomEntity.summon(this, variant, spawnPos, forward(), 0.7, 300, attackDamage() * 0.7f, ELDERITCH);
                ph.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.eldritch." + PhantomEntity.MODELS[variant].toLowerCase()));
                summoned.add(ph);
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1f).b(4).colors(ELDERITCH, CRIMSON).life(18).send(level());
            }
            sound(GWSounds.SUMMON_BURST, 1.2f, 1.1f);
        }
    });

    /** Prelati's Spellbook: rewrites reality, summons a greater horror. */
    private final ServantAction prelati = act("skill2", 40).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilles.prelati");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(ELDERITCH).life(24).variant(Vfx.P_GLOW).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(3).d(12).colors(ELDERITCH, VOID).life(30).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 20) {
            // Summon a greater phantom (Wraith or Lion)
            Vec3 spawnPos = position().add(forward().scale(5));
            PhantomEntity ph = PhantomEntity.summon(this, PhantomEntity.WRAITH, spawnPos, forward(), 1.2, 600, attackDamage() * 1.5f, ELDERITCH);
            ph.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.eldritch.greater_wraith"));
            summoned.add(ph);
            sound(GWSounds.SUMMON_BURST, 1.5f, 1.3f);
            Vfx.of(VfxKind.SHOCKWAVE, spawnPos).a(6).b(1).color(ELDERITCH).life(16).send(level());
            Vfx.burst(level(), spawnPos.add(0, 1, 0), Vfx.P_SMOKE, 30, 0.3f, 0.6f, VOID, 24);
        }
    });

    private final ServantAction tentacles = act("skill3", 28).rooted().cooldown(240).onTick((t, target) -> {
        if (t == 0) {
            Vec3 at = target != null && distanceToSqr(target) < 14 * 14 ? target.position() : position().add(forward().scale(4));
            actionAim = groundAt(at.x, at.z, at.y);
            Vfx.of(VfxKind.CIRCLE, actionAim.add(0, 0.06, 0)).a(2.5f).b(3).d(5).colors(ELDERITCH, CRIMSON)
                    .life(28).variant(Vfx.TEX_RUNE).send(level());
        }
        if (t != 14) return;
        Vfx.of(VfxKind.SEA_FIEND, actionAim).dir(forward()).a(2.85f).b(3.4f)
                .colors(0xFF41203B, 0xFFCA6582).life(39).variant(1).send(level());
        for (LivingEntity enemy : enemiesNear(actionAim, 2.5)) {
            if (strike(enemy, magicPower() * 1.4f, magicSource(null), 0.28, true)) {
                enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            }
        }
        sound(GWSounds.EARTH, 1.45f, 0.74f);
    });

    /** The grimoire summons a giant sea fiend. */
    private final ServantAction np = act("np", 120).rooted().cinematic().onTick(this::npTick);

    public static final int GOLD = 0xFFF0C040;

    public GillesEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.GILLES;
    }

    @Override
    public boolean isRanged() {
        return true;
    }

    @Override
    public double preferredRange() {
        return 18;
    }

    protected float magicPower() {
        return attackDamage();
    }

    @Override
    protected void serverTick() {
        summoned.removeIf(ph -> !ph.isAlive());
    }

    @Override
    public void remove(RemovalReason reason) {
        for (PhantomEntity ph : summoned) {
            if (ph.isAlive()) ph.discard();
        }
        super.remove(reason);
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 8 && ready(summon) && summoned.size() < 5 && random.nextInt(40) == 0) return summon;
        if (dist < 16 && ready(prelati) && random.nextInt(80) == 0) return prelati;
        if (dist < 22 && ready(tentacles) && random.nextInt(100) == 0) return tentacles;
        if (dist < 24 && ready(bolt)) return bolt;
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return np;
    }

    @Override
    protected float npManaCost() {
        return 90;
    }

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.gilles", ELDERITCH, CRIMSON, 108);
            sound(GWSounds.NP_CHARGE, 1.65f, 0.56f);
            Vec3 at = target != null && distanceToSqr(target) <= 16 * 16
                    ? target.position() : position().add(forward().scale(7));
            actionAim = groundAt(at.x, at.z, at.y);
            Vfx.of(VfxKind.CIRCLE, actionAim.add(0, 0.05, 0)).a(6f).b(4).d(9)
                    .colors(ELDERITCH, CRIMSON).life(109).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (tick == 22) {
            sound(GWSounds.SUMMON_BURST, 2.1f, 0.65f);
            Vfx.of(VfxKind.CLOUD, actionAim.add(0, 0.4, 0)).a(5.5f).colors(VOID, 0xFF622845).life(89).send(level());
            Vfx.of(VfxKind.SEA_FIEND, actionAim).dir(forward()).a(7.7f).b(6.2f)
                    .colors(0xFF452036, 0xFFA64C77).life(88).send(level());
        }
        if (tick == 39 || tick == 62 || tick == 85) {
            double angle = (tick - 39) * 0.091;
            for (int i = 0; i < 5; i++) {
                Vec3 direction = new Vec3(Math.cos(angle), 0, Math.sin(angle)).yRot(i * 1.257f);
                Vec3 tip = actionAim.add(direction.scale(6.5)).add(0, 0.9, 0);
                Vfx.slash(level(), tip, direction.yRot(1.57f), 1.7f, 142, 24, 0xFFB65C7C, 0xFF3C2241, 13);
                Vfx.burst(level(), tip, Vfx.P_SMOKE, 12, 0.35f, 0.3f, ELDERITCH, 18);
            }
            for (LivingEntity enemy : enemiesNear(actionAim, 6.9)) {
                if (strike(enemy, magicPower() * 1.25f, npSource(), 0.55, true)) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                    hitSpark(enemy, ELDERITCH);
                }
            }
            sound(GWSounds.RUPTURE, 1.65f, 0.62f);
        }
    }
}
