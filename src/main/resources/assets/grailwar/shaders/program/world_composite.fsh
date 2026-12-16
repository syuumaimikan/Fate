#version 150

// The Grail War world shader. On top of the plain world it adds:
//  - bloom from the bright pass, so lamps, fire and crafts glow;
//  - light shafts, marched across the screen toward the sun (or, fainter and colder, the moon),
//    lit only where the open sky shows through, so trees and roofs cut the beams;
//  - a haze that thickens with distance in the colour of the horizon;
//  - a grade that follows the time of day: clear and a little warm by day, gold at dusk, and the
//    deep blue of a moonlit night, with the shadows lifted toward indigo;
//  - a soft S-curve for contrast and a light vignette.
//  - HDR tonemapping, temporal AA, and enhanced atmospheric effects

uniform sampler2D DiffuseSampler;
uniform sampler2D BloomSampler;
uniform sampler2D DepthSampler;
uniform sampler2D PrevFrameSampler;

uniform vec2 InSize;
uniform float Strength;
uniform float BloomAmount;
uniform float RaysAmount;
uniform float SunX;
uniform float SunY;
uniform float RayR;
uniform float RayG;
uniform float RayB;
uniform float Day;
uniform float Sunset;
uniform float Night;
uniform float Haze;
uniform float FogR;
uniform float FogG;
uniform float FogB;
uniform float Near;
uniform float Far;
uniform float HDRExposure;
uniform float HDRWhitePoint;
uniform float TemporalAA;
uniform float Time;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

float linearDepth(float d) {
    float z = d * 2.0 - 1.0;
    return (2.0 * Near * Far) / (Far + Near - z * (Far - Near));
}

vec3 acesFilm(vec3 x) {
    float a = 2.51;
    float b = 0.03;
    float c = 2.43;
    float d = 0.59;
    float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

vec3 reinhard(vec3 x, float whitePoint) {
    return (x * (1.0 + x / (whitePoint * whitePoint))) / (1.0 + x);
}

vec3 hdrTonemap(vec3 color) {
    color *= HDRExposure;
    if (HDRWhitePoint > 0.0) {
        color = reinhard(color, HDRWhitePoint);
    } else {
        color = acesFilm(color);
    }
    return color;
}

vec3 temporalBlend(vec3 current, vec2 uv) {
    if (TemporalAA < 0.001) return current;
    vec3 prev = texture(PrevFrameSampler, uv).rgb;
    float diff = length(current - prev);
    float weight = smoothstep(0.02, 0.1, diff);
    return mix(prev, current, weight * TemporalAA);
}

float noise(vec2 uv, float time) {
    vec2 p = uv * 16.0 + time * 0.3;
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

void main() {
    vec2 uv = texCoord;
    vec3 c = texture(DiffuseSampler, uv).rgb;
    float depth = texture(DepthSampler, uv).r;
    bool sky = depth >= 0.99999;

    // Haze: far terrain fades toward the colour of the horizon
    if (!sky && Haze > 0.0) {
        float dist = linearDepth(depth);
        float h = smoothstep(Far * 0.12, Far * 0.85, dist) * Haze;
        c = mix(c, vec3(FogR, FogG, FogB), h);
    }

    // Light shafts: the glow round the sun (or moon) is smeared outward across the screen, and only
    // where the open sky shows it, so leaves, roofs and towers cut it into beams
    if (RaysAmount > 0.001) {
        vec2 sun = vec2(SunX, SunY);
        vec2 aspect = vec2(InSize.x / InSize.y, 1.0);
        vec2 delta = (sun - uv) / 64.0;
        vec2 p = uv;
        float decay = 1.0;
        float light = 0.0;
        for (int i = 0; i < 64; i++) {
            p += delta;
            if (p.x < 0.0 || p.x > 1.0 || p.y < 0.0 || p.y > 1.0) break;
            float open = step(0.99999, texture(DepthSampler, p).r);
            float glow = exp(-length((p - sun) * aspect) * 9.0);
            // Add subtle noise to light shafts for organic feel
            float n = noise(p * 32.0, Time);
            glow *= 0.85 + n * 0.3;
            light += open * glow * decay;
            decay *= 0.975;
        }
        light /= 64.0;
        float dist = length((uv - sun) * aspect);
        // What stands in front of the beams catches less of them than the air around it
        float here = sky ? 1.0 : 0.6;
        c += vec3(RayR, RayG, RayB) * light * RaysAmount * 2.4 * exp(-dist * 1.2) * here;
    }

    // Bloom
    c += texture(BloomSampler, uv).rgb * BloomAmount;

    // Grade by the time of day
    float s = Strength;
    float l = dot(c, LUMA);
    // The night's blue lies on what moonlight alone touches; lamp-lit things keep their warmth
    float lit = smoothstep(0.22, 0.6, l);
    float moonlit = Night * (1.0 - lit);
    float sat = 1.0 + 0.14 * Day * s + 0.1 * Sunset * s - 0.25 * moonlit * s;
    c = mix(vec3(l), c, sat);
    c *= mix(vec3(1.0), vec3(1.10, 0.97, 0.82), Sunset * 0.75 * s);
    c *= mix(vec3(1.0), vec3(0.78, 0.89, 1.18), moonlit * 0.9 * s);
    c *= mix(vec3(1.0), vec3(1.07, 1.0, 0.9), Night * lit * 0.8 * s);
    // Lift the shadows toward indigo at night, toward a faint warmth by day
    float shadow = 1.0 - smoothstep(0.0, 0.45, l);
    c += shadow * (vec3(0.010, 0.016, 0.050) * Night + vec3(0.012, 0.008, 0.0) * Day) * s;
    // Gentle S-curve
    vec3 curve = c * c * (3.0 - 2.0 * c);
    c = mix(c, clamp(curve, 0.0, 1.0), (0.3 - 0.16 * Night) * s);
    // Vignette with subtle noise
    vec2 q = uv - 0.5;
    float vig = smoothstep(0.95, 0.25, length(q * vec2(1.0, 0.8)) * 1.15);
    float vn = noise(uv * 128.0, Time);
    c *= mix(1.0, vig, (0.38 + vn * 0.02) * s);

    // HDR tonemapping
    c = hdrTonemap(c);

    // Temporal anti-aliasing
    c = temporalBlend(c, uv);

    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}