package cl.maderasfinas.reports.servicio;

import cl.maderasfinas.reports.client.BackendClient;
import cl.maderasfinas.reports.dto.OrderDto;
import cl.maderasfinas.reports.dto.OrderDto.OrderItemDto;
import cl.maderasfinas.reports.dto.SalesReportDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SalesReportServiceTest {
    @Mock
    private BackendClient backendClient;
    @InjectMocks
    private SalesReportService service;
    private static final String TOKEN = "token-administrador-prueba";
    private final LocalDate desde = LocalDate.of(2026, 12, 1);
    private final LocalDate hasta = LocalDate.of(2026, 12, 5);
    private List<OrderDto> pedidos;

    @BeforeEach
    void prepararDatos() {
        pedidos = List.of(
            crearPedido("PED-1", "Entregado", "2026-12-01T15:00:00Z", "PR001", "Mesa de comedor", 100000, 2),
            crearPedido("PED-2", "Pendiente", "2026-12-02T15:00:00Z", "PR002", "Silla de madera", 50000, 3),
            crearPedido("PED-3", "Anulado", "2026-12-03T15:00:00Z", "PR003", "Escritorio", 80000, 1),
            crearPedido("PED-4", "Despachado", "2026-12-04T15:00:00Z", "PR001", "Mesa de comedor", 100000, 1)
        );
    }

    private OrderDto crearPedido(String id, String estado, String fecha,
            String codigo, String nombre, long precio, int cantidad) {
        BigDecimal precioUnitario = BigDecimal.valueOf(precio);
        return new OrderDto(id, "Cliente de prueba", "cliente@gmail.com", "912345678",
            List.of(new OrderItemDto(codigo, nombre, precioUnitario, cantidad)),
            precioUnitario.multiply(BigDecimal.valueOf(cantidad)), estado, Instant.parse(fecha));
    }

    private SalesReportDto generarReporte() {
        when(backendClient.obtenerPedidos(TOKEN)).thenReturn(pedidos);
        return service.generarReporte(desde, hasta, TOKEN);
    }

    @Test
    void debeContarTodosLosPedidos() {
        assertEquals(4, generarReporte().totalPedidos());
    }

    @Test
    void debeContarPedidosPendientes() {
        assertEquals(1, generarReporte().pedidosPendientes());
    }

    @Test
    void debeContarPedidosEntregados() {
        assertEquals(1, generarReporte().pedidosEntregados());
    }

    @Test
    void debeContarPedidosDespachados() {
        assertEquals(1, generarReporte().pedidosDespachados());
    }

    @Test
    void debeContarPedidosAnulados() {
        assertEquals(1, generarReporte().pedidosAnulados());
    }

    @Test
    void debeExcluirMontosAnulados() {
        SalesReportDto reporte = generarReporte();
        assertEquals(0, reporte.montoTotalPedidos().compareTo(BigDecimal.valueOf(450000)));
        assertEquals(0, reporte.montoAnulado().compareTo(BigDecimal.valueOf(80000)));
    }

    @Test
    void debeCalcularMontoEntregado() {
        assertEquals(0, generarReporte().montoEntregado().compareTo(BigDecimal.valueOf(200000)));
    }

    @Test
    void debeCalcularUnidadesVendidas() {
        assertEquals(6, generarReporte().unidadesVendidas());
    }

    @Test
    void debeCalcularTicketPromedio() {
        assertEquals(0, generarReporte().ticketPromedio().compareTo(BigDecimal.valueOf(150000)));
    }

    @Test
    void debeOrdenarProductosVendidos() {
        SalesReportDto reporte = generarReporte();
        assertEquals(2, reporte.productosMasVendidos().size());
        assertEquals("PR001", reporte.productosMasVendidos().get(0).codigo());
        assertEquals(3, reporte.productosMasVendidos().get(0).cantidadVendida());
        assertEquals("PR002", reporte.productosMasVendidos().get(1).codigo());
    }

    @Test
    void debeGenerarVentasDiarias() {
        SalesReportDto reporte = generarReporte();
        assertEquals(5, reporte.ventasPorDia().size());
        assertEquals(desde, reporte.ventasPorDia().get(0).fecha());
        assertEquals(1, reporte.ventasPorDia().get(0).cantidadPedidos());
        assertEquals(2, reporte.ventasPorDia().get(0).unidadesVendidas());
        assertEquals(0, reporte.ventasPorDia().get(2).cantidadPedidos());
        assertEquals(0, reporte.ventasPorDia().get(4).cantidadPedidos());
    }

    @Test
    void debeFiltrarPedidosPorFecha() {
        when(backendClient.obtenerPedidos(TOKEN)).thenReturn(pedidos);
        SalesReportDto reporte = service.generarReporte(desde, desde.plusDays(1), TOKEN);
        assertEquals(2, reporte.totalPedidos());
        assertEquals(0, reporte.montoTotalPedidos().compareTo(BigDecimal.valueOf(350000)));
    }

    @Test
    void debeRechazarFechasInvertidas() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> service.generarReporte(hasta, desde, TOKEN));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(backendClient);
    }

    @Test
    void debeRechazarRangosSuperioresAlLimite() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> service.generarReporte(desde, desde.plusDays(366), TOKEN));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(backendClient);
    }

    @Test
    void debeGenerarReporteVacio() {
        when(backendClient.obtenerPedidos(TOKEN)).thenReturn(List.of());
        SalesReportDto reporte = service.generarReporte(desde, hasta, TOKEN);
        assertEquals(0, reporte.totalPedidos());
        assertEquals(0, reporte.unidadesVendidas());
        assertEquals(BigDecimal.ZERO, reporte.montoTotalPedidos());
        assertEquals(BigDecimal.ZERO, reporte.ticketPromedio());
        assertTrue(reporte.productosMasVendidos().isEmpty());
        assertEquals("CLP", reporte.moneda());
        assertEquals(5, reporte.pedidosPorEstado().size());
        verify(backendClient, times(1)).obtenerPedidos(TOKEN);
    }
}