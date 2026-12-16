import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { fill } from '../i18n/fill';
import type { Texts } from '../i18n/pt';
import { CALL_MINUTES, DAY_CALLS, DAY_END, DAY_START } from './dayCalls';
import { $ } from './dom';
import { effects } from './effects';
import { formatMinutes } from './schedule';
import { sound } from './sound';

type Plural = { one: string; other: string };

export function startDay({ day }: Texts): void {
  const section = $('[data-day]');
  const count = (text: Plural, total: number) => (total === 1 ? text.one : fill(text.other, { count: total }));
  const details = day.details as Record<string, string>;
  let ringing = -1;

  const sides = (['common', 'yours'] as const).map((id) => {
    const side = $(`[data-side="${id}"]`);
    return {
      side,
      calls: DAY_CALLS.filter((call) => id === 'common' || call.ringsWithApp),
      noticeText: id === 'common' ? day.missed : day.blocked,
      noticeCalls: DAY_CALLS.filter((call) => id === 'common' || !call.ringsWithApp),
      clock: $('[data-side-clock]', side),
      notice: $('[data-notice]', side),
      screen: $('[data-side-ringing]', side),
      name: $('[data-side-name]', side),
      detail: $('[data-side-detail]', side),
      total: $('[data-side-count]', side),
    };
  });

  function show(progress: number): void {
    const minute = DAY_START + (DAY_END - DAY_START) * progress;
    const clock = formatMinutes(Math.floor(minute / 5) * 5);
    $('[data-day-clock]').textContent = clock;
    section.style.setProperty('--progress', progress.toFixed(4));

    const isOn = (call: (typeof DAY_CALLS)[number]) => minute >= call.minute && minute < call.minute + CALL_MINUTES;
    const current = DAY_CALLS.findIndex(isOn);
    if (current !== ringing) {
      ringing = current;
      if (current >= 0) sound.chime();
    }

    for (const { side, calls, noticeText, noticeCalls, ...parts } of sides) {
      const call = calls.find(isOn);
      const rang = calls.filter((item) => item.minute <= minute).length;
      const noticed = noticeCalls.filter((item) => item.minute + CALL_MINUTES <= minute).length;
      side.toggleAttribute('data-on', call !== undefined);
      parts.screen.hidden = call === undefined;
      parts.clock.textContent = clock;
      parts.notice.hidden = noticed === 0;
      parts.notice.textContent = count(noticeText, noticed);
      parts.total.textContent = rang === 0 ? day.none : count(day.count, rang);
      if (!call) continue;
      parts.name.textContent = day.callers[call.who];
      parts.detail.textContent = details[call.who] ?? call.number ?? '';
    }
  }

  const trigger = ScrollTrigger.create({
    trigger: section,
    start: 'top top',
    end: 'bottom bottom',
    onUpdate: ({ progress }) => show(progress),
  });

  /** Sem efeitos, a seção não depende da rolagem: mostra o fim do dia e a lista das ligações. */
  const apply = () => {
    if (effects.enabled) {
      trigger.enable();
      show(trigger.progress);
    } else {
      trigger.disable();
      show(1);
    }
    ScrollTrigger.refresh();
  };
  effects.onChange(apply);
  apply();
}
