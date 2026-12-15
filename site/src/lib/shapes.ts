/**
 * Formas do mascote (MaterialShapes), tiradas de docs/images/mascote-*.svg e guardadas como a
 * distância do centro em cada direção. Assim, ir de uma à outra é só interpolar os raios.
 */
const COOKIE =
  'M24.00,1.50C24.98,1.50 25.94,2.05 26.80,2.70C27.67,3.34 28.44,3.99 29.30,4.22C30.16,4.45 31.15,4.28 32.22,4.15C33.29,4.02 34.40,4.02 35.25,4.51C36.10,5.01 36.66,5.96 37.08,6.95C37.50,7.94 37.85,8.89 38.48,9.52C39.11,10.15 40.06,10.50 41.05,10.92C42.04,11.34 42.99,11.90 43.49,12.75C43.98,13.60 43.98,14.71 43.85,15.78C43.72,16.85 43.55,17.84 43.78,18.70C44.01,19.56 44.66,20.33 45.30,21.20C45.95,22.06 46.50,23.02 46.50,24.00C46.50,24.98 45.95,25.94 45.30,26.80C44.66,27.67 44.01,28.44 43.78,29.30C43.55,30.16 43.72,31.15 43.85,32.22C43.98,33.29 43.98,34.40 43.49,35.25C42.99,36.10 42.04,36.66 41.05,37.08C40.06,37.50 39.11,37.85 38.48,38.48C37.85,39.11 37.50,40.06 37.08,41.05C36.66,42.04 36.10,42.99 35.25,43.49C34.40,43.98 33.29,43.98 32.22,43.85C31.15,43.72 30.16,43.55 29.30,43.78C28.44,44.01 27.67,44.66 26.80,45.30C25.94,45.95 24.98,46.50 24.00,46.50C23.02,46.50 22.06,45.95 21.20,45.30C20.33,44.66 19.56,44.01 18.70,43.78C17.84,43.55 16.85,43.72 15.78,43.85C14.71,43.98 13.60,43.98 12.75,43.49C11.90,42.99 11.34,42.04 10.92,41.05C10.50,40.06 10.15,39.11 9.52,38.48C8.89,37.85 7.94,37.50 6.95,37.08C5.96,36.66 5.01,36.10 4.51,35.25C4.02,34.40 4.02,33.29 4.15,32.22C4.28,31.15 4.45,30.16 4.22,29.30C3.99,28.44 3.34,27.67 2.70,26.80C2.05,25.94 1.50,24.98 1.50,24.00C1.50,23.02 2.05,22.06 2.70,21.20C3.34,20.33 3.99,19.56 4.22,18.70C4.45,17.84 4.28,16.85 4.15,15.78C4.02,14.71 4.02,13.60 4.51,12.75C5.01,11.90 5.96,11.34 6.95,10.92C7.94,10.50 8.89,10.15 9.52,9.52C10.15,8.89 10.50,7.94 10.92,6.95C11.34,5.96 11.90,5.01 12.75,4.51C13.60,4.02 14.71,4.02 15.78,4.15C16.85,4.28 17.84,4.45 18.70,4.22C19.56,3.99 20.33,3.34 21.20,2.70C22.06,2.05 23.02,1.50 24.00,1.50Z';
