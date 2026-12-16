package com.grailwar.vfx;

/**
 * Client effect kinds. Field usage (see {@link Vfx}):
 * <pre>
 * CIRCLE           pos=center dir=normal a=radius b=spin(deg/t) c=rise(blk/t) d=fadeIn  entity=follow variant=texture
 * BEAM             pos=start dir=end-start a=width b=growTicks c=scroll d=spiral variant=0 holy 1 rupture 2 laser 3 crimson
 * SHOCKWAVE        pos dir=normal a=radius b=thickness variant 0 ring 1 ring+debris
 * SLASH            pos dir=planeNormal a=radius b=arcDeg c=startDeg d=thickness color2=core entity=follow
 * DOME             pos a=radius entity=follow variant 0 hex 1 blood
 * PILLAR           pos=base a=radius b=height
 * FLASH            pos a=intensity b=range
 * SHAKE            pos a=intensity b=range
 * LIGHTNING        pos=from dir=to-from a=width b=jag variant=branches
 * NP_TITLE         pos b=range text=key color color2
 * CINEMATIC        pos b=range (letterbox)
 * GATHER           pos a=radius b=density entity=follow variant=particle
 * BURST            pos a=speed b=count c=size variant=particle duration=life
 * CHAIN            pos=from entity=target
 * SCREEN_CRACK     pos b=range
 * GROUND_CRACK     pos a=radius
 * CHANT            text=key prefix, a=lines
 * SPIRAL           pos dir=axis a=radius b=turns variant=particle
 * FLARE            pos a=size entity=follow
 * AURA             entity a=radius variant=particle
 * SPIKE            pos=base dir=axis a=radius b=height c=riseTicks color=rock tint color2=vein glow (alpha 0 = none)
 * PETAL            pos=shield center dir=facing a=radius entity=owner variant=0 unfold, 1 shatter
 * RUPTURE          pos=collision dir=up a=upper ring radius b=column height
 * MOON_OIL         pos=world center dir=facing variant=0 carnival light 1 moon
 * SPARK            pos a=size
 *
 * --- New cinematic effects ---
 * TIME_DILATION    pos a=intensity(0-1) b=duration b=timeScale(0.01-1) c=chromaticAberration d=vignetteStrength
 * CHROMATIC_ABERR  pos a=intensity b=duration c=radialOffset d=directionalOffset
 * SCREEN_DISTORT   pos a=radialStrength b=duration c=directionalStrength d=centerX(e.g. 0.5) variant=type(0=shockwave 1=implosion 2=ripple)
 * PARTICLE_TRAIL   pos=start dir=end-start a=width b=duration c=segments d=color entity=follow variant=particle
 * MAGIC_CIRCLE_3D  pos=center dir=normal a=radius b=rings c=rotationSpeed d=runeDensity variant=texture entity=follow
 * REALITY_MARBLE   pos=center a=radius b=expansionTime c=fogDensity d=fogColor variant=skyboxType entity=follow
 * NP_CINEMATIC     pos a=phase(0=charge 1=nameCard 2=release 3=impact 4=aftermath) b=duration c=letterbox d=timeFreeze entity=follow variant=servantId
 * COMBO_FINISHER   pos a=hitCount b=duration c=screenFlash d=hitPause variant=comboType
 * COUNTER_CLASH    pos a=clashPower b=duration c=timeStop d=screenFlash variant=attackerServantId
 * CRITICAL_HIT     pos a=damageMultiplier b=duration c=screenFlash d=numberPopup variant=elementType
 *
 * --- Noble Phantasm staging ---
 * NP_ATMOSPHERE    pos=center color=zenith color2=horizon dir=cloud rgb(0-1) a=grade b=range c=clouds d=sun size variant=sun azimuth
 * IMPACT_FRAME     pos a=strength b=range variant=ink 0 b&w 1 gold 2 crimson 3 cyan 4 violet 5 blood duration=ticks
 * SPEEDLINES       pos=focus a=intensity b=range color variant 0 focus 1 screen centre
 * FOV_PUNCH        pos a=fov delta (negative zooms in) b=range
 * LENS_STREAK      pos a=length color color2=core entity=follow
 * SUN_WHEEL        pos dir=plane normal a=radius color color2=flame entity=follow
 * SKY_PILLAR       pos=ground a=radius b=height color color2=core variant 0 judgement 1 thin
 * MACH_RINGS       pos dir=axis a=radius b=count color color2
 * DEBRIS_LIFT      pos a=radius b=count color=rock color2=glow
 * MOLTEN_FIELD     pos a=radius color color2 variant 0 molten 1 scorched
 * BLUEPRINT_GRID   pos dir=facing a=radius color color2
 * FIRE_SWEEP       pos a=radius color color2
 * TORRENT          pos dir=end-start a=width color color2=trails variant 0 holy 1 dark
 * CELESTIAL_CROSS  pos dir=facing a=size color color2
 * TREASURY_LATTICE pos a=size color=lattice color2=orb entity=follow
 * SCREEN_SLASH     pos a=base angle deg b=line count c=range color color2=core duration=ticks
 * TORII            pos=base dir=facing a=height color=lacquer color2=glow
 * NP_CUT_IN        pos entity=servant color=band color2=deep band duration=ticks
 * BLOCK_DEBRIS     pos=crater a=radius b=launch power d=chunks color,color2,variant=block state ids
 * CLOCK_DIAL       pos dir=face normal a=radius b=turns color=rim color2=core (Aoko's Fifth Magic)
 * CREST_WINGS      pos entity=wearer dir=facing a=span color=wings color2=glyphs (Touko's trophy crests)
 * MAGIC_CREST      pos entity=wearer a=model scale variant 0 arm raised / 1 at rest color=traces color2=pulses (Aoko)
 * GLASS_BELL       pos=bell centre a=radius b=height above ground color=glass color2=highlights (Diddle Diddle)
 * STAR_SHELL       pos=burst a=radius b=stars color=stars color2=hot heads (a firework shell, Aoko's Starmine)
 * KICKSHAW_PARADE  pos=field centre dir=caster to centre a=field radius color=phantom color2=lamps (Flat Snark's revived rides)
 * TSUBAME_CAGE     pos=target dir=swordsman to target a=reach color=edge color2=core; variant 1 = the swallow in flight
 * RULE_BREAKER     pos=victim dir=caster to victim a=radius color=contract color2=prism (the bonds shattering)
 * LILITH_SHEARS    pos=target centre dir=Lilith to target a=blade length color=edge color2=steel (open, tremble, snap shut)
 * METATRON_SERAPH  pos=angel centre dir=facing a=scale color=gold color2=white (72 wings, eyes, halo and crown)
 * CHALDEAS_GLOBE   pos=globe centre a=radius color=ocean color2=lights variant 1 = cracks open at the end
 * NOAH_ARK         pos=start dir=start to end a=hull length color=hull light color2=water; variant 1 = covenant rainbow
 * VORTIGERN_ABYSS  pos=ground centre a=radius color=rim glow color2=moth dust (the pit, its turning teeth, falling moths)
 * AVALON_BELL      pos=ground centre a=radius color=gold color2=blue (star of hope, bell rings, flowers, the sword)
 * LORDLESS_CAMELOT pos=castle base dir=facing a=scale color=stone color2=glow; variant 1 = holy spear from pos along dir
 * THREAD           pos=start dir=start to end a=width b=ticks to reach color=glow color2=core; variant 1 = a sheaf of swaying hair
 * CAST_POSE        entity=the player duration=ticks variant=pose (see CastPose); moves the arms, draws nothing
 * </pre>
 */
