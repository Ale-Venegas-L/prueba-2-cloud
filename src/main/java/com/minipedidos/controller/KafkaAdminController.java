package com.minipedidos.controller;

import com.minipedidos.service.KafkaAdminService;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

@RestController
@RequestMapping("/api/admin/kafka")
public class KafkaAdminController {
    private final KafkaAdminService servicio;

    public KafkaAdminController(KafkaAdminService servicio) {
        this.servicio = servicio;
    }

    // 1. Listar topicos.
    @GetMapping("/topicos")
    public ResponseEntity<?> listarTopicos() {
        try {
            List<String> topicos = servicio.listarTopicos();
            return ResponseEntity.ok(topicos);
        } catch (Exception e) {
            return errorServicio();
        }
    }

    // 2. Consultar particiones y replicas.
    @GetMapping("/topicos/{nombre}")
    public ResponseEntity<?> consultarTopico(@PathVariable String nombre) {
        try {
            return ResponseEntity.ok(servicio.consultarTopico(nombre));
        } catch (Exception e) {
            return manejarError(e);
        }
    }

    // 3. Consultar configuracion.
    @GetMapping("/topicos/{nombre}/configuracion")
    public ResponseEntity<?> consultarConfiguracion(@PathVariable String nombre) {
        try {
            Map<String, String> configuracion = servicio.consultarConfiguracion(nombre);
            return ResponseEntity.ok(configuracion);
        } catch (Exception e) {
            return manejarError(e);
        }
    }

    // 4. Crear topico. Spring Security valida ROLE_ADMIN y CSRF.
    public record CrearTopicoSolicitud(String nombre, Integer particiones, Integer replicas) {
    }

    @PostMapping("/topicos")
    public ResponseEntity<?> crearTopico(@RequestBody CrearTopicoSolicitud solicitud) {
        if (solicitud == null || solicitud.nombre() == null
                || solicitud.particiones() == null || solicitud.replicas() == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Debe indicar nombre, particiones y replicas."));
        }
        if (solicitud.particiones() < 1 || solicitud.particiones() > 20) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Las particiones deben estar entre 1 y 20."));
        }
        if (solicitud.replicas() < 1 || solicitud.replicas() > 3) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "La replicacion debe estar entre 1 y 3."));
        }
        try {
            Map<String, Object> resultado = servicio.crearTopico(
                    solicitud.nombre(), solicitud.particiones(),
                    solicitud.replicas().shortValue());
            return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return manejarError(e);
        }
    }

    // 5. Modificar retencion. Spring Security valida ROLE_ADMIN y CSRF.
    public record ModificarRetencionSolicitud(Integer dias) {
    }

    @PutMapping("/topicos/{nombre}/retencion")
    public ResponseEntity<?> modificarRetencion(
            @PathVariable String nombre,
            @RequestBody ModificarRetencionSolicitud solicitud) {
        if (solicitud == null || solicitud.dias() == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Debe indicar los dias de retencion."));
        }
        if (solicitud.dias() < 1 || solicitud.dias() > 30) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "La retencion debe estar entre 1 y 30 dias."));
        }
        try {
            Map<String, Object> resultado = servicio.modificarRetencion(nombre, solicitud.dias());
            return ResponseEntity.ok(resultado);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return manejarError(e);
        }
    }

    // 6. Respuestas de Kafka.
    private ResponseEntity<?> manejarError(Exception e) {
        Throwable causa = e;
        while (causa instanceof ExecutionException && causa.getCause() != null) {
            causa = causa.getCause();
        }
        if (causa instanceof UnknownTopicOrPartitionException) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "El topico no existe."));
        }
        if (causa instanceof TopicExistsException) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "El topico ya existe."));
        }
        return errorServicio();
    }

    private ResponseEntity<?> errorServicio() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", "No fue posible completar la operacion en Kafka."));
    }
}