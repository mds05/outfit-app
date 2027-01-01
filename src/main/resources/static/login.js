import { api } from './common.js';

const $ = id => document.getElementById(id);
const form = $('login');
let signingUp = false;

$('switch').addEventListener('click', () => {
  signingUp = !signingUp;
  $('title').textContent = $('submit').textContent = signingUp ? 'Create an account' : 'Log in';
  $('switch').textContent = signingUp ? 'Log in instead' : 'Create an account instead';
  $('hint').hidden = !signingUp;
  form.password.autocomplete = signingUp ? 'new-password' : 'current-password';
  $('error').textContent = '';
});

form.addEventListener('submit', async event => {
  event.preventDefault();
  $('submit').disabled = true;
  $('error').textContent = '';
  const details = () => ({ method: 'POST', body: new URLSearchParams(new FormData(form)) });
  try {
    if (signingUp) await api('/api/signup', details());
    await api('/api/login', details());
    location.href = '/';
  } catch (error) {
    $('error').textContent = error.message;
    $('submit').disabled = false;
  }
});
