# VANE - Documento Maestro de Lineamientos y Arquitectura Funcional

## 1. Planteamiento del problema
El seguimiento del progreso en el entrenamiento para hipertrofia de alta intensidad presenta una dificultad significativa cuando se intenta gestionar mediante métodos convencionales como notas físicas o aplicaciones de texto genéricas. Un practicante experimentado requiere monitorear variables críticas como el RIR (Repeticiones en Reserva), el cual indica la proximidad al fallo muscular en cada serie. Esta falta de orden dificulta la toma de decisiones informadas sobre cuándo aumentar las cargas o ajustar el volumen de trabajo.

A esto se suma que la dependencia de una conexión constante a internet puede convertirse en una fuente de interrupción durante la sesión. Las fluctuaciones en la red suelen generar tiempos de carga que rompen el ritmo del entrenamiento y desincentivan el registro inmediato de los datos, lo que compromete la precisión del seguimiento a largo plazo.

Para el usuario que se inicia, el obstáculo principal es el desconocimiento técnico. Sin una guía clara sobre qué ejercicios realizar o cómo ejecutarlos correctamente, el principiante suele caer en desequilibrios biomecánicos o en una selección aleatoria de movimientos.

Ambas vertientes convergen en una necesidad común: una herramienta que proporcione estructura biomecánica para el novato y análisis de datos de precisión para el avanzado, garantizando un funcionamiento fluido y autónomo que no dependa de factores externos de conectividad para el acceso a la información.

---

## 2. Propuesta de solución
Se propone el desarrollo de VANE, una aplicación móvil diseñada bajo un enfoque de utilidad real para el control del entrenamiento de fuerza.

La aplicación permite estructurar rutinas basadas en sistemas probados (PPL, Full Body, Arnold Split, etc.) que garantiza un equilibrio biomecánico. Además de proporcionar una librería técnica con ejercicios locales (ejercicios básicos) así como acceso a un catálogo de más de 800 ejercicios remotos, los cuales son accesibles a través de internet, estos abarcarán los grupos musculares principales (pecho, espalda, hombros, bíceps y tríceps) con descripciones y soporte gráfico que elimina la incertidumbre sobre la ejecución.

La solución centraliza el historial y ofrece una interfaz de ejecución dinámica que prioriza el registro de las marcas (peso, repeticiones, cercanía al fallo) de cada ejercicio durante la sesión y muestra referencias inmediatas de la sesión anterior para fomentar la progresión constante. Integra un sistema de análisis que transforma los datos crudos en métricas de volumen total y efectivo para evaluar el estímulo recibido.

Se consume la API de ExerciseDB para obtener los metadatos técnicos (instrucciones y biomecánica), integrándose fluidamente con la base de datos local. Esta configuración híbrida asegura que el usuario siempre tenga acceso instantáneo a la guía visual y a sus registros, operando de manera offline-first para garantizar el rendimiento.

---

## 3. Stack Tecnológico
* **Lenguaje de programación:** Kotlin, aprovechando sus capacidades de seguridad de nulos y concisión para el desarrollo nativo en Android.

* **Framework de interfaz:** Jetpack Compose, utilizando un paradigma declarativo para construir una UI moderna y fluida bajo los lineamientos de Material Design 3.

* **Base de datos local:** Room Persistence Library, que actúa como una capa de abstracción sobre SQLite. Esta permite una arquitectura offline-first, garantizando que el usuario pueda registrar sus series en entornos sin conexión con persistencia inmediata de datos.

* **Backend y Sincronización:** Uso de Firebase como Backend as a Service (BaaS).
    * **Firebase Authentication:** Gestión de la identidad y seguridad de las cuentas de usuario.
    * **Cloud Firestore:** Sincronización en la nube de los datos locales de Room para respaldo y recuperación entre dispositivos.

* **API Externa:** Se utiliza ExerciseDB (mediante Ktor y OkHttp) como fuente para la obtención remota de nuevos ejercicios. Los metadatos obtenidos se guardan en Room para enriquecer la biblioteca local de la app a elección del usuario.

* **Control de versiones:** GitHub bajo el flujo de trabajo Gitflow, separando el desarrollo de nuevas funcionalidades de la versión estable del proyecto.

---

## 4. Arquitectura de Software y Patrones de Diseño
Para garantizar la escalabilidad, mantenibilidad y el cumplimiento de los estándares de desarrollo oficiales de Google, Overload se rige bajo una arquitectura limpia y modular fundamentada en los siguientes pilares:

