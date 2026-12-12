package com.grailwar.entity.servant.fake;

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
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Zelretch - Caster/Archer / Wizard Marshall, User of Second Magic.
 * Kaleidoscope: Operation of parallel worlds, infinite mana via Jewel Sword.
 * One of the five living True Magic users, master of dimensional travel.
 */
public class ZelretchEntity extends ServantEntity {
    public static final int KALEIDO_RAINBOW = 0xFFFF00FF, KALEIDO_BLUE = 0xFF00BFFF, JEWEL_SWORD_GOLD = 0xFFFFD700, DIMENSION_VOID = 0xFF1A0A2E, PRIZM_RED = 0xFFFF1493;

    private int combo;
    private int comboTimer;
    private int kaleidoscopeCharge = 3;
    private boolean jewelSwordActive = false;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null && kaleidoscopeCharge > 0) {
            kaleidoscopeCharge--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
            shootKaleidoscope(d, KALEIDO_RAINBOW, JEWEL_SWORD_GOLD, 1.2f);
        }
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null && kaleidoscopeCharge > 0) {
            kaleidoscopeCharge--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
            for (double offset : new double[]{-0.5, 0, 0.5}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootKaleidoscope(d2, KALEIDO_BLUE, PRIZM_RED, 1.0f);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null && kaleidoscopeCharge > 0) {
            kaleidoscopeCharge--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
            shootKaleidoscope(d, JEWEL_SWORD_GOLD, KALEIDO_RAINBOW, 2.5f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.8, 0)).dir(d.scale(5)).a(0.25f).b(4).colors(JEWEL_SWORD_GOLD, KALEIDO_BLUE).life(10).variant(2).send(level());
            sound(GWSounds.LASER, 1.8f, 1.2f);
        }
    });

    private void shootKaleidoscope(Vec3 dir, int color1, int color2, float damageMult) {
        // Prismatic beam from Jewel Sword
    }

    /** Kaleidoscope: View and pull from parallel worlds. */
    private final ServantAction kaleidoscope = act("skill1", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.zelretch.kaleidoscope");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(10f).b(5).color(KALEIDO_RAINBOW).life(22).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12) {
            kaleidoscopeCharge = Math.min(5, kaleidoscopeCharge + 2);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 1));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 2));
            // Dimensional rift visual
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(15).colors(KALEIDO_RAINBOW, KALEIDO_BLUE).life(30).variant(Vfx.TEX_SUMMON).send(level());
            for (int i = 0; i < 8; i++) {
                double ang = i * Math.PI * 2 / 8;
                Vec3 p = position().add(Math.cos(ang) * 4, 1, Math.sin(ang) * 4);
                Vfx.of(VfxKind.PILLAR, p).a(1.5f).b(5).colors(KALEIDO_RAINBOW, JEWEL_SWORD_GOLD).life(20).send(level());
            }
            sound(GWSounds.BUFF, 1.6f, 1.1f);
            speak("grailwar.speech.zelretch.kaleidoscope_active");
        }
    });

    /** Jewel Sword Zelretch: Infinite mana, conceptual weapon. */
    private final ServantAction jewelSword = act("skill2", 28).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.zelretch.jewel_sword");
            sound(GWSounds.NP_CHARGE, 2f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(15f).b(4).d(20).colors(JEWEL_SWORD_GOLD, KALEIDO_BLUE).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 14) {
            this.jewelSwordActive = true;
            kaleidoscopeCharge = 5;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 800, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800, 2));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 800, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 800, 3));
            // Infinite mana field
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(15f).color(0x40FFD700).life(800).follow(this).send(level());
            Vfx.of(VfxKind.BURST, position().add(0, 1.8, 0)).a(0.5f).b(25).colors(JEWEL_SWORD_GOLD, KALEIDO_RAINBOW).life(25).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
            speak("grailwar.speech.zelretch.jewel_sword_active");
        }
    });

    /** Dimensional Travel: Blink through parallel worlds, avoid all attacks. */
    private final ServantAction dimensionalTravel = act("skill3", 20).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.zelretch.dimension");
            sound(GWSounds.TELEPORT, 1.5f, 1.3f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(3).d(12).colors(KALEIDO_BLUE, DIMENSION_VOID).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 10 && tg != null) {
            // Teleport behind target
            Vec3 behind = tg.position().subtract(tg.getLookAngle().scale(3));
            teleportTo(behind.x, behind.y, behind.z);
            faceToward(tg.position());
            Vfx.of(VfxKind.SPIRAL, position().add(0, 1.8, 0)).dir(new Vec3(0, 1, 0)).a(0.5f).b(4).colors(KALEIDO_RAINBOW, KALEIDO_BLUE).life(15).variant(Vfx.P_GLOW).send(level());
            sound(GWSounds.TELEPORT, 1.2f, 1.5f);
            // Counter attack
            strike(tg, magicPower() * 2.5f, magicSource(null), 1.0, true);
        }
    });

    /** Ethereal Dark - Kaleidoscope: Second Magic, infinite parallel world assault. */
    private final ServantAction np = act("np", 160).rooted().cinematic().onTick(this::npTick);

    public ZelretchEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ZELRETCH;
    }

    protected float magicPower() {
        float mult = 1.6f + kaleidoscopeCharge * 0.15f;
        if (jewelSwordActive) mult *= 2.0f;
        return attackDamage() * mult;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Kaleidoscope particles - prismatic
        if (tickCount % 15 == 0) {
            int color1 = switch (random.nextInt(3)) {
                case 0 -> KALEIDO_RAINBOW;
                case 1 -> KALEIDO_BLUE;
                default -> PRIZM_RED;
            };
            int color2 = switch (random.nextInt(3)) {
                case 0 -> JEWEL_SWORD_GOLD;
                case 1 -> KALEIDO_RAINBOW;
                default -> KALEIDO_BLUE;
            };
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 3, 1.8 + random.nextDouble() * 3, (random.nextDouble() - 0.5) * 3))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.2, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.12f).b(1).colors(color1, color2).life(25).send(level());
        }
        // Kaleidoscope charge regeneration
        if (tickCount % 180 == 0 && kaleidoscopeCharge < 5) kaleidoscopeCharge++;
        // Jewel Sword visual
        if (jewelSwordActive && tickCount % 10 == 0) {
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x30FFD700).life(20).follow(this).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (kaleidoscopeCharge < 2 && ready(kaleidoscope) && random.nextInt(80) == 0) return kaleidoscope;
        if (!jewelSwordActive && dist < 20 && ready(jewelSword) && (getHealth() < getMaxHealth() * 0.7f || random.nextInt(150) == 0)) return jewelSword;
        if (dist < 15 && ready(dimensionalTravel) && random.nextInt(100) == 0) return dimensionalTravel;
        if (dist <= 20 && cooldowns.getInt("ranged") <= 0 && kaleidoscopeCharge > 0) {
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
            Vfx.npTitle(level(), position(), "grailwar.np.zelretch", KALEIDO_RAINBOW, KALEIDO_BLUE, 160);
            speak("grailwar.speech.zelretch.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(25f).b(6).d(30).colors(KALEIDO_RAINBOW, KALEIDO_BLUE).life(150).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(30f).color(0x40FF00FF).life(300).follow(this).send(level());
        }
        if (t == 35) speak("grailwar.speech.zelretch.np2");
        if (t == 40) {
            kaleidoscopeCharge = 5;
            this.jewelSwordActive = true;
            sound(GWSounds.LASER, 3f, 0.6f);
            sound(GWSounds.HOLY_CHOIR, 2.5f, 0.9f);
            sound(GWSounds.RUPTURE, 2f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(6f).b(90).colors(KALEIDO_RAINBOW, JEWEL_SWORD_GOLD).life(120).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(32).b(1).color(KALEIDO_BLUE).life(70).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.8, 0), 2.2f, 256, KALEIDO_RAINBOW, 100);
            Vfx.shake(level(), position(), 3.0f, 256, 100);
            // Ethereal Dark - infinite parallel world blades
            for (LivingEntity e : enemiesNear(position(), 30)) {
                if (strike(e, magicPower() * 6.0f, npSource(), 4.0, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 2.5, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 500, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 500, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 500, 4));
                }
            }
            // Parallel world blades rain
            for (int i = 0; i < 20; i++) {
                double ang = i * Math.PI * 2 / 20;
                double r = 6 + random.nextDouble() * 22;
                Vec3 p = position().add(Math.cos(ang) * r, 1, Math.sin(ang) * r);
                Vfx.of(VfxKind.PILLAR, p).a(2.5f).b(12).colors(KALEIDO_RAINBOW, JEWEL_SWORD_GOLD).life(80).send(level());
            }
        }
        if (t >= 50 && t <= 150 && t % 4 == 0) {
            for (LivingEntity e : enemiesNear(position(), 35)) {
                if (strike(e, magicPower() * 4.0f, npSource(), 2.2, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 150, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                }
            }
            // Ongoing Kaleidoscope field
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(40f).color(0x30FF00FF).life(20).follow(this).send(level());
        }
    }
}