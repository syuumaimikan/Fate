package com.grailwar.magus;

import com.grailwar.entity.proj.SpellBoltEntity;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.master.MasterData;
import com.grailwar.master.MasterManager;
import com.grailwar.registry.GWDamage;
import com.grailwar.registry.GWItems;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** What each craft does when it takes hold. Called by {@link MagusManager} once the mana is paid and the chant is done. */
final class Spells {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    static void perform(ServerPlayer p, MasterData md, Spell s, boolean alt, MagusManager.Active a) {
        float pw = MagusManager.power(md, s);
        Level level = p.level();
        long now = level.getGameTime();
        if (s != Spell.BLOOD_OFFERING && now < a.offeringUntil) {
            // the offered blood is spent on this craft
            pw *= 1.5f;
            a.offeringUntil = 0;
            Vfx.burst(level, MagusManager.hand(p), Vfx.P_BLOOD_ROSE, 12, 0.12f, 0.2f, Spell.BLOOD_OFFERING.color, 20);
            Vfx.circle(level, MagusManager.hand(p), p.getLookAngle(), 0.9f, Spell.BLOOD_OFFERING.color, 12, Vfx.TEX_BLOOD, 4f);
        }
        switch (s) {
            case GANDR -> {
                // a finger pointed and a curse let fly; the best houses fire them like a machine gun
                if (md.quality() >= 4) {
                    a.burst = Spell.GANDR;
                    a.burstLeft = md.quality() >= 5 ? 4 : 2;
                }
                bolt(p, SpellBoltEntity.GANDR, 2 + 2.2f * pw, pw, s.color, 2.1f, 0);
                sound(p, GWSounds.CURSE, 0.5f, 1.7f);
            }
            case REINFORCEMENT -> {
                int t = (int) (400 + 200 * pw);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, t, pw > 1.8f ? 2 : 1, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t, 0, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, t, 1, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t, 0, false, true));
                a.reinforceUntil = now + t;
                // the circuits light up under the skin: green lines climbing the body
                Vfx.of(VfxKind.AURA, p.position()).a(0.9f).b(2.2f).color(s.color).life(30).follow(p).send(level);
                Vfx.of(VfxKind.SPIRAL, p.position()).dir(new Vec3(0, 2.4, 0)).a(0.7f).b(3).color(s.color).life(20).variant(Vfx.P_SPARK).send(level);
                sound(p, GWSounds.BUFF, 0.8f, 1.3f);
            }
            case ANALYSIS -> analysis(p, md, pw);
            case HEALING -> {
                float heal = Math.min(20, 5 + 4 * pw);
                p.heal(heal);
                p.removeEffect(MobEffects.POISON);
                p.removeEffect(MobEffects.WITHER);
                ServantEntity own = MasterManager.findServant(p);
                if (own != null && own.distanceToSqr(p) < 12 * 12) {
                    own.heal(own.getMaxHealth() * Math.min(0.3f, 0.08f * pw));
                    Vfx.burst(level, own.position().add(0, 1, 0), Vfx.P_GLOW, 16, 0.08f, 0.2f, s.color, 24);
                }
                Vfx.circle(level, p.position().add(0, 0.05, 0), UP, 1.4f, s.color, 26, Vfx.TEX_CASTER, 2f);
                Vfx.of(VfxKind.SPIRAL, p.position()).dir(new Vec3(0, 2.2, 0)).a(0.8f).b(2).color(s.color).life(22).variant(Vfx.P_GLOW).send(level);
                sound(p, GWSounds.HEAL, 0.9f, 1.2f);
            }
            case SUGGESTION -> {
                // a quiet word in the mind: forget what you were angry at
                int n = 0;
                for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(10), m -> !(m instanceof ServantEntity) && m.isAlive())) {
                    if (m.getTarget() == p || m instanceof Enemy) {
                        m.setTarget(null);
                        m.setLastHurtByMob(null);
                        m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) (80 + 40 * pw), 3));
                        m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, (int) (80 + 40 * pw), 1));
                        Vfx.burst(level, m.position().add(0, m.getBbHeight() + 0.3, 0), Vfx.P_RUNE, 6, 0.05f, 0.14f, s.color, 20);
                        n++;
                    }
                }
                Vfx.circle(level, p.position().add(0, 0.05, 0), UP, 10, s.color, 24, Vfx.TEX_RUNE, 1.2f);
                p.displayClientMessage(Component.translatable("grailwar.spell.suggestion.done", n).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                sound(p, GWSounds.MAGIC, 0.7f, 0.8f);
            }
            case BOUNDED_FIELD -> {
                int t = (int) ((500 + 200 * pw) * (md.origin() == Origin.STILLNESS ? 2 : 1));
                a.fieldCenter = p.position();
                a.fieldRadius = 9 + pw * 2;
                a.fieldUntil = now + t;
                Vfx.of(VfxKind.DOME, a.fieldCenter).a(a.fieldRadius).color(0x60B8C8FF).life(Math.min(t, 600)).send(level);
                Vfx.circle(level, a.fieldCenter.add(0, 0.06, 0), UP, a.fieldRadius, s.color, Math.min(t, 600), Vfx.TEX_RUNE, 0.4f);
                sound(p, GWSounds.BARRIER, 0.9f, 1.1f);
            }
            case JEWEL -> jewel(p, md, pw, alt);
            case FINN_SHOT -> {
                bolt(p, SpellBoltEntity.FINN, 9 + 7 * pw, pw, 0xFF200810, 2.6f, 0);
                Vfx.flare(level, MagusManager.hand(p), 1.2f, 0xFFFF3040, 6);
                Vfx.fovPunch(level, p.position(), 0.08f, 10);
                sound(p, GWSounds.WIND_BURST, 0.9f, 0.7f);
            }
            case DRAIN -> {
                // threads of mana run back from everything in front of the caster
                float dealt = 0;
                Vec3 look = p.getLookAngle();
                for (LivingEntity e : MagusManager.foesNear(p, p.position().add(look.scale(4)), 5)) {
                    Vec3 to = e.getBoundingBox().getCenter().subtract(p.getEyePosition());
                    if (to.normalize().dot(look) < 0.5) continue;
                    float d = 3 + 3 * pw;
                    e.invulnerableTime = 0;
                    if (e.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), d)) dealt += d;
                    Vfx.of(VfxKind.BEAM, e.getBoundingBox().getCenter()).dir(MagusManager.hand(p).subtract(e.getBoundingBox().getCenter()))
                            .a(0.08f).b(1).colors(s.color, 0xFFE0B0FF).life(14).variant(2).send(level);
                    Vfx.burst(level, e.getBoundingBox().getCenter(), Vfx.P_CURSED_MUD, 8, 0.12f, 0.2f, 0xFF3A1A4A, 16);
                }
                float back = dealt * (md.origin() == Origin.ABSORPTION ? 0.75f : 0.5f);
                if (back > 0) {
                    p.heal(back);
                    md.setMana(md.mana() + back * 0.5f);
                }
                Vfx.of(VfxKind.GATHER, MagusManager.hand(p)).a(1.4f).b(2).color(s.color).life(14).variant(Vfx.P_GLOW).send(level);
                sound(p, GWSounds.CURSE, 0.8f, 0.7f);
            }
            case WORM_SWARM -> {
                Vec3 at = aimPoint(p, 18);
                a.zones.add(new MagusManager.Zone(at, 3.5f, now + 120, 1.2f + 1.2f * pw));
                Vfx.of(VfxKind.GROUND_CRACK, at.add(0, 0.05, 0)).a(3.5f).color(0xFF3A1A3A).life(120).send(level);
                Vfx.burst(level, at, Vfx.P_CURSED_MUD, 30, 0.2f, 0.35f, 0xFF3A2A3A, 30);
                sound(p, GWSounds.CURSE, 0.9f, 0.5f);
            }
            case STORCH_RITTER -> {
                // silver wire spun into birds that keep firing until the craft runs out
                a.storchUntil = now + (long) (140 + 40 * pw);
                for (int i = -1; i <= 1; i++) {
                    Vec3 at = storchPost(p, i, 0);
                    Vfx.burst(level, at, Vfx.P_FEATHER, 10, 0.1f, 0.2f, 0xFFE8F0FF, 26);
                }
                sound(p, GWSounds.WINGS, 0.8f, 1.4f);
            }
            case VOLUMEN_HYDRARGYRUM -> {
                // a sphere of quicksilver that shields its master and lashes out on command
                int t = (int) (300 + 100 * pw);
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, t, Math.min(4, (int) (1 + pw)), false, true));
                a.volumenUntil = now + t;
                Vec3 look = p.getLookAngle();
                for (LivingEntity e : MagusManager.foesNear(p, p.position().add(look.scale(3.5)), 4.5)) {
                    e.invulnerableTime = 0;
                    e.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), 5 + 5 * pw);
                    e.knockback(0.8, -look.x, -look.z);
                }
                Vfx.of(VfxKind.DOME, p.position().add(0, 0.1, 0)).a(1.6f).color(0x90C8D0DC).life(40).follow(p).send(level);
                Vfx.slash(level, p.getEyePosition().add(look.scale(2.5)), look, 4f, 140, 0, 0xFFC8D0DC, 0xFFFFFFFF, 10);
                Vfx.burst(level, p.position().add(0, 1, 0), Vfx.P_SHARD, 20, 0.3f, 0.2f, 0xFFC8D0DC, 18);
                sound(p, GWSounds.FLOOD, 0.7f, 1.6f);
            }
            case TIME_ALTER -> {
                // the body's own time pushed to double speed; it will collect the debt afterwards
                int t = (int) (100 + 30 * pw);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t, 3, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, t, 2, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, t, 1, false, true));
                a.alterUntil = now + t;
                a.backlashUntil = now + t + 80;
                Vfx.of(VfxKind.CLOCK_DIAL, p.position().add(0, 0.08, 0)).dir(UP).a(1.8f).b(9).colors(0xFFE8C060, 0xFFFFFFFF)
                        .life(t).follow(p).send(level);
                sound(p, GWSounds.CLOCK_ACCEL, 1f, 1.2f);
            }
            case RUNE_FIRE -> {
                bolt(p, SpellBoltEntity.RUNE, 5 + 5 * pw, pw, s.color, 1.4f, 0).maxAge(30);
                Vfx.circle(level, MagusManager.hand(p), p.getLookAngle(), 0.6f, s.color, 10, Vfx.TEX_RUNE, 4f);
                sound(p, GWSounds.RUNE, 0.9f, 1.1f);
            }
            case MAGIC_BULLET -> {
                a.burst = Spell.MAGIC_BULLET;
                a.burstLeft = 4;
                bolt(p, SpellBoltEntity.BULLET, 2.5f + 2 * pw, pw, s.color, 3.4f, 0);
                sound(p, GWSounds.SHOOT, 0.7f, 1.6f);
            }
            case BLACK_KEYS -> {
                // three blades drawn from between the fingers and thrown as one
                for (int i = -1; i <= 1; i++) bolt(p, SpellBoltEntity.BLACK_KEY, 4 + 3 * pw, pw, s.color, 2.4f, i * 7f);
                sound(p, GWSounds.THROW, 0.8f, 1.3f);
            }
            case BAPTISM_RITE -> {
                // the rite that sends the dead back where they belong; everyone else only feels the weight of it
                float r = 8 + pw;
                for (LivingEntity e : MagusManager.foesNear(p, p.position(), r)) {
                    boolean dead = e.getType().is(EntityTypeTags.UNDEAD);
                    e.invulnerableTime = 0;
                    e.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), dead ? 30 * pw : 3 * pw);
                    if (dead) Vfx.of(VfxKind.PILLAR, e.position()).a(0.6f).b(5).colors(0xFFFFF0B0, 0xFFFFFFFF).life(20).send(level);
                }
                p.heal(4);
                Vfx.of(VfxKind.CELESTIAL_CROSS, p.position().add(0, 0.1, 0)).a(r).colors(0xFFFFF0B0, 0xFFFFFFFF).life(40).send(level);
                Vfx.circle(level, p.position().add(0, 0.05, 0), UP, r, 0xFFFFF0B0, 40, Vfx.TEX_SUMMON, 1f);
                Vfx.flash(level, p.position(), 0.4f, r * 3, 0xFFFFF4D0, 8);
                sound(p, GWSounds.HOLY_CHOIR, 1f, 1.1f);
            }
            case CURSE -> {
                LivingEntity t = target(p, 24);
                if (t == null) {
                    fizzle(p, s);
                    return;
                }
                t.addEffect(new MobEffectInstance(MobEffects.WITHER, (int) (100 + 40 * pw), pw > 1.8f ? 2 : 1));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0));
                t.invulnerableTime = 0;
                t.hurt(GWDamage.source(level, GWDamage.CURSE, p, p), 2 * pw);
                Vfx.circle(level, t.position().add(0, 0.05, 0), UP, 1.4f, 0xFF8A1A2A, 40, Vfx.TEX_BLOOD, 2f);
                Vfx.of(VfxKind.BEAM, MagusManager.hand(p)).dir(t.getBoundingBox().getCenter().subtract(MagusManager.hand(p)))
                        .a(0.05f).b(1).colors(0xFF3A0A2A, 0xFFE02838).life(10).variant(2).send(level);
                Vfx.burst(level, t.getBoundingBox().getCenter(), Vfx.P_BLOOD_ROSE, 10, 0.1f, 0.2f, 0xFF8A1A2A, 24);
                sound(p, GWSounds.CURSE, 1f, 0.6f);
            }
            case BRONZE_LINK -> {
                // bronze arms unfold from the caster's back and come down on the ground ahead
                Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
                for (LivingEntity e : MagusManager.foesNear(p, at, 4.2)) {
                    e.invulnerableTime = 0;
                    e.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), 7 + 5 * pw);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0));
                    e.hurtMarked = true;
                }
                Vfx.of(VfxKind.SPIKE, at).a(2.6f).b(2.4f).c(4).colors(0xFFC08040, 0xFFFFD890).life(24).send(level);
                Vfx.of(VfxKind.SHOCKWAVE, at.add(0, 0.1, 0)).a(5).b(1).color(0xFFC08040).life(14).variant(1).send(level);
                Vfx.of(VfxKind.GROUND_CRACK, at.add(0, 0.05, 0)).a(3.4f).color(0xFF8A5A2A).life(60).send(level);
                Vfx.shake(level, at, 0.4f, 16, 8);
                sound(p, GWSounds.SLAM, 1f, 1.1f);
            }
            case PLOY -> {
                // a flock of fairy-tale blackbirds, each one hunting
                LivingEntity t = target(p, 32);
                for (int i = 0; i < 4; i++) {
                    bolt(p, SpellBoltEntity.BIRD, 3 + 2.5f * pw, pw, 0xFF201F33, 1.3f, (i - 1.5f) * 18).homing(t).maxAge(90);
                }
                Vfx.burst(level, MagusManager.hand(p), Vfx.P_FEATHER, 16, 0.2f, 0.25f, 0xFF201F33, 30);
                sound(p, GWSounds.WINGS, 0.9f, 1.2f);
            }
            case PROJECTION -> projection(p, md, pw, alt);
            case ORIGIN_BULLET -> {
                bolt(p, SpellBoltEntity.ORIGIN, 10 + 6 * pw, pw, s.color, 4f, 0);
                Vfx.flare(level, MagusManager.hand(p), 1.1f, 0xFFFFD0A0, 5);
                sound(p, GWSounds.GUNSHOT, 1.2f, 0.8f);
            }
            case MYSTIC_EYES -> {
                // the lines can only be seen with the glasses off
                com.grailwar.item.MysticEyeKillerItem.takeOff(p);
                int t = (int) (160 + 40 * pw);
                a.eyesUntil = now + t;
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, t + 20, 0, false, false));
                Vfx.of(VfxKind.AURA, p.position()).a(0.7f).b(2).color(0xFF4A8AFF).life(t).follow(p).send(level);
                p.displayClientMessage(Component.translatable("grailwar.spell.mystic_eyes.open").withStyle(ChatFormatting.BLUE), true);
                sound(p, GWSounds.HEARTBEAT, 1f, 0.8f);
            }
            case SHADOW_BIND -> {
                LivingEntity t = target(p, 22);
                if (t == null) {
                    fizzle(p, s);
                    return;
                }
                int hold = t instanceof ServantEntity ? 40 : (int) (60 + 20 * pw);
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, hold, 9));
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, hold, 1));
                t.invulnerableTime = 0;
                t.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), 2 + 2 * pw);
                Vfx.of(VfxKind.SPIKE, t.position()).a(1.2f).b(t.getBbHeight() + 0.5f).c(6).colors(0xFF120818, 0xFF6A2AA8).life(hold).send(level);
                Vfx.circle(level, t.position().add(0, 0.04, 0), UP, 1.8f, 0xFF3A1A5A, hold, Vfx.TEX_BLOOD, -1f);
                sound(p, GWSounds.CHAIN, 0.9f, 0.6f);
            }
            case UNLIMITED_BLADE_WORKS -> {
                a.ubwUntil = now + (long) (300 + 60 * pw);
                Vfx.of(VfxKind.UBW_FIELD, p.position()).a(24).life((int) (a.ubwUntil - now)).range(96).send(level);
                Vfx.of(VfxKind.FIRE_SWEEP, p.position()).a(26).colors(0xFFFF8A2A, 0xFFFFE08A).life(16).range(96).send(level);
                Vfx.flash(level, p.position(), 0.7f, 60, 0xFFFFC080, 12);
                Vfx.impactFrame(level, p.position(), Vfx.INK_GOLD, 5);
                p.sendSystemMessage(Component.translatable("grailwar.spell.unlimited_blade_works.open").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                sound(p, GWSounds.WIND_BURST, 1.4f, 0.6f);
            }
            case FAMILIAR -> familiar(p, md, pw, alt, a, now);
            case GOLEM -> golem(p, md, pw, a, now);
            case ELEMENTAL -> elemental(p, md, pw, a);
            case BAJIQUAN -> bajiquan(p, md, pw, a, now);
            case FRAGARACH -> {
                // the Answerer is taken from its case and set to hover at the shoulder; it waits for the other side's trump card
                a.answererUntil = now + (long) (240 + 40 * pw);
                a.answererPower = pw;
                Vec3 sh = shoulder(p);
                Vfx.circle(level, p.position().add(0, 0.05, 0), UP, 1.6f, s.color, 30, Vfx.TEX_RUNE, 2f);
                Vfx.flare(level, sh, 0.7f, s.color, 14);
                Vfx.burst(level, sh, Vfx.P_RUNE, 8, 0.06f, 0.14f, s.color, 18);
                p.displayClientMessage(Component.translatable("grailwar.spell.fragarach.ready").withStyle(ChatFormatting.GOLD), true);
                sound(p, GWSounds.CHIME_ECHO, 0.8f, 1.3f);
            }
            case PLUNDER -> {
                LivingEntity t = nearestFoe(p, 20);
                if (t == null) {
                    fizzle(p, s);
                    return;
                }
                // the hair reaches for whatever the eyes have caught, and starts taking its heat
                a.plundered = t.getUUID();
                a.plunderUntil = now + (long) (40 + 10 * pw);
                a.plunderPower = pw;
                hair(p, t, 10);
                Vfx.flash(level, t.position(), 0.3f, 24, s.color, 6);
                Vfx.impactFrame(level, t.getBoundingBox().getCenter(), Vfx.INK_CRIMSON, 2);
                p.displayClientMessage(Component.translatable("grailwar.spell.plunder.caught", t.getDisplayName()).withStyle(ChatFormatting.RED), true);
                sound(p, GWSounds.HEARTBEAT, 1f, 1.3f);
                sound(p, GWSounds.WHOOSH, 0.8f, 0.7f);
            }
            case ETHER_LITE -> etherLite(p, pw, alt, a, now);
            case GOKUSHI -> {
                LivingEntity t = nearestFoe(p, 18);
                if (t == null) {
                    fizzle(p, s);
                    return;
                }
                // the knife goes first; while the eye follows it, the body is already gone from where it stood
                Vec3 hand = MagusManager.hand(p);
                SpellBoltEntity knife = new SpellBoltEntity(level, p, SpellBoltEntity.BLACK_KEY, 4 + 2 * pw, pw, 0xFFD8DCE8);
                knife.homing(t).maxAge(30);
                knife.setPos(hand);
                knife.shoot(t.getBoundingBox().getCenter().subtract(hand).normalize(), 2.2f);
                level.addFreshEntity(knife);
                a.gokushiFoe = t.getUUID();
                a.gokushiAt = now + 7;
                a.gokushiPower = pw;
                p.setDeltaMovement(p.getDeltaMovement().multiply(0.2, 0, 0.2).add(0, 0.95, 0));
                p.hurtMarked = true;
                Vfx.burst(level, p.position().add(0, 0.3, 0), Vfx.P_SMOKE, 10, 0.2f, 0.5f, 0xFF606878, 14);
                sound(p, GWSounds.THROW, 0.9f, 1.4f);
                sound(p, GWSounds.WHOOSH, 0.8f, 1.6f);
            }
            case HACHITENSHO -> {
                a.hachiLeft = 8;
                a.hachiNext = now + 1;
                a.hachiPower = pw;
                // one gliding step in, low to the ground
                LivingEntity t = nearestFoe(p, 7);
                Vec3 flat = (t != null ? t.position().subtract(p.position()) : p.getLookAngle()).multiply(1, 0, 1);
                flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
                double reach = t != null ? Math.max(0, Math.min(1.6, (p.distanceTo(t) - 2.6) * 0.45)) : 0.8;
                p.setDeltaMovement(flat.x * reach, 0.05, flat.z * reach);
                p.hurtMarked = true;
                sound(p, GWSounds.SHING, 0.8f, 1.5f);
            }
            case DIVIDED_THOUGHT -> {
                a.splitUntil = now + (long) (200 + 30 * pw);
                int life = (int) (a.splitUntil - now);
                Vfx.of(VfxKind.AURA, p.position()).a(0.6f).b(2).color(s.color).life(life).follow(p).send(level);
                Vfx.circle(level, p.getEyePosition().add(0, 0.55, 0), UP, 0.7f, s.color, 40, Vfx.TEX_CASTER, 4f);
                Vfx.circle(level, p.getEyePosition().add(0, 0.75, 0), UP, 0.45f, 0xFFE8FFFA, 40, Vfx.TEX_RUNE, -6f);
                p.displayClientMessage(Component.translatable("grailwar.spell.divided_thought.open").withStyle(ChatFormatting.AQUA), true);
                sound(p, GWSounds.CLOCK_ACCEL, 0.7f, 1.6f);
            }
            case STASIS -> {
                // the caster's own stillness pressed onto a place: what is inside stops
                Vec3 c = alt ? p.position() : aimPoint(p, 18);
                a.stillCenter = c;
                a.stillRadius = 3.5f + 0.6f * pw;
                a.stillUntil = now + (long) (60 + 25 * pw);
                a.stilled.clear();
                int life = (int) (a.stillUntil - now);
                Vfx.of(VfxKind.DOME, c).a(a.stillRadius).color(0x508AD0D8).life(life).send(level);
                Vfx.circle(level, c.add(0, 0.05, 0), UP, a.stillRadius, s.color, life, Vfx.TEX_RUNE, 0f);
                Vfx.circle(level, c.add(0, 0.07, 0), UP, a.stillRadius * 0.55f, 0xFFE8FCFF, life, Vfx.TEX_CASTER, 0f);
                Vfx.shockwave(level, c, a.stillRadius, 0xC08AD0D8, 12, false);
                sound(p, GWSounds.BARRIER, 1f, 0.6f);
                sound(p, GWSounds.GLASS_BELL, 0.8f, 0.5f);
            }
            case BLOOD_OFFERING -> {
                if (p.getHealth() <= 5 && !p.isCreative()) {
                    p.displayClientMessage(Component.translatable("grailwar.spell.blood_offering.faint").withStyle(ChatFormatting.GRAY), true);
                    md.setSpellCooldown(s, 20);
                    return;
                }
                // a cut across the palm, and the blood given to the craft
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().magic(), 4);
                int gain = Math.round(30 + 10 * pw);
                md.setMana(md.mana() + gain);
                a.offeringUntil = now + 300;
                Vec3 h = MagusManager.hand(p);
                Vfx.burst(level, h, Vfx.P_BLOOD_ROSE, 16, 0.1f, 0.22f, s.color, 26);
                Vfx.circle(level, p.position().add(0, 0.05, 0), UP, 1.8f, s.color, 40, Vfx.TEX_BLOOD, 1.5f);
                Vfx.of(VfxKind.SPIKE, p.position()).a(1.0f).b(0.6f).c(5).colors(0xFF3A0610, s.color).life(20).send(level);
                p.displayClientMessage(Component.translatable("grailwar.spell.blood_offering.done", gain).withStyle(ChatFormatting.DARK_RED), true);
                sound(p, GWSounds.HEARTBEAT, 1f, 0.7f);
                sound(p, GWSounds.CURSE, 0.6f, 1.3f);
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- the crafts with more to them
    /**
     * A familiar sent out over the land: every Servant it finds that is not the caster's own is marked and reported
     * with its class, bearing and distance. Crouching leaves the familiar behind to keep watch over the spot instead.
     */
    private static void familiar(ServerPlayer p, MasterData md, float pw, boolean alt, MagusManager.Active a, long now) {
        Level level = p.level();
        Vfx.burst(level, MagusManager.hand(p), Vfx.P_FEATHER, 14, 0.18f, 0.25f, Spell.FAMILIAR.color, 30);
        Vfx.of(VfxKind.SPIRAL, MagusManager.hand(p)).dir(new Vec3(0, 6, 0)).a(0.5f).b(3).color(Spell.FAMILIAR.color).life(24)
                .variant(Vfx.P_FEATHER).send(level);
        sound(p, GWSounds.WINGS, 0.9f, 1.5f);
        if (alt) {
            a.watchPost = p.position();
            a.watchUntil = now + (long) (2400 + 1200 * pw);
            a.watchSeen.clear();
            Vfx.circle(level, p.position().add(0, 0.05, 0), UP, 1.2f, Spell.FAMILIAR.color, 40, Vfx.TEX_RUNE, 1f);
            p.displayClientMessage(Component.translatable("grailwar.spell.familiar.posted").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        double range = 64 + 24 * pw;
        List<ServantEntity> found = level.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(range),
                e -> e.isAlive() && !p.getUUID().equals(e.getOwnerUUID()));
        found.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        if (found.isEmpty()) {
            p.displayClientMessage(Component.translatable("grailwar.spell.familiar.none").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        int glow = (int) (200 + 60 * pw);
        Component list = Component.empty();
        for (int i = 0; i < found.size(); i++) {
            ServantEntity e = found.get(i);
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, glow, 0, false, false));
            if (i >= 5) continue;
            if (i > 0) list = list.copy().append(Component.literal(" / "));
            list = list.copy().append(sighting(p.position(), e));
        }
        p.sendSystemMessage(Component.translatable("grailwar.spell.familiar.found", found.size(), list).withStyle(ChatFormatting.AQUA));
    }

    private static final Element[] FIVE = {Element.FIRE, Element.WATER, Element.EARTH, Element.WIND, Element.ETHER};

    /**
     * Magecraft of the caster's own element. Fire is thrown and bursts; water is a jet that cuts and shoves; earth
     * erupts in spikes under the target; wind throws everything ahead back; ether is a seeking shot of pure mana. The
     * Average One has all five and turns to the next with every cast.
     */
    private static void elemental(ServerPlayer p, MasterData md, float pw, MagusManager.Active a) {
        Element own = md.element();
        Element el = own;
        if (own == Element.AVERAGE_ONE) {
            el = FIVE[Math.floorMod(a.fiveIdx++, FIVE.length)];
            int c = el.color & 0xFFFFFF;
            p.displayClientMessage(Component.translatable("grailwar.spell.elemental.turn", el.displayName()).withStyle(st -> st.withColor(c)), true);
        }
        Level level = p.level();
        Vec3 look = p.getLookAngle();
        Vec3 hand = MagusManager.hand(p);
        switch (el) {
            case FIRE -> {
                bolt(p, SpellBoltEntity.RUNE, 6 + 4 * pw, pw, 0xFFFF6A28, 1.7f, 0).maxAge(30);
                Vfx.burst(level, hand, Vfx.P_FLAME, 12, 0.12f, 0.2f, 0xFFFF7A30, 12);
                sound(p, GWSounds.EXPLOSION, 0.4f, 1.7f);
            }
            case WATER -> {
                double reach = 12 + 2 * pw;
                Vec3 from = p.getEyePosition();
                Vec3 end = from.add(look.scale(reach));
                var hit = level.clip(new net.minecraft.world.level.ClipContext(from, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, p));
                if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) end = hit.getLocation();
                Vec3 mid = from.add(end).scale(0.5);
                double half = from.distanceTo(end) / 2 + 1;
                for (LivingEntity e : MagusManager.foesNear(p, mid, half)) {
                    if (distanceToSegment(e.getBoundingBox().getCenter(), from, end) > 1.3 + e.getBbWidth() / 2) continue;
                    e.invulnerableTime = 0;
                    e.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), 5 + 4.5f * pw);
                    e.clearFire();
                    e.knockback(1.2, -look.x, -look.z);
                    e.hurtMarked = true;
                }
                Vfx.of(VfxKind.TORRENT, hand).dir(end.subtract(hand)).a(0.45f).colors(0xFF4AA8FF, 0xFFE0F4FF).life(12).send(level);
                Vfx.burst(level, end, Vfx.P_GLOW, 14, 0.25f, 0.2f, 0xFF8AD0FF, 14);
                sound(p, GWSounds.FLOOD, 0.7f, 1.5f);
            }
            case EARTH -> {
                Vec3 at = aimPoint(p, 20);
                for (LivingEntity e : MagusManager.foesNear(p, at, 2.8)) {
                    e.invulnerableTime = 0;
                    e.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), 6 + 4 * pw);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.7, 0));
                    e.hurtMarked = true;
                }
                Vfx.of(VfxKind.SPIKE, at).a(1.6f).b(2.2f).c(3).colors(0xFF8A7A5A, 0x00000000).life(30).send(level);
                Vfx.of(VfxKind.GROUND_CRACK, at.add(0, 0.05, 0)).a(2.6f).color(0xFF6A5A3A).life(50).send(level);
                Vfx.shake(level, at, 0.25f, 14, 8);
                sound(p, GWSounds.EARTH, 0.9f, 1.1f);
            }
            case WIND -> {
                Vec3 flat = look.multiply(1, 0, 1).normalize();
                for (LivingEntity e : MagusManager.foesNear(p, p.position().add(flat.scale(3)), 4.5)) {
                    Vec3 to = e.position().subtract(p.position()).multiply(1, 0, 1);
                    if (to.lengthSqr() > 0.01 && to.normalize().dot(flat) < 0.3) continue;
                    e.invulnerableTime = 0;
                    e.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), 2 + 2 * pw);
                    e.setDeltaMovement(e.getDeltaMovement().add(flat.scale(1.6 + 0.4 * pw)).add(0, 0.35, 0));
                    e.hurtMarked = true;
                }
                Vfx.of(VfxKind.MACH_RINGS, hand).dir(look).a(1.2f).b(3).colors(0xFFD8F4E8, 0xFFFFFFFF).life(12).send(level);
                Vfx.burst(level, hand.add(look.scale(2)), Vfx.P_WIND, 18, 0.4f, 0.25f, 0xFFD8F4E8, 14);
                sound(p, GWSounds.WIND_BURST, 0.8f, 1.3f);
            }
            default -> {
                LivingEntity t = target(p, 32);
                bolt(p, SpellBoltEntity.BULLET, 5 + 3.5f * pw, pw, 0xFFB89CFF, 2.2f, 0).homing(t).maxAge(60);
                Vfx.of(VfxKind.GATHER, hand).a(0.8f).b(2).color(0xFFB89CFF).life(8).variant(Vfx.P_GLOW).send(level);
                sound(p, GWSounds.MAGIC_BOLT, 0.7f, 1.3f);
            }
        }
    }

    private static double distanceToSegment(Vec3 pt, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = ab.lengthSqr() < 1.0e-6 ? 0 : Math.max(0, Math.min(1, pt.subtract(a).dot(ab) / ab.lengthSqr()));
        return pt.distanceTo(a.add(ab.scale(t)));
    }

    /** "Lancer, northeast, 42 m": what a familiar says about a Servant it has seen from where it stands. */
    private static Component sighting(Vec3 from, ServantEntity e) {
        Vec3 d = e.position().subtract(from);
        // Minecraft's north is -z; eight points of the compass, clockwise from north
        double deg = Math.toDegrees(Math.atan2(d.x, -d.z));
        int point = (int) Math.round(((deg % 360) + 360) % 360 / 45.0) % 8;
        String[] names = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};
        Component cls = e.servantType().servantClass.displayName();
        Component who = e.isRogue() ? Component.translatable("grailwar.spell.familiar.stray", cls) : cls;
        return Component.translatable("grailwar.spell.familiar.sighting", who,
                Component.translatable("grailwar.compass." + names[point]), Math.round(Math.sqrt(d.x * d.x + d.z * d.z)));
    }

    /**
     * The Yggdmillennia's alchemy: earth and stone kneaded into a golem that guards the caster until its form gives
     * out. A new golem takes the place of the old.
     */
    private static void golem(ServerPlayer p, MasterData md, float pw, MagusManager.Active a, long now) {
        if (!(p.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        dismissGolem(level, a);
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 at = p.position().add(look.scale(2.5));
        var golem = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(level);
        if (golem == null) return;
        golem.setPlayerCreated(true);
        golem.moveTo(at.x, p.getY(), at.z, p.getYRot(), 0);
        golem.setCustomName(Component.translatable("grailwar.spell.golem.name", p.getName()));
        var health = golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(60 + 30 * pw);
        golem.setHealth(golem.getMaxHealth());
        level.addFreshEntity(golem);
        a.golem = golem.getUUID();
        a.golemUntil = now + (long) (1200 + 400 * pw);
        // the alchemical circle, and the earth heaving up into a body
        Vfx.circle(level, at.add(0, 0.05, 0), UP, 2.2f, Spell.GOLEM.color, 40, Vfx.TEX_CASTER, 1.2f);
        Vfx.of(VfxKind.GROUND_CRACK, at.add(0, 0.05, 0)).a(2.6f).color(0xFF6A5A3A).life(60).send(level);
        Vfx.of(VfxKind.PILLAR, at).a(1f).b(3.2f).colors(Spell.GOLEM.color, 0xFFE8D8B0).life(20).send(level);
        Vfx.burst(level, at.add(0, 1, 0), Vfx.P_SHARD, 26, 0.25f, 0.35f, 0xFF7A6A4A, 30);
        Vfx.shake(level, at, 0.3f, 12, 10);
        sound(p, GWSounds.SLAM, 0.9f, 0.7f);
        p.displayClientMessage(Component.translatable("grailwar.spell.golem.risen").withStyle(ChatFormatting.GOLD), true);
    }

    /** The golem crumbles back into the earth it was made from. */
    private static void dismissGolem(net.minecraft.server.level.ServerLevel level, MagusManager.Active a) {
        if (a.golem == null) return;
        if (level.getEntity(a.golem) instanceof LivingEntity g && g.isAlive()) {
            Vfx.burst(level, g.position().add(0, 1.2, 0), Vfx.P_SHARD, 30, 0.3f, 0.3f, 0xFF7A6A4A, 30);
            Vfx.of(VfxKind.SHOCKWAVE, g.position().add(0, 0.1, 0)).a(2.5f).b(1).color(0xFF7A6A4A).life(12).variant(1).send(level);
            g.discard();
        }
        a.golem = null;
    }
    private static void analysis(ServerPlayer p, MasterData md, float pw) {
        Level level = p.level();
        int lit = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(24 + 8 * pw), e -> e != p && e.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, (int) (160 + 60 * pw), 0, false, false));
            lit++;
        }
        LivingEntity t = target(p, 48);
        Vec3 at = t != null ? t.position() : p.position();
        Vfx.of(VfxKind.BLUEPRINT_GRID, at).dir(p.getLookAngle()).a(t != null ? 3 : 8).colors(0xFF5FE8FF, 0xFFE8FFFF).life(30).send(level);
        if (t instanceof ServantEntity s) {
            var type = s.servantType();
            String[] r = type.ranks;
            p.sendSystemMessage(Component.translatable("grailwar.spell.analysis.servant", type.servantClass.displayName(),
                    md.quality() >= 4 || md.spellCasts(Spell.ANALYSIS) >= 20 ? type.trueName() : Component.literal("???"),
                    r[0], r[1], r[2], r[3], r[4], r[5], Math.round(s.getHealth()), Math.round(s.getMaxHealth()))
                    .withStyle(ChatFormatting.AQUA));
        } else if (t != null) {
            p.sendSystemMessage(Component.translatable("grailwar.spell.analysis.thing", t.getDisplayName(),
                    Math.round(t.getHealth()), Math.round(t.getMaxHealth()), Math.round(t.getArmorValue())).withStyle(ChatFormatting.AQUA));
        }
        p.displayClientMessage(Component.translatable("grailwar.spell.analysis.done", lit).withStyle(ChatFormatting.AQUA), true);
        sound(p, GWSounds.CHIME_ECHO, 0.7f, 1.4f);
    }

    private static void jewel(ServerPlayer p, MasterData md, float pw, boolean alt) {
        // the best stone in the pack is spent first; with none, mana pressed into a pebble does a little
        int gem = SpellBoltEntity.GEM_PEBBLE;
        int color = 0xFFE8E0D0;
        Object[][] stones = {
                {Items.DIAMOND, SpellBoltEntity.GEM_DIAMOND, 0xFFB8F8FF},
                {Items.EMERALD, SpellBoltEntity.GEM_EMERALD, 0xFF40E080},
                {Items.AMETHYST_SHARD, SpellBoltEntity.GEM_AMETHYST, 0xFFB070FF},
                {Items.LAPIS_LAZULI, SpellBoltEntity.GEM_LAPIS, 0xFF3A60E0},
                {Items.REDSTONE, SpellBoltEntity.GEM_RUBY, 0xFFFF3A4A},
        };
        for (Object[] st : stones) {
            if (alt && st[0] == Items.DIAMOND) continue; // sneaking saves the diamonds
            ItemStack found = find(p, (net.minecraft.world.item.Item) st[0]);
            if (found != null) {
                if (!p.isCreative()) found.shrink(1);
                gem = (int) st[1];
                color = (int) st[2];
                break;
            }
        }
        float dmg = switch (gem) {
            case SpellBoltEntity.GEM_DIAMOND -> 14 + 12 * pw;
            case SpellBoltEntity.GEM_PEBBLE -> 3 + 2 * pw;
            default -> 6 + 6 * pw;
        };
        bolt(p, SpellBoltEntity.JEWEL, dmg, pw, color, 1.25f, 0).variant(gem).maxAge(60);
        Vfx.burst(p.level(), MagusManager.hand(p), Vfx.P_STAR_FRAGMENT, 8, 0.08f, 0.15f, color, 16);
        sound(p, GWSounds.THROW, 0.8f, 1.4f);
        if (gem == SpellBoltEntity.GEM_PEBBLE) {
            p.displayClientMessage(Component.translatable("grailwar.spell.jewel.no_gem").withStyle(ChatFormatting.GRAY), true);
        }
    }

    private static void projection(ServerPlayer p, MasterData md, float pw, boolean alt) {
        Level level = p.level();
        ItemStack held = p.getMainHandItem();
        boolean holding = held.is(GWItems.PROJECTED_BLADE.get());
        if (alt || holding) {
            // Broken Phantasm: the blade is hurled and broken on purpose
            if (holding && !p.isCreative()) held.shrink(1);
            bolt(p, SpellBoltEntity.BROKEN_PHANTASM, 12 + 9 * pw, pw, 0xFF6AB0FF, 2.2f, 0).maxAge(50);
            sound(p, GWSounds.THROW, 1f, 0.9f);
            return;
        }
        // trace the blade's make, its history, its use, and lay it into the hand
        ItemStack blade = new ItemStack(GWItems.PROJECTED_BLADE.get());
        com.grailwar.item.ProjectedBladeItem.stamp(blade, level.getGameTime() + 1200 + (long) (400 * pw));
        if (!p.getInventory().add(blade)) p.drop(blade, false);
        Vec3 hand = MagusManager.hand(p);
        Vfx.of(VfxKind.BLUEPRINT_GRID, p.position()).dir(p.getLookAngle()).a(2.2f).colors(0xFF5FE8FF, 0xFFE8FFFF).life(20).send(level);
        Vfx.burst(level, hand, Vfx.P_SPARK, 18, 0.15f, 0.12f, 0xFF6AB0FF, 14);
        Vfx.flare(level, hand, 0.9f, 0xFFE8FFFF, 6);
        sound(p, GWSounds.SHING, 1f, 1.3f);
    }

    // ---------------------------------------------------------------- bursts and lasting crafts
    static void burstShot(ServerPlayer p, MasterData md, Spell s, int left) {
        float pw = MagusManager.power(md, s);
        if (s == Spell.GANDR) {
            bolt(p, SpellBoltEntity.GANDR, 2 + 2.2f * pw, pw, s.color, 2.1f, (p.getRandom().nextFloat() - 0.5f) * 6);
            sound(p, GWSounds.CURSE, 0.4f, 1.8f);
        } else if (s == Spell.MAGIC_BULLET) {
            bolt(p, SpellBoltEntity.BULLET, 2.5f + 2 * pw, pw, s.color, 3.4f, (p.getRandom().nextFloat() - 0.5f) * 4);
            sound(p, GWSounds.SHOOT, 0.6f, 1.6f + left * 0.05f);
        }
    }

    static void tickActive(ServerPlayer p, MasterData md, MagusManager.Active a, long now) {
        Level level = p.level();
        if (now < a.answererUntil && p.tickCount % 3 == 0) {
            Vfx.burst(level, shoulder(p), Vfx.P_GLOW, 1, 0.01f, 0.18f, Spell.FRAGARACH.color, 6);
        }
        if (a.plundered != null) tickPlunder(p, md, a, now);
        if (a.gokushiFoe != null && now >= a.gokushiAt) gokushi(p, a);
        if (a.hachiLeft > 0 && now >= a.hachiNext) hachitensho(p, a, now);
        if (a.lineAnchor != null) tickLine(p, a, now);
        if (now < a.reinforceUntil && p.tickCount % 10 == 0) {
            Vfx.burst(level, p.position().add(0, 1, 0), Vfx.P_SPARK, 2, 0.05f, 0.1f, Spell.REINFORCEMENT.color, 10);
        }
        if (a.backlashUntil > 0 && now >= a.alterUntil) {
            // the body pays back the time it borrowed
            if (now == a.alterUntil || now == a.alterUntil + 1) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
                p.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), 2);
                p.displayClientMessage(Component.translatable("grailwar.spell.time_alter.backlash").withStyle(ChatFormatting.GOLD), true);
                a.backlashUntil = 0;
            }
        }
        if (now < a.eyesUntil && p.tickCount % 6 == 0) {
            Vfx.burst(level, p.getEyePosition(), Vfx.P_GLOW, 1, 0.02f, 0.08f, 0xFF4A8AFF, 8);
        }
        if (now < a.storchUntil && p.tickCount % 8 == 0) {
            LivingEntity t = nearestFoe(p, 24);
            for (int i = -1; i <= 1; i++) {
                Vec3 at = storchPost(p, i, p.tickCount);
                Vfx.burst(level, at, Vfx.P_FEATHER, 2, 0.04f, 0.16f, 0xFFE8F0FF, 14);
                if (t != null && (p.tickCount / 8 + i) % 2 == 0) {
                    float pw = MagusManager.power(md, Spell.STORCH_RITTER);
                    SpellBoltEntity b = new SpellBoltEntity(level, p, SpellBoltEntity.NEEDLE, 2 + 1.6f * pw, pw, 0xFFE8F0FF);
                    b.setPos(at);
                    b.shoot(t.getBoundingBox().getCenter().subtract(at), 2.6f);
                    b.homing(t);
                    level.addFreshEntity(b);
                    Vfx.of(VfxKind.BEAM, at).dir(t.getBoundingBox().getCenter().subtract(at)).a(0.02f).b(1).colors(0xFFE8F0FF, 0xFFFFFFFF).life(4).variant(3).send(level);
                }
            }
            if (t != null) sound(p, GWSounds.SHOOT, 0.4f, 2f);
        }
        if (a.fieldCenter != null) {
            if (now >= a.fieldUntil) {
                a.fieldCenter = null;
            } else if (p.tickCount % 10 == 0) {
                // inside the field nothing hides and everything hostile drags its feet
                for (LivingEntity e : MagusManager.foesNear(p, a.fieldCenter, a.fieldRadius)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0, false, false));
                }
                if (p.position().distanceToSqr(a.fieldCenter) < a.fieldRadius * a.fieldRadius) {
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 0, false, false));
                }
            }
        }
        if (a.stillCenter != null) tickStillness(p, a, now);
        if (!a.zones.isEmpty()) {
            a.zones.removeIf(z -> now >= z.until());
            if (p.tickCount % 10 == 0) {
                for (MagusManager.Zone z : a.zones) {
                    for (LivingEntity e : MagusManager.foesNear(p, z.center(), z.radius())) {
                        e.invulnerableTime = 0;
                        e.hurt(GWDamage.source(level, GWDamage.CURSE, p, p), z.damage());
                        e.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0));
                    }
                    Vfx.burst(level, z.center().add(0, 0.3, 0), Vfx.P_CURSED_MUD, 6, 0.12f, 0.25f, 0xFF3A2A3A, 20);
                }
            }
        }
        if (a.watchPost != null) {
            if (now >= a.watchUntil) {
                a.watchPost = null;
                p.displayClientMessage(Component.translatable("grailwar.spell.familiar.returned").withStyle(ChatFormatting.GRAY), true);
            } else if (p.tickCount % 20 == 0) {
                // the familiar left on watch reports anything that comes near, once in a while for each
                Vec3 post = a.watchPost;
                for (ServantEntity e : level.getEntitiesOfClass(ServantEntity.class, new net.minecraft.world.phys.AABB(post, post).inflate(24),
                        e -> e.isAlive() && !p.getUUID().equals(e.getOwnerUUID()))) {
                    Long last = a.watchSeen.get(e.getUUID());
                    if (last != null && now - last < 600) continue;
                    a.watchSeen.put(e.getUUID(), now);
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
                    p.sendSystemMessage(Component.translatable("grailwar.spell.familiar.alert", sighting(post, e)).withStyle(ChatFormatting.YELLOW));
                    p.level().playSound(null, p.blockPosition(), GWSounds.WINGS.get(), SoundSource.PLAYERS, 0.6f, 1.8f);
                }
            }
        }
        if (a.golem != null && p.tickCount % 10 == 0 && level instanceof net.minecraft.server.level.ServerLevel sl) {
            if (!(sl.getEntity(a.golem) instanceof net.minecraft.world.entity.animal.IronGolem g) || !g.isAlive()) {
                a.golem = null;
            } else if (now >= a.golemUntil) {
                dismissGolem(sl, a);
                p.displayClientMessage(Component.translatable("grailwar.spell.golem.crumbled").withStyle(ChatFormatting.GRAY), true);
            } else {
                // it fights what threatens its maker, and otherwise keeps close
                LivingEntity foe = nearestFoe(p, 20);
                if (foe != null && (g.getTarget() == null || !g.getTarget().isAlive())) g.setTarget(foe);
                if (g.getTarget() == null && g.distanceToSqr(p) > 10 * 10) g.getNavigation().moveTo(p, 1.0);
                if (g.distanceToSqr(p) > 48 * 48) g.teleportTo(p.getX(), p.getY(), p.getZ());
            }
        }
        if (now < a.ubwUntil) {
            // the hill of swords: blades come down on everything hostile in sight
            if (p.tickCount % 20 == 0 && !p.isCreative() && !md.consumeMana(2)) a.ubwUntil = now;
            if (p.tickCount % 5 == 0) {
                List<LivingEntity> foes = MagusManager.foesNear(p, p.position(), 30);
                float pw = MagusManager.power(md, Spell.UNLIMITED_BLADE_WORKS);
                int shots = foes.isEmpty() ? 1 : Math.min(3, foes.size());
                for (int i = 0; i < shots; i++) {
                    Vec3 aim = foes.isEmpty() ? p.position().add((p.getRandom().nextDouble() - 0.5) * 30, 0, (p.getRandom().nextDouble() - 0.5) * 30)
                            : foes.get(p.getRandom().nextInt(foes.size())).position();
                    Vec3 from = aim.add((p.getRandom().nextDouble() - 0.5) * 6, 14 + p.getRandom().nextDouble() * 6, (p.getRandom().nextDouble() - 0.5) * 6);
                    SpellBoltEntity b = new SpellBoltEntity(level, p, SpellBoltEntity.SWORD, 5 + 3 * pw, pw, 0xFFD8DDE8);
                    b.setPos(from);
                    b.shoot(aim.subtract(from), 1.6f);
                    b.maxAge(60);
                    level.addFreshEntity(b);
                }
            }
            if (now + 1 >= a.ubwUntil) {
                p.displayClientMessage(Component.translatable("grailwar.spell.unlimited_blade_works.close").withStyle(ChatFormatting.GRAY), true);
            }
        }
    }

    // ---------------------------------------------------------------- helpers
    private static SpellBoltEntity bolt(ServerPlayer p, int kind, float dmg, float pw, int color, float speed, float yawOffset) {
        Level level = p.level();
        SpellBoltEntity b = new SpellBoltEntity(level, p, kind, dmg, pw, color);
        Vec3 dir = p.getLookAngle();
        if (yawOffset != 0) dir = dir.yRot((float) Math.toRadians(yawOffset));
        b.setPos(MagusManager.hand(p));
        b.shoot(dir, speed);
        level.addFreshEntity(b);
        return b;
    }

    private static Vec3 storchPost(ServerPlayer p, int i, int t) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        look = look.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : look.normalize();
        Vec3 right = look.cross(UP).normalize();
        double bob = Math.sin((t + i * 7) * 0.25) * 0.15;
        return p.position().add(right.scale(i * 1.1)).add(look.scale(-0.6 + Math.abs(i) * 0.3)).add(0, 2.4 - Math.abs(i) * 0.3 + bob, 0);
    }

    private static LivingEntity target(ServerPlayer p, double range) {
        LivingEntity t = MasterManager.lookTarget(p, range);
        return t != null && MagusManager.hostile(p, t, false) ? t : null;
    }

    private static LivingEntity nearestFoe(ServerPlayer p, double range) {
        LivingEntity aimed = target(p, range);
        if (aimed != null) return aimed;
        LivingEntity best = null;
        double bd = range * range;
        for (LivingEntity e : MagusManager.foesNear(p, p.position(), range)) {
            double d = e.distanceToSqr(p);
            if (d < bd && p.hasLineOfSight(e)) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    /** Whether a craft can be worked a second time by divided thought: not the ones that summon, mark or hold a place. */
    static boolean echoes(Spell s) {
        return switch (s) {
            case UNLIMITED_BLADE_WORKS, DIVIDED_THOUGHT, BLOOD_OFFERING, FAMILIAR, GOLEM, FRAGARACH, STASIS, BOUNDED_FIELD,
                 MYSTIC_EYES, TIME_ALTER -> false;
            default -> true;
        };
    }

    private static Vec3 flatLook(ServerPlayer p) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        return look.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : look.normalize();
    }

    /** Where the Answerer hangs: a hand's breadth over the right shoulder. */
    private static Vec3 shoulder(ServerPlayer p) {
        Vec3 right = flatLook(p).cross(UP).normalize();
        return p.position().add(0, p.getBbHeight() + 0.3, 0).add(right.scale(0.55));
    }

    /**
     * Fragarach answers. It moves only once the other side has begun its blow, and arrives before it: the attacker is
     * run through and the blow that called it never lands. A Noble Phantasm cut off this way is simply never finished.
     */
    static boolean answer(ServerPlayer p, MagusManager.Active a, net.minecraft.world.damagesource.DamageSource src, float amount, boolean phantasm) {
        Level level = p.level();
        if (level.getGameTime() >= a.answererUntil) return false;
        if (!(src.getEntity() instanceof LivingEntity attacker) || attacker == p || !attacker.isAlive()) return false;
        if (!phantasm && amount < 6) return false;
        if (!MagusManager.hostile(p, attacker, false)) return false;
        a.answererUntil = 0;
        if (attacker instanceof ServantEntity s && s.performingNoblePhantasm()) s.endAction();
        Vec3 from = shoulder(p);
        Vec3 to = attacker.position().add(0, attacker.getBbHeight() * 0.6, 0);
        float dmg = (phantasm ? 45 : 24) + 8 * a.answererPower;
        attacker.invulnerableTime = 0;
        attacker.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), dmg);
        int gold = Spell.FRAGARACH.color;
        Vfx.of(VfxKind.BEAM, from).dir(to.subtract(from)).a(0.35f).b(1).colors(gold, 0xFFFFFFFF).life(8).send(level);
        Vfx.lensStreak(level, to, 6f, gold, 0xFFFFFFFF, 10);
        Vfx.impactFrame(level, to, Vfx.INK_GOLD, 3);
        Vfx.timeDilation(level, p.position(), 0.6f, 14, 0.35f, 0.4f, 0.3f);
        Vfx.flash(level, to, 0.6f, 40, 0xFFFFF4D0, 8);
        Vfx.burst(level, to, Vfx.P_SPARK, 18, 0.3f, 0.12f, gold, 14);
        p.displayClientMessage(Component.translatable("grailwar.spell.fragarach.answer").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        level.playSound(null, p.blockPosition(), GWSounds.GUNSHOT.get(), SoundSource.PLAYERS, 1.2f, 1.6f);
        level.playSound(null, attacker.blockPosition(), GWSounds.GLASS_BELL.get(), SoundSource.PLAYERS, 1f, 0.6f);
        return true;
    }

    /** A sheaf of red hair drawn from the caster's head to what it holds. */
    private static void hair(ServerPlayer p, LivingEntity t, int life) {
        Vec3 from = p.position().add(0, p.getBbHeight() * 0.88, 0).subtract(flatLook(p).scale(0.2));
        Vec3 to = t.position().add(0, t.getBbHeight() * 0.55, 0);
        Vfx.of(VfxKind.THREAD, from).dir(to.subtract(from)).a(0.05f).b(6).colors(Spell.PLUNDER.color, 0xFFFF6A50).life(life).variant(1).send(p.level());
    }

    private static void tickPlunder(ServerPlayer p, MasterData md, MagusManager.Active a, long now) {
        var e = ((net.minecraft.server.level.ServerLevel) p.level()).getEntity(a.plundered);
        if (now >= a.plunderUntil || !(e instanceof LivingEntity t) || !t.isAlive() || t.distanceToSqr(p) > 32 * 32) {
            a.plundered = null;
            return;
        }
        if (p.tickCount % 4 != 0) return;
        Level level = p.level();
        float pw = a.plunderPower;
        boolean servant = t instanceof ServantEntity;
        // the heat goes out of the body: it slows, frosts over and is hurt, and the warmth runs back up the hair
        t.invulnerableTime = 0;
        t.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), (servant ? 1.6f : 1.2f) + 0.5f * pw);
        t.setTicksFrozen(Math.min(t.getTicksRequiredToFreeze() + 60, t.getTicksFrozen() + 34));
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, servant ? 1 : 3));
        t.clearFire();
        md.setMana(Math.min(md.maxMana(), md.mana() + 1.5f));
        hair(p, t, 7);
        Vec3 c = t.position().add(0, t.getBbHeight() * 0.5, 0);
        Vfx.burst(level, c, Vfx.P_GLOW, 4, 0.06f, 0.1f, 0xFFD8F4FF, 12);
        Vfx.burst(level, p.position().add(0, p.getBbHeight() * 0.9, 0), Vfx.P_EMBER, 3, 0.05f, 0.08f, Spell.PLUNDER.color, 12);
    }

    /**
     * A thread of etherite from the fingertips. With a foe in reach it catches the nerves, cuts and holds; with nobody
     * in reach, or crouching, it is cast at a wall or a branch and draws its caster to it.
     */
    private static void etherLite(ServerPlayer p, float pw, boolean alt, MagusManager.Active a, long now) {
        Level level = p.level();
        Vec3 from = MagusManager.hand(p);
        int color = Spell.ETHER_LITE.color;
        LivingEntity t = alt ? null : nearestFoe(p, 16);
        if (t != null) {
            Vec3 to = t.position().add(0, t.getBbHeight() * 0.6, 0);
            Vfx.of(VfxKind.THREAD, from).dir(to.subtract(from)).a(0.02f).b(1).colors(color, 0xFFFFFFFF).life(12).send(level);
            boolean servant = t instanceof ServantEntity;
            int hold = servant ? 16 : (int) (30 + 10 * pw);
            t.invulnerableTime = 0;
            t.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), 3 + 2 * pw);
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, hold, servant ? 2 : 5));
            t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, hold, 1));
            if (!servant && t instanceof Mob m) m.getNavigation().stop();
            Vfx.burst(level, to, Vfx.P_SPARK, 8, 0.12f, 0.07f, color, 8);
            Vfx.slash(level, to, p.getLookAngle(), 0.9f, 120, p.getRandom().nextFloat() * 360, color, 0xFFFFFFFF, 6);
            sound(p, GWSounds.SHING, 0.6f, 1.9f);
            return;
        }
        var hit = p.pick(28, 1f, false);
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            fizzle(p, Spell.ETHER_LITE);
            return;
        }
        a.lineAnchor = hit.getLocation();
        a.lineUntil = now + 30;
        Vfx.of(VfxKind.THREAD, from).dir(a.lineAnchor.subtract(from)).a(0.02f).b(1).colors(color, 0xFFFFFFFF).life(6).send(level);
        Vfx.burst(level, a.lineAnchor, Vfx.P_SPARK, 6, 0.08f, 0.06f, color, 8);
        sound(p, GWSounds.WHOOSH, 0.7f, 1.7f);
    }

    private static void tickLine(ServerPlayer p, MagusManager.Active a, long now) {
        Vec3 to = a.lineAnchor.subtract(p.position().add(0, 1, 0));
        double d = to.length();
        if (now >= a.lineUntil || d < 1.6) {
            a.lineAnchor = null;
            p.resetFallDistance();
            return;
        }
        // reeled in along the thread, faster the further there is to go
        p.setDeltaMovement(to.scale(1 / d).scale(Math.min(1.4, 0.45 + d * 0.12)).add(0, 0.06, 0));
        p.hurtMarked = true;
        p.resetFallDistance();
        Vec3 h = MagusManager.hand(p);
        Vfx.of(VfxKind.THREAD, h).dir(a.lineAnchor.subtract(h)).a(0.02f).b(0).colors(Spell.ETHER_LITE.color, 0xFFFFFFFF).life(2).send(p.level());
        if (p.tickCount % 3 == 0) Vfx.speedlines(p.level(), p.position(), 0.4f, 0xFFE8FFFF, 4);
    }

    /**
     * The Executors' fist, as the priest of Fuyuki fights: a stamping step that closes the gap, then elbow, shoulder
     * and palm. Each cast within a second and a half of the last carries the chain on to its next blow; after the
     * palm the craft needs a rest.
     */
    private static void bajiquan(ServerPlayer p, MasterData md, float pw, MagusManager.Active a, long now) {
        Level level = p.level();
        int blow = now - a.bajiAt <= 30 ? (a.bajiBlow + 1) % 3 : 0;
        a.bajiBlow = blow;
        a.bajiAt = now;
        LivingEntity t = nearestFoe(p, 8);
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        Vec3 flat = look.lengthSqr() > 1.0E-4 ? look.normalize() : new Vec3(0, 0, 1);
        if (t != null) {
            Vec3 to = t.position().subtract(p.position()).multiply(1, 0, 1);
            if (to.lengthSqr() > 1.0E-4) flat = to.normalize();
            // the stamping step: one stride that crosses the distance
            double gap = to.length() - (t.getBbWidth() * 0.5 + 0.9);
            if (gap > 0.3) {
                Vec3 step = flat.scale(gap);
                if (level.noCollision(p, p.getBoundingBox().move(step))) {
                    Vec3 from = p.position();
                    p.teleportTo(from.x + step.x, from.y, from.z + step.z);
                    Vfx.of(VfxKind.BEAM, from.add(0, 0.9, 0)).dir(step).a(0.25f).b(1).colors(0x60E8D8B8, 0x00FFFFFF).life(6).variant(3).send(level);
                }
            }
        }
        // 震脚: the stamp that roots the blow
        Vec3 feet = p.position();
        Vfx.of(VfxKind.GROUND_CRACK, feet.add(0, 0.05, 0)).a(1.2f + blow * 0.6f).color(0xFF8A7A6A).life(40).send(level);
        Vfx.shockwave(level, feet, 1.8f + blow * 0.8f, 0xA0E8E0D0, 10, true);
        sound(p, GWSounds.SLAM, 0.9f, 1.25f - blow * 0.1f);
        if (t == null) {
            md.setSpellCooldown(Spell.BAJIQUAN, blow == 2 ? 50 : 6);
            return;
        }
        float dmg = blow == 2 ? 7 + 4 * pw : 4 + 2.5f * pw;
        double push = blow == 0 ? 0.5 : blow == 1 ? 1.1 : 2.0;
        t.invulnerableTime = 0;
        if (t.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), dmg)) {
            t.knockback(push, -flat.x, -flat.z);
            if (blow == 2) t.setDeltaMovement(t.getDeltaMovement().add(0, 0.25, 0));
            t.hurtMarked = true;
        }
        Vec3 c = t.getBoundingBox().getCenter();
        Vfx.burst(level, c, Vfx.P_SPARK, 8 + blow * 6, 0.35f + blow * 0.1f, 0.12f, 0xFFFFF0D0, 10);
        Vfx.of(VfxKind.SHOCKWAVE, c).dir(flat).a(1.5f + blow).b(1).color(0xFFF0E0C0).life(10).send(level);
        if (blow == 2) {
            // the palm: the whole body behind one hand
            Vfx.of(VfxKind.MACH_RINGS, c).dir(flat.scale(3)).a(1.6f).b(3).colors(0xFFE8D8B8, 0xFFFFFFFF).life(12).send(level);
            Vfx.impactFrame(level, c, Vfx.INK_MONO, 3);
            Vfx.shake(level, c, 0.45f, 18, 8);
            sound(p, GWSounds.BIG_IMPACT, 0.9f, 1.3f);
        } else {
            sound(p, GWSounds.IMPACT, 0.8f, 1.1f + blow * 0.15f);
        }
        md.setSpellCooldown(Spell.BAJIQUAN, blow == 2 ? 50 : 6);
    }

    /**
     * The field of stillness: foes inside barely move, and enemy shots that fly in stop where they are. When it lifts,
     * what it stopped has lost its motion and falls apart. A thrown spear made to hit cannot be stopped.
     */
    private static void tickStillness(ServerPlayer p, MagusManager.Active a, long now) {
        Level level = p.level();
        Vec3 c = a.stillCenter;
        double r = a.stillRadius;
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(c, c).inflate(r + 2);
        if (now >= a.stillUntil) {
            for (var shot : level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, box, e -> a.stilled.contains(e.getUUID()))) {
                Vfx.burst(level, shot.position(), Vfx.P_GLOW, 5, 0.04f, 0.18f, Spell.STASIS.color, 12);
                shot.discard();
            }
            a.stilled.clear();
            a.stillCenter = null;
            Vfx.shockwave(level, c, (float) r, 0x808AD0D8, 10, false);
            return;
        }
        for (var shot : level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, box, e -> !e.isRemoved())) {
            if (shot instanceof com.grailwar.entity.proj.ThrownSpearEntity) continue;
            if (shot.position().distanceToSqr(c) > r * r) continue;
            var shooter = shot.getOwner();
            if (shooter == p || !com.grailwar.combat.ProjectileClash.opposed(p, shooter)) continue;
            shot.setDeltaMovement(Vec3.ZERO);
            shot.setNoGravity(true);
            shot.hurtMarked = true;
            if (a.stilled.add(shot.getUUID())) {
                Vfx.burst(level, shot.position(), Vfx.P_RING, 1, 0f, 0.6f, Spell.STASIS.color, 14);
                level.playSound(null, shot.getX(), shot.getY(), shot.getZ(), GWSounds.GLASS_BELL.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.4f, 1.6f);
            }
        }
        for (LivingEntity e : MagusManager.foesNear(p, c, r)) {
            boolean servant = e instanceof ServantEntity;
            // a Servant's resistance keeps it moving, slowly; anything less is held where it stands
            e.setDeltaMovement(servant ? e.getDeltaMovement().multiply(0.4, 1, 0.4) : new Vec3(0, Math.min(0, e.getDeltaMovement().y), 0));
            e.hurtMarked = true;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, servant ? 3 : 9, false, false));
            if (!servant) e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 10, 3, false, false));
            if (e instanceof Mob m && !servant) m.getNavigation().stop();
        }
        if (p.tickCount % 6 == 0) {
            double ang = p.getRandom().nextDouble() * Math.PI * 2, d = Math.sqrt(p.getRandom().nextDouble()) * r;
            Vfx.burst(level, c.add(Math.cos(ang) * d, 0.3 + p.getRandom().nextDouble() * 1.5, Math.sin(ang) * d), Vfx.P_GLOW, 1, 0f, 0.14f,
                    0xFFE8FCFF, 30);
        }
    }

    private static Vec3 aimPoint(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(range));
        var hit = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        LivingEntity t = target(p, range);
        if (t != null) return t.position();
        return hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS ? hit.getLocation() : end;
    }

    private static ItemStack find(ServerPlayer p, net.minecraft.world.item.Item item) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(item)) return st;
        }
        return null;
    }

    /** Whether the Nanaya knife is in hand: the clan's arts were made for it. */
    private static float nanayaEdge(ServerPlayer p, float bonus) {
        return com.grailwar.item.MysticWeaponItem.holding(p, com.grailwar.item.MysticWeaponItem.Kind.NANAYA_KNIFE) ? bonus : 1f;
    }

    /**
     * 極死: the drop from above and behind. The body comes down on the foe's head from the blind side it was looking
     * away from, and the blade goes in where a life is held.
     */
    private static void gokushi(ServerPlayer p, MagusManager.Active a) {
        java.util.UUID id = a.gokushiFoe;
        a.gokushiFoe = null;
        net.minecraft.server.level.ServerLevel level = p.serverLevel();
        if (!(level.getEntity(id) instanceof LivingEntity t) || !t.isAlive() || t.distanceToSqr(p) > 24 * 24) return;
        Vec3 facing = t.getLookAngle().multiply(1, 0, 1);
        if (facing.lengthSqr() < 1e-4) facing = t.position().subtract(p.position()).multiply(1, 0, 1);
        facing = facing.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : facing.normalize();
        Vec3 spot = t.position().subtract(facing.scale(0.9)).add(0, t.getBbHeight() + 0.4, 0);
        if (!level.noCollision(p, p.getBoundingBox().move(spot.subtract(p.position())))) spot = t.position().add(0, t.getBbHeight() + 0.4, 0);
        Vec3 from = p.position();
        p.teleportTo(spot.x, spot.y, spot.z);
        p.setDeltaMovement(0, -0.7, 0);
        p.hurtMarked = true;
        p.resetFallDistance();
        float pw = a.gokushiPower;
        float dmg = (14 + 6 * pw) * nanayaEdge(p, 1.5f);
        Vec3 head = t.getEyePosition();
        t.invulnerableTime = 0;
        if (t.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), dmg)) {
            t.setDeltaMovement(t.getDeltaMovement().multiply(0.2, 0, 0.2).add(0, -0.8, 0));
            t.hurtMarked = true;
        }
        Vec3 side = new Vec3(-facing.z, 0, facing.x);
        Vfx.of(VfxKind.BEAM, from.add(0, 1, 0)).dir(spot.subtract(from)).a(0.12f).b(1).colors(0x80B8C0D8, 0xC0FFFFFF).life(6).variant(3).send(level);
        Vfx.slash(level, head, side, 2.2f, 170, -90, 0xFFE8ECF8, 0xFFFFFFFF, 9);
        Vfx.impactFrame(level, head, Vfx.INK_CRIMSON, 4);
        Vfx.timeDilation(level, head, 0.7f, 10, 0.3f, 0.4f, 0.4f);
        Vfx.screenSlash(level, head, 2, 80, 0xFFB01020, 8);
        Vfx.burst(level, head, Vfx.P_SPARK, 14, 0.4f, 0.14f, 0xFFE02838, 12);
        sound(p, GWSounds.SWING_HEAVY, 1f, 1.3f);
        sound(p, GWSounds.CRITICAL_HIT, 1f, 0.9f);
    }

    /** 閃鞘・八点衝: one of the eight cuts, each from a new angle, at whatever stands within arm's reach in front. */
    private static void hachitensho(ServerPlayer p, MagusManager.Active a, long now) {
        int i = 8 - a.hachiLeft;
        a.hachiLeft--;
        a.hachiNext = now + 1;
        net.minecraft.server.level.ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 c = p.getEyePosition().add(look.scale(1.8)).add(0, -0.35, 0);
        float dmg = (1.4f + 0.7f * a.hachiPower) * nanayaEdge(p, 1.4f);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(2.2), e -> MagusManager.hostile(p, e, false))) {
            e.invulnerableTime = 0;
            e.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), dmg);
        }
        Vec3 side = new Vec3(-look.z, 0, look.x);
        side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(look).normalize();
        double th = Math.toRadians(i * 67.5);
        Vec3 normal = up.scale(Math.cos(th)).add(side.scale(Math.sin(th)));
        Vfx.slash(level, c, normal, 1.6f, 120, i * 45, 0xFFE8ECF8, 0xFFFFFFFF, 5);
        sound(p, GWSounds.SWING, 0.7f, 1.2f + i * 0.06f);
        if (a.hachiLeft == 0) {
            Vfx.impactFrame(level, c, Vfx.INK_MONO, 2);
            Vfx.burst(level, c, Vfx.P_SPARK, 12, 0.35f, 0.12f, 0xFFE8ECF8, 10);
            sound(p, GWSounds.SHEATH, 0.8f, 1.3f);
        }
    }

    private static void fizzle(ServerPlayer p, Spell s) {
        p.displayClientMessage(Component.translatable("grailwar.magus.no_target", s.displayName()).withStyle(ChatFormatting.GRAY), true);
        MasterManager.data(p).setSpellCooldown(s, 10);
        MasterManager.data(p).setMana(MasterManager.data(p).mana() + s.mana);
    }

    private static void sound(ServerPlayer p, net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> s,
                              float vol, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s.get(), SoundSource.PLAYERS, vol, pitch);
    }

    private Spells() {}
}