### 4.1. Patrón Arquitectónico de UI: MVVM (Model-View-ViewModel)
La capa de presentación está estrictamente separada de la lógica de negocio y de los datos:
* **View (Compose):** Se limita exclusivamente a renderizar la interfaz de usuario de forma reactiva a partir de un estado estructurado. No maneja lógica interna ni persistencia.
* **ViewModel:** Actúa como el puente del flujo de datos. Conserva el estado de la pantalla frente a cambios de configuración, expone dicho estado y delega los eventos del usuario hacia las capas de dominio correspondientes.
* **Model:** Compuesto por las entidades puras del negocio y la definición de las estructuras de datos.

### 4.2. Capa de Datos: Patrón Repository (Single Source of Truth)
Toda interacción con orígenes de datos se realiza a través de Repositorios específicos. Las pantallas nunca consumen Room o Ktor de forma directa. El repositorio abstrae el origen físico de la información y centraliza las reglas de la arquitectura *offline-first*, coordinando de manera transparente la base de datos local (Room), las peticiones HTTP remotas (Ktor) y la sincronización con el BaaS (Firebase).

### 4.3. Gestión de Estado: Patrón UI State
Cada pantalla expone un único flujo de estado inmutable (representado mediante `StateFlow` en Kotlin y consumido mediante `collectAsState()` en Compose). Este objeto de estado (`ScreenUiState`) es una clase de datos estricta que encapsula de forma segura los diferentes estados generales o realidades posibles de la interfaz, ej. `Loading`, `Error`, `refresh`. Esto elimina estados inconsistentes en la UI.

### 4.4. Navegación: Jetpack Navigation 3
Se adopta de forma estricta el nuevo estándar nativo de **Navigation 3**. El flujo de navegación se gestiona de manera declarativa y con tipado seguro (*type-safe*), abstrayendo la pila de pantallas mediante destinos basados en objetos de configuración de Kotlin. Queda prohibido el uso de strings desestructurados como rutas (propios de Navigation 2.x), asegurando la validación del grafo de pantallas en tiempo de compilación.

### 4.5. Estructura Organizacional de Paquetes
El código fuente dentro del paquete principal (`com.pdm.vane`) se organiza rigurosamente bajo el principio de responsabilidad única. La estructura base de paquetes es:
* `data/`: Contiene los archivos locales y remotos de persistencia. Aloja sub paquetes para `local/` (tablas y DAO de Room), `remote/` (clientes de Ktor y llamadas a la API de ExerciseDB) y `repositories/` (las implementaciones del patrón repositorio).
* `domain/`: Contiene los modelos de negocio puros, clases de datos centrales de entrenamiento y las abstracciones del repositorio.
* `ui/`: Aloja toda la experiencia visual. Se subdivide en:
  * `screens/`: Funciones Composables organizadas por módulo (Acceso, Configuración, Entrenamiento, Análisis) con su respectivo ViewModel, encargado de emitir el UI State para cada pantalla.
  * `routes/`: Clases de configuración y definición del grafo de navegación nativo de Navigation 3.
  * `theme/`: Archivos de configuración del sistema de diseño (Colores, Tipografías y Formas de Material Design 3).

---

## 5. Patrones de Navegación y Experiencia de Usuario (UX)
Para soportar los flujos no lineales del usuario real (abandonar una pantalla, consultar información en medio de un descanso, o gestionar múltiples bloques de entrenamiento), la aplicación utiliza un esquema de navegación basado en **Destinos de Nivel Superior (Top-Level Destinations)** integrados en un `NavigationBar` (Bottom Navigation) de Material Design 3.

### 5.1. Grafo Principal (Top-Level Destinations)
El menú inferior actúa como el ancla de la aplicación, dividiéndola en cuatro pilares accesibles en cualquier momento:

| Nombre         | Destino                        | Filosofía                                                     |
|:---------------|:-------------------------------|:--------------------------------------------------------------|
| **Taller**     | Dashboard (Lobby/Ejecución)    | El lugar de la ejecución diaria.                              |
| **Biblioteca** | Exercise Library (Exploración) | El lugar para indagar, curiosear y aprender sobre ejercicios. |
| **Codex**      | Historial                      | El registro cronológico de los entrenamientos.                |
| **Análisis**   | Métricas                       | Gráficos sobre el estímulo y el progreso.                     |


