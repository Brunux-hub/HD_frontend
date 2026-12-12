package api_healthy_pet.Mappers;

import api_healthy_pet.DTOs.response.VacunaResponse;
import api_healthy_pet.Entities.Vacuna;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface VacunaMapper {

    VacunaResponse toResponse(Vacuna vacuna);
}
