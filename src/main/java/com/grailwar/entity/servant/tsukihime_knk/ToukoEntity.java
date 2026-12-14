package com.grailwar.entity.servant.tsukihime_knk;

import com.grailwar.core.ServantType;
import com.grailwar.entity.misc.MahoyoConstruct;
import com.grailwar.entity.misc.MahoyoConstruct.Form;
import com.grailwar.entity.proj.MagicBoltEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public class ToukoEntity extends ServantEntity {
    private static final int AMBER = 0xFFFFA448;
    private static final int GOLD = 0xFFFFD883;
    private static final int EYE_VIOLET = 0xFFBBA2EA;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private int combo;
    private int portraitCooldown;

    private final ServantAction atk1 = fireRune("attack1", 9, 3, 0.85f);
    private final ServantAction atk2 = fireRune("attack2", 12, 5, 0.95f);
    private final ServantAction atk3 = fireRune("attack3", 17, 7, 1.25f);

    private ServantAction fireRune(String name, int duration, int release, float power) {
        return act(name, duration).rooted().cooldown(4).cooldownKey("ranged").onTick((t, target) -> {
            Vec3 hand = local(0.39, 1.4, 0.48);
            if (t == 1) Vfx.circle(level(), hand, aimDir(), 0.29f, AMBER, release + 6, Vfx.TEX_RUNE, 1);
            if (t != release) return;
            var bolt = new MagicBoltEntity(level(), this, MagicBoltEntity.FIRE_RUNE, attackDamage() * power);
            bolt.setPos(hand);
            bolt.shoot(aimDir(), 1.5f);
            level().addFreshEntity(bolt);
            sound(GWSounds.MAGIC_BOLT, 0.8f, 0.84f);
        });
    }

    private final ServantAction doll = act("skill1", 22).rooted().cooldown(110).onTick((t, target) -> {
        Vec3 at = local(-1, 0, 1.55);
        if (t == 0) {
            speak("grailwar.speech.touko.automaton");
            Vfx.circle(level(), at.add(0, 0.07, 0), UP, 0.85f, 0xACFFD5A6, 25, Vfx.TEX_RUNE, 1);
            sound(GWSounds.CHIME_ECHO, 1.2f, 1.3f);
        }
        if (t == 11 && level() instanceof ServerLevel server) {
            if (MahoyoConstruct.manifest(server, Form.DOLL, at, getYRot(), this, target, 210) != null) {
                Vfx.burst(level(), at.add(0, 0.85, 0), Vfx.P_SHARD, 8, 0.13f, 0.09f, 0xFFCCB68F, 16);
            }
        }
    });

    private final ServantAction mysticEyes = act("skill2", 23).rooted().cooldown(140).onTick((t, target) -> {
        if (t == 0) {
            speak("grailwar.speech.touko.stacked_eyes");
            sound(GWSounds.SEAL, 0.9f, 1.4f);
        }
        if (t != 11 || target == null || !target.isAlive() || !isHostileTo(target)
                || distanceToSqr(target) > 16 * 16 || !hasLineOfSight(target)) return;
        Vec3 eye = getEyePosition();
        Vec3 gaze = target.getEyePosition().subtract(eye).normalize();
        if (gaze.dot(aimDir()) < 0.92) return;
        Vfx.flare(level(), eye.add(gaze.scale(0.2)), 0.24f, EYE_VIOLET, 10);
        for (int layer = 0; layer < 3; layer++) {
            Vec3 center = target.getEyePosition().subtract(gaze.scale(0.21 + layer * 0.27));
            Vfx.circle(level(), center, gaze, 0.34f + layer * 0.11f, EYE_VIOLET, 15 + layer * 4, Vfx.TEX_RUNE, 1.25f);
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 65, 5));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 1));
    });

    private final ServantAction solarRunes = act("skill3", 36).rooted().cooldown(190).onTick((t, target) -> {
        Vec3 at = target == null ? local(0, 0.06, 3.0) : target.position().add(0, 0.07, 0);
        if (t == 0) {
            speak("grailwar.speech.touko.solar");
            sound(GWSounds.MAGIC_CAST, 1.1f, 0.82f);
        }
        if (t == 12) {
            Vfx.circle(level(), at, UP, 4.6f, 0xBDDC7E31, 34, Vfx.TEX_RUNE, 0.2f);
            // the sun rune is carved over and over into the ground: a carpet of golden glyphs spreads out
            Vfx.of(VfxKind.BLUEPRINT_GRID, at).a(13f).b(0).colors(0xFFFFB648, 0xFFFFF2C0).life(40).variant(1).range(96).send(level());
        }
        if (t == 22) {
            Vfx.of(VfxKind.SUN_WHEEL, at.add(0, 6, 0)).dir(UP).a(4.2f).colors(GOLD, 0xFFFF8A2A).life(26).range(96).send(level());
        }
        if (t != 24) return;
        Vfx.of(VfxKind.SKY_PILLAR, at).a(3.2f).b(60).colors(0xFFFFC85A, 0xFFFFF4D8).life(20).variant(0).range(96).send(level());
        Vfx.impactFrame(level(), at, Vfx.INK_GOLD, 5);
        Vfx.fovPunch(level(), at, 0.12f, 12);
        Vfx.burst(level(), at.add(0, 0.22, 0), Vfx.P_EMBER, 22, 0.23f, 0.16f, GOLD, 22);
        Vfx.shockwave(level(), at, 5.5f, 0xC9FF9A4E, 19, false);
        for (LivingEntity enemy : enemiesNear(at, 5.5)) {
            if (enemy instanceof AliceEntity alice) alice.extinguishDiddle();
            if (strike(enemy, attackDamage() * 1.9f, magicSource(null), 0.55, true)) enemy.igniteForSeconds(4);
        }
        sound(GWSounds.BIG_IMPACT, 0.9f, 1.23f);
    });

    @Nullable private MahoyoConstruct npWolf;

    private final ServantAction beowulf = act("np", 86).rooted().cinematic().onTick((t, target) -> {
        Vec3 spot = local(0, 0, 2.8);
        // the summoning: rune circles stack over the spot, one above another
        if (t >= 6 && t <= 24 && t % 6 == 0) {
            int k = (t - 6) / 6;
            Vfx.circle(level(), spot.add(0, 0.07 + k * 0.55, 0), UP, 2.2f - k * 0.3f, k % 2 == 0 ? 0xC0FFC95C : 0xC0FFE6A8, 40 - t, Vfx.TEX_RUNE, k % 2 == 0 ? 2f : -2f);
            Vfx.burst(level(), spot.add(0, 0.3 + k * 0.55, 0), Vfx.P_GLOW, 10, 0.2f, 0.16f, GOLD, 18);
            sound(GWSounds.RUNE, 0.9f, 1.0f + k * 0.12f);
        }
        if (t == 28) {
            // the ground splits open under it
            for (int i = 0; i < 7; i++) {
                Vec3 d = forward().yRot((float) (i * Math.PI * 2 / 7));
                Vfx.of(VfxKind.LIGHTNING, spot.add(0, 0.06, 0)).dir(d.scale(2.5 + random.nextDouble() * 1.5)).a(0.06f).b(0.4f)
                        .colors(AMBER, GOLD).life(30).send(level());
            }
            Vfx.shake(level(), spot, 0.8f, 30, 10);
            sound(GWSounds.EARTH, 1.2f, 0.9f);
        }
        if (t == 0) {
            npWolf = null;
            Vfx.npTitle(level(), position(), "grailwar.np.touko_aozaki", AMBER, GOLD, 74);
            // the crests taken from beaten magi open behind her as butterfly wings and flowers
            Vfx.of(VfxKind.CREST_WINGS, position()).dir(forward()).a(3.4f).colors(0xFFFF9A48, 0xFFFFE6A8)
                    .life(86).follow(this).range(96).send(level());
            Vfx.circle(level(), local(0, 0.07, 2.8), UP, 2.2f, 0xB0DBAD55, 45, Vfx.TEX_RUNE, -1);
            sound(GWSounds.ENUMA_PRESSURE, 0.9f, 1.42f);
        }
        if (t == 31 && level() instanceof ServerLevel server) {
            Vec3 at = local(0, 0, 2.8);
            MahoyoConstruct wolf = MahoyoConstruct.manifest(server, Form.BEOWULF, at, getYRot(), this, target, 230);
            npWolf = wolf;
            if (wolf != null) {
                Vfx.flare(level(), at.add(0, 1.1, 0), 1.5f, 0xCEFFC95C, 13);
                Vfx.burst(level(), at.add(0, 0.8, 0), Vfx.P_EMBER, 22, 0.26f, 0.16f, GOLD, 22);
                sound(GWSounds.SUMMON, 1.4f, 0.65f);
                // the golden wolf rises in a column of light
                Vfx.of(VfxKind.SKY_PILLAR, at).a(1.6f).b(20).colors(AMBER, 0xFFFFF4D0).life(20).range(128).send(level());
                Vfx.shockwave(level(), at.add(0, 0.1, 0), 6f, GOLD, 16, true);
                Vfx.impactFrame(level(), at.add(0, 1, 0), Vfx.INK_GOLD, 4);
                sound(GWSounds.ROAR, 1.8f, 0.8f);
            }
        }
        // and goes for the throat at once
        MahoyoConstruct wolf = npWolf;
        if (wolf == null || !wolf.isAlive() || target == null || !target.isAlive()) return;
        if (t == 42 && wolf.distanceToSqr(target) < 24 * 24) {
            Vec3 was = wolf.position();
            Vec3 toward = target.position().subtract(was).multiply(1, 0, 1);
            Vec3 dir = toward.lengthSqr() < 1e-4 ? forward() : toward.normalize();
            Vec3 land = target.position().subtract(dir.scale(1.4));
            float yaw = (float) (Math.toDegrees(Math.atan2(dir.z, dir.x)) - 90);
            wolf.moveTo(land.x, land.y, land.z, yaw, 0);
            wolf.setYHeadRot(yaw);
            Vfx.of(VfxKind.BEAM, was.add(0, 1, 0)).dir(land.subtract(was)).a(0.4f).b(2).colors(GOLD, 0xFFFFFFFF).life(6).variant(2).send(level());
            sound(GWSounds.WHOOSH, 1.4f, 0.8f);
        }
        if ((t == 45 || t == 49 || t == 53) && wolf.distanceToSqr(target) < 4 * 4) {
            int k = (t - 45) / 4;
            Vec3 c = target.getBoundingBox().getCenter();
            // three claw marks at a stroke
            for (int i = -1; i <= 1; i++) {
                Vfx.slash(level(), c.add(0, i * 0.28, 0), new Vec3(k == 1 ? -0.7 : 0.7, 0.2, 0.5), 1.6f, 120, k * 60 - 30, GOLD, 0xFFFFFFFF, 8);
            }
            Vfx.burst(level(), c, Vfx.P_SPARK, 12, 0.35f, 0.18f, AMBER, 12);
            target.invulnerableTime = 0;
            strike(target, attackDamage() * (k == 2 ? 1.6f : 0.9f), npSource(), k == 2 ? 1.2 : 0.3, true);
            sound(GWSounds.SWORD_HIT, 1.2f, 0.9f + k * 0.1f);
            if (k == 2) {
                Vfx.shockwave(level(), c, 4f, GOLD, 12, false);
                Vfx.shake(level(), c, 1.0f, 30, 10);
                sound(GWSounds.ROAR, 1.5f, 1.0f);
            }
        }
    });

    public ToukoEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.TOUKO_AOZAKI;
    }

    @Override
    protected void serverTick() {
        if (portraitCooldown > 0) portraitCooldown--;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && portraitCooldown == 0 && source.getEntity() != null
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            portraitCooldown = 20 * 90;
            setHealth(getMaxHealth() * 0.36f);
            removeAllEffects();
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SHARD, 25, 0.32f, 0.12f, 0xFFE9D1BB, 17);
            sound(GWSounds.SHATTER, 1.4f, 0.65f);
            speak("grailwar.speech.touko.portrait");
            return;
        }
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PortraitCooldown", portraitCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        portraitCooldown = tag.getInt("PortraitCooldown");
    }

    @Override
    @Nullable
    protected ServantAction chooseAction(LivingEntity target, double distance) {
        if (distance < 12 && ready(doll) && random.nextInt(90) == 0) return doll;
        if (distance < 15 && ready(mysticEyes) && random.nextInt(120) == 0) return mysticEyes;
        if (distance < 16 && ready(solarRunes) && random.nextInt(120) == 0) return solarRunes;
        if (distance >= 18 || cooldowns.getInt("ranged") > 0) return null;
        return switch (combo++ % 3) {
            case 0 -> atk1;
            case 1 -> atk2;
            default -> atk3;
        };
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return beowulf;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }
}