### 5.2. Flujo de Configuración (El Plano)
El **Routine Builder** (selección de Split, organización de días y asignación de ejercicios) NO está en la barra inferior, ya que no es un TLD. Se accede **desde el Taller (Dashboard)** mediante un botón o icono específico.

* **Ubicación:** En el Dashboard.
* **Flujo:**
  1. Usuario en el **Taller** → pulsa **"Editar Plan"**.
  2. Navega a la pantalla de **Configuración de Rutina** (que incluye Split, días, etc.).
  3. Dentro de esta pantalla, para añadir ejercicios a un día específico, se abre la **Biblioteca en "Modo Selección"** (con checkboxes para añadir/eliminar).
  4. Al guardar, vuelve al **Taller** con la nueva rutina cargada.

### 5.3. La Biblioteca: Dos modos de uso
La misma pantalla de Biblioteca tiene dos comportamientos según cómo se acceda:

| Modo            | Acceso                                                  | Comportamiento                                                                                                                                                                                               |
|:----------------|:--------------------------------------------------------|:-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Exploración** | Desde la BottomNav                                      | Navegación libre. Buscador, filtros, y al pulsar un ejercicio se abre un **Modal de Detalle o pantalla específica** (con GIF, descripción, músculos). No hay opción de añadir a rutina.                      |
| **Selección**   | Desde el Routine Builder (al añadir ejercicio a un día) | La misma interfaz, pero cada tarjeta tiene un **checkbox** o un botón de **"+ Añadir"**. Al seleccionar, se añade al día correspondiente y se cierra la pantalla (o se queda abierta para seguir añadiendo). |


### 5.4. Manejo de Casos de Uso y Flexibilidad
* **Libertad de Ejecución (Selección Dinámica):** La aplicación no impone rutas estrictas ni bloquea al usuario si altera su cronograma. Aunque un sistema "dicte" un orden (ej. Push -> Pull -> Legs), el practicante mantiene la potestad de saltar, invertir o repetir días según sus circunstancias reales y disponibilidad de equipamiento en el gimnasio. Básicamente, el usuario elige siempre el día que prefiera entrenar independientemente de su rutina, adaptándose a circunstancias de la vida real. 
* **Comportamiento Dual de la Biblioteca:** La biblioteca es un destino global, pero se reutiliza durante la edición de la rutina. Si el usuario presiona "Agregar Ejercicio" en el lienzo de la rutina, el sistema navega a la Biblioteca pasándole un argumento de estado (ej. *Modo Selección*). Esto transforma la UI de la biblioteca para mostrar botones de inserción en lugar de solo información técnica, devolviendo al usuario al lienzo automáticamente tras la elección.
* **Entrenamiento en Segundo Plano (Pausa Implícita):** Las sesiones de entrenamiento no requieren que el usuario mantenga la pantalla abierta de forma ininterrumpida. Si el usuario navega a la pestaña de "Análisis" o "Biblioteca" durante sus descansos, el entrenamiento permanece vivo (persistido en la base de datos). La UI implementará un banner persistente sobre él `NavigationBar` (ej. *"Sesión en curso: Día 2"*) que actúa como un acceso rápido para volver a la ficha de registro.
* **Bloqueo Preventivo de Integridad (Safe-Lock):** Para proteger el historial y la base de datos, la UI maneja validaciones de estado cruzadas. Si existe una sesión de entrenamiento activa (cuyo `endTimestamp` es nulo en SQLite), el sistema bloquea y deshabilita temporalmente la opción de "Editar Rutina" en la pestaña de gestión. Esto imposibilita que el usuario elimine un *ejercicio* de entrenamiento que se está utilizando en ese preciso instante, garantizando la coherencia relacional de los datos.
* **Modo Trance (Ocultación del BottomNav):** Al iniciar una sesión de entrenamiento desde el Taller, la BottomNav se oculta por completo. Solo existe el ejercicio, el peso y la repetición. No hay navegación que distraiga. El regreso al Taller se realiza al finalizar la sesión o mediante un gesto de cancelación.
* **Guardián del Tiempo (Límite de Cordura):** Durante la construcción de la rutina, la app muestra un contador de tiempo estimado. Si la rutina supera los 90 minutos, aparece un aviso filosófico. Si supera los 120 minutos, se requiere confirmación explícita para guardar. Ver sección 2.3.

---

# Flujo de la Aplicación y Lógica de Negocios - VANE

