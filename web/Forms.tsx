import { useId, type ComponentPropsWithRef, type ReactNode } from 'react';

/** Unlabelled building blocks for controls already inside a label or an input group. */
export function Input({className = '', ...props}: ComponentPropsWithRef<'input'>) {
  return <input className={`linen-input ${className}`} {...props} />;
}

export function Textarea({className = '', ...props}: ComponentPropsWithRef<'textarea'>) {
  return <textarea className={`linen-input ${className}`} {...props} />;
}

export function Select({className = '', ...props}: ComponentPropsWithRef<'select'>) {
  return <select className={`linen-input linen-select ${className}`} {...props} />;
}

interface Caption {
  label: ReactNode;
  hint?: string;
  error?: string;
  className?: string;
  id?: string;
  'aria-describedby'?: string;
}

/** A caller's description and the field's own instructions remain available during an error. */
function Label({label, hint, error, className = '', id, 'aria-describedby': external, render}: Caption & {
  render: (props: {id: string; 'aria-invalid'?: true; 'aria-describedby'?: string}) => ReactNode;
}) {
  const uid = useId();
  const name = id ?? uid;
  const description = [external, hint && name + '-hint', error && name + '-detail'].filter(Boolean).join(' ');
  return <div className={`linen-field ${className}`}>
    <label htmlFor={name}>{label}</label>
    {render({ id: name, 'aria-invalid': error ? true : undefined, 'aria-describedby': description || undefined })}
    {hint && <small id={name + '-hint'}>{hint}</small>}
    {error && <small id={name + '-detail'} role="alert">{error}</small>}
  </div>;
}

type FieldProps<T extends 'input' | 'textarea' | 'select'> = Caption & Omit<ComponentPropsWithRef<T>, 'aria-invalid'>;
export function Field({label, hint, error, className, id, 'aria-describedby': note, ...input}: FieldProps<'input'>) {
  return <Label {...{label, hint, error, className, id}} aria-describedby={note} render={props => <Input {...input} {...props} />} />;
}
export function TextareaField({label, hint, error, className, id, 'aria-describedby': note, ...input}: FieldProps<'textarea'>) {
  return <Label {...{label, hint, error, className, id}} aria-describedby={note} render={props => <Textarea {...input} {...props} />} />;
}
export function SelectField({label, hint, error, className, id, 'aria-describedby': note, ...input}: FieldProps<'select'>) {
  return <Label {...{label, hint, error, className, id}} aria-describedby={note} render={props => <Select {...input} {...props} />} />;
}

export function Progress({className = '', ...props}: ComponentPropsWithRef<'progress'>) {
  return <progress className={`linen-progress ${className}`} {...props} />;
}

/** The segments describe the whole, including work that has not started. Never infer completion from a colour. */
export function SegmentedProgress({label, value, max, description, parts}: {
  label: string; value: number; max: number; description: string;
  parts: readonly { amount: number; className: string }[];
}) {
  return <span className="linen-segments" role="progressbar" aria-label={label}
    aria-valuemin={0} aria-valuemax={max} aria-valuenow={Math.min(max, Math.max(0, value))} aria-valuetext={description}>
    {parts.map(({amount, className}) => amount > 0 &&
      <span key={className} className={className} style={{flexGrow: amount}} />)}
  </span>;
}
