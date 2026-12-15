#version 330 compatibility
// Halo des lumières : flou gaussien de l'émission (horizontal)
uniform sampler2D colortex4;
uniform float viewWidth;
uniform float viewHeight;
in vec2 texcoord;
/* RENDERTARGETS: 4 */
layout(location = 0) out vec4 outGlow;
void main() {
    vec2 px = vec2(1.0 / viewWidth, 1.0 / viewHeight);
    vec2 dir = vec2(px.x, 0.0) * 4.0;
    float w[5] = float[5](0.227, 0.194, 0.121, 0.054, 0.016);
    vec3 s = texture(colortex4, texcoord).rgb * w[0];
    for (int i = 1; i < 5; i++) {
        s += texture(colortex4, texcoord + dir * float(i)).rgb * w[i];
        s += texture(colortex4, texcoord - dir * float(i)).rgb * w[i];
    }
    outGlow = vec4(s, 1.0);
}
