package com.HomeRentSolution.ms_comentarios.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import com.HomeRentSolution.ms_comentarios.dto.InquilinoDTO;

@FeignClient(
        name = "ms-inquilinos",
        url = "${ms.inquilinos.url}"
)
public interface InquilinoClient {

    // Validar si el inquilino existe y no está bloqueado
    @GetMapping("/api/v1/inquilinos/{id}/validar")
    boolean validarInquilino(@PathVariable Long id);

    // Datos del inquilino: su nombre se muestra en las reseñas
    @GetMapping("/api/v1/inquilinos/{id}")
    InquilinoDTO obtenerInquilino(@PathVariable("id") Long id);

    // Inquilino dueño de la sesión (el Gateway envía su correo)
    @GetMapping("/api/v1/inquilinos/email/{email}")
    InquilinoDTO obtenerPorEmail(@PathVariable("email") String email);
}


