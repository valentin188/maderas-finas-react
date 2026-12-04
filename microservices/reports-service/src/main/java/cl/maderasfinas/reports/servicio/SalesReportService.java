package cl.maderasfinas.reports.servicio;

import cl.maderasfinas.reports.client.BackendClient;
import cl.maderasfinas.reports.dto.OrderDto;
import cl.maderasfinas.reports.dto.SalesReportDto;
import cl.maderasfinas.reports.dto.SalesReportDto.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SalesReportService {

    private final BackendClient backendClient;

    private static final ZoneId ZONA_CHILE =
        ZoneId.of("America/Santiago");

    private static final BigDecimal CERO =
        BigDecimal.ZERO;

    private static final List<String> ESTADOS =
        List.of(
            "Pendiente",
            "En preparación",
            "Despachado",
            "Entregado",
            "Anulado"
        );

    public SalesReportService(
        BackendClient backendClient
    ) {

        this.backendClient = backendClient;
    }

    public SalesReportDto generarReporte(

        LocalDate desde,

        LocalDate hasta,

        String token
    ) {

        LocalDate hoy =
            LocalDate.now(ZONA_CHILE);

        LocalDate fechaHasta =
            hasta == null ? hoy : hasta;

        LocalDate fechaDesde =
            desde == null
                ? fechaHasta.withDayOfMonth(1)
                : desde;

        validarFechas(
            fechaDesde,
            fechaHasta
        );

        List<OrderDto> pedidos =
            backendClient.obtenerPedidos(token)
                .stream()
                .filter(pedido -> {

                    LocalDate fecha =
                        obtenerFecha(pedido);
                    return
                        !fecha.isBefore(fechaDesde)
                        &&
                        !fecha.isAfter(fechaHasta);
                })
                .toList();

        List<OrderDto> pedidosValidos =
            pedidos.stream()
                .filter(pedido ->
                    !pedido.esAnulado()
                )
                .toList();

        long totalPedidos =
            pedidos.size();

        long pendientes =
            contarEstado(
                pedidos,
                "Pendiente"
            );

        long preparacion =
            contarEstado(
                pedidos,
                "En preparación"
            );

        long despachados =
            contarEstado(
                pedidos,
                "Despachado"
            );

        long entregados =
            contarEstado(
                pedidos,
                "Entregado"
            );

        long anulados =
            contarEstado(
                pedidos,
                "Anulado"
            );

        long unidadesVendidas =
            pedidosValidos.stream()
                .mapToLong(
                    OrderDto::totalUnidades
                )
                .sum();

        BigDecimal montoTotal =
            sumarMontos(pedidosValidos);

        BigDecimal montoEntregado =
            sumarMontos(

                pedidos.stream()
                    .filter(
                        OrderDto::esEntregado
                    )
                    .toList()
            );

        BigDecimal montoAnulado =
            sumarMontos(

                pedidos.stream()
                    .filter(
                        OrderDto::esAnulado
                    )
                    .toList()
            );

        BigDecimal ticketPromedio =
            pedidosValidos.isEmpty()

                ? CERO

                : montoTotal.divide(

                    BigDecimal.valueOf(
                        pedidosValidos.size()
                    ),

                    2,

                    RoundingMode.HALF_UP
                );

        return new SalesReportDto(

            fechaDesde,
            fechaHasta,
            Instant.now(),
            "CLP",

            totalPedidos,
            pendientes,
            preparacion,
            despachados,
            entregados,
            anulados,

            unidadesVendidas,

            montoTotal,
            montoEntregado,
            montoAnulado,
            ticketPromedio,

            generarVentasDiarias(
                pedidosValidos,
                fechaDesde,
                fechaHasta
            ),

            generarRanking(
                pedidosValidos
            ),

            generarEstados(
                pedidos
            )
        );
    }

    private void validarFechas(

        LocalDate desde,

        LocalDate hasta
    ) {

        if (desde.isAfter(hasta)) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "La fecha desde no puede ser posterior a hasta"
            );
        }

        if (
            ChronoUnit.DAYS.between(
                desde,
                hasta
            ) > 365
        ) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "El reporte permite un maximo de 366 dias"
            );
        }
    }

    private LocalDate obtenerFecha(
        OrderDto pedido
    ) {

        return pedido.creadoEn()
            .atZone(ZONA_CHILE)
            .toLocalDate();
    }

    private long contarEstado(

        List<OrderDto> pedidos,

        String estado
    ) {

        return pedidos.stream()

            .filter(pedido ->

                estado.equalsIgnoreCase(
                    pedido.estado()
                )
            )

            .count();
    }

    private BigDecimal sumarMontos(
        List<OrderDto> pedidos
    ) {

        return pedidos.stream()

            .map(OrderDto::total)

            .reduce(
                CERO,
                BigDecimal::add
            );
    }

    private List<VentaDiaria>
        generarVentasDiarias(

            List<OrderDto> pedidos,

            LocalDate desde,

            LocalDate hasta
        ) {

        List<VentaDiaria> resultado =
            new ArrayList<>();

        for (

            LocalDate fecha = desde;

            !fecha.isAfter(hasta);

            fecha = fecha.plusDays(1)
        ) {

            LocalDate dia = fecha;

            List<OrderDto> pedidosDia =
                pedidos.stream()

                    .filter(pedido ->

                        obtenerFecha(pedido)
                            .equals(dia)
                    )

                    .toList();

            long unidades =
                pedidosDia.stream()

                    .mapToLong(
                        OrderDto::totalUnidades
                    )

                    .sum();

            resultado.add(

                new VentaDiaria(

                    dia,

                    pedidosDia.size(),

                    unidades,

                    sumarMontos(
                        pedidosDia
                    )
                )
            );
        }

        return resultado;
    }

    private List<ProductoVendido>
        generarRanking(

            List<OrderDto> pedidos
        ) {

        Map<String, ProductoVendido> ranking =
            new HashMap<>();

        for (OrderDto pedido : pedidos) {

            for (
                OrderDto.OrderItemDto item
                : pedido.articulos()
            ) {

                ProductoVendido anterior =
                    ranking.get(item.codigo());

                long cantidad =
                    item.cantidad();

                BigDecimal monto =
                    item.subtotal();

                if (anterior != null) {

                    cantidad +=
                        anterior.cantidadVendida();

                    monto = monto.add(
                        anterior.montoTotal()
                    );
                }

                ranking.put(

                    item.codigo(),

                    new ProductoVendido(

                        item.codigo(),

                        item.nombre(),

                        cantidad,

                        monto
                    )
                );
            }
        }

        return ranking.values()
            .stream()

            .sorted(

                Comparator.comparingLong(
                    ProductoVendido::cantidadVendida
                )

                .reversed()

                .thenComparing(

                    ProductoVendido::montoTotal,

                    Comparator.reverseOrder()
                )

                .thenComparing(
                    ProductoVendido::codigo
                )
            )

            .toList();
    }

    private List<EstadoPedido>
        generarEstados(

            List<OrderDto> pedidos
        ) {

        List<EstadoPedido> resultado =
            new ArrayList<>();

        for (String estado : ESTADOS) {

            List<OrderDto> filtrados =
                pedidos.stream()

                    .filter(pedido ->

                        estado.equalsIgnoreCase(
                            pedido.estado()
                        )
                    )

                    .toList();

            resultado.add(

                new EstadoPedido(

                    estado,

                    filtrados.size(),

                    sumarMontos(
                        filtrados
                    )
                )
            );
        }

        return resultado;
    }
}