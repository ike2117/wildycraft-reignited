// The fog of Gielinor's lands from outside: see the Java class DistantFog, which fills in the numbers.

const int LANDS = 7;
const int STEPS = 32;
const float THICKEST = 4.5;
// The size of FogMap in blocks, and the height of its brightest pixel.
const float AROUND = 1024.0;
const float CELL = 8.0;
const float HIGHEST = 255.0 * 1.5;
// Nothing of the world is closer to the camera than this.
const float HAND = 0.25;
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
// How much the fog of a land hides at most as seen from outside, how uneven it is, how pale, and the time in ticks.
#define Look number(7)
// The colour of each land's fog and where that ends.
#define ColorEnd(land) number(8 + (land))
// How thick it gets with each block, how much of that its clear start takes away, and how much of its colour it loses in front of the sky.
#define RateStart(land) number(15 + (land))
// How far the camera is underground, from 0 to 1, and the lowest ground on the map.
#define BURIED number(15).w
#define LOWEST number(16).w
// Where the fog of the camera's place ends, also while a shader pack leaves the air clear.
#define PLACE_END number(17).w
// West, north, east and south of the box around all fog, as seen from the camera.
#define Box number(22)

uniform sampler2D DepthSampler;
uniform sampler2D LandSampler;
uniform sampler2D GroundSampler;
uniform sampler2D DriftSampler;

in vec2 texCoord;

out vec4 fragColor;

// The random numbers of DistantFogPass.randomNumbers. Each level of them is the one below it, moved along the picture by so much.
const float DRIFTS = 256.0;
const vec2 LEVEL = vec2(42.0, 12.0);

// Noise from the numbers at the eight corners around a place. The graphics card blends those of the upper and the lower four at once.
float noise(vec3 p) {
    vec3 cell = floor(p);
    vec3 f = p - cell;
    f = f * f * (3.0 - 2.0 * f);
    vec2 levels = textureLod(DriftSampler, (cell.xy + LEVEL * cell.z + f.xy + 0.5) / DRIFTS, 0.0).rg;
    return mix(levels.x, levels.y, f.z);
}

// Which part of the line of sight, from 0 to 1, crosses the box around all fog. If there is none, the first number is the larger one.
vec2 crossing(vec3 way, float from, float to) {
    vec2 flat_ = mix(way.xz, vec2(0.000001), lessThan(abs(way.xz), vec2(0.000001)));
    vec4 box = Box;
    vec2 one = box.xy / flat_;
    vec2 other = box.zw / flat_;
    vec2 near = min(one, other);
    vec2 far = max(one, other);
    return clamp((vec2(max(near.x, near.y), min(far.x, far.y)) - from) / (to - from), 0.0, 1.0);
}

// Whether the map knows the ground at a place: all of the four cells that the graphics card blends there. 0 stands for unknown ground.
bool isKnown(vec2 place) {
    ivec2 size = textureSize(GroundSampler, 0);
    ivec2 cell = ivec2(floor(place * vec2(size) - 0.5));
    return min(min(texelFetch(GroundSampler, cell & (size - 1), 0).a, texelFetch(GroundSampler, (cell + ivec2(1, 0)) & (size - 1), 0).a),
            min(texelFetch(GroundSampler, (cell + ivec2(0, 1)) & (size - 1), 0).a,
                    texelFetch(GroundSampler, (cell + 1) & (size - 1), 0).a)) > 0.0;
}

// The random number from 0 to 1 of a pixel, by which the steps of its line of sight are moved.
float grainOf(vec2 pixel) {
    return fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715))));
}

