package com.grailwar.entity.servant;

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
 * Gilgamesh - Archer/King of Heroes.
 * Gate of Babylon, Enuma Elish, Sha Naqba Imuru.
 * Owner of all treasures, the original hero.
 */
public class GilgameshEntity extends ServantEntity {
    public static final int GOLD = 0xFFE8B92E, RED = 0xFFB01E1E, TREASURE_GOLD = 0xFFFFD700, ENUMA_GOLD = 0xFFFFA500;

    private int combo;
    private int comboTimer;
    private int gateCooldown = 0;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            shootGateWeapon(d, GOLD, TREASURE_GOLD, 1.0f);
        }
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.1f, 1.3f);
        if (t == 4 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            for (double offset : new double[]{-0.4, 0, 0.4}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootGateWeapon(d2, GOLD, RED, 0.8f);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.2f, 1.1f);
        if (t == 6 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            shootGateWeapon(d, ENUMA_GOLD, GOLD, 2.0f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.6, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(ENUMA_GOLD, GOLD).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootGateWeapon(Vec3 dir, int color1, int color2, float damageMult) {
        // Gate of Babylon weapon firing
    }

    /** Gate of Babylon: Infinite treasury, rains noble phantasms. */
    private final ServantAction gateOfBabylon = act("skill1", 22).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilgamesh.gate");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.9f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(8f).b(4).color(GOLD).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.SHOOT, 2f, 1.3f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
            for (int i = 0; i < 20; i++) {
                Vec3 p = position().add(0, 1.8, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(GOLD, TREASURE_GOLD).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.8, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.8)) {
                if (strike(e, magicPower() * 1.8f, magicSource(null), 0.6, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                }
            }
        }
    });

    /** Sha Naqba Imuru: Omniscience, sees all possibilities. */
    private final ServantAction shaNaqbaImuru = act("skill2", 20).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilgamesh.omniscience");
            sound(GWSounds.MAGIC_CAST, 1.8f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(2).d(14).colors(GOLD, RED).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 3));
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 500, 0));
            // Mark all enemies
            for (LivingEntity e : enemiesNear(position(), 30)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 500, 0));
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.3f).b(15).colors(GOLD, RED).life(15).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.2f);
        }
    });

    /** Golden Rule: Wealth and treasure manipulation. */
    private final ServantAction goldenRule = act("skill3", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilgamesh.golden_rule");
            sound(GWSounds.BUFF, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(TREASURE_GOLD, GOLD).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            heal(getMaxHealth() * 0.2f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 400, 2));
            for (LivingEntity e : alliesNear(position(), 12)) {
                e.heal(15.0f);
                e.addEffect(new MobEffectInstance(MobEffects.LUCK, 400, 1));
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.25f).b(12).colors(TREASURE_GOLD, GOLD).life(12).send(level());
            sound(GWSounds.HEAL, 1.4f, 1.1f);
        }
    });

    /** Enuma Elish: The sword that splits heaven and earth. */
    private final ServantAction np = act("np", 130).rooted().cinematic().onTick(this::npTick);

    public GilgameshEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.GILGAMESH;
    }

    protected float magicPower() {
        return attackDamage() * 1.6f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (gateCooldown > 0) gateCooldown--;
        // Gold particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.6 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(GOLD, TREASURE_GOLD).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 20 && ready(gateOfBabylon) && random.nextInt(80) == 0) return gateOfBabylon;
        if (dist < 25 && ready(shaNaqbaImuru) && random.nextInt(150) == 0) return shaNaqbaImuru;
        if (dist < 15 && ready(goldenRule) && random.nextInt(100) == 0) return goldenRule;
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
            Vfx.npTitle(level(), position(), "grailwar.np.gilgamesh", ENUMA_GOLD, GOLD, 130);
            speak("grailwar.speech.gilgamesh.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(18f).b(4).d(22).colors(GOLD, RED).life(120).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(22f).color(0x30E8B92E).life(200).follow(this).send(level());
        }
        if (t == 30) speak("grailwar.speech.gilgamesh.np2");
        if (t == 35) {
            sound(GWSounds.LASER, 3f, 0.6f);
            sound(GWSounds.EXPLOSION, 2.5f, 0.7f);
            Vfx.of(VfxKind.PILLAR, position()).a(5f).b(80).colors(ENUMA_GOLD, GOLD).life(100).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(30).b(1).color(ENUMA_GOLD).life(50).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.6, 0), 2.0f, 256, ENUMA_GOLD, 80);
            Vfx.shake(level(), position(), 3.0f, 256, 80);
            // Enuma Elish - anti-world
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
                for (int i = 0; i < 50; i++) {
                    Vec3 p = position().add(0, 1.6, 0).add(d.scale(i * 2.5));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(8)).a(0.4f).b(5).colors(ENUMA_GOLD, GOLD).life(10).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.6, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(125)), 4.0)) {
                    if (strike(e, magicPower() * 6.0f, npSource(), 3.5, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 2.0, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200, 2));
                    }
                }
            }
            // World-splitting explosion
            for (LivingEntity e : enemiesNear(position(), 30)) {
                if (strike(e, magicPower() * 4.0f, npSource(), 2.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 3));
                }
            }
        }
        if (t >= 50 && t <= 120 && t % 6 == 0) {
            for (LivingEntity e : enemiesNear(position(), 35)) {
                if (strike(e, magicPower() * 2.5f, npSource(), 1.2, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                }
            }
        }
    }
}