# Muuu-Burgers — POS y cocina (KDS) para restaurante de hamburguesas

App Android nativa (Kotlin + Jetpack Compose + Firebase Auth/Firestore) que implementa el SRS "Requerimientos del Sistema — Hamburguesas". Dos roles: **Administrador** (caja/gestión) y **Cocinero** (KDS).

<p align="center">
  <img src="app/src/main/res/drawable-nodpi/logo_muu.jpg" width="220" alt="Logo Muuu-Burgers">
</p>

---

## De qué trata el proyecto

**Muuu-Burgers** es una aplicación móvil para operar una hamburguesería de punta a punta, sin papel ni gritos entre la caja y la cocina:

- En la **caja**, el Administrador toma el pedido tocando las fotos de los productos, lo personaliza, lo cobra y se genera un número de orden.
- Solo cuando el pago queda registrado, el pedido **aparece al instante en la pantalla de la cocina**.
- El **Cocinero** ve la cola en orden de llegada, prepara y marca "Lista". El Administrador recibe el aviso, entrega el pedido y lo marca como entregado.
- Al final del día, el Administrador consulta el **corte de caja** y qué productos se vendieron más y menos.

No guarda datos de clientes ni emite facturas: todos los comensales son anónimos.

## Tecnologías usadas

| Tecnología | Para qué se usa |
|---|---|
| **Kotlin** | Lenguaje de la app |
| **Jetpack Compose (Material 3)** | Interfaz de usuario táctil, adaptable a celular y tablet |
| **Firebase Authentication** | Cuentas del Administrador (correo y contraseña) y del Cocinero (código + PIN) |
| **Cloud Firestore** | Base de datos en la nube, sincronizada en tiempo real entre dispositivos |
| **Reglas de seguridad de Firestore** | Aíslan los datos de cada negocio y limitan lo que ve cada rol |
| **Coroutines y Flow** | Actualización en vivo de pantallas |
| **Gradle (Kotlin DSL)** y **Android Studio** | Compilación y desarrollo |

## Cómo funciona

### Roles

| Rol | Cómo entra | Qué puede hacer |
|---|---|---|
| **Administrador** | Correo y contraseña | Tomar pedidos, cobrar, ver el tablero de órdenes, consultar reportes y administrar el menú |
| **Cocinero** | Código del negocio + PIN de 4 dígitos | Ver la cola de preparación y marcar órdenes como listas. **No ve precios, cortes ni reportes** |

### Flujo de un pedido

