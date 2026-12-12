package api_healthy_pet.Mappers;

import api_healthy_pet.DTOs.response.CitaResponse;
import api_healthy_pet.Entities.Cita;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CitaMapper {

    @Mapping(target = "idUsuarioRecepcionista", source = "recepcionista.idUsuario")
    @Mapping(target = "idServicio", source = "servicio.idServicio")
    @Mapping(target = "servicioNombre", source = "servicio.nombre")
    @Mapping(target = "servicioPrecio", source = "servicio.precio")
    @Mapping(target = "idMascota", source = "mascota.idMascota")
    @Mapping(target = "mascotaNombre", source = "mascota.nombre")
    @Mapping(
            target = "clienteNombre",
            expression = "java(cita.getMascota().getCliente().getNombres() + \" \" + cita.getMascota().getCliente().getApellidos())"
    )
    @Mapping(target = "idUsuarioVeterinario", source = "veterinario.idUsuario")
    @Mapping(
            target = "veterinarioNombre",
            expression = "java(cita.getVeterinario().getNombres() + \" \" + cita.getVeterinario().getApellidos())"
    )
    CitaResponse toResponse(Cita cita);
}
