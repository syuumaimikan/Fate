package com.grailwar.entity.servant.tsukihime_knk;

import com.grailwar.core.ServantType;
import com.grailwar.entity.misc.MahoyoConstruct;
import com.grailwar.entity.misc.MahoyoConstruct.Form;
import com.grailwar.entity.proj.MagicBoltEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.magecraft.LeylineSites;
import com.grailwar.registry.GWBlocks;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import java.util.ArrayList;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

public class AliceEntity extends ServantEntity {
    private static final int BELL_BLUE = 0xFF7BCDF1;
    private static final int SNARK_GREEN = 0xFF75E4A0;
    private static final int MOON_GOLD = 0xFFECFF93;
    private static final int GLASS = 0xFFD0F3F3;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private int nightTicks;
    private int robinCooldown;
    private int combo;
    private Vec3 moonTarget;
    private Vec3 roseCenter;
    private Vec3 dumptyEgg;

    private final ServantAction atk1 = basic("attack1", 10, 4, 2);
    private final ServantAction atk2 = basic("attack2", 12, 5, 3);
    private final ServantAction atk3 = basic("attack3", 16, 6, 4);

    /**
     * Four and twenty blackbirds out of the pie: each attack lets a few of them loose from behind her, fanning out
     * before they wheel round onto the target.
     */
    private ServantAction basic(String name, int duration, int fireTick, int birds) {
        return act(name, duration).rooted().cooldown(5).cooldownKey("ranged").onTick((t, target) -> {
            if (t != fireTick) return;
            float each = attackDamage() * (nightTicks > 0 ? 1.4f : 1.05f) * (birds == 2 ? 0.6f : 2.2f / birds);
            for (int i = 0; i < birds; i++) {
                double side = birds == 1 ? 0 : (i / (birds - 1.0) - 0.5) * 1.6;
                Vec3 start = local(side, 1.5 + Math.abs(side) * 0.2, -0.2);
                Vec3 out = aimDir().add(new Vec3(-forward().z, 0, forward().x).scale(side * 0.9)).add(0, 0.35, 0).normalize();
                var bird = new MagicBoltEntity(level(), this, MagicBoltEntity.PLOY, each);
                bird.setPos(start);
                bird.shoot(out, 0.95f);
                bird.setHoming(target);
                level().addFreshEntity(bird);
            }
            Vfx.burst(level(), local(0, 1.5, -0.2), Vfx.P_FEATHER, 6 + birds * 3, 0.2f, 0.18f, 0xFF1A1A26, 22);
            sound(GWSounds.CHIME_ECHO, 0.5f, 1.7f);
        });
    }

