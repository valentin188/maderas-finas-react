package cl.maderasfinas.backend.servicio;
import cl.maderasfinas.backend.modelo.Product;import cl.maderasfinas.backend.repositorio.ProductRepository;import org.springframework.http.HttpStatus;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import org.springframework.web.server.ResponseStatusException;import java.util.List;
@Service public class ProductService {
 private final ProductRepository repo;public ProductService(ProductRepository r){repo=r;}
 public List<Product> all(){return repo.findAll();}public Product byCode(String c){return repo.findByCodigoIgnoreCase(c).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Producto no encontrado"));}
 @Transactional public Product create(Product p){if(repo.findByCodigoIgnoreCase(p.getCodigo()).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"El código de producto ya existe");return repo.save(p);}
 @Transactional public Product update(String c,Product p){Product x=byCode(c);x.updateFrom(p);return repo.save(x);}@Transactional public void delete(String c){repo.delete(byCode(c));}
}
