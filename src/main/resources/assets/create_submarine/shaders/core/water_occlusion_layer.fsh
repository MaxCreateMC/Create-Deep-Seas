#version 150

uniform sampler2D PreviousSampler;
uniform int Previous;

out vec4 fragColor;

void main() {
    float depth = gl_FragCoord.z;
    if (Previous >= 0 && depth <= texelFetch(PreviousSampler, ivec2(gl_FragCoord.xy), 0)[Previous])
        discard;

    fragColor = vec4(depth);
}
