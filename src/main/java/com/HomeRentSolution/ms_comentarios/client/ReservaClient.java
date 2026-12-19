package com.HomeRentSolution.ms_comentarios.client;

import com.HomeRentSolution.ms_comentarios.dto.ReservaDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@FeignClient(
        name = "ms-reservas",
        url = "${ms.reservas.url}"
)
public interface ReservaClient {

    // Todas las reservas (sin sesión de inquilino, MS-Reservas las devuelve todas)
    @GetMapping("/api/v1/reservas")
    List<ReservaDTO> listarReservas();
}
