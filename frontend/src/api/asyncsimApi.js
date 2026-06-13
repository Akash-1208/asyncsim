import axios from 'axios';

const api = axios.create({
  baseURL: '/api'
});

const triggerBaseURL = import.meta.env.VITE_BACKEND_URL ?? 'http://localhost:8080';

export const listTemplates = () => api.get('/templates').then((res) => res.data);
export const getTemplate = (id) => api.get(`/templates/${id}`).then((res) => res.data);
export const createTemplate = (payload) => api.post('/templates', payload).then((res) => res.data);
export const updateTemplate = (id, payload) => api.put(`/templates/${id}`, payload).then((res) => res.data);
export const deleteTemplate = (id) => api.delete(`/templates/${id}`);
export const listRuns = () => api.get('/runs').then((res) => res.data);
export const getRun = (id) => api.get(`/runs/${id}`).then((res) => res.data);
export const cancelRun = (id) => api.delete(`/runs/${id}`);
export const triggerSimulation = (templateName, payload, method = 'POST', options = {}) =>
  axios.request({
    url: `${triggerBaseURL}${options.url ?? `/${templateName}${options.pathSuffix ?? ''}`}`,
    method,
    params: options.queryParams ?? {},
    data: payload,
    headers: { 'Content-Type': 'application/json' },
    transformRequest: [(data) => data]
  });
