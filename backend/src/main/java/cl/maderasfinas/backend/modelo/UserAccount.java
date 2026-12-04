package cl.maderasfinas.backend.modelo;

import jakarta.persistence.*;

@Entity
@Table(
    name = "usuarios",
    uniqueConstraints = @UniqueConstraint(
        columnNames = "email"
    )
)
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 20)
    private String run;

    @Column(nullable = false, length = 50)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(nullable = false, length = 120)
    private String email;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(length = 20)
    private String telefono;

    @Column(length = 60)
    private String region;

    @Column(length = 60)
    private String comuna;

    @Column(length = 300)
    private String direccion;

    @Column(nullable = false)
    private boolean activo = true;

    protected UserAccount() {
    }

    public UserAccount(
        String run,
        String nombre,
        String apellidos,
        String email,
        String hash,
        Role role,
        String telefono,
        String region,
        String comuna,
        String direccion
    ) {
        this.run = run;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.email = email.toLowerCase().trim();
        this.passwordHash = hash;
        this.role = role;
        this.telefono = telefono;
        this.region = region;
        this.comuna = comuna;
        this.direccion = direccion;
    }

    public Long getId() {
        return id;
    }

    public String getRun() {
        return run;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getRegion() {
        return region;
    }

    public String getComuna() {
        return comuna;
    }

    public String getDireccion() {
        return direccion;
    }

    public boolean isActivo() {
        return activo;
    }
    
    public void update(
        String nombre,
        String apellidos,
        String telefono,
        String direccion,
        Role role
    ) {
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.telefono = telefono;
        this.direccion = direccion;
        this.role = role;
    }

    public void update(
        String run,
        String nombre,
        String apellidos,
        String email,
        String telefono,
        String region,
        String comuna,
        String direccion,
        Role role
    ) {
        this.run = run;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.email = email.toLowerCase().trim();
        this.telefono = telefono;
        this.region = region;
        this.comuna = comuna;
        this.direccion = direccion;
        this.role = role;
    }
    
    public void actualizarPassword(String nuevoHash) {
        if (nuevoHash != null && !nuevoHash.isBlank()) {
            this.passwordHash = nuevoHash;
        }
    }
    
    public void desactivar() {
        this.activo = false;
    }
    
    public void activar() {
        this.activo = true;
    }
}