#!/bin/bash
set -e

BOOTSTRAP="localhost:9092"
GRUPOS=("minipedidos-consumidores" "minipedidos-auditoria")

echo "================================="
echo "  Consumer groups y offsets"
echo "================================="
echo ""

echo "Grupos registrados en Kafka:"
docker exec kafka /opt/kafka/bin/kafka-consumer-groups.sh \
    --list \
    --bootstrap-server "$BOOTSTRAP"
echo ""

for GRUPO in "${GRUPOS[@]}"; do
    echo "================================="
    echo "  Grupo: $GRUPO"
    echo "================================="
    echo ""

    if ! docker exec kafka /opt/kafka/bin/kafka-consumer-groups.sh \
        --describe \
        --group "$GRUPO" \
        --bootstrap-server "$BOOTSTRAP"; then
        echo "El grupo $GRUPO todavía no tiene offsets registrados."
    fi

    echo ""
done