    /** Diddle Diddle establishes the dark conditions needed by the other Ploys. */
    private final ServantAction diddle = act("skill1", 22).rooted().cooldown(160).onTick((t, target) -> {
        if (t == 0) {
            speak("grailwar.speech.alice.diddle");
            sound(GWSounds.CHIME_ECHO, 1.2f, 0.68f);
        }
        if (t != 11) return;
        if (tryMirrorWard()) return;
        boolean dark = !level().isDay() && level().getBrightness(LightLayer.BLOCK, blockPosition()) < 11;
        if (dark) nightTicks = 240;
        Vec3 bell = local(0, 0.06, 0.6);
        Vfx.of(VfxKind.GLASS_BELL, bell.add(0, dark ? 2.4 : 1.9, 0)).a(dark ? 1.15f : 0.7f).b(dark ? 2.4f : 1.9f)
                .colors(0xFF8FD8FF, 0xFFF0FCFF).life(dark ? 70 : 36).range(96).send(level());
        Vfx.circle(level(), bell, UP, dark ? 9 : 2.1f, 0xAEC1DEF2, 38, Vfx.TEX_RUNE, -0.7f);
        Vfx.shockwave(level(), bell, dark ? 11 : 2.3f, 0x803692C1, 30, false);
        if (dark) {
            for (var enemy : enemiesNear(bell, 11)) enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120));
            // the glass cat bell rings under the ground and the night itself deepens: the sky drops to ink and violet
            Vfx.atmosphere(level(), bell, 0xFF02030C, 0xFF1A1440, 0xFF5A3A9A, 0.85f, 0.6f, 0, 0, 240);
            for (int ring = 0; ring < 3; ring++) {
                Vfx.of(VfxKind.SHOCKWAVE, bell.add(0, 0.1 + ring * 0.05, 0)).a(7 + ring * 6).b(1).color(0xFF8FC6FF)
                        .life(26 + ring * 8).variant(1).range(96).send(level());
            }
            Vfx.burst(level(), bell.add(0, 0.4, 0), Vfx.P_GLOW, 40, 0.5f, 0.2f, 0xFFB8DCFF, 40);
            Vfx.impactFrame(level(), bell, Vfx.INK_VIOLET, 4);
        } else {
            speak("grailwar.speech.alice.diddle_light");
        }
    });

    /** The twins take their sixth form and bite down to bind a moving target. */
    private final ServantAction twins = act("skill2", 25).rooted().cooldown(120).onTick((t, target) -> {
        if (t != 12 || !(level() instanceof ServerLevel server)) return;
        speak("grailwar.speech.alice.twins");
        sound(GWSounds.SUMMON, 0.9f, 1.35f);
        for (int side : new int[]{-1, 1}) {
            Vec3 at = local(side * 0.9, 0, 0.9);
            MahoyoConstruct.manifest(server, Form.TWIN, at, getYRot(), this, target, 150);
            Vfx.flare(server, at.add(0, 0.6, 0), 0.55f, GLASS, 10);
        }
    });

    /** The stone form is conjured beside water rather than on dry land. */
    private final ServantAction thames = act("skill3", 30).rooted().cooldown(200).onTick((t, target) -> {
        if (t != 15 || !(level() instanceof ServerLevel server)) return;
        if (!waterNear()) {
            speak("grailwar.speech.alice.thames_dry");
            return;
        }
        speak("grailwar.speech.alice.thames");
        Vec3 at = local(0, 0, 2.5);
        MahoyoConstruct troll = MahoyoConstruct.manifest(server, Form.TROLL, at, getYRot(), this, target, 220);
        if (troll != null) {
            // the giant of the bridge is as big as the water it rises from allows: a stream gives a two-storey
            // stone giant, a real river one as tall as a four-storey building
            double size = 3.0 + Math.min(1.2, waterAround() / 60.0);
            var scale = troll.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
            if (scale != null) scale.setBaseValue(size);
            troll.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(44 * size);
            troll.setHealth(troll.getMaxHealth());
            troll.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(5 * (1 + size * 0.4));
            sound(GWSounds.EARTH, 2.2f, 0.55f);
            Vfx.shockwave(level(), at.add(0, 0.05, 0), (float) (5 * size), 0xB080B9C3, 24, true);
            Vfx.of(VfxKind.DEBRIS_LIFT, at).a((float) (2.5 * size)).b(18).colors(0xFF6E6A62, 0xFFA8B8C0).life(30).range(96).send(level());
            Vfx.burst(level(), at.add(0, 1, 0), Vfx.P_SMOKE, 40, 0.4f, 1.6f, 0x9A8AA0A8, 40);
            Vfx.shake(level(), at, 0.7f, 48, 16);
        }
    });

    private final ServantAction starlings = act("skill4", 32).rooted().cooldown(150).onTick((t, target) -> {
        if (t != 10) return;
        Vec3 center = position();
        speak("grailwar.speech.alice.starlings");
        sound(GWSounds.CHIME_ECHO, 0.9f, 1.48f);
        Vfx.of(VfxKind.PLOY_FLOCK, center).a(13).colors(0xFF201F33, BELL_BLUE).life(46).send(level());
        for (LivingEntity enemy : enemiesNear(center, 13)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 180));
            Vfx.flare(level(), enemy.getEyePosition(), 0.36f, BELL_BLUE, 15);
        }
    });

    private final ServantAction dumpty = act("skill5", 86).rooted().needsTarget().cooldown(160).onTick((t, target) -> {
        if (t == 9 && target != null) {
            dumptyEgg = target.position().add(forward().scale(-2.5)).add(0, 3, 0);
            speak("grailwar.speech.alice.dumpty");
            sound(GWSounds.CHIME_ECHO, 0.85f, 1.2f);
        }
        if (target == null || !target.isAlive() || t < 10) return;
        Vec3 egg = dumptyEgg;
        if (t % 8 == 2 && t < 74) {
            Vfx.of(VfxKind.PLOY_EGG, egg).a(0.70f).colors(0xFFD6AB6B, 0xFFFEEAC6).life(8).send(level());
        }
        if (t < 30 || t > 74) return;
        boolean watching = target.getViewVector(1).dot(egg.subtract(target.getEyePosition()).normalize()) > 0.80;
        if (watching && t < 74) return;
        Vec3 floor = egg.add(0, -3, 0);
        for (LivingEntity enemy : enemiesNear(floor, 3.5)) {
            if (strike(enemy, attackDamage() * (watching ? 1.45f : 2.0f), damageSources().magic(), 0.40, false)) {
                enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
            }
        }
        Vfx.burst(level(), floor.add(0, 0.5, 0), Vfx.P_SPARK, 35, 0.5f, 0.22f, 0xFFE0BA87, 26);
        Vfx.shockwave(level(), floor.add(0, 0.1, 0), 3.5f, 0xB8FFE9C7, 14, false);
        sound(GWSounds.SHATTER, 1.2f, 0.92f);
        endAction();
    });

    private static final int ROSE = 0xFFAA2949;
    /** Wandersnatch's fog covers a whole quarter of town and the hound in it stands over twenty metres. */
    private static final float HOUND_FOG = 40, HOUND_SCALE = 3.2f;
    /** Flat Snark's bounded field: the ground the false moon's light turns into its own playground. */
    private static final float SNARK_FIELD = 26, SNARK_FIELD_NIGHT = 34;
    private final ServantAction wandersnatch = act("np_wandersnatch", 100).rooted().cinematic()
            .clash(42, 24, ROSE).onTick((t, target) -> {
                if (t == 0) {
                    Vec3 offset = target == null ? forward().scale(9) : target.position().subtract(position());
                    roseCenter = position().add(offset.lengthSqr() > 20 * 20 ? offset.normalize().scale(20) : offset);
                    Vfx.npTitle(level(), position(), "grailwar.np.alice_kuonji.wandersnatch", ROSE, GLASS, 78);
                    Vfx.of(VfxKind.WANDERSNATCH, roseCenter).dir(forward()).a(HOUND_FOG).c(HOUND_SCALE).colors(0xFF302936, ROSE)
                            .life(100).range(160).send(level());
                    // the white fog the beast walks in swallows the sky
                    Vfx.atmosphere(level(), roseCenter, 0xFF1A1418, 0xFFCFC6CC, 0xFFEDE6EA, 0.7f, 0.9f, 0, 0, 104);
                    sound(GWSounds.CHIME_ECHO, 1.4f, 0.57f);
                }
                if (t < 42 || t > 82 || (t - 42) % 20 != 0) return;
                if (t == 42) {
                    sound(GWSounds.RUPTURE, 1.6f, 0.70f);
                    Vfx.screenSlash(level(), roseCenter, 3, 62, 0xFFC0203A, 12);
                    Vfx.impactFrame(level(), roseCenter, Vfx.INK_BLOOD, 5);
                    Vfx.shake(level(), roseCenter, 0.7f, 40, 12);
                }
                Vec3 face = roseCenter.add(0, 7 * HOUND_SCALE, 0);
                // anyone lost in the fog is hunted; only those who look the beast in the face see it whole and slip away
                for (LivingEntity enemy : enemiesNear(roseCenter, HOUND_FOG * 0.85)) {
                    boolean seesHound = enemy.getViewVector(1).dot(face.subtract(enemy.getEyePosition()).normalize()) > 0.83
                            && enemy.distanceToSqr(roseCenter) > 9;
                    if (seesHound) continue;
                    if (strike(enemy, attackDamage() * (t == 42 ? 1.9f : 0.65f), npSource(), 0.28, true)) {
                        enemy.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40));
                        enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 36, 1));
                    }
                }
            });

    /**
     * Flat Snark, the Moon Oil: a film of oil spreads over the whole night sky and shows a false moon with a face, and
     * inside its bounded field the scrapped rides come back as Kickshaws, a phantom Ferris wheel and galloping
     * carousel horses, while oil-light rains over everyone caught inside. It is only oil: if Alice catches fire before
     * it lands, the Snark burns away.
     */
    private final ServantAction flatSnark = act("np", 110).rooted().cinematic().clash(59, 32, SNARK_GREEN).onTick((t, target) -> {
        boolean enhanced = nightTicks > 0 || !level().isDay();
        float field = enhanced ? SNARK_FIELD_NIGHT : SNARK_FIELD;
        if (t == 0) {
            Vec3 desired = target == null ? local(0, 0, 9) : target.position();
            Vec3 to = desired.subtract(position());
            moonTarget = to.lengthSqr() > 24 * 24 ? position().add(to.normalize().scale(24)) : desired;
            Vfx.npTitle(level(), position(), "grailwar.np.alice_kuonji", SNARK_GREEN, GLASS, 80);
            // the false moon's light floods the sky green before the moon itself rises
            Vfx.atmosphere(level(), moonTarget, 0xFF020A08, 0xFF0E3A2A, 0xFF2F7A5A, 0.82f, 0.5f, 0, 0, 114);
            sound(GWSounds.CHIME_ECHO, 1.7f, 0.66f);
            Vfx.circle(level(), position().add(0, 0.055, 0), UP, 4.3f, 0x7769DCAA, 46, Vfx.TEX_RUNE, -0.8f);
        }
        if (moonTarget == null) return;
        Vec3 moon = moonTarget.add(0, 58, 0).add(moonTarget.subtract(position()).normalize().scale(20));
        if (isOnFire() && t > 4 && t < 59) {
            // the Snark is oil: fire takes it, and the field goes up in green flame
            Vfx.of(VfxKind.FIRE_SWEEP, moonTarget).a(field * 0.6f).b(1).colors(0xFF3FCF7A, 0xFFE8FFD0).life(24).range(128).send(level());
            Vfx.flare(level(), moon, 9f, 0xFFB8FFC8, 16);
            sound(GWSounds.EXPLOSION, 2f, 1.3f);
            speak("grailwar.speech.alice.diddle_light");
            moonTarget = null;
            endAction();
            return;
        }
        if (t == 10) {
            lightCarnival();
            Vfx.of(VfxKind.GATHER, position().add(0, 2.2, 0)).a(3.4f).b(2).colors(SNARK_GREEN, GLASS)
                    .variant(Vfx.P_EMBER).life(25).send(level());
            // the bounded field is drawn over the ground, and the scrapped rides start to come back
            Vfx.circle(level(), moonTarget.add(0, 0.06, 0), UP, field, 0x8869DCAA, 98, Vfx.TEX_RUNE, 0.25f);
            Vfx.of(VfxKind.KICKSHAW_PARADE, moonTarget).dir(moonTarget.subtract(position())).a(field)
                    .colors(0xFF6FF0A8, 0xFFF2FFB0).life(98).range(160).send(level());
            Vfx.of(VfxKind.DEBRIS_LIFT, moonTarget).a(field * 0.7f).b(26).colors(0xFF4A5A50, 0xFF9CE8B8).life(60).range(128).send(level());
        } else if (t == 27) {
            // the oil film over the sky, and in it the moon with a face, as wide as the field below
            Vfx.of(VfxKind.MOON_OIL, moon).a(field * 0.9f).colors(0xFF34C986, MOON_GOLD).variant(2).life(82).range(192).send(level());
            Vfx.of(VfxKind.MOON_OIL, moon.add(0, 4, 0)).c(field * 0.5f).colors(0xFF1E6A48, 0xFFB8FFD8).variant(1).life(82).range(192).send(level());
            Vfx.of(VfxKind.BEAM, position().add(0, 2.2, 0)).dir(moon.subtract(position().add(0, 2.2, 0)))
                    .a(0.3f).b(8).colors(0xFF59E58F, GLASS).life(18).variant(2).range(160).send(level());
            sound(GWSounds.ENUMA_PRESSURE, 1.4f, 1.4f);
        } else if (t == 47) {
            Vfx.shockwave(level(), moonTarget.add(0, 0.08, 0), field * 0.5f, 0x8856CD9F, 16, false);
        } else if (t == 59 || t == 71 || t == 83) {
            moonVolley(moon, field, t - 59);
            // everyone inside the field is struck without fail and frozen with terror; the first fall is the heavy one
            for (LivingEntity enemy : enemiesNear(moonTarget, field)) {
                enemy.invulnerableTime = 0;
                float mult = t == 59 ? (enhanced ? 3.0f : 1.7f) : (enhanced ? 0.6f : 0.4f);
                if (strike(enemy, attackDamage() * mult, npSource(), t == 59 ? 0.6 : 0.2, true)) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 110, 2));
                    enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 110, 1));
                    if (t == 59) enemy.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60));
                }
            }
            if (t != 59) return;
            Vfx.shockwave(level(), moonTarget.add(0, 0.045, 0), field, 0xA878DDAA, 28, false);
            Vfx.burst(level(), moonTarget.add(0, 0.6, 0), Vfx.P_SMOKE, 60, 0.5f, 1.4f, 0x9A3FCF8A, 50);
            Vfx.impactFrame(level(), moonTarget, Vfx.INK_MONO, 5);
            Vfx.fovPunch(level(), moonTarget, 0.14f, 12);
            Vfx.shake(level(), moonTarget, 0.8f, 64, 14);
            sound(GWSounds.SHATTER, 1.6f, 0.62f);
        }
    });

    private boolean tryMirrorWard() {
        if (!(level() instanceof ServerLevel server) || !(getOwner() instanceof ServerPlayer owner)) return false;
        Vec3 start = getEyePosition();
        Vec3 towardAim = aim().subtract(start);
        if (towardAim.lengthSqr() < 1e-6) return false;
        var hit = server.clip(new ClipContext(start, start.add(towardAim.normalize().scale(14)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        BlockPos anchor = hit.getBlockPos();
        if (!server.getBlockState(anchor).is(GWBlocks.LEYLINE_ANCHOR.get())) return false;
        if (LeylineSites.get(server).buildWard(server, anchor, owner)) {
            Vec3 center = Vec3.atCenterOf(anchor);
            Vfx.burst(server, center.add(0, 0.8, 0), Vfx.P_SMOKE, 18, 0.16f, 0.36f, 0xA47A90D8, 38);
            speak("grailwar.speech.alice.mirror");
        }
        return true;
    }

    private void lightCarnival() {
        BlockPos nearby = BlockPos.findClosestMatch(blockPosition(), 15, 4,
                pos -> level().hasChunkAt(pos) && level().getBlockState(pos).is(GWBlocks.PARK_MARKER.get())).orElse(null);
        if (nearby == null) {
            Vfx.of(VfxKind.MOON_OIL, local(0, 0.3, 14)).dir(forward()).colors(0xFF80F8B1, 0xFF9CCBFF).life(72).send(level());
            return;
        }
        Direction facing = level().getBlockState(nearby).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
        Vec3 ride = Vec3.atBottomCenterOf(nearby.relative(facing, 27).relative(facing.getClockWise(), 13)).add(0, 11.5, 0);
        Vfx.of(VfxKind.FLARE, ride).a(1.65f).color(0x96A5FFE1).life(65).send(level());
        Vfx.of(VfxKind.FLARE, ride.add(0, -8, 0)).a(1.15f).color(0x96FFBC65).life(48).send(level());
    }

    /** Shafts of oil-light falling from the false moon onto points spread over the whole field. */
    private void moonVolley(Vec3 moon, float field, int delay) {
        Vfx.flare(level(), moon, delay == 0 ? 8f : 4f, MOON_GOLD, 10);
        int shafts = delay == 0 ? 12 : 8;
        for (int i = 0; i < shafts; i++) {
            double angle = i * 2.399963 + delay * 0.37;
            double reach = (i == 0 && delay == 0) ? 0 : field * Math.sqrt((i + 0.5) / shafts) * 0.9;
            Vec3 impact = moonTarget.add(Math.cos(angle) * reach, 0.1, Math.sin(angle) * reach);
            Vfx.of(VfxKind.BEAM, moon).dir(impact.subtract(moon)).a(delay == 0 ? 0.9f : 0.55f).b(3)
                    .colors(i % 2 == 0 ? 0xFF45F179 : 0xFFC2ED49, MOON_GOLD).life(12).variant(2).range(192).send(level());
            Vfx.burst(level(), impact.add(0, 0.25, 0), Vfx.P_EMBER, 10, 0.4f, 0.2f, MOON_GOLD, 22);
            Vfx.shockwave(level(), impact, 2.6f, 0x9078DDAA, 12, false);
        }
    }

    public AliceEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ALICE_KUONJI;
    }

    @Override
    protected List<SkillSlot> buildSkillSlots() {
        List<SkillSlot> slots = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            ServantAction a = action("skill" + i);
            if (a != null) {
                SkillType type = inferSkillType(a);
                SkillBranch branch = inferSkillBranch(a);
                slots.add(new SkillSlot(a, i, type, branch));
            }
        }
        return slots;
    }

    @Override
    protected void serverTick() {
        if (nightTicks > 0) nightTicks--;
        if (robinCooldown > 0) robinCooldown--;
    }

    @Override
    public boolean hurt(DamageSource source, float damage) {
        if (!level().isClientSide && isAlive() && robinCooldown == 0 && source.getEntity() != null
                && isHostileTo(source.getEntity()) && damage >= getMaxHealth() * 0.12f
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            robinCooldown = 300;
            Vfx.burst(level(), position().add(0, 1.35, 0), Vfx.P_FEATHER, 12, 0.22f, 0.16f, BELL_BLUE, 18);
            sound(GWSounds.CHIME_ECHO, 0.8f, 1.6f);
            return false;
        }
        return super.hurt(source, damage);
    }

    private int waterAround() {
        int water = 0;
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -3, -8), center.offset(8, 1, 8))) {
            if (level().getFluidState(pos).is(FluidTags.WATER)) water++;
        }
        return water;
    }

    private boolean waterNear() {
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 0, 4))) {
            if (level().getFluidState(pos).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    void extinguishDiddle() {
        nightTicks = 0;
    }

    @Override
    @Nullable
    protected ServantAction chooseAction(LivingEntity target, double distance) {
        if (nightTicks == 0 && !level().isDay() && ready(diddle)) return diddle;
        if (distance < 12 && ready(twins) && random.nextInt(75) == 0) return twins;
        if (distance < 14 && ready(thames) && random.nextInt(75) == 0 && waterNear()) return thames;
        if (distance < 13 && ready(starlings) && !target.hasEffect(MobEffects.GLOWING) && random.nextInt(95) == 0) return starlings;
        if (distance < 10 && ready(dumpty) && random.nextInt(95) == 0) return dumpty;
        if (distance >= 18 || cooldowns.getInt("ranged") > 0) return null;
        return switch (combo++ % 3) {
            case 0 -> atk1;
            case 1 -> atk2;
            default -> atk3;
        };
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        if (getOwner() instanceof ServerPlayer owner && owner.isShiftKeyDown()) return wandersnatch;
        if (getOwner() == null && getHealth() < getMaxHealth() * 0.35f) return wandersnatch;
        return flatSnark;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }
}
