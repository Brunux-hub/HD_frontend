package api_healthy_pet.Mappers;

import api_healthy_pet.DTOs.response.VacunacionResponse;
import api_healthy_pet.Entities.Vacunacion;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface VacunacionMapper {

    @Mapping(target = "idMascota", source = "mascota.idMascota")
    @Mapping(target = "mascotaNombre", source = "mascota.nombre")
    @Mapping(target = "idVacuna", source = "vacuna.idVacuna")
    @Mapping(target = "vacunaNombre", source = "vacuna.nombre")
    @Mapping(target = "idUsuarioVeterinario", source = "veterinario.idUsuario")
    @Mapping(
            target = "veterinarioNombre",
            expression = "java(vacunacion.getVeterinario().getNombres() + \" \" + vacunacion.getVeterinario().getApellidos())"
    )
    @Mapping(target = "idRegistroMedico", source = "registroMedico.idRegistroMedico")
    VacunacionResponse toResponse(Vacunacion vacunacion);
}
