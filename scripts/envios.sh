
#!/bin/bash

set -e

URL="http://localhost:8080/api/pedidos"

echo "================================="
echo "  MiniPedidos V2 - Prueba Kafka"
echo "================================="

echo ""
echo "Enviando pedido 1: Notebook"
curl -fsS -X POST "$URL" \
  -H "Content-Type: application/json" \
  -d '{"cliente":"Ana","producto":"Notebook","cantidad":2}'

echo ""
echo ""
echo "Enviando pedido 2: Mouse"
curl -fsS -X POST "$URL" \
  -H "Content-Type: application/json" \
  -d '{"cliente":"Luis","producto":"Mouse","cantidad":3}'

echo ""
echo ""
echo "Enviando pedido 3: Teclado"
curl -fsS -X POST "$URL" \
  -H "Content-Type: application/json" \
  -d '{"cliente":"Marta","producto":"Teclado","cantidad":1}'

echo ""
echo ""
echo "================================="
echo "  Solicitudes HTTP completadas"
echo "================================="