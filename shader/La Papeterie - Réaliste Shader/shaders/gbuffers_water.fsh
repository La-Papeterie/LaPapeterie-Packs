#version 330 compatibility
uniform sampler2D gtexture;
uniform mat4 gbufferModelView;
uniform vec3 sunPosition;
uniform vec3 upPosition;
uniform vec3 skyColor;
uniform vec3 fogColor;
uniform float frameTimeCounter;
uniform float rainStrength;
in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewPos;
in vec3 worldPos;
in float isWater;
/* RENDERTARGETS: 0,3 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outLight;

float wave(vec2 p, float t) {
    return sin(p.x * 1.3 + t * 1.1) * 0.5 + sin(p.y * 1.7 - t * 0.9) * 0.4
         + sin((p.x + p.y) * 2.6 + t * 1.7) * 0.25 + sin((p.x - p.y) * 4.1 - t * 2.3) * 0.12;
}

void main() {
    vec4 tex = texture(gtexture, texcoord) * glcolor;
    outLight = vec4(0.0);
    vec3 up = normalize(upPosition);
    vec3 sunDir = normalize(sunPosition);
    float sunH = dot(sunDir, up);
    float day = smoothstep(-0.10, 0.22, sunH);
    float sky = lmcoord.y * lmcoord.y;
    vec3 lit = vec3(0.04) + vec3(1.0) * sky * (0.12 + 0.88 * day) + vec3(1.0, 0.58, 0.26) * pow(lmcoord.x, 3.2) * 0.9;
    if (isWater < 0.5) {
        // verre, glace, vitres teintées : couleur de la texture éclairée simplement
        outColor = vec4(pow(pow(tex.rgb, vec3(2.2)) * lit, vec3(1.0 / 2.2)), tex.a);
        return;
    }
    float t = frameTimeCounter;
    vec2 p = worldPos.xz;
    float e = 0.06;
    float h0 = wave(p, t);
    float hx = wave(p + vec2(e, 0.0), t);
    float hz = wave(p + vec2(0.0, e), t);
    vec3 nw = normalize(vec3(-(hx - h0) * 0.25, 1.0, -(hz - h0) * 0.25));
    vec3 N = normalize(mat3(gbufferModelView) * nw);
    vec3 V = -normalize(viewPos);
    float cosT = max(dot(N, V), 0.0);
    float fres = 0.02 + 0.98 * pow(1.0 - cosT, 5.0);

    vec3 base = vec3(0.020, 0.200, 0.300) * (0.30 + 0.70 * (sky * (0.2 + 0.8 * day))) + pow(glcolor.rgb, vec3(2.2)) * 0.08;
    vec3 R = reflect(-V, N);
    float ry = dot(R, up);
    vec3 skyLin = pow(skyColor, vec3(2.2));
    vec3 horizon = pow(fogColor, vec3(2.2));
    vec3 refl = mix(horizon, skyLin * 1.4, smoothstep(0.0, 0.6, ry)) * (0.15 + 0.85 * day) * mix(0.35, 1.0, sky);
    // reflet brillant du soleil / de la lune
    vec3 L = normalize(sunH > -0.05 ? sunPosition : -sunPosition);
    float glint = pow(max(dot(R, L), 0.0), 700.0) * 18.0 + pow(max(dot(R, L), 0.0), 40.0) * 0.5;
    vec3 sunCol = mix(vec3(1.0, 0.5, 0.25), vec3(1.0, 0.92, 0.78), smoothstep(0.0, 0.5, sunH));
    vec3 lightCol = mix(vec3(0.35, 0.45, 0.80) * 0.5, sunCol * 3.0, day);
    refl += lightCol * glint * sky * (1.0 - rainStrength * 0.8) * (sunH > -0.05 ? 1.0 : 0.3);
    vec3 col = mix(base, refl, fres);
    float alpha = mix(0.62, 0.96, fres);
    outColor = vec4(pow(col, vec3(1.0 / 2.2)), alpha);
}
