package api_healthy_pet.Configuration;

import api_healthy_pet.Entities.Administrador;
import api_healthy_pet.Entities.Cita;
import api_healthy_pet.Entities.Cliente;
import api_healthy_pet.Entities.ItemReceta;
import api_healthy_pet.Entities.Mascota;
import api_healthy_pet.Entities.Recepcionista;
import api_healthy_pet.Entities.Receta;
import api_healthy_pet.Entities.RegistroMedico;
import api_healthy_pet.Entities.Servicio;
import api_healthy_pet.Entities.Usuario;
import api_healthy_pet.Entities.Vacuna;
import api_healthy_pet.Entities.Vacunacion;
import api_healthy_pet.Entities.Veterinario;
import api_healthy_pet.Enums.EspecialidadVeterinario;
import api_healthy_pet.Enums.EstadoCita;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Repositories.AdministradorRepository;
import api_healthy_pet.Repositories.CitaRepository;
import api_healthy_pet.Repositories.ClienteRepository;
import api_healthy_pet.Repositories.ItemRecetaRepository;
import api_healthy_pet.Repositories.MascotaRepository;
import api_healthy_pet.Repositories.RecepcionistaRepository;
import api_healthy_pet.Repositories.RecetaRepository;
import api_healthy_pet.Repositories.RegistroMedicoRepository;
import api_healthy_pet.Repositories.ServicioRepository;
import api_healthy_pet.Repositories.UsuarioRepository;
import api_healthy_pet.Repositories.VacunaRepository;
import api_healthy_pet.Repositories.VacunacionRepository;
import api_healthy_pet.Repositories.VeterinarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final AdministradorRepository administradorRepository;
    private final RecepcionistaRepository recepcionistaRepository;
    private final VeterinarioRepository veterinarioRepository;
    private final ClienteRepository clienteRepository;
    private final MascotaRepository mascotaRepository;
    private final ServicioRepository servicioRepository;
    private final VacunaRepository vacunaRepository;
    private final CitaRepository citaRepository;
    private final RegistroMedicoRepository registroMedicoRepository;
    private final RecetaRepository recetaRepository;
    private final ItemRecetaRepository itemRecetaRepository;
    private final VacunacionRepository vacunacionRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }

        // 1. Personal interno: ADMIN, RECEPCIONISTA, VETERINARIO (x2) + cuenta inactiva de prueba
        Usuario adminUser = findOrCreateUsuario("admin@healthypets.com", "admin123", RolUsuario.ADMIN, true);
        administradorRepository.findById(adminUser.getIdUsuario()).orElseGet(() -> {
            Administrador admin = new Administrador();
            admin.setUsuario(adminUser);
            admin.setNombres("Carlos");
            admin.setApellidos("Mendoza");
            return administradorRepository.save(admin);
        });

        Usuario recepUser = findOrCreateUsuario("recepcionista@healthypets.com", "recep123", RolUsuario.RECEPCIONISTA, true);
        Recepcionista recepcionista = recepcionistaRepository.findById(recepUser.getIdUsuario()).orElseGet(() -> {
            Recepcionista r = new Recepcionista();
            r.setUsuario(recepUser);
            r.setNombres("Lucia");
            r.setApellidos("Paredes");
            r.setTelefono("999111222");
            return recepcionistaRepository.save(r);
        });

        Usuario inactiveUser = findOrCreateUsuario("inactivo@healthypets.com", "inactivo123", RolUsuario.RECEPCIONISTA, false);
        recepcionistaRepository.findById(inactiveUser.getIdUsuario()).orElseGet(() -> {
            Recepcionista r = new Recepcionista();
            r.setUsuario(inactiveUser);
            r.setNombres("Usuario");
            r.setApellidos("Inactivo");
            r.setTelefono("999000000");
            return recepcionistaRepository.save(r);
        });

        Usuario vetUser1 = findOrCreateUsuario("veterinario@healthypets.com", "vet12345", RolUsuario.VETERINARIO, true);
        Veterinario vet1 = veterinarioRepository.findById(vetUser1.getIdUsuario()).orElseGet(() -> {
            Veterinario v = new Veterinario();
            v.setUsuario(vetUser1);
            v.setNombres("Alejandro");
            v.setApellidos("Martinez");
            v.setTelefono("988111222");
            v.setNumeroLicencia("CMVP-1001");
            v.setEspecialidades(Set.of(EspecialidadVeterinario.GENERAL, EspecialidadVeterinario.CIRUGIA));
            return veterinarioRepository.save(v);
        });

        Usuario vetUser2 = findOrCreateUsuario("veterinario2@healthypets.com", "vet12345", RolUsuario.VETERINARIO, true);
        Veterinario vet2 = veterinarioRepository.findById(vetUser2.getIdUsuario()).orElseGet(() -> {
            Veterinario v = new Veterinario();
            v.setUsuario(vetUser2);
            v.setNombres("Valeria");
            v.setApellidos("Rojas");
            v.setTelefono("988333444");
            v.setNumeroLicencia("CMVP-1002");
            v.setEspecialidades(Set.of(EspecialidadVeterinario.DERMATOLOGIA));
            return veterinarioRepository.save(v);
        });

        // 2. Catalogo de servicios
        List<Servicio> servicios = servicioRepository.findAll();
        if (servicios.isEmpty()) {
            servicios = servicioRepository.saveAll(List.of(
                    buildServicio("Consulta General", "Evaluacion clinica integral", new BigDecimal("60.00")),
                    buildServicio("Vacunacion Preventiva", "Aplicacion de vacuna y control", new BigDecimal("45.00")),
                    buildServicio("Cirugia Menor", "Procedimiento ambulatorio con monitoreo", new BigDecimal("250.00")),
                    buildServicio("Control Dermatologico", "Evaluacion de piel y alergias", new BigDecimal("80.00"))
            ));
        }

        // 3. Catalogo de vacunas
        List<Vacuna> vacunas = vacunaRepository.findAll();
        if (vacunas.isEmpty()) {
            vacunas = vacunaRepository.saveAll(List.of(
                    buildVacuna("Sextuple Canina", "Proteccion multiple canina", "Zoetis", 3, 365),
                    buildVacuna("Antirrabica", "Prevencion de rabia", "MSD Animal Health", 1, 365),
                    buildVacuna("Triple Felina", "Rinotraqueitis, calicivirus y panleucopenia", "Boehringer", 2, 365)
            ));
        }

        // 4. Clientes y Mascotas
        Cliente cliente1 = clienteRepository.findByDni("71234567").orElseGet(() -> {
            Usuario cu = findOrCreateUsuario("carlos.cliente@healthypets.com", "cliente123", RolUsuario.CLIENTE, true);
            Cliente c = new Cliente();
            c.setUsuario(cu);
            c.setNombres("Carlos");
            c.setApellidos("Ramirez");
            c.setDni("71234567");
            c.setTelefono("987654321");
            c.setDireccion("Av. Arequipa 1234, Lima");
            return clienteRepository.save(c);
        });

        Cliente cliente2 = clienteRepository.findByDni("72345678").orElseGet(() -> {
            Usuario cu = findOrCreateUsuario("sofia.cliente@healthypets.com", "cliente123", RolUsuario.CLIENTE, true);
            Cliente c = new Cliente();
            c.setUsuario(cu);
            c.setNombres("Sofia");
            c.setApellidos("Torres");
            c.setDni("72345678");
            c.setTelefono("912345678");
            c.setDireccion("Jr. Miraflores 456, Lima");
            return clienteRepository.save(c);
        });

        List<Mascota> mascotas = mascotaRepository.findAll();
        if (mascotas.isEmpty()) {
            Mascota max = buildMascota("Max", "Perro", "Beagle", "Macho", LocalDate.of(2022, 5, 10), cliente1);
            Mascota luna = buildMascota("Luna", "Gato", "Siames", "Hembra", LocalDate.of(2023, 2, 18), cliente1);
            Mascota rocky = buildMascota("Rocky", "Perro", "Labrador", "Macho", LocalDate.of(2021, 9, 2), cliente2);
            mascotas = mascotaRepository.saveAll(List.of(max, luna, rocky));
        }

        // 5. Citas e historial clinico inicial
        if (citaRepository.count() == 0 && !servicios.isEmpty() && mascotas.size() >= 3) {
            LocalDate today = LocalDate.now();
            Servicio sConsulta = servicios.get(0);
            Servicio sVacuna = servicios.get(1);
            Servicio sDerma = servicios.get(3);

            Mascota max = mascotas.get(0);
            Mascota luna = mascotas.get(1);
            Mascota rocky = mascotas.get(2);

            Cita citaFinalizada = new Cita();
            citaFinalizada.setMotivo("Control general y refuerzo anual");
            citaFinalizada.setNotas("Paciente tranquilo en consulta");
            citaFinalizada.setEstado(EstadoCita.FINALIZADA);
            citaFinalizada.setFechaProgramada(today.minusDays(2).atTime(10, 0));
            citaFinalizada.setDuracionMinutos(30);
            citaFinalizada.setFechaLlegada(today.minusDays(2).atTime(9, 52));
            citaFinalizada.setRecepcionista(recepcionista);
            citaFinalizada.setServicio(sConsulta);
            citaFinalizada.setMascota(max);
            citaFinalizada.setVeterinario(vet1);
            citaFinalizada = citaRepository.save(citaFinalizada);

            RegistroMedico registro = new RegistroMedico();
            registro.setCita(citaFinalizada);
            registro.setFecha(today.minusDays(2).atTime(10, 20));
            registro.setMotivoConsulta("Chequeo preventivo");
            registro.setSintomas("Sin sintomas aparentes");
            registro.setDiagnostico("Estado de salud optimo");
            registro.setTratamiento("Desparasitacion trimestral");
            registro.setPeso(12.5);
            registro.setTemperatura(38.4);
            registro.setFrecuenciaCardiaca(88);
            registro.setFrecuenciaRespiratoria(24);
            registro.setObservaciones("Proximo control en 6 meses");
            registro = registroMedicoRepository.save(registro);

            Receta receta = new Receta();
            receta.setRegistroMedico(registro);
            receta.setNumeroReceta("REC-" + today.getYear() + "-001");
            receta.setFechaEmision(today.minusDays(2).atTime(10, 25));
            receta.setIndicacionesGenerales("Administrar con alimento");
            receta = recetaRepository.save(receta);

            ItemReceta item = new ItemReceta();
            item.setReceta(receta);
            item.setMedicamento("Antiparasitario Oral Canino");
            item.setCantidad("1 tableta");
            item.setDosis("Dosis unica");
            item.setIndicaciones("Repetir cada 90 dias");
            itemRecetaRepository.save(item);

            if (!vacunas.isEmpty()) {
                Vacuna vacuna = vacunas.get(0);
                Vacunacion vacunacion = new Vacunacion();
                vacunacion.setMascota(max);
                vacunacion.setVacuna(vacuna);
                vacunacion.setVeterinario(vet1);
                vacunacion.setRegistroMedico(registro);
                vacunacion.setFechaAplicacion(today.minusDays(2));
                vacunacion.setProximaDosis(today.minusDays(2).plusDays(365));
                vacunacion.setLote("LOT-2026-A1");
                vacunacion.setObservaciones("Sin reacciones adversas");
                vacunacionRepository.save(vacunacion);
            }

            Cita citaEnEspera = new Cita();
            citaEnEspera.setMotivo("Aplicacion de vacuna triple felina");
            citaEnEspera.setEstado(EstadoCita.EN_ESPERA);
            citaEnEspera.setFechaProgramada(today.atTime(9, 0));
            citaEnEspera.setDuracionMinutos(30);
            citaEnEspera.setFechaLlegada(today.atTime(8, 55));
            citaEnEspera.setRecepcionista(recepcionista);
            citaEnEspera.setServicio(sVacuna);
            citaEnEspera.setMascota(luna);
            citaEnEspera.setVeterinario(vet1);
            citaRepository.save(citaEnEspera);

            Cita citaConfirmada = new Cita();
            citaConfirmada.setMotivo("Revision dermatologica por picazon");
            citaConfirmada.setEstado(EstadoCita.CONFIRMADA);
            citaConfirmada.setFechaProgramada(today.atTime(10, 0));
            citaConfirmada.setDuracionMinutos(30);
            citaConfirmada.setRecepcionista(recepcionista);
            citaConfirmada.setServicio(sDerma);
            citaConfirmada.setMascota(rocky);
            citaConfirmada.setVeterinario(vet2);
            citaRepository.save(citaConfirmada);

            Cita citaProgramada = new Cita();
            citaProgramada.setMotivo("Control de peso y chequeo general");
            citaProgramada.setEstado(EstadoCita.PROGRAMADA);
            citaProgramada.setFechaProgramada(today.plusDays(1).atTime(11, 0));
            citaProgramada.setDuracionMinutos(30);
            citaProgramada.setRecepcionista(recepcionista);
            citaProgramada.setServicio(sConsulta);
            citaProgramada.setMascota(max);
            citaProgramada.setVeterinario(vet1);
            citaRepository.save(citaProgramada);
        }
    }

    private Usuario findOrCreateUsuario(String correo, String rawPassword, RolUsuario rol, boolean habilitado) {
        return usuarioRepository.findByCorreoIgnoreCase(correo).orElseGet(() -> {
            Usuario u = new Usuario();
            u.setCorreo(correo.toLowerCase());
            u.setContraseniaHash(passwordEncoder.encode(rawPassword));
            u.setRol(rol);
            u.setHabilitado(habilitado);
            return usuarioRepository.save(u);
        });
    }

    private Servicio buildServicio(String nombre, String descripcion, BigDecimal precio) {
        Servicio s = new Servicio();
        s.setNombre(nombre);
        s.setDescripcion(descripcion);
        s.setPrecio(precio);
        s.setActivo(Boolean.TRUE);
        return s;
    }

    private Vacuna buildVacuna(String nombre, String descripcion, String fabricante, int dosis, int diasRefuerzo) {
        Vacuna v = new Vacuna();
        v.setNombre(nombre);
        v.setDescripcion(descripcion);
        v.setFabricante(fabricante);
        v.setDosisRequeridas(dosis);
        v.setDiasRefuerzo(diasRefuerzo);
        v.setActivo(Boolean.TRUE);
        return v;
    }

    private Mascota buildMascota(
            String nombre,
            String especie,
            String raza,
            String sexo,
            LocalDate nacimiento,
            Cliente cliente
    ) {
        Mascota m = new Mascota();
        m.setNombre(nombre);
        m.setEspecie(especie);
        m.setRaza(raza);
        m.setSexo(sexo);
        m.setFechaNacimiento(nacimiento);
        m.setActivo(Boolean.TRUE);
        m.setCliente(cliente);
        return m;
    }
}
