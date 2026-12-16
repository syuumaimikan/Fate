#version 150

// Separable gaussian with variable kernel size and quality.
// Supports both standard and high-quality modes for bloom and other effects.

uniform sampler2D DiffuseSampler;
uniform vec2 BlurDir;
uniform float BlurRadius;
uniform float Quality;
uniform int KernelSize;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

void main() {
    float radius = max(BlurRadius, 1.0);
    int taps = max(KernelSize, 9);
    if (taps % 2 == 0) taps++; // Ensure odd number

    // Gaussian weights
    float sigma = radius * 0.5;
    float twoSigmaSq = 2.0 * sigma * sigma;
    float sum = 0.0;
    float weights[33];

    for (int i = 0; i < 33; i++) {
        float x = float(i - 16);
        weights[i] = exp(-x * x / twoSigmaSq);
        sum += weights[i];
    }

    // Normalize
    for (int i = 0; i < 33; i++) {
        weights[i] /= sum;
    }

    vec2 dir = oneTexel * BlurDir * radius;
    vec3 color = texture(DiffuseSampler, texCoord).rgb * weights[16];
    int half = taps / 2;

    for (int i = 1; i <= half; i++) {
        float w = weights[16 + i];
        if (w < 0.001) break;
        color += texture(DiffuseSampler, texCoord + dir * float(i)).rgb * w;
        color += texture(DiffuseSampler, texCoord - dir * float(i)).rgb * w;
    }

    // High quality mode: additional samples with jitter for temporal stability
    if (Quality > 0.5) {
        vec2 jitter = vec2(0.5, 0.5) * oneTexel;
        vec3 colorJ = texture(DiffuseSampler, texCoord + jitter).rgb * weights[16];
        for (int i = 1; i <= half; i++) {
            float w = weights[16 + i];
            if (w < 0.001) break;
            colorJ += texture(DiffuseSampler, texCoord + dir * float(i) + jitter).rgb * w;
            colorJ += texture(DiffuseSampler, texCoord - dir * float(i) + jitter).rgb * w;
        }
        color = mix(color, colorJ, Quality - 0.5);
    }

    fragColor = vec4(color, 1.0);
}