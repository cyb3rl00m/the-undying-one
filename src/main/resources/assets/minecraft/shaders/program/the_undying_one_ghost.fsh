#version 150

// The Undying One - spectral ghost sight. Client-side post effect only.

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float Time;
uniform float Intensity;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

void main() {
    vec3 color = texture(DiffuseSampler, texCoord).rgb;
    float luma = dot(color, vec3(0.299, 0.587, 0.114));

    // Drain most of the colour, then let a cold green seep back in.
    vec3 ghost = mix(color, vec3(luma), 0.55);
    ghost *= vec3(0.80, 1.08, 0.88);
    ghost += vec3(0.010, 0.035, 0.020);

    // Faint, slowly breathing haze that lifts the shadows like mist.
    float breath = 0.5 + 0.5 * sin(Time * 6.2831853);
    float haze = 0.07 + 0.02 * breath;
    ghost = mix(ghost, vec3(0.42, 0.62, 0.50) * (0.35 + luma), haze);

    // Soft dark vignette, corrected for the screen's aspect ratio.
    vec2 centered = texCoord - 0.5;
    centered.x *= OutSize.x / max(OutSize.y, 1.0);
    float vignette = smoothstep(0.95, 0.30, length(centered));
    ghost *= mix(0.45, 1.0, vignette);

    fragColor = vec4(mix(color, ghost, clamp(Intensity, 0.0, 1.0)), 1.0);
}
