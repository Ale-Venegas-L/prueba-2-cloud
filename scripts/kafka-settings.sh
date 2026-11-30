#!/bin/bash
set -e

TOPICOS=("pedidos-creados" "pedidos-alertas" "pedidos-errores")
PARTICIONES=3

echo "Verificando el contenedor Kafka..."

if ! docker inspect -f '{{.State.Running}}' kafka 2>/dev/null | grep -q '^true$'; then
    echo "Iniciando Kafka..."
    docker compose up -d kafka
fi

echo "Esperando que Kafka esté disponible..."

for intento in $(seq 1 30); do
    if docker exec kafka /opt/kafka/bin/kafka-broker-api-versions.sh \
        --bootstrap-server localhost:9092 >/dev/null 2>&1; then
        break
    fi

    if [ "$intento" -eq 30 ]; then
        echo "ERROR: Kafka no respondió."
        exit 1
    fi

    sleep 2
done

for TOPICO in "${TOPICOS[@]}"; do
    echo "Verificando tópico $TOPICO..."

    if docker exec kafka /opt/kafka/bin/kafka-topics.sh \
        --describe \
        --topic "$TOPICO" \
        --bootstrap-server localhost:9092 >/dev/null 2>&1; then

        echo "El tópico $TOPICO ya existe."

    else
        echo "Creando tópico $TOPICO..."

        RETENCION=604800000
        if [ "$TOPICO" = "pedidos-alertas" ]; then
            RETENCION=259200000
        fi
        docker exec kafka /opt/kafka/bin/kafka-topics.sh \
            --create \
            --topic "$TOPICO" \
            --bootstrap-server localhost:9092 \
            --partitions "$PARTICIONES" \
            --replication-factor 1 \
            --config retention.ms="$RETENCION" \
            --config cleanup.policy=delete \
            --config min.insync.replicas=1
    fi

    echo "Mostrando configuración del tópico $TOPICO..."

    docker exec kafka /opt/kafka/bin/kafka-topics.sh \
        --describe \
        --topic "$TOPICO" \
        --bootstrap-server localhost:9092
done

echo "Configuración finalizada correctamente."
