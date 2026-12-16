import { useEffect, useLayoutEffect, useRef, type RefObject } from 'react';

interface Layer {
  dialog: HTMLDialogElement;
  back: () => void;
  leaving?: boolean;
}

const stack: Layer[] = [];
const current = () => stack.at(-1);
let sequence = 0;
let entry: { id: number; page: string } | undefined;
let traversing: string | undefined;
let firstOpener: HTMLElement | null;
export const anchor = () => firstOpener;
export const trail = new Map<string, { key: string; scroll: number }>();

/** One transient history entry for a stack. A pop consumes just the top layer.
 * Changing the screen inside a mounted layer re-arms it in the next commit. */
function ensureEntry() {
  if (!current() || current()?.leaving || traversing || (entry && history.state?.linenSheet === entry.id)) return;
  const { linenSheet, ...page } = history.state ?? {};
  if (linenSheet !== undefined) history.replaceState(page, '');
  entry = { id: ++sequence, page: location.href };
  history.pushState({ ...page, linenSheet: entry.id }, '');
}

function finish() {
  if (stack.length || traversing || entry) return;
  trail.clear();
  if (firstOpener?.isConnected && document.activeElement === document.body) firstOpener.focus({ preventScroll: true });
  firstOpener = null;
}

function popped(event: PopStateEvent) {
  if (!traversing && (!entry || event.state?.linenSheet === entry.id)) return;
  const release = traversing;
  if ((release || entry?.page) === location.href) event.stopImmediatePropagation();
  traversing = undefined;
  entry = undefined;
  if (release) ensureEntry(); // A delayed traversal cannot dismiss a newly opened layer.
  else {
    current()?.back();
    // Busy forms can refuse to leave without causing a React render.
    requestAnimationFrame(ensureEntry);
  }
  finish();
}

/** Install before a client router. With no active surface the handler is inert. */
export function installSurfaceNavigation() {
  addEventListener('popstate', popped, true);
}

/** Navigation from inside a surface replaces its entry, keeping Back on the previous page. */
export function replaceSheetRoute(url: string, loadDocument = false) {
  if (!entry || traversing || history.state?.linenSheet !== entry.id) return false;
  if (loadDocument) location.replace(url);
  else history.replaceState(null, '', url);
  entry = undefined;
  for (const layer of stack) layer.leaving = true;
  return true;
}

function enter(owner: Layer) {
  const opener = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  firstOpener ??= opener;
  stack.push(owner);
  installSurfaceNavigation();
  ensureEntry();
  return opener;
}

function leave(owner: Layer) {
  stack.splice(stack.indexOf(owner), 1);
  // React removes an outgoing layer before mounting its replacement in the same commit.
  queueMicrotask(() => {
    if (stack.length) ensureEntry();
    else if (entry && history.state?.linenSheet === entry.id && !traversing) {
      traversing = entry.page;
      entry = undefined;
      history.back();
    } else entry = undefined;
    finish();
  });
}

/** Give a native form the same Back behaviour as a panel. The form owns its
 * result. Closing with Escape, Back, or without a submitter clears that result. */
export function presentDialog(dialog: HTMLDialogElement) {
  if (dialog.open) return;
  const owner: Layer = { dialog, back() {
    if (typeof dialog.requestClose === 'function') dialog.requestClose();
    else dialog.close();
    if (!dialog.open) owner.leaving = true;
  } };
  enter(owner);
  dialog.returnValue = '';
  const done = () => leave(owner);
  dialog.addEventListener('close', done, { once: true });
  try { dialog.showModal(); }
  catch (error) {
    dialog.removeEventListener('close', done);
    leave(owner);
    throw error;
  }
}

export function useSurface(ref: RefObject<HTMLDialogElement | null>, back: () => void, dismiss?: () => void) {
  const menu = !!dismiss;
  const latest = useRef({ back, dismiss });
  const layer = useRef<Layer | undefined>(undefined);
  useLayoutEffect(() => { latest.current = { back, dismiss }; });
  useLayoutEffect(() => {
    const dialog = ref.current!;
    const owner: Layer = { dialog, back: () => latest.current.back() };
    layer.current = owner;
    const opener = enter(owner);
    const wide = matchMedia('(min-width: 960px)');
    const present = () => {
      const light = menu && wide.matches && !stack.some(other => other !== owner && other.dialog.matches(':modal'));
      const focus = dialog.contains(document.activeElement) ? document.activeElement as HTMLElement : null;
      if (dialog.open) dialog.close();
      dialog.toggleAttribute('data-anchored', light);
      dialog.setAttribute('aria-modal', String(!light));
      if (light) dialog.show();
      else dialog.showModal();
      focus?.focus({ preventScroll: true });
    };
    const outside = (event: Event) => {
      if (current() === owner && dialog.hasAttribute('data-anchored') && event.target instanceof Node
        && !dialog.contains(event.target) && !opener?.contains(event.target)) latest.current.dismiss?.();
    };
    const keydown = (event: KeyboardEvent) => {
      if (current() !== owner || event.defaultPrevented || event.isComposing || event.key !== 'Escape') return;
      // A modal receives its native cancel event. A light menu does not.
      if (dialog.hasAttribute('data-anchored')) { event.preventDefault(); owner.back(); }
    };
    present();
    if (menu) {
      wide.addEventListener('change', present);
      addEventListener('pointerdown', outside, true);
      addEventListener('focusin', outside, true);
      addEventListener('keydown', keydown);
    }
    return () => {
      if (menu) {
        wide.removeEventListener('change', present);
        removeEventListener('pointerdown', outside, true);
        removeEventListener('focusin', outside, true);
        removeEventListener('keydown', keydown);
      }
      dialog.close();
      layer.current = undefined;
      leave(owner);
    };
  }, [ref, menu]);
  useEffect(() => { if (layer.current === current()) ensureEntry(); });
}
