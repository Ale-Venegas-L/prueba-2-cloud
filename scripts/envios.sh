#!/bin/bash

set -e

URL="http://localhost:8080/api/pedidos"

echo "================================="
echo "  MiniPedidos V2 - Prueba Kafka"
echo "================================="

echo ""
echo "Enviando pedido 1 (sin key): Notebook de Ana"
curl -fsS -X POST "$URL" \
  -H "Content-Type: application/json" \
  -d '{"cliente":"Ana","producto":"Notebook","cantidad":2}'

echo ""
echo ""
echo "Enviando pedido 2 (con key): Mouse de Luis"
curl -fsS -X POST "$URL?conClave=true" \
  -H "Content-Type: application/json" \
  -d '{"cliente":"Luis","producto":"Mouse","cantidad":3}'

echo ""
echo ""
echo "Enviando pedido 3 (con key): Teclado de Luis"
echo "Misma key que el pedido 2: debe caer en la misma partición."
curl -fsS -X POST "$URL?conClave=true" \
  -H "Content-Type: application/json" \
  -d '{"cliente":"Luis","producto":"Teclado","cantidad":1}'

echo ""
echo ""
echo "Enviando pedido 4 (con key): Monitor de Marta"
echo "Cantidad 5: debe generar una alerta de severidad ALTA."
curl -fsS -X POST "$URL?conClave=true" \
  -H "Content-Type: application/json" \
  -d '{"cliente":"Marta","producto":"Monitor","cantidad":5}'

echo ""
echo ""
echo "================================="
echo "  Solicitudes HTTP completadas"
echo "================================="
