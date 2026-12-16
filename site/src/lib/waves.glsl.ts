export const vertex = /* glsl */ `#version 300 es
in vec2 position;
void main() {
  gl_Position = vec4(position, 0.0, 1.0);
}`;

/**
 * Cada onda é uma linha à mesma distância do alvo (mascote ou celular) que anda na direção dele.
 * A agitação a entorta: é alta longe do alvo e zero perto dele. Distâncias em pixels de CSS.
 */
export const fragment = /* glsl */ `#version 300 es
precision highp float;

uniform vec2 uSize;
uniform float uScale;
uniform float uTime;
uniform float uPhase;
uniform vec2 uFocus;
uniform float uRadius;
uniform vec2 uBox;
uniform float uBoxness;
uniform float uReach;
uniform float uSpacing;
uniform vec2 uOrigin;
uniform float uWake;
uniform vec2 uPointer;
uniform float uPush;
uniform float uBurst;
uniform float uFront;
uniform float uRing;
uniform vec4 uQuiet[5];

out vec4 color;

const float TAU = 6.2831853;

float hash(float n) {
  return fract(sin(n * 12.9898) * 43758.5453);
}

// Corda que vibra: valor e inclinação.
vec2 string(float x, float period, float seed, float speed) {
  float cell = floor(x);
  float f = x - cell;
  float h0 = hash(mod(cell, period) + seed);
  float h1 = hash(mod(cell + 1.0, period) + seed);
  float a = sin(h0 * TAU + uTime * speed * (0.6 + h0));
  float b = sin(h1 * TAU + uTime * speed * (0.6 + h1));
  return vec2(mix(a, b, f * f * (3.0 - 2.0 * f)), (b - a) * 6.0 * f * (1.0 - f));
}

float box(vec2 p, vec2 halfSize, float corner) {
  vec2 q = abs(p) - halfSize + corner;
  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - corner;
}

void main() {
  vec2 p = vec2(gl_FragCoord.x, uSize.y * uScale - gl_FragCoord.y) / uScale;
  vec2 q = p - uFocus;
  float len = max(length(q), 1.0);
  float angle = atan(q.y, q.x);

  float lobes = cos(12.0 * (angle - uTime * 0.13)) * 0.05 * exp(-max(len - uRadius, 0.0) / 160.0);
  float d = mix(len - uRadius * (1.0 + lobes), box(q, uBox, 48.0), uBoxness);

  vec2 m = p - uPointer;
  float touch = exp(-dot(m, m) / 24000.0) * uPush;
  d -= touch * 70.0 * dot(q / len, m / max(length(m), 1.0));

  float awakeEdge = uWake * (1.0 + 0.04 * cos(12.0 * atan(p.y - uOrigin.y, p.x - uOrigin.x)));
  float awake = uWake <= 0.0 ? 0.0 : clamp((awakeEdge - length(p - uOrigin)) * uScale + 0.5, 0.0, 1.0);

  float noise = smoothstep(0.06, 1.0, d / uReach);
  noise = mix(noise, 0.45 + 0.55 * noise, awake);
  noise += uBurst * exp(-pow((d - uFront) / 110.0, 2.0)) + uRing * exp(-max(d, 0.0) / 240.0) + touch * 0.7;

  float quiet = 0.0;
  for (int i = 0; i < 5; i++) {
    if (uQuiet[i].z <= 0.0) continue;
    quiet = max(quiet, 1.0 - smoothstep(-8.0, 76.0, box(p - uQuiet[i].xy, uQuiet[i].zw, 20.0)));
  }
  noise = min(noise, 1.5) * (1.0 - 0.9 * quiet);

  vec3 ground = mix(vec3(0.071, 0.247, 0.188), vec3(1.0, 0.784, 0.310), awake);
  vec3 soft = mix(vec3(0.20, 0.45, 0.33), vec3(0.86, 0.56, 0.10), awake);
  vec3 loud = mix(vec3(0.725, 0.949, 0.631), vec3(1.0, 0.965, 0.871), awake);

  vec3 result = ground;
  float turn = angle / TAU + 0.5;
  float nearest = floor((d + uPhase) / uSpacing + 0.5);
  float amplitude = noise * uSpacing * 2.0;

  for (int j = -2; j <= 2; j++) {
    float id = nearest + float(j);
    float rest = id * uSpacing - uPhase;
    if (rest < 0.0) continue;
    float seed = mod(id, 257.0) * 3.17;

    vec2 speech = string(turn * 9.0, 9.0, seed, 0.9);
    float voice = 0.12 + 0.88 * smoothstep(-0.1, 0.8, speech.x);
    vec2 low = string(turn * 80.0, 80.0, seed + 1.3, 5.0);
    vec2 high = string(turn * 190.0, 190.0, seed + 2.9, 9.0);
    float shift = amplitude * voice * (low.x * 0.6 + high.x * 0.4);
    float slope = amplitude * voice * (low.y * 48.0 + high.y * 76.0) / (TAU * len);

    float distance = abs(d - rest - shift) / sqrt(1.0 + slope * slope);
    float width = mix(0.7, 2.5, min(noise, 1.0));
    float line = 1.0 - smoothstep(width - 0.5 / uScale, width + 0.9 / uScale, distance);
    vec3 tone = mix(soft, loud, clamp(noise * 1.1 - 0.1 + (hash(seed) - 0.5) * 0.9, 0.0, 1.0));
    float strength = smoothstep(0.0, uSpacing * 2.5, rest) * (1.0 - 0.94 * quiet);
    result = mix(result, tone, line * strength);
  }
  color = vec4(result, 1.0);
}`;
