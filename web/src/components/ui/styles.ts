const button =
  "inline-flex min-h-10 items-center justify-center gap-2 rounded-control border px-4 text-sm font-medium disabled:cursor-not-allowed disabled:opacity-50";

export const primary = `${button} border-primary bg-primary text-white hover:border-primary-hover hover:bg-primary-hover`;

export const secondary = `${button} border-line bg-surface text-foreground hover:bg-canvas`;

export const danger = `${button} border-danger bg-danger text-white hover:opacity-90`;

export const field =
  "w-full rounded-control border border-control bg-surface px-3 text-foreground placeholder:text-muted";

export const panel = "rounded-panel border border-line bg-surface";

export const iconButton =
  "inline-flex size-10 shrink-0 items-center justify-center rounded-control text-muted hover:bg-canvas hover:text-foreground disabled:cursor-not-allowed disabled:opacity-50";
