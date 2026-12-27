#version 330

layout(std140) uniform Numbers {
    vec4 Rows[23];
};

vec4 number(int i) {
    return Rows[i];
}

#moj_import <wildycraft:distant_fog.glsl>
#moj_import <wildycraft:distant_fog_screen.glsl>
