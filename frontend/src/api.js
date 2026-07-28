const BASE_URL = "/api";

async function handleResponse(response) {
  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    throw new Error(body.error || `Request failed with status ${response.status}`);
  }
  return response.json();
}

export async function uploadDocument(file) {
  const formData = new FormData();
  formData.append("file", file);
  const response = await fetch(`${BASE_URL}/documents/upload`, {
    method: "POST",
    body: formData,
  });
  return handleResponse(response);
}

export async function compareDocuments(sourceDocumentId, targetDocumentId, alpha) {
  const response = await fetch(`${BASE_URL}/comparisons/compare`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ sourceDocumentId, targetDocumentId, alpha }),
  });
  return handleResponse(response);
}

export async function getGrammarIssues(documentId) {
  const response = await fetch(`${BASE_URL}/documents/${documentId}/grammar`);
  return handleResponse(response);
}

async function postJson(path, body) {
  const response = await fetch(`${BASE_URL}${path}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  return handleResponse(response);
}

export function signup(email, password, displayName) {
  return postJson("/auth/signup", { email, password, displayName });
}

export function login(email, password) {
  return postJson("/auth/login", { email, password });
}

export function googleSignIn(idToken) {
  return postJson("/auth/google", { idToken });
}

export async function logout() {
  await fetch(`${BASE_URL}/auth/logout`, { method: "POST" });
}

/** Returns the logged-in user, or null if there is no active session (does not throw on 401). */
export async function getCurrentUser() {
  const response = await fetch(`${BASE_URL}/auth/me`);
  if (response.status === 401) return null;
  return handleResponse(response);
}

export function forgotPassword(email) {
  return postJson("/auth/forgot-password", { email });
}

export function resetPassword(token, newPassword) {
  return postJson("/auth/reset-password", { token, newPassword });
}

export async function getDocuments() {
  const response = await fetch(`${BASE_URL}/documents`);
  return handleResponse(response);
}

export async function getComparisonHistory() {
  const response = await fetch(`${BASE_URL}/comparisons`);
  return handleResponse(response);
}

export async function updateProfile(displayName) {
  const response = await fetch(`${BASE_URL}/auth/profile`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ displayName }),
  });
  return handleResponse(response);
}

export function changePassword(currentPassword, newPassword) {
  return postJson("/auth/change-password", { currentPassword, newPassword });
}
