package api_healthy_pet.Entities;

import api_healthy_pet.Configuration.DatabaseConstants;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(schema = DatabaseConstants.SCHEMA, name = "vacunas")
@Getter
@Setter
@NoArgsConstructor
public class Vacuna {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_vacuna")
    private Long idVacuna;

    @Column(name = "nombre", nullable = false, unique = true, length = 150)
    private String nombre;

    @Column(name = "descripcion", length = 2000)
    private String descripcion;

    @Column(name = "fabricante", length = 100)
    private String fabricante;

    @Column(name = "dosis_requeridas", nullable = false)
    private Integer dosisRequeridas = 1;

    @Column(name = "dias_refuerzo")
    private Integer diasRefuerzo;

    @Column(name = "activo", nullable = false)
    private Boolean activo = Boolean.TRUE;
}
