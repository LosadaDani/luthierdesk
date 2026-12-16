package com.luthierdesk.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExceptionTestController.class)
@AutoConfigureMockMvc(addFilters = false)
class GlobalExceptionHandlerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("ResourceNotFoundException devuelve 404 con el mensaje de la excepción")
    void notFoundReturns404() throws Exception {
        mockMvc.perform(get("/test-exceptions/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Usuario con identificador 5 no encontrado."))
                .andExpect(jsonPath("$.path").value("/test-exceptions/not-found"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("ResourceAlreadyExistsException devuelve 409 con el mensaje de la excepción")
    void alreadyExistsReturns409() throws Exception {
        mockMvc.perform(get("/test-exceptions/already-exists"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Ya existe un usuario con el nombre de usuario indicado."))
                .andExpect(jsonPath("$.path").value("/test-exceptions/already-exists"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("DataIntegrityViolationException devuelve 409 con el mensaje genérico")
    void dataIntegrityReturns409() throws Exception{
        mockMvc.perform(get("/test-exceptions/data-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("No se puede completar la operación porque entra en conflicto con datos existentes."))
                .andExpect(jsonPath("$.path").value("/test-exceptions/data-integrity"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("RuntimeException devuelve 500 con el mensaje genérico")
    void unexpectedReturns500() throws Exception{
        mockMvc.perform(get("/test-exceptions/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("Se ha producido un error interno del servidor."))
                .andExpect(jsonPath("$.path").value("/test-exceptions/unexpected"))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
