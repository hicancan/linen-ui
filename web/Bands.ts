import { useLayoutEffect, useRef, useState } from 'react';

/** A projected interval and the part of it that is clear of higher layers, in CSS pixels. */
export interface LabelBand {
  start: number;
  end: number;
  labelStart?: number;
  labelEnd?: number;
}

/** Keep regular bands exact. A short label may use at most half of each
 * adjacent gap. A covered layer never expands over its neighbour. */
export function fitBands(bands: readonly LabelBand[], extent: number, line: number, target: number) {
  return bands.map(({ start, end, labelStart = start, labelEnd = end }, index) => {
    const room = labelEnd - labelStart;
    if (room <= 0 || room >= line + 4) {
      return { start, end, mode: room <= 0 ? 'covered' : 'regular' } as const;
    }
    let left = 0, right = extent;
    for (const [i, other] of bands.entries()) {
      if (i === index) continue;
      if (other.end <= start) left = Math.max(left, (other.end + start) / 2);
      else if (other.start >= end) right = Math.min(right, (end + other.start) / 2);
      else {
        // The visible slice can be smaller than the surface behind the other layer.
        return { start, end, mode: 'layered' } as const;
      }
    }
    const size = Math.min(right - left, Math.max(end - start, line, target));
    const top = Math.max(left, Math.min(right - size, (start + end - size) / 2));
    return { start: top, end: top + size, mode: size >= line ? 'compact' : 'marker' } as const;
  });
}

export function useBlockSize<T extends HTMLElement>() {
  const ref = useRef<T>(null);
  const [height, setHeight] = useState(0);
  useLayoutEffect(() => {
    const element = ref.current;
    if (!element) return;
    setHeight(element.getBoundingClientRect().height);
    const observer = new ResizeObserver(([entry]) => {
      if (entry) setHeight(entry.contentRect.height);
    });
    observer.observe(element);
    return () => observer.disconnect();
  }, []);
  return [ref, height] as const;
}
