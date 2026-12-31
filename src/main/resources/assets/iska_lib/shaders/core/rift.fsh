#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

in vec4 vertexColor;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = p * 2.07 + vec2(1.7, 9.2);
        a *= 0.5;
    }
    return v;
}

void main() {
    // UV packed in Color.rg: u is rim amount, v is spine position.
    // Color.b selects shell: 0 core, 1 rim. Color.a is corruption 0..1.
    float rim = vertexColor.r;
    float along = vertexColor.g;
    float layer = vertexColor.b;
    float corruption = clamp(vertexColor.a, 0.0, 1.0);
    float t = GameTime * 80.0;

    // Freeze the 75% look. Values above 75% keep that darkness.
    float look = min(corruption, 0.75);
    float cover = look <= 0.10 ? 0.0 : clamp((look - 0.10) / 0.90, 0.0, 1.0);
    float spots = fbm(vec2(along * 5.4, rim * 3.2 + 2.0));
    float stain = cover >= 0.999 ? 1.0 : smoothstep(1.0 - cover - 0.12, 1.0 - cover + 0.16, spots) * step(0.001, cover);
    // Below ~50%, lift blotch visibility. This boost is gone well before 75%.
    float early = look <= 0.10 ? 0.0 : (1.0 - smoothstep(0.22, 0.52, look));
    stain = max(stain, smoothstep(0.44, 0.64, spots) * 0.58 * early);

    vec3 healthyCore = vec3(0.015, 0.10, 0.20);
    vec3 healthyMid = vec3(0.00, 0.42, 0.50);
    vec3 healthyRim = vec3(0.18, 0.88, 0.94);
    vec3 ufTint = vec3(0.22, 0.29, 0.58);
    vec3 darkCore = vec3(0.035, 0.042, 0.06);
    vec3 darkMid = vec3(0.03, 0.11, 0.18);
    vec3 darkRim = vec3(0.14, 0.40, 0.58);

    vec3 coreCol = mix(healthyCore, darkCore, stain);
    vec3 midCol = mix(mix(healthyMid, ufTint, 0.28), darkMid, stain);
    vec3 rimCol = mix(healthyRim, darkRim, stain);

    float pulse = 0.90 + 0.10 * sin(t * 1.7 + along * 6.0);
    float veins = fbm(vec2(along * 7.0 + t * 0.06, rim * 3.0));

    if (layer < 0.5) {
        // Opaque darker interior. Stay readable from every angle.
        vec3 rgb = mix(coreCol, midCol, 0.18 + 0.16 * veins);
        rgb *= 0.94 + 0.06 * pulse;
        fragColor = vec4(rgb, 0.98) * ColorModulator;
        return;
    }

    // View-facing rim: soft halo, no hard discard cuts.
    float fringe = smoothstep(0.12, 0.72, rim);
    float alpha = fringe * mix(0.58, 0.06, smoothstep(0.70, 1.00, rim));
    vec3 rgb = mix(midCol, rimCol, smoothstep(0.18, 0.82, rim) * pulse);
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