public enum VfxKind {
    CIRCLE, BEAM, SHOCKWAVE, SLASH, DOME, PILLAR, FLASH, SHAKE, LIGHTNING, NP_TITLE, CINEMATIC, GATHER, BURST,
    CHAIN, SCREEN_CRACK, GROUND_CRACK, CHANT, SPIRAL, FLARE, AURA, SPIKE, SHIELD, PETAL, CLOUD, RUPTURE, SPARK,
    TIME_DILATION, CHROMATIC_ABERR, SCREEN_DISTORT, PARTICLE_TRAIL, MAGIC_CIRCLE_3D, REALITY_MARBLE, NP_CINEMATIC,
    COMBO_FINISHER, COUNTER_CLASH, CRITICAL_HIT, VOLUMETRIC_LIGHT, MOON_OIL,
    PROJECTION_WIRES, UBW_FIELD, VAULT_STORM, PLOY_FLOCK, PLOY_EGG, WANDERSNATCH, GRAND_ILLUSION,
    ENKIDU_GARDEN, EA_DRAW, ENKIDU_LANCE, ZABANIYA_HAND, CALADBOLG_DRAW, SEA_FIEND, COMBAT_SURGE, PHOTON_RAY, SOLAR_SPEAR, HANGING_GARDENS, CAMELOT_GATE, GOLDEN_THEATER, TAMAMO_MIRROR, ACHILLES_CHARIOT, ORION_MOON, ORION_HEARTS, VLAD_STAKE, IONIOI_FIELD, GOD_HAND_REVIVE, ARCUEID_MOON_FIELD, CIEL_SCRIPTURE, ASTOLFO_HORN, ASTOLFO_BOOK, JEANNE_BANNER, DEATH_LINES, AOKO_STAR_FIELD, KARNA_SOLAR_GROUND, GENSAI_MOON_FIELD, YEW_TREE, EA_PRESSURE, VAULT_CANOPY, EXCALIBUR_CHARGE, CALADBOLG_BLAST, KARNA_SOLAR_IMPACT,
    // Noble Phantasm staging (see PhantasmDirector / PhantasmFx)
    NP_ATMOSPHERE, IMPACT_FRAME, SPEEDLINES, FOV_PUNCH, LENS_STREAK, SUN_WHEEL, SKY_PILLAR, MACH_RINGS, DEBRIS_LIFT,
    MOLTEN_FIELD, BLUEPRINT_GRID, FIRE_SWEEP, TORRENT, CELESTIAL_CROSS, TREASURY_LATTICE, SCREEN_SLASH, TORII, NP_CUT_IN, BLOCK_DEBRIS, CLOCK_DIAL, CREST_WINGS, MAGIC_CREST, GLASS_BELL, STAR_SHELL, KICKSHAW_PARADE, TSUBAME_CAGE, RULE_BREAKER,
    // Fate/Grand Order heroes (see GrandOrderScenes)
    LILITH_SHEARS, METATRON_SERAPH, CHALDEAS_GLOBE, NOAH_ARK, VORTIGERN_ABYSS, AVALON_BELL, LORDLESS_CAMELOT,
    THREAD, CAST_POSE,

    // Enhanced VFX kinds
    LENS_FLARE, PRISMATIC_DUST, MANA_RIPPLE, COMMAND_SEAL_EFFECT, NP_CHARGE_EFFECT,
    REALITY_MARBLE_FIELD, TIME_DILATION_FIELD, CHROMATIC_SPLIT_EFFECT,
    DEPTH_OF_FIELD, MOTION_BLUR_EFFECT, FILM_GRAIN, LUT_GRADE;

    private static final VfxKind[] VALUES = values();

    public static VfxKind byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : FLARE;
    }
}
