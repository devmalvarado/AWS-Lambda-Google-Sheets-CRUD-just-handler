# AWS Lambda (Java handler puro) + Google Sheets CRUD

Endpoints (vía API Gateway HTTP API):
- `POST   /orders`       → Crea pedido (agrega fila con timestamp).
- `GET    /orders`       → Lista pedidos (opcional `?limit=100`).
- `GET    /orders/{id}`  → Busca por ID.
- `PUT    /orders/{id}`  → Actualiza fila por ID.
- `DELETE /orders/{id}`  → Limpia fila por ID.

## Variables de entorno
- `SPREADSHEET_ID` → ID de tu Google Sheet (la parte entre `/d/` y `/edit`).
- `SHEET_NAME`     → Nombre de la pestaña (default: `Orders`).
- `GOOGLE_CREDENTIALS_JSON_BASE64` → JSON de **Service Account** en **base64** (otorga permiso a editar el sheet).
  - Comparte tu Google Sheet con el email del Service Account.

## Esquema de columnas (Orders)
`A:ID | B:CREATED_AT | C:NOMBRES | D:APELLIDOS | E:TELEFONO | F:VERDURAS | G:FRUTAS | H:CANT_VERDURAS | I:CANT_FRUTAS | J:PROMO_LIMPIEZA | K:PROMO_GALLETAS | L:METODO_PAGO | M:HORARIO`

La primera vez, la lambda escribirá el **header** si la hoja está vacía.

## Request JSON de ejemplo (POST /orders)
```json
{
  "nombres": "Juan",
  "apellidos": "Pérez",
  "telefono": "5551234567",
  "verduras": true,
  "frutas": true,
  "cantidadVerduras": 2,
  "cantidadFrutas": 1,
  "promoLimpieza": false,
  "promoGalletas": true,
  "metodoPago": "TRANSFERENCIA",
  "horario": "horario 2"
}
```

**Respuesta (201)**:
```json
{
  "id": "uuid-...",
  "createdAt": "2025-01-01T12:34:56Z",
  "nombres": "Juan",
  "apellidos": "Pérez",
  "telefono": "5551234567",
  "verduras": true,
  "frutas": true,
  "cantidadVerduras": 2,
  "cantidadFrutas": 1,
  "promoLimpieza": false,
  "promoGalletas": true,
  "metodoPago": "TRANSFERENCIA",
  "horario": "horario 2"
}
```

## Despliegue rápido
1) Empaqueta:
```bash
mvn -q clean package
# target/crud-lambda-sheets-1.0.0.jar
```
2) Crea Lambda (runtime **Java 17**), handler:
   `com.example.OrderHandler::handleRequest`  
   Memoria: 512 MB | Timeout: 20–30 s

3) API Gateway HTTP API:
   - Ruta `ANY /orders`  → Lambda (proxy)
   - Ruta `ANY /orders/{id}` → Lambda (proxy)

4) Variables de entorno (en Lambda):
   - `SPREADSHEET_ID`
   - `SHEET_NAME` (opcional)
   - `GOOGLE_CREDENTIALS_JSON_BASE64`

## Notas
- **Delete** limpia la fila (ClearValues). Si prefieres remover filas, usa BatchUpdate con `DeleteDimensionRequest` y `sheetId` numérico.
- Para **auth** de Google, usa un **Service Account** con acceso de edición al sheet.
- Si necesitas validación fuerte de inputs, agrégala en `OrderHandler` antes de crear/actualizar.
- Considera **provisioned concurrency** sólo si tus cold starts necesitan SLAs estrictos (mayor costo).
