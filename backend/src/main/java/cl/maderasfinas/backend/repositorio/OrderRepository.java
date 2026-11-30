package cl.maderasfinas.backend.repositorio;
import cl.maderasfinas.backend.modelo.PurchaseOrder;import org.springframework.data.jpa.repository.*;import java.util.*;
public interface OrderRepository extends JpaRepository<PurchaseOrder,Long>{@Override @EntityGraph(attributePaths={"articulos","articulos.producto"}) List<PurchaseOrder> findAll();@Override @EntityGraph(attributePaths={"articulos","articulos.producto"}) Optional<PurchaseOrder> findById(Long id);}
