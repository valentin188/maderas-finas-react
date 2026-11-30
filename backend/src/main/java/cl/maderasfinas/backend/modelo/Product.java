package cl.maderasfinas.backend.modelo;
import jakarta.persistence.*;import jakarta.validation.constraints.*;import java.math.BigDecimal;
@Entity @Table(name="productos",uniqueConstraints=@UniqueConstraint(columnNames="codigo"))
public class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @NotBlank @Column(nullable=false,length=20) private String codigo;
 @NotBlank @Column(nullable=false,length=100) private String nombre;
 @NotBlank @Column(nullable=false,length=60) private String categoria;
 @NotBlank @Column(nullable=false,length=80) private String material;
 @Min(1) @Column(nullable=false) private int tiempo;
 @NotNull @DecimalMin("0.0") @Column(nullable=false,precision=12,scale=2) private BigDecimal precio;
 @Min(0) @Column(nullable=false) private int stock;
 @Min(0) @Column(nullable=false) private int stockCritico;
 @NotBlank @Column(nullable=false,length=200) private String imagen;
 protected Product(){}
 public Product(String c,String n,String ca,String m,int t,BigDecimal p,int s,int sc,String i){codigo=c;nombre=n;categoria=ca;material=m;tiempo=t;precio=p;stock=s;stockCritico=sc;imagen=i;}
 public Long getId(){return id;} public String getCodigo(){return codigo;} public String getNombre(){return nombre;} public String getCategoria(){return categoria;} public String getMaterial(){return material;} public int getTiempo(){return tiempo;} public BigDecimal getPrecio(){return precio;} public int getStock(){return stock;} public int getStockCritico(){return stockCritico;} public String getImagen(){return imagen;}
 public void updateFrom(Product p){codigo=p.codigo;nombre=p.nombre;categoria=p.categoria;material=p.material;tiempo=p.tiempo;precio=p.precio;stock=p.stock;stockCritico=p.stockCritico;imagen=p.imagen;}
 public void reduceStock(int q){if(q<1||stock<q)throw new IllegalArgumentException("Stock insuficiente para "+codigo);stock-=q;}
}
