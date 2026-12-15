package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.misc.PegasusEntity;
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
 * Medusa (Rider) - The Gorgon Sisters.
 * Bellerophon, Blood Fort Andromeda, Breaker Gorgon, Mystic Eyes.
 * Pegasus rider, petrification gaze.
 */
public class MedusaEntity extends ServantEntity {
    public static final int PURPLE = 0xFF2A1838, VIOLET = 0xFFB07CFF, PETRIFY_GRAY = 0xFF8A8A8A, PEGASUS_WHITE = 0xFFFFFFFF;

    private int combo;
    private int comboTimer;
    private boolean pegasusSummoned = false;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.2f);
        if (t == 3) swing(3.2, 75, 1.0f, 0.5, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, PURPLE, VIOLET);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.3f);
        if (t == 3) swing(3.2, 75, 1.0f, 0.5, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, PURPLE, VIOLET);
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 5) {
            Vec3 c = local(0, 0, 3.5);
            VfxMath.slash(position().add(0, 1.4, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 150, 3.2f, PURPLE, PEGASUS_WHITE, 10).send(level());
            slam(c, 3.2, 1.5f, 1.1, PURPLE, 0.5f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Mystic Eyes: Petrification gaze. */
    private final ServantAction mysticEyes = act("skill1", 18).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.medusa.mystic_eyes");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(VIOLET).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 9 && tg != null) {
            sound(GWSounds.LASER, 1.5f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 8; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(VIOLET, PETRIFY_GRAY).life(8).variant(2).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, magicPower() * 2.0f, magicSource(null), 0.6, true)) {
                    // lenses that seal Mystic Eyes turn the petrifying gaze aside
                    if (com.grailwar.item.MysticEyeKillerItem.worn(e)) {
                        if (e instanceof net.minecraft.world.entity.player.Player pl) pl.displayClientMessage(
                                net.minecraft.network.chat.Component.translatable("grailwar.mystic_eye_killer.gaze").withStyle(net.minecraft.ChatFormatting.BLUE), true);
                        continue;
                    }
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 4)); // Petrification
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 2));
                }
            }
        }
    });

    /** Blood Fort Andromeda: Blood fortress, life absorption. */
    private final ServantAction bloodFort = act("skill2", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.medusa.blood_fort");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(10f).color(0x402A1838).life(80).follow(this).send(level());
        }
        if (t == 12) {
            // Life absorption field
            for (LivingEntity e : enemiesNear(position(), 10)) {
                if (strike(e, magicPower() * 1.5f, magicSource(null), 0.5, true)) {
                    heal(attackDamage() * 0.5f);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                }
            }
            for (LivingEntity e : alliesNear(position(), 10)) {
                e.heal(15.0f);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.3f).b(15).colors(PURPLE, VIOLET).life(15).send(level());
            sound(GWSounds.HEAL, 1.5f, 1f);
        }
    });

    /** Bellerophon: Pegasus charge. */
    private final ServantAction bellerophon = act("skill3", 22).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.medusa.bellerophon");
            sound(GWSounds.SUMMON_BURST, 1.5f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(PEGASUS_WHITE, PURPLE).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 11) {
            pegasusSummoned = true;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            // Summon Pegasus
            com.grailwar.entity.misc.PegasusEntity pegasus = new com.grailwar.entity.misc.PegasusEntity(level(), this);
            pegasus.moveTo(position().add(forward().scale(3)));
            level().addFreshEntity(pegasus);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(PEGASUS_WHITE, PURPLE).life(40).range(256).send(level());
            sound(GWSounds.EXPLOSION, 1.5f, 0.9f);
        }
    });

    /** Bellerophon - Full Release: Pegasus's divine charge. */
    private final ServantAction np = act("np", 110).rooted().cinematic().clash(25, 48, 0xFFDCC7FF).onTick(this::npTick).onEnd(this::dismountBellerophon);

    public MedusaEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.MEDUSA;
    }

    protected float magicPower() {
        return attackDamage() * (pegasusSummoned ? 1.8f : 1.4f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Pegasus particles
        if (pegasusSummoned && tickCount % 20 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 3, 1, (random.nextDouble() - 0.5) * 3))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.2, 0.1, (random.nextDouble() - 0.5) * 0.2))
                    .a(0.1f).b(1).colors(PEGASUS_WHITE, PURPLE).life(15).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(mysticEyes) && random.nextInt(80) == 0) return mysticEyes;
        if (dist < 14 && ready(bloodFort) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(150) == 0)) return bloodFort;
        if (!pegasusSummoned && dist < 16 && ready(bellerophon) && random.nextInt(120) == 0) return bellerophon;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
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

    private static final int CHARGE_BLUE = 0xFF82DFFF;
    private PegasusEntity bellerophonMount;
    private Vec3 ridingOrigin;
    private Vec3 chargeFrom;
    private Vec3 chargeTo;

    private void npTick(int t, @Nullable LivingEntity target) {
        if (t == 0) {
            ridingOrigin = position();
            Vfx.npTitle(level(), position(), "grailwar.np.medusa", CHARGE_BLUE, PEGASUS_WHITE, 74);
            speak("grailwar.speech.medusa.np1");
            sound(GWSounds.NP_CHARGE, 1.65f, 0.74f);
        }
        if (t == 11) {
            Vec3 at = position().add(forward().scale(0.65));
            bellerophonMount = new PegasusEntity(level(), this);
            bellerophonMount.moveTo(at.x, at.y, at.z, getYRot(), 0);
            if (!level().addFreshEntity(bellerophonMount) || !startRiding(bellerophonMount, true)) {
                dismountBellerophon();
                endAction();
                return;
            }
            sound(GWSounds.SUMMON_BURST, 1.5f, 1.16f);
            Vfx.burst(level(), at.add(0, 1.25, 0), Vfx.P_FEATHER, 26, 0.16f, 0.25f, PEGASUS_WHITE, 29);
        }
        if (bellerophonMount == null || bellerophonMount.isRemoved()) return;
        if (t >= 12 && t < 25) {
            float lift = (t - 12) / 13f;
            Vec3 rising = ridingOrigin.add(forward().scale(0.65 - lift * 3)).add(0, 4.2 * lift, 0);
            bellerophonMount.flyTo(rising);
            bellerophonMount.faceToward(target == null ? aim() : target.position());
        }
        if (t == 23) speak("grailwar.speech.medusa.np2");
        if (t == 25) {
            chargeFrom = bellerophonMount.position();
            Vec3 desired = target == null ? aim() : target.position();
            Vec3 offset = desired.subtract(chargeFrom);
            if (offset.lengthSqr() > 40 * 40) desired = chargeFrom.add(offset.normalize().scale(40));
            var terrain = level().clip(new net.minecraft.world.level.ClipContext(chargeFrom, desired.add(0, 0.2, 0),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, bellerophonMount));
            chargeTo = terrain.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? desired : terrain.getLocation();
            bellerophonMount.setDiving(true);
            Vfx.of(VfxKind.SPIRAL, chargeFrom).dir(chargeTo.subtract(chargeFrom)).a(2.25f).b(3)
                    .colors(CHARGE_BLUE, PEGASUS_WHITE).variant(Vfx.P_FEATHER).life(23).send(level());
            sound(GWSounds.WIND_BURST, 2.1f, 1.19f);
        }
        if (t >= 26 && t <= 43) {
            Vec3 ahead = chargeFrom.lerp(chargeTo, Math.pow((t - 25) / 18.0, 1.8));
            bellerophonMount.flyTo(ahead);
            bellerophonMount.faceToward(chargeTo);
            if (t % 3 == 0) {
                Vec3 wing = bellerophonMount.position().add(0, 0.9, 0);
                Vfx.of(VfxKind.BEAM, wing).dir(chargeTo.subtract(wing)).a(0.65f).b(1)
                        .colors(CHARGE_BLUE, PEGASUS_WHITE).life(4).variant(2).send(level());
            }
        }
        if (t == 44) {
            for (LivingEntity foe : enemiesInCapsule(chargeFrom.add(0, 0.7, 0), chargeTo.add(0, 0.7, 0), 2.6)) {
                if (strike(foe, magicPower() * 4.5f, npSource(), 1.65, true)) {
                    foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 2));
                }
            }
            sound(GWSounds.BIG_IMPACT, 2.2f, 0.83f);
            Vfx.shockwave(level(), chargeTo.add(0, 0.13, 0), 13.2f, CHARGE_BLUE, 23, true);
            Vfx.of(VfxKind.RUPTURE, chargeTo).a(10).b(7).colors(CHARGE_BLUE, PEGASUS_WHITE).life(27).send(level());
            Vfx.burst(level(), chargeTo.add(0, 0.7, 0), Vfx.P_SHARD, 32, 0.74f, 0.38f, 0xFF5B6C86, 27);
            Vfx.burst(level(), chargeTo.add(0, 1.1, 0), Vfx.P_FEATHER, 29, 0.42f, 0.44f, PEGASUS_WHITE, 26);
            Vfx.shake(level(), chargeTo, 1.2f, 51, 17);
        }
        if (t == 48) dismountBellerophon();
    }

    private void dismountBellerophon() {
        if (bellerophonMount != null) {
            if (getVehicle() == bellerophonMount) {
                stopRiding();
                if (ridingOrigin != null && isAlive()) setPos(ridingOrigin);
                setDeltaMovement(Vec3.ZERO);
            }
            bellerophonMount.discard();
            bellerophonMount = null;
        }
        ridingOrigin = null;
        chargeFrom = null;
        chargeTo = null;
    }
}
