export const COLOURS = {
  black: '#222222', white: '#ffffff', grey: '#8a8d91', cream: '#f3ead2', beige: '#d3bd97', brown: '#6f4a30',
  navy: '#1f2f55', blue: '#2f62b5', 'light blue': '#9cc4e8', teal: '#16797a', green: '#2f7a45', olive: '#6d6b33',
  yellow: '#f0c52e', orange: '#e07b27', red: '#c02f2f', burgundy: '#6d1f33', pink: '#e79ab4', purple: '#6c4a94',
};

export const CATEGORIES = {
  TOP: 'Tops', MID_LAYER: 'Mid layers', BOTTOM: 'Bottoms', SHOES: 'Shoes', OUTERWEAR: 'Outerwear',
};

export const PARTS = { MORNING: 'Morning', AFTERNOON: 'Afternoon', EVENING: 'Evening' };

const DRAWINGS = {
  TOP: 'M35 18 L14 28 L20 48 L30 44 V84 H70 V44 L80 48 L86 28 L65 18 Q50 32 35 18Z',
  MID_LAYER: 'M36 16 L18 26 L10 76 L22 78 L30 46 V84 H70 V46 L78 78 L90 76 L82 26 L64 16 Q50 26 36 16Z',
  BOTTOM: 'M30 12 H70 L76 90 H56 L50 36 L44 90 H24Z',
  SHOES: 'M14 38 H40 L60 54 Q88 56 88 72 H14Z',
  OUTERWEAR: 'M36 10 L18 20 L10 72 L22 74 L28 44 V92 H49 V22 H51 V92 H72 V44 L78 74 L90 72 L82 20 L64 10 L50 20Z',
};

/** Sends a request and returns the reply. Failures carry a message that can be shown as it is. */
export async function api(path, options = {}) {
  if (options.json !== undefined) {
    options = { ...options, body: JSON.stringify(options.json), headers: { 'Content-Type': 'application/json' } };
  }
  // Proves to the server that the request came from these pages.
  const token = document.cookie.match(/XSRF-TOKEN=([^;]+)/)?.[1];
  if (token) options = { ...options, headers: { ...options.headers, 'X-XSRF-TOKEN': token } };
  let response;
  try {
    response = await fetch(path, options);
  } catch {
    throw new Error("Can't reach the app. Check it is running on your computer, then reload this page.");
  }
  if (response.status === 401 && path !== '/api/login') {
    location.href = '/login.html';
    return new Promise(() => {}); // The page is about to change, so nothing should carry on.
  }
  const text = await response.text();
  const body = text ? JSON.parse(text) : null;
  if (!response.ok) {
    throw Object.assign(new Error(body?.message ?? 'Something went wrong. Reload the page and try again.'),
      { status: response.status });
  }
  return body;
}

/** Makes an element. Text is always set as text, so an item's name can't add HTML. */
export function element(tag, properties = {}, ...children) {
  const node = Object.assign(document.createElement(tag), properties);
  node.append(...children);
  return node;
}

export function picture(item) {
  if (item.photo) return element('img', { className: 'photo', src: `/photos/${item.photo}`, alt: '' });
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
  svg.setAttribute('class', 'photo');
  svg.setAttribute('viewBox', '0 0 100 100');
  svg.setAttribute('aria-hidden', 'true');
  path.setAttribute('d', DRAWINGS[item.category]);
  path.setAttribute('fill', COLOURS[item.colour] ?? COLOURS.grey);
  svg.append(path);
  return svg;
}

export const clock = hour => `${String(hour).padStart(2, '0')}:00`;

export const hourOptions = () => Array.from({ length: 24 }, (_, hour) => new Option(clock(hour), hour));

export const capitalise = text => text[0].toUpperCase() + text.slice(1);

export const colourOptions = () =>
  Object.keys(COLOURS).map(colour => element('option', { value: colour, textContent: capitalise(colour) }));
