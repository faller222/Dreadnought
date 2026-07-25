#!/usr/bin/env bash

# ==============================================================================
# Dreadnought Notification Service - REST Client (CURL Requests)
# ==============================================================================
# Este archivo contiene ejemplos prácticos de llamadas cURL para interactuar con
# el adaptador de entrada REST del servicio de notificaciones.
# Se detallan casos de éxito (202), error de autenticación (401), canal no soportado (400)
# y fallos de validación (400). Por ahora solo el canal LOG está implementado.
# ==============================================================================

# Configuración base de la API
API_URL="http://localhost:8080/api/v1/notifications"
API_KEY="dreadnought-secret-key-2026"

echo "=============================================================================="
echo "Iniciando pruebas de llamadas cURL al servicio de notificaciones..."
echo "Asegúrate de que el servicio esté corriendo en: localhost:8080"
echo "=============================================================================="

# ------------------------------------------------------------------------------
# CASO 1: Envío exitoso de una notificación (Con API Key válida y payload correcto)
# Expectativa: HTTP 202 Accepted.
# ------------------------------------------------------------------------------
echo -e "\n\033[1m[CASO 1] Enviar notificación válida con API Key válida (canal LOG)...\033[0m\n"
curl -i -X POST "${API_URL}" \
  -H "X-API-KEY: ${API_KEY}" \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "john.doe@example.com",
    "channel": "LOG",
    "subject": "Registro Exitoso",
    "body": "Hola John, tu cuenta ha sido creada con éxito en el sistema.",
    "priority": "HIGH",
    "metadata": {
      "userId": "98765",
      "environment": "production"
    }
  }'

# ------------------------------------------------------------------------------
# CASO 2: Error de Autenticación - Sin API Key en las cabeceras
# Expectativa: HTTP 401 Unauthorized.
# ------------------------------------------------------------------------------
echo -e "\n\033[1m[CASO 2] Intentar enviar notificación sin incluir el header X-API-KEY...\033[0m\n"
curl -i -X POST "${API_URL}" \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "john.doe@example.com",
    "channel": "LOG",
    "subject": "Intento fallido",
    "body": "Este cuerpo no debería importarle al servidor porque no hay API Key.",
    "priority": "MEDIUM"
  }'

# ------------------------------------------------------------------------------
# CASO 3: Error de Autenticación - Con API Key incorrecta / inválida
# Expectativa: HTTP 401 Unauthorized.
# ------------------------------------------------------------------------------
echo -e "\n\033[1m[CASO 3] Intentar enviar notificación con una API Key incorrecta...\033[0m\n"
curl -i -X POST "${API_URL}" \
  -H "X-API-KEY: api_key_incorrecta_123" \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "john.doe@example.com",
    "channel": "LOG",
    "subject": "Intento fallido",
    "body": "Este cuerpo no debería importarle al servidor porque la API Key es errónea.",
    "priority": "MEDIUM"
  }'

# ------------------------------------------------------------------------------
# CASO 4: Error de Validación - Canal sin procesador implementado (fail-fast)
# Expectativa: HTTP 400 Bad Request. No se persiste PENDING.
# ------------------------------------------------------------------------------
echo -e "\n\033[1m[CASO 4] Enviar canal EMAIL aún no soportado...\033[0m\n"
curl -i -X POST "${API_URL}" \
  -H "X-API-KEY: ${API_KEY}" \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "john.doe@example.com",
    "channel": "EMAIL",
    "subject": "Registro",
    "body": "Este canal todavía no tiene procesador.",
    "priority": "HIGH"
  }'

# ------------------------------------------------------------------------------
# CASO 5: Error de Validación - API Key válida pero payload con campos vacíos/nulos
# Expectativa: HTTP 400 Bad Request, retornando el listado estructurado de campos fallidos.
# ------------------------------------------------------------------------------
echo -e "\n\033[1m[CASO 5] Enviar payload inválido (recipient en blanco, channel nulo, body en blanco)...\033[0m\n"
curl -i -X POST "${API_URL}" \
  -H "X-API-KEY: ${API_KEY}" \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "   ",
    "channel": null,
    "subject": "Registro",
    "body": "",
    "priority": "LOW"
  }'

echo -e "\n\n=============================================================================="
echo -e "\033[1mPruebas cURL finalizadas.\033[0m"
echo "=============================================================================="
