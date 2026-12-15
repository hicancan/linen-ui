import { useLayoutEffect, useId, useRef, type ReactNode } from 'react';
import { Button } from './Controls.js';

export function Panel({ title, closeLabel, children, onClose, footer, busy }: {
  title: ReactNode; closeLabel?: string; children: ReactNode; footer?: ReactNode; onClose: () => void; busy?: boolean;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const heading = useId();
  useLayoutEffect(() => {
    const node = dialog.current!;
    node.showModal();
    // Close before React removes the dialog so the browser can restore its opener.
    return () => node.close();
  }, []);
  return <dialog ref={dialog} className="linen-panel" aria-labelledby={heading} aria-busy={busy || undefined}
    onCancel={e => { e.preventDefault(); if (!busy) onClose(); }}>
    <header><h2 id={heading}>{title}</h2>
      {closeLabel && <Button variant="text" disabled={busy} onClick={onClose}>{closeLabel}</Button>}
    </header>
    <div className="linen-content">{children}</div>
    {footer && <footer className="linen-actions">{footer}</footer>}
  </dialog>;
}

export function Confirm({ title, children, accept, cancel, busy, destructive, onAccept, onCancel }: {
  title: ReactNode; children: ReactNode; accept: string; cancel: string; busy?: boolean;
  destructive?: boolean; onAccept: () => void; onCancel: () => void;
}) {
  return <Panel title={title} onClose={onCancel} busy={busy} footer={<>
    <Button disabled={busy} onClick={onCancel}>{cancel}</Button>
    <Button busy={busy} variant={destructive ? 'danger' : 'primary'} onClick={onAccept}>{accept}</Button>
  </>}>{children}</Panel>;
}
