#version 150

// Volumetric lighting shader for Noble Phantasm beams and light shafts
// Renders light scattering through participating media with noise-based variation

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform sampler2D NoiseSampler;

uniform vec2 InSize;
uniform float BeamRadius;
uniform float BeamLength;
uniform float BeamIntensity;
uniform vec3 BeamColor;
uniform vec3 BeamColorEnd;
uniform vec3 BeamDirection;
uniform vec2 BeamCenter;
uniform float ScatterDensity;
uniform float NoiseScale;
uniform float Time;
uniform float PhaseG;
uniform float FalloffPower;
uniform int SampleCount;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

float linearDepth(float d, float near, float far) {
    float z = d * 2.0 - 1.0;
    return (2.0 * near * far) / (far + near - z * (far - near));
}

float henyeyGreenstein(float cosTheta, float g) {
    float g2 = g * g;
    float denom = 1.0 + g2 - 2.0 * g * cosTheta;
    return (1.0 - g2) / (denom * sqrt(denom)) * 0.25;
}

float noise3D(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float n = i.x + i.y * 57.0 + i.z * 113.0;
    float r = fract(sin(n) * 43758.5453);
    return mix(
        mix(mix(r, fract(sin(n + 1.0) * 43758.5453), f.x),
            mix(fract(sin(n + 57.0) * 43758.5453), fract(sin(n + 58.0) * 43758.5453), f.x), f.y),
        mix(mix(fract(sin(n + 113.0) * 43758.5453), fract(sin(n + 114.0) * 43758.5453), f.x),
            mix(fract(sin(n + 170.0) * 43758.5453), fract(sin(n + 171.0) * 43758.5453), f.x), f.y), f.z);
}

float fbm(vec3 p, int octaves) {
    float sum = 0.0;
    float amp = 1.0;
    float freq = 1.0;
    for (int i = 0; i < octaves; i++) {
        sum += amp * noise3D(p * freq);
        amp *= 0.5;
        freq *= 2.0;
    }
    return sum;
}

void main() {
    vec2 uv = texCoord;
    vec3 c = texture(DiffuseSampler, uv).rgb;
    float depth = texture(DepthSampler, uv).r;
    bool sky = depth >= 0.99999;

    if (sky) {
        fragColor = vec4(c, 1.0);
        return;
    }

    // Calculate view ray
    vec2 ndc = uv * 2.0 - 1.0;
    ndc.y *= -1.0;
    vec3 rayDir = normalize(vec3(ndc, 1.0));
    rayDir = normalize(vec3(BeamDirection.x, BeamDirection.y, BeamDirection.z));

    // Beam center in screen space
    vec2 toCenter = BeamCenter - uv;
    float distToCenter = length(toCenter * vec2(InSize.x / InSize.y, 1.0));

    // Check if pixel is within beam radius at screen center
    if (distToCenter > BeamRadius * 2.0) {
        fragColor = vec4(c, 1.0);
        return;
    }

    // March along the beam
    float near = 0.05;
    float far = 512.0;
    float worldDepth = linearDepth(depth, near, far);

    vec3 beamDir3D = normalize(BeamDirection);
    vec3 viewPos = rayDir * worldDepth;

    // Project view position onto beam axis
    float projDist = dot(viewPos, beamDir3D);
    if (projDist < 0.0 || projDist > BeamLength) {
        fragColor = vec4(c, 1.0);
        return;
    }

    // Distance from beam center line
    vec3 closestPoint = beamDir3D * projDist;
    float perpDist = length(viewPos - closestPoint);

    // Soft beam edge with noise variation
    float beamEdge = smoothstep(BeamRadius, BeamRadius * 0.3, perpDist);
    float noiseOffset = fbm(vec3(uv * NoiseScale, Time * 0.1), 3) * 0.3 + 0.7;
    beamEdge *= noiseOffset;

    if (beamEdge < 0.01) {
        fragColor = vec4(c, 1.0);
        return;
    }

    // Color gradient along beam
    float beamT = projDist / BeamLength;
    vec3 beamColor = mix(BeamColor, BeamColorEnd, beamT);

    // Phase function for scattering
    float cosTheta = dot(normalize(-rayDir), beamDir3D);
    float phase = henyeyGreenstein(cosTheta, PhaseG);

    // Falloff along beam
    float falloff = pow(1.0 - beamT, FalloffPower);

    // Volumetric scattering integral
    float scatter = 0.0;
    int steps = min(SampleCount, 32);
    for (int i = 0; i < steps; i++) {
        float stepT = float(i) / float(steps - 1);
        float sampleDist = projDist * stepT;
        vec3 samplePos = beamDir3D * sampleDist;

        // Noise-based density variation
        float densityNoise = fbm(samplePos * 0.1 + vec3(Time * 0.05), 2) * 0.5 + 0.5;
        float density = ScatterDensity * densityNoise * (1.0 - stepT * 0.5);

        scatter += density * phase * falloff;
    }
    scatter /= float(steps);

    // Add volumetric light to scene
    vec3 volumetric = beamColor * scatter * BeamIntensity * beamEdge;

    // Bloom-like glow at beam edges
    float glowEdge = smoothstep(BeamRadius * 1.5, BeamRadius, perpDist);
    vec3 glow = beamColor * glowEdge * BeamIntensity * 0.3 * noiseOffset;

    c += volumetric + glow;

    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}