## 1. Módulo de Acceso e Inicialización
### Pantalla de Bienvenida / Login
* **Descripción:** Interfaz limpia que presenta la propuesta de valor y el logotipo de la aplicación.
* **Lógica de Negocios:** La autenticación se gestiona a través de Firebase Auth. Si el token de sesión del usuario es válido y activo, la aplicación omite esta pantalla y navega directamente al Dashboard. Si es un usuario completamente nuevo, al registrarse se le redirige al Módulo de Configuración.
* **Detalle estético:** En la pantalla de Login, en lugar de un eslogan comercial, aparece una línea del manifiesto de VANE, rotando cada vez que se abre la app. *Justificación (Codex IV): "El silencio precede."*

---

## 2. Módulo de Configuración (Arquitectura de Rutina)
### 2.1. Pantalla de Selección de Sistema/Split
* **Descripción:** Galería de tarjetas que presentan los sistemas predefinidos de entrenamiento (PPL, Arnold Split, Upper/Lower, Full Body).
* **Lógica de Negocios:** Al elegir un sistema, se carga **"El Plano"** (anteriormente "Guía de información"). Por ejemplo, al elegir PPL, se informa al usuario sobre la filosofía del esquema (los empujes enfocan el pectoral, el deltoides anterior y tríceps). El Blueprint funciona como una sugerencia, pero el usuario retiene la última palabra. *Justificación (Codex VIII): "El criterio guía."*
* **Cambio de nomenclatura:** Se reemplaza el término "Guía" por "El Plano" para reforzar que es un boceto, no un tutorial.

### 2.2. Pantalla de Construcción de Rutina
* **Descripción:** Vista donde el usuario define la longitud de su bloque de entrenamiento.
* **Interacción:** El usuario dispone de un lienzo para añadir sus días de entrenamiento y organizarlos visualmente (ej. asignarles la etiqueta de "Push" o "Legs" en un esquema PPL). La interfaz sugiere un flujo basado en la plantilla elegida, pero el usuario puede alterar este orden libremente o crear esquemas asimétricos (ej. Pull - Push - Legs).
* **Límites Flexibles:** El único límite real estructural del módulo es el tamaño del bloque de entrenamiento, permitiendo establecer un máximo de **6 días** de entrenamiento, protegiendo al usuario de construir un modelo insostenible. *Justificación (Codex X y XI): "El tiempo fortalece. El descanso completa."*

### 2.3. Pantalla de Personalización de Rutina (Lienzo de Ejercicios) **[REFORMADO]**
* **Descripción:** Vista que representa un día específico de entrenamiento dentro del microciclo, listando sus ejercicios de forma secuencial.
* **Estructura y Flexibilidad:** El usuario se encuentra ante un lienzo en blanco. No existen restricciones reales sobre qué grupo muscular debe trabajarse, cuántos ejercicios por grupo muscular ni en qué orden específico. Si el usuario decide asignar un ejercicio de cuádriceps en un día etiquetado como "Push", el sistema confía en el sentido común del practicante.
* **Sistema de Cordura (Sustituye a los límites fijos de 9-12 ejercicios y 5-6 series):**
  * **Hard Cap (Límite Técnico Absoluto):**
    * Máximo **20 ejercicios** por día.
    * Máximo **15 series** por ejercicio.
    * Máximo **99 repeticiones** por serie.
    * Máximo **999 kg** por serie.
    * *Razón:* Proteger la integridad de la base de datos y la UI. Más allá de estos números, la app no puede garantizar rendimiento ni coherencia de datos.
  * **Soft Warning (Advertencia Filosófica):**
    * A partir de **12 ejercicios**, aparece un banner no bloqueante: *"Has superado los 12 ejercicios. Codex XIII: El progreso refina. El progreso elimina aquello que ya no sirve. ¿Realmente todos estos ejercicios aportan a tu objetivo o solo añaden fatiga innecesaria?"*
    * A partir de **6 series**, aparece: *"6 series son el umbral de rendimiento efectivo. Codex XI: El descanso completa. Considera si este volumen extra no está restando calidad a tus series principales."*
  * **Guardián del Tiempo (Límite Basado en Tiempo Real):**
    * La app calcula el tiempo estimado basado en: `(Número de ejercicios × 3 minutos de descanso por serie) + (Número total de series × 45 segundos de ejecución)`.
    * **Si el tiempo estimado supera los 90 minutos:** El contador se muestra en color `primary` y aparece el mensaje: *"Esta rutina toma ~95 minutos. Codex X: El tiempo fortalece. Pero el tiempo también agota. Recuerda que el esfuerzo sin control es ruido."*
    * **Si el tiempo estimado supera los 120 minutos:** El botón "Guardar Rutina" se bloquea y aparece un diálogo de confirmación forzosa. El usuario debe escribir **"SÉ QUE ESTO ES EXCESIVO"** para poder guardarla.
  * **Sugerencias Incrustadas (Eliminación del botón "?"):**
    * Se elimina el botón de interrogante. La información técnica se muestra de forma **pasiva y ambiental** en la UI. Al añadir un ejercicio, aparece un pequeño texto gris justo debajo del nombre: *"Nota: Este ejercicio trabaja empuje. Alterna con jalones para evitar fatiga."*
    * *Justificación (Codex II y III): "El dominio precede. La técnica gobierna."* La sabiduría debe ser accesible sin necesidad de un clic adicional.

