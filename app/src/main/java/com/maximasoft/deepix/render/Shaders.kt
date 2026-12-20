package com.maximasoft.deepix.render

object Shaders {
    const val QUAD_VS = """#version 300 es
layout(location = 0) in vec2 aPos;
out vec2 vUV;
void main() {
    vUV = vec2(aPos.x * 0.5 + 0.5, 0.5 - aPos.y * 0.5); // y = 0 at the top, like the photo
    gl_Position = vec4(aPos, 0.0, 1.0);
}
"""

    /**
     * Relief-mapping parallax: for every screen pixel we march from the nearest depth to the farthest
     * and find the first surface the view ray meets, then refine with a secant step. This gives real
     * occlusion (near things cover far ones) instead of a flat "image warp".
     */
    const val PARALLAX_FS = """#version 300 es
precision highp float;
in vec2 vUV;
out vec4 fragColor;
uniform sampler2D uPhoto;
uniform sampler2D uDepth;
uniform vec2 uScale;     // photo-uv extent of the screen
uniform vec2 uCenter;    // photo-uv centre of the screen
uniform vec2 uOff;       // photo-uv shift per unit of depth difference
uniform float uFocus;
uniform float uPush;     // dolly zoom per unit depth difference
uniform int uSteps;
uniform float uDof;
uniform float uShimmer;
uniform vec2 uLight;
uniform float uVignette;
uniform int uFilter;
uniform float uDepthView;
uniform vec2 uDepthTexel;
uniform float uFade;
uniform float uTime;

vec2 project(vec2 base, float d) {
    float k = d - uFocus;
    return base - uOff * k - (base - uCenter) * (uPush * k);
}

vec3 turbo(float x) {
    x = clamp(x, 0.0, 1.0);
    vec3 a = vec3(0.13, 0.09, 0.42);
    vec3 b = vec3(0.12, 0.62, 0.96);
    vec3 c = vec3(0.30, 0.95, 0.55);
    vec3 d = vec3(0.98, 0.80, 0.20);
    vec3 e = vec3(0.92, 0.22, 0.25);
    if (x < 0.25) return mix(a, b, x / 0.25);
    if (x < 0.5) return mix(b, c, (x - 0.25) / 0.25);
    if (x < 0.75) return mix(c, d, (x - 0.5) / 0.25);
    return mix(d, e, (x - 0.75) / 0.25);
}

float luma(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }

vec3 grade(vec3 c, vec2 uv) {
    if (uFilter == 1) { // vivid
        float l = luma(c); c = mix(vec3(l), c, 1.28); c = (c - 0.5) * 1.08 + 0.5;
    } else if (uFilter == 2) { // warm
        c *= vec3(1.08, 1.0, 0.86); c = mix(c, c * c * (3.0 - 2.0 * c), 0.25);
    } else if (uFilter == 3) { // cool
        c *= vec3(0.9, 1.0, 1.12); c += vec3(0.0, 0.01, 0.03);
    } else if (uFilter == 4) { // cinema teal & orange
        float l = luma(c);
        vec3 sh = vec3(0.0, 0.08, 0.12); vec3 hi = vec3(0.12, 0.05, -0.06);
        c += mix(sh, hi, smoothstep(0.2, 0.8, l)) * 0.9;
        c = (c - 0.5) * 1.12 + 0.5;
        c = mix(vec3(luma(c)), c, 0.9);
    } else if (uFilter == 5) { // dream glow
        vec3 glow = textureLod(uPhoto, uv, 5.0).rgb;
        c = mix(c, max(c, glow), 0.45) * 1.04 + vec3(0.04, 0.0, 0.05);
        c = (c - 0.5) * 0.9 + 0.5;
    } else if (uFilter == 6) { // noir
        float l = luma(c); l = smoothstep(0.05, 0.95, l); c = vec3(l * 1.02);
    }
    return clamp(c, 0.0, 1.0);
}

void main() {
    vec2 base = uCenter + (vUV - 0.5) * uScale;
    float stepD = 1.0 / float(uSteps);
    float d = 1.0;
    float prevD = 1.0;
    float prevDiff = -1.0;
    for (int i = 0; i <= 64; i++) {
        if (i > uSteps) break;
        float sd = texture(uDepth, project(base, d)).r;
        float diff = sd - d;
        if (diff >= 0.0) {
            if (i > 0) {
                float t = prevDiff / (prevDiff - diff);
                float dm = mix(prevD, d, t);
                // one more secant refinement
                float sm = texture(uDepth, project(base, dm)).r - dm;
                if (sm >= 0.0) { float t2 = prevDiff / (prevDiff - sm); d = mix(prevD, dm, t2); }
                else { float t2 = sm / (sm - diff); d = mix(dm, d, t2); }
            }
            break;
        }
        prevD = d; prevDiff = diff;
        d -= stepD;
        if (d < 0.0) { d = 0.0; }
    }
    vec2 uv = project(base, d);

    float blur = uDof * smoothstep(0.04, 0.55, abs(d - uFocus));
    vec3 col;
    if (blur > 0.02) {
        float lod = blur * 4.0;
        vec2 r = uDepthTexel * (1.0 + blur * 6.0);
        col = textureLod(uPhoto, uv, lod).rgb * 0.36;
        col += textureLod(uPhoto, uv + vec2( r.x, 0.0), lod).rgb * 0.16;
        col += textureLod(uPhoto, uv + vec2(-r.x, 0.0), lod).rgb * 0.16;
        col += textureLod(uPhoto, uv + vec2(0.0,  r.y), lod).rgb * 0.16;
        col += textureLod(uPhoto, uv + vec2(0.0, -r.y), lod).rgb * 0.16;
    } else {
        col = texture(uPhoto, uv).rgb;
    }

    // Light that follows the tilt: surface normals from the depth map.
    if (uShimmer > 0.001) {
        vec2 t = uDepthTexel * 2.5;
        float dx = texture(uDepth, uv + vec2(t.x, 0.0)).r - texture(uDepth, uv - vec2(t.x, 0.0)).r;
        float dy = texture(uDepth, uv + vec2(0.0, t.y)).r - texture(uDepth, uv - vec2(0.0, t.y)).r;
        vec3 n = normalize(vec3(-dx * 18.0, dy * 18.0, 1.0));
        vec3 L = normalize(vec3(uLight.x, -uLight.y, 0.85));
        float diffuse = dot(n, L) - L.z;              // 0 on flat areas
        float spec = pow(max(dot(reflect(-L, n), vec3(0.0, 0.0, 1.0)), 0.0), 16.0);
        float rim = clamp(length(vec2(dx, dy)) * 14.0, 0.0, 1.0) * max(diffuse, 0.0);
        float l = luma(col);
        col += col * diffuse * 0.55 * uShimmer;
        col += vec3(1.0, 0.97, 0.92) * (spec * 0.10 * smoothstep(0.25, 0.9, l) + rim * 0.35) * uShimmer * (0.4 + 0.6 * d);
        // a soft sheen sweeping across the screen
        float band = dot(vUV - 0.5, normalize(vec2(1.0, -0.55))) - uLight.x * 0.55 + uLight.y * 0.2;
        col += vec3(1.0, 0.98, 0.95) * exp(-band * band * 18.0) * 0.045 * uShimmer;
    }

    col = grade(col, uv);

    if (uVignette > 0.0) {
        vec2 v = (vUV - 0.5) * vec2(1.0, 0.85);
        col *= 1.0 - uVignette * smoothstep(0.25, 0.75, length(v));
    }
    if (uDepthView > 0.0) {
        vec3 dv = turbo(d) * (0.55 + 0.45 * luma(col));
        col = mix(col, dv, uDepthView * 0.85);
    }
    fragColor = vec4(col * uFade, 1.0);
}
"""

