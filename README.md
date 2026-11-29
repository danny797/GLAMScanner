<div align="center">

<img src="docs/logo.jpg" alt="GLAMScanner Logo" width="160" style="border-radius: 28px; box-shadow: 0 8px 24px rgba(0,0,0,0.15);" />

# 🏛️ GLAMScanner
### *Del cajón del museo a los datos abiertos*

**Solución Móvil Integral para la Digitalización Patrimonial, Fichaje Museográfico Estructurado y Publicación Directa en Wikimedia Commons & Wikidata**


[![Hackathon](https://img.shields.io/badge/CoAfina%202026-Reto%206%20CLISI-1B4965?style=for-the-badge&logo=wikimedia-commons&logoColor=white)](https://laconga.redclara.net/hackathon/#about)
[![YouTube Video](https://img.shields.io/badge/YouTube-Video%20Demo-FF0000?style=for-the-badge&logo=youtube&logoColor=white)](https://youtu.be/YGx8itwfh7o)
[![Android](https://img.shields.io/badge/Android-14%2B%20(API%2026%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Licencia](https://img.shields.io/badge/Licencia-CC--BY%204.0-B07D3A?style=for-the-badge&logo=creative-commons&logoColor=white)](LICENSE)

---

### 🎬 Video Demostrativo Oficial (YouTube)

[![Ver Video Demostrativo en YouTube](docs/youtube_thumbnail.png)](https://youtu.be/YGx8itwfh7o)

> 📺 **Enlace directo:** [https://youtu.be/YGx8itwfh7o](https://youtu.be/YGx8itwfh7o)  
> *Duración: 5:00 min • Licencia: Creative Commons Attribution (CC-BY 4.0) • Demostración en vivo en dispositivo Android, arquitectura y sustentación del proyecto.*

</div>

---

## Tabla de Contenidos
- [Pruébalo en Vivo — Guía Rápida de uso](#pruébalo-en-vivo--guía-rápida-de-uso)
- [1. El Problema & Justificación (Acercamiento Solución)](#1-el-problema--justificación-acercamiento-solución)
- [2. ¿Qué es GLAMScanner?](#2-qué-es-glamscanner)
- [3. Funcionalidades Principales (Funcionalidad y Diseño)](#3-funcionalidades-principales-funcionalidad-y-diseño)
- [4. Creatividad e Innovación](#4-creatividad-e-innovación)
- [5. Arquitectura y Stack Tecnológico](#5-arquitectura-y-stack-tecnológico)
- [6. Guía de Instalación del APK y Permisos para el Usuario](#6-guía-de-instalación-del-apk-y-permisos-para-el-usuario)
- [7. Guía de Compilación (Android Studio)](#7-guía-de-compilación-android-studio)
- [8. Equipo de Desarrollo](#8-equipo-de-desarrollo)
- [9. Licencia](#9-licencia)

---

## Pruébalo en Vivo — Guía Rápida de uso

> **Para el usuario:** GLAMScanner es una solución 100% funcional y táctil lista para ser probada en cualquier teléfono Android. No requiere registros externos, configuraciones complejas ni servidores en la nube.

<div align="center">

### Descarga Directa del Instalador (Release Oficial v1.2.1)
[![Descargar APK](https://img.shields.io/badge/Descargar%20APK%20Release-v1.2.1%20(22.5%20MB)-22C55E?style=for-the-badge&logo=android&logoColor=white)](https://github.com/danny797/GLAMScanner/releases/latest/download/app-release.apk)

*Compilado optimizado y firmado para producción, compatible con Android 8.0 / API 26 o superior.*  
📖 *¿Primera vez instalando un APK? Consulta los [pasos de instalación y permisos en Android](#6-guía-de-instalación-del-apk-y-permisos-para-el-usuario).*

</div>

---

### El Flujo Central de GLAMScanner: Del Cajón a los Datos Abiertos en 3 Pasos
*(El objetivo principal del Reto 6: digitalizar, fichar y publicar con un solo toque)*

#### 1️⃣ Escanear y Capturar (Pestaña «Digitalizar»)
* **Lienzos y Documentos (2D):** Abre la cámara documental y enfoca cualquier cuadro o documento. El algoritmo detecta automáticamente los cuatro vértices del marco, corrige la perspectiva trapezoidal y elimina sombras de sala.
* **Esculturas y Cerámicas (360°):** Activa el estudio multivista. El sensor de nivel en pantalla te asiste para mantener constante la inclinación de la regla de los 45° mientras registras la secuencia orbital de ángulos.

#### 2️⃣ Fichar con Ontología Semántica (Wikidata)
* La app estructura el expediente técnico museográfico oficial (Título, Autor/Cultura, Datación, Técnica, Dimensiones, Institución custodia y Licencia abierta).
* **Reconciliación con Wikidata:** Vincula la pieza con identificadores universales (`Qxxxxxxx`), transformando una simple foto en conocimiento libre enlazado con la red semántica mundial.

#### 3️⃣ Publicar en Wikimedia Commons con 1 Toque (¡La Magia!)
* Toca el botón de **Subir a Wikimedia** (ícono de nube en cualquier tarjeta o en la edición).
* La app se comunica directamente con la API REST de MediaWiki mediante tu Bot Password. Genera en tiempo real la plantilla oficial **`{{Artwork}}`** con metadatos estructurados y categorías libres (`[[Category:Art of Venezuela]]`, etc.), publicando el archivo sin intermediarios.
* **¿Quieres ver el código antes de subir?** Toca el botón de wikitexto **`</>`** en cualquier obra para inspeccionar el Wikitexto estructurado generado al vuelo.
* **¿Estás en un depósito sin internet?** Puedes sincronizar en cualquier momento o ir a la pestaña **Exportar** y descarga el expediente institucional completo en un paquete **ZIP** (imágenes originales + CSV + JSON de metadatos).

---

### Otras Experiencias Interactivas para Jugar en la App

#### 4️⃣ Explora la Fotografía 360° Multivista (Sin mallas sintéticas)
* En el Catálogo, toca la obra **«Estatua del Atleta Victorioso»**.
* En lugar de modelos 3D sintéticos o polígonos deformados, GLAMScanner adopta el estándar de museos virtuales: **secuencia fotográfica orbital real en alta definición**.
* **Arrastra tu dedo horizontalmente** para rotar la escultura con suavidad en 360°, **pellizca con dos dedos** para hacer zoom en la pátina del bronce y toca **Play ▶️** para activar el giro continuo sobre el pedestal de museo.

#### 5️⃣ Genera una Cédula de Sala con Código QR
* En cualquier obra del catálogo, toca el botón con el ícono de **Código QR**.
* Se genera al instante una etiqueta museográfica formal para sala física con el logo institucional y un código QR que lleva a los visitantes directo al expediente abierto.

#### 6️⃣ Ajustes Institucionales, Tutorial de Bot y Actualizador
* Toca el ícono de **Ajustes** ⚙️ en la esquina superior derecha:
  * **Valores Predeterminados:** Configura tu museo custodio, procedencia y licencia por defecto para que se autocompleten en cada nuevo escaneo.
  * **Tutorial de Bot Token:** Toca *"¿Cómo crear tu contraseña de Bot?"* para ver la guía ilustrada paso a paso que enseña a cualquier curador a obtener sus credenciales seguras de Wikimedia en 1 minuto.
  * **In-App Updater:** Toca *"Comprobar actualizaciones"* para ver cómo la app se comunica en vivo con la API de GitHub Releases y detecta nuevas versiones.

#### 7️⃣ Tour Interactivo Spotlight
* Al abrir la app (o desde Ajustes $\rightarrow$ *"Ver Tour"*), un halo de luz pulsante recorta e ilumina los botones reales en pantalla para aprender haciendo.

#### 8️⃣ Explorador de Museos Abiertos (The Met & Wikimedia)
* En la pestaña **Explorar**, busca obras patrimoniales en vivo desde repositorios abiertos mundiales e impórtalas a tu catálogo en modo solo lectura con un toque.

---

## 1. El Problema & Justificación (Acercamiento Solución)

En Venezuela y en gran parte de América Latina, las instituciones **GLAM** (*Galerías, Bibliotecas, Archivos y Museos*) enfrentan una encrucijada crítica: **más del 80% del acervo patrimonial permanece confinado en depósitos, bóvedas y cajones de reserva técnica**, invisible para la ciudadanía y excluido de los ecosistemas globales de conocimiento abierto.

### Las Barreras Tradicionales:
1. **Costos de Equipamiento:** La digitalización institucional suele requerir escáneres planetarios, cámaras de medio formato e iluminación especializada de miles de dólares, inaccesibles para museos públicos regionales.
2. **Formatos Cerrados y Desconexión de Datos:** Cuando se toman fotografías, estas quedan dispersas en discos duros locales sin metadatos normalizados (Dublin Core / Europeana Data Model) ni vinculación a identificadores de autoridad como **Wikidata**.
3. **Brecha Tecnológica en Sala:** Los visitantes de museos interactúan con cédulas de papel estáticas sin acceso al expediente técnico, vistas 360° o modelos tridimensionales interactivos.

### La Respuesta de GLAMScanner:
**Democratizar la preservación cultural.** Convertimos cualquier teléfono inteligente Android en una **estación de digitalización museográfica portátil y autónoma**, permitiendo al personal de museos, curadores e investigadores escanear lienzos, documentos y esculturas, estructurar su ficha técnica bajo estándares internacionales y **subirlos directamente a Wikimedia Commons con un solo toque**.

---

## 2. ¿Qué es GLAMScanner?

**GLAMScanner** es una aplicación nativa para Android desarrollada en **Kotlin** y **Jetpack Compose (Material You)**, diseñada específicamente para el **Reto 6 del Hackathon CoAfina 2026: «Del cajón del museo a los datos abiertos»**. 

Combina escaneo documental de alta precisión, fotografía interactiva 360° (multivista para objetos tridimensionales), reconciliación ontológica con Wikidata y comunicación directa con la API de MediaWiki para cerrar la brecha entre el almacenamiento físico y el conocimiento libre mundial.

<div align="center">
  <img src="docs/screenshots/catalog_view.png" width="23%" alt="Catálogo Patrimonial" style="border-radius: 14px; box-shadow: 0 4px 14px rgba(0,0,0,0.12);" />
  &nbsp;
  <img src="docs/screenshots/tour_spotlight.png" width="23%" alt="Tour Interactivo Spotlight" style="border-radius: 14px; box-shadow: 0 4px 14px rgba(0,0,0,0.12);" />
  &nbsp;
  <img src="docs/screenshots/viewer_3d.png" width="23%" alt="Visor 360° Interactivo" style="border-radius: 14px; box-shadow: 0 4px 14px rgba(0,0,0,0.12);" />
  &nbsp;
  <img src="docs/screenshots/museum_label_qr.png" width="23%" alt="Cédula de Sala con QR" style="border-radius: 14px; box-shadow: 0 4px 14px rgba(0,0,0,0.12);" />
</div>

---

## 3. Funcionalidades Principales (Funcionalidad y Diseño)

### 1. Digitalización 2D Inteligente (Lienzos, Documentos y Planos)
* **Detección Automática de Bordes:** Reconocimiento de los cuatro vértices del marco o documento mediante **Google ML Kit Document Scanner**.
* **Corrección de Perspectiva y Sombras:** Enderezamiento trapezoidal automático y eliminación de brillos o sombras generadas por la iluminación de sala.
* **Procesamiento Local Seguro:** Todo el escaneo se procesa en el dispositivo sin enviar imágenes preliminares a servidores externos.

### 2. Preservación 3D y Fotogrametría (Esculturas, Cerámicas y Arqueología)
* **Captura Multivista 360°:** Flujo guiado para fotografiar objetos tridimensionales desde múltiples ángulos orbitales.
* **Visor 3D Interactivo Integrado:** Renderizado interactivo en tiempo real de modelos 3D (`.glb` / `.gltf`) con rotación táctil libre, zoom orbital e inspección de relieves.

### 3. Ficha Museográfica Estructurada y Metadatos Dublin Core
* Catalogación estandarizada: Título, Autor/Cultura, Datación/Época, Categoría patrimonial, Lugar de procedencia/Yacimiento, Técnica/Materiales, Dimensiones y Licenciamiento.
* **Clasificación Heurística Inteligente:** Motor de reconocimiento automático de técnicas y categorías (Cerámica, Escultura, Pintura, Orfebrería, Fotografía Histórica, Vitral, etc.).
* **Reconciliación con Wikidata:** Vinculación directa con IDs semánticos de la ontología global (`Qxxxxxxx`).

### 4. Publicación Directa en Wikimedia Commons (API MediaWiki)
* **Conexión API Nativa:** Carga de archivos mediante la API REST de Wikimedia Commons utilizando el protocolo oficial seguro de **Bot Password**.
* **Generación Automática de Wikitexto Estructurado:** Genera plantillas oficiales `{{Artwork}}` e `{{Information}}` con metadatos completos, licencias Creative Commons / Dominio Público y categorización semántica (`[[Category:Art of Venezuela]]`, etc.).
* **Actualización Incremental:** Permite actualizar únicamente los metadatos de una obra ya sincronizada sin necesidad de volver a subir el archivo gráfico.

### 5. Exportación Abierta y Preservación Local (*Offline-First*)
* **Expedientes ZIP Completos:** Descarga de archivos comprimidos con imágenes en máxima resolución, fichas técnicas en `JSON` y metadatos tabulares en `CSV` compatibles con sistemas de gestión museística.
* **Cédulas Físicas con QR:** Generación de etiquetas imprimibles para salas de museo con código QR que enlaza al expediente digital de la obra.

### 6. Modo Visitante (Escaneo Ultrarrápido de Cédulas QR)
* Botón central destacado en la barra de navegación que activa **Google Play Services Code Scanner** para leer cédulas en sala sin solicitar permisos invasivos de cámara, desplegando el expediente completo de la pieza y su modelo 3D.

### 7. Explorador de Repositorios Abiertos
* Integración viva con la API de Acceso Abierto de **The Metropolitan Museum of Art (The Met)** y **Wikimedia Commons**.
* Protección inteligente contra descargas duplicadas para piezas ya catalogadas localmente.

### 8. Tour Interactivo con Spotlight (Coach Marks en Vivo)
* **Guía interactiva sobre la interfaz real:** Atenuación de pantalla con halo de luz pulsante recortado directamente sobre los botones y pestañas para aprender haciendo.
* **Recorrido integral en 8 pasos:** Guía paso a paso a través de Catálogo, Fichas y visores, Cédulas QR, Borrado de obras de muestra, Configuración de bot Wikimedia, Pestaña Explorar, Escáner QR de sala, Digitalización 2D/3D a 45°, Exportación ZIP y Biblioteca de Ayuda.
* **Doble interacción:** El usuario puede avanzar con botones en una tarjeta flotante inteligente o tocando directamente el botón iluminado en la pantalla.

### 9. Biblioteca de Ayuda & FAQ Integrada
* **Centro de conocimiento técnico para curadores:** Consultas directas dentro de la app sobre la regla de los 45° en fotogrametría, iluminación difusa sin reflejos, configuración de Bot Passwords de Wikimedia y gestión del catálogo.

### 10. Actualizador Automático en la App (*In-App Updater*)
* **Detección continua de versiones:** Consulta la API de GitHub Releases para notificar al usuario sobre nuevas mejoras y permitir la descarga directa del APK firmado.

---

## 4. Creatividad e Innovación

* **Arquitectura Híbrida 2D / 3D:** A diferencia de escáneres genéricos, GLAMScanner comprende la diferencia museográfica entre un óleo plano y una pieza arqueológica de cerámica prehispánica, adaptando el flujo de captura según la naturaleza de la obra.
* **Filosofía Offline-First:** Diseñada para trabajar en sótanos y salas de reserva de museos donde no hay cobertura WiFi o datos móviles. El equipo cataloga localmente y sincroniza por lotes cuando hay conectividad.
* **Tutorial Paso a Paso para el Personal del Museo:** Diálogo interactivo dentro de la app que guía a cualquier persona, sin importar su nivel técnico, a obtener su contraseña de bot de Wikimedia en un minuto.

---

## 5. Arquitectura y Stack Tecnológico

```mermaid
flowchart TD
    subgraph Captura["📸 Captura y Digitalización"]
        A["ML Kit Doc Scanner 2D"]
        B["Captura Multivista 360°"]
        C["Google Code Scanner QR"]
    end

    subgraph Core["🏛️ Núcleo GLAMScanner"]
        D["Catálogo Local Offline"]
        E["Motor Heurístico de Clasificación"]
        F["Generador de Wikitexto (Plantilla Artwork)"]
        G["Visor 3D Interactivo GLB"]
    end

    subgraph Salida["🌐 Ecosistema de Datos Abiertos"]
        H["API Wikimedia Commons"]
        I["Reconciliación Wikidata"]
        J["Exportación ZIP / CSV / JSON"]
        K["The Met Open Access API"]
    end

    A --> D
    B --> D
    C --> D
    D --> E
    E --> F
    D --> G
    F --> H
    H <--> I
    D --> J
    K --> D
```

* **Lenguaje:** Kotlin 2.0.
* **Interfaz de Usuario:** Jetpack Compose con paleta de diseño patrimonial (*Azul Prusia*, *Ocre Tostado*, *Piedra Caliza*).
* **Escaneo y Códigos:** Google ML Kit Document Scanner & Barcode Scanning.
* **Red y APIs:** OkHttp 4.12, Gson, Wikimedia Commons Action API.
* **Carga de Imágenes:** Coil Compose con caché en disco y memoria.
* **Visualización 360° y 3D:** Visor Turntable nativo en Jetpack Compose & Google Model-Viewer.

---

## 6. Guía de Instalación del APK y Permisos para el Usuario

Para facilitar la prueba e instalación por parte de cualquier usuario o evaluador, el archivo ejecutable (`.apk`) está disponible para descarga directa sin necesidad de compilar código. *(Una vez instalado, puedes seguir la [Guía Rápida de Uso](#pruébalo-en-vivo--guía-rápida-de-uso) al inicio de este documento para probar el flujo de digitalización y publicación).*

### Pasos para Instalar en un Teléfono Android:
1. Descarga el archivo **`app-release.apk`** (recomendado, versión Release firmada y optimizada) o `app-debug.apk` desde la sección de [Releases de GitHub](https://github.com/danny797/GLAMScanner/releases/latest).
2. Abre el archivo descargado en tu teléfono móvil.
3. Si el sistema muestra el aviso: **«Por motivos de seguridad, tu teléfono no tiene permitido instalar apps desconocidas de esta fuente»**:
   * Toca en **Configuración / Ajustes**.
   * Activa la casilla **«Permitir desde esta fuente»**.
   *(Este es el comportamiento estándar de Android para cualquier aplicación independiente en desarrollo que no proviene de Google Play Store).*
4. Toca **Instalar** y abre **GLAMScanner**.

---

### Transparencia de Permisos Solicitados:
GLAMScanner fue construida bajo el principio de **privilegios mínimos** (*Least Privilege*):

| Permiso | Finalidad Exclusiva en GLAMScanner |
| :--- | :--- |
| `CAMERA` | Requerido exclusivamente para la captura de obras en sala, el flujo de digitalización 360° y la lectura de códigos QR. |
| `READ_MEDIA_IMAGES` / Almacenamiento | Permite importar fotografías de obras desde la galería del museo y exportar los expedientes ZIP generados. |
| `INTERNET` | Requerido únicamente para la subida de fichas a Wikimedia Commons y la consulta en vivo de repositorios abiertos. La app funciona 100% offline para escaneo y catalogación local. |

---

## 7. Guía de Compilación (Android Studio)

Si deseas inspeccionar la arquitectura, revisar las pruebas unitarias o compilar la aplicación en tu propio entorno:

### 1. Clonar el repositorio
```bash
git clone https://github.com/danny797/GLAMScanner.git
```

### 2. Abrir en Android Studio
1. Inicia **Android Studio** (versión recomendada: *Hedgehog*, *Iguana*, *Jellyfish*, *Koala*, *Ladybug* o superior con JDK 17 / 21 integrado).
2. Haz clic en **File > Open...** (Abrir proyecto).
3. Selecciona la subcarpeta **`GLAMScanner`** dentro del repositorio clonado (es la carpeta que contiene el archivo maestro `settings.gradle.kts` y el módulo `app`).
4. Espera a que Gradle finalice la indexación y sincronización de dependencias (*Kotlin 2.0, Jetpack Compose Material 3, Google ML Kit, Coil, OkHttp*).

### 3. Ejecutar pruebas unitarias
Puedes verificar la suite de pruebas automatizadas del motor de clasificación museográfica directamente desde la terminal del proyecto:
```bash
cd GLAMScanner
./gradlew testDebugUnitTest
```

### 4. Compilar y Ejecutar en Dispositivo o Emulador
* Conecta un teléfono Android (físico o emulador con Android 8.0 / API 26 o superior).
* Haz clic en el botón verde **Run ▶️** en la barra superior de Android Studio, o compila el APK con:
```bash
./gradlew assembleDebug
```
El instalador generado se ubicará en `GLAMScanner/app/build/outputs/apk/debug/app-debug.apk`.

---

## 8. Equipo de Desarrollo

Proyecto desarrollado para el **Hackathon CoAfina 2026** por:

*  **Daniel Rodríguez (UCV)**
*  **Patricia Rosales (UCV)**
*  **Yariana Orozco (LUZ)**

---

## 9. Licencia

Este proyecto y toda su documentación están licenciados bajo la licencia pública **[Creative Commons Attribution 4.0 International (CC-BY 4.0)](LICENSE)**. Eres libre de compartir, copiar, distribuir y adaptar la obra para cualquier propósito, incluso comercial, siempre que reconozcas los créditos correspondientes a los autores originales.
