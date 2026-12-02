# MiniPedidos - Microservicio Spring Boot con Apache Kafka

## Descripción General

MiniPedidos es una aplicación Spring Boot que gestiona el ciclo de vida de pedidos clientes, integrando Apache Kafka para el procesamiento asíncrono de eventos. La arquitectura se compone de varios módulos que trabajan en conjunto para proporcionar un sistema robusto y escalable.

## Arquitectura del Sistema

### Módulos Principales

1. **Capa REST API** (`/api/pedidos`)
   - Endpoints para crear, consultar, actualizar y eliminar pedidos
   - Validación de datos con Jakarta Bean Validation
   - Manejo de excepciones global

2. **Capa de Servicios** (`service/`)
   - `OutboxPedidos`: Patrón outbox para publicación confiable de eventos en Kafka
   - `PedidoProducer`: Adaptador de salida hacia Kafka con serialización y clave de partición
   - `PublicadorEventosPedido`: Publicador programado con `@Scheduled` para reintentos

3. **Capa de Persistencia** (`repository/`)
   - `PedidoRepository`: JpaRepository con PostgreSQL/H2
   - `EventoPedidoRepository`: Repositorio para eventos pendientes de publicación

4. **Capa de Consumidores** (`consumer/`)
   - `PedidoConsumer`: Consumidor básico de Kafka con grupo de consumidores
   - `PedidoAuditoriaConsumer`: Segundo consumer group para procesamiento independiente

5. **Capa de Streams** (`streams/`)
   - `ProcesadorPedidos`: Lógica de procesamiento de eventos Kafka
   - `PedidoStreamsConfig`: Configuración de Kafka Streams topology
   - `ProcesamientoPedido`: Resultado del procesamiento (válido/inválido)

6. **Capa de Seguridad** (`security/`)
   - `SecurityConfig`: Configuración completa de seguridad Spring Security
   - `AdminSetupController`: Formulario de configuración inicial de admin
   - `AdminRecoveryController`: Formulario de recuperación de acceso admin
   - `CsrfController`: Endpoints para obtener tokens CSRF y información de usuario
   - `AdminSetupController` y `AdminRecoveryController`: Ya movidos a archivos HTML externos

7. **Capa de Configuración** (`config/`)
   - `KafkaTopicConfig`: Configuración de tópicos con retención configurable
   - `SecurityConfig`: Seguridad y autorización HTTP

8. **Modelos** (`model/`)
   - `Pedido`: Entidad con campo `estado` como enum (`PedidoEstado`)
   - `PedidoEstado`: Enum con valores PENDIENTE, EN_PROCESO, COMPLETADO, CANCELADO
   - `EventoPedido`: Entidad para outbox de eventos pendientes de publicación

### Características Principales

- **Publicación confiable de eventos**: Patrón outbox para asegurar que ningún mensaje se pierda si Kafka no está disponible
- **Kafka Streams**: Procesamiento en tiempo real de pedidos para generar alertas enriquecidas
- **Segmentación por cantidad**: Pedidos con cantidad >= 3 generan alertas MEDIA, >= 5 generan ALTA
- **DLQ (Dead Letter Queue)**: Eventos inválidos o que fallan se derivan al tópico de errores
- **Administración vía REST**: Endpoints para crear admin, configurar tópicos y modificar retención
- **Autenticación OAuth2/Cognito**: Perfil opcional con AWS Cognito
- **Seguridad CSRF**: Protección CSRF activa para todas las operaciones POST

### Endpoints API Principales

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| `POST /api/pedidos` | Crear pedido | Registra un nuevo pedido y publica evento en Kafka |
| `GET /api/pedidos` | Listar pedidos | Retorna todos los pedidos de la base de datos |
| `GET /api/pedidos?conClave=true` | Crear con clave | Usa el cliente como key de partición en Kafka |
| `PUT /api/pedidos/{id}` | Actualizar pedido | Actualiza un pedido existente |
| `DELETE /api/pedidos/{id}` | Eliminar pedido | Elimina un pedido por ID |

### Configuración Kafka

Los tópicos están configurados con retención configurable por días:

- `pedidos-creados`: 7 días por defecto (configurable con `app.kafka.topic.retention-days`)
- `pedidos-alertas`: 3 días (retentionDays - 4)
- `pedidos-errores`: 7 días (mismo que pedidos-creados)

Particiones: 3 por defecto
Réplicas: 3 por defecto
Mínima réplica en sincronía: 2 por defecto

### Seguridad

- **Perfil de desarrollo**: Formulario local con usuario `admin` / `admin123`
- **Perfil Cognito**: Activable con `SPRING_PROFILES_ACTIVE=cognito`
- **CSRF**: Protección activa en todas las operaciones de escritura
- **Cookies de sesión**: `http-only`, timeouts configurables

### Patrón Outbox

El sistema implementa el patrón outbox para publicación confiable de eventos:

1. Al crear un pedido, el evento se guarda en la tabla `eventos_pedido` junto con el pedido
2. Un publicador programado (`PublicadorEventosPedido`) cada 3 segundos verifica eventos pendientes
3. Intenta publicar en Kafka; si falla, el evento permanece pendiente para el próximo intento
4. El evento se marca como enviado solo después de publicar exitosamente

### Ejecución y Despliegue

#### Requisitos previos
- Java 17
- Maven 3.6+
- Apache Kafka (clúster o local con Docker)

#### Perfiles de ejecución

- **default**: Desarrollo con Kafka embebido en localhost:9092
- **cognito**: Perfil AWS Cognito para autenticación OAuth2
- **e2e**: Pruebas E2E con Testcontainers (levantan Kafka real)

#### Comandos útiles

```bash
# Compilar
./mvnw compile

# Ejecutar perfil default
./mvnw spring-boot:run

# Ejecutar perfil cognito
./mvnw spring-boot:run -Dspring.profiles.active=cognito

# Ejecutar pruebas
./mvnw test

# Ejecutar pruebas E2E (requiere Docker)
./mvnw test -Dtest=PedidoE2ETests -Dtestcontainers.disabledWithoutDocker=false
```

### Tecnologías Utilizadas

- **Spring Boot 3.2+** con parent `spring-boot-starter-parent 4.1.1`
- **Spring Security** con OAuth2/Cognito support
- **Apache Kafka** 4.1.2 con Kafka Streams
- **Spring Kafka** para producción y consumo de mensajes
- **Testcontainers** para pruebas E2E con contenedores Docker
- **H2 Database** para desarrollo y pruebas
- **Jakarta EE** (anteriormente Java EE) para validación y persistencia
- **BCryptPasswordEncoder** para encriptación de contraseñas
