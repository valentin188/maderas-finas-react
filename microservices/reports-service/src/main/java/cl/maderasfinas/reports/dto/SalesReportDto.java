package cl.maderasfinas.reports.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;

public record SalesReportDto(

    LocalDate desde,
    LocalDate hasta,
    Instant fechaGeneracion,
    String moneda,

    long totalPedidos,
    long pedidosPendientes,
    long pedidosEnPreparacion,
    long pedidosDespachados,
    long pedidosEntregados,
    long pedidosAnulados,

    long unidadesVendidas,

    BigDecimal montoTotalPedidos,
    BigDecimal montoEntregado,
    BigDecimal montoAnulado,
    BigDecimal ticketPromedio,

    List<VentaDiaria> ventasPorDia,

    List<ProductoVendido> productosMasVendidos,

    List<EstadoPedido> pedidosPorEstado

) {

    public record VentaDiaria(

        LocalDate fecha,
        long cantidadPedidos,
        long unidadesVendidas,
        BigDecimal montoTotal

    ) {}

    public record ProductoVendido(

        String codigo,
        String nombre,
        long cantidadVendida,
        BigDecimal montoTotal

    ) {}

    public record EstadoPedido(

        String estado,
        long cantidad,
        BigDecimal montoTotal

    ) {}

}