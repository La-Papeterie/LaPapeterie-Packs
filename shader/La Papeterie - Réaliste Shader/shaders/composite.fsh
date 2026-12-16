#version 330 compatibility
// Passe 1 : éclairage différé façon « Complementary » :
// ombres du soleil et de la lune, ciel bleuté dans l'ombre, lumière des blocs orangée, occlusion ambiante,
// reflet brillant du soleil (GGX) sur les surfaces lisses, émission des lumières, sous l'eau, brume légère.
uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D colortex2;
uniform sampler2D colortex3;
uniform sampler2D depthtex1;
uniform sampler2D shadowtex0;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
uniform vec3 sunPosition;
uniform vec3 shadowLightPosition;
uniform vec3 upPosition;
uniform vec3 skyColor;
uniform vec3 fogColor;
uniform float rainStrength;
uniform float far;
uniform float viewWidth;
uniform float viewHeight;
uniform int isEyeInWater;
in vec2 texcoord;

const int shadowMapResolution = 2048;
const float shadowDistance = 128.0;

/* RENDERTARGETS: 0,4 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outGlow;

const float PI = 3.14159265;

vec3 viewPosAt(vec2 uv, float depth) {
    vec4 p = gbufferProjectionInverse * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

float ign() {
    return fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
}

vec2 distortShadow(vec2 p) {
    float d = length(p) * 0.9 + 0.1;
    return p / d;
}

float shadowAt(vec3 viewP, vec3 N, float ndl, float noise) {
    vec3 vp = viewP + N * (0.06 + 0.22 * (1.0 - ndl));
    vec3 wp = (gbufferModelViewInverse * vec4(vp, 1.0)).xyz;
    float dw = length(wp.xz) / shadowDistance;
    vec3 sp = (shadowProjection * (shadowModelView * vec4(wp, 1.0))).xyz;
    sp.xy = distortShadow(sp.xy);
    sp = sp * 0.5 + 0.5;
    if (sp.x < 0.0 || sp.x > 1.0 || sp.y < 0.0 || sp.y > 1.0 || sp.z > 1.0) return 1.0;
    float bias = 0.0007 + 0.0012 * (1.0 - ndl);
    float a = noise * 6.2831853;
    float vis = 0.0;
    for (int i = 0; i < 8; i++) {
        float ang = a + float(i) * 0.7853982;
        float r = (float(i) * 0.5 + 1.0) * 0.8 / float(shadowMapResolution);
        vec2 o = vec2(cos(ang), sin(ang)) * r;
        vis += step(sp.z - bias, texture(shadowtex0, sp.xy + o).r);
    }
    vis /= 8.0;
    return mix(vis, 1.0, smoothstep(0.85, 1.0, dw));
}

float ssao(vec3 P, vec3 N, float noise) {
    float occ = 0.0;
    float aspect = viewWidth / viewHeight;
    float rad = clamp(0.35 / max(-P.z, 1.0), 0.004, 0.05);
    for (int i = 0; i < 8; i++) {
        float ang = (float(i) + noise) * 2.3999632;
        float r = (float(i) + 1.0) / 8.0;
        vec2 uv = texcoord + vec2(cos(ang), sin(ang) * aspect) * r * rad;
        if (uv.x <= 0.0 || uv.x >= 1.0 || uv.y <= 0.0 || uv.y >= 1.0) continue;
        float d = texture(depthtex1, uv).r;
        if (d >= 1.0) continue;
        vec3 S = viewPosAt(uv, d);
        vec3 v = S - P;
        float dist = length(v);
        occ += max(dot(N, v / max(dist, 1e-4)) - 0.15, 0.0) * smoothstep(1.6, 0.25, dist);
    }
    return clamp(1.0 - occ / 8.0 * 1.6, 0.0, 1.0);
}

void main() {
    vec4 c0 = texture(colortex0, texcoord);
    vec4 c3 = texture(colortex3, texcoord);
    vec3 col = pow(c0.rgb, vec3(2.2));
    outGlow = vec4(0.0);
    if (c3.a < 0.5) { outColor = vec4(col, 1.0); return; }

    vec3 albedo = col;
    vec3 N = normalize(texture(colortex1, texcoord).rgb * 2.0 - 1.0);
    vec4 sp = texture(colortex2, texcoord);
    vec2 lm = c3.xy;
    float emis = c3.z;
    float noise = ign();

    float depth = texture(depthtex1, texcoord).r;
    vec3 P = viewPosAt(texcoord, depth);
    vec3 V = -normalize(P);

    vec3 up = normalize(upPosition);
    vec3 sunDir = normalize(sunPosition);
    float sunH = dot(sunDir, up);
    float day = smoothstep(-0.10, 0.22, sunH);
    vec3 L = normalize(shadowLightPosition);
    float ndl = max(dot(N, L), 0.0);

    // matériau (cartes _s du pack Réaliste)
    float smoothV = sp.r;
    float f0b = sp.g * 255.0;
    bool metal = f0b >= 230.0;
    float wet = rainStrength * smoothstep(0.5, 0.95, lm.y) * (1.0 - 0.6 * clamp(sp.b * 255.0 / 64.0, 0.0, 1.0));
    smoothV = mix(smoothV, 0.93, wet * 0.85);
    vec3 F0 = metal ? albedo : vec3(max(f0b / 255.0, 0.02));
    if (metal) albedo *= 0.15;

    // lumière directe (soleil le jour, lune la nuit) avec ombres
    float skyGate = smoothstep(0.05, 0.40, lm.y);
    float sh = ndl > 0.0 ? shadowAt(P, N, ndl, noise) : 0.0;
    float vis = sh * skyGate * (1.0 - rainStrength * 0.8);
    vec3 sunCol = mix(vec3(1.0, 0.45, 0.20), vec3(1.0, 0.93, 0.80), smoothstep(0.0, 0.5, sunH)) * 3.0;
    vec3 moonCol = vec3(0.35, 0.45, 0.80) * 0.65;
    vec3 lightCol = mix(moonCol, sunCol, day);
    vec3 direct = lightCol * ndl * vis;

    // ciel : ombres bleutées le jour, quasi noires la nuit
    vec3 skyLin = pow(skyColor, vec3(2.2));
    vec3 ambTop = mix(vec3(0.020, 0.032, 0.080), skyLin * 1.6 + vec3(0.06, 0.07, 0.10), day);
    vec3 ambBot = mix(vec3(0.010, 0.012, 0.025), vec3(0.11, 0.10, 0.09) * (0.25 + 0.75 * day), 1.0);
    float sky = lm.y * lm.y;
    vec3 ambient = mix(ambBot, ambTop, dot(N, up) * 0.5 + 0.5) * sky;

    float ao = ssao(P, N, noise);
    float bl = pow(lm.x, 3.2);
    vec3 block = vec3(1.0, 0.58, 0.26) * bl * 2.4;
    float cave = 0.014 * (1.0 + ao);

    vec3 light = (direct + (ambient + block + vec3(cave)) * ao);
    col = albedo * light + albedo * emis * 5.0;

    // reflet brillant de la lumière (soleil / lune), forme GGX
    float rough = max(1.0 - smoothV, 0.04);
    rough *= rough;
    if (smoothV > 0.15 && ndl > 0.0) {
        vec3 H = normalize(L + V);
        float NoH = max(dot(N, H), 0.0);
        float NoV = max(dot(N, V), 0.02);
        float a2 = rough * rough;
        float dd = NoH * NoH * (a2 - 1.0) + 1.0;
        float D = a2 / (PI * dd * dd);
        vec3 F = F0 + (1.0 - F0) * pow(1.0 - max(dot(H, V), 0.0), 5.0);
        vec3 spec = min(D * 0.25 * ndl / NoV, 12.0) * F * lightCol * vis;
        col += spec;
    }

    // sous l'eau
    float dist = length(P);
    if (isEyeInWater == 1) {
        col *= vec3(0.35, 0.65, 0.85);
        col = mix(col, vec3(0.02, 0.20, 0.28) * (0.25 + 0.75 * day), 1.0 - exp(-dist * 0.07));
    } else {
        // brume légère, seulement tout au bout de la distance d'affichage
        float fog = smoothstep(0.72, 1.0, dist / max(far, 64.0));
        col = mix(col, pow(fogColor, vec3(2.2)), fog * 0.55);
    }

    outColor = vec4(col, 1.0);
    outGlow = vec4(albedo * emis * 2.5, 1.0);
}
