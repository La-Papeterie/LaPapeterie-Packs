#version 330 compatibility
// Passe 1 : éclairage différé (soleil/lune chauds, ciel, lumière des blocs orangée, émission des lumières et écrans)
uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D colortex2;
uniform sampler2D colortex3;
uniform sampler2D depthtex1;
uniform mat4 gbufferProjectionInverse;
uniform vec3 sunPosition;
uniform vec3 upPosition;
uniform vec3 skyColor;
uniform vec3 fogColor;
uniform float rainStrength;
uniform float far;
in vec2 texcoord;


/* RENDERTARGETS: 0,4 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outGlow;

void main() {
    vec4 c0 = texture(colortex0, texcoord);
    vec4 c3 = texture(colortex3, texcoord);
    vec3 col = pow(c0.rgb, vec3(2.2));
    outGlow = vec4(0.0);
    if (c3.a < 0.5) { outColor = vec4(col, 1.0); return; }

    vec3 albedo = col;
    vec3 N = normalize(texture(colortex1, texcoord).rgb * 2.0 - 1.0);
    vec2 lm = c3.xy;
    float emis = c3.z;

    vec3 up = normalize(upPosition);
    vec3 sunDir = normalize(sunPosition);
    float sunH = dot(sunDir, up);
    float day = smoothstep(-0.12, 0.25, sunH);
    vec3 L = day > 0.05 ? sunDir : -sunDir;
    float ndl = max(dot(N, L), 0.0);

    vec3 sunCol = mix(vec3(1.0, 0.50, 0.25), vec3(1.0, 0.94, 0.82), smoothstep(0.0, 0.55, sunH)) * 2.6;
    vec3 moonCol = vec3(0.30, 0.38, 0.65) * 0.55;
    float sky = lm.y * lm.y;
    vec3 direct = mix(moonCol, sunCol, day) * ndl * sky * (1.0 - rainStrength * 0.75);

    vec3 skyLin = pow(skyColor, vec3(2.2));
    vec3 ambTop = mix(vec3(0.020, 0.030, 0.075), skyLin * 1.5 + vec3(0.05), day);
    vec3 ambBot = mix(vec3(0.010, 0.012, 0.025), vec3(0.10, 0.09, 0.08) * (0.3 + 0.7 * day), 1.0);
    vec3 ambient = mix(ambBot, ambTop, dot(N, up) * 0.5 + 0.5) * sky;

    float bl = pow(lm.x, 3.2);
    vec3 block = vec3(1.0, 0.58, 0.26) * bl * 2.2;

    vec3 light = direct + ambient + block + vec3(0.012);
    col = albedo * light + albedo * emis * 5.0;

    // brume de distance
    vec2 ndcXY = texcoord * 2.0 - 1.0;
    float d = texture(depthtex1, texcoord).r;
    vec4 v = gbufferProjectionInverse * vec4(ndcXY, d * 2.0 - 1.0, 1.0);
    float dist = length(v.xyz / v.w);
    // brume légère, seulement tout au bout de la distance d affichage (style Complementary)
    float fog = smoothstep(0.72, 1.0, dist / max(far, 64.0));
    col = mix(col, pow(fogColor, vec3(2.2)), fog * 0.55);

    outColor = vec4(col, 1.0);
    outGlow = vec4(albedo * emis * 2.5, 1.0);
}
