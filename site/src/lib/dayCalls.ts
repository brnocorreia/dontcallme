import { formatNumber } from './callers';
import { decideCall } from './decision';

type Who = 'telemarketing' | 'mother' | 'school' | 'unknown' | 'hidden';

const calls: { at: number; who: Who; number: string | null }[] = [
  { at: 8.2, who: 'telemarketing', number: '03030001234' },
  { at: 9.5, who: 'unknown', number: '21900007130' },
  { at: 10.7, who: 'mother', number: '11900007788' },
  { at: 12.1, who: 'hidden', number: null },
  { at: 13.3, who: 'telemarketing', number: '03030001234' },
  { at: 14.6, who: 'unknown', number: '31900002266' },
  { at: 15.9, who: 'school', number: '1120000150' },
  { at: 17.2, who: 'telemarketing', number: '08000000199' },
  { at: 18.6, who: 'unknown', number: '21900007130' },
  { at: 20, who: 'telemarketing', number: '03030001234' },
];

const allowed = new Set(['1120000150']);

export const DAY_START = 7 * 60;
export const DAY_END = 21.5 * 60;
/** Quanto tempo, no relógio da seção, cada ligação fica na tela. */
export const CALL_MINUTES = 38;

export const DAY_CALLS = calls.map(({ at, who, number }) => ({
  minute: Math.round(at * 60),
  who,
  number: number && formatNumber(number),
  ringsWithApp: decideCall({
    number,
    isContact: who === 'mother',
    allowed,
    pause: null,
    offHours: false,
    isReturn: false,
    now: 0,
  }).rings,
}));
