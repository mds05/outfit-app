import { api, element, picture } from './common.js';

const $ = id => document.getElementById(id);
const hours = $('hours');
let weather;
let skip = 0;
let outfit;

for (let hour = 0; hour < 24; hour++) {
  const label = `${String(hour).padStart(2, '0')}:00`;
  hours.from.add(new Option(label, hour));
  hours.to.add(new Option(label, hour));
}
hours.from.value = localStorage.from ?? 8;
hours.to.value = localStorage.to ?? 18;

function show({ status = '', manual = false, lay = false, empty = false, actions = false, finished = false }) {
  $('status').textContent = status;
  $('manual').hidden = !manual;
  $('outfit').hidden = !lay;
  $('empty').hidden = !empty;
  $('actions').hidden = !actions;
  $('wear').hidden = $('another').hidden = finished;
  $('restart').hidden = !finished;
}

async function loadWeather() {
  show({ status: 'Checking the weather…' });
  try {
    weather = await api(`/api/weather?from=${hours.from.value}&to=${hours.to.value}`);
  } catch (error) {
    // 503 means no forecast, and only then does typing it in help.
    show({ status: error.message, manual: error.status === 503 });
    return;
  }
  skip = 0;
  await loadOutfit();
}

async function loadOutfit() {
  let suggestion;
  try {
    suggestion = await api(
      `/api/outfit?feelsLike=${weather.lowestFeelsLike}&rain=${weather.highestRainChance}&skip=${skip}`);
  } catch (error) {
    show({ status: error.message });
    return;
  }
  outfit = suggestion.outfit;
  if (!outfit) {
    const finished = skip > 0;
    show({ status: suggestion.message, empty: !finished, actions: finished, finished });
    return;
  }
  layOut(outfit.items);
  $('weather').textContent = `Feels like ${Math.round(weather.lowestFeelsLike)}°C at the coldest, `
    + `${weather.highestRainChance}% chance of rain`;
  $('reasons').replaceChildren(...outfit.reasons.map(reason => element('p', { textContent: reason })));
  $('wear').disabled = false;
  $('another').disabled = false;
  show({ lay: true, actions: true });
}

/** Lays the clothes out as they are worn: top above bottom, with layers and shoes beside them. */
function layOut(items) {
  const lay = element('div', { className: 'lay' });
  const main = items.filter(item => item.category === 'TOP' || item.category === 'BOTTOM');
  const beside = items.filter(item => !main.includes(item));
  for (const column of [main, beside]) {
    lay.append(element('div', {}, ...column.map(item =>
      element('figure', {}, picture(item), element('figcaption', { textContent: `${item.name}, ${item.colour}` })))));
  }
  document.querySelector('.lay').replaceWith(lay);
}

hours.addEventListener('change', () => {
  localStorage.from = hours.from.value;
  localStorage.to = hours.to.value;
  loadWeather();
});

$('manual').addEventListener('submit', event => {
  event.preventDefault();
  const form = event.target;
  weather = { lowestFeelsLike: Number(form.feelsLike.value), highestRainChance: Number(form.rain.value) };
  skip = 0;
  loadOutfit();
});

$('another').addEventListener('click', () => {
  $('another').disabled = true; // until the next outfit arrives, so a double tap can't skip one
  skip++;
  loadOutfit();
});

$('restart').addEventListener('click', () => {
  skip = 0;
  loadOutfit();
});

$('wear').addEventListener('click', async () => {
  $('wear').disabled = $('another').disabled = true;
  try {
    await api('/api/worn', { method: 'POST', json: { itemIds: outfit.items.map(item => item.id) } });
    $('status').textContent = "Saved. You'll see different clothes for the next two days where possible.";
  } catch (error) {
    $('status').textContent = error.message;
    $('wear').disabled = $('another').disabled = false;
  }
});

loadWeather();
