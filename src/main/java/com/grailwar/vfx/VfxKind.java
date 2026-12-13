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
 * </pre>
 */
public enum VfxKind {
    CIRCLE, BEAM, SHOCKWAVE, SLASH, DOME, PILLAR, FLASH, SHAKE, LIGHTNING, NP_TITLE, CINEMATIC, GATHER, BURST,
    CHAIN, SCREEN_CRACK, GROUND_CRACK, CHANT, SPIRAL, FLARE, AURA, SPIKE, SHIELD, PETAL, CLOUD, RUPTURE, SPARK,
    TIME_DILATION, CHROMATIC_ABERR, SCREEN_DISTORT, PARTICLE_TRAIL, MAGIC_CIRCLE_3D, REALITY_MARBLE, NP_CINEMATIC,
    COMBO_FINISHER, COUNTER_CLASH, CRITICAL_HIT, VOLUMETRIC_LIGHT, MOON_OIL,
    PROJECTION_WIRES, UBW_FIELD, VAULT_STORM, PLOY_FLOCK, PLOY_EGG, WANDERSNATCH, GRAND_ILLUSION,
    ENKIDU_GARDEN, EA_DRAW, ENKIDU_LANCE, ZABANIYA_HAND, CALADBOLG_DRAW, SEA_FIEND, COMBAT_SURGE, PHOTON_RAY, SOLAR_SPEAR, HANGING_GARDENS, CAMELOT_GATE, GOLDEN_THEATER, TAMAMO_MIRROR, ACHILLES_CHARIOT, ORION_MOON, ORION_HEARTS, VLAD_STAKE, IONIOI_FIELD, GOD_HAND_REVIVE, ARCUEID_MOON_FIELD, CIEL_SCRIPTURE, ASTOLFO_HORN, ASTOLFO_BOOK, JEANNE_BANNER, DEATH_LINES, AOKO_STAR_FIELD, KARNA_SOLAR_GROUND, GENSAI_MOON_FIELD, YEW_TREE, EA_PRESSURE, VAULT_CANOPY, EXCALIBUR_CHARGE, CALADBOLG_BLAST, KARNA_SOLAR_IMPACT;

    private static final VfxKind[] VALUES = values();

    public static VfxKind byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : FLARE;
    }
}
