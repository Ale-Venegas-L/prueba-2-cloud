package com.minipedidos;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Component
@RestController
@RequestMapping("/api/admin/kafka")
public class KafkaAdminController {

    @Autowired
    private KafkaAdminService kafkaAdminService;

    @GetMapping("/topicos")
    public String[] listarTopicos() {
        return new String[] { "test" };
    }

    @GetMapping("/topicos/{nombre}")
    public ResponseEntity<Map<String, Object>> consultarTopico(@PathVariable String nombre) {
        Map<String, Object> result = kafkaAdminService.consultarTopico(nombre);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/topicos/{nombre}/configuracion")
    public ResponseEntity<Map<String, String>> consultarConfiguracion(@PathVariable String nombre) {
        Map<String, String> result = kafkaAdminService.consultarConfig(nombre);
        return ResponseEntity.ok(result);
    }
}