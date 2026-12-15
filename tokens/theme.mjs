import defaults from './values.json' with { type: 'json' };

/** A theme supplies values, not CSS fragments or callbacks. */
export function theme(overlay = {}) {
  const join = (base, patch) => Object.fromEntries(
    [...new Set([...Object.keys(base), ...Object.keys(patch)])].map(key => [
      key, typeof patch[key] === 'object' && patch[key] !== null && !Array.isArray(patch[key])
        ? join(base[key] ?? {}, patch[key]) : patch[key] ?? base[key],
    ]));
  return join(defaults, overlay);
}

const kebab = key => key.replace(/[A-Z]/g, c => '-' + c.toLowerCase());
export const properties = values => Object.entries(values)
  .map(([name, value]) => `  --${kebab(name)}: ${value};`).join('\n');

export function dimensions(tokens = defaults) {
  const values = {};
  for (const group of ['radius', 'size', 'space', 'motion', 'elevation', 'focus', 'layout']) {
    const unit = group === 'motion' ? 'ms' : group === 'elevation' ? '' : 'px';
    for (const [name, value] of Object.entries(tokens[group])) values[`${group}-${name}`] = value + unit;
  }
  for (const [role, style] of Object.entries(tokens.type))
    for (const [attr, value] of Object.entries(style))
      values[`type-${role}-${attr}`] = value + (attr === 'weight' ? '' : 'px');
  return values;
}

export function variables(tokens = defaults) {
  return `:where(:root, [data-theme="light"]) {\n${properties(tokens.color.light)}\n${properties(dimensions(tokens))}\n}
:where([data-theme="dark"]) {\n${properties(tokens.color.dark)}\n}
@media (prefers-color-scheme: dark) {
  :where(:root:not([data-theme])) {\n${properties(tokens.color.dark)}\n}
}`;
}
