import React from 'react';

import {
  describe,
  it,
  expect,
  beforeEach,
  afterEach,
  vi
} from 'vitest';

import {
  render,
  screen,
  cleanup
} from '@testing-library/react';

import { MemoryRouter } from 'react-router-dom';

import { RutasApp } from '../src/App';

describe('Rutas protegidas - Maderas Finas', () => {

  const administrador = {
    id: 1,
    nombre: 'Ana',
    tipo: 'Admin'
  };

  const vendedor = {
    id: 2,
    nombre: 'Pedro',
    tipo: 'Vendedor'
  };

  const cliente = {
    id: 3,
    nombre: 'Maria',
    tipo: 'Cliente'
  };

  const producto = {
    codigo: 'PR001',
    nombre: 'Mesa de comedor',
    categoria: 'Muebles',
    material: 'Roble',
    precio: 250000,
    stock: 25,
    stockCritico: 5,
    tiempo: 8,
    imagen: 'mesa-comedor.jpg'
  };

  const respuesta = (datos, status = 200) =>
    new Response(
      JSON.stringify(datos),
      {
        status,
        headers: {
          'Content-Type': 'application/json'
        }
      }
    );

  beforeEach(() => {

    localStorage.clear();

    vi.spyOn(globalThis, 'fetch')
      .mockImplementation(async (url) => {

        const ruta = String(url);

        if (ruta.endsWith('/products')) {

          return respuesta([producto]);
        }

        if (ruta.endsWith('/orders')) {

          return respuesta([]);
        }

        if (ruta.endsWith('/users')) {

          return respuesta([]);
        }

        return respuesta(
          {
            message: 'Recurso no encontrado'
          },
          404
        );
      });
  });

  afterEach(() => {

    cleanup();

    localStorage.clear();

    vi.restoreAllMocks();
  });

  const montar = (
    ruta,
    usuarioActual = null,
    carrito = []
  ) => {

    return render(
      <MemoryRouter initialEntries={[ruta]}>

        <RutasApp
          usuarioActual={usuarioActual}
          iniciarSesion={vi.fn()}
          carrito={carrito}
          setCarrito={vi.fn()}
        />

      </MemoryRouter>
    );
  };

  const comprobarLogin = () => {

    expect(
      screen.getByRole('button', {
        name: /iniciar sesión/i
      })
    ).toBeTruthy();
  };

  const comprobarAdmin = () => {

    expect(
      screen.getByRole('heading', {
        name: 'Panel de administración'
      })
    ).toBeTruthy();
  };

  const comprobarVendedor = () => {

    expect(
      screen.getByRole('heading', {
        name: /^pedidos$/i
      })
    ).toBeTruthy();
  };

  const comprobarInicio = () => {

    expect(
      screen.getByRole('heading', {
        name: 'Maderas Finas',
        level: 1
      })
    ).toBeTruthy();
  };

  it('debe permitir el acceso a la página principal', () => {

    montar('/');

    comprobarInicio();
  });

  it('debe permitir consultar productos sin iniciar sesión', async () => {

    montar('/productos');

    expect(
      await screen.findByText(
        'Mesa de comedor'
      )
    ).toBeTruthy();
  });

  it('debe solicitar inicio de sesión para acceder al panel', () => {

    montar('/admin');

    comprobarLogin();
  });

  it('debe permitir el acceso al administrador', () => {

    montar('/admin', administrador);

    comprobarAdmin();
  });

  it('debe impedir al cliente acceder a administración', () => {

    montar('/admin', cliente);

    comprobarInicio();

    expect(
      screen.queryByRole('heading', {
        name: 'Panel de administración'
      })
    ).toBeNull();
  });

  it('debe impedir al vendedor acceder a administración', () => {

    montar('/admin', vendedor);

    comprobarInicio();

    expect(
      screen.queryByRole('link', {
        name: 'Ver catálogo completo'
      })
    ).toBeNull();
  });

  it('debe permitir al administrador acceder a usuarios', async () => {

    montar(
      '/admin/usuarios',
      administrador
    );

    expect(
      await screen.findByRole('heading', {
        name: /gestión de usuarios/i
      })
    ).toBeTruthy();
  });

  it('debe permitir al administrador gestionar productos', async () => {

    montar(
      '/admin/productos',
      administrador
    );

    expect(
      await screen.findByText('PR001')
    ).toBeTruthy();

    expect(
      screen.getByRole('heading', {
        name: /gestión de productos/i
      })
    ).toBeTruthy();
  });

  it('debe impedir al cliente administrar usuarios', () => {

    montar(
      '/admin/usuarios',
      cliente
    );

    comprobarInicio();
  });

  it('debe impedir al vendedor administrar productos', () => {

    montar(
      '/admin/productos',
      vendedor
    );

    comprobarInicio();
  });

  it('debe permitir al vendedor consultar pedidos', async () => {

    montar('/pedidos', vendedor);

    comprobarVendedor();

    expect(
      await screen.findByRole('option', {
        name: /mesa de comedor/i
      })
    ).toBeTruthy();
  });

  it('debe permitir al administrador acceder a pedidos', async () => {

    montar(
      '/pedidos',
      administrador
    );

    comprobarVendedor();

    expect(
      await screen.findByRole('option', {
        name: /mesa de comedor/i
      })
    ).toBeTruthy();
  });

  it('debe bloquear pedidos para visitantes', () => {

    montar('/pedidos');

    comprobarLogin();
  });

  it('debe impedir al cliente acceder a la gestión de pedidos', () => {

    montar('/pedidos', cliente);

    comprobarInicio();
  });

  it('debe redirigir al administrador hacia su panel', () => {

    const rutas = [
      '/productos',
      '/productos/PR001',
      '/categorias',
      '/ofertas',
      '/carrito',
      '/checkout',
      '/resultado-pago/exitosa'
    ];

    rutas.forEach(ruta => {

      const vista = montar(
        ruta,
        administrador
      );

      comprobarAdmin();

      vista.unmount();
    });
  });

  it('debe redirigir al vendedor hacia pedidos', async () => {

    const rutas = [
      '/productos',
      '/productos/PR001',
      '/categorias',
      '/ofertas',
      '/carrito',
      '/checkout',
      '/resultado-pago/exitosa'
    ];

    for (const ruta of rutas) {

      const vista = montar(
        ruta,
        vendedor
      );

      comprobarVendedor();

      await screen.findByRole('option', {
        name: /mesa de comedor/i
      });

      vista.unmount();
    }
  });

  it('debe solicitar autenticación antes de comprar', () => {

    montar('/checkout');

    comprobarLogin();
  });

  it('debe permitir al cliente finalizar su compra', () => {

    montar(
      '/checkout',
      cliente,
      [
        {
          codigo: 'PR001',
          cantidad: 1
        }
      ]
    );

    expect(
      screen.getByRole('heading', {
        name: 'Checkout'
      })
    ).toBeTruthy();

    expect(
      screen.getByRole('button', {
        name: /pagar ahora/i
      })
    ).toBeTruthy();
  });

});