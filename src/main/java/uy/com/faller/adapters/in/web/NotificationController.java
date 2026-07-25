package uy.com.faller.adapters.in.web;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uy.com.faller.adapters.in.web.dto.NotificationRequest;
import uy.com.faller.adapters.in.web.dto.NotificationResponse;
import uy.com.faller.adapters.logging.PiiMasker;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.ports.in.CreateNotificationUseCase;
import uy.com.faller.ports.in.GetNotificationUseCase;

import java.util.UUID;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Adaptador de entrada (Primary Adapter) REST para la gestión de notificaciones.
 * Expone endpoints HTTP y desacopla el transporte REST de los casos de uso internos del dominio.
 */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);

    private final CreateNotificationUseCase createNotificationUseCase;
    private final GetNotificationUseCase getNotificationUseCase;

    public NotificationController(
            CreateNotificationUseCase createNotificationUseCase,
            GetNotificationUseCase getNotificationUseCase
    ) {
        this.createNotificationUseCase = createNotificationUseCase;
        this.getNotificationUseCase = getNotificationUseCase;
    }

    /**
     * Endpoint POST para registrar una nueva solicitud de notificación.
     * Retorna HTTP 202 Accepted con el identificador y estado inicial, indicando aceptación
     * para procesamiento asíncrono.
     *
     * @param request Solicitud de notificación validada
     * @return ResponseEntity con estado HTTP 202 Accepted y el recurso creado
     */
    @PostMapping
    public ResponseEntity<NotificationResponse> sendNotification(@Valid @RequestBody NotificationRequest request) {
        log.info("Recibida solicitud válida de notificación",
                kv("channel", request.channel()),
                kv("recipient", PiiMasker.mask(request.recipient())));

        Notification saved = createNotificationUseCase.createNotification(request.toDomain());
        return ResponseEntity.accepted().body(NotificationResponse.from(saved));
    }

    /**
     * Consulta el estado de una notificación previamente aceptada.
     *
     * @param id identificador de la notificación
     * @return 200 con el recurso, o 404 si no existe
     */
    @GetMapping("/{id}")
    public ResponseEntity<NotificationResponse> getNotification(@PathVariable UUID id) {
        return getNotificationUseCase.getById(id)
                .map(NotificationResponse::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
