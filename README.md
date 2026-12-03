# Club Master Martini - Aplicación Móvil de Capacitación Técnica y Relacionamiento B2B 
**Socio Formador:** Master Martini Chile SPA (Unigrà)  

---

## Descripción del Proyecto

Aplicación móvil nativa en **Android (Kotlin + Jetpack Compose Material 3)** diseñada para conectar a panaderos, pasteleros, chocolateros y profesionales gastronómicos con contenidos técnicos de alto valor y con el catálogo oficial de insumos de **Master Martini Chile SPA** (Caravella, Decor Up, Máster Melange, FiorFiore, Ariba).

La aplicación resuelve de forma concreta la necesidad del socio formador de:
1. Brindar **capacitaciones técnicas gratuitas** a clientes y prospectos mediante lecciones audiovisuales paso a paso.
2. Segmentar a los clientes según su **tipo de negocio** (Panadería y Pastelería, Chocolatería, Gelatería, Food Service, Retail), alineado a las categorías de mastermartini.cl.
3. Abrir **oportunidades comerciales reales** mediante la solicitud directa de muestras gratuitas de insumos desde cada video técnico.
4. Adaptarse a las particularidades de uso en cocinas y obradores, garantizando accesibilidad para **usuarios mayores de 50 años** (letra grande, alto contraste, áreas táctiles amplias).

---

## Requerimientos Evaluación 2 Implementados

| Requerimiento | Archivo / Componente | Descripción |
| :--- | :--- | :--- |
| **1. Login** | `ui.screens.LoginScreen.kt` | Autenticación con email/contraseña, validaciones en tiempo real, opción "Recordarme" con persistencia local y **3 accesos rápidos Demo** (Pastelería, Chocolatería, Panadería) para prueba inmediata del evaluador. |
| **2. Pantalla de Registro** | `ui.screens.RegisterScreen.kt` | Onboarding completo que captura datos personales, RUT comercial, dirección de despacho, segmentación por rubro gastronómico, tamaño de negocio, encuesta de intereses y switch de accesibilidad. |
| **3. Menú Principal (Home)** | `ui.screens.HomeScreen.kt` | Header personalizado con insignia del rubro, barra de búsqueda en tiempo real, carrusel "Recomendado para tu Negocio", filtros por línea de producto, tarjetas con duración, dificultad, chef e insumos asociados, y bottom navigation bar. |
| **4. Visualización de Video** | `ui.screens.VideoDetailScreen.kt` | Miniatura oficial con botón de play que carga el reproductor embebido de YouTube (videos reales del canal @mastermartinichile), tips técnicos del chef, lista de insumos Master Martini requeridos con SKU, descarga de ficha técnica PDF y modal comercial para **Solicitar Muestra Gratuita**. |
| **5. Perfil de Usuario** | `ui.screens.ProfileScreen.kt` | Tarjeta de identificación con RUT de empresa verificado, métricas de actividad (cursos vistos, muestras pedidas, favoritos), historial de muestras solicitadas con estado de despacho, edición de datos y **Modo Lectura Aumentada (Senior / Taller)**. |
| **Catálogo de Insumos** | `ui.screens.ProductCatalogScreen.kt` | Pestaña dedicada con todos los insumos Master Martini (Caravella, Decor Up, FiorFiore, Máster), especificaciones y solicitud de muestras. |
| **Favoritos / Guardados** | `ui.screens.SavedLessonsScreen.kt` | Pestaña para acceder rápidamente a las recetas guardadas sin necesidad de buscarlas de nuevo. |

---

## Identidad visual y contenido

- **Pantallas nuevas:** Splash, Login con hero fotográfico y acceso rápido por rubro, Home con saludo y lección destacada, y **Vista Marketing** (Perfil > "Ver panel de marketing") con leads por rubro, muestras por estado y videos más vistos. Sus cifras son de demostración y la pantalla lo avisa.
- **Foto del login:** fotografía de Unsplash (licencia Unsplash, uso libre), incluida en `res/drawable-nodpi/login_hero.jpg`. Reemplazable por una foto propia de producto.
- **Íconos de rubro:** set Tabler Icons (licencia MIT), convertidos a `res/drawable/ic_biz_*.xml`: pan, pastel, chocolate, helado, gorro de chef y tienda.
- **Logo:** PNG del sitio escalado 4x (única versión disponible). Reemplazar por SVG o PNG en alta resolución cuando Master Martini lo entregue (`res/drawable-nodpi/logo_master_martini.png`).

- **Paleta:** verde `#004D42` (base), mostaza `#C1A01D` (medido del logo) (acento único) y verde claro `#65BC7B` solo para estados. Tomada del logo y del sitio mastermartini.cl. Tema claro fijo, alto contraste.
- **Tipografía:** Roboto (la del sitio). El **Modo Lectura Aumentada** escala todo el texto 25%.
- **Videos:** 10 lecciones con ID y miniatura reales del canal oficial de YouTube. Descripciones, tips, dificultad, insumos y SKU son **datos de ejemplo**. La duración se muestra solo si se conoce.
- **Pendiente de autorización:** el uso de logo y videos del socio formador debe quedar registrado como "depurado y autorizado" según el caso. La app no incluye el archivo del logo. Tono sobrio y corporativo: sin recursos folclóricos ni adornos de bandera.
- **Por validar con el socio:** líneas Ariba, Decor Up, FiorFiore y Mirall (vienen del informe, no del canal).

## Credenciales de Prueba (Demo Rápida)

Para comodidad del docente o evaluador, la pantalla de Login incluye botones de 1 toque para autocompletar credenciales:

1. **Pastelería:** `pasteleria@mastermartini.cl` / Clave: `123456`  
   *(Pastelería y Café La Fontana · Foco: Cremas Decor Up, Glaseados Mirall)*
