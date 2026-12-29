uniform sampler2D HalfSampler;

// How far off a pixel of the half picture may be to count, in blocks and as a part of the distance, and how far off all of them together.
const vec2 OFF = vec2(1.0, 0.05);
const vec2 OFF_TOGETHER = vec2(0.2, 0.003);

// How far in front of the camera something is. The matrix has 1 / this in its last row.
float ahead(float depth) {
    mat4 toWorld = TO_WORLD;
    return 1.0 / (toWorld[2].w * depth + toWorld[3].w);
}

// Puts the fog of the half picture's pixels around this one together. Those at other distances do not count, or the fog of a hill would
// show on the leaves in front of it. Where the rest does not fit either, the fog is worked out for this pixel alone.
void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    ivec2 last = textureSize(HalfSampler, 0) - 1;
    float depth = texelFetch(DepthSampler, pixel, 0).r;
    bool sky = depth >= 1.0;
    float here = sky ? 0.0 : ahead(depth);
    // The hand that Iris and Oculus have drawn by now. See fogAt.
    if (!sky && here < HAND) {
        discard;
    }
    float most = OFF.x + OFF.y * here;
    vec4 sum = vec4(0.0);
    float weights = 0.0;
    float off = 0.0;
    for (int i = 0; i < 4; i++) {
        // Every second pixel is itself in the half picture. The others lie between two or four of those.
        ivec2 place = min((pixel + ivec2(i & 1, i >> 1)) / 2, last);
        float other = texelFetch(DepthSampler, 2 * place, 0).r;
        if (sky != (other >= 1.0)) {
            continue;
        }
        float there = sky ? 0.0 : ahead(other);
        float farther = sky ? 0.0 : there - here;
        if (abs(farther) > most || (!sky && there < HAND)) {
            continue;
        }
        float near = 1.0 - 0.9 * abs(farther) / most;
        vec4 fog = texelFetch(HalfSampler, place, 0);
        sum += near * vec4(fog.rgb * fog.a, fog.a);
        weights += near;
        off += near * farther;
    }
    float grain = grainOf(gl_FragCoord.xy);
    vec4 fog;
    if (weights <= 0.0 || abs(off) > (OFF_TOGETHER.x + OFF_TOGETHER.y * here) * weights) {
        fog = fogAt(texCoord, depth, grain);
    } else {
        fog = vec4(sum.rgb / max(sum.a, 0.0001), sum.a / weights);
    }
    if (fog.a <= 0.0) {
        discard;
    }
    fragColor = grainy(fog, grain);
}
