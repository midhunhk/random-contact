'use strict';

/**
 * triangles(seed, columns, rows): an inline SVG of randomly coloured triangles, like the strip in
 * the app's header. The same seed always gives the same pattern, so each release keeps its own.
 */
const COLORS = ['pink', 'pink-light', 'blue', 'blue-light', 'none'];
const SIDE = 40;
const HEIGHT = 35;

function seededRandom(seed) {
  let state = 2166136261;
  for (const char of String(seed)) {
    state = Math.imul(state ^ char.codePointAt(0), 16777619);
  }
  return () => {
    state = (state + 0x6d2b79f5) | 0;
    let t = Math.imul(state ^ (state >>> 15), 1 | state);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

hexo.extend.helper.register('triangles', (seed, columns = 24, rows = 6) => {
  const random = seededRandom(seed);
  const paths = Object.fromEntries(COLORS.map(color => [color, '']));
  for (let row = 0; row < rows; row++) {
    for (let col = -1; col < columns * 2; col++) {
      const x = col * SIDE / 2;
      const top = row * HEIGHT;
      const bottom = top + HEIGHT;
      const pointsUp = (row + col) % 2 === 0;
      const [base, tip] = pointsUp ? [bottom, top] : [top, bottom];
      paths[COLORS[Math.floor(random() * COLORS.length)]] +=
        `M${x} ${base}h${SIDE}L${x + SIDE / 2} ${tip}z`;
    }
  }
  const shapes = COLORS.filter(color => color !== 'none')
    .map(color => `<path class="tri-${color}" d="${paths[color]}"/>`).join('');
  return `<svg class="triangles" viewBox="0 0 ${columns * SIDE} ${rows * HEIGHT}" ` +
    `preserveAspectRatio="xMidYMid slice" aria-hidden="true" focusable="false">${shapes}</svg>`;
});
