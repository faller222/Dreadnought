package uy.com.faller.adapters.in.web;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uy.com.faller.adapters.in.web.dto.NotificationRequest;
import uy.com.faller.adapters.logging.PiiMasker;

/**
 * Adaptador de entrada (Primary Adapter) REST para la gestión de notificaciones.
 * Expone endpoints HTTP y desacopla el transporte REST de los casos de uso internos del dominio.
 */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);
    /**
     * Endpoint POST para registrar una nueva solicitud de notificación.
     * Retorna HTTP 202 Accepted indicando que la solicitud ha sido aceptada para procesamiento asíncrono,
     * alineado con la naturaleza distribuida y reactiva del servicio.
     *
     * @param request Solicitud de notificación validada
     * @return ResponseEntity con estado HTTP 202 Accepted
     */
    @PostMapping
    public ResponseEntity<Void> sendNotification(@Valid @RequestBody NotificationRequest request) {
        log.info("Recibida solicitud válida de notificación para el canal: {} hacia el destinatario: {}",
                request.channel(), PiiMasker.mask(request.recipient()));

        // En esta etapa de la prueba técnica, el controlador no invoca ningún caso de uso del dominio (puerto).
        // Se limita a validar el transporte y retornar el estado HTTP acordado.
        return ResponseEntity.accepted().build();
    }
}
