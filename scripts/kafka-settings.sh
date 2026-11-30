#!/bin/bash
set -e

TOPICOS=("pedidos-creados" "pedidos-alertas" "pedidos-errores")
PARTICIONES=3
REPLICAS="${KAFKA_TOPIC_REPLICAS:-3}"
MIN_ISR="${KAFKA_MIN_INSYNC_REPLICAS:-2}"
BOOTSTRAP="kafka-1:29092"

echo "Verificando el cluster Kafka..."

if ! docker inspect -f '{{.State.Running}}' kafka-1 2>/dev/null | grep -q '^true$'; then
    echo "Iniciando cluster de 3 brokers..."
    docker compose up -d kafka-1 kafka-2 kafka-3
fi

echo "Esperando que el cluster esté disponible..."

for intento in $(seq 1 60); do
    if docker exec kafka-1 /opt/kafka/bin/kafka-broker-api-versions.sh \
        --bootstrap-server "$BOOTSTRAP" >/dev/null 2>&1; then
        break
    fi

    if [ "$intento" -eq 60 ]; then
        echo "ERROR: El cluster Kafka no respondió."
        exit 1
    fi

    sleep 2
done

for TOPICO in "${TOPICOS[@]}"; do
    echo "Verificando tópico $TOPICO..."

    if docker exec kafka-1 /opt/kafka/bin/kafka-topics.sh \
        --describe \
        --topic "$TOPICO" \
        --bootstrap-server "$BOOTSTRAP" >/dev/null 2>&1; then

        echo "El tópico $TOPICO ya existe."

    else
        echo "Creando tópico $TOPICO..."

        RETENCION=604800000
        if [ "$TOPICO" = "pedidos-alertas" ]; then
            RETENCION=259200000
        fi

        docker exec kafka-1 /opt/kafka/bin/kafka-topics.sh \
            --create \
            --topic "$TOPICO" \
            --bootstrap-server "$BOOTSTRAP" \
            --partitions "$PARTICIONES" \
            --replication-factor "$REPLICAS" \
            --config retention.ms="$RETENCION" \
            --config cleanup.policy=delete \
            --config min.insync.replicas="$MIN_ISR"
    fi

    echo "Mostrando configuración del tópico $TOPICO..."

    docker exec kafka-1 /opt/kafka/bin/kafka-topics.sh \
        --describe \
        --topic "$TOPICO" \
        --bootstrap-server "$BOOTSTRAP"
done

echo "Configuración finalizada correctamente."
