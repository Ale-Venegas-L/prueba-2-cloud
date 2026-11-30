#!/bin/bash
set -e

BOOTSTRAP="kafka-1:29092"
TOPICO="${1:-pedidos-creados}"

echo "================================="
echo "  Lectura de mensajes con offset"
echo "================================="
echo "Topico: $TOPICO"
echo "Ctrl+C para salir."
echo ""

docker exec -it kafka-1 /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server "$BOOTSTRAP" \
    --topic "$TOPICO" \
    --from-beginning \
    --property print.key=true \
    --property print.partition=true \
    --property print.offset=true \
    --property key.separator=" | "
