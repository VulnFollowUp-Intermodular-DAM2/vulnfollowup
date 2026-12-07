package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.config.SecurityContextHelper;
import com.vulnfollowup.backend.dao.HallazgoDao;
import com.vulnfollowup.backend.dao.RemediacionDao;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dto.RemediacionRequestDto;
import com.vulnfollowup.backend.dto.RemediacionResponseDto;
import com.vulnfollowup.backend.modelo.Hallazgo;
import com.vulnfollowup.backend.modelo.Remediacion;
import com.vulnfollowup.backend.modelo.Usuario;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio de negocio para la gestion de planes de remediacion y doble verificacion.
 * Orquesta transacciones JDBC explicitas (setAutoCommit(false) / commit / rollback) para
 * mantener sincronizados los registros de 'remediaciones' y el estado de 'hallazgos'.
 */
@Service
public class RemediacionService {

    //Roles con privilegios para realizar la doble verificacion de una remediacion (V004 y ADR-002)
    private static final Set<String> ROLES_VERIFICADORES = Set.of("ADMIN", "ANALYST");

    //Estados terminales o cerrados en los que no procede iniciar una nueva remediacion
    private static final Set<String> ESTADOS_CERRADOS = Set.of("RESUELTO", "FALSO_POSITIVO", "RIESGO_ACEPTADO");

    private final DataSource dataSource;
    private final RemediacionDao remediacionDao;
    private final HallazgoDao hallazgoDao;
    private final UsuarioDao usuarioDao;
    private final HallazgoService hallazgoService;

    public RemediacionService(DataSource dataSource,
                              RemediacionDao remediacionDao,
                              HallazgoDao hallazgoDao,
                              UsuarioDao usuarioDao,
                              HallazgoService hallazgoService) {
        this.dataSource = dataSource;
        this.remediacionDao = remediacionDao;
        this.hallazgoDao = hallazgoDao;
        this.usuarioDao = usuarioDao;
        this.hallazgoService = hallazgoService;
    }

    //Lista todas las remediaciones registradas enriquecidas con estado de hallazgo y nombres de usuario
    public List<RemediacionResponseDto> findAll() {
        return remediacionDao.findAll().stream()
                .map(this::enriquecerDto)
                .toList();
    }

    //Busca una remediacion por su identificador primario
    public Optional<RemediacionResponseDto> findById(Long id) {
        return remediacionDao.findById(id)
                .map(this::enriquecerDto);
    }

    //Recupera las remediaciones asociadas a un hallazgo verificando su existencia previa
    public List<RemediacionResponseDto> findByHallazgoId(Long hallazgoId) {
        if (hallazgoId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del hallazgo no puede ser nulo.");
        }
        hallazgoDao.findById(hallazgoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El hallazgo con ID " + hallazgoId + " no existe."));

        return remediacionDao.findByHallazgoId(hallazgoId).stream()
                .map(this::enriquecerDto)
                .toList();
    }

    /**
     * Registra un plan de remediacion y, si el hallazgo estaba en ABIERTO o EN_REVISION,
     * lo transiciona atomicamente a EN_REMEDIACION en la misma transaccion JDBC.
     */
    public RemediacionResponseDto crearRemediacion(RemediacionRequestDto requestDto) {
        if (requestDto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos de la remediacion son obligatorios.");
        }
        if (requestDto.hallazgoId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo 'hallazgoId' es obligatorio.");
        }
        if (requestDto.planAccion() == null || requestDto.planAccion().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El plan de accion es obligatorio.");
        }

        Long remediadoPor = SecurityContextHelper.resolveAuthenticatedUserId(usuarioDao, requestDto.remediadoPor());

        //Validar existencia del tecnico responsable si viene informado
        if (remediadoPor != null) {
            usuarioDao.findById(remediadoPor).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "El usuario tecnico con ID " + remediadoPor + " no existe."));
        }

        Remediacion remediacionGuardada;
        String estadoFinalHallazgo;

