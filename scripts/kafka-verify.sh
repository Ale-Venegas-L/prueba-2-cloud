#!/bin/bash
set -e

TOPICOS=("pedidos-creados" "pedidos-alertas" "pedidos-errores")
PARTICIONES_ESPERADAS=3
REPLICAS_ESPERADAS="${KAFKA_TOPIC_REPLICAS:-3}"
MIN_ISR_ESPERADO="${KAFKA_MIN_INSYNC_REPLICAS:-2}"
BOOTSTRAP="kafka-1:29092"

echo "================================="
echo "  Kafka Verification Script"
echo "================================="
echo ""

ERRORS=0

check_topic() {
    local topic=$1
    echo "Verificando tópico: $topic..."

    # Verificar si el tópico existe.
    if ! docker exec kafka-1 /opt/kafka/bin/kafka-topics.sh \
        --describe \
        --topic "$topic" \
        --bootstrap-server "$BOOTSTRAP" >/dev/null 2>&1; then
        echo "ERROR: Tópico $topic no existe."
        ERRORS=$((ERRORS + 1))
        return 1
    fi

    # Obtener configuración del tópico.
    local desc=$(docker exec kafka-1 /opt/kafka/bin/kafka-topics.sh \
        --describe \
        --topic "$topic" \
        --bootstrap-server "$BOOTSTRAP" 2>&1)

    local partition_count=$(echo "$desc" | grep -oP 'PartitionCount:\s*\K\d+' || echo "0")
    local replication_factor=$(echo "$desc" | grep -oP 'ReplicationFactor:\s*\K\d+' || echo "0")

    echo "  Partitions: $partition_count (esperado: $PARTICIONES_ESPERADAS)"
    echo "  ReplicationFactor: $replication_factor (esperado: $REPLICAS_ESPERADAS)"

    if [ "$partition_count" -ne "$PARTICIONES_ESPERADAS" ]; then
        echo "ERROR: $topic tiene $partition_count particiones, esperado $PARTICIONES_ESPERADAS"
        ERRORS=$((ERRORS + 1))
    fi

    if [ "$replication_factor" -ne "$REPLICAS_ESPERADAS" ]; then
        echo "ERROR: $topic tiene factor de replicación $replication_factor, esperado $REPLICAS_ESPERADAS"
        ERRORS=$((ERRORS + 1))
    fi

    # Cada partición debe tener todas sus réplicas dentro del ISR.
    local particiones_bajas=0
    while read -r isr; do
        [ -z "$isr" ] && continue
        local cantidad_isr=$(echo "$isr" | awk -F',' '{print NF}')
        if [ "$cantidad_isr" -lt "$REPLICAS_ESPERADAS" ]; then
            particiones_bajas=$((particiones_bajas + 1))
        fi
    done < <(echo "$desc" | grep -oP 'Isr:\s*\K[0-9,]+')

    if [ "$particiones_bajas" -gt 0 ]; then
        echo "ERROR: $topic tiene $particiones_bajas particiones con ISR incompleto."
        ERRORS=$((ERRORS + 1))
    else
        echo "  ISR: completo en todas las particiones."
    fi

    # Verificar min.insync.replicas.
    local min_isr=$(docker exec kafka-1 /opt/kafka/bin/kafka-configs.sh \
        --describe \
        --entity-type topics \
        --entity-name "$topic" \
        --bootstrap-server "$BOOTSTRAP" 2>&1 |
        grep -oP 'min\.insync\.replicas=\K[0-9]+' || echo "")

    if [ -n "$min_isr" ]; then
        echo "  min.insync.replicas: $min_isr (esperado: $MIN_ISR_ESPERADO)"
        if [ "$min_isr" -ne "$MIN_ISR_ESPERADO" ]; then
            echo "ERROR: $topic tiene min.insync.replicas=$min_isr, esperado $MIN_ISR_ESPERADO"
            ERRORS=$((ERRORS + 1))
        fi
    fi

    echo ""
}

for TOPICO in "${TOPICOS[@]}"; do
    check_topic "$TOPICO"
done

echo "================================="
echo "  Resumen de verificación"
echo "================================="
echo "Total de errores: $ERRORS"

if [ "$ERRORS" -eq 0 ]; then
    echo "Todas las verificaciones pasaron correctamente."
    exit 0
else
    echo "Se detectaron errores de configuración."
    exit 1
fi
