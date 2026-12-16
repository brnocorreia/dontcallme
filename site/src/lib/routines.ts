import { fill } from '../i18n/fill';
import type { Texts } from '../i18n/pt';
import { $, $$ } from './dom';
import { Mascot } from './mascot';
import { blocksAt, formatMinutes, nextStart, ROUTINES, type RoutineId } from './schedule';

type Color = [number, number, number];

/** Céu em cima, céu embaixo e morro, por hora. */
const SKY: [hour: number, top: Color, low: Color, hill: Color][] = [
  [0, [11, 20, 48], [35, 46, 92], [10, 30, 38]],
  [4.5, [16, 27, 62], [66, 62, 116], [12, 36, 42]],
  [6.2, [88, 110, 176], [255, 176, 138], [36, 78, 70]],
  [8.5, [84, 166, 222], [206, 234, 240], [52, 122, 82]],
  [15.5, [72, 154, 216], [190, 226, 238], [48, 116, 78]],
  [18, [98, 98, 168], [255, 158, 110], [38, 74, 66]],
  [19.8, [30, 36, 84], [112, 76, 124], [16, 42, 48]],
  [24, [11, 20, 48], [35, 46, 92], [10, 30, 38]],
];

export function startRoutines(texts: Texts): void {
  const { routines, status } = texts;
  const section = $('[data-routines]');
  const slider = $<HTMLInputElement>('#routine-time');
  const switches = $$('[data-routine]', section) as HTMLInputElement[];
  const mascot = new Mascot($<SVGSVGElement>('[data-mascot]', section));

  function show(): void {
    const minute = Number(slider.value);
    const ranges = switches.filter((input) => input.checked).map((input) => ROUTINES[input.dataset.routine as RoutineId]);
    const blocks = blocksAt(minute, ranges);
    const time = formatMinutes(minute);
    const state = blocks ? status.asleep : routines.offHours;

    section.dataset.mood = blocks ? 'asleep' : 'awake';
    mascot.setMood(blocks ? 'asleep' : 'awake');
    $('[data-routine-time]').textContent = time;
    $('[data-routine-status]').textContent = state;
    $('[data-routine-text]').textContent =
      ranges.length === 0
        ? routines.always
        : blocks
          ? routines.activeText
          : fill(routines.offHoursText, { time: formatMinutes(nextStart(minute, ranges)) });
    slider.setAttribute('aria-valuetext', fill(routines.value, { time, status: state }));

    paintSky(minute);
    paintBands((at) => blocksAt(at, ranges));
  }

  function paintSky(minute: number): void {
    const hour = minute / 60;
    const index = SKY.findIndex(([start]) => start > hour);
    const [from, to] = [SKY[index - 1], SKY[index]];
    const progress = (hour - from[0]) / (to[0] - from[0]);
    const mix = (a: Color, b: Color) => `rgb(${a.map((value, i) => Math.round(value + (b[i] - value) * progress)).join(' ')})`;
    const { style } = section;
    style.setProperty('--sky-top', mix(from[1], to[1]));
    style.setProperty('--sky-low', mix(from[2], to[2]));
    style.setProperty('--hill', mix(from[3], to[3]));
    style.setProperty('--night', String(Math.min(1, Math.max(0, (Math.abs(hour - 12.4) - 6.6) / 2))));
    const x = minute / 1439;
    style.setProperty('--x', x.toFixed(4));
    style.setProperty('--y', ((2 * x - 1) ** 2).toFixed(4));
  }

  /** Em destaque na linha do tempo, os horários em que o bloqueio vale. */
  function paintBands(blocks: (minute: number) => boolean): void {
    const stops: string[] = [];
    for (let hour = 0; hour < 24; hour++) {
      const color = blocks(hour * 60) ? 'var(--mark)' : 'color-mix(in srgb, var(--on-card) 24%, transparent)';
      stops.push(`${color} ${(hour / 24) * 100}% ${((hour + 1) / 24) * 100}%`);
    }
    $('[data-bands]').style.background = `linear-gradient(90deg, ${stops.join(', ')})`;
  }

  slider.addEventListener('input', show);
  switches.forEach((input) => input.addEventListener('change', show));
  show();
}
