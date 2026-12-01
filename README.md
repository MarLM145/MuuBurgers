# Muuu-Burgers — POS y cocina (KDS) para restaurante de hamburguesas

App Android nativa (Kotlin + Jetpack Compose + Firebase Auth/Firestore) que implementa el SRS
"Requerimientos del Sistema — Hamburguesas": 17 RF, 5 RNF y las reglas RN-01 a RN-05.
Dos roles: **Administrador** (caja/gestión) y **Cocinero** (KDS).

## Puesta en marcha
1. Abre la carpeta en **Android Studio** (Ladybug o más nuevo, JDK 17). Él generará el `gradlew` y bajará dependencias.
2. En la [consola de Firebase](https://console.firebase.google.com) crea un proyecto y agrega una app Android con el paquete **`com.bitepos.app`**.
3. Descarga `google-services.json` y colócalo en `app/google-services.json` (está en .gitignore).
4. Firebase > **Authentication** > Método de acceso: activa **Correo/contraseña**.
5. Firebase > **Firestore Database**: crea la base (modo producción) y pega el contenido de `firestore.rules` en la pestaña **Reglas** > Publicar.
6. Ejecuta la app. Pantalla de inicio > **Registrar mi negocio**: te da un *código de negocio* y fija el *PIN* del cocinero.
7. El menú de Muuu-Burgers (5 hamburguesas, 4 combos, papas y bebidas, con sus fotos) se carga solo al registrar el negocio. Si queda vacío, pestaña **Menú** > **Cargar menú de ejemplo**. Las fotos están en `app/src/main/assets/menu/`.

Para probar los dos roles usa dos dispositivos/emuladores: uno entra como Administrador y otro como Cocinero (código + PIN).

## Trazabilidad con el SRS
| Req. | Dónde |
|---|---|
| RF01 multi-tenant | Todo bajo `negocios/{negocioId}`; reglas en `firestore.rules` |
| RF02 dos roles | `Rol` (ADMIN/COCINERO) + reglas por rol |
| RF03 alta de negocio y login/PIN | `Acceso.kt`, `FirebaseAuthRepositorio.kt` |
| RF04 anónimo, sin facturas | No existe dato de cliente en ningún modelo |
| RF05 catálogo | `CatalogoScreen.kt` (alta/edición/baja, foto, extras) |
| RF06 personalización | `PosScreen.kt` > `PersonalizarDialog` |
| RF07 sin pago no hay cocina | El carrito vive solo en el dispositivo; la transacción de cobro es lo único que crea el ticket de cocina |
| RF08 tres métodos de pago | `CobroDialog` (obligatorio elegir uno) |
| RF09 aquí / llevar | Obligatorio para cobrar; visible en tablero y cocina |
| RF10 folio diario + hora | Transacción con `contadores/{fecha}` |
| RF11 cola en tiempo real | `CocineroScreen.kt` (snapshot listener, orden FIFO) |
| RF12 lista → entregada | Cocinero marca lista; aviso en Administrador; "Marcar entregada" |
| RF13 ticket digital opcional | Botón compartir (WhatsApp/correo), sin guardar contactos |
| RF14 tablero en vivo | `TableroScreen.kt` (estado + posición en fila) |
| RF15 corte de caja | `ReportesScreen.kt` > Corte de caja (efectivo/transferencia/tarjeta/total, por día) |
| RF16 más/menos vendidos | `ReportesScreen.kt` > Ventas por producto (periodo + día de la semana) |
| RF17 cocinero sin montos | Colección `cocina` sin precios; reglas niegan `ordenes` al cocinero |
| RNF01 móvil/tablet | Diseño adaptable (en tablet: menú + pedido lado a lado) |
| RNF02 tiempo real | Listeners de Firestore |
| RNF03 táctil | Botones de 48–64 dp |
| RNF04 persistencia | Firestore (con caché local) |
| RNF05 núcleo desacoplado | `domain/` (reglas + interfaces) sin Android ni Firebase; Firebase solo en `data/` |
| RN-02..RN-05 | No hay cancelaciones, inventario, pasarelas ni CFDI |

## Notas
- El código se escribió sin poder compilar el proyecto Android completo en el entorno de trabajo (no hay SDK). La lógica de `domain/` sí se compiló y probó. Si Android Studio marca algún error de compilación, es lo primero a corregir.
- El PIN del cocinero se fija al registrar el negocio (no hay pantalla para cambiarlo todavía).
- Cobrar requiere conexión (la transacción garantiza el folio único); el resto usa caché local.
- Las fotos se guardan reducidas en Firestore (sin Firebase Storage).
- Los precios del menú son propuestos y se pueden editar desde la pestaña Menú (también las fotos).
