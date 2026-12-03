'use strict';
const servers = [
  ['mvc-tomcat', 'Spring MVC', 'Tomcat', 8081, 'spring-mvc/core/src/main/kotlin/dev/jvm/lab/mvc/LabController.kt'],
  ['mvc-jetty', 'Spring MVC', 'Jetty', 8082, 'spring-mvc/core/src/main/kotlin/dev/jvm/lab/mvc/LabController.kt'],
  ['webflux-netty', 'Spring WebFlux', 'Reactor Netty', 8083, 'spring-webflux/core/src/main/kotlin/dev/jvm/lab/webflux/LabController.kt'],
  ['webflux-tomcat', 'Spring WebFlux', 'Tomcat', 8084, 'spring-webflux/core/src/main/kotlin/dev/jvm/lab/webflux/LabController.kt'],
  ['webflux-jetty', 'Spring WebFlux', 'Jetty', 8085, 'spring-webflux/core/src/main/kotlin/dev/jvm/lab/webflux/LabController.kt'],
  ['ktor-netty', 'Ktor', 'Netty', 8086, 'ktor/core/src/main/kotlin/dev/jvm/lab/ktor/LabModule.kt'],
  ['ktor-cio', 'Ktor', 'CIO', 8087, 'ktor/core/src/main/kotlin/dev/jvm/lab/ktor/LabModule.kt'],
  ['ktor-tomcat', 'Ktor', 'Tomcat', 8088, 'ktor/core/src/main/kotlin/dev/jvm/lab/ktor/LabModule.kt'],
  ['ktor-jetty', 'Ktor', 'Jetty', 8089, 'ktor/core/src/main/kotlin/dev/jvm/lab/ktor/LabModule.kt'],
].map(([id, framework, engine, port, source]) => ({ id, framework, engine, port, source }));
const $ = id => document.getElementById(id);
const host = location.hostname === '127.0.0.1' ? '127.0.0.1' : 'localhost';
const base = server => `http://${host}:${server.port}`;
let lastRequest;
let busy = false;

for (const framework of ['Spring MVC', 'Spring WebFlux', 'Ktor']) {
  const heading = document.createElement('h2');
  heading.textContent = framework;
  $('servers').append(heading);
  for (const server of servers.filter(s => s.framework === framework)) {
    const row = document.createElement('div');
    row.className = 'server';
    const label = document.createElement('label');
    const checkbox = document.createElement('input');
    checkbox.type = 'checkbox'; checkbox.value = server.id; checkbox.checked = server.id === 'mvc-tomcat';
    label.append(checkbox, document.createTextNode(server.id));
    const detail = document.createElement('small');
    const state = document.createElement('span'); state.id = `state-${server.id}`; state.textContent = 'Checking…';
    detail.append(document.createTextNode(`${server.engine} · :${server.port}`), state);
    row.append(label, detail); $('servers').append(row);
  }
}

async function checkAvailability() {
  $('refresh').disabled = true;
  try {
    await Promise.all(servers.map(async server => {
      const state = $(`state-${server.id}`);
      try {
        const response = await fetch(`${base(server)}/health`, { signal: AbortSignal.timeout(3000), cache: 'no-store' });
        const body = await response.json();
        if (!response.ok || body.status !== 'UP') throw new Error('Unhealthy');
        state.textContent = 'Online'; state.className = 'online';
      } catch {
        state.textContent = 'Offline'; state.className = 'offline';
      }
    }));
  } finally { $('refresh').disabled = false; }
}
function snapshot() {
  const selected = [...document.querySelectorAll('#servers input:checked')].map(input => input.value);
  if (!selected.length) throw new Error('Select at least one server.');
  let path = $('endpoint').value;
  if (path.endsWith('/delayed')) {
    const delay = Number($('delay').value);
    if ($('delay').value === '' || !Number.isInteger(delay) || delay < 0 || delay > 10000) throw new Error('Delay must be an integer between 0 and 10000.');
    path += `?delayMs=${delay}`;
  }
  return { selected, path };
}
function curl(request) {
  return request.selected.map(id => `curl -i '${base(servers.find(s => s.id === id))}${request.path}'`).join('\n');
}
function textElement(tag, value, className) {
  const element = document.createElement(tag); element.textContent = value;
  if (className) element.className = className;
  return element;
}
async function send(request) {
  if (busy) return;
  busy = true; lastRequest = request;
  $('send').disabled = true; $('repeat').disabled = true;
  $('results').replaceChildren(); $('status').textContent = `Sending ${request.path} to ${request.selected.length} server(s)…`;
  await Promise.all(request.selected.map(async id => {
    const server = servers.find(s => s.id === id);
    const card = document.createElement('article'); card.className = 'response';
    card.append(textElement('h3', `${id} · ${server.engine}`));
    const result = textElement('p', 'Waiting…', 'meta'); card.append(result);
    $('results').append(card);
    const started = performance.now();
    try {
      const response = await fetch(base(server) + request.path, { signal: AbortSignal.timeout(15000), cache: 'no-store' });
      const raw = await response.text();
      result.textContent = `HTTP ${response.status} ${response.statusText} · ${(performance.now() - started).toFixed(1)} ms`;
      const headers = document.createElement('details');
      headers.append(textElement('summary', 'Headers available to this browser'), textElement('pre', [...response.headers].map(([k, v]) => `${k}: ${v}`).join('\n')));
      let body = raw;
      try { body = JSON.stringify(JSON.parse(raw), null, 2); } catch { /* Display non-JSON errors as received. */ }
      card.append(headers, textElement('pre', body));
    } catch (error) {
      result.textContent = error.name === 'TimeoutError' ? 'Timed out · no complete response within 15 seconds' : 'Offline · connection failed or browser blocked the response';
      card.append(textElement('p', `Start ${id}, then check its health and CORS configuration.`, 'hint'));
    }
    const link = document.createElement('a'); link.textContent = 'View endpoint implementation ↗';
    link.href = `https://github.com/PavlovILYA/jvm-web-frameworks-lab/blob/feature/0.1.0-foundation/${server.source}`;
    link.target = '_blank'; link.rel = 'noreferrer'; card.append(link);
  }));
  busy = false; $('send').disabled = false; $('repeat').disabled = false;
  $('status').textContent = `Completed ${request.selected.length} manual request(s). These timings are not a benchmark.`;
}
$('endpoint').addEventListener('change', () => {
  const delayed = $('endpoint').value.endsWith('/delayed');
  $('delay-control').hidden = !delayed;
  $('delay').disabled = !delayed;
});
$('request-form').addEventListener('submit', event => {
  event.preventDefault();
  try { void send(snapshot()); } catch (error) { $('status').textContent = error.message; }
});
$('repeat').addEventListener('click', () => { if (lastRequest) void send(lastRequest); });
$('copy').addEventListener('click', async () => {
  try { await navigator.clipboard.writeText(curl(snapshot())); $('status').textContent = 'curl command(s) copied.'; }
  catch (error) { $('status').textContent = `Could not copy: ${error.message}`; }
});
$('refresh').addEventListener('click', checkAvailability);
void checkAvailability();
setInterval(checkAvailability, 30000);
