import { api, capitalise, CATEGORIES, colourOptions, element, picture } from './common.js';

const $ = id => document.getElementById(id);
const editor = $('editor');
const form = editor.querySelector('form');
const SINGULAR = { TOP: 'Top', MID_LAYER: 'Mid layer', BOTTOM: 'Bottom', SHOES: 'Shoes', OUTERWEAR: 'Outerwear' };
let editing = null;

form.category.append(new Option('Choose a type', ''),
  ...Object.entries(SINGULAR).map(([value, label]) => new Option(label, value)));
form.colour.append(new Option('Choose a colour', ''), ...colourOptions());
for (let warmth = 1; warmth <= 5; warmth++) {
  $('warmth').append(element('label', {},
    element('input', { type: 'radio', name: 'warmth', value: warmth, required: true }), String(warmth)));
}

async function load() {
  let items;
  try {
    items = await api('/api/items');
  } catch (error) {
    $('status').textContent = error.message;
    return;
  }
  $('status').textContent = items.length ? ''
    : 'Nothing here yet. Add a top, a bottom and a pair of shoes to get your first outfit.';
  $('items').replaceChildren(...Object.entries(CATEGORIES)
    .map(([category, title]) => [title, items.filter(item => item.category === category)])
    .filter(([, group]) => group.length)
    .map(([title, group]) => element('section', {},
      element('h2', { textContent: title }), element('ul', { className: 'grid' }, ...group.map(tile)))));
}

function tile(item) {
  const open = element('button', { className: 'open', onclick: () => edit(item) },
    picture(item), element('b', { textContent: item.name }),
    element('span', { textContent: capitalise(item.colour) + (item.inWash ? ', in the wash' : '') }));
  open.setAttribute('aria-label', `Edit ${item.name}, ${item.colour}${item.inWash ? ', in the wash' : ''}`);
  const wash = element('button', { textContent: item.inWash ? 'Mark clean' : 'Put in wash' });
  wash.setAttribute('aria-label', `${wash.textContent}: ${item.name}`);
  wash.onclick = async () => {
    wash.disabled = true;
    try {
      await api(`/api/items/${item.id}/wash`, { method: 'PUT', json: { inWash: !item.inWash } });
      await load();
    } catch (error) {
      $('status').textContent = error.message;
      wash.disabled = false;
    }
  };
  return element('li', { className: item.inWash ? 'washing' : '' }, open, wash);
}

function edit(item) {
  editing = item;
  form.reset();
  $('error').textContent = '';
  $('editor-title').textContent = item ? 'Edit item' : 'Add an item';
  $('delete').hidden = !item;
  if (item) {
    form.elements.name.value = item.name;
    form.category.value = item.category;
    form.colour.value = item.colour;
    form.warmth.value = item.warmth;
    form.waterproof.checked = item.waterproof;
  }
  preview();
  editor.showModal();
}

/** Shows the photo just chosen, or the saved one, or a drawing that follows the type and colour. */
function preview() {
  const chosen = form.photo.files[0];
  const image = chosen
    ? element('img', { className: 'photo', alt: '', src: URL.createObjectURL(chosen) })
    : picture({ photo: editing?.photo, category: form.category.value || 'TOP', colour: form.colour.value });
  $('preview').replaceChildren(image);
  $('picker-text').textContent = chosen || editing?.photo ? 'Change photo' : 'Add a photo';
}

/** Phone photos are far bigger than the screen, so shrink them before sending. */
async function shrink(file) {
  let image;
  try {
    image = await createImageBitmap(file);
  } catch {
    return file; // Not readable as an image. The server explains what to choose instead.
  }
  const scale = Math.min(1, 1200 / Math.max(image.width, image.height));
  const canvas = element('canvas', { width: image.width * scale, height: image.height * scale });
  const context = canvas.getContext('2d');
  context.fillStyle = '#ffffff'; // JPEG has no transparency, and see-through areas would turn black
  context.fillRect(0, 0, canvas.width, canvas.height);
  context.drawImage(image, 0, 0, canvas.width, canvas.height);
  return new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', 0.85));
}

form.addEventListener('change', () => {
  $('error').textContent = '';
  preview();
});

form.addEventListener('submit', async event => {
  event.preventDefault();
  const save = form.querySelector('.main');
  save.disabled = true;
  $('error').textContent = '';
  try {
    const details = new FormData(form);
    const photo = form.photo.files[0];
    details.delete('photo');
    if (photo) details.append('photo', await shrink(photo), 'photo.jpg');
    await api(editing ? `/api/items/${editing.id}` : '/api/items', { method: editing ? 'PUT' : 'POST', body: details });
    editor.close();
    await load();
  } catch (error) {
    $('error').textContent = error.message;
  } finally {
    save.disabled = false;
  }
});

$('delete').addEventListener('click', async () => {
  if (!confirm(`Delete ${editing.name}? This can't be undone.`)) return;
  try {
    await api(`/api/items/${editing.id}`, { method: 'DELETE' });
    editor.close();
    await load();
  } catch (error) {
    $('error').textContent = error.message;
  }
});

$('cancel').addEventListener('click', () => editor.close());
$('add').addEventListener('click', () => edit(null));
load();
