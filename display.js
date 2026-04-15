const API_BASE = "display";

async function loadDisplay() {
  try {
    const res = await fetch(API_BASE);
    const data = await res.json();
    if (!res.ok || data.error) {
      throw new Error(data.error || `HTTP ${res.status}`);
    }

    document.getElementById("q-title").textContent = `Current Question ${data.questionNo}`;
    document.getElementById("q-text").textContent = data.questionText || "Question text not found.";
    document.getElementById("q-total").textContent = `Students answer from Android app using A/B/C/D. Total responses: ${data.total}.`;
    const timerText = data.acceptingAnswers
      ? `Timer: ${data.timeRemainingSec}s remaining (duration ${data.durationSec}s)`
      : `Timer: closed (duration ${data.durationSec}s)`;
    document.getElementById("timer-text").textContent = timerText;

    const choicesEl = document.getElementById("choices");
    choicesEl.innerHTML = data.choices
      .map(c => `<span class="chip">${c.key.toUpperCase()}. ${escapeHtml(c.text)}</span>`)
      .join("");

    const max = Math.max(...data.choices.map(c => c.count), 1);
    const rows = data.choices.map(c => {
      const width = Math.round((c.count * 100) / max);
      return `
        <tr>
          <td>${c.key.toUpperCase()}</td>
          <td>${c.count}</td>
          <td><span class="bar" style="width:${width}%"></span></td>
        </tr>`;
    }).join("");

    const statsBody = document.getElementById("stats-body");
    statsBody.innerHTML = data.total === 0
      ? `<tr><td colspan="3">No responses yet.</td></tr>${rows}`
      : rows;
  } catch (err) {
    document.getElementById("q-text").textContent = `Error: ${err.message}`;
  }
}

async function nextQuestion() {
  const nextBtn = document.getElementById("next-btn");
  const durationSec = document.getElementById("duration-select").value;
  nextBtn.disabled = true;
  try {
    const res = await fetch(`${API_BASE}?action=next&durationSec=${encodeURIComponent(durationSec)}`, { method: "POST" });
    const data = await res.json();
    if (!res.ok || data.error) {
      throw new Error(data.error || `HTTP ${res.status}`);
    }
    await loadDisplay();
  } catch (err) {
    alert(`Failed to move next: ${err.message}`);
  } finally {
    nextBtn.disabled = false;
  }
}

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll("\"", "&quot;")
    .replaceAll("'", "&#39;");
}

document.getElementById("next-btn").addEventListener("click", nextQuestion);
document.getElementById("refresh-btn").addEventListener("click", loadDisplay);

loadDisplay();
setInterval(loadDisplay, 1000);
