interface ActivityRingProps {
  label: string;
  valueText: string;
  unitText: string;
  progress: number;
  color: string;
}

export function ActivityRing({ label, valueText, unitText, progress, color }: ActivityRingProps) {
  const radius = 34;
  const circumference = 2 * Math.PI * radius;
  const clamped = Math.max(0, Math.min(1, progress));
  const strokeDashoffset = circumference * (1 - clamped);

  return (
    <div className="flex items-center gap-4 rounded-2xl border border-white/10 bg-elevated/70 p-4">
      <div className="relative flex h-20 w-20 shrink-0 items-center justify-center">
        <svg className="h-20 w-20 -rotate-90" viewBox="0 0 84 84" aria-hidden="true">
          <circle
            cx="42"
            cy="42"
            r={radius}
            fill="none"
            stroke="rgba(255,255,255,0.08)"
            strokeWidth="7"
          />
          <circle
            cx="42"
            cy="42"
            r={radius}
            fill="none"
            stroke={color}
            strokeWidth="7"
            strokeLinecap="round"
            strokeDasharray={circumference}
            strokeDashoffset={strokeDashoffset}
            className="transition-all duration-500"
          />
        </svg>
        <span className="tabular-nums absolute text-xs font-bold text-slate-200">
          {Math.round(clamped * 100)}%
        </span>
      </div>

      <div className="min-w-0">
        <p className="text-xs font-medium text-slate-400">{label}</p>
        <p className="tabular-nums mt-0.5 text-xl font-extrabold text-white">{valueText}</p>
        <p className="tabular-nums text-xs text-slate-400">{unitText}</p>
      </div>
    </div>
  );
}
