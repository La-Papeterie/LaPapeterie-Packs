#version 330 compatibility
// Dernière passe : halo, exposition, tonemapping ACES, couleurs plus riches, vignette
uniform sampler2D colortex0;
uniform sampler2D colortex4;
in vec2 texcoord;
const int RGBA16F = 1;
const int colortex0Format = RGBA16F;
const int colortex4Format = RGBA16F;
layout(location = 0) out vec4 outColor;

vec3 aces(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

void main() {
    vec3 col = texture(colortex0, texcoord).rgb;
    col += texture(colortex4, texcoord).rgb * 0.9;
    col *= 1.05;
    col = aces(col);
    float l = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(l), col, 1.22);                        // couleurs ressorties
    col = col * vec3(1.02, 1.0, 0.97);                    // chaleur légère
    vec2 q = texcoord - 0.5;
    col *= 1.0 - dot(q, q) * 0.55;                        // vignette
    col = pow(col, vec3(1.0 / 2.2));
    outColor = vec4(col, 1.0);
}
