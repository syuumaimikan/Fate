package com.grailwar.entity.servant.tsukihime_knk;

import com.grailwar.entity.proj.MagicBoltEntity;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Aoko Aozaki - Caster/Magic Blue.
 * Magic Blue (Fifth Magic), Starmine, Flat Snark.
 * User of the Fifth True Magic - Magic Blue.
 */
public class AokoEntity extends ServantEntity {
    public static final int MAGIC_BLUE = 0xFF238FFF, STAR_GOLD = 0xFFFFD700, STARMINE_ORANGE = 0xFFFF8C00;
    private static final int BLUE_CORE = 0xFFBDEFFF;

    private int combo;
    private int comboTimer;
    private int magicReserves = 3;
    private int fifthTicks;
    private int healthSample;
    private final float[] healthHistory = new float[60];
    private final List<StarMine> mines = new ArrayList<>();

    private record StarMine(Vec3 feet, int created) {}

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootMagicBullet(d, 1.65f, MagicBoltEntity.SNAP, 1.0f);
        }
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (double offset : new double[]{-0.3, 0, 0.3}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootMagicBullet(d2, 1.5f, MagicBoltEntity.SNAP, 0.8f);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootMagicBullet(d, 2.0f, MagicBoltEntity.DRAW, 2.0f);
            Vfx.of(VfxKind.BEAM, local(0.31, 1.4, 0.6)).dir(d.scale(5)).a(0.13f).b(2).colors(MAGIC_BLUE, BLUE_CORE).life(7).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootMagicBullet(Vec3 dir, float speed, int kind, float damageMult) {
        var bolt = new MagicBoltEntity(level(), this, kind, magicPower() * damageMult);
        Vec3 start = local(0.31, 1.4, 0.62);
        bolt.setPos(start);
        bolt.shoot(dir, speed);
        level().addFreshEntity(bolt);
    }

    /** The Magic Crest primes the right arm and releases a compressed Draw shot. */
    private final ServantAction magicBlue = act("skill1", 25).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.aoko.magic_blue");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            gatherBlue(12, 1.45f);
        }
        if (t == 12) {
            magicReserves = Math.min(5, magicReserves + 1);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, magicReserves));
            shootMagicBullet(aimDir(), 2.15f, MagicBoltEntity.DRAW, 1.8f);
            releaseBlue(0.9f, 10);
            sound(GWSounds.MAGIC_BOLT, 1.1f, 1.05f);
        }
    });

    /** Starmine: Explosive magic traps. */
    private final ServantAction starmine = act("skill2", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.aoko.starmine");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(STARMINE_ORANGE, STAR_GOLD).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 11) {
            mines.clear();
            for (int i = 0; i < 5; i++) {
                double angle = i * Math.PI * 2 / 5;
                Vec3 above = position().add(Math.cos(angle) * 3.8, 2, Math.sin(angle) * 3.8);
                var hit = level().clip(new ClipContext(above, above.add(0, -5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) continue;
                Vec3 trap = hit.getLocation().add(0, 0.04, 0);
                mines.add(new StarMine(trap, tickCount));
                Vfx.circle(level(), trap, new Vec3(0, 1, 0), 0.85f, MAGIC_BLUE, 24, Vfx.TEX_RUNE, 1.8f);
            }
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.25f).b(12).colors(STARMINE_ORANGE, MAGIC_BLUE).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.2f);
        }
    });

    /** Four-beat compression opens a narrow, bright firing lane. */
    private final ServantAction magicBlow = act("skill3", 40).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.aoko.magic_blow");
            gatherBlue(25, 2.1f);
        }
        if (t < 24 && t % 6 == 0) {
            Vfx.circle(level(), local(0.31, 1.4, 0.65 + t * 0.025), aimDir(),
                    0.48f + 0.018f * t, BLUE_CORE, 12, Vfx.TEX_RUNE, 3.25f);
            sound(GWSounds.CHIME_ECHO, 0.9f, 0.85f + t * 0.013f);
        }
        if (t == 24) {
            Vec3 start = local(0.31, 1.4, 0.65);
            Vec3 end = level().clip(new ClipContext(start, start.add(aimDir().scale(24)), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this)).getLocation();
            Vfx.of(VfxKind.BEAM, start).dir(end.subtract(start)).a(0.42f).b(2).colors(MAGIC_BLUE, BLUE_CORE).life(13).variant(2).send(level());
            for (LivingEntity e : enemiesInCapsule(start, end, 1.35)) {
                strike(e, magicPower() * 3.3f, magicSource(null), 0.8, true);
            }
            releaseBlue(2.4f, 14);
            sound(GWSounds.LASER, 1.6f, 1.25f);
        }
    });

    /** Fifth Magic - Magic Blue: The ultimate magic that changes the past. */
    private final ServantAction np = act("np", 120).rooted().cinematic().clash(28, 50, 0xFF53B8FF).onTick(this::npTick);
    private final ServantAction parkShot = act("park_shot", 130).rooted().freeFacing();

    public void poseForParkShot() {
        if (currentAction() != null) endAction();
        startAction(parkShot, null);
    }

    public AokoEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.AOKO;
    }

    protected float magicPower() {
        return attackDamage() * (1.5f + magicReserves * 0.15f);
    }

    @Override
    protected void serverTick() {
        if (fifthTicks > 0) fifthTicks--;
        if (fifthTicks == 0 && hasFlag(F_EMPOWERED)) setFlag(F_EMPOWERED, false);
        healthHistory[healthSample] = getHealth();
        healthSample = (healthSample + 1) % healthHistory.length;
        if (tickCount % 4 == 0) mines.removeIf(this::updateMine);
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Magic particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(MAGIC_BLUE, STAR_GOLD).life(20).send(level());
        }
    }

    private boolean updateMine(StarMine mine) {
        int age = tickCount - mine.created();
        if (age >= 220) return true;
        if (age < 12) return false;
        var targets = enemiesNear(mine.feet().add(0, 0.55, 0), 1.35);
        if (targets.isEmpty()) {
            if (age % 36 < 4) Vfx.flare(level(), mine.feet(), 0.2f, 0x9B68C9FA, 8);
            return false;
        }
        for (var target : targets) strike(target, magicPower() * 1.45f, magicSource(null), 0.42, true);
        Vfx.burst(level(), mine.feet(), Vfx.P_SHARD, 11, 0.27f, 0.14f, BLUE_CORE, 15);
        Vfx.flare(level(), mine.feet().add(0, 0.27, 0), 0.6f, BLUE_CORE, 8);
        sound(GWSounds.MAGIC_BOLT, 0.85f, 1.42f);
        return true;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (magicReserves < 3 && ready(magicBlue) && random.nextInt(120) == 0) return magicBlue;
        if (dist < 18 && ready(starmine) && random.nextInt(80) == 0) return starmine;
        if (dist < 22 && ready(magicBlow) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(150) == 0)) return magicBlow;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0) {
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
            Vfx.npTitle(level(), position(), "grailwar.np.aoko", MAGIC_BLUE, STAR_GOLD, 120);
            speak("grailwar.speech.aoko.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            gatherBlue(28, 2.65f);
            Vfx.circle(level(), position().add(0, 0.04, 0), new Vec3(0, 1, 0), 3.2f, 0x903BA6FF, 31, Vfx.TEX_RUNE, -2f);
        }
        if (t == 25) speak("grailwar.speech.aoko.np2");
        if (t == 28) {
            magicReserves = 5;
            fifthTicks = 120;
            setFlag(F_EMPOWERED, true);
            float pastHealth = healthHistory[healthSample];
            if (pastHealth > getHealth()) heal(Math.min(pastHealth - getHealth(), getMaxHealth() * 0.3f));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, fifthTicks, 1));
            sound(GWSounds.LASER, 3f, 0.6f);
            sound(GWSounds.HOLY_CHOIR, 2.5f, 0.9f);
            releaseBlue(4f, 25);
            Vfx.shockwave(level(), position().add(0, 0.08, 0), 25, 0xC857C8FF, 26, false);
            Vfx.shake(level(), position(), 0.65f, 56, 14);
        }
        if (t >= 32 && t <= 62 && t % 6 == 2) {
            Vec3 forward = aimDir();
            for (int side = -1; side <= 1; side++) {
                var bolt = new MagicBoltEntity(level(), this, MagicBoltEntity.SNAP, magicPower() * 0.66f);
                Vec3 focus = local(side * (0.72 + (t % 4) * 0.13), 1.45 + Math.abs(side) * 0.35, 0.65);
                bolt.setPos(focus);
                bolt.shoot(VfxMath.rotateY(forward, side * 4), 1.85f);
                Vfx.flare(level(), focus, 0.3f, BLUE_CORE, 5);
                level().addFreshEntity(bolt);
            }
        }
    }

    private void gatherBlue(int life, float radius) {
        Vec3 focus = local(0.31, 1.4, 0.65);
        Vfx.of(VfxKind.GATHER, focus).a(radius).b(3).colors(MAGIC_BLUE, BLUE_CORE)
                .variant(Vfx.P_GLOW).life(life).send(level());
        Vfx.of(VfxKind.FLARE, focus).a(0.38f).color(0xA348A6FD).life(life).send(level());
    }

    private void releaseBlue(float radius, int life) {
        Vec3 focus = local(0.31, 1.4, 0.65);
        Vfx.flare(level(), focus, Math.min(radius * 0.36f, 1.1f), BLUE_CORE, 7);
        Vfx.slash(level(), focus, dirLocal(-0.43, 0.45, 1), radius, 127, 216, MAGIC_BLUE, BLUE_CORE, life);
        Vfx.of(VfxKind.BURST, focus).dir(forward().scale(0.16)).a(0.24f).b(14).c(0.16f)
                .colors(BLUE_CORE, MAGIC_BLUE).variant(Vfx.P_SHARD).life(life).send(level());
    }
}
