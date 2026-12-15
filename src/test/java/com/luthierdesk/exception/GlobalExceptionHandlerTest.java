package com.luthierdesk.exception;

import com.luthierdesk.model.dto.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    private HttpServletRequest request;

    private final GlobalExceptionHandler globalExceptionHandler = new GlobalExceptionHandler();

    @Test
    @DisplayName("ResourceNotFoundException devuelve 404 con el mensaje de la excepción")
    void handleResourceNotFoundException_return404() {
        //Arranque: preparamos los datos
        when(request.getRequestURI()).thenReturn("/api/usuarios/5");
        ResourceNotFoundException exception = new ResourceNotFoundException("Usuario con identificador 5 no encontrado.");

        //Ejecucion
        ResponseEntity<ErrorResponseDTO> response = globalExceptionHandler.handleResourceNotFoundException(exception, request);

        //Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(404);
        assertThat(response.getBody().getMessage()).isEqualTo("Usuario con identificador 5 no encontrado.");
        assertThat(response.getBody().getPath()).isEqualTo("/api/usuarios/5");
    }

    @Test
    @DisplayName("ResourceAlreadyExistsException devuelve 409 con el mensaje de la excepción")
    void handleResourceAlreadyExistsException_return409() {
        //Arranque: preparamos los datos
        when(request.getRequestURI()).thenReturn("/api/usuarios");
        ResourceAlreadyExistsException exception = new ResourceAlreadyExistsException("Usuario ya existe.");

        //Ejecucion
        ResponseEntity<ErrorResponseDTO> response = globalExceptionHandler.handleResourceAlreadyExistsException(exception, request);

        //Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(409);
        assertThat(response.getBody().getMessage()).isEqualTo("Usuario ya existe.");
        assertThat(response.getBody().getPath()).isEqualTo("/api/usuarios");
    }

    @Test
    @DisplayName("DataIntegrityViolationException devuelve 409 con un mensaje genérico")
    void handleDataIntegrityViolationException_return409() {
        //Arranque: preparamos los datos
        when(request.getRequestURI()).thenReturn("/api/usuarios");
        DataIntegrityViolationException exception = new DataIntegrityViolationException("error SQL interno.");

        //Ejecucion
        ResponseEntity<ErrorResponseDTO> response = globalExceptionHandler.handleDataIntegrityViolationException(exception, request);

        //Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(409);
        assertThat(response.getBody().getMessage()).isEqualTo("No se puede completar la operación porque entra en conflicto con datos existentes.");
        assertThat(response.getBody().getPath()).isEqualTo("/api/usuarios");
    }

    @Test
    @DisplayName("Exception devuelve 500 con un mensaje genérico")
    void handleException_return500() {
        //Arranque: preparamos los datos
        when(request.getRequestURI()).thenReturn("/api/usuarios");
        RuntimeException exception = new RuntimeException("error interno.");

        //Ejecucion
        ResponseEntity<ErrorResponseDTO> response = globalExceptionHandler.handleException(exception, request);

        //Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(500);
        assertThat(response.getBody().getMessage()).isEqualTo("Se ha producido un error interno del servidor.");
        assertThat(response.getBody().getPath()).isEqualTo("/api/usuarios");
    }
}