2. **Chocolatería:** `chocolateria@mastermartini.cl` / Clave: `123456`  
   *(Chocolates Cacao Real · Foco: Discos Caravella Cover Dark, Ariba 60%)*
3. **Panadería:** `panaderia@mastermartini.cl` / Clave: `123456`  
   *(Panadería San Jorge · Modo senior activado · Foco: Margarinas Máster Melange)*

*Nota: El login y registro se validan y persisten directamente contra el microservicio `ms-usuarios` y su base de datos MySQL en AWS.*
---

## Arquitectura del Sistema

El sistema implementa una arquitectura de **microservicios con patrón Database per Service**, contenerizada con **Docker** y expuesta mediante un **API Gateway (Nginx)** con IP Elástica fija en AWS.

```text
[ App Android (Kotlin + Retrofit) ]
                │
                │ HTTP (Puerto 80)
                ▼
┌───────────────────────────────────────────────────────────┐
│  EC2-1 (Elastic IP: 54.90.29.253)                         │
│  ┌─────────────────┐                                      │
│  │  Nginx Gateway  │                                      │
│  └────┬───┬───┬────┘                                      │
│       │   │   │                                           │
│       ▼   │   │                                           │
│  [ms-usuarios] ──► MySQL 8.4 (usuarios_db)                │
└───────────┼───┼───────────────────────────────────────────┘
            │   │
            │   │ Red privada VPC (172.31.x.x)
            ▼   │
┌───────────────────────────────────────┐
│  EC2-2 (IP privada: 172.31.29.249)    │
│  [ms-catalogo] ──► MySQL 8.4 (catalogo_db)
└───────────────────────────────────────┘
                │
                ▼
┌───────────────────────────────────────┐
│  EC2-3 (IP privada: 172.31.19.80)     │
│  [ms-pedidos]  ──► MySQL 8.4 (pedidos_db)
└───────────────────────────────────────┘
```

### Infraestructura en AWS

| Instancia | IP | Servicios | Base de Datos (Docker) |
| :--- | :--- | :--- | :--- |
| **EC2-1** | `54.90.29.253` (Elastic IP) | Nginx (Reverse Proxy) + `ms-usuarios` | MySQL 8.4 (`usuarios_db`: `usuario`, `negocio`, `reset_codigo`) |
| **EC2-2** | `172.31.29.249` (Privada) | `ms-catalogo` | MySQL 8.4 (`catalogo_db`) |
| **EC2-3** | `172.31.19.80` (Privada) | `ms-pedidos` | MySQL 8.4 (`pedidos_db`) |

* **Seguridad de BD:** Los contenedores MySQL exponen el puerto `3306` únicamente en `127.0.0.1` dentro de cada instancia (no accesibles desde internet).
* **Migraciones:** Esquemas gestionados con **Flyway** (`flyway_schema_history`).
* **Alta disponibilidad local:** Contenedores configurados con `restart: unless-stopped` para levantarse automáticamente al iniciar las instancias EC2.

---

## Endpoints Principales (API Gateway)

**Base URL:** `http://54.90.29.253`

| Microservicio | Ruta Base | Descripción |
| :--- | :--- | :--- |
| **Usuarios** | `/usuarios/` | Registro de usuarios, inicio de sesión, gestión de perfil, negocio y recuperación de clave. |
| **Catálogo** | `/catalogo/insumos` | Consulta y listado de insumos y productos disponibles en el catálogo. |
| **Pedidos** | `/pedidos/` | Creación y seguimiento de pedidos y solicitudes de muestras. |

### Verificación rápida de servicios (`curl`)

```bash
curl http://54.90.29.253/usuarios/
curl http://54.90.29.253/catalogo/insumos
curl http://54.90.29.253/pedidos/
```

---

## Stack Tecnológico

* **Aplicación Móvil:** Kotlin, Android Studio, Gradle (Kotlin DSL).
* **Consumo de APIs:** Retrofit, Gson, `SessionStore` para manejo de sesión y `network_security_config.xml` configurado para tráfico HTTP hacia la IP elástica de AWS.
* **Backend:** Java, Spring Boot, Spring Data JPA, Flyway.
* **Infraestructura:** AWS EC2 (Ubuntu), Docker, Docker Compose, Nginx, MySQL 8.4.
* **Pruebas Unitarias:** JUnit 4 (`app/src/test/java/com/example/mastermartini/`).

---

## Pruebas Unitarias

El proyecto incluye una suite de pruebas unitarias que validan inicio de sesión, registro, cierre de sesión, solicitud de muestras, tipos de negocio, favoritos, búsqueda por voz y foto de perfil (`DiezPruebasUnitariasTest.kt`, entre otras).

Para ejecutarlas desde la terminal:

```bash
./gradlew test
```

---

## Compilación y Generación de APK Firmado (Release)

1. Clonar el repositorio:
   ```bash
git clone https://github.com/solosiss/Club-master-martini.git
   ```
2. Abrir el proyecto en **Android Studio** y sincronizar Gradle.
3. Verificar que las instancias EC2 en AWS estén iniciadas.
4. Para generar el APK firmado en modo `release`:
    * Ir a **Build → Generate Signed App Bundle / APK → APK**.
    * Seleccionar el archivo Keystore (`.jks`), variante **`release`** y compilar.
    * El artefacto generado queda en `app/release/app-release.apk`.

---

## Repositorios y Entrega

* **Repositorio Aplicación Android:** https://github.com/solosiss/Club-master-martini
* **Repositorio Backend (Microservicios):** https://github.com/solosiss/mastermartini-backend.git
* **Integrantes:** Pedro Tomé, Alejandro Izquierdo y Tomas Salas
