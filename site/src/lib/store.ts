import { decideCall, type Decision } from './decision';
import { isPaused, startPause, type Pause, type PauseOption } from './pause';

export interface Caller {
  id: string;
  number: string | null;
  isContact: boolean;
}

export interface BlockedCall {
  id: number;
  number: string | null;
  at: number;
}

export type Answer = 'answered' | 'declined' | 'missed';

export type CallState =
  | { phase: 'idle' }
  | { phase: 'checking'; caller: Caller }
  | { phase: 'ringing'; caller: Caller; decision: Decision }
  | { phase: 'blocked'; caller: Caller; decision: Decision }
  | { phase: 'ended'; caller: Caller; decision: Decision; answer: Answer };

export interface State {
  pause: Pause | null;
  allowed: ReadonlySet<string>;
  history: readonly BlockedCall[];
  call: CallState;
}

const CHECK_MS = 850;
const RING_MS = 12_000;

const initial: State = { pause: null, allowed: new Set(), history: [], call: { phase: 'idle' } };

let state = initial;
let callTimer = 0;
let pauseTimer = 0;
let nextId = 1;
const listeners = new Set<(state: State, previous: State) => void>();

export const getState = (): State => state;

export function subscribe(listener: (state: State, previous: State) => void): void {
  listeners.add(listener);
  listener(state, state);
}

function update(change: Partial<State>): void {
  const previous = state;
  state = { ...state, ...change };
  listeners.forEach((listener) => listener(state, previous));
}

export function pauseFor(option: PauseOption): void {
  const now = Date.now();
  const pause = startPause(option, now);
  clearTimeout(pauseTimer);
  if (pause.end !== null) pauseTimer = window.setTimeout(resume, pause.end - now);
  update({ pause });
}

export function resume(): void {
  clearTimeout(pauseTimer);
  update({ pause: null });
}

/** O relógio da página para quando o celular dorme, então a pausa pode já ter acabado. */
export function dropExpiredPause(): void {
  if (state.pause && !isPaused(state.pause, Date.now())) resume();
}

export function toggleAllowed(number: string): void {
  const allowed = new Set(state.allowed);
  if (!allowed.delete(number)) allowed.add(number);
  update({ allowed });
}

export function call(caller: Caller): void {
  clearTimeout(callTimer);
  update({ call: { phase: 'checking', caller } });
  callTimer = window.setTimeout(() => resolve(caller), CHECK_MS);
}

function resolve(caller: Caller): void {
  dropExpiredPause();
  const now = Date.now();
  const decision = decideCall({
    number: caller.number,
    isContact: caller.isContact,
    allowed: state.allowed,
    pause: state.pause,
    offHours: false,
    isReturn: false,
    now,
  });
  if (decision.rings) {
    update({ call: { phase: 'ringing', caller, decision } });
    callTimer = window.setTimeout(() => endCall('missed'), RING_MS);
  } else {
    update({
      call: { phase: 'blocked', caller, decision },
      history: [{ id: nextId++, number: caller.number, at: now }, ...state.history],
    });
  }
}

export function endCall(answer: Answer): void {
  if (state.call.phase !== 'ringing') return;
  clearTimeout(callTimer);
  update({ call: { ...state.call, phase: 'ended', answer } });
}

export function reset(): void {
  clearTimeout(callTimer);
  clearTimeout(pauseTimer);
  update({ ...initial, call: { phase: 'idle' } });
}
