#version 150

// Bright pass for the world shader: keeps what is near white, so lamps, fire, lava, glowing
// particles and sunlit snow bleed light into their surroundings. The sky glows less than the
// things standing in it, or a bright day would wash out entirely.
// Now with HDR threshold and color-aware bright detection.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform float Threshold;
uniform float HDRThreshold;
uniform float ColorBleed;
uniform float SaturationBoost;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
    float sky = step(0.99999, texture(DepthSampler, texCoord).r);

    // Saturated lights (a lantern's orange, a craft's blue) count as bright even below white
    float chroma = max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b));
    float sat = chroma / max(l, 0.001);

    // HDR-aware threshold: brighter pixels need less luminance to bloom
    float effectiveThreshold = mix(Threshold, HDRThreshold, smoothstep(1.0, 3.0, l));

    float k = smoothstep(effectiveThreshold, 1.0, l + chroma * ColorBleed + sat * SaturationBoost) * mix(1.0, 0.3, sky);
    fragColor = vec4(c * k, 1.0);
}