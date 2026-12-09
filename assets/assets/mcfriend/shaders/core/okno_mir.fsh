#version 150

// Virtual orbit: remove the bounded foreground corridor toward the companion.
// No depth reset or decorative back faces. Apply the same cut to opaque,
// cutout and translucent terrain; preserve the supporting floor and background.
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float AlphaCut;
uniform vec3 CutTo;
uniform float CutRadius;
uniform float CutEnd;
uniform float CutFeet;
uniform vec3 FogCenter;
uniform float FogFrom;
uniform float FogTo;
uniform vec4 FogTint;
uniform float WaterFrom;
uniform float WaterTo;

in vec3 worldPos;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (color.a < AlphaCut) discard;

    float len2 = dot(CutTo, CutTo);
    if (len2 > 0.0001) {
        float t = dot(worldPos, CutTo) / len2;
        // Open a small near-camera pocket even when orbiting through a wall.
        // Leave the actual floor below the companion, except inside that pocket.
        bool nearCamera = t < 0.24;
        float radius = max(CutRadius, nearCamera ? 1.25 : CutRadius);
        if (t >= 0.0 && t < CutEnd
                && (nearCamera || worldPos.y > CutFeet)
                && distance(worldPos, CutTo * t) < radius) discard;
    }

    vec3 rel = worldPos - FogCenter;
    float d = max(length(rel.xz), abs(rel.y));
    float fog = d <= FogFrom ? 0.0 : (d < FogTo ? smoothstep(FogFrom, FogTo, d) : 1.0);
    float water = WaterTo > WaterFrom ? clamp((length(worldPos) - WaterFrom) / (WaterTo - WaterFrom), 0.0, 1.0) : 0.0;
    fog = max(fog, water);
    fragColor = vec4(mix(color.rgb, FogTint.rgb, fog), color.a);
}
