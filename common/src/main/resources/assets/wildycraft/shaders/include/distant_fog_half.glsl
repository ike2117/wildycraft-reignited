// The fog of every second pixel of every second row, without the fine grain of the screen.
void main() {
    ivec2 pixel = 2 * ivec2(gl_FragCoord.xy);
    vec2 size = vec2(textureSize(DepthSampler, 0));
    fragColor = fogAt((vec2(pixel) + 0.5) / size, texelFetch(DepthSampler, pixel, 0).r, grainOf(gl_FragCoord.xy));
}
