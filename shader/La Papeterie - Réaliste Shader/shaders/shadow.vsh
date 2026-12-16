#version 330 compatibility
out vec2 texcoord;
void main() {
    gl_Position = ftransform();
    float d = length(gl_Position.xy) * 0.9 + 0.1;
    gl_Position.xy /= d;
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
}
