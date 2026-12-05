import { Link } from 'react-router-dom';

export default function Inicio() {

  return (

    <section className="container-fluid admin-dashboard py-4 px-3 px-lg-4">

      <h1 className="admin-dashboard-title">
        Panel de administración
      </h1>

      <p className="admin-dashboard-intro">
        Bienvenido al sistema de administración de Maderas Finas.
      </p>

      <p className="admin-dashboard-intro mb-5">
        Desde este panel puedes gestionar los productos,
        usuarios, reportes de ventas y devoluciones del sistema.
      </p>

      <div className="row g-4">

        {/* GESTION DE PRODUCTOS */}

        <div className="col-12 col-md-6 col-lg-3">

          <article className="card admin-dashboard-card h-100">

            <div className="card-body d-flex flex-column">

              <h2>Productos</h2>

              <p>
                Consulta y administra los productos
                disponibles en la tienda.
              </p>

              <Link
                to="/admin/productos"
                className="btn btn-madera mt-auto align-self-start"
              >
                Gestionar productos
              </Link>

            </div>

          </article>

        </div>

        {/* GESTION DE USUARIOS */}

        <div className="col-12 col-md-6 col-lg-3">

          <article className="card admin-dashboard-card h-100">

            <div className="card-body d-flex flex-column">

              <h2>Usuarios</h2>

              <p>
                Consulta y administra las cuentas de
                clientes, vendedores y administradores.
              </p>

              <Link
                to="/admin/usuarios"
                className="btn btn-madera mt-auto align-self-start"
              >
                Gestionar usuarios
              </Link>

            </div>

          </article>

        </div>

        {/* REPORTES DE VENTAS */}

        <div className="col-12 col-md-6 col-lg-3">

          <article className="card admin-dashboard-card h-100">

            <div className="card-body d-flex flex-column">

              <h2>Reporte de ventas</h2>

              <p>
                Consulta indicadores comerciales,
                montos de pedidos, ticket promedio
                y productos más vendidos.
              </p>

              <Link
                to="/admin/ventas"
                className="btn btn-madera mt-auto align-self-start"
              >
                Ver reporte de ventas
              </Link>

            </div>

          </article>

        </div>

        {/* GESTION DE DEVOLUCIONES */}

        <div className="col-12 col-md-6 col-lg-3">

          <article className="card admin-dashboard-card h-100">

            <div className="card-body d-flex flex-column">

              <h2>Devoluciones</h2>

              <p>
                Registra devoluciones parciales y totales,
                consulta su historial y administra
                la reposición de inventario.
              </p>

              <Link
                to="/admin/devoluciones"
                className="btn btn-madera mt-auto align-self-start"
              >
                Gestionar devoluciones
              </Link>

            </div>

          </article>

        </div>

      </div>

    </section>

  );
}
