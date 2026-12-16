package com.grailwar.magus;

import com.grailwar.entity.master.MasterEntity;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.master.MasterData;
import com.grailwar.master.MasterManager;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The player as a magus: born into a house that fixes their circuits, element and origin, and able to work the crafts
 * that come with it. Casting spends the same mana a contracted Servant lives on.
 */
public final class MagusManager {
    /** What each player has going right now: a chant in progress, crafts still holding, a Reality Marble. */
    static final class Active {
        @Nullable Spell chanting;
        int chantLeft;
        boolean alt;
        @Nullable Spell burst;
        int burstLeft;
        long reinforceUntil, eyesUntil, alterUntil, backlashUntil, volumenUntil, storchUntil, ubwUntil, fieldUntil;
        @Nullable Vec3 fieldCenter;
        float fieldRadius;
        final List<Zone> zones = new ArrayList<>();
        /** A familiar left to watch a place, and when it last reported each thing it saw. */
        @Nullable Vec3 watchPost;
        long watchUntil;
        final Map<UUID, Long> watchSeen = new HashMap<>();
        /** The golem raised by the crest, while it holds together. */
        @Nullable UUID golem;
        long golemUntil;
        /** For the Average One: which of the five elements the next elemental craft takes. */
        int fiveIdx;
        /** A field of stillness: where, how wide, until when, and the shots it has stopped in the air. */
        @Nullable Vec3 stillCenter;
        float stillRadius;
        long stillUntil;
        final java.util.Set<UUID> stilled = new java.util.HashSet<>();
        /** Blood offered and not yet spent: the next craft before this time strikes harder. */
        long offeringUntil;
        /** The Bajiquan chain: when the last blow landed, and which of the three it was. */
        long bajiAt = -100;
        int bajiBlow = 2;
        /** The Answerer hovering at the shoulder: until when it waits, and how hard it will strike. */
        long answererUntil;
        float answererPower;
        /** Plunder: whom the red hair holds, until when, and how hard it pulls. */
        @Nullable UUID plundered;
        long plunderUntil;
        float plunderPower;
        /** The thread of ether lite hooked on a wall, drawing its caster in. */
        @Nullable Vec3 lineAnchor;
        long lineUntil;
        /** Divided thought: until when every craft is worked twice, and the second working still to come. */
        long splitUntil;
        @Nullable Spell echo;
        long echoAt;
        boolean echoAlt;
        /** The Nanaya art: whom the body drops on once the thrown knife has drawn the eye, and when. */
        @Nullable UUID gokushiFoe;
        long gokushiAt;
        float gokushiPower;
        /** The eight cuts still to come, and the next tick one falls. */
        int hachiLeft;
        long hachiNext;
        float hachiPower;
    }

    /** A patch of ground a craft keeps working on: a worm swarm. */
    record Zone(Vec3 center, float radius, long until, float damage) {}

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();

    static Active active(ServerPlayer p) {
        return ACTIVE.computeIfAbsent(p.getUUID(), u -> new Active());
    }

    public static void forget(Player p) {
        ACTIVE.remove(p.getUUID());
    }

    // ================================================================== birth
    /** Rolls the player's birth: their house, circuits, element and origin. {@code forced} picks the house. */
    public static void birth(ServerPlayer p, @Nullable Bloodline forced, boolean announce) {
        MasterData md = MasterManager.data(p);
        var r = p.getRandom();
        Bloodline line = forced != null ? forced : Bloodline.roll(r);
        int circuits = line.circuitsMin + r.nextInt(line.circuitsMax - line.circuitsMin + 1);
        Element element = line.elements.get(r.nextInt(line.elements.size()));
        Origin origin = line.rollOrigin(r, element);
        int quality = line.quality;
        // Average One and Imaginary Numbers turn up only in the best circuits of a house
        if (element == Element.AVERAGE_ONE || element == Element.IMAGINARY) quality = Math.max(quality, 5);
        md.setBirth(line, circuits, quality, element, origin);
        md.setMana(md.maxMana());
        List<Spell> known = known(md);
        // the house's own craft is in hand first, if it has one
        if (!known.isEmpty()) md.setSelectedSpell(known.stream().filter(s -> s.kind != Spell.Kind.COMMON).findFirst()
                .orElse(known.get(0)).ordinal());
        if (announce) announce(p, md);
    }

