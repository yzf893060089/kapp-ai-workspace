export function formatDateTime(raw?: string | null): string {
  if (!raw) return '—';
  return raw.replace('T', ' ').slice(0, 16);
}

export function formatDateOnly(raw?: string | null): string {
  if (!raw) return '—';
  return raw.slice(0, 10);
}

export function formatCountdownSeconds(totalSeconds: number): string {
  const clamped = Math.max(0, Math.floor(totalSeconds));
  const mins = Math.floor(clamped / 60);
  const secs = clamped % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export function remainingSecondsUntil(isoTimestamp: string): number {
  const target = Date.parse(isoTimestamp);
  if (Number.isNaN(target)) return 0;
  return Math.max(0, Math.floor((target - Date.now()) / 1000));
}
