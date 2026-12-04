package cl.maderasfinas.backend.controlador;

import cl.maderasfinas.backend.dto.ApiDtos.UserRequest;
import cl.maderasfinas.backend.dto.ApiDtos.UserView;
import cl.maderasfinas.backend.servicio.UserService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserView> all() {

        return service.all()
            .stream()
            .map(UserView::from)
            .toList();
    }
    
    @GetMapping("/{id}")
    public UserView byId(
        @PathVariable("id") Long id
    ) {

        return UserView.from(
            service.byId(id)
        );
    }
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(
        @RequestBody UserRequest request
    ) {

        return UserView.from(
            service.create(request)
        );
    }
    
    @PutMapping("/{id}")
    public UserView update(
        @PathVariable("id") Long id,
        @RequestBody UserRequest request
    ) {

        return UserView.from(
            service.update(id, request)
        );
    }
    
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
        @PathVariable("id") Long id
    ) {

        service.delete(id);
    }
}