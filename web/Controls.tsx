import { type ButtonHTMLAttributes, type ReactNode } from 'react';

/** Use inside a named control. Even an isolated marker retains its parent's accessible label. */
export function BriefLabel({ children }: { children?: ReactNode }) {
  return <span aria-hidden="true" className="linen-brief">{children && <strong>{children}</strong>}</span>;
}

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'plain' | 'quiet' | 'primary' | 'text' | 'danger' | 'chip';
  busy?: boolean;
};

export function Button({ children, variant = 'plain', type = 'button', busy, disabled, className = '', ...props }: ButtonProps) {
  return <button {...props} className={`linen-button ${className}`} data-variant={variant}
    type={type} aria-busy={busy || undefined} disabled={disabled || busy}>
    {busy && <span aria-hidden="true" className="linen-wait" />}{children}
  </button>;
}

export function Heading({ title, detail, actions, level = 1, className = '' }: {
  title: ReactNode; detail?: ReactNode; actions?: ReactNode; level?: 1 | 2 | 3; className?: string;
}) {
  const Title = (`h${level}` as 'h1' | 'h2' | 'h3');
  return <header className={`linen-heading ${className}`}>
    <div><Title>{title}</Title>{detail && <div className="linen-subtitle">{detail}</div>}</div>
    {actions && <div className="linen-actions">{actions}</div>}
  </header>;
}

interface RowContent {
  title: ReactNode; detail?: ReactNode; leading?: ReactNode; trailing?: ReactNode; value?: ReactNode;
  label?: string; className?: string; action?: string; warm?: () => void; truncate?: boolean;
}

type RowProps = RowContent & (
  { href: string; onClick?: never; checked?: never; disabled?: never }
  | { href?: never; onClick: () => void; checked?: boolean; disabled?: boolean }
  | { href?: never; onClick?: never; checked?: never; disabled?: never }
);

/** One activation target per row. The switch face and arrow are purely decorative. */
export function Row({ title, detail, leading, trailing, value, href, onClick, checked, disabled, label, action, warm, truncate, className = '' }: RowProps) {
  const body = <>{leading}<span className="linen-summary"><span>{title}</span>{detail && <small>{detail}</small>}</span>
    {value && <span className="linen-row-value">{value}</span>}
    {checked !== undefined ? <span className="linen-switch" data-on={checked} aria-hidden="true"><span /></span>
      : trailing ?? ((onClick || href) && <Chevron />)}</>;
  const props = { className: `linen-row ${className}`, 'data-truncate': truncate || undefined, 'data-action': action, 'aria-label': label, onPointerEnter: warm, onFocus: warm };
  if (href !== undefined) return <a {...props} href={href}>{body}</a>;
  return onClick
    ? <button {...props} type="button" disabled={disabled} onClick={onClick}
        role={checked === undefined ? undefined : 'switch'} aria-checked={checked}>{body}</button>
    : <div {...props}>{body}</div>;
}

export function Chevron() {
  return <svg viewBox="0 0 16 16" width="16" height="16" fill="none" aria-hidden="true">
    <path d="m6 3.5 4.5 4.5L6 12.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
  </svg>;
}

export function RowGroup({ children }: { children: ReactNode }) {
  return <div className="linen-row-group">{children}</div>;
}

export function Notice({ children, tone = 'info', action }: {
  children: ReactNode; tone?: 'info' | 'success' | 'warning' | 'error'; action?: ReactNode;
}) {
  return <div className="linen-notice" data-tone={tone} role={tone === 'error' ? 'alert' : 'status'}>
    <div>{children}</div>{action}
  </div>;
}

export function Switch({ label, checked, onChange, disabled }: {
  label: string; checked: boolean; onChange: (checked: boolean) => void; disabled?: boolean;
}) {
  return <button className="linen-switch" type="button" role="switch" aria-label={label}
    aria-checked={checked} disabled={disabled} onClick={() => onChange(!checked)}><span /></button>;
}

/** The host owns the landmark, navigation shell and safe area around this column. */
export function Page({ width = 'content', children, className = '' }: {
  width?: 'content' | 'reading' | 'full'; children: ReactNode; className?: string;
}) {
  return <div className={`linen-page ${className}`} data-width={width}>{children}</div>;
}

export function StatusView({ title, detail, action, state = 'empty' }: {
  title: ReactNode; detail?: ReactNode; action?: ReactNode; state?: 'loading' | 'empty' | 'error' | 'success';
}) {
  return <div className="linen-status" data-state={state} role={state === 'error' ? 'alert' : 'status'}>
    {state === 'loading' && <span aria-hidden="true" className="linen-wait" />}
    <div><strong>{title}</strong>{detail && <div className="linen-subtitle">{detail}</div>}</div>
    {action}
  </div>;
}
