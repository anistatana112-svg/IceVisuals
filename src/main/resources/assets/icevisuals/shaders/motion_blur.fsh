#version 150
uniform sampler2D CurrentFrame;
uniform sampler2D HistoryFrame;
layout(std140) uniform BlurSettings {
    vec4 Params;
};
in vec2 texCoord;
out vec4 fragColor;
void main() {
    fragColor = vec4(mix(texture(CurrentFrame, texCoord).rgb,
                         texture(HistoryFrame, texCoord).rgb, Params.x), 1.0);
}
