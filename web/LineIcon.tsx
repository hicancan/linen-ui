import icons from '@hicancan/linen-ui/icons.json' with { type: 'json' };

// Keep JSON import attributes out of the public declarations for NodeNext consumers.
const paths = { ...icons } as const;
export type IconName = keyof typeof paths;

/** Decorative artwork only. The associated action supplies the accessible name. */
export function LineIcon({ name, size = 18, className = '' }: { name: IconName; size?: number; className?: string }) {
  const path = paths[name];
  if (!path) throw new Error(`Unknown line icon: ${name}`);
  return <svg className={`linen-icon ${className}`} width={size} height={size} viewBox="0 0 24 24"
    fill="none" stroke="currentColor" strokeWidth={1.7} strokeLinecap="round" strokeLinejoin="round"
    focusable="false" aria-hidden="true"><path d={path} /></svg>;
}