### 2.4. Pantalla de Librería de Ejercicios y Detalle **[REFORMADO]**
* **Descripción:** Catálogo maestro alimentado tanto por la base de datos local (Room) como por la API externa (Ktor), utilizado para llenar el lienzo de la rutina.
* **Elementos:** Buscador de texto, filtros por mecánica (Compuesto/Aislamiento) y tarjetas de resumen.
* **Detalle del Ejercicio (Modal/Ficha):** Al seleccionar un ejercicio, se abre una ficha con un GIF/WebP demostrativo, descripción técnica, músculos involucrados (principales y sinergistas) y los pasos de ejecución obtenidos de la API.
* **Destacado visual de músculos:** En la ficha de detalle, el **músculo primario** se muestra en color `primary` y los sinergistas en `onSurface`. *Justificación (Codex III): "La técnica gobierna."*
* **Modo Exploración:** Accesible desde la BottomNav. Es un destino independiente. El usuario puede explorar la biblioteca libremente, sin necesidad de estar editando una rutina.
* **Modo Selección:** Se activa al añadir ejercicios desde el Routine Builder. Las tarjetas muestran un checkbox o botón "+ Añadir".

---

## 3. Módulo de Entrenamiento (Ejecución en Vivo) **[REFORMADO]**
### 3.1. Pantalla de Dashboard de Entrenamiento
* **Descripción:** Es la pantalla principal de la aplicación en el día a día. Determina en qué día del bloque de entrenamiento se encuentra el usuario y carga la lista de ejercicios correspondiente.
* **Elementos:** Tarjetas colapsables por cada ejercicio programado. Cada tarjeta actúa como una vista previa, mostrando el nombre y un panel de **"Referencia Histórica"** (Lo último realizado: Peso y Repeticiones de la sesión idéntica anterior). **Este panel es obligatorio y siempre visible.**
* **Acción:** Botón flotante o estático de **"Iniciar Sesión de Entrenamiento"** que bloquea la rutina y habilita los campos de entrada.
* *Justificación (Codex VII): "Toda obra deja rastro."* No hay excusa para no saber lo que hiciste la semana pasada.

### 3.2. Pantalla de Registro de Serie (Ficha Activa) **[CRÍTICO - REFORMADO]**
* **Descripción:** Al iniciar la sesión, las tarjetas se expanden permitiendo el ingreso de datos. La BottomNav se oculta completamente (Modo Trance).
* **Campos de Entrada por Serie:**
  * **Peso:** Entrada numérica (kg/lb). Hard Cap: 999 kg.
  * **Repeticiones:** Entrada numérica entera. Hard Cap: 99 reps.
  * **RIR (Repeticiones en Reserva):** Un selector visual de 0 a 5 para medir la proximidad al fallo. **Es obligatorio en TODAS las series.**
  * **Opción "N/A" para series de calentamiento:** En lugar de un Toggle para desactivar el RIR (eliminado), se añade una opción **"N/A"** en el selector de RIR. Esta opción registra la serie como "Calentamiento/Enfoque Técnico" y NO se contabiliza en el cálculo de estímulo real (Factor 0.2).
* **Cambios importantes:**
  * **Eliminación del Toggle de RIR:** El RIR es obligatorio. *Justificación (Codex II): "Llegar al límite no exige violencia. Exige lucidez."* Desactivar el RIR es entrenar sin lucidez.
  * **Opción "N/A":** Para calentamientos o series técnicas. Se registra en el histórico pero con Factor 0.2 en el análisis.
