package com.minipedidos.service;

import jakarta.annotation.PreDestroy;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.TopicPartitionInfo;
import org.apache.kafka.common.config.ConfigResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

@Service
public class KafkaAdminService {
        private static final String RETENCION_INICIAL = "604800000";
        private static final long TIEMPO_ESPERA_SEGUNDOS = 10;

        private final AdminClient admin;
        private final int replicasMaximas;
        private final int minInsyncReplicas;

        public KafkaAdminService(
                        @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
                        @Value("${app.kafka.topic.replicas:3}") int replicasMaximas,
                        @Value("${app.kafka.topic.min-insync-replicas:2}") int minInsyncReplicas) {
                Properties propiedades = new Properties();
                propiedades.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
                propiedades.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, "5000");
                this.admin = AdminClient.create(propiedades);
                this.replicasMaximas = replicasMaximas;
                this.minInsyncReplicas = minInsyncReplicas;
        }

        @PreDestroy
        public void cerrar() {
                admin.close();
        }

        // 1. Listar topicos.
        public List<String> listarTopicos() throws Exception {
                List<String> topicos = new ArrayList<>(
                                admin.listTopics().names().get(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS));
                topicos.sort(String::compareTo);
                return topicos;
        }

        // 2. Consultar particiones, lideres y replicas.
        public Map<String, Object> consultarTopico(String nombre) throws Exception {
                TopicDescription descripcion = admin.describeTopics(List.of(nombre))
                                .allTopicNames().get(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS).get(nombre);
                List<Map<String, Object>> particiones = new ArrayList<>();
                for (TopicPartitionInfo particion : descripcion.partitions()) {
                        Map<String, Object> datos = new HashMap<>();
                        Node lider = particion.leader();
                        datos.put("particion", particion.partition());
                        datos.put("lider", lider != null ? lider.id() : -1);
                        datos.put("replicas", particion.replicas().stream().map(Node::id).toList());
                        datos.put("isr", particion.isr().stream().map(Node::id).toList());
                        particiones.add(datos);
                }
                particiones.sort(Comparator.comparingInt(p -> (Integer) p.get("particion")));
                Map<String, Object> resultado = new HashMap<>();
                resultado.put("nombre", nombre);
                resultado.put("cantidadParticiones", descripcion.partitions().size());
                resultado.put("particiones", particiones);
                return resultado;
        }

        // 3. Consultar configuraciones de topico.
        public Map<String, String> consultarConfiguracion(String nombre) throws Exception {
                ConfigResource recurso = new ConfigResource(ConfigResource.Type.TOPIC, nombre);
                Config configuracion = admin.describeConfigs(List.of(recurso))
                                .all().get(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS).get(recurso);
                Map<String, String> resultado = new TreeMap<>();
                for (ConfigEntry entrada : configuracion.entries()) {
                        String clave = entrada.name();
                        if (clave.equals("retention.ms") || clave.equals("cleanup.policy")
                                        || clave.equals("min.insync.replicas")
                                        || clave.equals("retention.bytes") || clave.equals("segment.ms")) {
                                resultado.put(clave, entrada.value());
                        }
                }
                return resultado;
        }

        // 4. Crear topico con retencion inicial de siete dias.
        public Map<String, Object> crearTopico(
                        String nombre, int cantidadParticiones, short factorReplicacion) throws Exception {
                validarNombre(nombre);
                if (cantidadParticiones < 1 || cantidadParticiones > 20) {
                        throw new IllegalArgumentException("Las particiones deben estar entre 1 y 20.");
                }
                if (factorReplicacion < 1 || factorReplicacion > replicasMaximas) {
                        throw new IllegalArgumentException(
                                        "La replicacion debe estar entre 1 y " + replicasMaximas + ".");
                }
                // Con replicacion 1 no tiene sentido exigir dos copias en el ISR.
                int minIsrTopico = Math.min(minInsyncReplicas, factorReplicacion);
                NewTopic nuevoTopico = new NewTopic(nombre, cantidadParticiones, factorReplicacion);
                nuevoTopico.configs(Map.of(
                                "retention.ms", RETENCION_INICIAL,
                                "cleanup.policy", "delete",
                                "min.insync.replicas", Integer.toString(minIsrTopico)));
                admin.createTopics(List.of(nuevoTopico)).all().get(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS);
                Map<String, Object> resultado = new HashMap<>();
                resultado.put("nombre", nombre);
                resultado.put("particiones", cantidadParticiones);
                resultado.put("replicas", factorReplicacion);
                resultado.put("retencionMs", Long.parseLong(RETENCION_INICIAL));
                resultado.put("mensaje", "Topico creado correctamente.");
                return resultado;
        }

        // 5. Modificar retention.ms de un topico existente (1 a 30 dias).
        public Map<String, Object> modificarRetencion(String nombre, int dias) throws Exception {
                validarNombre(nombre);
                if (dias < 1 || dias > 30) {
                        throw new IllegalArgumentException("La retencion debe estar entre 1 y 30 dias.");
                }
                long retencionMs = TimeUnit.DAYS.toMillis(dias);
                ConfigResource recurso = new ConfigResource(ConfigResource.Type.TOPIC, nombre);
                ConfigEntry entrada = new ConfigEntry("retention.ms", Long.toString(retencionMs));
                AlterConfigOp operacion = new AlterConfigOp(entrada, AlterConfigOp.OpType.SET);
                admin.incrementalAlterConfigs(Map.of(recurso, List.of(operacion)))
                                .all().get(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS);
                Map<String, Object> resultado = new HashMap<>();
                resultado.put("nombre", nombre);
                resultado.put("dias", dias);
                resultado.put("retencionMs", retencionMs);
                resultado.put("mensaje", "Retencion modificada correctamente.");
                return resultado;
        }

        private void validarNombre(String nombre) {
                if (nombre == null || !nombre.matches("[a-zA-Z0-9._-]{1,249}")
                                || nombre.equals(".") || nombre.equals("..")) {
                        throw new IllegalArgumentException("El nombre del topico no es valido.");
                }
        }
}
