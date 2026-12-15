package com.grailwar.client.sound;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.grailwar.client.sound.Inst.*;

/**
 * Every Grail War sound effect, written for note blocks and other vanilla sounds. Ticks are game ticks (20 a second).
 * Tonal parts stay in the middle of each instrument's range so that a servant's pitch can transpose them a few semitones
 * either way without folding. All motifs are original.
 */
final class NoteSoundBook {
    private static final Map<String, List<Jingle>> BOOK = new LinkedHashMap<>();

    /**
     * Trim per effect, in dB, so that light sounds (a thrust, a bolt, a sheathing) are not lost under the big ones:
     * note-block plucks carry far less energy than the layered vanilla blasts. Measured against the recordings.
     */
    private static final Map<String, Float> TRIM = Map.ofEntries(
            Map.entry("snowfield.echo", 12f), Map.entry("glass_bell", 12f), Map.entry("spear.thrust", 9.7f),
            Map.entry("magic.bolt", 9.5f), Map.entry("magic.laser", 9.4f), Map.entry("combat.hit", 8.2f),
            Map.entry("blade.sheath", 8f), Map.entry("summon.draw", 7.9f), Map.entry("rune", 6.5f),
            Map.entry("blade.shing", 6.5f), Map.entry("war.horn", 5.2f), Map.entry("chain", 5f), Map.entry("heal", 4.8f),
            Map.entry("clock.accel", 4.2f), Map.entry("gate.fire", 3.2f), Map.entry("wings", 2.9f), Map.entry("music.lute", 2.6f),
            Map.entry("shoot", 2.4f), Map.entry("barrier", 2.2f), Map.entry("whoosh", 1.4f), Map.entry("magic.cast", 1.4f),
            Map.entry("throw", 1.4f), Map.entry("servant.materialize", 1.2f), Map.entry("dive", 1.1f),
            Map.entry("snowfield.pressure", 1f));

    private static void def(String event, Jingle... variants) {
        float trim = TRIM.getOrDefault(event, 0f);
        if (trim != 0) for (Jingle v : variants) v.gain((float) Math.pow(10, trim / 20));
        if (BOOK.put(event, List.of(variants)) != null) throw new IllegalStateException("Two jingles for " + event);
    }

    private static Jingle j() {
        return Jingle.of();
    }

    static Map<String, List<Jingle>> build() {
        if (!BOOK.isEmpty()) return BOOK;
        summoning();
        phantasms();
        blades();
        magic();
        force();
        bodies();
        misc();
        return BOOK;
    }

    // ------------------------------------------------------------------ the ritual, seals and servants

