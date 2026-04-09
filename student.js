const API = "api";
const CHOICES = ["a", "b", "c", "d"];
let selectedChoices = {};

function switchTab(tab) {
  document.querySelectorAll(".tab-btn").forEach((b, i) =>
    b.classList.toggle("active", ["quiz", "results"][i] === tab)
  );
  document.querySelectorAll(".panel").forEach(p => p.classList.remove("active"));
  document.getElementById(`${tab}-panel`).classList.add("active");
  if (tab === "results") loadResults();
}

async function loadQuestions() {
  const container = document.getElementById("questions-container");
  try {
    const res = await fetch(`${API}/questions`);
    const data = await res.json();

    if (!data.length) {
      container.innerHTML = '<p class="loading">No questions found.</p>';
      return;
    }

    container.innerHTML = data.map(q => `
      <div class="question-card" id="qcard-${q.questionNo}">
        <h3>Question ${q.questionNo}</h3>
        <p>${q.question_text}</p>
        <div class="choices">
          ${CHOICES.map(c => `
            <button class="choice-btn"
              onclick="selectChoice(${q.questionNo}, '${c}', this)">
              ${c.toUpperCase()}
            </button>`).join("")}
        </div>
        <button class="submit-btn" id="submit-${q.questionNo}"
          onclick="submitChoice(${q.questionNo})">
          Submit Answer
        </button>
        <div class="feedback" id="feedback-${q.questionNo}"></div>
      </div>`).join("");
  } catch (err) {
    container.innerHTML = `<p class="loading" style="color:#e53e3e">
      Could not connect to server.<br>
      Ensure Tomcat is running and APIs are reachable.</p>`;
  }
}

function selectChoice(questionNo, choice, btn) {
  const card = document.getElementById(`qcard-${questionNo}`);
  if (card.classList.contains("done")) return;
  card.querySelectorAll(".choice-btn").forEach(b => b.classList.remove("selected"));
  btn.classList.add("selected");
  selectedChoices[questionNo] = choice;
  document.getElementById(`submit-${questionNo}`).style.display = "inline-block";
}

async function submitChoice(questionNo) {
  const choice = selectedChoices[questionNo];
  const feedback = document.getElementById(`feedback-${questionNo}`);
  const card = document.getElementById(`qcard-${questionNo}`);
  if (!choice) return;

  try {
    const res = await fetch(`${API}/submit?questionNo=${questionNo}&choice=${choice}`);
    const data = await res.json();

    if (data.success) {
      feedback.className = "feedback success";
      feedback.textContent = `Answer '${choice.toUpperCase()}' recorded.`;
      card.classList.add("done");
      card.querySelectorAll(".choice-btn").forEach(b => b.classList.add("submitted"));
      document.getElementById(`submit-${questionNo}`).style.display = "none";
    } else {
      feedback.className = "feedback error";
      feedback.textContent = data.error || "Submit failed.";
    }
  } catch (err) {
    feedback.className = "feedback error";
    feedback.textContent = "Network error. Is Tomcat running?";
  }
}

async function loadResults() {
  const container = document.getElementById("results-container");
  container.innerHTML = '<p class="loading">Loading...</p>';
  try {
    const res = await fetch(`${API}/results`);
    const data = await res.json();

    if (!data.length) {
      container.innerHTML = '<p class="loading">No results yet.</p>';
      return;
    }

    container.innerHTML = data.map(q => {
      const max = Math.max(...q.choices.map(c => c.count), 1);
      const bars = q.choices.map(c => `
        <div class="bar-row">
          <span class="bar-label">${c.choice}</span>
          <div class="bar-track">
            <div class="bar-fill" style="width:${(c.count / max) * 100}%"></div>
          </div>
          <span class="bar-count">${c.count}</span>
        </div>`).join("");
      const total = q.choices.reduce((s, c) => s + c.count, 0);
      return `
        <div class="results-card">
          <h3>Q${q.questionNo}: ${q.question_text}
            <span style="font-weight:400;color:#718096;font-size:0.85rem">
              (${total} response${total !== 1 ? "s" : ""})
            </span>
          </h3>
          ${bars || '<p style="color:#a0aec0;font-size:0.9rem">No responses yet.</p>'}
        </div>`;
    }).join("");
  } catch (err) {
    container.innerHTML = '<p class="loading" style="color:#e53e3e">Could not load results.</p>';
  }
}

loadQuestions();
