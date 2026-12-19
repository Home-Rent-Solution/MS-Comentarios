package com.HomeRentSolution.ms_comentarios.dto;

import lombok.Data;

// Lo que MS-Comentarios necesita de la respuesta de MS-Inquilinos
@Data
public class InquilinoDTO {
    private Long idInquilino;
    private String nombre;
}
