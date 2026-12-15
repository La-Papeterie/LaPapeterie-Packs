out vec2 texcoord;
out vec2 lmcoord;
out vec4 glcolor;
out mat3 tbn;
attribute vec4 at_tangent;

void main() {
    gl_Position = ftransform();
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    lmcoord = clamp((lmcoord - 0.0313) * 1.067, 0.0, 1.0);
    glcolor = gl_Color;
    vec3 N = normalize(gl_NormalMatrix * gl_Normal);
    vec3 t0 = at_tangent.xyz;
    if (dot(t0, t0) < 0.0001) t0 = cross(gl_Normal, vec3(0.0, 1.0, 0.01));
    vec3 T = normalize(gl_NormalMatrix * t0);
    float w = at_tangent.w == 0.0 ? 1.0 : at_tangent.w;
    vec3 B = normalize(cross(T, N) * w);
    tbn = mat3(T, B, N);
}
