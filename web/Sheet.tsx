import { useId, useLayoutEffect, useRef, type CSSProperties, type ReactNode } from 'react';
import { anchor, replaceSheetRoute, trail, useSurface } from './Surface.js';

interface SheetProps {
  title: ReactNode;
  closeLabel: string;
  /** Stable screen key for a menu. Child screens share the first trigger as their anchor. */
  menu?: string;
  top?: ReactNode;
  className?: string;
  layerClassName?: string;
  style?: CSSProperties;
  onClose: () => void;
  children: ReactNode;
}
type Navigation = { onBack?: () => void; backLabel: string } | { onBack?: undefined; backLabel?: undefined };

function place(panel: HTMLElement) {
  const target = anchor()?.getBoundingClientRect();
  const rect = panel.parentElement!.getBoundingClientRect();
  const point = target && target.width > 0 && target.height <= 96;
  const right = point ? rect.right - target.right : 20;
  const top = point ? target.bottom + 8 - rect.top : 60;
  panel.style.setProperty('--linen-menu-right', Math.max(14, Math.min(right, rect.width - panel.offsetWidth - 14)) + 'px');
  panel.style.setProperty('--linen-menu-top', Math.max(12, Math.min(top, rect.height - 310)) + 'px');
}

/** Native modal while editing, modeless when anchored. data-action gives a row its return focus. */
export function Sheet({ menu, title, closeLabel, backLabel, top, className = '', layerClassName = '', style, onClose, onBack, children }: SheetProps & Navigation) {
  const titleId = useId();
  const layer = useRef<HTMLDialogElement>(null);
  const panel = useRef<HTMLElement>(null);
  useSurface(layer, onBack ?? onClose, menu ? onClose : undefined);
  useLayoutEffect(() => {
    const node = panel.current!;
    const position = () => place(node);
    if (menu) {
      position();
      window.addEventListener('resize', position);
    }
    const saved = menu && trail.get(menu);
    const item = saved && Array.from(node.querySelectorAll<HTMLElement>('[data-action]'))
      .find(link => link.dataset.action === saved.key);
    if (item && menu) {
      node.scrollTop = saved.scroll;
      item.focus({ preventScroll: true });
      trail.delete(menu);
    } else {
      node.scrollTop = 0;
      const initial = node.querySelector<HTMLElement>('[data-initial-focus]');
      (initial ?? node).focus({ preventScroll: true });
    }
    return () => window.removeEventListener('resize', position);
  }, [menu]);
  return <dialog className={`linen-overlay ${layerClassName}`} data-menu={menu} ref={layer} role="dialog"
    aria-labelledby={titleId} onCancel={event => {
      event.stopPropagation();
      event.preventDefault();
      (onBack ?? onClose)();
    }} onClick={event => { if (event.target === layer.current) onClose(); }}>
    <section className={`linen-sheet ${className}`} style={style} ref={panel} tabIndex={-1} onClickCapture={event => {
      const key = event.target instanceof Element && event.target.closest<HTMLElement>('[data-action]')?.dataset.action;
      if (menu && key) trail.set(menu, { key, scroll: event.currentTarget.scrollTop });
    }} onClick={event => {
      const link = event.target instanceof Element ? event.target.closest<HTMLAnchorElement>('a[href]') : null;
      if (event.defaultPrevented || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey
        || !link || link.hasAttribute('download') || (link.target && link.target !== '_self') || !/^https?:$/.test(link.protocol)) return;
      if (replaceSheetRoute(link.href, true)) event.preventDefault();
    }}>
      {top}
      <div className="linen-sheet-heading">
        {onBack && <button type="button" aria-label={backLabel} onClick={onBack} className="linen-back">
          <svg aria-hidden="true" viewBox="0 0 24 24"><path d="m15 5-7 7 7 7" /></svg>
        </button>}
        <h2 id={titleId}>{title}</h2>
        <button type="button" aria-label={closeLabel} onClick={onClose} className="linen-dismiss">
          <svg aria-hidden="true" viewBox="0 0 24 24"><path d="m6 6 12 12M6 18 18 6" /></svg>
        </button>
      </div>
      {children}
    </section>
  </dialog>;
}
