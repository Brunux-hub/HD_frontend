package api_healthy_pet.Mappers;

import api_healthy_pet.DTOs.response.UsuarioResponse;
import api_healthy_pet.Entities.Usuario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UsuarioMapper {

    @Mapping(target = "nombres", ignore = true)
    @Mapping(target = "apellidos", ignore = true)
    @Mapping(target = "telefono", ignore = true)
    UsuarioResponse toResponse(Usuario usuario);
}
