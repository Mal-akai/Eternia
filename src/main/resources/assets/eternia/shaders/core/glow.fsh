#version 330
#extension GL_ARB_separate_shader_objects : require

// Glowing effects. The brightest part of the picture turns white-hot and the rest keeps the full colour; the light is
// added to what is behind it, while the colour also covers it a little, so that effects stay vivid by day.

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec4 vertexColor;
layout(location = 6) in vec2 texCoord0;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 tex = texture(Sampler0, texCoord0);
    vec4 tint = vertexColor * ColorModulator;
    float light = tex.a * tint.a * (1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd));
    if (light < 0.004) discard;
    vec3 color = mix(tex.rgb * tint.rgb, vec3(1.0), 0.8 * smoothstep(0.62, 1.0, tex.a));
    fragColor = vec4(color * light, light * COVER);
}
