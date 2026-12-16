const MINUTE = 60_000;

export const PAUSE_OPTIONS = ['thirtyMinutes', 'oneHour', 'fourHours', 'endOfDay', 'untilResumed'] as const;
export type PauseOption = (typeof PAUSE_OPTIONS)[number];

/** Sem `end`, dura até a pessoa reativar o bloqueio. */
export interface Pause {
  end: number | null;
}

export function startPause(option: PauseOption, now: number): Pause {
  switch (option) {
    case 'thirtyMinutes':
      return { end: now + 30 * MINUTE };
    case 'oneHour':
      return { end: now + 60 * MINUTE };
    case 'fourHours':
      return { end: now + 240 * MINUTE };
    case 'endOfDay':
      return { end: startOfTomorrow(now) };
    case 'untilResumed':
      return { end: null };
  }
}

export function isPaused(pause: Pause | null, now: number): boolean {
  return pause !== null && (pause.end === null || now < pause.end);
}

/** Arredondado para cima, como no app. */
export function minutesLeft(end: number, now: number): number {
  return Math.max(1, Math.ceil((end - now) / MINUTE));
}

/** A meia-noite de hoje para amanhã ainda conta como hoje. */
export function endsAfterToday(end: number, now: number): boolean {
  return end > startOfTomorrow(now);
}

function startOfTomorrow(now: number): number {
  const day = new Date(now);
  return new Date(day.getFullYear(), day.getMonth(), day.getDate() + 1).getTime();
}