    private static void summoning() {
        // the incantation: a flute chant over a drone, the circle answering in chimes
        def("summon.chant", j()
                .fx(0, "block.enchantment_table.use", 0.8f, 0.8f).fx(8, "block.beacon.ambient", 1.2f, 0.5f)
                .n(0, DIDGERIDOO, "E2", 0.45f).n(0, BASS, "E2", 0.6f)
                .seq(0, 6, FLUTE, "E5 G5 B5 E6 D6 B5 A5 B5", 0.4f, 0.6f)
                .n(16, BASS, "C2", 0.5f).n(32, BASS, "B1", 0.55f)
                .seq(44, 2, CHIME, "B5 E6 G6 B6", 0.3f, 0.5f)
                .n(48, HARP, "E4 G4 B4", 0.5f).n(48, BELL, "E6", 0.45f).n(48, BASS, "E2", 0.6f));
        // a servant answers: a burst and a rising major arpeggio
        def("summon.burst", j()
                .fx(0, "entity.generic.explode", 1.3f, 0.45f).fx(0, "block.beacon.activate", 1.5f, 0.5f).fx(0, BASEDRUM, 0.7f, 0.8f)
                .seq(0, 1, PLING, "D4 F#4 A4 D5 F#5", 0.5f, 0.7f).seq(2, 1, BELL, "D6 F#6 A6", 0.45f, 0.55f)
                .fx(3, "entity.player.levelup", 1.2f, 0.5f));
        // chalk on stone: a glissando of chimes
        def("summon.draw", j()
                .fx(0, "block.amethyst_block.chime", 1.0f, 0.7f).fx(0, "block.enchantment_table.use", 1.6f, 0.3f)
                .seq(0, 1, CHIME, "A5 B5 C#6 E6 F#6 A6", 0.25f, 0.45f));
        // familiars, soldiers or an army called up by a skill
        def("summon", j()
                .fx(0, "entity.evoker.prepare_summon", 1.0f, 0.7f).fx(4, "entity.illusioner.prepare_mirror", 1.2f, 0.4f)
                .n(0, BASS, "G2", 0.6f).seq(0, 2, HARP, "G3 B3 D4 G4 B4 D5", 0.35f, 0.55f).n(12, BELL, "G6", 0.4f));
        def("seal.use", j()
                .fx(0, "entity.evoker.cast_spell", 0.9f, 0.7f).fx(0, "block.beacon.power_select", 1.2f, 0.5f)
                .n(0, BASS, "D2", 0.8f).n(0, DIDGERIDOO, "D2", 0.4f)
                .seq(0, 3, BELL, "D6 F#6 A6 D7", 0.6f, 0.45f).n(12, CHIME, "A6", 0.3f).n(16, CHIME, "D7", 0.25f)
                .fx(10, "block.amethyst_cluster.break", 0.8f, 0.5f));
        // a Command Seal spent: three minor chords, the last one held up high
        def("command_seal", j()
                .fx(0, "entity.evoker.prepare_summon", 0.8f, 0.6f).fx(0, "block.respawn_anchor.charge", 0.8f, 0.6f)
                .fx(6, "item.totem.use", 1.4f, 0.3f).fx(0, BASEDRUM, 0.6f, 0.7f)
                .n(0, BASS, "D2", 0.9f).n(0, DIDGERIDOO, "D2", 0.5f).n(0, BELL, "D6 F6 A6", 0.55f)
                .n(8, BASS, "A1", 0.7f).n(8, BELL, "C#6 E6 A6", 0.5f)
                .n(16, BASS, "D2", 0.8f).n(16, BELL, "D6 F6 A6 D7", 0.6f).seq(16, 1, CHIME, "D6 F6 A6 D7", 0.3f, 0.45f));
        def("servant.materialize", j()
                .fx(0, "entity.enderman.teleport", 1.4f, 0.45f).fx(2, "block.beacon.activate", 1.6f, 0.45f)
                .seq(0, 2, HARP, "B3 D#4 F#4 B4 D#5", 0.35f, 0.55f).seq(6, 2, CHIME, "B5 D#6 F#6 B6", 0.3f, 0.45f)
                .fx(12, "block.amethyst_block.chime", 1.2f, 0.5f));
        def("servant.dematerialize", j()
                .fx(0, "entity.enderman.teleport", 0.7f, 0.55f).fx(2, "block.beacon.deactivate", 1.3f, 0.5f)
                .seq(0, 2, HARP, "D#5 B4 F#4 D#4 B3", 0.5f, 0.3f).seq(4, 3, CHIME, "B6 F#6 D#6", 0.35f, 0.2f));
    }

    // ------------------------------------------------------------------ Noble Phantasms

