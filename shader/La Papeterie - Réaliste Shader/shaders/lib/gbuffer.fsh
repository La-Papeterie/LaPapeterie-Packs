uniform sampler2D gtexture;
uniform sampler2D normals;
uniform sampler2D specular;
uniform vec4 entityColor;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in mat3 tbn;

/* RENDERTARGETS: 0,1,2,3 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outNormal;
layout(location = 2) out vec4 outSpec;
layout(location = 3) out vec4 outLight;

void main() {
    vec4 c = texture(gtexture, texcoord) * glcolor;
    if (c.a < 0.1) discard;
    c.rgb = mix(c.rgb, entityColor.rgb, entityColor.a);
    vec2 nxy = texture(normals, texcoord).xy * 2.0 - 1.0;
    float nz = sqrt(max(0.0, 1.0 - dot(nxy, nxy)));
    vec3 N = normalize(tbn * vec3(nxy, nz));
    vec4 sp = texture(specular, texcoord);
    float emis = sp.a < 0.999 ? sp.a * 255.0 / 254.0 : 0.0;
    outColor = vec4(c.rgb, 1.0);
    outNormal = vec4(N * 0.5 + 0.5, 1.0);
    outSpec = vec4(sp.rgb, 1.0);
    outLight = vec4(lmcoord, emis, 1.0);
}
