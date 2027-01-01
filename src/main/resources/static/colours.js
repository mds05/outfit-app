import { api, capitalise, COLOURS, colourOptions, element } from './common.js';

const $ = id => document.getElementById(id);
const settingUp = location.search === '?setup';
let clashes = [];

if (settingUp) {
  document.querySelector('nav').hidden = true;
  $('skip').hidden = false;
  document.querySelector('details').open = true;
}

for (const [colour, hex] of Object.entries(COLOURS)) {
  const swatch = element('span', { className: 'swatch' });
  swatch.style.background = hex;
  $('suits').append(element('label', {},
    element('input', { type: 'checkbox', name: 'suits', value: colour }), swatch, capitalise(colour)));
}
$('first').append(...colourOptions());
$('second').append(...colourOptions());
$('second').selectedIndex = 1;

const boxes = [...document.querySelectorAll('[name=suits]')];
const tick = colours => boxes.forEach(box => { box.checked = colours.includes(box.value); });
const changed = () => { $('status').textContent = 'You have changes to save.'; };

function showClashes() {
  $('clashes').replaceChildren(...clashes.map(clash => {
    const name = `${capitalise(clash.first)} with ${clash.second}`;
    const remove = element('button', { type: 'button', textContent: 'Remove' });
    remove.setAttribute('aria-label', `Remove ${name}`);
    remove.onclick = () => {
      clashes = clashes.filter(other => other !== clash);
      showClashes();
      changed();
    };
    return element('li', {}, name, remove);
  }));
}

async function load() {
  try {
    const preferences = await api('/api/preferences');
    tick(preferences.suitsMe);
    clashes = preferences.clashes;
    showClashes();
  } catch (error) {
    $('status').textContent = error.message;
  }
}

$('skip').addEventListener('click', () => { location.href = '/'; });
$('suits').addEventListener('change', changed);

$('starter').addEventListener('click', async () => {
  try {
    tick(await api(`/api/starter-colours?tone=${$('tone').value}&undertone=${$('undertone').value}`));
    changed();
  } catch (error) {
    $('status').textContent = error.message;
  }
});

$('add-clash').addEventListener('click', () => {
  const [first, second] = [$('first').value, $('second').value].sort();
  if (!clashes.some(clash => clash.first === first && clash.second === second)) {
    clashes.push({ first, second });
    showClashes();
    changed();
  }
});

$('colours').addEventListener('submit', async event => {
  event.preventDefault();
  const suitsMe = boxes.filter(box => box.checked).map(box => box.value);
  try {
    await api('/api/preferences', { method: 'PUT', json: { suitsMe, clashes } });
    $('status').textContent = 'Colours saved.';
    if (settingUp) location.href = '/';
  } catch (error) {
    $('status').textContent = error.message;
  }
});

load();