    private static void phantasms() {
        // mana gathering: a ladder that climbs faster and faster, then a trill at the top
        def("np.charge", j()
                .fx(0, "block.portal.trigger", 1.3f, 0.3f).fx(0, "block.beacon.power_select", 0.8f, 0.5f)
                .n(0, BASS, "D2", 0.6f).n(16, BASS, "D2", 0.6f).n(32, BASS, "D2", 0.65f).n(44, BASS, "D2", 0.7f)
                .at("0 7 13 19 24 29 33 37", PLING, "D4 E4 F4 G4 A4 Bb4 C#5 D5", 0.35f, 0.6f)
                .at("40 42 44 46 48 50 52 54 56 58", BELL, "D6 E6 F6 E6 F6 G6 F6 G6 A6 A6", 0.35f, 0.55f)
                .fx(40, "block.respawn_anchor.charge", 1.0f, 0.5f)
                .n(60, CHIME, "D7", 0.5f).n(60, BELL, "A6", 0.4f));
        // the true name spoken: a blast and a held major chord
        def("np.release", j()
                .fx(0, "entity.generic.explode", 0.6f, 0.9f).fx(0, "entity.lightning_bolt.thunder", 1.0f, 0.4f)
                .fx(0, "item.totem.use", 1.0f, 0.45f)
                .roll(0, 3, 3, BASEDRUM, 0.6f, 0.5f, 1f, 0.6f)
                .n(0, DIDGERIDOO, "D2", 0.7f).n(0, BASS, "D2 A2", 0.9f)
                .n(0, FLUTE, "D5 F#5 A5", 0.6f).n(0, BELL, "D6 F#6 A6", 0.55f)
                .seq(6, 2, CHIME, "A6 F#6 D6 A5", 0.45f, 0.25f)
                .at("8 12 16 20 24 28 32 36", FLUTE, "A5 D6 A5 D6 A5 D6 A5 D6", 0.45f, 0.15f)
                .n(16, BASS, "D2", 0.6f).n(32, BASS, "D2", 0.4f)
                .fx(20, "entity.firework_rocket.twinkle", 1.0f, 0.4f));
        // a beam of light: a sonic boom, then a buzzing tremolo that thins out
        def("np.beam", j()
                .fx(0, "entity.warden.sonic_boom", 0.6f, 0.7f).fx(0, "entity.guardian.attack", 1.4f, 0.5f)
                .fx(0, "block.beacon.activate", 0.6f, 0.6f).fx(0, BASEDRUM, 0.5f, 0.9f)
                .n(0, DIDGERIDOO, "A1", 0.7f).n(20, DIDGERIDOO, "A1", 0.5f).n(40, DIDGERIDOO, "A1", 0.35f)
                .trem(0, 1, 40, BIT, "A3 A4", 0.45f, 0.06f)
                .n(0, FLUTE, "A5 E6", 0.5f).n(10, BELL, "A6", 0.4f)
                .fx(30, "entity.lightning_bolt.impact", 1.2f, 0.4f));
        // holy light: bells walking I - IV - V - I over a rippling harp
        def("np.holy", j()
                .fx(0, "block.beacon.activate", 1.4f, 0.4f)
                .fx(8, "block.amethyst_block.resonate", 1.0f, 0.5f).fx(24, "block.amethyst_block.resonate", 1.2f, 0.4f)
                .n(0, BELL, "C6 E6 G6", 0.45f).n(0, FLUTE, "C5 G5", 0.4f).n(0, BASS, "C2", 0.5f)
                .seq(0, 3, HARP, "C4 E4 G4 C5", 0.35f, 0.45f)
                .n(12, BELL, "C6 F6 A6", 0.42f).n(12, FLUTE, "C5 A5", 0.35f).n(12, BASS, "F2", 0.5f)
                .seq(12, 3, HARP, "C4 F4 A4 C5", 0.35f, 0.45f)
                .n(24, BELL, "D6 G6 B6", 0.42f).n(24, FLUTE, "D5 B5", 0.35f).n(24, BASS, "G2", 0.5f)
                .seq(24, 3, HARP, "D4 G4 B4 D5", 0.35f, 0.45f)
                .n(36, BELL, "C6 E6 G6 C7", 0.5f).n(36, FLUTE, "C5 G5 C6", 0.4f).n(36, BASS, "C2", 0.55f)
                .seq(36, 3, HARP, "C4 E4 G4 C5 E5", 0.45f, 0.3f));
        // a phantasm tearing the world: a falling chromatic line in square waves
        def("np.rupture", j()
                .fx(0, "entity.warden.sonic_boom", 0.7f, 0.7f).fx(0, "entity.generic.explode", 0.5f, 0.6f).fx(0, BASEDRUM, 0.5f, 1f)
                .seq(0, 2, BIT, "D5 C#5 C5 B4 Bb4 A4 G#4 G4", 0.5f, 0.2f)
                .n(0, DIDGERIDOO, "D2", 0.7f).n(8, DIDGERIDOO, "C#2", 0.5f).n(16, DIDGERIDOO, "C2", 0.4f)
                .fx(6, "block.glass.break", 0.6f, 0.5f));
        // Enuma Elish winding up: a sonic charge over a bass line climbing by semitones
        def("snowfield.pressure", j()
                .fx(0, "entity.warden.sonic_charge", 1.0f, 0.55f).n(0, DIDGERIDOO, "E2", 0.6f)
                .seq(0, 4, BASS, "E2 F2 F#2 G2 G#2 A2", 0.4f, 0.65f).trem(16, 1, 14, BIT, "E4 F4", 0.15f, 0.35f));
        def("snowfield.collision", j()
                .fx(0, "entity.warden.sonic_boom", 0.8f, 0.75f).fx(0, "entity.generic.explode", 0.6f, 0.65f)
                .fx(2, "block.glass.break", 0.8f, 0.5f).fx(0, BASEDRUM, 0.5f, 1f).n(0, BASS, "E2 B2", 0.7f)
                .at("2 3 4 6 8", CHIME, "E7 B6 G6 E6 B5", 0.4f, 0.15f).fx(6, "block.amethyst_cluster.break", 0.7f, 0.5f));
        // the frozen ring of Heaven's Feel: a chime and its echo
        def("snowfield.echo", j()
                .fx(0, "block.amethyst_block.chime", 1.5f, 0.5f)
                .n(0, CHIME, "E6", 0.5f).n(3, CHIME, "B6", 0.45f).n(9, CHIME, "E6", 0.2f).n(12, CHIME, "B6", 0.18f)
                .n(0, BELL, "E6", 0.5f).n(3, BELL, "B6", 0.4f).n(9, BELL, "B6", 0.15f));
        def("flood", j()
                .fx(0, "entity.player.splash.high_speed", 0.8f, 0.75f).fx(0, "weather.rain", 0.8f, 0.6f)
                .fx(0, "item.bucket.empty", 0.8f, 0.55f).fx(6, "item.bucket.empty", 0.7f, 0.5f)
                .fx(12, "entity.generic.splash", 0.6f, 0.6f).fx(20, "block.bubble_column.upwards_inside", 0.8f, 0.5f)
                .n(0, BASS, "D2", 0.6f).n(20, BASS, "A1", 0.5f)
                .seq(0, 2, HARP, "D5 A4 F4 D4 A3 D4 F4 A4 D5 A4 F4 D4", 0.4f, 0.15f));
        // a great bell, once
        def("bell_toll", j()
                .fx(0, "block.bell.use", 0.8f, 0.9f).fx(0, "block.bell.resonate", 1.0f, 0.45f)
                .n(0, BASS, "A1", 0.6f).n(0, BELL, "A5", 0.45f).n(2, CHIME, "E7", 0.2f));
    }

