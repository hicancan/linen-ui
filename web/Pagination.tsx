import { useLayoutEffect, useRef, useState } from 'react';
import { Button, Chevron } from './Controls.js';

export interface PaginationProps {
  page: number;
  pageCount: number;
  label: string;
  previousLabel: string;
  nextLabel: string;
  onPage: (page: number) => void;
  disabled?: boolean;
  className?: string;
}

/** The host owns the request and only advances the current page once it is available. */
export function Pagination(props: PaginationProps) {
  return props.pageCount > 1 ? <PageStrip {...props} /> : null;
}

function PageStrip({page, pageCount, label, previousLabel, nextLabel, onPage, disabled, className = ''}: PaginationProps) {
  const nav = useRef<HTMLElement>(null);
  const [capacity, setCapacity] = useState(1);
  const current = Math.max(1, Math.min(page, pageCount));
  useLayoutEffect(() => {
    const bar = nav.current!;
    const previous = bar.firstElementChild!, next = bar.lastElementChild!;
    const number = bar.querySelector('[aria-current]')!;
    // The two actions and a column of tabular digits have intrinsic widths
    // independent of how many neighbours are shown. Observe changes to all three.
    function fit() {
      const step = number.getBoundingClientRect().width;
      if (!step) return;
      const room = bar.getBoundingClientRect().width - previous.getBoundingClientRect().width - next.getBoundingClientRect().width;
      const pairs = Math.max(0, Math.floor((room / step - 1) / 2));
      setCapacity(Math.min(9, pairs * 2 + 1));
    }
    fit();
    const observer = new ResizeObserver(fit);
    for (const element of [bar, previous, number, next]) observer.observe(element);
    return () => observer.disconnect();
  }, [current]);
  const count = Math.min(capacity, pageCount);
  const start = Math.max(1, Math.min(current - Math.floor(count / 2), pageCount - count + 1));
  return <nav ref={nav} className={`linen-pagination ${className}`} aria-label={label}>
    <Button variant="quiet" aria-label={previousLabel} title={previousLabel} disabled={disabled || current === 1}
      onClick={() => onPage(current - 1)}><Chevron /><span>{previousLabel}</span></Button>
    {Array.from({length: count}, (_, i) => start + i).map(n =>
      <Button variant="quiet" key={n} style={{width: `calc(${String(pageCount).length}ch + 2 * var(--space-xs))`}}
        aria-current={current === n ? 'page' : undefined} disabled={disabled}
        onClick={() => { if (n !== current) onPage(n); }}>{n}</Button>)}
    <Button variant="quiet" aria-label={nextLabel} title={nextLabel} disabled={disabled || current === pageCount}
      onClick={() => onPage(current + 1)}><span>{nextLabel}</span><Chevron /></Button>
  </nav>;
}
