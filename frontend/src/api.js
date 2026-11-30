const API_BASE = import.meta.env.VITE_API_BASE_URL
    ? `${import.meta.env.VITE_API_BASE_URL.replace(/\/$/, '')}/api/v1`
    : '/api/v1';

export function getToken() {
  return localStorage.getItem('loanengine_access_token');
}

export function setToken(token) {
  if (token) localStorage.setItem('loanengine_access_token', token);
  else localStorage.removeItem('loanengine_access_token');
}

export async function apiRequest(path, options = {}) {
  const token = getToken();
  const headers = { ...(options.headers || {}) };
  if (options.body && !headers['Content-Type']) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;

  const response = await fetch(`${API_BASE}${path}`, { ...options, headers });
  const contentType = response.headers.get('content-type') || '';
  const payload = contentType.includes('application/json')
    ? await response.json()
    : await response.text();

  if (!response.ok) {
    const message = typeof payload === 'string'
      ? payload
      : payload?.message || payload?.detail || `Request failed (${response.status})`;
    throw new Error(message);
  }
  return payload;
}

export const authApi = {
  login: (email, password) => apiRequest('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  }),
  register: (registration) => apiRequest('/auth/register', {
    method: 'POST',
    body: JSON.stringify(registration),
  }),
};

export const customerApi = {
  getAll: () => apiRequest('/customers'),
  getById: (id) => apiRequest(`/customers/${id}`),
  create: (customer) => apiRequest('/customers', {
    method: 'POST',
    body: JSON.stringify(customer),
  }),
};

export const loanApi = {
  getAll: () => apiRequest('/loan-applications'),
  getById: (id) => apiRequest(`/loan-applications/${id}`),
  create: (application) => apiRequest('/loan-applications', {
    method: 'POST',
    body: JSON.stringify(application),
  }),
  getMyApplications: () => apiRequest('/loan-applications/my'),
  createMyApplication: (application) => apiRequest('/loan-applications/my', {
    method: 'POST',
    body: JSON.stringify(application),
  }),
  evaluate: (id) => apiRequest(`/loan-eligibility/${id}/evaluate`, { method: 'POST' }),
  history: (id) => apiRequest(`/loan-eligibility/loan-applications/${id}/history`),
  submitReview: (id, action, notes) => apiRequest(`/loan-applications/${id}/reviews`, {
    method: 'POST', body: JSON.stringify({ action, notes }),
  }),
  reviewHistory: (id) => apiRequest(`/loan-applications/${id}/reviews`),
};

export const creditApi = {
  getLatestProfile: (customerId) => apiRequest(`/credit-profiles/customer/${customerId}/latest`),
  createProfile: (profile) => apiRequest('/credit-profiles', {
    method: 'POST',
    body: JSON.stringify(profile),
  }),
  score: (customerId) => apiRequest(`/credit-scores/customer/${customerId}`, { method: 'POST' }),
};
