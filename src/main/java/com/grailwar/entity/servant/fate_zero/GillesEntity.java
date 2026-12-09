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
                level().addFreshEntity(ph);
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
            level().addFreshEntity(ph);
            summoned.add(ph);
            sound(GWSounds.SUMMON_BURST, 1.5f, 1.3f);
            Vfx.of(VfxKind.SHOCKWAVE, spawnPos).a(6).b(1).color(ELDERITCH).life(16).send(level());
            Vfx.burst(level(), spawnPos.add(0, 1, 0), Vfx.P_SMOKE, 30, 0.3f, 0.6f, VOID, 24);
        }
    });

    /** Grimoire of the Sun God: solar flare magic. */
    private final ServantAction solarFlare = act("skill3", 28).rooted().cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilles.solar");
            sound(GWSounds.NP_CHARGE, 1.8f, 1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 2, 0)).a(5f).b(4).color(GOLD).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 14) {
            sound(GWSounds.LASER, 2f, 1f);
            Vec3 o = position().add(0, 2, 0);
            Vec3 d = aimDir();
            if (Math.abs(d.y) > 0.5) d = new Vec3(d.x, Math.signum(d.y) * 0.5, d.z).normalize();
            Vec3 end = o.add(d.scale(30));
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(2.5f).b(3).c(3f).colors(0xFFF0C040, 0xFFFFFFFF).life(22).variant(0).range(160).send(level());
            Vfx.flash(level(), o, 0.8f, 56, 0xFFFFF0C0, 18);
            Vfx.shake(level(), o, 1.0f, 56, 20);
            for (LivingEntity e : enemiesInCapsule(o, end, 2.5)) {
                strike(e, magicPower() * 2.5f, magicSource(null), 0.5, true);
                e.igniteForSeconds(8);
                e.addEffect(new MobEffectInstance(GWEffects.THORN_CURSE, 400, 1));
            }
        }
    });

    /** Prelati's Spellbook (NP): The Dream of Prelati. Reality rewrites itself. */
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
        if (dist < 22 && ready(solarFlare) && random.nextInt(100) == 0) return solarFlare;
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

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.gilles", ELDERITCH, CRIMSON, 120);
            speak("grailwar.speech.gilles.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.6f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(15f).b(3).d(15).colors(ELDERITCH, CRIMSON).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(12f).color(0x304A0A4A).life(200).follow(this).send(level());
        }
        if (t == 20) speak("grailwar.speech.gilles.np2");
        if (t == 30) {
            // The spellbook opens - reality rewrites
            sound(GWSounds.RUPTURE, 2.5f, 1f);
            sound(GWSounds.HOLY_CHOIR, 1.5f, 0.8f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(18).b(1).color(ELDERITCH).life(28).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.0f, 80, 0xFF4A0A4A, 28);
            // Mass summon: 30 phantoms
            for (int i = 0; i < 30; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 5 + random.nextDouble() * 15;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                int variant = random.nextInt(5); // LION=0, KNIGHT=1, AMAZON=2, SWORDSMAN=3, WRAITH=4
                PhantomEntity ph = PhantomEntity.summon(this, variant, spawnPos, forward(), 0.8 + random.nextFloat() * 0.5, 400, attackDamage() * (0.8f + random.nextFloat() * 0.5f), ELDERITCH);
                level().addFreshEntity(ph);
                summoned.add(ph);
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1.2f).b(4).colors(ELDERITCH, CRIMSON).life(22).send(level());
            }
            sound(GWSounds.SUMMON_BURST, 2f, 1.2f);
        }
        if (t >= 40 && t <= 100 && t % 10 == 0) {
            // Reality distortion damage
            for (LivingEntity e : enemiesNear(position(), 20)) {
                if (strike(e, magicPower() * 1.5f, magicSource(null), 0.2, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add((random.nextDouble() - 0.5) * 0.5, 0.3, (random.nextDouble() - 0.5) * 0.5));
                    Vfx.burst(level(), e.position().add(0, 1, 0), Vfx.P_SMOKE, 10, 0.1f, 0.3f, VOID, 20);
                }
            }
            // Visual distortion
            Vfx.of(VfxKind.SPIRAL, position().add((random.nextDouble() - 0.5) * 30, 2, (random.nextDouble() - 0.5) * 30))
                    .a(0.1f).b(1f).color(ELDERITCH).life(6).variant(3).send(level());
        }
    }
}