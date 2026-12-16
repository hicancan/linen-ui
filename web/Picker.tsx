import { useId, useLayoutEffect, useRef, useState, type KeyboardEvent, type ReactNode } from 'react';
import { createPortal } from 'react-dom';
import { Input } from './Forms.js';
import { Sheet } from './Sheet.js';

interface Lookup<Key extends string> {
  label: string; searchLabel: string; empty: string;
  options: readonly { key: Key; label: string; keywords?: string; detail?: string; disabledReason?: string }[];
  selected: Key;
  onSelect: (key: Key) => void;
}

/** Keep focus in the filter. Exploring the list never changes an existing choice. */
export function OptionList<Key extends string>({ label, searchLabel, empty, options, selected, onSelect }: Lookup<Key>) {
  const id = useId();
  const input = useRef<HTMLInputElement>(null);
  const [filter, setFilter] = useState('');
  const [focus, setFocus] = useState<Key>();
  const term = filter.trim().toLocaleLowerCase();
  const results = term ? options.filter(item =>
    [item.label, item.keywords, item.detail].some(text => text?.toLocaleLowerCase().includes(term))) : options;
  const enabled = results.filter(item => !item.disabledReason);
  const active = enabled.find(item => item.key === (focus ?? selected)) ?? enabled[0];
  const index = active ? results.indexOf(active) : -1;
  const target = active ? id + '-' + index : undefined;
  useLayoutEffect(() => {
    // The enclosing dialog is shown by its parent's layout effect after this one.
    if (!target) return;
    const row = document.getElementById(target);
    queueMicrotask(() => {
      if (!row?.isConnected) return;
      const list = row.parentElement!;
      const view = list.getBoundingClientRect();
      const item = row.getBoundingClientRect();
      if (item.top < view.top) list.scrollTop += item.top - view.top;
      else if (item.bottom > view.bottom) list.scrollTop += item.bottom - view.bottom;
    });
  }, [target, term, active?.key]);
  function move(event: KeyboardEvent) {
    if (event.nativeEvent.isComposing || event.altKey || event.metaKey || event.ctrlKey) return;
    if (event.key === 'Enter') {
      event.preventDefault();
      if (active) onSelect(active.key);
      return;
    }
    if (!active || !['ArrowUp', 'ArrowDown', 'PageUp', 'PageDown'].includes(event.key)) return;
    event.preventDefault();
    const step = event.key.startsWith('Page') ? 6 : 1;
    const next = enabled.indexOf(active) + (event.key.endsWith('Up') ? -step : step);
    setFocus(enabled[Math.min(enabled.length - 1, Math.max(0, next))]!.key);
  }
  return <div className="linen-options">
    <Input data-initial-focus type="search" role="combobox" aria-label={searchLabel} aria-controls={id}
      aria-autocomplete="list" aria-expanded="true" aria-activedescendant={target} placeholder={searchLabel}
      ref={input} value={filter} onChange={event => { setFilter(event.target.value); setFocus(undefined); }} onKeyDown={move} />
    <div id={id} role="listbox" aria-label={label}>
      {results.map((item, i) => <div role="option" key={item.key} id={id + '-' + i} data-current={index === i}
        aria-selected={item.key === selected} aria-disabled={!!item.disabledReason}
        onMouseDown={event => event.preventDefault()} onClick={() => {
          if (item.disabledReason) return;
          input.current?.focus({ preventScroll: true });
          onSelect(item.key);
        }}>
        <span className="linen-summary"><span>{item.label}</span>
          {item.detail && <small>{item.detail}</small>}
          {item.disabledReason && <small>{item.disabledReason}</small>}
        </span>
        {item.key === selected && <svg viewBox="0 0 20 20" aria-hidden="true"><path d="m4 10 4 4 8-8" /></svg>}
      </div>)}
    </div>
    {!results.length && <div role="status" className="linen-subtitle">{empty}</div>}
  </div>;
}

/** A long choice opens in a searchable dialog, independent of the caller's form. */
export function Picker<Key extends string>({ closeLabel, className = '', disabled, name, placeholder, ...lookup }: Lookup<Key> & {
  closeLabel: string; className?: string; disabled?: boolean; name?: string; placeholder?: ReactNode;
}) {
  const [open, setOpen] = useState(false);
  const text = lookup.options.find(item => item.key === lookup.selected)?.label;
  const titleId = useId();
  const displayId = useId();
  return <>
    {name && <input name={name} value={lookup.selected} type="hidden" disabled={disabled} />}
    <button type="button" className={`linen-input linen-picker ${className}`} disabled={disabled}
      aria-labelledby={titleId + ' ' + displayId} aria-haspopup="dialog" aria-expanded={open} onClick={() => setOpen(true)}>
      <span id={titleId} hidden>{lookup.label}</span><span id={displayId}>{text ?? placeholder ?? lookup.label}</span>
      <svg viewBox="0 0 20 20" aria-hidden="true"><path d="m5 8 5 5 5-5" /></svg>
    </button>
    {open && createPortal(<Sheet title={lookup.label} closeLabel={closeLabel}
      className="linen-lookup" onClose={() => setOpen(false)}>
      <OptionList {...lookup} onSelect={key => {
        setOpen(false);
        if (key !== lookup.selected) lookup.onSelect(key);
      }} />
    </Sheet>, document.body)}
  </>;
}
