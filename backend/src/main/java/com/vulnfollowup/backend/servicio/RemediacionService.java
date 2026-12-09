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
 * Servicio de negocio para la gestión de planes de remediación y doble verificación.
 * Orquesta transacciones JDBC explícitas ({@code setAutoCommit(false)} / {@code commit} / {@code rollback}) para
 * mantener sincronizados los registros de {@code remediaciones} y el estado de {@code hallazgos},
 * asegurando la identidad real del técnico y del verificador mediante {@link SecurityContextHelper}.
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

    /**
     * Lista todas las remediaciones registradas enriquecidas con el estado del hallazgo y nombres de técnicos.
     *
     * @return lista completa de {@link RemediacionResponseDto}.
     */
    public List<RemediacionResponseDto> findAll() {
        return remediacionDao.findAll().stream()
                .map(this::enriquecerDto)
                .toList();
    }

    /**
     * Busca un plan de remediación por su identificador primario.
     *
     * @param id clave primaria de la remediación.
     * @return {@link Optional} con el {@link RemediacionResponseDto} enriquecido, o vacío si no existe.
     */
    public Optional<RemediacionResponseDto> findById(Long id) {
        return remediacionDao.findById(id)
                .map(this::enriquecerDto);
    }

    /**
     * Recupera los planes de remediación de un hallazgo validando antes que el hallazgo exista.
     *
     * @param hallazgoId identificador del hallazgo consultado.
     * @return lista de {@link RemediacionResponseDto} vinculados al hallazgo.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code hallazgoId} es nulo o {@code 404 Not Found} si el hallazgo no existe.
     */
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
     * Registra un plan de remediación y, si el hallazgo estaba en {@code ABIERTO} o {@code EN_REVISION},
     * lo transiciona atómicamente a {@code EN_REMEDIACION} en la misma transacción JDBC.
     * Si existe sesión HTTP autenticada, {@link SecurityContextHelper} impone el usuario autenticado
     * como técnico ejecutor de la remediación.
     *
     * @param requestDto datos del plan de acción, fecha límite e identificador del hallazgo.
     * @return remediación persistida junto con el estado actualizado del hallazgo.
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
     * Completa la doble verificación de una remediación por parte de un segundo analista o administrador
     * y transiciona atómicamente el hallazgo asociado a estado {@code RESUELTO}.
     * En peticiones HTTP autenticadas, {@link SecurityContextHelper} resuelve el verificador real
     * desde la sesión para garantizar la segregación de funciones frente al técnico que aplicó el parche.
     *
     * @param remediacionId identificador de la remediación a verificar.
     * @param verificadoPor identificador de respaldo empleado únicamente fuera de contexto HTTP autenticado.
     * @return remediación verificada con fecha, verificador y estado final {@code RESUELTO}.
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
