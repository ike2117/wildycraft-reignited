#version 150

// The game only knows arrays of single numbers.
uniform float Numbers[92];

vec4 number(int i) {
    return vec4(Numbers[4 * i], Numbers[4 * i + 1], Numbers[4 * i + 2], Numbers[4 * i + 3]);
}

#moj_import <wildycraft:distant_fog.glsl>
#moj_import <wildycraft:distant_fog_screen.glsl>
