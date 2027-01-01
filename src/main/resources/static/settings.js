import { api, element, hourOptions, PARTS } from './common.js';

const $ = id => document.getElementById(id);
const USUAL = { MORNING: [8, 12], AFTERNOON: [12, 17], EVENING: [17, 22] };
let firstTime = false;

function row(part, saved) {
  const [from, to] = saved ? [saved.from, saved.to] : USUAL[part];
  const on = element('input', { type: 'checkbox', checked: firstTime || Boolean(saved) });
  const start = element('select', {}, ...hourOptions());
  const end = element('select', {}, ...hourOptions());
  start.value = from;
  end.value = to;
  const hours = element('div', { className: 'pair' },
    element('label', {}, 'From', start), element('label', {}, 'To', end));
  const update = () => { hours.hidden = !on.checked; };
  on.addEventListener('change', update);
  update();
  const section = element('section', { className: 'part' },
    element('label', { className: 'tick' }, on, element('h2', { textContent: PARTS[part] })), hours);
  section.read = () => on.checked ? [{ part, from: Number(start.value), to: Number(end.value) }] : [];
  return section;
}

async function load() {
  try {
    const times = await api('/api/times');
    firstTime = times.length === 0;
    if (firstTime) {
      document.querySelector('nav').hidden = true;
      $('save').textContent = 'Next: colours';
    }
    $('parts').replaceChildren(...Object.keys(PARTS).map(part => row(part, times.find(time => time.part === part))));
  } catch (error) {
    $('status').textContent = error.message;
  }
}

$('times').addEventListener('submit', async event => {
  event.preventDefault();
  try {
    await api('/api/times', { method: 'PUT', json: [...$('parts').children].flatMap(section => section.read()) });
    if (firstTime) location.href = 'colours.html?setup';
    else $('status').textContent = 'Times saved.';
  } catch (error) {
    $('status').textContent = error.message;
  }
});

$('logout').addEventListener('click', async () => {
  try {
    await api('/api/logout', { method: 'POST' });
    location.href = '/login.html';
  } catch (error) {
    $('status').textContent = error.message;
  }
});

load();