        try (Connection conn = dataSource.getConnection()) {
            boolean autoCommitPrevio = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Hallazgo hallazgo = hallazgoDao.findById(conn, requestDto.hallazgoId()).orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "El hallazgo con ID " + requestDto.hallazgoId() + " no existe."));

                if (ESTADOS_CERRADOS.contains(hallazgo.getEstado())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "No se puede crear un plan de remediacion para un hallazgo en estado '" + hallazgo.getEstado() + "'.");
                }

                Remediacion nueva = new Remediacion(
                        requestDto.hallazgoId(),
                        requestDto.planAccion().trim(),
                        requestDto.fechaLimite(),
                        remediadoPor
                );
                nueva.setAplicadaEn(requestDto.aplicadaEn());

                remediacionGuardada = remediacionDao.save(conn, nueva);

                //Transicionar a EN_REMEDIACION si el hallazgo aun estaba ABIERTO o EN_REVISION
                if ("ABIERTO".equals(hallazgo.getEstado()) || "EN_REVISION".equals(hallazgo.getEstado())) {
                    estadoFinalHallazgo = hallazgoService.actualizarEstadoEnTransaccion(
                            conn, hallazgo.getId(), "EN_REMEDIACION");
                } else {
                    estadoFinalHallazgo = hallazgo.getEstado();
                }

                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Error transaccional al registrar la remediacion.", ex);
            } finally {
                conn.setAutoCommit(autoCommitPrevio);
            }
        } catch (SQLException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error JDBC al abrir o confirmar la transaccion de remediacion.", e);
        }

        return RemediacionResponseDto.fromEntityEnriched(
                remediacionGuardada,
                estadoFinalHallazgo,
                obtenerNombreUsuario(remediacionGuardada.getRemediadoPor()),
                null
        );
    }

    /**
     * Completa la doble verificacion de una remediacion por parte de un segundo analista o admin
     * y transiciona atomicamente el hallazgo asociado a estado RESUELTO.
     */
    public RemediacionResponseDto verificarRemediacion(Long remediacionId, Long verificadoPor) {
        if (remediacionId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID de la remediacion es obligatorio.");
        }
        verificadoPor = SecurityContextHelper.resolveAuthenticatedUserId(usuarioDao, verificadoPor);
        if (verificadoPor == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Debe indicarse el identificador del usuario verificador ('verificadoPor').");
        }

        //Validar existencia, estado activo y rol autorizado del usuario verificador
        Long verificadorId = verificadoPor;
        Usuario verificador = usuarioDao.findById(verificadorId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El usuario verificador con ID " + verificadorId + " no existe."));

        if (!verificador.isActivo()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "La cuenta del usuario verificador esta inactiva.");
        }

        String rolNormalizado = verificador.getRol() != null ? verificador.getRol().trim().toUpperCase() : "";
        if (!ROLES_VERIFICADORES.contains(rolNormalizado)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "El usuario verificador debe poseer rol ADMIN o ANALYST (rol actual: '" + rolNormalizado + "').");
        }

        Remediacion remediacionVerificada;
        String estadoFinalHallazgo;

        try (Connection conn = dataSource.getConnection()) {
            boolean autoCommitPrevio = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Remediacion remediacion = remediacionDao.findById(conn, remediacionId).orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "La remediacion con ID " + remediacionId + " no existe."));

                if (remediacion.isVerificado()) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "La remediacion con ID " + remediacionId + " ya fue verificada previamente.");
                }

                //Principio de segregacion de funciones: el verificador no puede ser quien aplico la remediacion
                if (remediacion.getRemediadoPor() != null && remediacion.getRemediadoPor().equals(verificadorId)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "La doble verificacion requiere que un analista o administrador distinto al tecnico ejecutor confirme la solucion.");
                }

                OffsetDateTime ahora = OffsetDateTime.now();
                if (remediacion.getAplicadaEn() == null) {
                    remediacion.setAplicadaEn(ahora);
                }
                remediacion.setVerificado(true);
                remediacion.setVerificadoPor(verificadorId);
                remediacion.setVerificadoEn(ahora);

                remediacionVerificada = remediacionDao.save(conn, remediacion);

                //Transicionar el hallazgo a RESUELTO en la misma transaccion (si falla la regla de estado, hace rollback)
                estadoFinalHallazgo = hallazgoService.actualizarEstadoEnTransaccion(
                        conn, remediacionVerificada.getHallazgoId(), "RESUELTO");

                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Error transaccional al verificar la remediacion.", ex);
            } finally {
                conn.setAutoCommit(autoCommitPrevio);
            }
        } catch (SQLException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error JDBC al confirmar la verificacion de remediacion.", e);
        }

        return RemediacionResponseDto.fromEntityEnriched(
                remediacionVerificada,
                estadoFinalHallazgo,
                obtenerNombreUsuario(remediacionVerificada.getRemediadoPor()),
                verificador.getNombreUsuario()
        );
    }

    //metodo auxiliar para enriquecer una Remediacion con el estado del hallazgo y los nombres de usuario
    private RemediacionResponseDto enriquecerDto(Remediacion r) {
        String hallazgoEstado = hallazgoDao.findById(r.getHallazgoId())
                .map(Hallazgo::getEstado)
                .orElse(null);

        return RemediacionResponseDto.fromEntityEnriched(
                r,
                hallazgoEstado,
                obtenerNombreUsuario(r.getRemediadoPor()),
                obtenerNombreUsuario(r.getVerificadoPor())
        );
    }

    private String obtenerNombreUsuario(Long usuarioId) {
        if (usuarioId == null) {
            return null;
        }
        return usuarioDao.findById(usuarioId)
                .map(Usuario::getNombreUsuario)
                .orElse("Usuario #" + usuarioId);
    }
}