1. **Toma del pedido** (Administrador): elige productos del menú, cantidad, extras (piña, queso, tocino) y opciones (sin cebolla, término, con hielo…).
2. **Modalidad**: marca si es *Comer aquí* o *Para llevar* (obligatorio).
3. **Cobro**: elige *Efectivo*, *Transferencia* o *Tarjeta*. El pago solo se registra; no hay terminal ni banco conectado.
4. **Folio**: al confirmar el cobro se asigna un número de orden consecutivo del día (#1, #2, #3…) con su hora exacta.
5. **Cocina**: la orden aparece al instante en el dispositivo del Cocinero, con modalidad y personalizaciones bien visibles.
6. **Lista**: el Cocinero toca *Terminada / Lista* y el Administrador recibe un aviso en pantalla.
7. **Entrega**: el Administrador entrega y marca la orden como *Entregada*.
8. **Ticket opcional**: puede compartir el resumen por WhatsApp o correo, sin guardar datos de contacto.

> Un pedido **nunca llega a cocina sin haberse cobrado**.

### Pantallas del Administrador

| Pestaña | Qué hace |
|---|---|
| **Pedido** | Cuadrícula de productos con foto y precio, carrito, modalidad y cobro |
| **Tablero** | Todas las órdenes del día con su estado y posición en la fila, en tiempo real |
| **Reportes** | Corte de caja por método de pago y ranking de ventas por producto |
| **Menú** | Alta, edición y baja de productos, con foto, precio y extras |

### Menú de ejemplo

Se carga solo al registrar el negocio (los precios se pueden editar desde la pestaña Menú).

| Categoría | Producto | Precio |
|---|---|---|
| Hamburguesas | Sencilla | $65 |
| | Doble | $95 |
| | Hawaiana | $85 |
| | Con Tocino | $99 |
| | De Pollo | $89 |
| Combos (hamburguesa + papas + refresco) | Combo Sencilla | $110 |
| | Combo Doble | $140 |
| | Combo Hawaiana | $130 |
| | Combo Tocino | $145 |
| Papas | Papas a la francesa | $40 |
| Bebidas | Refresco / Agua de sabor | $28 |

**Extras:** piña +$10 · queso +$12 · tocino +$18

---

## Requerimientos

### Requerimientos funcionales

| ID | Requerimiento | Descripción | Prioridad |
|---|---|---|---|
| RF01 | Multi-negocio | Los datos de cada establecimiento (menú, órdenes, reportes y usuarios) están completamente aislados por negocio | Alta |
| RF02 | Dos roles | Solo existen Administrador (caja/gestión) y Cocinero (KDS) | Alta |
| RF03 | Alta de negocio y acceso | Registro del negocio con cuenta de Administrador y PIN para el Cocinero; el login redirige a la pantalla de cada rol | Alta |
| RF04 | Clientes anónimos | No se piden ni guardan datos personales ni facturas | Alta |
| RF05 | Catálogo | El Administrador crea, edita y elimina productos con nombre, descripción, precio, foto y extras | Alta |
| RF06 | Personalización del pedido | Botones táctiles para elegir cantidad, extras y opciones (sin cebolla, término, con hielo…) | Alta |
| RF07 | Sin pago no hay cocina | La orden no se envía ni se muestra al Cocinero hasta que el cobro esté confirmado | Alta |
| RF08 | Tres formas de pago | Efectivo, transferencia o tarjeta; se registra el método sin integrar bancos | Alta |
| RF09 | Comer aquí / Para llevar | Cada pedido se marca y se muestra de forma destacada al Administrador y al Cocinero | Alta |
| RF10 | Folio consecutivo | Número de orden diario automático con hora exacta, atendido en orden de llegada | Alta |
| RF11 | Cola de cocina en tiempo real | La orden pagada aparece de inmediato con folio, productos, variantes y modalidad | Alta |
| RF12 | Orden lista y entrega | El Cocinero marca "Lista" y el Administrador la entrega y marca "Entregada" | Alta |
| RF13 | Ticket digital opcional | Resumen del pedido para compartir por WhatsApp o correo, sin guardar contactos | Baja |
| RF14 | Tablero en vivo | Todas las órdenes del día con su estado y posición en la fila | Alta |
| RF15 | Corte de caja diario | Ventas del día en efectivo, transferencia y tarjeta, más el total | Alta |
| RF16 | Analítica de ventas | Producto más y menos vendido por periodo o día de la semana, útil para comprar insumos | Media |
| RF17 | Cocina sin información financiera | El Cocinero nunca ve montos, cortes ni reportes | Alta |

### Requerimientos no funcionales

| ID | Requerimiento | Descripción | Categoría |
|---|---|---|---|
| RNF01 | Multiplataforma móvil | Funciona en celulares y tablets Android con diseño adaptable | Portabilidad |
| RNF02 | Tiempo real | Caja y cocina se sincronizan en menos de 2 segundos mediante la nube | Rendimiento |
| RNF03 | Uso táctil rápido | Botones grandes y pocos toques para tomar pedidos en horas pico | Usabilidad |
| RNF04 | Persistencia | Todas las ventas y estados se guardan en una base de datos central | Confiabilidad |
| RNF05 | Núcleo extensible | La lógica del negocio está separada de la interfaz y de Firebase, para adaptarla a otros giros | Mantenibilidad |

### Reglas de negocio y alcance

| Regla | Descripción |
|---|---|
| **Sin pago no hay cocina** | Ningún pedido pasa a preparación sin haberse cobrado completo |
| **Sin cancelaciones ni reembolsos** | Una vez cobrado y enviado a cocina, cualquier caso excepcional se resuelve directamente en caja |
| **Sin inventario automático** | No se descuentan ingredientes ni se bloquean productos; la compra de insumos se apoya en los reportes de ventas |
| **Sin integraciones bancarias** | Los cobros con tarjeta y transferencia se validan fuera de la app y solo se registran |
| **Sin facturación** | No se guardan datos fiscales de clientes ni se emiten facturas electrónicas |

---

## Descargar y ejecutar el proyecto

### Requisitos

- [Android Studio](https://developer.android.com/studio) (versión reciente, con JDK 17 incluido)
- [Git](https://git-scm.com/downloads) (solo si vas a clonar con comandos)
- Una cuenta de Google para usar Firebase (gratis)
- Un celular Android con depuración USB, o el emulador de Android Studio

### 1. Descargar el proyecto desde GitHub

**Opción A: con Git**

```bash
git clone https://github.com/MarLM145/MuuBurgers.git
```

**Opción B: sin Git**

1. En la página del repositorio pulsa el botón verde **Code**.
2. Elige **Download ZIP** y descomprímelo.

> Guarda la carpeta en una ruta **sin acentos ni caracteres especiales** (por ejemplo `D:\app_movil\MuuBurgers`). Si no, Android Studio fallará en Windows.

### 2. Abrir en Android Studio

1. **File > Open** y selecciona la carpeta del proyecto (la que contiene `settings.gradle.kts`).
2. Pulsa **Trust Project** y espera a que Gradle descargue las dependencias (la primera vez tarda varios minutos y necesita internet).

### 3. Configurar Firebase

El proyecto necesita tu propia cuenta de Firebase para guardar los datos:

1. Entra a [console.firebase.google.com](https://console.firebase.google.com) y **crea un proyecto** (Analytics es opcional).
2. Dentro del proyecto pulsa el ícono de **Android** para agregar una app. En el nombre del paquete escribe exactamente `com.bitepos.app`.
3. Descarga el archivo **`google-services.json`** y cópialo dentro de la carpeta `app/` del proyecto, junto a `app/build.gradle.kts`. *(Este archivo no se sube a GitHub porque es privado de cada proyecto.)*
4. En **Authentication > Comenzar > Método de acceso**, activa **Correo electrónico/contraseña**.
5. En **Firestore Database > Crear base de datos**, elige modo producción.
6. En la pestaña **Reglas** de Firestore borra lo que haya, pega el contenido del archivo `firestore.rules` del proyecto y pulsa **Publicar**.

### 4. Ejecutar

1. Sincroniza Gradle (**File > Sync Project with Gradle Files**).
2. Elige un dispositivo (emulador o celular por USB) y pulsa el botón verde **Run**.

### 5. Usar la app

1. En la pantalla de inicio pulsa **Registrar mi negocio** y escribe el nombre (por ejemplo "Muuu-Burgers"), un correo, una contraseña (mínimo 6 caracteres) y un **PIN de 4 dígitos** para el cocinero.
2. La app te muestra el **código del negocio**. Anótalo: el Cocinero lo necesita para entrar.
3. El menú con fotos ya aparece cargado en la pestaña **Pedido**.
4. Para ver los dos roles al mismo tiempo, abre la app en **dos dispositivos**: en uno entra como Administrador y en el otro como Cocinero (código + PIN). Cobra un pedido y míralo aparecer en la cocina.

---

## Estructura del proyecto

```
MuuBurgers/
├── firestore.rules                  Reglas de seguridad de la base de datos
├── app/
│   ├── google-services.json        Tu configuración de Firebase (no se sube)
│   └── src/main/
│       ├── assets/menu/            Fotos de los productos
│       ├── res/                    Logo, ícono y tema
│       └── kotlin/com/bitepos/app/
│           ├── domain/             Reglas del negocio puras (sin Android ni Firebase)
│           ├── data/               Conexión con Firebase (Firestore y Authentication)
│           └── ui/                 Pantallas con Jetpack Compose y ViewModels
└── README.md
```

La carpeta `domain` contiene la lógica central (pedidos, pagos, estados y reportes) separada de la interfaz y de Firebase. Así el sistema puede adaptarse a otro tipo de restaurante cambiando solo el catálogo y la vista.

## Notas

- El paquete interno de la app es `com.bitepos.app`; es solo un identificador técnico y no se muestra al usuario.
- El PIN del cocinero se define al registrar el negocio.
- Cobrar un pedido requiere conexión a internet; el resto de la app guarda una copia local.
- Las fotos se guardan reducidas dentro de la base de datos, sin necesitar Firebase Storage.
- Proyecto escolar.