    /** Tells the player who they were born as. */
    public static void announce(ServerPlayer p, MasterData md) {
        Bloodline line = md.bloodline();
        int c = line.color & 0xFFFFFF;
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 20));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("grailwar.magus.born.title", line.displayName())
                .withStyle(s -> s.withColor(c))));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("grailwar.magus.born.subtitle", md.circuits(),
                Bloodline.rank(md.quality()), md.element().displayName()).withStyle(ChatFormatting.GRAY)));
        p.sendSystemMessage(Component.translatable("grailwar.magus.born.chat", line.displayName(), line.description())
                .withStyle(s -> s.withColor(c)));
        p.sendSystemMessage(Component.translatable("grailwar.magus.born.profile", md.circuits(), Bloodline.rank(md.quality()),
                md.element().displayName(), md.origin().displayName(), (int) md.maxMana()).withStyle(ChatFormatting.GRAY));
        List<Spell> known = known(md);
        Component list = Component.empty();
        for (int i = 0; i < known.size(); i++) {
            if (i > 0) list = list.copy().append(Component.literal("、"));
            Spell s = known.get(i);
            list = list.copy().append(s.displayName().copy().withStyle(s.kind == Spell.Kind.COMMON ? ChatFormatting.WHITE : ChatFormatting.GOLD));
        }
        p.sendSystemMessage(Component.translatable("grailwar.magus.born.spells", list).withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(Component.translatable("grailwar.magus.born.hint").withStyle(ChatFormatting.DARK_AQUA));
        // the Magic Crest lights along the arm as the circuits open for the first time
        Vfx.circle(p.level(), p.position().add(0, 0.05, 0), new Vec3(0, 1, 0), 1.8f, line.color, 50, Vfx.TEX_CASTER, 1.5f);
        Vfx.of(VfxKind.PILLAR, p.position()).a(0.6f).b(4).colors(line.color, 0xFFFFFFFF).life(30).send(p.level());
        Vfx.burst(p.level(), p.position().add(0, 1, 0), Vfx.P_RUNE, 24, 0.12f, 0.2f, md.element().color, 30);
        p.level().playSound(null, p.blockPosition(), GWSounds.CHANT.get(), SoundSource.PLAYERS, 0.8f, 1.1f);
    }

    // ================================================================== what the player knows
    /** Every craft open to this magus, in wheel order: common crafts, then the crest, then origin and marble. */
    public static List<Spell> known(MasterData md) {
        List<Spell> out = new ArrayList<>();
        if (!md.born()) return out;
        for (Spell s : Spell.values()) if (s.kind == Spell.Kind.COMMON) out.add(s);
        for (Spell s : md.bloodline().crest) if (!out.contains(s)) out.add(s);
        Origin o = md.origin();
        if (o == Origin.SWORD || md.element() == Element.SWORD) add(out, Spell.PROJECTION);
        if (o == Origin.SEVER_BIND) add(out, Spell.ORIGIN_BULLET);
        if (o == Origin.NOTHINGNESS) add(out, Spell.MYSTIC_EYES);
        if (o == Origin.ABSORPTION) add(out, Spell.DRAIN);
        if (md.element() == Element.IMAGINARY) add(out, Spell.SHADOW_BIND);
        if (o == Origin.STILLNESS) add(out, Spell.STASIS);
        // the five great elements: a magus works best in their own, and the Average One in all of them
        switch (md.element()) {
            case FIRE, WATER, EARTH, WIND, ETHER, AVERAGE_ONE -> add(out, Spell.ELEMENTAL);
            default -> {
            }
        }
        if (marbleOpen(md)) add(out, Spell.UNLIMITED_BLADE_WORKS);
        return out;
    }

    private static void add(List<Spell> out, Spell s) {
        if (!out.contains(s)) out.add(s);
    }

    /** Projections practised until the inner world shows through: only an origin of Sword ever gets there. */
    public static final int MARBLE_PRACTICE = 30;

    public static boolean marbleOpen(MasterData md) {
        return md.born() && md.origin() == Origin.SWORD && md.spellCasts(Spell.PROJECTION) >= MARBLE_PRACTICE;
    }

    public static boolean knows(MasterData md, Spell s) {
        return known(md).contains(s);
    }

    /** How hard this magus's crafts hit: better and more numerous circuits, and practice. */
    public static float power(MasterData md, Spell s) {
        float base = 1 + (md.quality() - 1) * 0.16f + md.circuits() / 120f;
        float practice = Math.min(0.4f, md.spellCasts(s) / 250f);
        float affinity = switch (md.element()) {
            case AVERAGE_ONE -> 0.1f;
            case FIRE -> s == Spell.RUNE_FIRE || s == Spell.JEWEL ? 0.15f : 0;
            case WATER -> s == Spell.VOLUMEN_HYDRARGYRUM || s == Spell.DRAIN || s == Spell.HEALING ? 0.15f : 0;
            case WIND -> s == Spell.GANDR || s == Spell.FINN_SHOT ? 0.15f : 0;
            case EARTH -> s == Spell.BRONZE_LINK || s == Spell.BOUNDED_FIELD ? 0.15f : 0;
            case IMAGINARY, VOID -> s == Spell.SHADOW_BIND || s == Spell.CURSE ? 0.2f : 0;
            case SWORD -> s == Spell.PROJECTION || s == Spell.UNLIMITED_BLADE_WORKS ? 0.25f : 0;
            default -> 0;
        };
        return base + practice + affinity;
    }

    @Nullable
    public static Spell selected(MasterData md) {
        Spell s = Spell.byOrdinal(md.selectedSpell());
        List<Spell> known = known(md);
        if (s != null && known.contains(s)) return s;
        return known.isEmpty() ? null : known.get(0);
    }

    public static void select(ServerPlayer p, int ordinal) {
        MasterData md = MasterManager.data(p);
        Spell s = Spell.byOrdinal(ordinal);
        if (s != null && knows(md, s)) md.setSelectedSpell(ordinal);
    }

    // ================================================================== casting
    /** Works {@code spell} (or the selected craft when null). {@code alt}: cast while sneaking (the craft's other form). */
    public static boolean cast(ServerPlayer p, @Nullable Spell spell, boolean alt) {
        MasterData md = MasterManager.data(p);
        if (!md.born()) birth(p, null, true);
        Spell s = spell != null ? spell : selected(md);
        if (s == null || p.isSpectator() || !p.isAlive()) return false;
        if (!knows(md, s)) {
            p.displayClientMessage(Component.translatable("grailwar.magus.unknown", s.displayName()).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (p.getVehicle() instanceof ServantEntity) {
            p.displayClientMessage(Component.translatable("grailwar.magus.possessing").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        Active a = active(p);
        if (a.chanting != null) return false;
        int cd = md.spellCooldown(s);
        if (cd > 0) {
            p.displayClientMessage(Component.translatable("grailwar.magus.cooldown", s.displayName(), Mth.ceil(cd / 20f))
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (s == Spell.UNLIMITED_BLADE_WORKS && p.level().getGameTime() < a.ubwUntil) return false;
        // a ritual dagger in hand: the craft is drawn through it and wastes less
        boolean azoth = com.grailwar.item.MysticWeaponItem.holding(p, com.grailwar.item.MysticWeaponItem.Kind.AZOTH_SWORD);
        int cost = azoth ? Math.round(s.mana * 0.75f) : s.mana;
        if (!p.isCreative() && !md.consumeMana(cost)) {
            p.displayClientMessage(Component.translatable("grailwar.magus.no_mana", s.displayName(), cost).withStyle(ChatFormatting.RED), true);
            p.level().playSound(null, p.blockPosition(), GWSounds.DENY.get(), SoundSource.PLAYERS, 0.5f, 1.2f);
            return false;
        }
        md.setSpellCooldown(s, azoth ? Math.round(s.cooldown * 0.85f) : s.cooldown);
        md.addSpellCast(s);
        p.swing(InteractionHand.MAIN_HAND, true);
        if (s.chant > 0) {
            a.chanting = s;
            a.chantLeft = s.chant;
            a.alt = alt;
            p.displayClientMessage(Component.translatable("grailwar.spell." + s.id + ".chant").withStyle(s2 -> s2.withColor(s.color & 0xFFFFFF).withItalic(true)), true);
            Vfx.circle(p.level(), hand(p), p.getLookAngle(), 0.7f, s.color, s.chant + 4, Vfx.TEX_CASTER, 3f);
            p.level().playSound(null, p.blockPosition(), GWSounds.CHANT.get(), SoundSource.PLAYERS, 0.7f, 1.2f);
            com.grailwar.vfx.CastPose.play(p.level(), p, com.grailwar.vfx.CastPose.CHANT, s.chant + 3);
        } else {
            pose(p, s, alt);
            Spells.perform(p, md, s, alt, a);
            echo(p, a, s, alt);
        }
        if (s == Spell.PROJECTION && md.spellCasts(s) == MARBLE_PRACTICE && md.origin() == Origin.SWORD) {
            p.sendSystemMessage(Component.translatable("grailwar.magus.marble_opened").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        return true;
    }

    // ================================================================== tick
    public static void tick(ServerPlayer p) {
        MasterData md = MasterManager.data(p);
        if (!md.born()) {
            // the circuits open a moment after the player first opens their eyes in this world
            if (p.tickCount > 60) birth(p, null, true);
            return;
        }
        md.tickSpellCooldowns();
        // behind the sealing lenses the eyes rest, and recover twice as fast
        if (com.grailwar.item.MysticEyeKillerItem.worn(p) && md.spellCooldown(Spell.MYSTIC_EYES) > 0 && !eyesOpen(p)) {
            md.setSpellCooldown(Spell.MYSTIC_EYES, md.spellCooldown(Spell.MYSTIC_EYES) - 1);
        }
        Active a = ACTIVE.get(p.getUUID());
        if (a == null) return;
        long now = p.level().getGameTime();
        if (a.chanting != null) {
            Spell s = a.chanting;
            if (--a.chantLeft <= 0) {
                a.chanting = null;
                pose(p, s, a.alt);
                Spells.perform(p, md, s, a.alt, a);
                echo(p, a, s, a.alt);
            } else if (a.chantLeft % 4 == 0) {
                Vfx.burst(p.level(), hand(p), Vfx.P_RUNE, 3, 0.05f, 0.12f, s.color, 12);
            }
        }
        if (a.burst != null && a.burstLeft > 0 && p.tickCount % 2 == 0) {
            a.burstLeft--;
            Spells.burstShot(p, md, a.burst, a.burstLeft);
            if (a.burstLeft <= 0) a.burst = null;
        }
        if (a.echo != null && now >= a.echoAt) {
            // the second line of thought finishes the same craft a moment behind the first
            Spell s = a.echo;
            a.echo = null;
            Vfx.circle(p.level(), hand(p), p.getLookAngle(), 0.55f, Spell.DIVIDED_THOUGHT.color, 8, Vfx.TEX_CASTER, 4f);
            Spells.perform(p, md, s, a.echoAlt, a);
        }
        Spells.tickActive(p, md, a, now);
    }

    /** How the body moves as a craft leaves it: a finger for a curse, an arm flung for a thrown jewel, fists at the chest. */
    static int poseOf(Spell s, boolean alt) {
        return switch (s) {
            case JEWEL, RUNE_FIRE, BLACK_KEYS, PLOY, GOKUSHI -> com.grailwar.vfx.CastPose.THROW;
            case REINFORCEMENT, HEALING, BLOOD_OFFERING, DIVIDED_THOUGHT, TIME_ALTER, PROJECTION, BAPTISM_RITE,
                 FRAGARACH, GOLEM -> alt && s == Spell.PROJECTION ? com.grailwar.vfx.CastPose.THROW : com.grailwar.vfx.CastPose.RAISE;
            case BAJIQUAN -> com.grailwar.vfx.CastPose.STRIKE;
            case HACHITENSHO -> com.grailwar.vfx.CastPose.SLASH;
            case MYSTIC_EYES -> com.grailwar.vfx.CastPose.EYES;
            case WORM_SWARM, VOLUMEN_HYDRARGYRUM, FAMILIAR, STASIS, ELEMENTAL, PLUNDER, BOUNDED_FIELD, UNLIMITED_BLADE_WORKS,
                 STORCH_RITTER -> com.grailwar.vfx.CastPose.SPREAD;
            default -> com.grailwar.vfx.CastPose.POINT;
        };
    }

    private static void pose(ServerPlayer p, Spell s, boolean alt) {
        int pose = poseOf(s, alt);
        com.grailwar.vfx.CastPose.play(p.level(), p, pose, com.grailwar.vfx.CastPose.length(pose));
    }

    /** With the thought divided, a craft just worked is queued to be worked once more. */
    private static void echo(ServerPlayer p, Active a, Spell s, boolean alt) {
        long now = p.level().getGameTime();
        if (now >= a.splitUntil || !Spells.echoes(s)) return;
        a.echo = s;
        a.echoAlt = alt;
        a.echoAt = now + 8;
    }

    /**
     * A blow about to land on {@code p}: if the Answerer is waiting at the shoulder and the blow is worth answering,
     * it strikes the attacker first and the blow is called off.
     */
    public static boolean answer(ServerPlayer p, net.minecraft.world.damagesource.DamageSource src, float amount, boolean phantasm) {
        Active a = ACTIVE.get(p.getUUID());
        return a != null && Spells.answer(p, a, src, amount, phantasm);
    }

    // ================================================================== who is fair game
    /**
     * Whether a craft thrown by {@code caster} may hurt {@code e}. Aimed crafts hit whatever is not on the caster's
     * side; area crafts only touch monsters, hostile Servants and Masters, and anything already fighting the caster.
     */
    public static boolean hostile(@Nullable LivingEntity caster, Entity e, boolean area) {
        if (!(e instanceof LivingEntity le) || !le.isAlive() || e == caster || e.isSpectator() || e instanceof ArmorStand) return false;
        if (caster == null) return true;
        // a rival Master's craft is meant for the other side of the war, the player included
        if (caster instanceof com.grailwar.entity.master.RivalMasterEntity rm) return rm.isFoe(e);
        if (e instanceof ServantEntity s && caster.getUUID().equals(s.getOwnerUUID())) return false;
        if (e instanceof OwnableEntity o && caster.getUUID().equals(o.getOwnerUUID())) return false;
        if (e instanceof Player other) return caster instanceof Player cp && cp.canHarmPlayer(other) && !area;
        if (!area) return true;
        if (e instanceof Enemy || e instanceof MasterEntity) return true;
        if (e instanceof ServantEntity s) return s.isRogue() || s.getTarget() == caster || s.isContracted();
        return e instanceof Mob m && m.getTarget() == caster;
    }

    public static List<LivingEntity> foesNear(@Nullable LivingEntity caster, Vec3 c, double r) {
        if (caster == null) return List.of();
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : caster.level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r + 1), e -> hostile(caster, e, true))) {
            if (e.getBoundingBox().getCenter().distanceToSqr(c) <= (r + e.getBbWidth() * 0.5) * (r + e.getBbWidth() * 0.5)) out.add(e);
        }
        return out;
    }

    /** Returns a random hostile entity near the given position, or null if none found. */
    @Nullable
    public static LivingEntity randomFoeNear(@Nullable LivingEntity caster, Vec3 c, double r) {
        List<LivingEntity> foes = foesNear(caster, c, r);
        if (foes.isEmpty()) return null;
        return foes.get(caster != null ? caster.getRandom().nextInt(foes.size()) : new java.util.Random().nextInt(foes.size()));
    }

    /** Roughly where the casting hand is. */
    public static Vec3 hand(Player p) {
        Vec3 look = p.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
        return p.getEyePosition().add(look.scale(0.7)).add(right.scale(0.32)).add(0, -0.28, 0);
    }

    /** The Mystic Eyes are open: the next blows trace lines of death. */
    public static boolean eyesOpen(Player p) {
        Active a = ACTIVE.get(p.getUUID());
        return a != null && p.level().getGameTime() < a.eyesUntil;
    }

    /** Blood has been offered and the next craft will carry it. */
    public static boolean offeringReady(Player p) {
        Active a = ACTIVE.get(p.getUUID());
        return a != null && p.level().getGameTime() < a.offeringUntil;
    }

    /** A field of stillness is standing. */
    public static boolean stillnessHeld(Player p) {
        Active a = ACTIVE.get(p.getUUID());
        return a != null && a.stillCenter != null;
    }

    /** Time Alter is running: the body moves at double speed. */
    public static boolean accelerated(Player p) {
        Active a = ACTIVE.get(p.getUUID());
        return a != null && p.level().getGameTime() < a.alterUntil;
    }

    private MagusManager() {}
}
