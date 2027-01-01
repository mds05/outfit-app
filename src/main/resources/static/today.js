import { api, clock, element, PARTS, picture } from './common.js';

const $ = id => document.getElementById(id);
const SECONDS_PER_CARD = 6;
const stillness = matchMedia('(prefers-reduced-motion: reduce)');
let cards = []; // the front card is first
let playing = false;
let lastTurn = 0;

async function load() {
  try {
    const [times, worn] = await Promise.all([api('/api/times'), api('/api/worn')]);
    if (!times.length) {
      location.href = 'settings.html';
      return;
    }
    cards = times.map(time => makeCard(time, worn.find(outfit => outfit.part === time.part)));
  } catch (error) {
    $('status').textContent = error.message;
    return;
  }
  const forecasts = await Promise.allSettled(cards.map(async card => {
    card.weather = await api(`/api/weather?from=${card.from}&to=${card.to}`);
  }));
  const failed = forecasts.find(forecast => forecast.status === 'rejected');
  if (failed) {
    // 503 means no forecast, and only then does typing it in help.
    $('status').textContent = failed.reason.message;
    $('manual').hidden = failed.reason.status !== 503;
    return;
  }
  await deal();
}

function makeCard(time, worn) {
  const title = element('button', {}, `${PARTS[time.part]} `,
    element('span', { textContent: `${clock(time.from)} to ${clock(time.to)}` }));
  const body = element('div');
  const card = { ...time, skip: 0, items: worn?.items ?? [], reasons: [], worn: Boolean(worn), body,
    node: element('article', { className: 'card' }, title, body) };
  title.addEventListener('click', () => bringToFront(card));
  return card;
}

/** Chooses an outfit for every card, then shows the deck with the current part of the day in front. */
async function deal() {
  try {
    // One at a time, because each outfit avoids the tops already picked.
    for (const card of cards) {
      if (!card.worn) await choose(card);
      draw(card);
    }
  } catch (error) {
    $('status').textContent = error.message;
    return;
  }
  const nothing = cards.every(card => !card.items.length);
  $('status').textContent = nothing ? cards[0].message : '';
  $('empty').hidden = !nothing;
  if (nothing) return;

  const hour = new Date().getHours();
  const now = cards.find(card => hour < card.to) ?? cards.at(-1);
  $('deck').style.setProperty('--cards', cards.length);
  $('deck').append(...cards.map(card => card.node));
  $('deck').hidden = $('actions').hidden = false;
  $('play').hidden = cards.length === 1;
  bringToFront(now);
  setPlaying(cards.length > 1 && !stillness.matches);
}

async function choose(card) {
  const avoid = cards.filter(other => other !== card)
    .flatMap(other => other.items.filter(item => item.category === 'TOP').map(item => item.id));
  const { lowestFeelsLike, highestRainChance } = card.weather;
  const { outfit, message } = await api(`/api/outfit?feelsLike=${lowestFeelsLike}&rain=${highestRainChance}`
    + `&skip=${card.skip}&avoid=${avoid}`);
  card.items = outfit?.items ?? [];
  card.reasons = outfit?.reasons ?? [];
  card.message = message;
  card.worn = false;
}

function draw(card) {
  const weather = `${Math.round(card.weather.lowestFeelsLike)}°C at the coldest, `
    + `${card.weather.highestRainChance}% chance of rain`;
  card.body.replaceChildren(
    ...(card.items.length ? [layOut(card.items)] : [element('p', { textContent: card.message })]),
    element('p', { className: 'weather', textContent: weather }),
    ...card.reasons.map(reason => element('p', { textContent: reason })));
}

/** Lays the clothes out as they are worn: top above bottom, with layers and shoes beside them. */
function layOut(items) {
  const columns = [['TOP', 'BOTTOM'], ['OUTERWEAR', 'MID_LAYER', 'SHOES']];
  return element('div', { className: 'lay' }, ...columns.map(categories =>
    element('div', {}, ...categories.flatMap(category => items.filter(item => item.category === category)).map(item =>
      element('figure', {}, picture(item), element('figcaption', { textContent: `${item.name}, ${item.colour}` }))))));
}

/** Moves the cards to match their order, and the buttons to match the front card. */
function arrange() {
  cards.forEach((card, place) => {
    card.node.style.setProperty('--place', place);
    card.body.inert = place > 0;
  });
  const [front] = cards;
  const finished = !front.items.length;
  $('wear').textContent = front.worn ? 'Wearing this' : `Wear this ${PARTS[front.part].toLowerCase()}`;
  $('wear').disabled = front.worn;
  $('wear').hidden = finished;
  $('another').textContent = finished ? 'Back to the first outfit' : 'Show another';
  $('another').disabled = false;
}

function bringToFront(card) {
  const from = cards.indexOf(card);
  cards = [...cards.slice(from), ...cards.slice(0, from)];
  arrange();
}

/** Slides the front card out to the side and tucks it in at the back. */
function turn() {
  const { node } = cards[0];
  const before = getComputedStyle(node).transform;
  bringToFront(cards[1]);
  lastTurn = Date.now();
  const aside = `translate(70%, ${(cards.length - 1) * 24}px) rotate(6deg)`;
  node.animate([
    { transform: before, zIndex: 10 },
    { transform: aside, zIndex: 10, offset: 0.5 },
    { transform: aside, zIndex: 0, offset: 0.5 },
    { zIndex: 0 },
  ], { duration: 900, easing: 'ease-in-out' });
}

function setPlaying(on) {
  playing = on;
  $('play').textContent = on ? 'Pause' : 'Play';
}

setInterval(() => {
  if (playing && !document.hidden && !$('deck').matches(':hover')) turn();
}, SECONDS_PER_CARD * 1000);

// Touching the cards or their buttons means you have found the one you want, so hold still.
for (const area of [$('deck'), $('actions')]) {
  for (const type of ['pointerdown', 'focusin']) area.addEventListener(type, () => setPlaying(false));
}
$('play').addEventListener('click', () => {
  setPlaying(!playing);
  if (playing) turn();
});

/** A tap this soon after a turn was probably meant for the card that just left. */
const tooSoon = () => Date.now() - lastTurn < 700;

$('another').addEventListener('click', async () => {
  if (tooSoon()) return;
  const [card] = cards;
  $('another').disabled = $('wear').disabled = true; // so a double tap can't skip one
  card.skip = card.items.length ? card.skip + (card.worn ? 0 : 1) : 0;
  try {
    await choose(card);
    draw(card);
    $('status').textContent = '';
  } catch (error) {
    $('status').textContent = error.message;
  }
  arrange();
});

$('wear').addEventListener('click', async () => {
  if (tooSoon()) return;
  const [card] = cards;
  $('another').disabled = $('wear').disabled = true;
  try {
    await api('/api/worn', { method: 'POST', json: { part: card.part, itemIds: card.items.map(item => item.id) } });
    card.worn = true;
    $('status').textContent = '';
  } catch (error) {
    $('status').textContent = error.message;
  }
  arrange();
});

$('manual').addEventListener('submit', event => {
  event.preventDefault();
  const form = event.target;
  const weather = { lowestFeelsLike: Number(form.feelsLike.value), highestRainChance: Number(form.rain.value) };
  for (const card of cards) card.weather = weather;
  form.hidden = true;
  deal();
});

load();