    // ------------------------------------------------------------------ steel

    private static void blades() {
        def("blade.swing",
                j().fx(0, "entity.player.attack.sweep", 1.15f, 0.7f).fx(0, HAT, 1.5f, 0.3f),
                j().fx(0, "entity.player.attack.sweep", 1.3f, 0.65f).fx(0, HAT, 1.7f, 0.28f),
                j().fx(0, "entity.player.attack.sweep", 1.0f, 0.7f).fx(0, HAT, 1.35f, 0.3f));
        def("blade.heavy",
                j().fx(0, "entity.player.attack.sweep", 0.75f, 0.85f).fx(0, "entity.player.attack.strong", 0.8f, 0.55f)
                        .fx(0, BASEDRUM, 0.8f, 0.5f),
                j().fx(0, "entity.player.attack.sweep", 0.65f, 0.85f).fx(0, "entity.player.attack.knockback", 0.8f, 0.55f)
                        .fx(0, BASEDRUM, 0.7f, 0.5f));
        def("combat.hit",
                j().fx(0, "entity.player.attack.strong", 1.0f, 0.7f).fx(0, SNARE, 1.2f, 0.3f)
                        .fx(0, "entity.player.attack.knockback", 1.2f, 0.3f).fx(0, BASEDRUM, 1.2f, 0.25f),
                j().fx(0, "entity.player.attack.strong", 1.15f, 0.7f).fx(0, SNARE, 1.35f, 0.28f)
                        .fx(0, "entity.player.attack.knockback", 1.3f, 0.3f).fx(0, BASEDRUM, 1.3f, 0.25f),
                j().fx(0, "entity.player.attack.knockback", 1.0f, 0.7f).fx(0, SNARE, 1.1f, 0.3f)
                        .fx(0, "entity.player.attack.strong", 1.2f, 0.3f).fx(0, BASEDRUM, 1.15f, 0.25f));
        // steel on steel: an anvil's ring with a bright partial above it
        def("blade.hit",
                j().fx(0, "block.anvil.place", 1.6f, 0.35f).fx(0, "entity.player.attack.strong", 1.3f, 0.4f)
                        .n(0, IRON_XYLOPHONE, "E5", 0.45f).n(1, BELL, "B6", 0.25f),
                j().fx(0, "block.anvil.place", 1.7f, 0.35f).fx(0, "entity.player.attack.strong", 1.4f, 0.4f)
                        .n(0, IRON_XYLOPHONE, "F5", 0.45f).n(1, BELL, "C7", 0.25f),
                j().fx(0, "block.anvil.place", 1.5f, 0.35f).fx(0, "entity.player.attack.strong", 1.2f, 0.4f)
                        .n(0, IRON_XYLOPHONE, "D5", 0.45f).n(1, BELL, "A6", 0.25f));
        def("blade.sheath", j()
                .fx(0, "item.armor.equip_iron", 1.3f, 0.6f).fx(0, "item.armor.equip_chain", 1.5f, 0.4f)
                .n(4, CHIME, "E7", 0.3f).n(5, CHIME, "B6", 0.2f).n(4, IRON_XYLOPHONE, "E5", 0.25f));
        def("blade.shing", j()
                .fx(0, "entity.player.attack.sweep", 1.8f, 0.4f).fx(0, "block.amethyst_cluster.break", 1.5f, 0.4f)
                .n(0, IRON_XYLOPHONE, "E5", 0.45f).n(1, BELL, "E6", 0.4f).n(2, CHIME, "B6", 0.35f).n(4, CHIME, "E7", 0.25f));
        def("spear.thrust",
                j().fx(0, "item.trident.throw", 1.3f, 0.6f).fx(0, HAT, 1.8f, 0.3f).fx(0, "entity.player.attack.sweep", 1.6f, 0.3f),
                j().fx(0, "item.trident.throw", 1.45f, 0.6f).fx(0, HAT, 1.9f, 0.3f).fx(0, "entity.player.attack.sweep", 1.75f, 0.3f));
        // a cursed spear: a withering shot and two notes a semitone apart
        def("spear.curse", j()
                .fx(0, "entity.wither.shoot", 0.6f, 0.45f).fx(0, "entity.elder_guardian.curse", 1.2f, 0.35f)
                .n(0, DIDGERIDOO, "C#2", 0.6f).n(0, BASS, "C#2", 0.5f)
                .n(0, BIT, "D4 D#4", 0.4f).n(4, BIT, "D4 D#4", 0.3f).n(8, BIT, "C#4 D4", 0.25f));
        def("shears", j()
                .fx(0, "entity.sheep.shear", 0.9f, 0.7f).fx(0, "block.grindstone.use", 1.4f, 0.3f)
                .fx(9, "entity.sheep.shear", 0.7f, 0.9f).fx(9, "block.anvil.place", 1.8f, 0.3f)
                .n(9, IRON_XYLOPHONE, "C5 C#5", 0.4f).n(9, BASS, "C#2", 0.5f));
        def("chain",
                j().fx(0, "block.chain.place", 1.0f, 0.8f).fx(2, "block.chain.break", 1.3f, 0.5f)
                        .n(1, IRON_XYLOPHONE, "G4", 0.25f).fx(4, "block.chain.place", 1.2f, 0.4f),
                j().fx(0, "block.chain.place", 0.9f, 0.8f).fx(2, "block.chain.break", 1.2f, 0.5f)
                        .n(1, IRON_XYLOPHONE, "F#4", 0.25f).fx(5, "block.chain.place", 1.1f, 0.4f));
        def("shield", j()
                .fx(0, "item.shield.block", 1.0f, 0.8f).fx(0, "block.anvil.land", 2.0f, 0.15f).n(0, IRON_XYLOPHONE, "E4 B4", 0.3f));
        def("critical.hit", j()
                .fx(0, "entity.player.attack.crit", 1.0f, 0.75f).fx(0, "entity.player.attack.strong", 1.2f, 0.45f)
                .n(0, PLING, "A4 E5", 0.4f).n(1, BELL, "A6", 0.35f));
        def("gate.fire",
                j().fx(0, "entity.arrow.shoot", 0.8f, 0.55f).fx(0, "item.trident.throw", 0.9f, 0.4f)
                        .n(0, IRON_XYLOPHONE, "A4", 0.3f).n(1, CHIME, "E7", 0.2f),
                j().fx(0, "entity.arrow.shoot", 0.9f, 0.55f).fx(0, "item.trident.throw", 1.0f, 0.4f)
                        .n(0, IRON_XYLOPHONE, "B4", 0.3f).n(1, CHIME, "D7", 0.2f));
        def("shoot", j().fx(0, "entity.arrow.shoot", 1.0f, 0.75f).fx(0, HAT, 1.4f, 0.3f));
        def("throw", j().fx(0, "entity.witch.throw", 1.0f, 0.65f).fx(0, "entity.player.attack.sweep", 1.5f, 0.3f));
        def("gunshot",
                j().fx(0, "entity.generic.explode", 2.0f, 0.35f).fx(0, "entity.firework_rocket.blast", 1.6f, 0.5f)
                        .fx(0, SNARE, 1.4f, 0.55f).fx(0, BASEDRUM, 1.0f, 0.4f),
                j().fx(0, "entity.generic.explode", 1.9f, 0.35f).fx(0, "entity.firework_rocket.blast", 1.5f, 0.5f)
                        .fx(0, SNARE, 1.3f, 0.55f).fx(0, BASEDRUM, 0.95f, 0.4f),
                j().fx(0, "entity.generic.explode", 2.0f, 0.35f).fx(0, "entity.firework_rocket.blast", 1.7f, 0.5f)
                        .fx(0, SNARE, 1.5f, 0.55f).fx(0, BASEDRUM, 1.05f, 0.4f));
    }

