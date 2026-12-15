import { useId, type ButtonHTMLAttributes, type ComponentPropsWithRef, type ReactNode } from 'react';

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'plain' | 'primary' | 'text' | 'danger' | 'chip';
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

export function Field({ label, hint, error, className = '', id, ...props }: ComponentPropsWithRef<'input'> & {
  label: ReactNode; hint?: string; error?: string;
}) {
  const unique = useId();
  const name = id ?? unique;
  const description = (hint || error) ? name + '-detail' : undefined;
  return <div className={`linen-field ${className}`}>
    <label htmlFor={name}>{label}</label>
    <input {...props} id={name} aria-invalid={error ? true : undefined} aria-describedby={description} />
    {description && <small id={description} role={error ? 'alert' : undefined}>{error ?? hint}</small>}
  </div>;
}

export function Row({ title, detail, leading, trailing, onClick, disabled, label, className = '' }: {
  title: ReactNode; detail?: ReactNode; leading?: ReactNode; trailing?: ReactNode;
  onClick?: () => void; disabled?: boolean; label?: string; className?: string;
}) {
  const body = <>{leading}<span className="linen-summary"><span>{title}</span>{detail && <small>{detail}</small>}</span>
    {trailing ?? (onClick && <svg viewBox="0 0 16 16" width="16" height="16" fill="none" aria-hidden="true">
      <path d="m6 3.5 4.5 4.5L6 12.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
    </svg>)}</>;
  const classes = `linen-row ${className}`;
  return onClick
    ? <button type="button" className={classes} disabled={disabled} onClick={onClick} aria-label={label}>{body}</button>
    : <div className={classes}>{body}</div>;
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
