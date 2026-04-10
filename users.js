async function loadUsers() {
  const msg = document.getElementById("msg");
  const body = document.getElementById("users-body");
  msg.textContent = "Loading users...";
  body.innerHTML = "";

  try {
    const res = await fetch("users");
    const data = await res.json();
    if (!res.ok || data.error) {
      throw new Error(data.error || `HTTP ${res.status}`);
    }

    if (!data.length) {
      msg.textContent = "No registered users yet.";
      return;
    }

    msg.textContent = `Total users: ${data.length}`;
    body.innerHTML = data.map(u => `
      <tr>
        <td>${u.id}</td>
        <td>${escapeHtml(u.name)}</td>
        <td>${escapeHtml(u.email)}</td>
        <td>${escapeHtml(u.created_at)}</td>
      </tr>
    `).join("");
  } catch (err) {
    msg.textContent = "Failed to load users: " + err.message;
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

document.getElementById("refresh-btn").addEventListener("click", loadUsers);
loadUsers();
