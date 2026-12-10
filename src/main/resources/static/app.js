const form = document.querySelector('#run-form');
const button = document.querySelector('#run-button');
const message = document.querySelector('#message');
const complexity = document.querySelector('#complexity');
const workload = document.querySelector('#workload');
let runs = [];

const number = value => new Intl.NumberFormat().format(value);
const duration = value => value.toFixed(2);
const text = (selector, value) => { document.querySelector(selector).textContent = value; };

function showRun(run) {
  document.querySelector('#empty-state').hidden = true;
  document.querySelector('#result-content').hidden = false;
  text('#result-tag', `RUN #${run.id}`);
  text('#elapsed', duration(run.elapsedMs));
  text('#throughput', number(Math.round(run.throughput)));
  text('#record-count', number(run.records));
  const stages = [['Parse', run.parseMs], ['Transform', run.transformMs], ['Aggregate', run.aggregateMs]];
  const total = stages.reduce((sum, stage) => sum + stage[1], 0);
  const container = document.querySelector('#stages');
  container.replaceChildren();
  for (const [name, time] of stages) {
    const row = document.createElement('div');
    row.className = 'stage-row';
    const label = document.createElement('span');
    label.textContent = name;
    const track = document.createElement('div');
    track.className = 'track';
    const bar = document.createElement('div');
    bar.className = 'bar';
    const share = total > 0 ? time / total * 100 : 0;
    bar.style.width = `${share}%`;
    track.append(bar);
    const value = document.createElement('strong');
    value.textContent = `${duration(time)} ms · ${share.toFixed(0)}%`;
    row.append(label, track, value);
    container.append(row);
  }
  const name = run.bottleneck.toLowerCase();
  text('#bottleneck', `${name[0].toUpperCase() + name.slice(1)} took the largest share.`);
  text('#insight-text', 'Start investigating this stage first. Repeat the experiment and compare runs before drawing conclusions.');
  text('#result-meta', `${run.workload.replace('_', ' ')} · ${run.complexity} configured rounds · ${new Date(run.createdAt).toLocaleString()}`);
}

function showHistory() {
  const body = document.querySelector('#history');
  body.replaceChildren();
  document.querySelector('#history-empty').hidden = runs.length > 0;
  document.querySelector('#history-table').hidden = runs.length === 0;
  for (const run of runs) {
    const row = document.createElement('tr');
    row.tabIndex = 0;
    row.setAttribute('aria-label', `View run ${run.id}`);
    for (const value of [`#${run.id}`, run.workload.replace('_', ' '), number(run.records), `${duration(run.elapsedMs)} ms`, run.bottleneck]) {
      const cell = document.createElement('td');
      cell.textContent = value;
      row.append(cell);
    }
    row.addEventListener('click', () => showRun(run));
    row.addEventListener('keydown', event => {
      if (event.key === 'Enter' || event.key === ' ') {
        event.preventDefault();
        showRun(run);
      }
    });
    body.append(row);
  }
}

async function loadRuns() {
  const response = await fetch('/api/runs');
  if (!response.ok) throw new Error('Could not load experiment history.');
  runs = await response.json();
  showHistory();
  if (runs.length) showRun(runs[0]);
}

complexity.addEventListener('input', () => text('#complexity-value', `${complexity.value} rounds`));
workload.addEventListener('change', () => {
  text('#workload-help', workload.value === 'STANDARD' ? 'A lightweight transform across every record.' : 'Add repeated arithmetic to the transform stage.');
});
form.addEventListener('submit', async event => {
  event.preventDefault();
  message.textContent = '';
  button.disabled = true;
  button.firstChild.textContent = 'Running experiment ';
  try {
    const response = await fetch('/api/runs', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ records: Number(form.records.value), workload: workload.value, complexity: Number(complexity.value) })
    });
    if (!response.ok) throw new Error(response.status === 409 ? 'Another experiment is already running. Try again shortly.' : 'Could not run the experiment. Check the inputs and try again.');
    const run = await response.json();
    runs.unshift(run);
    runs = runs.slice(0, 20);
    showHistory();
    showRun(run);
  } catch (error) {
    message.textContent = error.message;
  } finally {
    button.disabled = false;
    button.firstChild.textContent = 'Run experiment ';
  }
});
loadRuns().catch(error => { message.textContent = error.message; });
