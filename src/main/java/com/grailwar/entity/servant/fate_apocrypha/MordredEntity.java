package com.grailwar.entity.servant.fate_apocrypha;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Mordred - Saber/Saber of Red.
 * Clarent Blood Arthur, Secret of Pedigree, Mana Burst.
 * Rebellion against father, Clarent the Radiant Sword.
 */
public class MordredEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int BLOOD_RED = 0xFFDC143C, DARK_RED = 0xFF8B0000, SILVER = 0xFFC0C0C0, REBELLION_BLACK = 0xFF1A1A1A;

    private int combo;
    private int comboTimer;
    public boolean helmRemoved() { return hasFlag(F_MORDRED_UNHELMED); }

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.1f);
        if (t == 3) swing(3.5, 80, 1.1f, 0.55, new Vec3(0.7, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, BLOOD_RED, SILVER);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.2f);
        if (t == 3) swing(3.5, 80, 1.1f, 0.55, new Vec3(-0.7, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, BLOOD_RED, SILVER);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 6) {
            Vec3 c = local(0, 0, 3.5);
            VfxMath.slash(position().add(0, 1.5, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 170, 3.5f, BLOOD_RED, SILVER, 12).send(level());
            slam(c, 3.5, 1.8f, 1.3, BLOOD_RED, 0.55f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Mana Burst: Infuses weapon with magical energy. */
    private final ServantAction manaBurst = act("skill1", 18).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mordred.mana_burst");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(BLOOD_RED).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.25f).b(15).colors(BLOOD_RED, DARK_RED).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.1f);
        }
    });

    /** Secret of Pedigree: Removes helm, reveals true power. */
    private final ServantAction secretOfPedigree = act("skill2", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mordred.pedigree");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(BLOOD_RED, REBELLION_BLACK).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12) {
            revealHelm();
            for (MobEffectInstance effect : java.util.List.copyOf(getActiveEffects())) {
                if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) removeEffect(effect.getEffect());
            }
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 1));
            addNp(20);
            sound(GWSounds.SHING, 1.1f, 1.2f);
            speak("grailwar.speech.mordred.helm_off");
        }
    });

    /** Rebellion Against My Beautiful Father: Anti-father buff. */
    private final ServantAction rebellion = act("skill3", 20).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mordred.rebellion");
            sound(GWSounds.ROAR, 1.8f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x408B0000).life(50).follow(this).send(level());
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.3f).b(18).colors(BLOOD_RED, REBELLION_BLACK).life(18).send(level());
            sound(GWSounds.BUFF, 1.5f, 1f);
        }
    });

    /** Mana Burst (Red): The rebellion's fire engulfs the blade. */
    private final ServantAction manaBurstRed = act("skill4", 20).cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mordred.burst_red");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1f);
            sound(GWSounds.NP_CHARGE, 1.3f, 0.8f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(5).b(1).color(BLOOD_RED).life(12).send(level());
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_FLAME, 35, 0.3f, 0.4f, BLOOD_RED, 14);
        }
        if (t >= 2 && t <= 12) {
            Vec3 to = aim().subtract(position());
            if (to.horizontalDistance() > 2.2) dashTo(aim(), 2.0);
            else setDeltaMovement(getDeltaMovement().multiply(0.3, 1, 0.3));
            FxUtil.particle(level(), GWParticles.FLAME.get().opt(BLOOD_RED, 0.6f, 12, -0.02f, 0.85f, FxOptions.GLOWY | FxOptions.ANIMATED),
                    getX(), getY() + 1, getZ(), 8, 0.4, 0.5, 0.4, 0.05);
            if (t % 2 == 0 && tg != null) {
                swing(3.8, 85, 1.2f, 0.6, new Vec3(1, 0.2, 0.3), new Vec3(0, 0, 1), 140, 1.2f, BLOOD_RED, SILVER);
                strike(tg, attackDamage() * 1.3f, meleeSource(), 0.8, true);
            }
        }
        if (t == 14) {
            setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
            sound(GWSounds.SWING_HEAVY, 1f, 1.2f);
            swing(4.2, 90, 1.5f, 1.0, new Vec3(1, 0.3, 0.2), new Vec3(0, 0, 1), 180, 1.3f, BLOOD_RED, SILVER);
            Vfx.of(VfxKind.SHOCKWAVE, local(0, 1.1, 1.5)).dir(forward()).a(4f).b(1).color(BLOOD_RED).life(10).send(level());
        }
    });

    /** Blood of the Dragon: The dragon's blood surges, granting overwhelming power. */
    private final ServantAction bloodOfDragon = act("skill5", 30).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mordred.dragon_blood");
            sound(GWSounds.ROAR, 2f, 0.8f);
            sound(GWSounds.NP_CHARGE, 2f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(7f).b(5).colors(BLOOD_RED, DARK_RED).life(20).variant(Vfx.P_EMBER).send(level());
        }
        if (t == 15) {
            revealHelm();
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 4));
            heal(getMaxHealth() * 0.3f);
            sound(GWSounds.BUFF, 2f, 1.1f);
            sound(GWSounds.HEAL, 1.5f, 1f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.5f).b(25).colors(BLOOD_RED, DARK_RED).life(20).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(4f).color(0x608B0000).life(600).follow(this).send(level());
            Vfx.flash(level(), position(), 1.5f, 100, 0xFFFF4054, 20);
        }
    });

    /** Clarent - Rebellion Unleashed: The radiant sword's true radiance. */
    private final ServantAction clarentUnleashed = act("skill6", 40).rooted().cinematic().cooldown(280).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mordred.clarent_unleashed");
            sound(GWSounds.NP_CHARGE, 2.2f, 0.7f);
            Vfx.of(VfxKind.GATHER, local(0.24, 1.38, 0.7)).a(6f).b(4).colors(BLOOD_RED, SILVER).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 22 && tg != null) {
            sound(GWSounds.NP_RELEASE, 3f, 0.8f);
            sound(GWSounds.SHING, 2f, 1.2f);
            Vec3 from = local(0.24, 1.38, 0.7);
            Vec3 d = aimDir();
            double reach = tg == null ? 35 : Math.min(42, Math.max(5, from.distanceTo(tg.getBoundingBox().getCenter()) + 2.0));
            Vec3 end = from.add(d.scale(reach));
            Vfx.of(VfxKind.BEAM, from).dir(end.subtract(from)).a(2.5f).b(6).c(5f)
                    .colors(0xFFD22635, 0xFFFFD0B9).life(30).send(level());
            Vfx.of(VfxKind.TORRENT, from).dir(end.subtract(from)).a(3.5f).colors(BLOOD_RED, SILVER).life(28).variant(1).send(level());
            Vfx.of(VfxKind.LIGHTNING, from).dir(end.subtract(from)).a(0.1f).b(8)
                    .colors(BLOOD_RED, SILVER).life(18).variant(2).send(level());
            Vfx.shockwave(level(), position().add(0, 0.2, 0), 15, BLOOD_RED, 25, true);
            Vfx.flash(level(), from, 1.8f, 100, 0xFFFF4054, 15);
            Vfx.shake(level(), from, 1.3f, 70, 25);
            for (LivingEntity e : enemiesInCapsule(from, end, 2.5)) {
                if (strike(e, magicPower() * 3.5f, npSource(), 1.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                }
            }
            Vfx.burst(level(), end, Vfx.P_SHARD, 20, 0.6f, 0.4f, SILVER, 18);
            Vfx.burst(level(), end, Vfx.P_EMBER, 25, 1f, 0.5f, BLOOD_RED, 22);
        }
    });

    /** Clarent Blood Arthur: The Radiant Sword of Rebellion. */
    private final ServantAction np = act("np", 72).rooted().cinematic().clash(25, 40, 0xFFFF4054).onTick(this::npTick);

    public MordredEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.MORDRED;
    }

    protected float magicPower() {
        return attackDamage() * (helmRemoved() ? 1.8f : 1.4f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Blood particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(BLOOD_RED, DARK_RED).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 8 && dist < 22 && ready(manaBurstRed) && random.nextInt(100) == 0) return manaBurstRed;
        if (dist < 15 && ready(bloodOfDragon) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(200) == 0)) return bloodOfDragon;
        if (dist > 6 && dist < 20 && ready(clarentUnleashed) && helmRemoved() && random.nextInt(150) == 0) return clarentUnleashed;
        if (dist < 12 && ready(manaBurst) && random.nextInt(80) == 0) return manaBurst;
        if (!helmRemoved() && dist < 14 && ready(secretOfPedigree) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(120) == 0)) return secretOfPedigree;
        if (dist < 10 && ready(rebellion) && random.nextInt(100) == 0) return rebellion;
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

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("MordredUnhelmed", helmRemoved());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFlag(F_MORDRED_UNHELMED, tag.getBoolean("MordredUnhelmed"));
    }

    private void revealHelm() {
        if (helmRemoved()) return;
        setFlag(F_MORDRED_UNHELMED, true);
        Vfx.burst(level(), position().add(0, 1.6, 0), Vfx.P_SHARD, 12, 0.18f, 0.2f, SILVER, 12);
        sound(GWSounds.SHING, 0.8f, 1.3f);
    }

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            revealHelm();
            Vfx.npTitle(level(), position(), "grailwar.np.mordred", BLOOD_RED, SILVER, 70);
            sound(GWSounds.NP_CHARGE, 1.8f, 0.75f);
        }
        if (tick == 7 || tick == 13 || tick == 19) {
            Vec3 blade = local(0.34, 2.1, 0.43);
            for (int i = 0; i < 3; i++) {
                Vec3 branch = dirLocal((i - 1) * 0.81, 0.45, 0.2).scale(2.2 + i * 0.25);
                Vfx.of(VfxKind.LIGHTNING, blade).dir(branch).a(0.063f).b(0.55f)
                        .colors(BLOOD_RED, 0xFFFFA3A1).life(8).variant(2).send(level());
            }
        }
        if (tick != 25) return;
        Vec3 from = local(0.24, 1.38, 0.7), d = aimDir();
        Vec3 end = level().clip(new net.minecraft.world.level.ClipContext(from, from.add(d.scale(46)),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getLocation();
        Vfx.of(VfxKind.BEAM, from).dir(end.subtract(from)).a(1.65f).b(8).c(4.7f)
                .colors(0xFFD22635, 0xFFFFD0B9).life(20).send(level());
        double length = end.distanceTo(from);
        for (int i = 0; i < 5 && i * 7.5 < length; i++) {
            Vec3 root = from.add(d.scale(i * 7.5));
            Vec3 branch = d.scale(Math.min(15, length - i * 7.5)).add(dirLocal((i % 2 == 0 ? -1 : 1) * 0.75, 0.3, 0).scale(2.6));
            Vfx.of(VfxKind.LIGHTNING, root).dir(branch).a(0.085f).b(1.6f)
                    .colors(BLOOD_RED, SILVER).life(15).variant(2).send(level());
        }
        Vec3 impact = target != null && target.isAlive() && hasLineOfSight(target)
                && from.distanceToSqr(target.getBoundingBox().getCenter()) <= length * length
                ? target.getBoundingBox().getCenter() : end;
        Vfx.of(VfxKind.RUPTURE, impact)
                .dir(d).a(4.7f).b(6).colors(BLOOD_RED, 0xFFFD7B7C).life(24).send(level());
        Vfx.shake(level(), from, 0.77f, 41, 14);
        sound(GWSounds.NP_RELEASE, 2.35f, 0.78f);
        for (LivingEntity enemy : enemiesInCapsule(from, end, 2.0)) {
            if (!hasLineOfSight(enemy)) continue;
            if (strike(enemy, magicPower() * 4.5f, npSource(), 1.4, true)) {
                enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
            }
        }
    }
}
