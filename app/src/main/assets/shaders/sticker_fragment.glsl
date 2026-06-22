precision mediump float;

varying vec2 vTexCoord;
uniform sampler2D uTexture;
uniform float uAlpha;

void main() {
    vec4 color = texture2D(uTexture, vTexCoord);
    color.a *= uAlpha;
    if (color.a < 0.01) {
        discard;
    }
    gl_FragColor = color;
}
