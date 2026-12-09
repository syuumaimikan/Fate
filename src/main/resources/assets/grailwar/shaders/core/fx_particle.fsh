#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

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

void main() {
    vec4 color = sampleSmooth(texCoord0) * vertexColor * ColorModulator;
    if (color.a < 0.004) {
        discard;
    }
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
