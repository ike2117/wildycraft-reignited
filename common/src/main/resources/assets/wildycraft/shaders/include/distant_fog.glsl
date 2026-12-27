// The fog of Gielinor's lands from outside: see the Java class DistantFog, which fills in the numbers.

const int LANDS = 7;
const int STEPS = 32;
// The size of FogMap in blocks, and the height of its brightest pixel.
const float AROUND = 1024.0;
const float CELL = 8.0;
const float HIGHEST = 255.0 * 1.5;
// Turns the drifts away from the axes of the world. Along those, a line of sight would stay in one plane of the noise and show it as a streak.
const mat3 TILT = mat3(0.7660, 0.4924, -0.4132, -0.2868, 0.8359, 0.4680, 0.5758, -0.2424, 0.7809);

// The numbers of DistantFog.fill, four at a time. The file that includes this has them as number(int), as each version of the game wants them.
#define TO_WORLD mat4(number(0), number(1), number(2), number(3))
// The camera, with x and z within a few maps, and how far the map reaches.
#define EyeRange number(4)
// The colour of the camera's own fog and where that ends.
#define CameraColorEnd number(5)
// Up to about where above the ground all of the fog is there, where it ends, the highest ground, and where the camera's own fog starts.
#define LayerCameraStart number(6)
// How much the fog hides at most, how uneven it is, how pale, and the time in ticks.
#define Look number(7)
// The colour of each land's fog and where that ends.
#define ColorEnd(land) number(8 + (land))
// How thick it gets with each block, how much of that its clear start takes away, and how much of its colour it loses in front of the sky.
#define RateStart(land) number(15 + (land))

uniform sampler2D DepthSampler;
uniform sampler2D LandSampler;
uniform sampler2D GroundSampler;

in vec2 texCoord;

out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 cell = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec2 o = vec2(0.0, 1.0);
    vec4 low = vec4(hash(cell), hash(cell + o.yxx), hash(cell + o.xxy), hash(cell + o.yxy));
    vec4 high = vec4(hash(cell + o.xyx), hash(cell + o.yyx), hash(cell + o.xyy), hash(cell + o.yyy));
    vec4 level = mix(low, high, f.y);
    return mix(mix(level.x, level.y, f.x), mix(level.z, level.w, f.x), f.z);
}

void main() {
    float depth = texture(DepthSampler, texCoord).r;
    bool sky = depth >= 1.0;
    vec4 point = TO_WORLD * vec4(texCoord, depth, 1.0);
    vec3 seen = point.xyz / point.w;
    float dist = length(seen);
    vec3 way = seen / dist;
    float flat_ = max(length(way.xz), 0.001);

    // From where to where the line of sight can be in fog at all.
    float from = 0.0;
    float to = EyeRange.w / flat_;
    to = sky ? to : min(to, dist);
    float above = LayerCameraStart.z + LayerCameraStart.y - EyeRange.y;
    if (above < 0.0) {
        from = way.y < 0.0 ? above / way.y : to;
    } else if (way.y > 0.0) {
        to = min(to, above / way.y);
    }
    if (from >= to) {
        discard;
    }

    float grain = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float shares[LANDS];
    for (int land = 0; land < LANDS; land++) {
        shares[land] = 0.0;
    }
    float thick = 0.0;
    for (int i = 0; i < STEPS; i++) {
        float u = (float(i) + grain) / float(STEPS);
        float root = sqrt(u);
        float t = from + (to - from) * u * root;
        float blocks = 1.5 * root * (to - from) / float(STEPS);
        vec3 at = EyeRange.xyz + way * t;
        // Between its cells the map has creases. A line of sight along an axis of the world would follow one for a long way, which shows
        // as an edge in the sky. Spread over the width of a cell, the places that are read make the map smooth.
        vec2 spread = fract(vec2(grain, grain * 7.31) + float(i) * vec2(0.7549, 0.5698)) - 0.5;
        vec2 place = (at.xz + spread * CELL) / AROUND;
        vec4 first = texture(LandSampler, place);
        vec4 second = texture(GroundSampler, place);
        float up = at.y - second.a * HIGHEST;
        float there = 1.0 - smoothstep(0.75, 1.0, t * flat_ / EyeRange.w);
        there *= up < LayerCameraStart.y && dot(first, vec4(1.0)) + dot(second.rgb, vec3(1.0)) > 0.0 ? 1.0 : 0.0;
        if (there > 0.0) {
            // Two sizes of drifts, which move slowly and also make the top uneven.
            vec3 air = TILT * vec3(at.x + Look.w * 0.02, at.y * 1.7, at.z + Look.w * 0.012);
            float drift = 0.65 * noise(air / 38.0) + 0.35 * noise(air / 13.0);
            float full = LayerCameraStart.x * (0.4 + 1.2 * drift);
            float down = clamp((LayerCameraStart.y - up) / (LayerCameraStart.y - full), 0.0, 1.0);
            there *= down * down * mix(1.0, 1.7 * smoothstep(0.22, 0.75, drift), Look.y);
        }
        // What is behind thick fog adds nothing to its colour.
        float open = max(1.0 - thick, 0.0);
        for (int land = 0; land < LANDS; land++) {
            float part = (land < 4 ? first[land] : second[land - 4]) * there * blocks * RateStart(land).x;
            shares[land] += part * open;
            thick += part;
        }
    }

    float all = 0.0;
    float clear = 0.0;
    float light = 0.0;
    vec4 colorEnd = vec4(0.0);
    for (int land = 0; land < LANDS; land++) {
        all += shares[land];
        clear += shares[land] * RateStart(land).y;
        light += shares[land] * RateStart(land).z;
        colorEnd += shares[land] * ColorEnd(land);
    }
    if (all <= 0.0001) {
        discard;
    }
    colorEnd /= all;
    light /= all;

    // 1 outside of the land, 0 where the camera's own fog is already that of the land.
    float outside = clamp(log2(max(CameraColorEnd.w, 1.0) / colorEnd.w) / 2.5, 0.0, 1.0);
    // From outside it closes in more gently than the game's fog, which would show as an edge against the sky.
    float through = max(thick - clear / all, 0.0);
    float fog = mix(min(through, 1.0), 1.0 - exp(-1.6 * through), outside);
    if (sky) {
        fog *= outside;
    } else {
        float own = clamp((dist - LayerCameraStart.w) / max(CameraColorEnd.w - LayerCameraStart.w, 1.0), 0.0, 1.0) * (1.0 - outside);
        fog = max(0.0, 1.0 - (1.0 - fog) / max(1.0 - own, 0.001)) * min(1.0, outside * 12.0);
    }
    fog *= Look.x;
    if (fog <= 0.0) {
        discard;
    }
    // Seen from outside, daylight falls on it. The closer the camera's air is to that of the land, the closer to its own colour it is.
    // Where the game's fog hides the edge of the view, the ground has become a part of the sky.
    float edge = sky ? 1.0 : clamp(10.0 * max(dist * flat_, abs(seen.y)) / EyeRange.w - 9.0, 0.0, 1.0);
    vec3 color = mix(colorEnd.rgb, CameraColorEnd.rgb, mix(Look.z, max(Look.z, light), edge) * outside);
    fragColor = vec4(color, clamp(fog + (grain - 0.5) / 128.0, 0.0, 1.0));
}
