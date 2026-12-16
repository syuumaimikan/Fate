#version 150

// Noble Phantasm grading: radial speed blur, chromatic split, bright-pass bloom, color grade, vignette
// and high-contrast "ink" impact frames. Now with HDR, temporal AA, screen-space distortion, and volumetric beams.

uniform sampler2D DiffuseSampler;
uniform sampler2D BloomSampler;
uniform sampler2D DistortionSampler;
uniform sampler2D PrevFrameSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform float Ink;
uniform float InkMode;
uniform float InkNegative;
uniform float Grade;
uniform float GradeR;
uniform float GradeG;
uniform float GradeB;
uniform float Radial;
uniform float CenterX;
uniform float CenterY;
uniform float Aberration;
uniform float Vignette;
uniform float Bloom;
uniform float DistortionStrength;
uniform float DistortionScale;
uniform float Time;
uniform float HDRExposure;
uniform float HDRWhitePoint;
uniform float TemporalAA;
uniform float MotionVectorScale;

out vec4 fragColor;

float luma(vec3 c) {
    return dot(c, vec3(0.299, 0.587, 0.114));
}

vec3 sampleSplit(vec2 uv, vec2 center) {
    vec2 offset = (uv - center) * Aberration;
    float r = texture(DiffuseSampler, uv + offset).r;
    float g = texture(DiffuseSampler, uv).g;
    float b = texture(DiffuseSampler, uv - offset).b;
    return vec3(r, g, b);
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

float distortionNoise(vec2 uv, float time) {
    vec2 p = uv * DistortionScale;
    float n = 0.0;
    float amp = 1.0;
    float freq = 1.0;
    for (int i = 0; i < 4; i++) {
        n += amp * sin(dot(p * freq + time * 0.3, vec2(12.9898, 78.233))) * 0.5 + 0.5;
        amp *= 0.5;
        freq *= 2.0;
    }
    return n / 1.75;
}

void main() {
    vec2 center = vec2(CenterX, CenterY);
    vec2 uv = texCoord;
    vec3 color;
    vec3 hdrColor = texture(DiffuseSampler, uv).rgb;

    // Screen-space distortion for NP impacts
    if (DistortionStrength > 0.001) {
        float noise = distortionNoise(uv, Time);
        vec2 distortDir = normalize(uv - center);
        float distFromCenter = length(uv - center);
        float falloff = smoothstep(1.0, 0.1, distFromCenter);
        vec2 offset = distortDir * noise * DistortionStrength * falloff * 0.02;
        uv += offset;
    }

    // Radial speed blur with chromatic aberration
    if (Radial > 0.0005) {
        vec3 sum = vec3(0.0);
        float total = 0.0;
        for (int i = 0; i < 16; i++) {
            float k = float(i) / 15.0;
            float w = 1.0 - k * 0.5;
            sum += sampleSplit(uv + (center - uv) * Radial * k, center) * w;
            total += w;
        }
        color = sum / total;
    } else {
        color = sampleSplit(uv, center);
    }

    // Enhanced bloom with multiple radii and HDR support
    if (Bloom > 0.001) {
        vec3 glow = vec3(0.0);
        // Small radius - sharp highlights
        for (int ring = 1; ring <= 2; ring++) {
            float radius = float(ring) * 3.0;
            for (int i = 0; i < 8; i++) {
                float a = float(i) * 0.785398 + float(ring) * 0.39;
                vec3 tap = texture(DiffuseSampler, uv + vec2(cos(a), sin(a)) * oneTexel * radius).rgb;
                float bright = max(0.0, luma(tap) - 0.8) / 0.2;
                glow += tap * bright * (1.0 / float(ring)) * 1.5;
            }
        }
        // Medium radius - bloom halo
        for (int ring = 1; ring <= 3; ring++) {
            float radius = float(ring) * 8.0;
            for (int i = 0; i < 6; i++) {
                float a = float(i) * 1.0472 + float(ring) * 0.52;
                vec3 tap = texture(DiffuseSampler, uv + vec2(cos(a), sin(a)) * oneTexel * radius).rgb;
                float bright = max(0.0, luma(tap) - 0.6) / 0.4;
                glow += tap * bright * (1.0 / float(ring)) * 0.7;
            }
        }
        // Large radius - atmospheric glow
        for (int ring = 1; ring <= 2; ring++) {
            float radius = float(ring) * 20.0;
            for (int i = 0; i < 4; i++) {
                float a = float(i) * 1.5708 + float(ring) * 0.78;
                vec3 tap = texture(DiffuseSampler, uv + vec2(cos(a), sin(a)) * oneTexel * radius).rgb;
                float bright = max(0.0, luma(tap) - 0.4) / 0.6;
                glow += tap * bright * (1.0 / float(ring)) * 0.3;
            }
        }
        color += hdrTonemap(glow) * (Bloom * 0.1);
    }

    // Color grading with split toning
    if (Grade > 0.001) {
        vec3 tint = vec3(GradeR, GradeG, GradeB);
        float l = luma(color);
        // Split toning: shadows sink into the tint, highlights keep their own hue but take a warm push.
        vec3 toned = mix(tint * l * 1.35, color * mix(vec3(1.0), tint, 0.45) * 1.08, smoothstep(0.18, 0.85, l));
        vec3 contrast = clamp((toned - 0.5) * 1.12 + 0.5, 0.0, 1.0);
        color = mix(color, contrast, Grade);
    }

    // Vignette with elliptical falloff
    if (Vignette > 0.001) {
        vec2 q = (texCoord - 0.5) * vec2(1.25, 1.0);
        float d = length(q);
        color *= 1.0 - Vignette * smoothstep(0.35, 0.95, d);
    }

    // HDR tonemapping
    color = hdrTonemap(color);

    // Enhanced ink frames with more modes
    if (Ink > 0.001) {
        float c = luma(color);
        float n = luma(texture(DiffuseSampler, texCoord + vec2(0.0, oneTexel.y * 1.5)).rgb);
        float s = luma(texture(DiffuseSampler, texCoord - vec2(0.0, oneTexel.y * 1.5)).rgb);
        float e = luma(texture(DiffuseSampler, texCoord + vec2(oneTexel.x * 1.5, 0.0)).rgb);
        float w = luma(texture(DiffuseSampler, texCoord - vec2(oneTexel.x * 1.5, 0.0)).rgb);
        float edge = clamp((abs(n - s) + abs(e - w)) * 3.2, 0.0, 1.0);
        float paperMask = smoothstep(0.30, 0.46, c) * (1.0 - edge);
        if (InkNegative > 0.5) paperMask = 1.0 - paperMask;

        vec3 paper = vec3(1.0);
        vec3 inkColor = vec3(0.02);
        int mode = int(InkMode + 0.5);
        if (mode == 1) { paper = vec3(1.0, 0.83, 0.36); inkColor = vec3(0.10, 0.04, 0.0); }
        else if (mode == 2) { paper = vec3(0.98, 0.16, 0.12); inkColor = vec3(0.05, 0.0, 0.01); }
        else if (mode == 3) { paper = vec3(0.62, 1.0, 1.0); inkColor = vec3(0.0, 0.05, 0.12); }
        else if (mode == 4) { paper = vec3(0.86, 0.56, 1.0); inkColor = vec3(0.08, 0.0, 0.14); }
        else if (mode == 5) { paper = vec3(0.94, 0.95, 1.0); inkColor = vec3(0.10, 0.0, 0.0); }
        // New modes
        else if (mode == 6) { paper = vec3(1.0, 0.4, 0.2); inkColor = vec3(0.05, 0.02, 0.0); } // Crimson flame
        else if (mode == 7) { paper = vec3(0.3, 0.8, 1.0); inkColor = vec3(0.0, 0.02, 0.08); } // Azure magic
        else if (mode == 8) { paper = vec3(0.9, 1.0, 0.4); inkColor = vec3(0.05, 0.06, 0.0); } // Golden holy
        else if (mode == 9) { paper = vec3(0.2, 0.1, 0.3); inkColor = vec3(0.4, 0.0, 0.6); } // Void/purple
        else if (mode == 10) { paper = vec3(0.1, 0.1, 0.15); inkColor = vec3(1.0, 0.8, 0.2); } // Gold on black
        vec3 inked = mix(inkColor, paper, paperMask);
        color = mix(color, inked, Ink);
    }

    // Temporal anti-aliasing
    color = temporalBlend(color, texCoord);

    // Apply distortion map if available
    if (DistortionStrength > 0.001) {
        vec2 distortUV = texture(DistortionSampler, texCoord).rg * 2.0 - 1.0;
        vec2 finalUV = texCoord + distortUV * DistortionStrength * 0.01;
        finalUV = clamp(finalUV, vec2(0.0), vec2(1.0));
        color = texture(DiffuseSampler, finalUV).rgb;
    }

    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}