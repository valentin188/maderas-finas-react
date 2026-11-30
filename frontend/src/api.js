const API_ROOT = import.meta.env.VITE_API_ROOT || '/maderas-finas-api';

export async function apiRequest(path, options = {}) {
  const headers = new Headers(options.headers || {});
  let body = options.body;
  if (body && typeof body !== 'string' && !(body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
    body = JSON.stringify(body);
  }
  const response = await fetch(`${API_ROOT}/api/v1/${path}`, {
    ...options,
    body,
    headers,
    credentials: 'include',
  });
  if (response.status === 204) return null;
  const type = response.headers.get('content-type') || '';
  const payload = type.includes('application/json') ? await response.json() : await response.text();
  if (!response.ok) {
    throw new Error(payload?.detail || payload?.message || payload?.error || `Error ${response.status}`);
  }
  return payload;
}

export const apiLogin = async (email, password) => (await apiRequest('auth/login', { method: 'POST', body: { email, password } })).usuario;
export const apiRegister = async (user) => {
  const { run, nombre, apellidos, email, password, telefono, region, comuna, direccion } = user;
  return (await apiRequest('auth/register', {
    method: 'POST',
    body: { run, nombre, apellidos, email, password, telefono, region, comuna, direccion },
  })).usuario;
};
export const apiCurrentUser = async () => (await apiRequest('auth/me')).usuario;
export const apiLogout = () => apiRequest('auth/logout', { method: 'POST' });
export const apiProducts = () => apiRequest('products');
export const apiCreateProduct = (product) => apiRequest('products', { method: 'POST', body: product });
export const apiUpdateProduct = (code, product) => apiRequest(`products/${encodeURIComponent(code)}`, { method: 'PUT', body: product });
export const apiDeleteProduct = (code) => apiRequest(`products/${encodeURIComponent(code)}`, { method: 'DELETE' });
export const apiUsers = () => apiRequest('users');
export const apiCreateUser = (user) => apiRequest('users', { method: 'POST', body: user });
export const apiOrders = () => apiRequest('orders');
export const apiCreateOrder = (order) => apiRequest('orders', { method: 'POST', body: order });
export const apiUpdateOrderStatus = (id, estado) => apiRequest(`orders/${encodeURIComponent(id.replace('PED-', ''))}/status`, { method: 'PATCH', body: { estado } });

