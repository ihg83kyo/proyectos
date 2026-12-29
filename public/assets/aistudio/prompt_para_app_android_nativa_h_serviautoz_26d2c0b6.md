# Prompt Maestro para Crear la App Android de Gestión de Taller (Estilo H-SERVIAUTOZ)

Copia y pega todo el bloque de abajo en tu herramienta de desarrollo o IA para generar la aplicación Android completa (en **Kotlin + Jetpack Compose** o **React Native / Flutter** si lo prefieres).

---

```text
Actúa como un Arquitecto de Software Senior experto en Android (Kotlin, Jetpack Compose, Material 3, Room Database y API de Google Gemini).

Necesito que desarrolles una aplicación Android nativa completa, offline-first y lista para producción para la gestión de un taller automotriz ("H-SERVIAUTOZ", con nombre personalizable). La estética debe ser moderna, tipo "Pit Wall / Telemetría Activa": fondos oscuros (#0F172A) para paneles/encabezados, acentos en ámbar (#F59E0B) y esmeralda (#10B981), tarjetas limpias en blanco/gris claro (#F8FAFC) y tipografía clara con números monoespaciados para folios y dinero.

### 1. Arquitectura y Persistencia Local (Sin datos demo)
- Usa **Room Database** (SQLite) para almacenar todo localmente en el dispositivo y **DataStore / SharedPreferences** para configuraciones (nombre del taller y API Key de Google Gemini).
- **La app debe iniciar completamente limpia (cero datos demo)**, solo con el contador de folios en 1 (`REM-001`, `COT-001`, `ORD-101`).
- Incluye una opción protegida con diálogo de confirmación para **"Reiniciar Sistema en Ceros"** (conservando el nombre del taller y la API Key).

### 2. Navegación Principal (Navigation Drawer o Bottom Navigation)
La app debe tener 6 pantallas principales:
1. **Orden de Servicio (Recepción en 3 fases + Unidades Activas)**
2. **Cotizador IA + Voz**
3. **Clientes y Autos (Base de datos)**
4. **Remisión y Cobro (POS + Vista previa imprimible)**
5. **Remisiones Cobradas (Historial)**
6. **Cierre de Caja (Entradas, Salidas y Balance Neto)**

Además, un encabezado/menú lateral con el **nombre personalizable del taller** (botón "Cambiar Nombre") y el **Balance Neto del Turno** en tiempo real.

---

### 3. Requerimientos Detallados por Módulo

#### A. Orden de Servicio (`Recepción + Taller Activo`)
- **Asistente de recepción en 3 pasos (Stepper):**
  - *Paso 1 (Cliente):* Fecha de ingreso, Teléfono/WhatsApp, Nombre del cliente (obligatorio), Empresa/Flotilla (opcional).
  - *Paso 2 (Vehículo):* Marca (obligatorio), Modelo, Año, Placas en mayúsculas (obligatorio), Color, Kilometraje/Odómetro, VIN (17 caracteres).
  - *Paso 3 (Servicio):* Falla reportada/notas, Mecánico asignado, Estado inicial (`En fila`, `En proceso`, `Listo para entrega`) y checkboxes de servicios rápidos (Afinación Completa, Cambio de Aceite, Frenos, Diagnóstico Escáner).
- Al guardar una orden, debe registrarse o actualizarse automáticamente en la **Base de Datos de Clientes y Autos** (usando las placas como identificador).
- **Listado de Unidades en Taller (Órdenes Activas):**
  - Buscador por placa, cliente, marca o modelo.
  - Tarjetas con selector rápido de estado.
  - Botones por tarjeta: **Editar** (modal para corregir datos del cliente, auto, kilometraje o falla), **Eliminar/Posponer** (borra la orden de activas sin borrar al cliente de la base de datos), **Cotizar** (envía los datos al Cotizador IA) y **Remisionar** (envía a Remisión y Cobro vinculando el `orderId`).

#### B. Cotizador IA + Voz (`Google Gemini + SpeechRecognizer`)
- **Botón de API Key:** Permite al usuario pegar y guardar su API Key gratuita de Google AI Studio de forma local.
- **Dictado por Voz nativo de Android:** Usa `RecognizerIntent` / `SpeechRecognizer` con idioma `es-MX`, manejando correctamente la solicitud de permiso `RECORD_AUDIO` en tiempo de ejecución.
- **Selector de Nivel de Precio / Colchón de Seguridad:**
  - `Media de Internet (1.0x)`
  - `Arriba de la Media (+20% Seguro, por defecto)`
  - `Gama Alta / Agencia (+35% Blindado)`
- **Estimación con IA (Retrofit/OkHttp -> Gemini 2.5 Flash):**
  - Consulta precios actuales en México (MXN) usando el prompt estricto de jefe de taller: desglose exhaustivo (incluyendo refacciones periféricas, empaques, anticongelante, aceites, tornillería), precios de gama media-alta/OEM y mano de obra realista.
  - Aplica el multiplicador del nivel de precio solo a las refacciones y redondea hacia arriba en múltiplos de $10.
  - **Fallback local (Tabulador Blindado):** Si no hay API Key o falla el internet, genera un estimado inteligente local detectando si es 4 cilindros o V6/V8 y el tipo de trabajo (distribución/bomba de agua, frenos, afinación, suspensión).
- **Tabla editable de desglose:** Agregar concepto manual, cambiar descripción, tipo (`Refacción` / `Mano de Obra`), cantidad, precio unitario, descuento (%), checkbox de IVA (16%) y cálculo en tiempo real.
- **Historial de Cotizaciones Guardadas:** Guardar cotizaciones con folio (`COT-001`), buscador, botón para **Cargar/Editar**, **Imprimir/Exportar PDF** y **Eliminar**.
- Botón **"Pasar a Cobro / Remisión"**.

#### C. Base de Datos de Clientes y Autos
- Tabla/lista alimentada automáticamente desde las órdenes de servicio.
- Buscador por cliente, teléfono, placas, marca o modelo.
- Muestra: Cliente/Empresa, Teléfono, Vehículo, Placas, Último Kilometraje y Última Visita.
- Acciones por registro: **Editar**, **Nueva Orden rápida** (precarga los datos en la pantalla de recepción) y **Eliminar**.

#### D. Remisión y Cobro (POS + Impresión)
- Editor de partidas (agregar, editar cantidad/precio/descripción, eliminar), folio no editable (`REM-001`), cliente, vehículo y placas.
- **Selector de Método de Pago:** `Efectivo`, `Tarjeta`, `SPEI`, `Crédito`.
- **Calculadora de cambio** (solo activa cuando el método es `Efectivo`).
- **Bloqueo estricto contra doble cobro:** Una vez presionado **"Cobrar y Registrar"**, el folio se marca como `paid = true`, el botón se bloquea (`Folio Ya Cobrado`) y no permite registrar dos veces el mismo folio. Para cobrar otro servicio se debe presionar **"Nueva Remisión"** (incrementa el folio).
- **Auto-retiro de órdenes activas:** Si la remisión proviene de una orden de servicio (`orderId`), al cobrarla esa orden debe desaparecer automáticamente del listado de *Unidades en Taller*.
- **Impresión / PDF:** Soporte para dos formatos: **Ticket 80mm** (ideal para impresoras térmicas Bluetooth) y **Tamaño Carta** (con líneas de firma del taller y cliente), usando `PrintManager` de Android o generación de PDF para compartir por WhatsApp.

#### E. Remisiones Cobradas (Historial)
- Buscador por folio, cliente, vehículo o placas.
- Muestra folio, fecha/hora, cliente, unidad, método de pago y total.
- Acciones: **Ver/Reimprimir** (abre la remisión en modo bloqueado para reimprimirla) y **Borrar** (elimina la remisión cobrada y **revierte/elimina automáticamente su movimiento de ingreso vinculado en Cierre de Caja** para mantener las cuentas cuadradas).

#### F. Cierre de Caja
- **Registro de Salidas / Gastos de Taller:** Descripción, método (`Efectivo`, `Tarjeta`, `SPEI`) y monto.
- **Resumen de Entradas vs Salidas** desglosado por método de pago (incluyendo `Crédito` por cobrar aparte).
- **Balance Neto / Flujo Real:** Efectivo neto, Banco (Tarjetas), Banco (SPEI) y Ganancia Neta Total (sin sumar crédito por cobrar al flujo real).
- **Bitácora de Movimientos del Turno:** Lista cronológica con hora, tipo (`INGRESO`/`GASTO`), concepto/folio, método y monto.

### 4. Entregables Esperados
1. Estructura de paquetes y dependencias (`build.gradle.kts` incluyendo Room, Jetpack Compose, Material Icons, OkHttp/Gson o Retrofit).
2. Entidades, DAOs y `AppDatabase` de Room.
3. Configuración de permisos en `AndroidManifest.xml` (`INTERNET`, `RECORD_AUDIO`).
4. Código funcional de las pantallas, ViewModel centralizado y lógica de generación de PDF/impresión y llamada a la API de Gemini.
```