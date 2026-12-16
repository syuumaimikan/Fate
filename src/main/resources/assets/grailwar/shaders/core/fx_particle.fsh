#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform sampler2D NoiseSampler;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float ParticleType;
uniform float ParticleAge;
uniform float ParticleLife;
uniform float ParticleSize;
uniform float Time;

in float vertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

// Grail War FX particles: premultiplied bilinear sampling inside the (nearest-filtered) particle atlas, and no hard
// alpha < 0.1 cutoff, so big soft puffs and glows fade out smoothly instead of showing a stepped, pixelated rim.
vec4 sampleSmooth(vec2 uv) {
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 p = uv * size - 0.5;
    vec2 f = fract(p);
    vec2 base = (floor(p) + 0.5) / size;
    vec2 dx = vec2(1.0 / size.x, 0.0);
    vec2 dy = vec2(0.0, 1.0 / size.y);
    vec4 a = texture(Sampler0, base);
    vec4 b = texture(Sampler0, base + dx);
    vec4 c = texture(Sampler0, base + dy);
    vec4 d = texture(Sampler0, base + dx + dy);
    a.rgb *= a.a; b.rgb *= b.a; c.rgb *= c.a; d.rgb *= d.a;
    vec4 m = mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
    m.rgb /= max(m.a, 0.0001);
    return m;
}

float noise(vec2 uv, float time) {
    vec2 p = uv * 8.0 + time * 0.5;
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

vec3 particleColor(float type, float age, float life, vec3 baseColor) {
    float t = age / max(life, 0.001);
    int ptype = int(type + 0.5);

    // Type 0: Magic particles (sparkles, runes)
    if (ptype == 0) {
        vec3 start = vec3(1.0, 0.9, 0.6);
        vec3 mid = vec3(0.6, 0.3, 1.0);
        vec3 end = vec3(0.1, 0.0, 0.3);
        if (t < 0.3) return mix(start, mid, t / 0.3);
        else if (t < 0.7) return mix(mid, end, (t - 0.3) / 0.4);
        return end * (1.0 - (t - 0.7) / 0.3);
    }
    // Type 1: Physical particles (slash, impact)
    else if (ptype == 1) {
        vec3 start = vec3(1.0, 0.95, 0.8);
        vec3 mid = vec3(0.8, 0.6, 0.4);
        vec3 end = vec3(0.3, 0.2, 0.15);
        if (t < 0.2) return mix(start, mid, t / 0.2);
        else if (t < 0.6) return mix(mid, end, (t - 0.2) / 0.4);
        return end * (1.0 - (t - 0.6) / 0.4);
    }
    // Type 2: Conceptual particles (void, curse, noble phantasm)
    else if (ptype == 2) {
        vec3 start = vec3(0.8, 0.2, 1.0);
        vec3 mid = vec3(0.4, 0.0, 0.6);
        vec3 end = vec3(0.1, 0.0, 0.2);
        if (t < 0.4) return mix(start, mid, t / 0.4);
        return mix(mid, end, (t - 0.4) / 0.6);
    }
    // Type 3: Fire/flame particles
    else if (ptype == 3) {
        vec3 start = vec3(1.0, 0.6, 0.1);
        vec3 mid = vec3(1.0, 0.3, 0.0);
        vec3 end = vec3(0.6, 0.1, 0.0);
        if (t < 0.3) return mix(start, mid, t / 0.3);
        else if (t < 0.7) return mix(mid, end, (t - 0.3) / 0.4);
        return end * (1.0 - (t - 0.7) / 0.3);
    }
    // Type 4: Holy/divine particles
    else if (ptype == 4) {
        vec3 start = vec3(1.0, 1.0, 0.8);
        vec3 mid = vec3(0.9, 0.8, 0.4);
        vec3 end = vec3(0.5, 0.4, 0.1);
        if (t < 0.5) return mix(start, mid, t / 0.5);
        return mix(mid, end, (t - 0.5) / 0.5);
    }
    // Type 5: Ice/cryo particles
    else if (ptype == 5) {
        vec3 start = vec3(0.6, 0.9, 1.0);
        vec3 mid = vec3(0.3, 0.6, 0.9);
        vec3 end = vec3(0.1, 0.3, 0.6);
        if (t < 0.4) return mix(start, mid, t / 0.4);
        return mix(mid, end, (t - 0.4) / 0.6);
    }
    // Type 6: Lightning/electric particles
    else if (ptype == 6) {
        vec3 start = vec3(0.9, 0.9, 1.0);
        vec3 mid = vec3(0.5, 0.3, 1.0);
        vec3 end = vec3(0.1, 0.05, 0.4);
        if (t < 0.2) return mix(start, mid, t / 0.2);
        else if (t < 0.5) return mix(mid, end, (t - 0.2) / 0.3);
        return end * (1.0 - (t - 0.5) / 0.5);
    }
    // Type 7: Wind/air particles
    else if (ptype == 7) {
        vec3 start = vec3(0.8, 1.0, 0.9);
        vec3 mid = vec3(0.5, 0.8, 0.7);
        vec3 end = vec3(0.2, 0.5, 0.4);
        if (t < 0.5) return mix(start, mid, t / 0.5);
        return mix(mid, end, (t - 0.5) / 0.5);
    }

    return baseColor;
}

void main() {
    vec4 color = sampleSmooth(texCoord0) * vertexColor * ColorModulator;

    // Apply particle-type-specific coloring
    if (ParticleType >= 0.0 && ParticleLife > 0.0) {
        vec3 base = color.rgb / max(color.a, 0.0001);
        vec3 typed = particleColor(ParticleType, ParticleAge, ParticleLife, base);
        color.rgb = typed * color.a;
    }

    // Add subtle noise for organic feel
    float n = noise(texCoord0 * 16.0, Time);
    color.a *= 0.95 + n * 0.1;

    if (color.a < 0.004) {
        discard;
    }
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}