    // ------------------------------------------------------------------ spells

    private static void magic() {
        def("magic", j()
                .fx(0, "entity.illusioner.cast_spell", 1.2f, 0.55f).seq(0, 2, PLING, "G4 B4 D5", 0.35f, 0.5f).n(6, CHIME, "G6", 0.3f));
        def("magic.cast", j()
                .fx(0, "entity.evoker.cast_spell", 1.3f, 0.6f).n(0, HARP, "A3", 0.35f)
                .seq(0, 1, CHIME, "A5 C#6 E6 A6", 0.3f, 0.45f));
        def("magic.bolt",
                j().fx(0, "entity.firework_rocket.launch", 1.6f, 0.35f).n(0, PLING, "E5", 0.45f).n(1, CHIME, "B6", 0.3f),
                j().fx(0, "entity.firework_rocket.launch", 1.5f, 0.35f).n(0, PLING, "D5", 0.45f).n(1, CHIME, "A6", 0.3f));
        def("magic.laser", j()
                .fx(0, "entity.guardian.attack", 1.4f, 0.5f).fx(0, "block.beacon.power_select", 1.6f, 0.35f)
                .trem(0, 1, 20, BIT, "E4 E5", 0.35f, 0.05f).n(0, FLUTE, "E6", 0.3f));
        def("magic.teleport", j()
                .fx(0, "entity.enderman.teleport", 1.0f, 0.75f).seq(0, 1, CHIME, "E7 B6 G#6 E6", 0.35f, 0.2f));
        // something breaking that was never glass: a tritone sparkle
        def("magic.shatter", j()
                .fx(0, "block.glass.break", 1.0f, 0.75f).fx(0, "block.amethyst_cluster.break", 1.2f, 0.55f)
                .at("0 1 2 4 6", CHIME, "C7 F#6 A6 D#7 C7", 0.4f, 0.15f));
        def("rune", j()
                .fx(0, "block.enchantment_table.use", 1.0f, 0.75f).fx(4, "block.amethyst_block.resonate", 1.0f, 0.4f)
                .seq(0, 3, HARP, "A3 E4 A4 B4 C5 E5", 0.3f, 0.5f).n(18, BELL, "A6", 0.3f));
        def("barrier", j()
                .fx(0, "block.beacon.activate", 1.6f, 0.5f).fx(0, "block.respawn_anchor.charge", 1.4f, 0.4f)
                .n(0, IRON_XYLOPHONE, "E4 G#4 B4", 0.4f).n(4, BELL, "E6", 0.4f).seq(6, 2, CHIME, "B6 E7", 0.25f, 0.2f));
        def("buff", j()
                .fx(0, "entity.player.levelup", 1.4f, 0.45f).seq(0, 2, PLING, "C4 E4 G4 C5", 0.4f, 0.6f).n(6, BELL, "C6 E6", 0.35f));
        def("heal", j()
                .fx(0, "entity.experience_orb.pickup", 1.0f, 0.4f).fx(3, "entity.experience_orb.pickup", 1.26f, 0.4f)
                .fx(6, "entity.experience_orb.pickup", 1.5f, 0.4f)
                .n(0, HARP, "E4 B4", 0.35f).seq(0, 3, CHIME, "E6 G#6 B6 E7", 0.3f, 0.45f));
        def("stealth", j()
                .fx(0, "entity.illusioner.mirror_move", 1.0f, 0.6f).fx(0, "entity.enderman.teleport", 1.5f, 0.25f)
                .seq(0, 2, HARP, "B4 G4 E4 B3", 0.35f, 0.15f));
        // Time Alter: a clock ticking faster and faster, climbing whole tones, landing on an augmented chord
        def("clock.accel", j()
                .hits("0 6 11 15 18 21 23 25 27 28 29 30 31", HAT, "1.6 1.3", 0.35f, 0.55f)
                .at("0 6 11 15 18 21 23", IRON_XYLOPHONE, "C4 D4 E4 F#4 G#4 Bb4 C5", 0.25f, 0.45f)
                .n(34, BELL, "C6 E6 G#6", 0.45f).fx(34, "block.respawn_anchor.charge", 1.6f, 0.4f));
        def("glass_bell", j()
                .fx(0, "block.amethyst_block.resonate", 1.2f, 0.5f).fx(0, "block.amethyst_block.chime", 1.0f, 0.6f)
                .at("0 6 12 18", BELL, "E6 G#6 B6 E7", 0.45f, 0.35f).at("24 30 36", BELL, "B6 G#6 E6", 0.2f, 0.1f)
                .at("0 6 12 18", CHIME, "E6 G#6 B6 E7", 0.35f, 0.25f).fx(12, "block.amethyst_block.chime", 1.2f, 0.4f));
        def("petrify", j()
                .fx(0, "block.stone.place", 0.6f, 0.8f).fx(6, "block.stone.break", 0.6f, 0.6f).fx(12, "block.deepslate.break", 0.5f, 0.6f)
                .n(0, BASS, "E2", 0.6f).seq(0, 3, HARP, "E4 G4 Bb4 C#5", 0.45f, 0.3f).n(12, IRON_XYLOPHONE, "E4 Bb4", 0.35f));
        // the Gate of Babylon opening: gold bells over a drone
        def("gate.open", j()
                .fx(0, "block.end_portal_frame.fill", 0.8f, 0.7f).fx(0, "block.beacon.activate", 0.8f, 0.6f)
                .fx(10, "block.respawn_anchor.set_spawn", 1.0f, 0.4f)
                .n(0, BASS, "D2", 0.6f).n(0, DIDGERIDOO, "D2", 0.6f).n(16, DIDGERIDOO, "D2", 0.45f).n(32, DIDGERIDOO, "D2", 0.3f)
                .seq(0, 3, BELL, "D6 F#6 A6 D7 A6 D7", 0.4f, 0.55f).seq(18, 2, CHIME, "F#6 A6 D7 F#7", 0.3f, 0.45f));
    }

