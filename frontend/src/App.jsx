import { useEffect, useState } from 'react';

import {
  BrowserRouter,
  Navigate,
  Route,
  Routes
} from 'react-router-dom';

import Navbar from './components/Navbar';
import Footer from './components/Footer';

import Inicio from './pages/home/Inicio';
import Productos from './pages/Productos';
import Categorias from './pages/Categorias';
import Ofertas from './pages/Ofertas';
import ProductoDetalle from './pages/ProductoDetalle';

import Login from './pages/Login';
import Registro from './pages/Registro';

import PanelAdmin from './pages/admin/Inicio';
import Usuarios from './pages/admin/Usuarios';
import ProductosAdmin from './pages/admin/Productos';
import Ventas from './pages/admin/Ventas';
import Devoluciones from './pages/admin/Devoluciones';

import Pedidos from './pages/vendedor/Pedidos';
import Carrito from './pages/Carrito';
import Checkout from './pages/Checkout';
import ResultadoCompra from './pages/ResultadoCompra';

import {
  guardarCarrito,
  guardarCatalogoProductos,
  obtenerCarrito
} from './data/mockData';

// COMUNICACION CON API GATEWAY

import {
  apiCurrentUser,
  apiLogout,
  apiProducts
} from './api';

// CONFIGURACION DE RUTAS

export function RutasApp({

  usuarioActual,
  iniciarSesion,
  carrito,
  setCarrito

}) {

  const tipo = String(
    usuarioActual?.tipo || ''
  ).trim().toLowerCase();

  const esPersonal =
    ['admin', 'vendedor'].includes(tipo);

  const destinoPersonal =
    tipo === 'admin'
      ? '/admin'
      : '/pedidos';

  // PROTEGER RUTAS SEGUN EL ROL

  const protegerRuta = (roles, pagina) => {

    if (!usuarioActual) {

      return (
        <Navigate
          to="/login"
          replace
        />
      );

    }

    return roles.includes(tipo)

      ? pagina

      : <Navigate to="/" replace />;

  };

  // RESTRINGIR TIENDA PARA PERSONAL INTERNO

  const protegerTienda = pagina =>

    esPersonal

      ? <Navigate
          to={destinoPersonal}
          replace
        />

      : pagina;

  return (

    <Routes>

      {/* PAGINA PRINCIPAL */}

      <Route
        path="/"
        element={
          <Inicio modoInterno={esPersonal} />
        }
      />

      {/* CATALOGO DE PRODUCTOS */}

      <Route
        path="/productos"
        element={protegerTienda(
          <Productos setCarrito={setCarrito} />
        )}
      />

      <Route
        path="/productos/:codigo"
        element={protegerTienda(
          <ProductoDetalle />
        )}
      />

      <Route
        path="/categorias"
        element={protegerTienda(
          <Categorias />
        )}
      />

      <Route
        path="/ofertas"
        element={protegerTienda(
          <Ofertas />
        )}
      />

      {/* AUTENTICACION */}

      <Route
        path="/login"
        element={
          <Login
            usuarioActual={usuarioActual}
            setUsuarioActual={iniciarSesion}
          />
        }
      />

      <Route
        path="/registro"
        element={
          <Registro
            setUsuarioActual={iniciarSesion}
          />
        }
      />

      {/* PEDIDOS */}

      <Route
        path="/pedidos"
        element={protegerRuta(
          ['vendedor', 'admin'],
          <Pedidos />
        )}
      />

      {/* CARRITO DE COMPRAS */}

      <Route
        path="/carrito"
        element={protegerTienda(
          <Carrito
            carrito={carrito}
            setCarrito={setCarrito}
          />
        )}
      />

      {/* FINALIZACION DE COMPRA */}

      <Route
        path="/checkout"
        element={
          usuarioActual

            ? protegerTienda(
                <Checkout
                  carrito={carrito}
                  setCarrito={setCarrito}
                  usuarioActual={usuarioActual}
                />
              )

            : <Navigate
                to="/login"
                state={{ from: '/checkout' }}
                replace
              />
        }
      />

      <Route
        path="/resultado-pago/:estado"
        element={protegerTienda(
          <ResultadoCompra />
        )}
      />

      {/* PANEL ADMINISTRATIVO */}

      <Route
        path="/admin"
        element={protegerRuta(
          ['admin'],
          <PanelAdmin />
        )}
      />

      {/* CRUD DE USUARIOS */}

      <Route
        path="/admin/usuarios"
        element={protegerRuta(
          ['admin'],
          <Usuarios />
        )}
      />

      {/* CRUD DE PRODUCTOS */}

      <Route
        path="/admin/productos"
        element={protegerRuta(
          ['admin'],
          <ProductosAdmin />
        )}
      />

      {/* REPORTES DE VENTAS */}

      <Route
        path="/admin/ventas"
        element={protegerRuta(
          ['admin'],
          <Ventas />
        )}
      />

      {/* GESTION DE DEVOLUCIONES */}

      <Route
        path="/admin/devoluciones"
        element={protegerRuta(
          ['admin'],
          <Devoluciones />
        )}
      />

    </Routes>

  );

}

// COMPONENTE PRINCIPAL

export default function App() {

  const [usuarioActual, setUsuarioActual] =
    useState(null);

  const [sesionLista, setSesionLista] =
    useState(false);

  const [carrito, setCarrito] =
    useState(() => obtenerCarrito());

  // RECUPERAR SESION Y CATALOGO REAL

  useEffect(() => {

    Promise.all([

      apiCurrentUser().catch(() => null),

      apiProducts().catch(() => null)

    ])

      .then(([usuario, productos]) => {

        setUsuarioActual(usuario);

        if (!productos) return;

        guardarCatalogoProductos(productos);

        setCarrito(actual => {

          const catalogo = new Map(

            productos.map(producto => [

              producto.codigo,

              producto

            ])

          );

          const actualizado = actual.flatMap(item => {

            const producto =
              catalogo.get(item.codigo);

            if (
              !producto ||
              Number(producto.stock) < 1
            ) {

              return [];

            }

            return [

              {

                ...producto,

                cantidad: Math.min(

                  Number(item.cantidad) || 1,

                  Number(producto.stock)

                )

              }

            ];

          });

          guardarCarrito(actualizado);

          return actualizado;

        });

      })

      .finally(() => setSesionLista(true));

  }, []);

  // CERRAR SESION

  const cerrarSesion = async () => {

    try {

      await apiLogout();

    } finally {

      setUsuarioActual(null);

    }

  };

  // TOTAL DE PRODUCTOS EN EL CARRITO

  const cantidadTotalCarrito =
    carrito.reduce(

      (total, item) =>
        total + (item.cantidad || 1),

      0

    );

  // ESTADO DE CARGA

  if (!sesionLista) {

    return (

      <div
        className="container py-5 text-center"
        role="status"
      >

        Cargando sesión…

      </div>

    );

  }

  // ESTRUCTURA GENERAL

  return (

    <BrowserRouter>

      <div className="d-flex flex-column min-vh-100">

        <Navbar

          usuarioActual={usuarioActual}

          cerrarSesion={cerrarSesion}

          cantidadCarrito={cantidadTotalCarrito}

        />

        <main className="flex-grow-1">

          <RutasApp

            usuarioActual={usuarioActual}

            iniciarSesion={setUsuarioActual}

            carrito={carrito}

            setCarrito={setCarrito}

          />

        </main>

        <Footer usuarioActual={usuarioActual} />

      </div>

    </BrowserRouter>
  );
}
