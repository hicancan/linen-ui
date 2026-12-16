import { useLayoutEffect, useRef, type ReactNode } from 'react';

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

/** Shared by static HTML tab bars and the React selection controls. */
function moveSelection(button: HTMLButtonElement, event: KeyboardEvent, tabs: boolean) {
  if (event.altKey || event.ctrlKey || event.metaKey || event.isComposing) return;
  const buttons = Array.from(button.parentElement!.children).filter((child): child is HTMLButtonElement =>
    child instanceof HTMLButtonElement && !child.hidden && !child.disabled && child.getAttribute('aria-disabled') !== 'true');
  const pos = buttons.indexOf(button);
  if (pos < 0) return;
  const rtl = getComputedStyle(button).direction === 'rtl';
  let index: number;
  switch (event.key) {
    case 'ArrowRight': index = pos + (rtl ? -1 : 1); break;
    case 'ArrowLeft': index = pos + (rtl ? 1 : -1); break;
    case 'ArrowDown': if (tabs) return; index = pos + 1; break;
    case 'ArrowUp': if (tabs) return; index = pos - 1; break;
    case 'Home': index = 0; break;
    case 'End': index = buttons.length - 1; break;
    default: return;
  }
  event.preventDefault();
  const next = buttons[(index + buttons.length) % buttons.length]!;
  next.focus({ preventScroll: true });
  next.scrollIntoView?.({ block: 'nearest', inline: 'nearest' });
  if (next.getAttribute(tabs ? 'aria-selected' : 'aria-checked') !== 'true') next.click();
}

/** Attach to the keydown event of a static button with role=tab. */
export function navigateTab(this: HTMLButtonElement, event: KeyboardEvent) {
  moveSelection(this, event, true);
}

/** One tab stop for a group. Arrow keys skip disabled options and keep focus on the new choice. */
function Options<Key extends string>({ label, items, selected, onSelect, className = '', kind, onReselect }: Selection<Key> & {
  kind: 'tabs' | 'choice' | 'filter'; onReselect?: (key: Key) => void;
}) {
  const tabs = kind === 'tabs';
  const enabled = items.filter(item => !item.disabled && !item.disabledReason);
  const stop = enabled.find(item => item.key === selected) ?? enabled[0];
  // A deep link and a resized viewport need the same reveal as the keyboard.
  // Only move this strip. Scrolling the page here also moves the user's reading position.
  const strip = useRef<HTMLDivElement>(null);
  const index = items.findIndex(item => item.key === selected);
  useLayoutEffect(() => {
    const row = strip.current;
    const item = row?.children[index];
    if (!row || !item || kind === 'choice') return;
    const reveal = () => {
      if (row.scrollWidth <= row.clientWidth) return;
      const { left, right } = item.getBoundingClientRect();
      const box = row.getBoundingClientRect();
      const dx = left < box.left ? left - box.left : right > box.right ? right - box.right : 0;
      if (dx) row.scrollLeft += dx;
    };
    reveal();
    const observer = new ResizeObserver(reveal);
    observer.observe(row);
    observer.observe(item);
    return () => observer.disconnect();
  }, [index, selected, kind, items.length]);
  return <div ref={strip} className={`linen-${kind} ${className}`}
    role={tabs ? 'tablist' : 'radiogroup'} aria-label={label} aria-orientation="horizontal">
    {items.map(item => <button type="button" key={item.key} role={tabs ? 'tab' : 'radio'}
      title={item.title} aria-label={item.name} aria-controls={item.controls} disabled={item.disabled || !!item.disabledReason}
      aria-selected={tabs ? item.key === selected : undefined}
      aria-checked={tabs ? undefined : item.key === selected} tabIndex={stop === item ? 0 : -1}
      onKeyDown={event => moveSelection(event.currentTarget, event.nativeEvent, tabs)} onClick={() => { if (item.key !== selected) onSelect(item.key); else onReselect?.(item.key); }}>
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
