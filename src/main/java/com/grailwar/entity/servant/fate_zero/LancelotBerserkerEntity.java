package com.grailwar.entity.servant.fate_zero;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Berserker — Lancelot, the Knight of the Lake. Knight of Owner turns anything into a Noble Phantasm,
 * Arondight the Unfading Light of the Lake, Eternal Arms Mastership, Mad Enhancement.
 */
public class LancelotBerserkerEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int SILVER = 0xFFC0C0D0, BLACK = 0xFF1A1A2E, RED = 0xFFE03030, GOLD = 0xFFF0E0A0;

    private int combo;
    private int comboTimer;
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
            sound(GWSounds.CHAIN, 1.1f, 0.8f);
            Vfx.burst(level(), local(0.35, 1.3, 0.3), Vfx.P_SMOKE, 10, 0.12f, 0.35f, BLACK, 15);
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
            knightOfOwnerTimer = 0;
            setFlag(F_REVEALED, true);
            sound(GWSounds.SHEATH, 1.2f, 0.9f);
            Vfx.flare(level(), local(0.4, 1.4, 0.5), 0.7f, 0xFFBDE9FF, 10);
        }
        if (t == 16) {
            arondightCut(1.8f, true);
        }
    }).onEnd(() -> setFlag(F_REVEALED, false));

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

    /** The revealed lake sword, followed by close-range swordplay. */
    private final ServantAction np = act("np", 72).rooted().cinematic().onTick(this::npTick)
            .onEnd(() -> setFlag(F_REVEALED, false));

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
        if (dist < 4.5 && ready(arondight) && random.nextInt(100) == 0) return arondight;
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
            knightOfOwnerTimer = 0;
            Vfx.npTitle(level(), position(), "grailwar.np.lancelot_berserker", SILVER, 0xFF849EC5, 72);
            speak("grailwar.speech.lancelot_berserker.np1");
            sound(GWSounds.ROAR, 1.3f, 0.85f);
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_SMOKE, 20, 0.2f, 0.45f, BLACK, 16);
        }
        if (t == 9) {
            setFlag(F_REVEALED, true);
            sound(GWSounds.SHEATH, 1.6f, 0.92f);
            Vfx.flare(level(), local(0.35, 1.45, 0.55), 0.9f, 0xFFD3F0FF, 10);
        }
        if (t >= 16 && t <= 24 && tg != null && tg.isAlive()) {
            Vec3 toward = tg.position().subtract(position()).multiply(1, 0, 1);
            if (toward.lengthSqr() > 2.7 * 2.7 && hasLineOfSight(tg)) {
                move(net.minecraft.world.entity.MoverType.SELF, toward.normalize().scale(Math.min(0.7, toward.length() - 2.7)));
            }
        }
        if (t == 25 || t == 33 || t == 42 || t == 53) arondightCut(t == 53 ? 1.8f : 1.1f, t == 53);
    }

    private void arondightCut(float multiplier, boolean heavy) {
        Vec3 origin = position().add(0, 1.2, 0);
        VfxMath.slash(origin, dirLocal(heavy ? 0.3 : -0.4, heavy ? 0.8 : 0.3, 0.6),
                forward(), heavy ? 180 : 135, heavy ? 3.6f : 3.0f, 0xFF9CC8E7, SILVER, 9).send(level());
        sound(heavy ? GWSounds.SWING_HEAVY : GWSounds.SWING, 1.15f, heavy ? 0.9f : 1.2f);
        for (LivingEntity enemy : enemiesInArc(3.8, 65, 2.5)) {
            if (hasLineOfSight(enemy) && strike(enemy, attackDamage() * multiplier, npSource(), heavy ? 0.7 : 0.15, true)) {
                hitSpark(enemy, 0xFFBFE4FF);
            }
        }
    }
}
