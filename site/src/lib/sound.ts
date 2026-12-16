let context: AudioContext | null = null;
let enabled = false;
let ringTimer = 0;
let ringing: GainNode | null = null;

function tone(
  frequency: number,
  { at = 0, length = 0.1, volume = 0.08, glideTo = frequency, output }: {
    at?: number;
    length?: number;
    volume?: number;
    glideTo?: number;
    output?: AudioNode;
  } = {},
): void {
  if (!enabled || !context || document.hidden) return;
  const start = context.currentTime + at;
  const oscillator = context.createOscillator();
  const gain = context.createGain();
  oscillator.type = 'triangle';
  oscillator.frequency.setValueAtTime(frequency, start);
  oscillator.frequency.exponentialRampToValueAtTime(glideTo, start + length);
  gain.gain.setValueAtTime(0, start);
  gain.gain.linearRampToValueAtTime(volume, start + 0.01);
  gain.gain.exponentialRampToValueAtTime(0.0001, start + length);
  oscillator.connect(gain).connect(output ?? context.destination);
  oscillator.start(start);
  oscillator.stop(start + length + 0.05);
}

document.addEventListener('visibilitychange', () => {
  if (document.hidden) void context?.suspend();
  else if (enabled) void context?.resume();
});

export const sound = {
  toggle(): boolean {
    enabled = !enabled;
    if (enabled) {
      context ??= new AudioContext();
      void context.resume();
      tone(520, { length: 0.16, glideTo: 780 });
    } else {
      sound.stopRinging();
      void context?.suspend();
    }
    return enabled;
  },
  startRinging(): void {
    sound.stopRinging();
    if (!enabled || !context) return;
    ringing = context.createGain();
    ringing.connect(context.destination);
    const output = ringing;
    const burst = () => {
      [659, 784, 988, 784, 659, 784, 988].forEach((note, index) =>
        tone(note, { at: index * 0.13, length: 0.2, output }),
      );
    };
    burst();
    ringTimer = window.setInterval(burst, 1900);
  },
  stopRinging(): void {
    clearInterval(ringTimer);
    ringing?.disconnect();
    ringing = null;
  },
  chime: () => [784, 988, 784].forEach((note, index) => tone(note, { at: index * 0.12, length: 0.18 })),
  hush: () => tone(240, { length: 0.35, glideTo: 70, volume: 0.1 }),
  wake: () => tone(330, { length: 0.18, glideTo: 660 }),
  sleep: () => tone(440, { length: 0.4, glideTo: 165 }),
};
