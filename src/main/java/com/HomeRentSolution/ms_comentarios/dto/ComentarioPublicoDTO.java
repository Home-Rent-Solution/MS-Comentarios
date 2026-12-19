package com.HomeRentSolution.ms_comentarios.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Reseña tal como la ve cualquier visitante: sin ids ni correo, solo el nombre abreviado del autor
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ComentarioPublicoDTO {
    private Long idComentario;
    private Integer puntuacion;
    private String comentario;
    private String autor;
}