const SUNNY =
  'M28.47,1.95C29.91,2.24 31.13,3.41 32.08,4.70C33.02,5.99 33.76,7.24 34.81,7.95C35.86,8.66 37.30,8.87 38.85,9.26C40.40,9.65 41.94,10.34 42.75,11.57C43.57,12.80 43.60,14.48 43.36,16.06C43.12,17.64 42.75,19.05 42.99,20.29C43.23,21.54 44.11,22.70 44.92,24.08C45.74,25.45 46.34,27.03 46.05,28.47C45.76,29.91 44.59,31.13 43.30,32.08C42.01,33.02 40.76,33.76 40.05,34.81C39.34,35.86 39.13,37.30 38.74,38.85C38.35,40.40 37.66,41.94 36.43,42.75C35.20,43.57 33.52,43.60 31.94,43.36C30.36,43.12 28.95,42.75 27.71,42.99C26.46,43.23 25.30,44.11 23.92,44.92C22.55,45.74 20.97,46.34 19.53,46.05C18.09,45.76 16.87,44.59 15.92,43.30C14.98,42.01 14.24,40.76 13.19,40.05C12.14,39.34 10.70,39.13 9.15,38.74C7.60,38.35 6.06,37.66 5.25,36.43C4.43,35.20 4.40,33.52 4.64,31.94C4.88,30.36 5.25,28.95 5.01,27.71C4.77,26.46 3.89,25.30 3.08,23.92C2.26,22.55 1.66,20.97 1.95,19.53C2.24,18.09 3.41,16.87 4.70,15.92C5.99,14.98 7.24,14.24 7.95,13.19C8.66,12.14 8.87,10.70 9.26,9.15C9.65,7.60 10.34,6.06 11.57,5.25C12.80,4.43 14.48,4.40 16.06,4.64C17.64,4.88 19.05,5.25 20.29,5.01C21.54,4.77 22.70,3.89 24.08,3.08C25.45,2.26 27.03,1.66 28.47,1.95Z';

const CENTER = 24;
const SAMPLES = 180;

export type Radii = readonly number[];

export const asleepBody = toRadii(COOKIE);
export const awakeBody = toRadii(SUNNY);

function toRadii(path: string): Radii {
  const numbers = path.match(/-?[\d.]+/g)!.map(Number);
  const polar: [angle: number, radius: number][] = [];
  let [x0, y0] = numbers;
  for (let i = 2; i < numbers.length; i += 6) {
    const [x1, y1, x2, y2, x3, y3] = numbers.slice(i, i + 6);
    for (let step = 0; step < 12; step++) {
      const t = step / 12;
      const u = 1 - t;
      const x = u ** 3 * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t ** 3 * x3 - CENTER;
      const y = u ** 3 * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t ** 3 * y3 - CENTER;
      polar.push([(Math.atan2(y, x) + 2 * Math.PI) % (2 * Math.PI), Math.hypot(x, y)]);
    }
    [x0, y0] = [x3, y3];
  }
  polar.sort((a, b) => a[0] - b[0]);
  const first = polar[0];
  const last = polar[polar.length - 1];
  polar.unshift([last[0] - 2 * Math.PI, last[1]]);
  polar.push([first[0] + 2 * Math.PI, first[1]]);

  let cursor = 0;
  return Array.from({ length: SAMPLES }, (_, index) => {
    const angle = (index / SAMPLES) * 2 * Math.PI;
    while (polar[cursor + 1][0] < angle) cursor++;
    const [a0, r0] = polar[cursor];
    const [a1, r1] = polar[cursor + 1];
    return r0 + ((r1 - r0) * (angle - a0)) / (a1 - a0 || 1);
  });
}

export function mixRadii(from: Radii, to: Radii, progress: number): Radii {
  return from.map((radius, index) => radius + (to[index] - radius) * progress);
}

/** Centrada na origem. */
export function radiiToPath(radii: Radii): string {
  const points = radii.map((radius, index) => {
    const angle = (index / radii.length) * 2 * Math.PI;
    return `${(Math.cos(angle) * radius).toFixed(2)} ${(Math.sin(angle) * radius).toFixed(2)}`;
  });
  return `M${points.join('L')}Z`;
}

/** Borda ondulada com `lobes` pontas, para os avatares. */
export function cookiePath(lobes: number, depth: number, radius: number): string {
  return radiiToPath(
    Array.from({ length: 96 }, (_, index) => {
      const angle = (index / 96) * 2 * Math.PI;
      return radius * (1 - depth + depth * Math.cos(lobes * angle));
    }),
  );
}
