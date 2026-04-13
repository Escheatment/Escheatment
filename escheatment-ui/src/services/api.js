import axios from 'axios';

// In dev, Vite proxies /api to localhost:8080
// In production, set VITE_API_BASE_URL env variable
const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api';

const api = axios.create({
  baseURL: API_BASE,
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' }
});

// ---- Search API ----

export async function searchProperties(name, state = null) {
  const params = { name };
  if (state && state !== 'ALL') params.state = state;
  const { data } = await api.get('/search', { params });
  return data;
}

export async function searchExact(name, state = null) {
  const params = { name };
  if (state && state !== 'ALL') params.state = state;
  const { data } = await api.get('/search/exact', { params });
  return data;
}

// ---- Stats API ----

export async function getStats() {
  const { data } = await api.get('/stats');
  return data;
}

// ---- Admin API ----

export async function triggerIngestion(stateCode) {
  const { data } = await api.post(`/admin/ingest/${stateCode}`);
  return data;
}

export async function triggerAllIngestion() {
  const { data } = await api.post('/admin/ingest-all');
  return data;
}

export async function getIngestionJobs() {
  const { data } = await api.get('/admin/jobs');
  return data;
}

export async function getAdapters() {
  const { data } = await api.get('/admin/adapters');
  return data;
}

export default api;
