package com.HomeRentSolution.ms_comentarios.service;

import com.HomeRentSolution.ms_comentarios.client.InquilinoClient;
import com.HomeRentSolution.ms_comentarios.client.PropiedadClient;
import com.HomeRentSolution.ms_comentarios.client.ReservaClient;
import com.HomeRentSolution.ms_comentarios.dto.ComentarioPublicoDTO;
import com.HomeRentSolution.ms_comentarios.dto.ComentariosRequestDTO;
import com.HomeRentSolution.ms_comentarios.dto.ComentariosResponseDTO;
import com.HomeRentSolution.ms_comentarios.model.Comentarios;
import com.HomeRentSolution.ms_comentarios.repository.ComentariosRepository;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ComentariosService {

    private final ComentariosRepository comentariosRepository;
    private final InquilinoClient inquilinoClient;
    private final PropiedadClient propiedadClient;
    private final ReservaClient reservaClient;

    // Estados de reserva que cuentan como "arrendó la propiedad"
    private static final Set<String> ESTADOS_ARRENDADA = Set.of("CONFIRMADA", "FINALIZADA");

    @Autowired
    public ComentariosService(ComentariosRepository comentariosRepository, InquilinoClient inquilinoClient,
                              PropiedadClient propiedadClient, ReservaClient reservaClient) {
        this.comentariosRepository = comentariosRepository;
        this.inquilinoClient = inquilinoClient;
        this.propiedadClient = propiedadClient;
        this.reservaClient = reservaClient;
    }

    private ComentariosResponseDTO mapToDTO(Comentarios comentario){
        return new ComentariosResponseDTO(
                comentario.getIdComentario(),
                comentario.getPuntuacion(),
                comentario.getComentario(),
                comentario.getIdPropiedad(),
                comentario.getIdInquilino()
        );
    }

    private Comentarios mapToEntity(ComentariosRequestDTO dto){
        return new Comentarios(
                null,
                dto.getPuntuacion(),
                dto.getComentario(),
                dto.getIdPropiedad(),
                dto.getIdInquilino()
        );
    }

    // VALIDACIÓN CON FEIGN
    private void validarInquilino(Long idInquilino){
        try {
            boolean habilitado = inquilinoClient.validarInquilino(idInquilino);
            log.info(
                    ">>> Inquilino {} validado correctamente (FeignClient)",
                    idInquilino
            );
            if (!habilitado){
                throw new RuntimeException("El inquilino con ID: " + idInquilino + " esta bloqueado");
            }
        } catch (FeignException.NotFound e) {
            throw new RuntimeException("El inquilino con ID: " + idInquilino + " no existe en ms-inquilinos");
        } catch (FeignException e) {
            throw new RuntimeException("No se puede conectar con ms-inquilinos: " + e.getMessage());
        }
    }

    private void validarPropiedad(Long idPropiedad){
        try {
            propiedadClient.validarPropiedad(idPropiedad);
            log.info(
                    ">>> Propiedad {} validada correctamente (FeignClient)",
                    idPropiedad
            );
        } catch (FeignException.NotFound e) {
            throw new RuntimeException("La propiedad con ID: " + idPropiedad + " no existe en ms-propiedades");
        } catch (FeignException e) {
            throw new RuntimeException("No se puede conectar con ms-propiedades: " + e.getMessage());
        }
    }

    // ¿El inquilino tiene una reserva confirmada o finalizada de esta propiedad?
    private boolean haArrendado(Long idInquilino, Long idPropiedad) {
        try {
            return reservaClient.listarReservas().stream().anyMatch(reserva ->
                    idInquilino.equals(reserva.getIdInquilino())
                            && idPropiedad.equals(reserva.getIdPropiedad())
                            && ESTADOS_ARRENDADA.contains(reserva.getEstadoReserva()));
        } catch (FeignException e) {
            throw new RuntimeException("No se puede conectar con ms-reservas: " + e.getMessage());
        }
    }

    //***CRUD***
    //GET /comentarios
    public List<ComentariosResponseDTO> mostrarComentarios(){
        return comentariosRepository
                .findAll()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    //GET /comentarios/id
    public ComentariosResponseDTO mostrarPorId(Long idComentario){
        Comentarios comentario = comentariosRepository
                .findById(idComentario)
                .orElseThrow(() -> new RuntimeException("El comentario con ID: " + idComentario + " no existe"));
        return mapToDTO(comentario);
    }

    //POST /comentarios
    public ComentariosResponseDTO save(ComentariosRequestDTO dto){
        if (dto.getIdInquilino() == null) {
            throw new RuntimeException("El id del inquilino es obligatorio");
        }
        validarInquilino(dto.getIdInquilino());
        validarPropiedad(dto.getIdPropiedad());
        if (!haArrendado(dto.getIdInquilino(), dto.getIdPropiedad())) {
            throw new RuntimeException("Solo puedes comentar propiedades que hayas arrendado");
        }
        if (comentariosRepository.existsByIdPropiedadAndIdInquilino(dto.getIdPropiedad(), dto.getIdInquilino())) {
            throw new RuntimeException("Ya publicaste un comentario para esta propiedad");
        }
        return mapToDTO(comentariosRepository.save(mapToEntity(dto)));
    }

    //PUT /comentarios/id
    public ComentariosResponseDTO editar(Long idComentario, ComentariosRequestDTO dto){
        Comentarios comentarioExistente = comentariosRepository
                .findById(idComentario)
                .orElseThrow(() -> new RuntimeException("El comentario con ID: " + idComentario + " no existe"));
        validarInquilino(dto.getIdInquilino());
        validarPropiedad(dto.getIdPropiedad());
        comentarioExistente.setPuntuacion(dto.getPuntuacion());
        comentarioExistente.setComentario(dto.getComentario());
        comentarioExistente.setIdPropiedad(dto.getIdPropiedad());
        comentarioExistente.setIdInquilino(dto.getIdInquilino());

        return mapToDTO(comentariosRepository.save(comentarioExistente));
    }

    //DELETE /comentarios/id
    public void borrar(Long idComentario){
        if (!comentariosRepository.existsById(idComentario)){
            throw new RuntimeException("El comentario con ID: " + idComentario + " no existe");
        }
        comentariosRepository.deleteById(idComentario);
    }

    // id del inquilino a partir del correo de la sesión
    public Long idInquilinoPorCorreo(String correo) {
        try {
            return inquilinoClient.obtenerPorEmail(correo).getIdInquilino();
        } catch (FeignException e) {
            throw new RuntimeException("No se encontró el perfil de inquilino de " + correo);
        }
    }

    // GET /comentarios/propiedad/{id}: reseñas públicas, de la más nueva a la más antigua
    public List<ComentarioPublicoDTO> comentariosDePropiedad(Long idPropiedad) {
        Map<Long, String> autores = new HashMap<>(); // cada inquilino se consulta una sola vez
        return comentariosRepository.findByIdPropiedad(idPropiedad).stream()
                .sorted(Comparator.comparing(Comentarios::getIdComentario).reversed())
                .map(c -> new ComentarioPublicoDTO(
                        c.getIdComentario(),
                        c.getPuntuacion(),
                        c.getComentario(),
                        autores.computeIfAbsent(c.getIdInquilino(), this::nombreAbreviado)))
                .collect(Collectors.toList());
    }

    // "Camila Rojas Pérez" → "Camila R."; si MS-Inquilinos no responde, "Inquilino"
    private String nombreAbreviado(Long idInquilino) {
        try {
            String[] partes = inquilinoClient.obtenerInquilino(idInquilino).getNombre().trim().split("\\s+");
            return partes.length == 1 ? partes[0] : partes[0] + " " + partes[1].charAt(0) + ".";
        } catch (Exception e) {
            return "Inquilino";
        }
    }
}