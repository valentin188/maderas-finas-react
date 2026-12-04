import React from 'react';

import {
  fireEvent,
  render,
  screen,
  waitFor,
  cleanup
} from '@testing-library/react';

import { MemoryRouter } from 'react-router-dom';

import Usuarios from '../../../src/pages/admin/Usuarios';

describe('CRUD de usuarios - Maderas Finas', () => {

  let usuarios;
  let fetchMock;

  const usuarioInicial = {
    id: 1,
    run: '111111111',
    nombre: 'Ana',
    apellidos: 'Perez',
    email: 'ana@gmail.com',
    telefono: '+56912345678',
    region: 'Región Metropolitana de Santiago',
    comuna: 'Santiago',
    direccion: 'Calle de prueba 123',
    tipo: 'Cliente'
  };

  const respuesta = (datos, status = 200) =>
    new Response(
      status === 204 ? null : JSON.stringify(datos),
      {
        status,
        headers: {
          'Content-Type': 'application/json'
        }
      }
    );

  beforeEach(() => {

    localStorage.clear();

    usuarios = [{ ...usuarioInicial }];

    spyOn(window, 'confirm').and.returnValue(true);
    spyOn(window, 'scrollTo');

    fetchMock = spyOn(window, 'fetch')
      .and.callFake(async (url, opciones = {}) => {

        const metodo = opciones.method || 'GET';

        const ruta = String(url);
        const id = Number(ruta.split('/').pop());

        if (metodo === 'GET') {
          return respuesta(usuarios);
        }

        if (metodo === 'POST') {

          const datos = JSON.parse(opciones.body);

          const { password, ...datosPublicos } = datos;

          const nuevoUsuario = {
            ...datosPublicos,
            id: 2
          };

          usuarios.push(nuevoUsuario);

          return respuesta(nuevoUsuario, 201);
        }

        if (metodo === 'PUT') {

          const datos = JSON.parse(opciones.body);

          const { password, ...datosPublicos } = datos;

          usuarios = usuarios.map(u =>
            u.id === id
              ? { ...u, ...datosPublicos }
              : u
          );

          return respuesta(
            usuarios.find(u => u.id === id)
          );
        }

        if (metodo === 'DELETE') {

          usuarios = usuarios.filter(
            u => u.id !== id
          );

          return respuesta(null, 204);
        }

        return respuesta(
          { message: 'Método no permitido' },
          405
        );
      });
  });

  afterEach(() => {
    cleanup();
    localStorage.clear();
  });

  const montar = async () => {

    render(
      <MemoryRouter>
        <Usuarios />
      </MemoryRouter>
    );

    await screen.findByText('ana@gmail.com');
  };

  const cambiar = (campo, valor) => {

    fireEvent.change(
      document.querySelector(`[name="${campo}"]`),
      {
        target: { value: valor }
      }
    );
  };

  const solicitudes = metodo =>
    fetchMock.calls.allArgs().filter(
      ([url, opciones]) =>
        (opciones?.method || 'GET') === metodo
    );

  it('debe mostrar la gestión de usuarios', async () => {

    await montar();

    expect(
      screen.getByRole('heading', {
        name: /gestión de usuarios/i
      })
    ).toBeTruthy();
  });

  it('debe listar usuarios desde la API', async () => {

    await montar();

    expect(
      screen.getByText('ana@gmail.com')
    ).toBeTruthy();

    expect(
      solicitudes('GET').length
    ).toBeGreaterThan(0);
  });

  it('debe rechazar un RUN vacío', async () => {

    await montar();

    fireEvent.submit(
      document.querySelector('form')
    );

    expect(
      screen.getByRole('alert').textContent
    ).toContain('Ingresa un RUN válido');

    expect(
      solicitudes('POST').length
    ).toBe(0);
  });

  it('debe crear un usuario mediante POST', async () => {

    await montar();

    cambiar('run', '123456785');
    cambiar('nombre', 'Pedro');
    cambiar('apellidos', 'Gonzalez');
    cambiar('email', 'pedro@gmail.com');
    cambiar('password', 'Prueba1234');
    cambiar('telefono', '+56987654321');

    cambiar(
      'region',
      'Región Metropolitana de Santiago'
    );

    cambiar('comuna', 'Maipú');
    cambiar('direccion', 'Calle de prueba 456');
    cambiar('tipo', 'Cliente');

    fireEvent.click(
      screen.getByRole('button', {
        name: 'Crear usuario'
      })
    );

    expect(
      await screen.findByText('pedro@gmail.com')
    ).toBeTruthy();

    expect(
      solicitudes('POST').length
    ).toBe(1);

    const [url, opciones] = solicitudes('POST')[0];

    expect(String(url)).toMatch(/\/users$/);

    expect(
      JSON.parse(opciones.body).email
    ).toBe('pedro@gmail.com');
  });

  it('debe actualizar un usuario mediante PUT', async () => {

    await montar();

    fireEvent.click(
      screen.getByRole('button', {
        name: 'Editar'
      })
    );

    cambiar('nombre', 'Andrea');

    fireEvent.click(
      screen.getByRole('button', {
        name: 'Guardar cambios'
      })
    );

    expect(
      await screen.findByText('Andrea Perez')
    ).toBeTruthy();

    expect(
      solicitudes('PUT').length
    ).toBe(1);

    const [url, opciones] = solicitudes('PUT')[0];

    expect(String(url)).toMatch(/\/users\/1$/);

    expect(
      JSON.parse(opciones.body).nombre
    ).toBe('Andrea');

    expect(
      JSON.parse(opciones.body).password
    ).toBe('');
  });

  it('debe eliminar un usuario mediante DELETE', async () => {

    await montar();

    fireEvent.click(
      screen.getByRole('button', {
        name: 'Eliminar'
      })
    );

    await waitFor(() => {

      expect(
        screen.queryByText('ana@gmail.com')
      ).toBeNull();
    });

    expect(
      solicitudes('DELETE').length
    ).toBe(1);

    expect(
      String(solicitudes('DELETE')[0][0])
    ).toMatch(/\/users\/1$/);
  });

  it('debe filtrar los usuarios', async () => {

    await montar();

    fireEvent.change(
      screen.getByRole('searchbox'),
      {
        target: {
          value: 'usuario inexistente'
        }
      }
    );

    expect(
      screen.getByText(
        'No se encontraron usuarios.'
      )
    ).toBeTruthy();
  });

  it('debe cancelar la eliminación', async () => {

    await montar();

    window.confirm.and.returnValue(false);

    fireEvent.click(
      screen.getByRole('button', {
        name: 'Eliminar'
      })
    );

    expect(
      screen.getByText('ana@gmail.com')
    ).toBeTruthy();

    expect(
      solicitudes('DELETE').length
    ).toBe(0);
  });

  it('debe mostrar errores del backend', async () => {

    fetchMock.and.callFake(async () =>
      respuesta(
        { message: 'Error de conexión' },
        500
      )
    );

    render(
      <MemoryRouter>
        <Usuarios />
      </MemoryRouter>
    );

    expect(
      (await screen.findByRole('alert')).textContent
    ).toContain('Error de conexión');
  });

});