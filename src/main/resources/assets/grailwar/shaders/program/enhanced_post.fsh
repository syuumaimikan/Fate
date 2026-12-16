#version 150

// Enhanced post-processing shader for cinematic effects
// Lens flares, depth of field, motion blur, improved bloom, color grading LUT support

uniform sampler2D DiffuseSampler;
uniform sampler2D BloomSampler;
uniform sampler2D DepthSampler;
uniform sampler2D NormalSampler;
uniform sampler2D PrevFrameSampler;
uniform sampler2D VelocitySampler;
uniform sampler2D LUTSampler; // Color grading LUT

uniform vec2 InSize;
uniform vec2 oneTexel;

in vec2 texCoord;

uniform float Time;
uniform float HDRExposure;
uniform float HDRWhitePoint;
uniform float BloomStrength;
uniform float LensFlareStrength;
uniform float DoFStrength;
uniform float DoFFocusDist;
uniform float DoFFarPlane;
uniform float MotionBlurStrength;
uniform float ChromaticAberration;
uniform float VignetteStrength;
uniform float FilmGrainStrength;
uniform float ColorGradeStrength;
uniform int LUTEnabled;
uniform float SunX;
uniform float SunY;
uniform float SunIntensity;

out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

float linearDepth(float d, float near, float far) {
    float z = d * 2.0 - 1.0;
    return (2.0 * near * far) / (far + near - z * (far - near));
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

vec3 applyLUT(vec3 color) {
    if (LUTEnabled == 0) return color;
    // 3D LUT lookup
    float sliceSize = 1.0 / 16.0;
    float sliceInnerSize = sliceSize * 15.0 / 16.0;
    vec3 uvw = color * 15.0 / 16.0 + 0.5 / 16.0;
    float sliceZ = floor(uvw.z * 16.0);
    float sliceZNext = min(sliceZ + 1.0, 15.0);
    float zWeight = fract(uvw.z * 16.0);

    vec2 sliceUV1 = vec2(
        (uvw.x + sliceZ * sliceSize) * sliceInnerSize + 0.5 * (1.0 - sliceInnerSize),
        uvw.y * sliceInnerSize + 0.5 * (1.0 - sliceInnerSize)
    );
    vec2 sliceUV2 = vec2(
        (uvw.x + sliceZNext * sliceSize) * sliceInnerSize + 0.5 * (1.0 - sliceInnerSize),
        uvw.y * sliceInnerSize + 0.5 * (1.0 - sliceInnerSize)
    );

    vec3 lut1 = texture(LUTSampler, sliceUV1).rgb;
    vec3 lut2 = texture(LUTSampler, sliceUV2).rgb;
    return mix(lut1, lut2, zWeight);
}

vec3 bloomFilter(vec3 color) {
    float l = dot(color, LUMA);
    return max(vec3(0.0), color - vec3(0.8)) * smoothstep(0.8, 1.0, l);
}

float noise(vec2 uv, float time) {
    vec2 p = uv * 16.0 + time * 0.3;
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

vec3 lensFlare(vec2 uv, vec2 sunPos, float intensity) {
    vec2 center = vec2(0.5);
    vec2 toSun = sunPos - center;
    vec2 fromSun = center - sunPos;
    float distToSun = length(toSun);

    if (distToSun > 0.8) return vec3(0.0);

    vec3 flare = vec3(0.0);
    float flareStrength = intensity * (1.0 - distToSun / 0.8);

    // Main flare rings
    for (int i = 1; i <= 8; i++) {
        float ringPos = float(i) / 9.0;
        vec2 ringCenter = center + fromSun * ringPos;
        float ringDist = length(uv - ringCenter);
        float ringSize = 0.08 * (1.0 + ringPos * 0.5);
        float ringAlpha = smoothstep(ringSize, ringSize * 0.3, ringDist) * (0.15 / float(i));

        vec3 ringColor = mix(
            vec3(1.0, 0.9, 0.7),
            vec3(1.0, 0.5, 0.2),
            ringPos
        );
        flare += ringColor * ringAlpha * flareStrength;
    }

    // Anamorphic streak
    float streakDist = abs(dot(uv - center, normalize(vec2(-toSun.y, toSun.x))));
    float streakAlpha = smoothstep(0.02, 0.001, streakDist) * 0.3 * flareStrength;
    flare += vec3(1.0, 0.8, 0.4) * streakAlpha;

    // Chromatic separation on flare
    float chr = ChromaticAberration * 0.5;
    flare.r *= 1.0 + chr;
    flare.g *= 1.0;
    flare.b *= 1.0 - chr;

    return flare;
}

vec3 depthOfField(vec2 uv, float depth, float focusDist, float farPlane) {
    float coc = abs(depth - focusDist) / farPlane;
    if (coc < 0.01) return texture(DiffuseSampler, uv).rgb;

    vec3 sum = vec3(0.0);
    float total = 0.0;
    float sampleRadius = coc * 8.0 * DoFStrength;

    for (int i = 0; i < 12; i++) {
        float angle = float(i) * 0.523599; // 30 degrees
        vec2 offset = vec2(cos(angle), sin(angle)) * sampleRadius * (0.5 + 0.5 * float(i % 2));
        vec3 sample = texture(DiffuseSampler, uv + offset * oneTexel).rgb;
        float w = 1.0 - float(i) / 12.0;
        sum += sample * w;
        total += w;
    }

    return sum / total;
}

vec3 motionBlur(vec2 uv, vec2 velocity, float strength) {
    if (length(velocity) < 0.001) return texture(DiffuseSampler, uv).rgb;

    vec3 sum = vec3(0.0);
    float total = 0.0;
    vec2 step = velocity * strength * 0.5;

    for (int i = 0; i < 8; i++) {
        float t = float(i) / 7.0;
        vec2 sampleUV = uv - step * (1.0 - t);
        vec3 sample = texture(DiffuseSampler, sampleUV).rgb;
        float w = 1.0 - abs(t - 0.5) * 2.0;
        sum += sample * w;
        total += w;
    }

    return sum / total;
}

void main() {
    vec2 uv = texCoord;
    vec3 color = texture(DiffuseSampler, uv).rgb;
    float depth = texture(DepthSampler, uv).r;
    vec3 normal = texture(NormalSampler, uv).rgb * 2.0 - 1.0;

    bool sky = depth >= 0.99999;

    // HDR tonemapping first
    color = hdrTonemap(color);

    // Apply LUT color grading
    color = applyLUT(color);

    // Bloom
    if (BloomStrength > 0.001) {
        vec3 bloom = texture(BloomSampler, uv).rgb;
        color += bloom * BloomStrength * 0.5;
    }

    // Lens flares
    if (LensFlareStrength > 0.001 && !sky) {
        vec2 sunPos = vec2(SunX, SunY);
        color += lensFlare(uv, sunPos, LensFlareStrength * SunIntensity);
    }

    // Depth of field
    if (DoFStrength > 0.001 && !sky) {
        color = depthOfField(uv, depth, DoFFocusDist, DoFFarPlane);
    }

    // Motion blur
    if (MotionBlurStrength > 0.001) {
        vec2 velocity = texture(VelocitySampler, uv).rg * 2.0 - 1.0;
        color = motionBlur(uv, velocity, MotionBlurStrength);
    }

    // Chromatic aberration
    if (ChromaticAberration > 0.001) {
        vec2 offset = (uv - vec2(0.5)) * ChromaticAberration * 0.005;
        float r = texture(DiffuseSampler, uv + offset).r;
        float g = texture(DiffuseSampler, uv).g;
        float b = texture(DiffuseSampler, uv - offset).b;
        color = vec3(r, g, b);
    }

    // Vignette
    if (VignetteStrength > 0.001) {
        vec2 q = uv - 0.5;
        float d = length(q * vec2(1.0, 0.75));
        float vig = smoothstep(0.6, 0.95, d);
        color *= mix(1.0, 1.0 - vig, VignetteStrength);
    }

    // Film grain
    if (FilmGrainStrength > 0.001) {
        float grain = noise(uv * 128.0, Time) - 0.5;
        color += grain * FilmGrainStrength * 0.02;
    }

    // Final color grading strength blend
    if (ColorGradeStrength < 1.0) {
        vec3 original = texture(DiffuseSampler, uv).rgb;
        original = hdrTonemap(original);
        color = mix(original, color, ColorGradeStrength);
    }

    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
