#version 150

// Noble Phantasm grading: radial speed blur, chromatic split, bright-pass bloom, color grade, vignette
// and high-contrast "ink" impact frames.

uniform sampler2D DiffuseSampler;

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

void main() {
    vec2 center = vec2(CenterX, CenterY);
    vec2 uv = texCoord;
    vec3 color;

    if (Radial > 0.0005) {
        vec3 sum = vec3(0.0);
        float total = 0.0;
        for (int i = 0; i < 12; i++) {
            float k = float(i) / 11.0;
            float w = 1.0 - k * 0.6;
            sum += sampleSplit(uv + (center - uv) * Radial * k, center) * w;
            total += w;
        }
        color = sum / total;
    } else {
        color = sampleSplit(uv, center);
    }

    if (Bloom > 0.001) {
        vec3 glow = vec3(0.0);
        for (int ring = 1; ring <= 3; ring++) {
            float radius = float(ring) * 5.0;
            for (int i = 0; i < 8; i++) {
                float a = float(i) * 0.785398 + float(ring) * 0.39;
                vec3 tap = texture(DiffuseSampler, uv + vec2(cos(a), sin(a)) * oneTexel * radius).rgb;
                float bright = max(0.0, luma(tap) - 0.72) / 0.28;
                glow += tap * bright * (1.0 / float(ring));
            }
        }
        color += glow * (Bloom * 0.085);
    }

    if (Grade > 0.001) {
        vec3 tint = vec3(GradeR, GradeG, GradeB);
        float l = luma(color);
        // Split toning: shadows sink into the tint, highlights keep their own hue but take a warm push.
        vec3 toned = mix(tint * l * 1.35, color * mix(vec3(1.0), tint, 0.45) * 1.08, smoothstep(0.18, 0.85, l));
        vec3 contrast = clamp((toned - 0.5) * 1.12 + 0.5, 0.0, 1.0);
        color = mix(color, contrast, Grade);
    }

    if (Vignette > 0.001) {
        float d = length((texCoord - 0.5) * vec2(1.25, 1.0));
        color *= 1.0 - Vignette * smoothstep(0.35, 0.95, d);
    }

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
        vec3 inked = mix(inkColor, paper, paperMask);
        color = mix(color, inked, Ink);
    }

    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