* **Lógica de Flujo:** Al registrar y validar una serie, el foco de la interfaz salta automáticamente a la siguiente serie del mismo ejercicio. Al terminar todas las series de ese slot, la tarjeta se colapsa y se marca visualmente como completada. Cada serie almacena su estado de ponderación según el valor de RIR registrado.

---

## 4. Módulo de Análisis (Métricas) **[REFORMADO]**
### 4.1. Pantalla de Progreso por Ejercicio **[REFORMADO]**
* **Descripción:** Visualización analítica del rendimiento individual.
* **Elementos:** Gráfica de líneas que mapea la evolución temporal del ejercicio.
  * **Eje X:** Fecha cronológica de la sesión.
  * **Eje Y:** **Volumen Efectivo** (Fórmula: Peso × Repeticiones × Factor_RIR).
* **Cambio crítico:** Se reemplaza el Volumen Total (Peso × Repeticiones × Series) por **Volumen Efectivo**. El volumen crudo miente y fomenta el volumen basura. El Volumen Efectivo refleja el verdadero estímulo.
* *Justificación (Codex VI): "El ego desvía."*

### 4.2. Pantalla de Análisis Muscular y Series Ponderadas **[REFORMADO]**
* **Descripción:** Visión macro del estímulo real recibido por cada grupo muscular mediante gráficas de barras o áreas.
* **Lógica de Negocios (Cálculo del Estímulo Real):** Para reflejar con precisión la ganancia de hipertrofia, el sistema diferencia el volumen crudo del volumen de estímulo real. El motor de análisis procesa cada serie aplicando la siguiente fórmula matemática:

  **Volumen Efectivo Ponderado = Peso × Repeticiones × Factor_RIR**

  El Factor_RIR se asigna de manera autónoma en la base de datos según el grado de esfuerzo guardado en el registro:

| Estado del RIR                      | Grado de Esfuerzo Estimado                 | Factor_RIR Aplicado | Filosofía                                                                |
|:------------------------------------|:-------------------------------------------|:--------------------|:-------------------------------------------------------------------------|
| **RIR N/A (Calentamiento/Técnica)** | Esfuerzo no evaluado                       | **0.2**             | *"Quien pierde el dominio, comienza a sobrevivir."*                      |
| **RIR 4 o 5**                       | Estímulo bajo (Muy alejado del fallo)      | **0.5**             | *"La carga revela el dominio."* (Sabes que estás lejos, eso es honesto). |
| **RIR 2 o 3**                       | Estímulo alto (Zona óptima de hipertrofia) | **0.8**             | *"El criterio guía."* (La zona de la precisión).                         |
| **RIR 0 o 1**                       | Estímulo máximo (Cercanía total al fallo)  | **1.0**             | *"La disciplina prevalece."* (El momento de mayor exigencia).            |

* **Cambio crítico en la tabla:** Se ha corregido el Factor del "RIR Desactivado" (ahora "RIR N/A") de 0.5 a **0.2** para penalizar la falta de medición y no incentivar la vaguedad. Se ha subido el RIR 4-5 de 0.4 a **0.6** para recompensar la honestidad de saber que se está lejos del fallo.
* **Propósito:** Demostrar si el estímulo general sobre un grupo muscular específico mantiene una tendencia de sobrecarga progresiva real a través de los microciclos. Esto evita que el usuario interprete erróneamente que está progresando si solo añade series lejanas al fallo (volumen basura), validando la eficacia científica del sistema elegido.

---

## 5. Módulo de Descanso y Recuperación (NUEVO AUNQUE NO SE SI LO IMPLEMENTARE, DE MOMENTO NO ESTA APROBADO)
* **Descripción:** Pantalla integrada en el Dashboard o accesible desde el mismo, donde el usuario registra su estado de recuperación diario.
* **Campos de Registro:**
  * **Calidad del Sueño:** Selector de 1 a 5 estrellas.
  * **Fatiga Percibida:** Selector de 1 a 5 (1 = Muy fatigado, 5 = Totalmente recuperado).
* **Visualización:** Un gráfico que superpone la fatiga percibida con el volumen efectivo de los días siguientes. Si el usuario ve que cuando entrena con fatiga alta (score 1-2) su rendimiento baja un 10%, empezará a respetar el descanso.
* *Justificación (Codex XI): "El esfuerzo propone. El descanso decide qué permanece."*
* **Lógica de Negocios:** Los datos de sueño y fatiga se guardan en Room con timestamp diario. Se vinculan con las sesiones de entrenamiento para correlacionar descanso y rendimiento.

---