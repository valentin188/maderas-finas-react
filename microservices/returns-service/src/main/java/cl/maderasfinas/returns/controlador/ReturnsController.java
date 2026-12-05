package cl.maderasfinas.returns.controlador;

import cl.maderasfinas.returns.dto.ReturnRequestDto;
import cl.maderasfinas.returns.dto.ReturnResponseDto;
import cl.maderasfinas.returns.servicio.ReturnsService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import java.util.List;

@RestController
@RequestMapping("/api/v1/returns")
@Tag(
    name = "Devoluciones",
    description = "Gestion administrativa de devoluciones de Maderas Finas"
)
@SecurityRequirement(name = "bearerAuth")
public class ReturnsController {

    private final ReturnsService service;

    public ReturnsController(
        ReturnsService service
    ) {

        this.service = service;

    }

    // CONSULTAR TODAS LAS DEVOLUCIONES

    @GetMapping
    @Operation(
        summary = "Consultar devoluciones",
        description = "Permite consultar todas las devoluciones o filtrar por pedido"
    )
    @ApiResponses({

        @ApiResponse(
            responseCode = "200",
            description = "Consulta exitosa"
        ),

        @ApiResponse(
            responseCode = "400",
            description = "Identificador invalido"
        ),

        @ApiResponse(
            responseCode = "401",
            description = "Usuario no autenticado"
        ),

        @ApiResponse(
            responseCode = "403",
            description = "Acceso prohibido"
        ),

        @ApiResponse(
            responseCode = "503",
            description = "Backend no disponible"
        )

    })
    public ResponseEntity<List<ReturnResponseDto>>
        obtenerDevoluciones(

        @Parameter(
            description = "Identificador opcional del pedido",
            example = "PED-1"
        )
        @RequestParam(required = false)
        String pedidoId,

        @Parameter(hidden = true)
        @AuthenticationPrincipal
        Jwt jwt

    ) {

        return ResponseEntity.ok(

            service.obtenerDevoluciones(

                pedidoId,

                jwt.getTokenValue()

            )

        );

    }

    // CONSULTAR DEVOLUCION POR ID

    @GetMapping("/{id}")
    @Operation(
        summary = "Consultar devolucion especifica",
        description = "Obtiene el detalle completo de una devolucion"
    )
    @ApiResponses({

        @ApiResponse(
            responseCode = "200",
            description = "Devolucion encontrada"
        ),

        @ApiResponse(
            responseCode = "400",
            description = "Identificador invalido"
        ),

        @ApiResponse(
            responseCode = "401",
            description = "Usuario no autenticado"
        ),

        @ApiResponse(
            responseCode = "403",
            description = "Acceso prohibido"
        ),

        @ApiResponse(
            responseCode = "404",
            description = "Devolucion no encontrada"
        )

    })
    public ResponseEntity<ReturnResponseDto>
        obtenerDevolucion(

        @Parameter(
            description = "Identificador de devolucion",
            example = "DEV-1"
        )
        @PathVariable
        String id,

        @Parameter(hidden = true)
        @AuthenticationPrincipal
        Jwt jwt

    ) {

        return ResponseEntity.ok(

            service.obtenerDevolucion(

                id,

                jwt.getTokenValue()

            )

        );

    }

    // REGISTRAR DEVOLUCION

    @PostMapping
    @Operation(
        summary = "Registrar devolucion",
        description = "Registra una devolucion parcial o total y repone inventario cuando corresponde"
    )
    @ApiResponses({

        @ApiResponse(
            responseCode = "201",
            description = "Devolucion registrada"
        ),

        @ApiResponse(
            responseCode = "400",
            description = "Solicitud invalida"
        ),

        @ApiResponse(
            responseCode = "401",
            description = "Usuario no autenticado"
        ),

        @ApiResponse(
            responseCode = "403",
            description = "Acceso prohibido"
        ),

        @ApiResponse(
            responseCode = "404",
            description = "Pedido no encontrado"
        ),

        @ApiResponse(
            responseCode = "409",
            description = "Conflicto de cantidades, estado o idempotencia"
        ),

        @ApiResponse(
            responseCode = "503",
            description = "Backend no disponible"
        )

    })
    public ResponseEntity<ReturnResponseDto>
        registrarDevolucion(

        @Valid
        @RequestBody
        ReturnRequestDto solicitud,

        @Parameter(
            description = "Clave unica para evitar operaciones duplicadas",
            example = "devolucion-ped-1-001",
            required = true
        )
        @RequestHeader("Idempotency-Key")
        String claveIdempotencia,

        @Parameter(hidden = true)
        @AuthenticationPrincipal
        Jwt jwt

    ) {

        ReturnResponseDto respuesta =
            service.registrarDevolucion(

                solicitud,

                claveIdempotencia,

                jwt.getTokenValue()

            );

        return ResponseEntity

            .status(HttpStatus.CREATED)

            .body(respuesta);
    }
}
