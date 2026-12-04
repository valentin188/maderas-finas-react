package cl.maderasfinas.reports.controlador;

import cl.maderasfinas.reports.dto.SalesReportDto;
import cl.maderasfinas.reports.dto.SalesReportDto.*;
import cl.maderasfinas.reports.servicio.SalesReportService;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(
    name = "Reportes de ventas",
    description = "Indicadores administrativos de Maderas Finas"
)
@SecurityRequirement(name = "bearerAuth")
public class SalesReportController {

    private final SalesReportService service;

    public SalesReportController(
        SalesReportService service
    ) {

        this.service = service;
    }

    @GetMapping("/sales")
    @Operation(
        summary = "Obtener reporte completo de ventas",
        description = "Genera indicadores utilizando pedidos reales"
    )
    public ResponseEntity<SalesReportDto> reporteVentas(

        @RequestParam(required = false)
        @DateTimeFormat(
            iso = DateTimeFormat.ISO.DATE
        )
        LocalDate desde,

        @RequestParam(required = false)
        @DateTimeFormat(
            iso = DateTimeFormat.ISO.DATE
        )
        LocalDate hasta,

        @Parameter(hidden = true)
        @AuthenticationPrincipal
        Jwt jwt
    ) {

        return ResponseEntity.ok(

            service.generarReporte(

                desde,
                hasta,
                jwt.getTokenValue()
            )
        );
    }

    @GetMapping("/sales/daily")
    @Operation(
        summary = "Consultar ventas por dia"
    )
    public ResponseEntity<List<VentaDiaria>>
        ventasDiarias(

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate desde,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate hasta,

            @Parameter(hidden = true)
            @AuthenticationPrincipal
            Jwt jwt
        ) {

        SalesReportDto reporte =
            service.generarReporte(

                desde,
                hasta,
                jwt.getTokenValue()
            );

        return ResponseEntity.ok(
            reporte.ventasPorDia()
        );
    }

    @GetMapping("/sales/products")
    @Operation(
        summary = "Consultar productos mas vendidos"
    )
    public ResponseEntity<List<ProductoVendido>>
        productosVendidos(

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate desde,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate hasta,

            @Parameter(hidden = true)
            @AuthenticationPrincipal
            Jwt jwt
        ) {

        SalesReportDto reporte =
            service.generarReporte(

                desde,
                hasta,
                jwt.getTokenValue()
            );

        return ResponseEntity.ok(
            reporte.productosMasVendidos()
        );
    }

    @GetMapping("/sales/status")
    @Operation(
        summary = "Consultar pedidos agrupados por estado"
    )
    public ResponseEntity<List<EstadoPedido>>
        pedidosPorEstado(

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate desde,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate hasta,

            @Parameter(hidden = true)
            @AuthenticationPrincipal
            Jwt jwt
        ) {

        SalesReportDto reporte =
            service.generarReporte(

                desde,
                hasta,
                jwt.getTokenValue()
            );

        return ResponseEntity.ok(
            reporte.pedidosPorEstado()
        );
    }
}