    // ------------------------------------------------------------------ blasts and the elements

    private static void force() {
        def("impact",
                j().fx(0, "entity.generic.explode", 1.4f, 0.45f).fx(0, BASEDRUM, 0.7f, 0.8f).n(0, BASS, "A1", 0.6f)
                        .fx(2, "block.stone.break", 0.7f, 0.4f),
                j().fx(0, "entity.generic.explode", 1.5f, 0.45f).fx(0, BASEDRUM, 0.75f, 0.8f).n(0, BASS, "G1", 0.6f)
                        .fx(2, "block.deepslate.break", 0.7f, 0.4f));
        def("impact.big", j()
                .fx(0, "entity.generic.explode", 0.7f, 0.9f).fx(0, "entity.lightning_bolt.impact", 0.8f, 0.6f)
                .fx(0, "entity.dragon_fireball.explode", 0.8f, 0.5f)
                .fx(0, BASEDRUM, 0.5f, 1f).fx(3, BASEDRUM, 0.5f, 0.8f).roll(6, 4, 10, BASEDRUM, 0.55f, 0.5f, 0.6f, 0.15f)
                .n(0, DIDGERIDOO, "D2", 0.7f).n(0, BASS, "D2 A2", 0.8f).n(8, BASS, "D2", 0.5f)
                .fx(10, "block.stone.break", 0.5f, 0.5f));
        def("explosion", j()
                .fx(0, "entity.generic.explode", 0.9f, 0.9f).fx(0, "entity.firework_rocket.large_blast", 0.7f, 0.5f)
                .fx(0, BASEDRUM, 0.6f, 0.8f).n(0, BASS, "A1", 0.6f));
        def("slam", j()
                .fx(0, "item.mace.smash_ground_heavy", 0.8f, 0.85f).fx(0, BASEDRUM, 0.5f, 0.9f)
                .fx(0, "entity.generic.explode", 1.2f, 0.4f).n(0, BASS, "C2", 0.7f).fx(3, "block.stone.break", 0.6f, 0.5f));
        def("earth.rise",
                j().fx(0, "item.mace.smash_ground", 0.6f, 0.6f).fx(0, "block.stone.break", 0.5f, 0.7f)
                        .fx(5, "block.stone.break", 0.6f, 0.6f).fx(10, "block.deepslate.break", 0.6f, 0.5f)
                        .seq(0, 5, DIDGERIDOO, "C2 D2 E2", 0.5f, 0.6f),
                j().fx(0, "item.mace.smash_ground", 0.65f, 0.6f).fx(0, "block.deepslate.break", 0.5f, 0.7f)
                        .fx(5, "block.stone.break", 0.55f, 0.6f).fx(10, "block.stone.break", 0.65f, 0.5f)
                        .seq(0, 5, DIDGERIDOO, "D2 E2 F#2", 0.5f, 0.6f));
        def("thunder", j()
                .fx(0, "entity.lightning_bolt.thunder", 1.0f, 0.75f).fx(0, "entity.lightning_bolt.impact", 1.0f, 0.7f)
                .fx(0, BASEDRUM, 0.5f, 0.8f).at("0 1 2 3 5 7", BIT, "F#5 C5 E5 Bb4 D5 G#4", 0.4f, 0.15f));
        def("wind.burst", j()
                .fx(0, "entity.wind_charge.wind_burst", 1.0f, 0.7f).fx(0, "entity.breeze.shoot", 0.8f, 0.4f)
                .seq(0, 1, FLUTE, "A5 F5 D5 A4", 0.35f, 0.15f));
        def("whoosh",
                j().fx(0, "entity.player.attack.sweep", 0.7f, 0.5f).fx(0, "entity.phantom.flap", 1.6f, 0.4f),
                j().fx(0, "entity.player.attack.sweep", 0.8f, 0.5f).fx(0, "entity.phantom.flap", 1.8f, 0.4f));
    }

