import { useRef, type KeyboardEvent, type ReactNode } from 'react';

export interface Option<Key extends string> {
  key: Key; label: ReactNode; title?: string; disabled?: boolean; controls?: string; name?: string;
  /** A property of an option, independent of which one is selected. */
  note?: string;
  disabledReason?: string;
}
export interface Selection<Key extends string> {
  label: string; items: readonly Option<Key>[]; selected: Key;
  onSelect: (key: Key) => void; className?: string;
}

/** One tab stop for a group. Arrow keys skip disabled options and keep focus on the new choice. */
function Options<Key extends string>({ label, items, selected, onSelect, className = '', kind, onReselect }: Selection<Key> & {
  kind: 'tabs' | 'choice' | 'filter'; onReselect?: (key: Key) => void;
}) {
  const tabs = kind === 'tabs';
  const holder = useRef<HTMLDivElement>(null);
  const enabled = items.filter(item => !item.disabled && !item.disabledReason);
  const stop = enabled.find(item => item.key === selected) ?? enabled[0];
  function move(e: KeyboardEvent<HTMLButtonElement>, item: Option<Key>) {
    if (e.altKey || e.ctrlKey || e.metaKey || !enabled.length) return;
    const pos = enabled.indexOf(item);
    const rtl = getComputedStyle(e.currentTarget).direction === 'rtl';
    let index: number;
    switch (e.key) {
      case 'ArrowRight': index = pos + (rtl ? -1 : 1); break;
      case 'ArrowLeft': index = pos + (rtl ? 1 : -1); break;
      case 'ArrowDown': if (tabs) return; index = pos + 1; break;
      case 'ArrowUp': if (tabs) return; index = pos - 1; break;
      case 'Home': index = 0; break;
      case 'End': index = enabled.length - 1; break;
      default: return;
    }
    e.preventDefault();
    const next = enabled[(index + enabled.length) % enabled.length]!;
    const button = holder.current?.children.item(items.indexOf(next)) as HTMLButtonElement | null;
    button?.focus({ preventScroll: true });
    button?.scrollIntoView?.({ block: 'nearest', inline: 'nearest' });
    if (next.key !== selected) onSelect(next.key);
  }
  return <div ref={holder} className={`linen-${kind} ${className}`}
    role={tabs ? 'tablist' : 'radiogroup'} aria-label={label} aria-orientation="horizontal">
    {items.map(item => <button type="button" key={item.key} role={tabs ? 'tab' : 'radio'}
      title={item.title} aria-label={item.name} aria-controls={item.controls} disabled={item.disabled || !!item.disabledReason}
      aria-selected={tabs ? item.key === selected : undefined}
      aria-checked={tabs ? undefined : item.key === selected} tabIndex={stop === item ? 0 : -1}
      onKeyDown={event => move(event, item)} onClick={() => { if (item.key !== selected) onSelect(item.key); else onReselect?.(item.key); }}>
      {item.label}
      {item.note && <small>{item.note}</small>}
      {item.disabledReason && <small>{item.disabledReason}</small>}
    </button>)}
  </div>;
}

export function Tabs<Key extends string>(props: Selection<Key>) {
  return <Options {...props} kind="tabs" />;
}
export function Choice<Key extends string>(props: Selection<Key>) {
  return <Options {...props} kind="choice" />;
}

/** Refine the current results. This is not a second tab bar. */
export function TextFilter<Key extends string>(props: Selection<Key> & { onReselect?: (key: Key) => void }) {
  return <Options {...props} kind="filter" />;
}

/** Multiple independent buttons. Do not give them mutually exclusive radio semantics. */
export function ToggleGroup<Key extends string>({ label, items, selected, onToggle, className = '' }: {
  label: string; items: readonly Option<Key>[]; selected: readonly Key[]; onToggle: (key: Key) => void; className?: string;
}) {
  return <div className={`linen-toggles ${className}`} role="group" aria-label={label}>
    {items.map(item => <button key={item.key} type="button" aria-pressed={selected.includes(item.key)}
      aria-label={item.name} title={item.title} disabled={item.disabled || !!item.disabledReason}
      onClick={() => onToggle(item.key)}>
      {item.label}
      {item.note && <small>{item.note}</small>}
      {item.disabledReason && <small>{item.disabledReason}</small>}
    </button>)}
  </div>;
}
