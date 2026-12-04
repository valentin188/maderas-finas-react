package cl.maderasfinas.backend.servicio;

import cl.maderasfinas.backend.dto.ApiDtos.UserRequest;
import cl.maderasfinas.backend.modelo.*;
import cl.maderasfinas.backend.repositorio.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
public class UserService {

    private final UserRepository repo;
    private final PasswordEncoder encoder;

    public UserService(
        UserRepository repo,
        PasswordEncoder encoder
    ) {
        this.repo = repo;
        this.encoder = encoder;
    }
    
    public List<UserAccount> all() {
        return repo.findAll();
    }
    
    public UserAccount byId(Long id) {
        return repo.findById(id)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado"
                )
            );
    }
    
    @Transactional
    public UserAccount create(UserRequest r) {

        validarDatos(r);
        validarPassword(r.password());

        String email = normalizarCorreo(r.email());

        if (repo.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El correo ya está registrado"
            );
        }

        UserAccount usuario = new UserAccount(
            limpiar(r.run()).toUpperCase(Locale.ROOT),
            limpiar(r.nombre()),
            limpiar(r.apellidos()),
            email,
            encoder.encode(r.password()),
            role(r.tipo()),
            limpiar(r.telefono()),
            limpiar(r.region()),
            limpiar(r.comuna()),
            limpiar(r.direccion())
        );

        return repo.save(usuario);
    }

    @Transactional
    public UserAccount update(
        Long id,
        UserRequest r
    ) {

        UserAccount usuario = byId(id);

        validarDatos(r);

        String email = normalizarCorreo(r.email());
        Role nuevoRol = role(r.tipo());

        repo.findByEmailIgnoreCase(email)
            .ifPresent(existente -> {
                if (!existente.getId().equals(id)) {
                    throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El correo pertenece a otro usuario"
                    );
                }
            });

        if (esUsuarioActual(usuario)
            && (!usuario.getEmail().equalsIgnoreCase(email)
            || usuario.getRole() != nuevoRol)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No puedes modificar tu propio correo o rol administrativo"
            );
        }

        if (usuario.getRole() == Role.ADMIN
            && nuevoRol != Role.ADMIN) {

            protegerUltimoAdministrador(usuario);
        }

        usuario.update(
            limpiar(r.run()).toUpperCase(Locale.ROOT),
            limpiar(r.nombre()),
            limpiar(r.apellidos()),
            email,
            limpiar(r.telefono()),
            limpiar(r.region()),
            limpiar(r.comuna()),
            limpiar(r.direccion()),
            nuevoRol
        );

        if (r.password() != null
            && !r.password().isEmpty()) {

            validarPassword(r.password());

            usuario.actualizarPassword(
                encoder.encode(r.password())
            );
        }

        return repo.save(usuario);
    }

    @Transactional
    public void delete(Long id) {

        UserAccount usuario = byId(id);

        if (esUsuarioActual(usuario)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No puedes eliminar tu propia cuenta"
            );
        }

        protegerUltimoAdministrador(usuario);

        repo.delete(usuario);
    }

    private void validarDatos(UserRequest r) {

        if (r == null) {
            error("Los datos del usuario son obligatorios");
        }

        if (!runValido(r.run())) {
            error("El RUN ingresado no es válido");
        }

        validarTexto(r.nombre(), 50, "Nombre");
        validarTexto(r.apellidos(), 100, "Apellidos");
        validarTexto(r.region(), 60, "Región");
        validarTexto(r.comuna(), 60, "Comuna");
        validarTexto(r.direccion(), 300, "Dirección");

        String email = normalizarCorreo(r.email());

        if (email.length() > 100
            || !email.matches(
                "^[^\\s@]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$"
            )) {

            error("El correo electrónico no es válido");
        }

        String telefono = limpiar(r.telefono());

        if (!telefono.isEmpty()) {

            String numero = telefono.replaceAll("[\\s-]", "");

            if (telefono.length() > 20
                || !numero.matches("^(?:\\+?56)?9\\d{8}$")) {

                error("El teléfono celular no es válido");
            }
        }

        role(r.tipo());
    }

    private void validarPassword(String password) {

        if (password == null
            || password.isBlank()
            || password.length() < 8) {

            error(
                "La contraseña debe tener al menos 8 caracteres"
            );
        }

        if (password.getBytes(
            StandardCharsets.UTF_8
        ).length > 72) {

            error("La contraseña es demasiado larga");
        }
    }

    private boolean runValido(String run) {

        String valor = limpiar(run)
            .toUpperCase(Locale.ROOT);

        if (!valor.matches("^\\d{6,8}[\\dK]$")) {
            return false;
        }

        String cuerpo = valor.substring(
            0, valor.length() - 1
        );

        if (Long.parseLong(cuerpo) == 0) {
            return false;
        }

        char digito = valor.charAt(valor.length() - 1);

        int suma = 0;
        int multiplicador = 2;

        for (int i = cuerpo.length() - 1; i >= 0; i--) {

            suma += Character.getNumericValue(
                cuerpo.charAt(i)
            ) * multiplicador;

            multiplicador =
                multiplicador == 7
                    ? 2
                    : multiplicador + 1;
        }

        int resultado = 11 - (suma % 11);

        char esperado = resultado == 11
            ? '0'
            : resultado == 10
                ? 'K'
                : Character.forDigit(resultado, 10);

        return digito == esperado;
    }

    private void validarTexto(
        String valor,
        int maximo,
        String campo
    ) {

        String texto = limpiar(valor);

        if (texto.isEmpty() || texto.length() > maximo) {
            error(
                campo + " es obligatorio y permite hasta "
                + maximo + " caracteres"
            );
        }
    }

    private Role role(String tipo) {

        return switch (
            limpiar(tipo).toLowerCase(Locale.ROOT)
        ) {
            case "admin", "administrador" -> Role.ADMIN;
            case "vendedor" -> Role.VENDEDOR;
            case "cliente" -> Role.CLIENTE;

            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Rol de usuario inválido"
            );
        };
    }

    private boolean esUsuarioActual(UserAccount usuario) {

        var auth = SecurityContextHolder
            .getContext()
            .getAuthentication();

        return auth != null
            && auth.isAuthenticated()
            && usuario.getEmail()
                .equalsIgnoreCase(auth.getName());
    }

    private void protegerUltimoAdministrador(
        UserAccount usuario
    ) {

        if (usuario.getRole() != Role.ADMIN
            || !usuario.isActivo()) {
            return;
        }

        boolean existeOtro = repo.findAll()
            .stream()
            .anyMatch(u ->
                u.getRole() == Role.ADMIN
                && u.isActivo()
                && !u.getId().equals(usuario.getId())
            );

        if (!existeOtro) {
            error(
                "El sistema debe conservar al menos un administrador activo"
            );
        }
    }
    
    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private String normalizarCorreo(String email) {
        return limpiar(email).toLowerCase(Locale.ROOT);
    }

    private void error(String mensaje) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            mensaje
        );
    }
}