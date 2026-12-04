const API_ROOT =
  import.meta.env?.VITE_API_ROOT ||
  '/maderas-finas-api';

export async function apiRequest(path, options = {}) {

  const headers = new Headers(options.headers || {});

  let body = options.body;

  if (
    body &&
    typeof body !== 'string' &&
    !(body instanceof FormData)
  ) {

    headers.set('Content-Type', 'application/json');

    body = JSON.stringify(body);

  }

  const response = await fetch(
    `${API_ROOT}/api/v1/${path}`,
    {
      ...options,
      body,
      headers,
      credentials: 'include'
    }
  );

  if (response.status === 204) {

    return null;

  }

  const type =
    response.headers.get('content-type') || '';

  const payload = type.includes('application/json')
    ? await response.json()
    : await response.text();

  if (!response.ok) {

    throw new Error(
      payload?.detail ||
      payload?.message ||
      payload?.error ||
      `Error ${response.status}`
    );

  }

  return payload;

}

export const apiLogin = async (email, password) => {

  const respuesta = await apiRequest('auth/login', {
    method: 'POST',
    body: { email, password }
  });

  return respuesta.usuario;

};

export const apiRegister = async (user) => {

  const {
    run,
    nombre,
    apellidos,
    email,
    password,
    telefono,
    region,
    comuna,
    direccion
  } = user;

  const respuesta = await apiRequest('auth/register', {
    method: 'POST',
    body: {
      run,
      nombre,
      apellidos,
      email,
      password,
      telefono,
      region,
      comuna,
      direccion
    }
  });

  return respuesta.usuario;

};

export const apiCurrentUser = async () =>
  (await apiRequest('auth/me')).usuario;

export const apiLogout = () =>
  apiRequest('auth/logout', {
    method: 'POST'
  });

export const apiRefresh = async () =>
  (await apiRequest('auth/refresh', {
    method: 'POST'
  })).usuario;

export const apiProducts = () =>
  apiRequest('products');

export const apiProductByCode = (codigo) =>
  apiRequest(
    `products/${encodeURIComponent(codigo)}`
  );

export const apiCreateProduct = (product) =>
  apiRequest('products', {
    method: 'POST',
    body: product
  });

export const apiUpdateProduct = (codigo, product) =>
  apiRequest(
    `products/${encodeURIComponent(codigo)}`,
    {
      method: 'PUT',
      body: product
    }
  );

export const apiDeleteProduct = (codigo) =>
  apiRequest(
    `products/${encodeURIComponent(codigo)}`,
    {
      method: 'DELETE'
    }
  );

export const apiUsers = () =>
  apiRequest('users');

export const apiUserById = (id) =>
  apiRequest(
    `users/${encodeURIComponent(id)}`
  );

export const apiCreateUser = (user) =>
  apiRequest('users', {
    method: 'POST',
    body: user
  });

export const apiUpdateUser = (id, user) =>
  apiRequest(
    `users/${encodeURIComponent(id)}`,
    {
      method: 'PUT',
      body: user
    }
  );

export const apiDeleteUser = (id) =>
  apiRequest(
    `users/${encodeURIComponent(id)}`,
    {
      method: 'DELETE'
    }
  );

export const apiOrders = () =>
  apiRequest('orders');

export const apiCreateOrder = (order) =>
  apiRequest('orders', {
    method: 'POST',
    body: order
  });

export const apiUpdateOrderStatus = (id, estado) =>
  apiRequest(
    `orders/${encodeURIComponent(
      String(id).replace('PED-', '')
    )}/status`,
    {
      method: 'PATCH',
      body: { estado }
    }
  );

function construirRutaReporte(
  ruta,
  desde,
  hasta
) {

  const parametros = new URLSearchParams();

  if (desde) {
    parametros.set('desde', desde);
  }

  if (hasta) {
    parametros.set('hasta', hasta);
  }

  const consulta = parametros.toString();

  return consulta
    ? `${ruta}?${consulta}`
    : ruta;

}

export const apiSalesReport = (desde, hasta) =>
  apiRequest(
    construirRutaReporte(
      'reports/sales',
      desde,
      hasta
    )
  );

export const apiDailySales = (desde, hasta) =>
  apiRequest(
    construirRutaReporte(
      'reports/sales/daily',
      desde,
      hasta
    )
  );

export const apiBestSellingProducts = (desde, hasta) =>
  apiRequest(
    construirRutaReporte(
      'reports/sales/products',
      desde,
      hasta
    )
  );

export const apiSalesByStatus = (desde, hasta) =>
  apiRequest(
    construirRutaReporte(
      'reports/sales/status',
      desde,
      hasta
    )
  );