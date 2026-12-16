#version 330 compatibility
uniform sampler2D gtexture;
in vec2 texcoord;
const int shadowMapResolution = 2048;
const float shadowDistance = 128.0;
layout(location = 0) out vec4 outColor;
void main() {
    vec4 c = texture(gtexture, texcoord);
    if (c.a < 0.2) discard;
    outColor = c;
}
