package com.grailwar.entity.servant.fate_zero;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.proj.GateWeaponEntity;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Berserker — Lancelot, the Knight of the Lake. Knight of Owner turns anything into a Noble Phantasm,
 * Arondight the Unfading Light of the Lake, Eternal Arms Mastership, Mad Enhancement.
 */
public class LancelotBerserkerEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int SILVER = 0xFFC0C0D0, BLACK = 0xFF1A1A2E, RED = 0xFFE03030, GOLD = 0xFFF0E0A0;

    private int combo;
    private int comboTimer;
    private int knightOfOwnerWeapon = -1;
    private int knightOfOwnerTimer = 0;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.2f);
        if (t == 4) swing(3.6, 80, 1.0f, 0.5, new Vec3(1, 0.1, 0.3), new Vec3(0, 0, 1), 160, 1.1f, SILVER, RED);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.3f);
        if (t == 4) swing(3.6, 80, 1.0f, 0.5, new Vec3(-1, -0.4, 0.3), new Vec3(0, 0.2, 1), 150, 1.05f, SILVER, RED);
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 7) {
            Vec3 c = local(0, 0, 2.0);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 1, 0.2), dirLocal(0, 0, 1), 150, 3.4f, SILVER, RED, 9).send(level());
            slam(c, 3.4, 1.6f, 1.1, SILVER, 0.4f);
            sound(GWSounds.SLAM, 0.8f, 1.3f);
        }
    });

    /** Knight of Owner: grabs a weapon from the environment/treasury and uses it as a Noble Phantasm. */
    private final ServantAction knightOfOwner = act("skill1", 20).cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            sound(GWSounds.GATE_OPEN, 1.2f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, local(0, 1.5, -0.5)).dir(forward()).a(1.5f).b(4).d(5).colors(SILVER, GOLD).life(16).variant(Vfx.TEX_GATE).send(level());
            knightOfOwnerWeapon = random.nextInt(5); // 0=sword, 1=spear, 2=axe, 3=greatsword, 4=dagger
            knightOfOwnerTimer = 300; // 15 seconds
        }
        if (t >= 2 && t <= 12) {
            // Enhanced attacks while active
            FxUtil.particle(level(), GWParticles.SPARK.get().opt(SILVER, 0.3f, 10), getX(), getY() + 1.5, getZ(), 2, 0.2, 0.3, 0.2, 0.02);
        }
    });

    /** Arondight: the Unfading Light of the Lake. A holy sword that rivals Excalibur. */
    private final ServantAction arondight = act("skill2", 28).rooted().cooldown(280).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.lancelot_berserker.arondight");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(4f).b(4).color(GOLD).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 16) {
            Vec3 o = position().add(0, 1.3, 0).add(forward().scale(1.2));
            Vec3 d = aimDir();
            if (Math.abs(d.y) > 0.6) d = new Vec3(d.x, Math.signum(d.y) * 0.6, d.z).normalize();
            Vec3 end = o.add(d.scale(48));
            actionOrigin = o;
            actionAim = end;
            sound(GWSounds.NP_RELEASE, 3f, 0.9f);
            sound(GWSounds.BEAM_ROAR, 2.5f, 1.1f);
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(2.8f).b(4).c(4f).colors(GOLD, SILVER).life(28).variant(0).range(160).send(level());
            Vfx.flash(level(), o, 0.7f, 56, 0xFFFFF0C0, 18);
            Vfx.shake(level(), o, 1.0f, 56, 24);
            for (LivingEntity e : enemiesInCapsule(o, end, 2.4)) {
                strike(e, attackDamage() * 2.5f, npSource(), 1.2, true);
                e.igniteForSeconds(4);
            }
            Vfx.of(VfxKind.SHOCKWAVE, end).dir(d).a(6).b(1).color(GOLD).life(14).send(level());
        }
    });

    /** Eternal Arms Mastership: perfect combat mastery even under Mad Enhancement. */
    private final ServantAction mastery = act("skill3", 24).rooted().cooldown(400).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.lancelot_berserker.mastery");
            sound(GWSounds.BARRIER, 1.3f, 1.2f);
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 600, 1, false, false));
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 600, 1, false, false));
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 600, 1, false, false));
            Vfx.of(VfxKind.AURA, position()).a(1.5f).color(SILVER).life(600).follow(this).variant(Vfx.P_GLOW).send(level());
        }
    });

    /** Knight of Owner + Arondight: the Berserker's unleashed NP. */
    private final ServantAction np = act("np", 100).rooted().cinematic().onTick(this::npTick);

    public LancelotBerserkerEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.LANCELOT_BERSERKER;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (knightOfOwnerTimer > 0) knightOfOwnerTimer--;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 5 && dist < 20 && ready(knightOfOwner) && random.nextInt(40) == 0) return knightOfOwner;
        if (dist < 14 && ready(arondight) && random.nextInt(100) == 0) return arondight;
        if (dist < 10 && ready(mastery) && getHealth() < getMaxHealth() * 0.4f && random.nextInt(80) == 0) return mastery;
        if (dist <= 3.6 && cooldowns.getInt("melee") <= 0) {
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
        return 80;
    }

    @Override
    public float attackDamage() {
        float base = super.attackDamage();
        // Knight of Owner active: increased damage
        if (knightOfOwnerTimer > 0) base *= 1.5f;
        return base;
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.lancelot_berserker", RED, SILVER, 100);
            speak("grailwar.speech.lancelot_berserker.np1");
            sound(GWSounds.GATE_OPEN, 2f, 0.8f);
            sound(GWSounds.NP_CHARGE, 2f, 0.7f);
            setFlag(F_REVEALED, true);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(SILVER, RED).life(90).variant(Vfx.TEX_GATE).send(level());
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_SMOKE, 50, 0.7f, 1.0f, BLACK, 16);
        }
        if (t >= 4 && t < 52) {
            if (t % 2 == 0) {
                Vfx.of(VfxKind.GATHER, local(0.2, 1.5, 0.5)).a(5f + t * 0.04f).b(2).color(t % 4 == 0 ? SILVER : RED).life(10).variant(Vfx.P_GLOW).send(level());
            }
            if (t % 8 == 0) {
                // Spawn phantom weapons
                for (int i = 0; i < 3; i++) {
                    Vec3 p = position().add((random.nextDouble() - 0.5) * 8, 1 + random.nextDouble() * 3, (random.nextDouble() - 0.5) * 8);
                    GateWeaponEntity w = new GateWeaponEntity(level(), this, random.nextInt(5), attackDamage() * 0.8f, tg, random.nextInt(10));
                    w.setPos(p);
                    w.aimAt(tg != null ? tg.position().add(0, tg.getBbHeight() * 0.5, 0) : aim());
                    level().addFreshEntity(w);
                }
            }
        }
        if (t == 52) {
            speak("grailwar.speech.lancelot_berserker.np2");
            // Arondight release
            Vec3 o = position().add(0, 1.3, 0).add(forward().scale(1.2));
            Vec3 d = aimDir();
            if (Math.abs(d.y) > 0.6) d = new Vec3(d.x, Math.signum(d.y) * 0.6, d.z).normalize();
            Vec3 end = o.add(d.scale(60));
            actionOrigin = o;
            actionAim = end;
            sound(GWSounds.NP_RELEASE, 3f, 0.85f);
            sound(GWSounds.BEAM_ROAR, 3f, 1f);
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(3.5f).b(5).c(5f).colors(GOLD, SILVER).life(30).variant(0).range(192).send(level());
            Vfx.flash(level(), o, 1.0f, 72, 0xFFFFF0C0, 24);
            Vfx.shake(level(), o, 1.5f, 72, 32);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(14).b(1).color(GOLD).life(24).variant(1).send(level());
        }
        if (t >= 52 && t <= 88) {
            Vec3 o = actionOrigin;
            Vec3 end = actionAim;
            Vec3 d = end.subtract(o).normalize();
            if (t % 3 == 1) {
                for (LivingEntity e : enemiesInCapsule(o, end, 2.6)) {
                    strike(e, attackDamage() * 1.5f, npSource(), 0.3, true);
                }
            }
        }
        if (t == 95) setFlag(F_REVEALED, false);
    }
}