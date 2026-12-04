package cl.maderasfinas.reports.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDto(

    String id,

    String cliente,

    String email,

    String telefono,

    List<OrderItemDto> articulos,

    BigDecimal total,

    String estado,

    Instant creadoEn

) {

    public OrderDto {

        articulos = articulos == null
            ? List.of()
            : List.copyOf(articulos);

    }

    public record OrderItemDto(

        String codigo,

        String nombre,

        BigDecimal precio,

        int cantidad

    ) {

        public BigDecimal subtotal() {

            return precio.multiply(
                BigDecimal.valueOf(cantidad)
            );

        }

    }

    public boolean esAnulado() {

        return "Anulado".equalsIgnoreCase(estado);

    }

    public boolean esEntregado() {

        return "Entregado".equalsIgnoreCase(estado);

    }

    public long totalUnidades() {

        return articulos.stream()
            .mapToLong(OrderItemDto::cantidad)
            .sum();

    }

}