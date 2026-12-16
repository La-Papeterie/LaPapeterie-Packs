#version 330 compatibility
// Rayons de soleil : lumière qui traverse le ciel visible autour du soleil
uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform mat4 gbufferProjection;
uniform vec3 sunPosition;
uniform vec3 upPosition;
uniform float rainStrength;
in vec2 texcoord;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

void main() {
    vec3 col = texture(colortex0, texcoord).rgb;
    vec3 sd = normalize(sunPosition);
    float sunH = dot(sd, normalize(upPosition));
    float day = smoothstep(-0.05, 0.25, sunH);
    vec4 sp = gbufferProjection * vec4(sunPosition, 1.0);
    if (sp.w > 0.0 && day > 0.0) {
        vec2 suv = sp.xy / sp.w * 0.5 + 0.5;
        float n = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
        vec2 dir = (suv - texcoord) / 20.0;
        float w = 1.0, rays = 0.0;
        for (int i = 0; i < 20; i++) {
            vec2 p = texcoord + dir * (float(i) + n);
            float inside = (p.x > 0.0 && p.x < 1.0 && p.y > 0.0 && p.y < 1.0) ? 1.0 : 0.0;
            rays += step(1.0, texture(depthtex0, p).r) * inside * w;
            w *= 0.93;
        }
        rays /= 20.0;
        float near = clamp(1.2 - length(texcoord - suv) * 1.1, 0.0, 1.0);
        vec3 sunCol = mix(vec3(1.0, 0.50, 0.25), vec3(1.0, 0.92, 0.75), smoothstep(0.0, 0.5, sunH));
        col += sunCol * rays * near * day * 0.55 * (1.0 - rainStrength);
    }
    outColor = vec4(col, 1.0);
}