    // ------------------------------------------------------------------ beasts, wings and hearts

    private static void bodies() {
        def("roar", j()
                .fx(0, "entity.ravager.roar", 0.8f, 0.9f).fx(0, "entity.ender_dragon.growl", 1.0f, 0.45f).fx(0, BASEDRUM, 0.5f, 0.8f)
                .n(0, DIDGERIDOO, "D2 D#2", 0.6f).n(0, BASS, "D2", 0.7f).n(6, DIDGERIDOO, "D2 D#2", 0.45f));
        def("heartbeat", j()
                .fx(0, "entity.warden.heartbeat", 1.0f, 0.6f).fx(0, BASEDRUM, 0.6f, 0.85f).fx(4, BASEDRUM, 0.55f, 0.65f)
                .n(0, BASS, "D2", 0.45f));
        def("wings", j()
                .fx(0, "entity.ender_dragon.flap", 1.4f, 0.6f).fx(6, "entity.phantom.flap", 1.0f, 0.5f).n(2, CHIME, "E6", 0.15f));
        def("dive", j()
                .fx(0, "entity.phantom.swoop", 1.0f, 0.8f).fx(0, "entity.ender_dragon.flap", 0.8f, 0.4f)
                .seq(0, 1, FLUTE, "D6 C6 A5 G5 F5 D5 C5 A4", 0.35f, 0.15f));
        def("gallop", j()
                .hits("0 5 10 15 20 25", "entity.horse.gallop", "1.0 1.05", 0.7f, 0.5f)
                .hits("0 5 10 15 20 25", BASEDRUM, "1.2", 0.3f, 0.2f));
        // a war horn: a goat horn's call doubled by flutes over a drone
        def("war.horn", j()
                .fx(0, "item.goat_horn.sound.5", 1.0f, 0.55f).n(0, DIDGERIDOO, "D2", 0.6f).n(20, BASS, "D2", 0.5f)
                .at("0 8 12 20", FLUTE, "D5 A5 A5 D6", 0.45f, 0.55f));
    }

    // ------------------------------------------------------------------ everything else

    private static void misc() {
        def("music.lute", j()
                .seq(0, 3, HARP, "D4 F#4 A4 D5 C#5 A4 B4 G4 A4", 0.45f, 0.4f)
                .n(0, GUITAR, "D3", 0.5f).n(12, GUITAR, "A2", 0.45f).n(18, GUITAR, "G2", 0.45f)
                .n(27, GUITAR, "D3", 0.5f).n(27, HARP, "F#4 A4 D5", 0.4f));
        // refused: two low notes and a villager's grumble
        def("deny", j().fx(0, "entity.villager.no", 1.0f, 0.4f).n(0, BASS, "A1", 0.7f).n(3, BASS, "A1", 0.6f));
    }

    private NoteSoundBook() {}
}
