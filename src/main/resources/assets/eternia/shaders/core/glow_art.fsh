#version 330
#extension GL_ARB_separate_shader_objects : require

// The painted effects (textures/fx/art). Grey in the picture is heat: cold smoke covers what is behind it, then come the
// deep tone of the element, its own colour, and white-hot light that is added to the scene.

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec4 vertexColor;
layout(location = 6) in vec2 texCoord0;

layout(location = 0) out vec4 fragColor;

#ifdef CEL
float band(float x, float at) { float w = max(fwidth(x) * 0.7, 0.004); return smoothstep(at - w, at + w, x); }
#endif

void main() {
    vec4 tex = texture(Sampler0, texCoord0);
    vec4 tint = vertexColor * ColorModulator;
    float thick = tex.a * tint.a * (1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd));
    if (thick < 0.004) discard;
#ifdef PIXEL
    // Pixel art: hard edges, and it goes pixel by pixel instead of turning to glass.
    ivec2 cell = ivec2(floor(texCoord0 * vec2(textureSize(Sampler0, 0)))) & 3;
    int order = ((cell.x ^ cell.y) & 1) * 8 + (cell.y & 1) * 4 + (((cell.x ^ cell.y) >> 1) & 1) * 2 + (cell.y >> 1);
    if (tex.a < 0.5 || tint.a * 1.9 < (float(order) + 0.5) / 16.0) discard;
    thick = thick / max(tex.a * tint.a, 0.001) * mix(0.8, 1.0, clamp(tint.a * 2.0, 0.0, 1.0));
#endif
#ifdef CEL
    // Drawn like a cartoon: it wears away from its edges first, and only then turns see-through.
    float cut = mix(0.52, 0.32, clamp(tint.a, 0.0, 1.0)), shape = band(tex.a, cut);
    thick = shape * smoothstep(0.0, 0.55, tint.a) * min(1.0, thick / max(tex.a * tint.a, 0.001));
    if (shape < 0.02) discard;
#endif
#ifdef SOLID
    if (thick < 0.55) discard;
#endif
    vec3 c = tint.rgb;
    float hi = max(c.r, max(c.g, c.b)), lo = min(c.r, min(c.g, c.b)), mid = c.r + c.g + c.b - hi - lo;
    // Darkness does not burn white: it smoulders.
    float heat = tex.r * mix(0.62, 1.0, smoothstep(0.30, 0.52, hi));
    float pale = smoothstep(0.35, 0.75, lo);   // light, wind and healing have no soot in them
    // The deep tone: orange turns red, sky blue royal blue, as Glow.deep does.
    float low = lo * mix(0.70, 0.45, smoothstep(0.12, 0.5, (hi - lo) / max(hi, 0.001))), less = low + (mid - lo) / max(hi - lo, 0.001) * mix(0.42, 0.85, pale) * (hi - low), high = hi * mix(0.70, 1.0, smoothstep(0.12, 0.5, (hi - lo) / max(hi, 0.001)));
    vec3 deep = low + (high - low) * step(hi - 0.001, c) + (less - low) * step(lo + 0.001, c) * (1.0 - step(hi - 0.001, c));
#ifdef PIXEL
    // Eight tones from the darkest line to white-hot; the eight after them are smoke, which has no colour of its own.
    int tone = int(tex.r * 15.99); vec3 color;
    vec3 top = step(vec3(hi - 0.001), c), low3 = (1.0 - top) * (1.0 - step(vec3(lo + 0.001), c)), hot = c + (1.0 - top - low3) * 0.62 * (hi - c) + low3 * 0.22 * (hi - c);
    float dull = 1.0 - smoothstep(0.35, 0.70, (hi - lo) / max(hi, 0.001)); deep = mix(deep, c * vec3(0.66, 0.67, 0.72), dull * (1.0 - pale)); hot = mix(hot, c + (1.0 - c) * vec3(0.34, 0.32, 0.26), dull);   // stone and dust keep their hue
    if (tone > 7) { float s = float(tone - 8) / 7.0; color = mix(vec3(0.045, 0.04, 0.055), vec3(0.80, 0.79, 0.82), pow(s, 1.5)); }
    else color = tone == 0 ? deep * 0.20 : tone == 1 ? deep * 0.42 : tone == 2 ? deep * 0.70 : tone == 3 ? deep * 0.95 : tone == 4 ? mix(deep, c, 0.55) : tone == 5 ? mix(c, hot, 0.25) : tone == 6 ? mix(hot, vec3(1.0), 0.18) : mix(hot, vec3(1.0), 0.78);
    fragColor = vec4(color * thick, thick * (tone == 7 ? 0.9 : 1.0));
#elif defined(CEL)
    // Six flat tones with clean borders, inside a dark line of the element's own colour.
    vec3 smoke = mix(vec3(dot(deep, vec3(0.3, 0.5, 0.2))), deep, 0.25), color = mix(vec3(0.21), vec3(0.62), pale) + smoke * mix(0.12, 0.3, pale);
    color = mix(color, color * 1.7, band(heat, 0.17));
    color = mix(color, deep * mix(0.55, 0.85, pale), band(heat, 0.27));
    color = mix(color, deep, band(heat, 0.37));
    color = mix(color, c, band(heat, 0.50));
    // Hotter tones turn round the colour wheel before they pale: orange to yellow, blue to cyan.
    vec3 top = step(vec3(hi - 0.001), c), low3 = (1.0 - top) * (1.0 - step(vec3(lo + 0.001), c)), mid3 = 1.0 - top - low3;
    vec3 hot = c + mid3 * 0.62 * (hi - c) + low3 * 0.22 * (hi - c);
    color = mix(color, mix(hot, vec3(1.0), 0.08), band(heat, 0.66));
    color = mix(color, mix(hot, vec3(1.0), 0.72), band(heat, 0.84));
    color = mix(mix(vec3(0.10), deep * mix(0.30, 0.62, pale), max(pale, band(heat, 0.22))), color, band(tex.a, cut + 0.26));
    fragColor = vec4(color * thick, thick * mix(1.0, 0.86, band(heat, 0.66)));
#else
    vec3 color = deep * mix(mix(0.10, 0.55, pale), mix(0.34, 0.75, pale), smoothstep(0.0, 0.22, heat));
    color = mix(color, deep, smoothstep(0.20, 0.42, heat));
    color = mix(color, c, smoothstep(0.42, 0.66, heat));
    color = mix(color, c * 0.4 + 0.6, smoothstep(0.66, 0.86, heat));
    color = mix(color, vec3(1.0), smoothstep(0.86, 1.0, heat));
    fragColor = vec4(color * thick, thick * mix(0.96, COVER, smoothstep(0.15, 0.65, heat)));
#endif
}