    const val PARTICLE_VS = """#version 300 es
layout(location = 0) in vec2 aPos;     // clip space corner
layout(location = 1) in vec2 aCorner;  // -1..1
layout(location = 2) in vec3 aCenter;  // screen uv centre (y down) + depth
layout(location = 3) in vec4 aColor;
layout(location = 4) in float aShape;
uniform sampler2D uDepth;
uniform vec2 uScale;
uniform vec2 uCenter;
uniform vec2 uOff;
uniform float uFocus;
out vec2 vCorner;
out vec4 vColor;
flat out int vShape;
void main() {
    vec2 base = uCenter + (aCenter.xy - 0.5) * uScale;
    float z = aCenter.z;
    float sceneD = texture(uDepth, base - uOff * (z - uFocus)).r;
    float vis = 1.0 - smoothstep(z - 0.01, z + 0.05, sceneD); // hidden behind nearer surfaces
    vCorner = aCorner;
    vColor = aColor * vec4(1.0, 1.0, 1.0, vis);
    vShape = int(aShape + 0.5);
    gl_Position = vec4(aPos, 0.0, 1.0);
}
"""

    const val PARTICLE_FS = """#version 300 es
precision mediump float;
in vec2 vCorner;
in vec4 vColor;
flat in int vShape;
out vec4 fragColor;
void main() {
    vec2 c = vCorner;
    float r = length(c);
    float a = 0.0;
    float add = 0.0; // 1 = additive glow
    if (vShape == 0) {            // soft flake / mote
        a = smoothstep(1.0, 0.25, r);
    } else if (vShape == 1) {     // glow
        a = exp(-r * r * 5.0) + smoothstep(0.25, 0.0, r) * 0.6; add = 1.0;
    } else if (vShape == 2) {     // rain streak (quad stretched along the motion)
        a = (1.0 - abs(c.x)) * smoothstep(1.0, 0.2, abs(c.y)) * (0.5 + 0.5 * c.y);
        a = max(a, 0.0); add = 0.6;
    } else if (vShape == 3) {     // bokeh disc with a brighter rim
        float disc = smoothstep(1.0, 0.92, r);
        a = disc * (0.55 + 0.45 * smoothstep(0.55, 0.95, r)); add = 1.0;
    } else if (vShape == 4) {     // petal
        vec2 p = vec2(c.x, c.y * 1.6 + 0.25 * c.x * c.x);
        a = smoothstep(1.0, 0.8, length(p)) * (0.75 + 0.25 * c.y);
    } else if (vShape == 5) {     // bubble
        a = smoothstep(1.0, 0.9, r) * (0.18 + 0.8 * smoothstep(0.7, 0.96, r));
        a += smoothstep(0.28, 0.0, length(c - vec2(-0.35, -0.35))) * 0.9; add = 0.5;
    } else {                      // star with a small cross flare
        float core = exp(-r * r * 22.0);
        float flare = exp(-abs(c.x) * 26.0) * exp(-abs(c.y) * 3.0) + exp(-abs(c.y) * 26.0) * exp(-abs(c.x) * 3.0);
        a = core + flare * 0.45; add = 1.0;
    }
    a = clamp(a, 0.0, 1.0) * vColor.a;
    fragColor = vec4(vColor.rgb * a, a * (1.0 - add));
}
"""
}
