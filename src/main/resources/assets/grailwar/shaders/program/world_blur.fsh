#version 150

// Separable gaussian, nine taps along BlurDir (in texels; wider steps on the second round).

uniform sampler2D DiffuseSampler;
uniform vec2 BlurDir;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

void main() {
    const float w0 = 0.2270270;
    const float w1 = 0.1945946;
    const float w2 = 0.1216216;
    const float w3 = 0.0540540;
    const float w4 = 0.0162162;
    vec2 dir = oneTexel * BlurDir * 1.5;
    vec3 sum = texture(DiffuseSampler, texCoord).rgb * w0;
    sum += (texture(DiffuseSampler, texCoord + dir).rgb + texture(DiffuseSampler, texCoord - dir).rgb) * w1;
    sum += (texture(DiffuseSampler, texCoord + dir * 2.0).rgb + texture(DiffuseSampler, texCoord - dir * 2.0).rgb) * w2;
    sum += (texture(DiffuseSampler, texCoord + dir * 3.0).rgb + texture(DiffuseSampler, texCoord - dir * 3.0).rgb) * w3;
    sum += (texture(DiffuseSampler, texCoord + dir * 4.0).rgb + texture(DiffuseSampler, texCoord - dir * 4.0).rgb) * w4;
    fragColor = vec4(sum, 1.0);
}
