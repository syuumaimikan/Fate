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
 * Tsubaki Kuruoka - Ruler / Dreamer of Snowfield.
 * Reality Marble: Nameless Forest / Dream World.
 * A comatose girl whose dreams overwrite reality in Snowfield.
 * Her Reality Marble turns the city into a storybook world.
 */
public class TsubakiEntity extends ServantEntity {
    public static final int DREAM_PINK = 0xFFFFB6C1, DREAM_PURPLE = 0xFF9370DB, NIGHTMARE_BLACK = 0xFF1A1A2E, STORYBOOK_GOLD = 0xFFFFD700, INNOCENT_WHITE = 0xFFFFFAFA;

    private int combo;
    private int comboTimer;
    private int dreamFragments = 3;
    private boolean realityMarbleActive = false;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null && dreamFragments > 0) {
            dreamFragments--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.4, 0)).normalize();
            shootDream(d, DREAM_PINK, STORYBOOK_GOLD, 1.0f);
        }
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null && dreamFragments > 0) {
            dreamFragments--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.4, 0)).normalize();
            for (double offset : new double[]{-0.3, 0, 0.3}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootDream(d2, DREAM_PURPLE, INNOCENT_WHITE, 0.8f);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null && dreamFragments > 0) {
            dreamFragments--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.4, 0)).normalize();
            shootDream(d, STORYBOOK_GOLD, DREAM_PINK, 2.2f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.4, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(STORYBOOK_GOLD, DREAM_PINK).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootDream(Vec3 dir, int color1, int color2, float damageMult) {
        // Dream projectile - storybook page that rewrites reality
    }

    /** Dream Manifestation: Brings a dream into reality. */
    private final ServantAction dreamManifest = act("skill1", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.tsubaki.dream");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.4, 0)).a(6f).b(3).color(DREAM_PINK).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.SUMMON, 1.6f, 1.1f);
            Vec3 targetPos = tg.position().add(0, tg.getBbHeight() * 0.5, 0);
            // Manifest dream construct
            Vfx.of(VfxKind.PILLAR, targetPos).a(3f).b(8).colors(DREAM_PINK, STORYBOOK_GOLD).life(40).send(level());
            for (LivingEntity e : enemiesNear(targetPos, 5)) {
                if (strike(e, magicPower() * 2.0f, magicSource(null), 0.6, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 1));
                }
            }
            dreamFragments = Math.min(5, dreamFragments + 1);
        }
    });

    /** Nightmare Invasion: Turns dreams into nightmares, fear effect. */
    private final ServantAction nightmareInvasion = act("skill2", 25).rooted().cooldown(140).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.tsubaki.nightmare");
            sound(GWSounds.MAGIC_CAST, 1.3f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(2).d(12).colors(NIGHTMARE_BLACK, DREAM_PURPLE).life(22).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.CURSE, 1.8f, 1.2f);
            Vec3 targetPos = tg.position().add(0, tg.getBbHeight() * 0.5, 0);
            Vfx.of(VfxKind.BURST, targetPos).a(0.5f).b(20).colors(NIGHTMARE_BLACK, DREAM_PURPLE).life(20).send(level());
            for (LivingEntity e : enemiesNear(targetPos, 8)) {
                if (strike(e, magicPower() * 2.2f, magicSource(null), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 400, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                }
            }
            dreamFragments = Math.min(5, dreamFragments + 1);
        }
    });

    /** Nameless Forest: Reality Marble - overwrites Snowfield with dream world. */
    private final ServantAction namelessForest = act("skill3", 30).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.tsubaki.nameless_forest");
            sound(GWSounds.NP_CHARGE, 2f, 0.8f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(15f).color(0x40FFB6C1).life(120).follow(this).send(level());
        }
        if (t == 15) {
            this.realityMarbleActive = true;
            dreamFragments = 5;
            heal(getMaxHealth() * 0.4f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 800, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 800, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 800, 2));
            // Reality Marble expands
            for (LivingEntity e : enemiesNear(position(), 25)) {
                e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 600, 3));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 3));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 2));
                e.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 600, 2));
            }
            for (LivingEntity e : alliesNear(position(), 25)) {
                e.heal(e.getMaxHealth() * 0.3f);
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 2));
                e.addEffect(new MobEffectInstance(MobEffects.LUCK, 600, 2));
                e.removeAllEffects();
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.6f).b(30).colors(STORYBOOK_GOLD, DREAM_PINK).life(30).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
            speak("grailwar.speech.tsubaki.nameless_forest_active");
        }
    });

    /** Once Upon a Time in Snowfield: Ultimate Reality Marble deployment. */
    private final ServantAction np = act("np", 112).rooted().cinematic().onTick(this::npTick);

    public TsubakiEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.TSUBAKI;
    }

    protected float magicPower() {
        return attackDamage() * (realityMarbleActive ? 2.5f : 1.4f) * (1.0f + dreamFragments * 0.1f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Dream particles
        if (tickCount % 20 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2.5, 1.4 + random.nextDouble() * 2.5, (random.nextDouble() - 0.5) * 2.5))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.15, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.1f).b(1).colors(DREAM_PINK, DREAM_PURPLE).life(30).send(level());
        }
        // Dream fragment regeneration
        if (tickCount % 240 == 0 && dreamFragments < 5) dreamFragments++;
        // Reality Marble visual
        if (realityMarbleActive && tickCount % 10 == 0) {
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(30f).color(0x20FFB6C1).life(20).follow(this).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dreamFragments < 2 && ready(dreamManifest) && random.nextInt(80) == 0) return dreamManifest;
        if (dist < 20 && ready(nightmareInvasion) && random.nextInt(100) == 0) return nightmareInvasion;
        if (!realityMarbleActive && dist < 22 && ready(namelessForest) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(150) == 0)) return namelessForest;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0 && dreamFragments > 0) {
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

    private void npTick(int tick, @Nullable LivingEntity target) {
        Vec3 center = position();
        if (tick == 0) {
            Vfx.npTitle(level(), center, "grailwar.np.tsubaki", DREAM_PINK, DREAM_PURPLE, 103);
            Vfx.of(VfxKind.CIRCLE, center.add(0, 0.06, 0)).a(9f).b(3).d(15)
                    .colors(DREAM_PINK, DREAM_PURPLE).life(109).variant(Vfx.TEX_RUNE).send(level());
            sound(GWSounds.CHIME_ECHO, 1.55f, 0.7f);
        }
        if (tick == 28) sound(GWSounds.GALLOP, 1.4f, 0.7f);
        // once the dream has closed round them, the Pale Rider rides once round its edge, a pale shape at a gallop
        if (tick >= 30 && tick <= 46 && tick % 2 == 0) {
            double a0 = (tick - 30) / 2 * 0.7, a1 = a0 + 0.7;
            Vec3 p0 = center.add(Math.cos(a0) * 8, 1.0, Math.sin(a0) * 8), p1 = center.add(Math.cos(a1) * 8, 1.0, Math.sin(a1) * 8);
            Vfx.of(VfxKind.BEAM, p0).dir(p1.subtract(p0)).a(0.5f).b(2).colors(0xFFD8E0D0, INNOCENT_WHITE).life(10).variant(2).send(level());
            Vfx.burst(level(), p1, Vfx.P_SMOKE, 4, 0.1f, 0.5f, 0xFFB8C2B0, 22);
        }
        if (tick == 21) {
            Vfx.shockwave(level(), center.add(0, 0.1, 0), 9f, 0xFFD8E0D0, 20, false);
            Vfx.flash(level(), center, 0.5f, 40, 0xFFE6ECDF, 10);
            sound(GWSounds.CHIME_ECHO, 1.4f, 0.5f);
        }
        // the dream closes over them: each enemy is swallowed by a column of pale light
        if (tick == 60) {
            for (LivingEntity enemy : enemiesNear(center, 9)) {
                Vfx.of(VfxKind.SKY_PILLAR, enemy.position()).a(1.1f).b(18).colors(0xFFD8E0D0, DREAM_PURPLE).life(20).range(96).send(level());
                enemy.invulnerableTime = 0;
                strike(enemy, attackDamage() * 1.4f, npSource(), 0.2, true);
                enemy.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            }
            Vfx.impactFrame(level(), center.add(0, 1, 0), Vfx.INK_MONO, 5);
            Vfx.shake(level(), center, 1.0f, 30, 12);
            sound(GWSounds.BIG_IMPACT, 1.3f, 0.7f);
        }
        if (tick == 21) {
            Vfx.of(VfxKind.DOME, center.add(0, 0.06, 0)).a(9f).color(0x2D746280).life(88).send(level());
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI / 6;
                Vec3 edge = center.add(Math.cos(angle) * 8, 0.1, Math.sin(angle) * 8);
                Vfx.of(VfxKind.CLOUD, edge).a(1.28f).colors(0xFF736281, DREAM_PURPLE).life(84).send(level());
            }
        }
        if (tick < 24 || tick > 96 || tick % 12 != 0) return;
        Vfx.shockwave(level(), center.add(0, 0.12, 0), 9f, 0xAAB8C2B0, 14, false);
        for (LivingEntity enemy : enemiesNear(center, 9)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 26, 2));
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 26, 1));
            enemy.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 30, 0, false, false));
            Vfx.burst(level(), enemy.getEyePosition(), Vfx.P_SMOKE, 6, 0.1f, 0.4f, 0xFFB8C2B0, 20);
        }
        for (LivingEntity ally : alliesNear(center, 9)) {
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 26, 0, false, false));
        }
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 22, 1, false, false));
    }
}
