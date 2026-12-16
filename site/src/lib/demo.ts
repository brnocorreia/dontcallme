import { fill } from '../i18n/fill';
import type { Texts } from '../i18n/pt';
import { CALLERS, formatNumber, type CallerId } from './callers';
import { RULES, type Decision } from './decision';
import { $, $$ } from './dom';
import { effects } from './effects';
import { endsAfterToday, minutesLeft, type Pause, type PauseOption } from './pause';
import {
  call,
  dropExpiredPause,
  endCall,
  getState,
  pauseFor,
  reset,
  resume,
  subscribe,
  toggleAllowed,
  type Answer,
  type BlockedCall,
  type CallState,
  type State,
} from './store';

export function startDemo(texts: Texts): void {
  const { app, demo, lang } = texts;
  const time = new Intl.DateTimeFormat(lang, { hour: '2-digit', minute: '2-digit' });
  const weekday = new Intl.DateTimeFormat(lang, { weekday: 'long' });

  const phone = $('[data-phone]');
  const scroller = $('[data-scroller]');
  const list = $('[data-list]');
  const incoming = $('[data-incoming]');
  const callers = $('[data-callers]');
  const nameOf = (id: string) => demo.people[id as CallerId].name;
  const callerOf = (number: string | null) => CALLERS.find((caller) => caller.number === number)!;

  $$('[data-caller]').forEach((button) => {
    button.addEventListener('click', () => {
      call(CALLERS.find(({ id }) => id === button.dataset.caller)!);
      showPhone();
    });
  });
  $$('[data-pause]').forEach((button) => {
    button.addEventListener('click', () => {
      pauseFor(button.dataset.pause as PauseOption);
    });
  });
  $('[data-resume]').addEventListener('click', resume);
  $$('[data-answer]', incoming).forEach((button) => {
    button.addEventListener('click', () => endCall(button.dataset.answer as Answer));
  });
  $('[data-reset]').addEventListener('click', () => {
    reset();
    scroller.scrollTo({ top: 0 });
  });

  /** No celular, o aparelho da demonstração pode estar abaixo da dobra. */
  function showPhone(): void {
    const { top, bottom } = phone.getBoundingClientRect();
    const visible = Math.min(bottom, window.innerHeight) - Math.max(top, 0);
    if (visible >= (bottom - top) * 0.95) return;
    const first = top < callers.getBoundingClientRect().top ? phone : callers;
    first.scrollIntoView({ block: 'start', behavior: effects.enabled ? 'smooth' : 'auto' });
  }

  function say(title: string, ...lines: (string | undefined)[]): void {
    $('[data-result-title]').textContent = title;
    $('[data-result-text]').textContent = lines.filter(Boolean).join(' ');
  }

  function showCall(state: CallState): void {
    const { result, reasons, tips } = demo;
    const current = state.phase === 'idle' ? null : state.caller.id;
    $$('[data-caller]').forEach((button) =>
      button.toggleAttribute('data-current', state.phase !== 'ended' && button.dataset.caller === current),
    );
    showIncoming(state);
    showRules('decision' in state ? state.decision : null);

    switch (state.phase) {
      case 'idle':
        return say(result.idleTitle, result.idleText);
      case 'checking':
        return say(result.checkingTitle, result.checkingText);
      case 'ringing':
        return say(result.ringing, `${nameOf(state.caller.id)}.`, reasons[state.decision.reason]);
      case 'ended':
        return say(result.rang, result[state.answer], reasons[state.decision.reason]);
      case 'blocked':
        return say(result.blocked, reasons[state.decision.reason], (tips as Record<string, string>)[state.caller.id]);
    }
  }

  function showIncoming(state: CallState): void {
    const ringing = state.phase === 'ringing';
    const hadFocus = incoming.contains(document.activeElement);
    const appHadFocus = $('[data-app]').contains(document.activeElement);
    phone.toggleAttribute('data-ringing', ringing);
    $('[data-app]').inert = ringing;
    incoming.hidden = !ringing;
    if (ringing) {
      const { id, number } = state.caller;
      $$('[data-avatar]', incoming).forEach((avatar) => (avatar.hidden = avatar.dataset.avatar !== id));
      $('[data-incoming-name]').textContent = nameOf(id);
      $('[data-incoming-detail]').textContent = number ? formatNumber(number) : demo.people.hidden.detail;
      if (appHadFocus) $('[data-answer]', incoming).focus({ preventScroll: true });
    } else if (hadFocus && state.phase !== 'idle') {
      $(`[data-caller="${state.caller.id}"]`).focus({ preventScroll: true });
    }
  }

  function showRules(decision: Decision | null): void {
    const stop = decision?.rings ? RULES.indexOf(decision.reason) : RULES.length;
    RULES.forEach((rule, index) => {
      const item = $(`[data-rule="${rule}"]`);
      const answer = !decision || index > stop ? null : index === stop ? 'yes' : 'no';
      item.style.setProperty('--step', String(index));
      if (answer) item.dataset.answer = answer;
      else delete item.dataset.answer;
      $('[data-verdict]', item).textContent = answer ? demo.rules[answer] : '';
    });
    $('[data-rule-none]').toggleAttribute('data-hit', decision?.rings === false);
  }

  function showPause(pause: Pause | null): void {
    phone.dataset.mood = pause ? 'awake' : 'asleep';
    $('[data-app-title]').textContent = pause ? texts.status.awake : texts.status.asleep;
    $('[data-app-description]').textContent = pause ? app.pausedDescription : app.activeDescription;
    const options = $('[data-pause-options]');
    const countdown = $('[data-countdown]');
    const hadFocus = (pause ? options : countdown).contains(document.activeElement);
    options.hidden = pause !== null;
    countdown.hidden = pause === null;
    if (hadFocus) $(pause ? '[data-resume]' : '[data-pause]').focus({ preventScroll: true });
    showTime();
  }

  function showTime(): void {
    const now = Date.now();
    $('[data-clock]').textContent = time.format(now);
    const { pause } = getState();
    if (!pause) return;
    const { end } = pause;
    $('[data-resume]').textContent = end === null ? app.resume : app.endPause;
    $('[data-remaining]').hidden = end === null;
    if (end === null) {
      $('[data-resumes]').textContent = app.endless;
      return;
    }
    const minutes = minutesLeft(end, now);
    $('[data-remaining]').textContent =
      minutes < 60
        ? fill(app.minutes, { minutes })
        : fill(app.hours, { hours: Math.floor(minutes / 60), minutes: String(minutes % 60).padStart(2, '0') });
    $('[data-resumes]').textContent = fill(endsAfterToday(end, now) ? app.resumesOn : app.resumesAt, {
      day: weekday.format(end),
      time: time.format(end),
    });
  }

  function historyItem({ id, number, at }: BlockedCall): HTMLLIElement {
    const item = document.createElement('li');
    item.dataset.id = String(id);
    const avatar = $<HTMLTemplateElement>(`[data-avatar-template="${callerOf(number).id}"]`);
    const label = document.createElement('div');
    const title = document.createElement('strong');
    title.textContent = number ? formatNumber(number) : app.hiddenNumber;
    const moment = document.createElement('span');
    moment.textContent = fill(app.today, { time: time.format(at) });
    label.append(title, moment);
    item.append(avatar.content.cloneNode(true), label);
    if (number) {
      const allow = document.createElement('button');
      allow.type = 'button';
      allow.dataset.allow = number;
      allow.addEventListener('click', () => toggleAllowed(number));
      item.append(allow);
    }
    return item;
  }

  function showHistory({ history }: State): void {
    const shown = new Set($$('li', list).map((item) => item.dataset.id));
    if (history.length === 0) list.replaceChildren();
    for (const blocked of [...history].reverse()) {
      if (shown.has(String(blocked.id))) continue;
      const item = historyItem(blocked);
      item.classList.toggle('new', effects.enabled);
      item.addEventListener('animationend', () => item.classList.remove('new'));
      list.prepend(item);
    }
    list.hidden = history.length === 0;
    $('[data-empty]').hidden = history.length > 0;
    $('[data-count]').hidden = history.length === 0;
    $('[data-count]').textContent = fill(app.historyCount, { count: history.length });
    if (history.length > 0) revealNewest();
  }

  function revealNewest(): void {
    const newest = list.firstElementChild!.getBoundingClientRect();
    const view = scroller.getBoundingClientRect();
    const hidden = newest.bottom + 12 - view.bottom;
    if (hidden > 0 || newest.top < view.top) {
      scroller.scrollBy({ top: hidden, behavior: effects.enabled ? 'smooth' : 'auto' });
    }
  }

  function showAllowed({ allowed }: State): void {
    $$('[data-allow]', list).forEach((button) => {
      const number = button.dataset.allow!;
      const on = allowed.has(number);
      button.classList.toggle('on', on);
      button.textContent = on ? app.allowed : app.allow;
      button.setAttribute('aria-label', fill(on ? app.allowedNumber : app.allowNumber, { number: formatNumber(number) }));
    });
  }

  function announceChange(state: State, previous: State): void {
    const { result } = demo;
    const added = [...state.allowed].find((number) => !previous.allowed.has(number));
    const removed = [...previous.allowed].find((number) => !state.allowed.has(number));
    if (added) say(result.allowedNow, fill(result.allowedNowText, { name: nameOf(callerOf(added).id) }));
    else if (removed) {
      const text = state.pause ? result.removedWhilePausedText : result.removedText;
      say(result.removed, fill(text, { name: nameOf(callerOf(removed).id) }));
    }
    else if (state.pause && !previous.pause) say(result.pausedNow, result.pausedNowText);
    else if (!state.pause && previous.pause) say(result.resumedNow, result.resumedNowText);
    else return;
    showRules(null);
    $$('[data-current]').forEach((button) => button.removeAttribute('data-current'));
  }

  subscribe((state, previous) => {
    const first = state === previous;
    if (first || state.pause !== previous.pause) showPause(state.pause);
    if (first || state.history !== previous.history) showHistory(state);
    if (first || state.history !== previous.history || state.allowed !== previous.allowed) showAllowed(state);
    if (first || state.call !== previous.call) showCall(state.call);
    else if (state.call.phase !== 'ringing' && state.call.phase !== 'checking') announceChange(state, previous);
  });

  setInterval(() => {
    dropExpiredPause();
    showTime();
  }, 10_000);
  document.addEventListener('visibilitychange', () => {
    if (document.hidden) return;
    dropExpiredPause();
    showTime();
  });
}
