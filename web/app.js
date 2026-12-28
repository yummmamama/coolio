const sessionKey = "nova-session-id";
const getSessionId = () => {
  let id = localStorage.getItem(sessionKey);
  if (!id) {
    id = crypto.randomUUID().replaceAll("-", "");
    localStorage.setItem(sessionKey, id);
  }
  return id;
};
let sessionId = getSessionId();

const $ = (id) => document.getElementById(id);
const form = $("chat-form");
const promptBox = $("prompt");
const sendButton = $("send");
const messages = $("messages");
const welcome = $("welcome");

function addMessage(role, content) {
  welcome.hidden = true;
  const row = document.createElement("article");
  row.className = `message ${role}`;
  const avatar = document.createElement("div");
  avatar.className = "avatar";
  avatar.textContent = role === "user" ? "◉" : "✦";
  const body = document.createElement("div");
  body.className = "message-body";
  const label = document.createElement("div");
  label.className = "message-label";
  label.textContent = role === "user" ? "YOU" : "NOVA";
  const text = document.createElement("div");
  text.className = "message-text";
  text.textContent = content;
  body.append(label, text);
  row.append(avatar, body);
  messages.append(row);
  row.scrollIntoView({behavior:"smooth", block:"end"});
  return row;
}

function setBusy(busy) {
  sendButton.disabled = busy;
  promptBox.disabled = busy;
  sendButton.textContent = busy ? "…" : "↑";
}

async function sendMessage(text) {
  const value = text.trim();
  if (!value) return;
  addMessage("user", value);
  promptBox.value = "";
  promptBox.style.height = "auto";
  setBusy(true);
  const pending = addMessage("assistant", "Thinking…");
  pending.querySelector(".message-text").classList.add("typing");
  try {
    const response = await fetch("/api/chat", {
      method: "POST",
      headers: {"Content-Type":"application/json"},
      body: JSON.stringify({session_id:sessionId, message:value})
    });
    const data = await response.json();
    if (!response.ok) throw new Error(data.detail || "The request failed.");
    pending.querySelector(".message-text").textContent = data.reply;
    pending.querySelector(".message-text").classList.remove("typing");
  } catch (error) {
    pending.querySelector(".message-text").textContent = `Connection error: ${error.message}`;
    pending.querySelector(".message-text").classList.remove("typing");
  } finally {
    setBusy(false);
    promptBox.focus();
  }
}

form.addEventListener("submit", (event) => {
  event.preventDefault();
  sendMessage(promptBox.value);
});
promptBox.addEventListener("input", () => {
  promptBox.style.height = "auto";
  promptBox.style.height = Math.min(promptBox.scrollHeight, 180) + "px";
});
promptBox.addEventListener("keydown", (event) => {
  if (event.key === "Enter" && !event.shiftKey) {
    event.preventDefault();
    form.requestSubmit();
  }
});
document.querySelectorAll(".suggestion").forEach((button) => {
  button.addEventListener("click", () => sendMessage(button.dataset.prompt || ""));
});
$("new-chat").addEventListener("click", () => {
  sessionId = crypto.randomUUID().replaceAll("-", "");
  localStorage.setItem(sessionKey, sessionId);
  messages.replaceChildren();
  welcome.hidden = false;
  promptBox.focus();
});
$("clear-chat").addEventListener("click", async () => {
  if (!confirm("Clear this conversation and all memories saved in it?")) return;
  try {
    await fetch("/api/clear", {
      method:"POST",
      headers:{"Content-Type":"application/json"},
      body:JSON.stringify({session_id:sessionId})
    });
    messages.replaceChildren();
    welcome.hidden = false;
  } catch {
    alert("Could not clear this conversation.");
  }
});
async function loadHistory() {
  try {
    const response = await fetch(`/api/history/${sessionId}`);
    if (!response.ok) return;
    const data = await response.json();
    for (const item of data.messages || []) addMessage(item.role === "assistant" ? "assistant" : "user", item.content);
  } catch { /* The chat remains usable; the next message will show connection errors if needed. */ }
}
async function loadStatus() {
  try {
    const response = await fetch("/api/status");
    const data = await response.json();
    $("model-name").textContent = data.model;
    $("status-text").textContent = data.web_search_enabled ? "Agent tools enabled" : "Local / hosted model";
    $("status-dot").classList.add("online");
  } catch {
    $("status-text").textContent = "Server not connected";
  }
}
loadHistory();
loadStatus();
