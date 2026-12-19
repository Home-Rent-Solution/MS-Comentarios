package com.HomeRentSolution.ms_comentarios.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Lo que MS-Comentarios necesita de cada reserva de MS-Reservas
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReservaDTO {
    private Long idPropiedad;
    private Long idInquilino;
    private String estadoReserva;
}