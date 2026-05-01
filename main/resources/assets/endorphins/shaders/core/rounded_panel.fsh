#version 150

uniform sampler2D Sampler0;
uniform vec2 uPos;
uniform vec2 uSize;
uniform float radius;
uniform float strokeWidth;
uniform float softness;
uniform float blurRadius;
uniform vec2 framebufferSize;
uniform vec4 fillColor;
uniform vec4 strokeColor;

out vec4 fragColor;

float roundedBoxSdf(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + vec2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

vec4 sampleBlur(vec2 uv, vec2 texel, float blur) {
    if (blur <= 0.001) {
        return texture(Sampler0, uv);
    }

    vec4 color = texture(Sampler0, uv) * 0.19648255;
    vec2 step1 = texel * blur * 1.2;
    vec2 step2 = texel * blur * 2.6;
    vec2 diag1 = texel * blur * 1.35;
    vec2 diag2 = texel * blur * 2.85;

    color += texture(Sampler0, uv + vec2(step1.x, 0.0)) * 0.14756172;
    color += texture(Sampler0, uv - vec2(step1.x, 0.0)) * 0.14756172;
    color += texture(Sampler0, uv + vec2(0.0, step1.y)) * 0.14756172;
    color += texture(Sampler0, uv - vec2(0.0, step1.y)) * 0.14756172;

    color += texture(Sampler0, uv + vec2(step2.x, 0.0)) * 0.07784672;
    color += texture(Sampler0, uv - vec2(step2.x, 0.0)) * 0.07784672;
    color += texture(Sampler0, uv + vec2(0.0, step2.y)) * 0.07784672;
    color += texture(Sampler0, uv - vec2(0.0, step2.y)) * 0.07784672;

    color += texture(Sampler0, uv + vec2(diag1.x, diag1.y)) * 0.05533504;
    color += texture(Sampler0, uv + vec2(-diag1.x, diag1.y)) * 0.05533504;
    color += texture(Sampler0, uv + vec2(diag1.x, -diag1.y)) * 0.05533504;
    color += texture(Sampler0, uv - vec2(diag1.x, diag1.y)) * 0.05533504;

    color += texture(Sampler0, uv + vec2(diag2.x, diag2.y)) * 0.01987315;
    color += texture(Sampler0, uv + vec2(-diag2.x, diag2.y)) * 0.01987315;
    color += texture(Sampler0, uv + vec2(diag2.x, -diag2.y)) * 0.01987315;
    color += texture(Sampler0, uv - vec2(diag2.x, diag2.y)) * 0.01987315;

    return color / 1.7747886;
}

void main() {
    vec2 center = uPos + uSize * 0.5;
    vec2 local = gl_FragCoord.xy - center;
    float dist = roundedBoxSdf(local, uSize * 0.5, radius);
    float outerMask = 1.0 - smoothstep(0.0, softness, dist);
    vec2 uv = gl_FragCoord.xy / framebufferSize;
    vec2 texel = 1.0 / framebufferSize;
    vec4 blurred = sampleBlur(uv, texel, blurRadius);
    vec4 panelFill = vec4(mix(blurred.rgb, fillColor.rgb, fillColor.a), blurred.a + fillColor.a - blurred.a * fillColor.a);

    if (strokeWidth <= 0.001) {
        fragColor = vec4(panelFill.rgb, panelFill.a * outerMask);
        return;
    }

    float innerMask = 1.0 - smoothstep(0.0, softness, dist + strokeWidth);
    float strokeMask = clamp(outerMask - innerMask, 0.0, 1.0);
    vec4 fill = vec4(panelFill.rgb, panelFill.a * innerMask);
    vec4 outline = vec4(strokeColor.rgb, strokeColor.a * strokeMask);
    float outAlpha = outline.a;
    vec3 mixed = mix(fill.rgb, outline.rgb, outAlpha);
    float alpha = max(fill.a, outAlpha);
    fragColor = vec4(mixed, alpha);
}