// The colour of the fog in front of a place on the screen, and how much of what is behind it hides. The latter is 0 where there is none.
vec4 fogAt(vec2 screen, float depth, float grain) {
    bool sky = depth >= 1.0;
    vec4 point = TO_WORLD * vec4(screen, depth, 1.0);
    vec3 seen = point.xyz / point.w;
    float dist = length(seen);
    // Iris and Oculus draw the hand before this, at depths that would put it right at the camera.
    if (!sky && dist < HAND) {
        return vec4(0.0);
    }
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
        return vec4(0.0);
    }

    // From underground, no line of sight that stays below all ground leaves the cave.
    float buried = BURIED;
    if (buried >= 1.0 && EyeRange.y + max(way.y * to, 0.0) < LOWEST) {
        return vec4(0.0);
    }

    vec2 part = crossing(way, from, to);
    if (part.x >= part.y) {
        return vec4(0.0);
    }

    // The steps outside of the box are left out. The others stay where they are, or the grain of the fog would change with the box.
    vec2 steps = float(STEPS) * pow(part, vec2(2.0 / 3.0)) - grain;
    // From underground, where the line of sight comes out can also be outside of the box.
    int first = buried > 0.0 ? 0 : max(int(ceil(steps.x)), 0);
    int last = min(int(floor(steps.y)), STEPS - 1);
    vec4 rates = vec4(RateStart(0).x, RateStart(1).x, RateStart(2).x, RateStart(3).x);
    vec3 moreRates = vec3(RateStart(4).x, RateStart(5).x, RateStart(6).x);
    vec4 layer = LayerCameraStart;
    vec4 eye = EyeRange;
    vec4 look = Look;
    // How much of the fog is that of each land, the first four and the other three.
    vec4 shares = vec4(0.0);
    vec3 moreShares = vec3(0.0);
    float thick = 0.0;
    // The same without the drifts and without fading out where the map ends, and hardly thinner over the lower ground below a slope.
    // Each step counts for exactly its own part of the way here, so that the grain does not change where the fog is solid.
    float even = 0.0;
    // Behind fog as thick as that, more of it no longer changes what a pixel shows.
    for (int i = first; i <= last && thick < THICKEST; i++) {
        float u = (float(i) + grain) / float(STEPS);
        float root = sqrt(u);
        float t = from + (to - from) * u * root;
        vec3 at = eye.xyz + way * t;
        // Between its cells the map has creases. A line of sight along an axis of the world would follow one for a long way, which shows
        // as an edge in the sky. Spread over the width of a cell, the places that are read make the map smooth.
        vec2 spread = fract(vec2(grain, grain * 7.31) + float(i) * vec2(0.7549, 0.5698)) - 0.5;
        vec2 place = (at.xz + spread * CELL) / AROUND;
        vec4 lands = textureLod(LandSampler, place, 0.0);
        vec4 ground = textureLod(GroundSampler, place, 0.0);
        float up = at.y - ground.a * HIGHEST;
        // The air of a cave is not that of the land above it. Once the line of sight has come out, it is outside for good.
        if (buried > 0.0 && up > 0.0 && isKnown(place)) {
            buried = 0.0;
        }
        if (buried >= 1.0 || up >= layer.y || dot(lands, vec4(1.0)) + dot(ground.rgb, vec3(1.0)) <= 0.0) {
            continue;
        }
        // Two sizes of drifts, which move slowly and also make the top uneven.
        vec3 air = TILT * vec3(at.x + look.w * 0.02, at.y * 1.7, at.z + look.w * 0.012);
        float drift = 0.65 * noise(air / 38.0) + 0.35 * noise(air / 13.0);
        float full = layer.x * (0.4 + 1.2 * drift);
        float down = clamp((layer.y - up) / (layer.y - full), 0.0, 1.0);
        float there = 1.0 - smoothstep(0.75, 1.0, t * flat_ / eye.w);
        there *= mix(1.0, 1.7 * smoothstep(0.22, 0.75, drift), look.y);
        there *= down * down * (1.0 - buried) * 1.5 * root * (to - from) / float(STEPS);
        vec2 ends = vec2(float(i), float(i + 1)) / float(STEPS);
        ends *= sqrt(ends);
        float stretch = (1.0 - buried) * (to - from) * (ends.y - ends.x);
        even += (dot(lands, rates) + dot(ground.rgb, moreRates)) * down * (2.0 - down) * stretch;
        vec4 parts = lands * rates * there;
        vec3 moreParts = ground.rgb * moreRates * there;
        // What is behind thick fog adds nothing to its colour.
        float open = max(1.0 - thick, 0.0);
        shares += parts * open;
        moreShares += moreParts * open;
        thick += dot(parts, vec4(1.0)) + dot(moreParts, vec3(1.0));
    }

    float all = 0.0;
    float clear = 0.0;
    float light = 0.0;
    vec4 colorEnd = vec4(0.0);
    for (int land = 0; land < LANDS; land++) {
        float share = land < 4 ? shares[land] : moreShares[land - 4];
        vec4 rateStart = RateStart(land);
        all += share;
        clear += share * rateStart.y;
        light += share * rateStart.z;
        colorEnd += share * ColorEnd(land);
    }
    if (all <= 0.0001) {
        return vec4(0.0);
    }
    colorEnd /= all;
    light /= all;

    // 1 outside of the land, 0 where the camera's own fog is already that of the land.
    float outside = clamp(log2(max(CameraColorEnd.w, 1.0) / colorEnd.w) / 2.5, 0.0, 1.0);
    // From outside it closes in more gently than the game's fog, which would show as an edge against the sky. Inside a land it is as
    // thick as that, whether the game draws it or not.
    float away = clamp(log2(max(PLACE_END, 1.0) / colorEnd.w) / 2.5, 0.0, 1.0);
    float through = max(thick - clear / all, 0.0);
    // How much this stands in for the game's own fog, which a shader pack leaves out: 1 inside of a land, and always 0 without a pack.
    // Looking from one land into the thicker fog of another still counts as that.
    float inside = smoothstep(0.0, 0.5, outside - away);
    // The game's fog is solid where it ends. Thin drifts do not let one see farther, but close to the camera they stay what they are.
    float solid = clamp(even - clear / all, 0.0, 1.0);
    float close = min(through, 1.0);
    close += inside * solid * max(solid - close, 0.0);
    float fog = mix(close, 1.0 - exp(-1.6 * through), away * (1.0 - inside));
    if (sky) {
        fog *= outside;
    } else {
        float own = clamp((dist - LayerCameraStart.w) / max(CameraColorEnd.w - LayerCameraStart.w, 1.0), 0.0, 1.0) * (1.0 - outside);
        fog = max(0.0, 1.0 - (1.0 - fog) / max(1.0 - own, 0.001)) * min(1.0, outside * 12.0);
    }
    fog *= mix(Look.x, 1.0, inside);
    if (fog <= 0.0) {
        return vec4(0.0);
    }
    // Seen from outside, daylight falls on it. The closer the camera's air is to that of the land, the closer to its own colour it is.
    // Where the game's fog hides the edge of the view, the ground has become a part of the sky.
    float edge = sky ? 1.0 : clamp(10.0 * max(dist * flat_, abs(seen.y)) / EyeRange.w - 9.0, 0.0, 1.0);
    // Inside of a land without the game's fog, all that is hidden has the one colour of the sky at the horizon.
    edge = mix(edge, 1.0, inside);
    vec3 color = mix(colorEnd.rgb, CameraColorEnd.rgb, mix(Look.z, max(Look.z, light), edge) * outside);
    return vec4(color, fog);
}

// Fine grain, without which the few colours of a screen would show as stripes. Fog that is solid but for less than a screen can show stays
// solid, or the grain would let what is behind it shine through.
vec4 grainy(vec4 fog, float grain) {
    if (fog.a > 254.5 / 255.0) {
        return vec4(fog.rgb, 1.0);
    }
    return vec4(fog.rgb, clamp(fog.a + (grain - 0.5) / 128.0, 0.0, 1.0));
}
