import { useId, useRef, type ReactNode } from 'react';
import { createRoot } from 'react-dom/client';
import { useSurface } from './Surface.js';
import { Button } from './Controls.js';

export function Panel({ title, closeLabel, children, onClose, footer, busy, wide, className = '' }: {
  title: ReactNode; closeLabel?: string; children: ReactNode; footer?: ReactNode; onClose: () => void; busy?: boolean; wide?: boolean; className?: string;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const heading = useId();
  useSurface(dialog, () => { if (!busy) onClose(); });
  return <dialog ref={dialog} className={`linen-panel ${className}`} data-wide={wide || undefined} aria-labelledby={heading} aria-busy={busy || undefined}
    onCancel={e => { e.stopPropagation(); e.preventDefault(); if (!busy) onClose(); }}>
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

interface Confirmation {
  title: string;
  detail?: ReactNode;
  accept: string;
  cancel: string;
  destructive?: boolean;
}

/** For event handlers that must await a decision. Closing, Back and Escape all cancel. */
export function requestConfirmation({ detail, ...props }: Confirmation): Promise<boolean> {
  const host = document.body.appendChild(document.createElement('div'));
  const root = createRoot(host);
  return new Promise(resolve => {
    const finish = (answer: boolean) => {
      root.unmount();
      host.remove();
      resolve(answer);
    };
    root.render(<Confirm {...props} onAccept={() => finish(true)} onCancel={() => finish(false)}>
      {detail && <div className="linen-confirm-detail">{detail}</div>}
    </Confirm>);
  });
}
