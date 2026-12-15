#version 330 compatibility
// Passe 2 : reflets (écran-espace) selon le lissage et le F0 des cartes _s ; sol mouillé sous la pluie
uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D colortex2;
uniform sampler2D colortex3;
uniform sampler2D depthtex1;
uniform mat4 gbufferProjection;
uniform mat4 gbufferProjectionInverse;
uniform vec3 skyColor;
uniform float rainStrength;
in vec2 texcoord;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

vec3 viewPos(vec2 uv, float depth) {
    vec4 p = gbufferProjectionInverse * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

void main() {
    vec4 base = texture(colortex0, texcoord);
    vec4 c3 = texture(colortex3, texcoord);
    outColor = base;
    if (c3.a < 0.5) return;

    vec4 sp = texture(colortex2, texcoord);
    float smoothV = sp.r;
    float f0b = sp.g * 255.0;
    float por = clamp(sp.b * 255.0 / 64.0, 0.0, 1.0);
    vec2 lm = c3.xy;

    float wet = rainStrength * smoothstep(0.5, 0.95, lm.y) * (1.0 - 0.6 * por);
    smoothV = mix(smoothV, 0.93, wet * 0.85);
    if (smoothV < 0.30) return;

    float depth = texture(depthtex1, texcoord).r;
    vec3 P = viewPos(texcoord, depth);
    vec3 N = normalize(texture(colortex1, texcoord).rgb * 2.0 - 1.0);
    vec3 V = normalize(P);
    vec3 R = reflect(V, N);

    bool metal = f0b >= 230.0;
    vec3 F0 = metal ? mix(vec3(0.75), normalize(base.rgb + 0.001) * 1.2, 0.5) : vec3(max(f0b / 255.0, 0.02));
    float cosT = max(dot(N, -V), 0.0);
    vec3 F = F0 + (1.0 - F0) * pow(1.0 - cosT, 5.0);
    F = mix(F, vec3(max(F.r, 0.35)), wet * 0.4);

    // marche du rayon
    vec3 hit = vec3(0.0);
    float hitW = 0.0;
    vec3 rp = P + N * 0.04;
    float stepLen = 0.18;
    for (int i = 0; i < 30; i++) {
        rp += R * stepLen;
        stepLen *= 1.22;
        vec4 pp = gbufferProjection * vec4(rp, 1.0);
        if (pp.w <= 0.0) break;
        vec2 uv = pp.xy / pp.w * 0.5 + 0.5;
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) break;
        float sd = texture(depthtex1, uv).r;
        vec3 sp3 = viewPos(uv, sd);
        float diff = sp3.z - rp.z;
        if (diff > 0.0 && diff < stepLen * 2.5 + 0.15) {
            if (sd < 0.99999) {
                hit = texture(colortex0, uv).rgb;
                float edge = 1.0 - smoothstep(0.80, 1.0, max(abs(uv.x - 0.5), abs(uv.y - 0.5)) * 2.0);
                hitW = edge;
            }
            break;
        }
    }
    vec3 skyRefl = pow(skyColor, vec3(2.2)) * 1.4 * smoothstep(0.2, 0.9, lm.y);
    vec3 refl = mix(skyRefl, hit, hitW);
    float k = pow(smoothV, 1.5);
    outColor = vec4(base.rgb * (1.0 - F * k) + refl * F * k, 1.0);
}
