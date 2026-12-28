let context: AudioContext | null = null;

export function tone(ok: boolean, enabled: boolean) {
  if (!enabled) return;
  const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
  if (!AudioCtx) return;
  context ??= new AudioCtx();
  const oscillator = context.createOscillator();
  const gain = context.createGain();
  oscillator.type = ok ? "triangle" : "sawtooth";
  oscillator.frequency.value = ok ? 540 : 132;
  gain.gain.value = 0.03;
  oscillator.connect(gain).connect(context.destination);
  oscillator.start();
  gain.gain.exponentialRampToValueAtTime(0.0001, context.currentTime + 0.16);
  oscillator.stop(context.currentTime + 0.17);
}
