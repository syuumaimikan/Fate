package com.grailwar.vfx;

/**
 * Client effect kinds. Field usage (see {@link Vfx}):
 * <pre>
 * CIRCLE      pos=center dir=normal a=radius b=spin(deg/t) c=rise(blk/t) d=fadeIn  entity=follow variant=texture
 * BEAM        pos=start dir=end-start a=width b=growTicks c=scroll d=spiral variant=0 holy 1 rupture 2 laser 3 crimson
 * SHOCKWAVE   pos dir=normal a=radius b=thickness variant 0 ring 1 ring+debris
 * SLASH       pos dir=planeNormal a=radius b=arcDeg c=startDeg d=thickness color2=core entity=follow
 * DOME        pos a=radius entity=follow variant 0 hex 1 blood
 * PILLAR      pos=base a=radius b=height
 * FLASH       pos a=intensity b=range
 * SHAKE       pos a=intensity b=range
 * LIGHTNING   pos=from dir=to-from a=width b=jag variant=branches
 * NP_TITLE    pos b=range text=key color color2
 * CINEMATIC   pos b=range (letterbox)
 * GATHER      pos a=radius b=density entity=follow variant=particle
 * BURST       pos a=speed b=count c=size variant=particle duration=life
 * CHAIN       pos=from entity=target
 * SCREEN_CRACK pos b=range
 * GROUND_CRACK pos a=radius
 * CHANT       text=key prefix, a=lines
 * SPIRAL      pos dir=axis a=radius b=turns variant=particle
 * FLARE       pos a=size entity=follow
 * AURA        entity a=radius variant=particle
 * SPIKE       pos=base dir=axis a=radius b=height c=riseTicks color=rock tint color2=vein glow (alpha 0 = none)
 * </pre>
 */
public enum VfxKind {
    CIRCLE, BEAM, SHOCKWAVE, SLASH, DOME, PILLAR, FLASH, SHAKE, LIGHTNING, NP_TITLE, CINEMATIC, GATHER, BURST,
    CHAIN, SCREEN_CRACK, GROUND_CRACK, CHANT, SPIRAL, FLARE, AURA, SPIKE, SHIELD, PETAL, CLOUD, RUPTURE, SPARK;

    private static final VfxKind[] VALUES = values();

    public static VfxKind byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : FLARE;
    }
}
