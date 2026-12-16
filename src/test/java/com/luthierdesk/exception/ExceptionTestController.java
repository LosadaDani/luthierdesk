package com.luthierdesk.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test-exceptions")
public class ExceptionTestController {

    @GetMapping("/not-found")
    public void throwNotFound() {
        throw new ResourceNotFoundException("Usuario con identificador 5 no encontrado.");
    }

    @GetMapping("/already-exists")
    public void throwAlreadyExists() {
        throw new ResourceAlreadyExistsException("Ya existe un usuario con el nombre de usuario indicado.");
    }

    @GetMapping("/data-integrity")
    public void throwDataIntegrity() {
        throw new DataIntegrityViolationException("Detalle SQL interno");
    }

    @GetMapping("/unexpected")
    public void throwUnexpected() {
        throw new RuntimeException("Detalle interno secreto");
    }
}
