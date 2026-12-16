const DAY = 24 * 60;

/** Em minutos desde a meia-noite. Se `end` não vier depois de `start`, termina no dia seguinte. */
export interface TimeRange {
  start: number;
  end: number;
}

export const ROUTINES = {
  work: { start: 9 * 60, end: 18 * 60 },
  night: { start: 22 * 60, end: 7 * 60 },
} as const satisfies Record<string, TimeRange>;

export type RoutineId = keyof typeof ROUTINES;

const contains = ({ start, end }: TimeRange, minute: number) =>
  end > start ? minute >= start && minute < end : minute >= start || minute < end;

/** Sem nenhuma rotina ligada, o bloqueio vale o tempo todo, como em Schedule.kt. */
export function blocksAt(minute: number, ranges: readonly TimeRange[]): boolean {
  return ranges.length === 0 || ranges.some((range) => contains(range, minute % DAY));
}

export function nextStart(minute: number, ranges: readonly TimeRange[]): number {
  const wait = ({ start }: TimeRange) => (start - minute + DAY) % DAY;
  return ranges.reduce((next, range) => (wait(range) < wait(next) ? range : next)).start;
}

export function formatMinutes(minute: number): string {
  const total = Math.floor(minute) % DAY;
  return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`;
}
