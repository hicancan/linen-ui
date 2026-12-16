import { useId, useLayoutEffect, useRef, useState, type KeyboardEvent } from 'react';
import type { Selection } from './Choice.js';

/** An inline scope or toolbar value. The visible label never contains option metadata.
 * The native top layer keeps the list clear of scrolling and clipping ancestors. */
export function TextPicker<Key extends string>({ label, items, selected, onSelect, className = '', disabled, placeholder }: Selection<Key> & {
  disabled?: boolean; placeholder?: string;
}) {
  const id = useId();
  const trigger = useRef<HTMLButtonElement>(null);
  const panel = useRef<HTMLDivElement>(null);
  const [open, setOpen] = useState(false);
  const enabled = items.filter(item => !item.disabled && !item.disabledReason);
  const current = items.find(item => item.key === selected);
  const initial = enabled.find(item => item === current) ?? enabled[0];

  useLayoutEffect(() => {
    const menu = panel.current, button = trigger.current;
    if (!open || !button || !menu) return;
    const place = () => {
      const anchor = button.getBoundingClientRect();
      const edge = 8, gap = 4, width = document.documentElement.clientWidth;
      const below = innerHeight - anchor.bottom - gap - edge;
      const above = anchor.top - gap - edge;
      const up = below < menu.scrollHeight && above > below;
      menu.style.maxHeight = Math.max(0, Math.min(up ? above : below, innerHeight * .6)) + 'px';
      const x = getComputedStyle(button).direction === 'rtl' ? anchor.right - menu.offsetWidth : anchor.left;
      menu.style.left = Math.max(edge, Math.min(x, width - menu.offsetWidth - edge)) + 'px';
      menu.style.top = (up ? anchor.top - gap - menu.offsetHeight : anchor.bottom + gap) + 'px';
    };
    place();
    const selected = menu.querySelector<HTMLElement>('[tabindex="0"]');
    selected?.focus({ preventScroll: true });
    selected?.scrollIntoView({ block: 'nearest' });
    const resize = new ResizeObserver(place);
    resize.observe(button);
    resize.observe(menu);
    window.addEventListener('resize', place);
    window.addEventListener('scroll', place, true);
    return () => {
      resize.disconnect();
      window.removeEventListener('resize', place);
      window.removeEventListener('scroll', place, true);
    };
  }, [open]);

  function move(event: KeyboardEvent, key: Key) {
    if (event.altKey || event.ctrlKey || event.metaKey || event.nativeEvent.isComposing) return;
    const here = enabled.findIndex(item => item.key === key);
    let next: number;
    switch (event.key) {
      case 'Home': next = 0; break;
      case 'End': next = enabled.length - 1; break;
      case 'ArrowUp': next = here - 1; break;
      case 'ArrowDown': next = here + 1; break;
      default: return;
    }
    event.preventDefault();
    const target = enabled[(next + enabled.length) % enabled.length]!;
    const button = panel.current?.children.item(items.indexOf(target)) as HTMLButtonElement | null;
    button?.focus({ preventScroll: true });
    button?.scrollIntoView({ block: 'nearest' });
  }

  return <>
    <button type="button" ref={trigger} popoverTarget={id} className={`linen-text-picker ${className}`}
      aria-haspopup="listbox" aria-controls={id} aria-expanded={open} disabled={disabled || !initial}
      aria-labelledby={id + '-label ' + id + '-value'}
      onClick={event => {
        // Keep the invoker relationship for native light dismissal. Open the
        // top layer before setting focus, including Enter/Space activation.
        event.preventDefault();
        const menu = panel.current!;
        if (menu.matches(':popover-open')) menu.hidePopover();
        else {
          menu.showPopover();
          setOpen(true);
        }
      }}
      onKeyDown={event => {
        if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
          event.preventDefault();
          if (!open) event.currentTarget.click();
        }
      }}>
      <span hidden id={id + '-label'}>{label}</span>
      <span id={id + '-value'}>{current?.label ?? placeholder ?? label}</span>
      <svg viewBox="0 0 20 20" aria-hidden="true"><path d="m5 8 5 5 5-5" /></svg>
    </button>
    <div ref={panel} id={id} popover="auto" role="listbox" aria-label={label} className="linen-popup"
      onBeforeToggle={event => { if (event.newState === 'closed') setOpen(false); }}
      onBlur={event => {
        if (event.relatedTarget && !event.currentTarget.contains(event.relatedTarget) && event.relatedTarget !== trigger.current)
          event.currentTarget.hidePopover();
      }}>
      {items.map(item => <button key={item.key} type="button" role="option" aria-label={item.name}
        title={item.title} aria-selected={item === current} disabled={item.disabled || !!item.disabledReason}
        tabIndex={item === initial ? 0 : -1} onKeyDown={event => move(event, item.key)}
        onClick={() => {
          panel.current?.hidePopover();
          trigger.current?.focus({ preventScroll: true });
          if (item.key !== selected) onSelect(item.key);
        }}>
        <span>{item.label}</span>
        {item.note && <small>{item.note}</small>}
        {item.disabledReason && <small>{item.disabledReason}</small>}
        {item === current && <svg viewBox="0 0 20 20" aria-hidden="true"><path d="m4 10 4 4 8-8" /></svg>}
      </button>)}
    </div>
  </>;
}
