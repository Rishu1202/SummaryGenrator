const API_BASE = import.meta.env.VITE_API_BASE || 'http://localhost:8080';

export async function createMeeting(payload) {
  const res = await fetch(`${API_BASE}/api/meetings`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  if (!res.ok) throw new Error(await res.text());
  return res.json();
}

export async function listMeetings() {
  const res = await fetch(`${API_BASE}/api/meetings`);
  if (!res.ok) throw new Error(await res.text());
  return res.json();
}

export async function regenerateSection(meetingId, section) {
  const url = new URL(`${API_BASE}/api/meetings/${meetingId}/summarize`);
  if (section) url.searchParams.set('section', section);
  const res = await fetch(url.toString(), { method: 'POST' });
  if (!res.ok) throw new Error(await res.text());
  return res.json();
}

export async function updateSummary(meetingId, payload) {
  const res = await fetch(`${API_BASE}/api/meetings/${meetingId}/summary`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  if (!res.ok) throw new Error(await res.text());
  return res.json();
}

