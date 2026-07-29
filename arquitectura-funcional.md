# VANE - Documento Maestro de Lineamientos y Arquitectura Funcional

## 1. Planteamiento del problema
El seguimiento del progreso en el entrenamiento para hipertrofia de alta intensidad presenta una dificultad significativa cuando se intenta gestionar mediante métodos convencionales como notas físicas o aplicaciones de texto genéricas. Un practicante experimentado requiere monitorear variables críticas como el RIR (Repeticiones en Reserva), el cual indica la proximidad al fallo muscular en cada serie. Esta falta de orden dificulta la toma de decisiones informadas sobre cuándo aumentar las cargas o ajustar el volumen de trabajo.

A esto se suma que la dependencia de una conexión constante a internet puede convertirse en una fuente de interrupción durante la sesión. Las fluctuaciones en la red suelen generar tiempos de carga que rompen el ritmo del entrenamiento y desincentivan el registro inmediato de los datos, lo que compromete la precisión del seguimiento a largo plazo.

Para el usuario que se inicia, el obstáculo principal es el desconocimiento técnico. Sin una guía clara sobre qué ejercicios realizar o cómo ejecutarlos correctamente, el principiante suele caer en desequilibrios biomecánicos o en una selección aleatoria de movimientos.

Ambas vertientes convergen en una necesidad común: una herramienta que proporcione estructura biomecánica para el novato y análisis de datos de precisión para el avanzado, garantizando un funcionamiento fluido y autónomo que no dependa de factores externos de conectividad para el acceso a la información.

---

## 2. Propuesta de solución
Se propone el desarrollo de **VANE**, una aplicación móvil diseñada bajo un enfoque de utilidad real para el control del entrenamiento de powerbuilding (fuerza e hipertrofia).

La aplicación permite estructurar rutinas basadas en sistemas probados (PPL, Full Body, Arnold Split, etc.) que garantizan un equilibrio biomecánico. Además de proporcionar una librería técnica con ejercicios locales (ejercicios básicos) así como acceso a un catálogo de más de 800 ejercicios remotos, los cuales son accesibles a través de internet, estos abarcarán los grupos musculares principales (pecho, espalda, hombros, bíceps y tríceps) con descripciones y soporte gráfico que elimina la incertidumbre sobre la ejecución.

La solución centraliza el historial y ofrece una interfaz de ejecución dinámica que prioriza el registro de las marcas (peso, repeticiones, cercanía al fallo) de cada ejercicio durante la sesión y muestra referencias inmediatas de la sesión anterior para fomentar la progresión constante. Integra un sistema de análisis que transforma los datos crudos en métricas de volumen total y efectivo para evaluar el estímulo recibido.

Se consume la API de ExerciseDB para obtener los metadatos técnicos (instrucciones y biomecánica), integrándose fluidamente con la base de datos local. Esta configuración híbrida asegura que el usuario siempre tenga acceso instantáneo a la guía visual y a sus registros, operando de manera *offline-first* para garantizar el rendimiento.

---

## 3. Stack Tecnológico
* **Lenguaje de programación:** Kotlin, aprovechando sus capacidades de seguridad de nulos y concisión para el desarrollo nativo en Android.
  
* **Framework de interfaz:** Jetpack Compose, utilizando un paradigma declarativo para construir una UI moderna y fluida bajo los lineamientos de Material Design 3.

* **Base de datos local:** Room Persistence Library, que actúa como una capa de abstracción sobre SQLite. Esta permite una arquitectura *offline-first*, garantizando que el usuario pueda registrar sus series en entornos sin conexión con persistencia inmediata de datos.

* **Backend y Sincronización:** Uso de Firebase como Backend as a Service (BaaS).
  * **Firebase Authentication:** Gestión de la identidad y seguridad de las cuentas de usuario.
  * **Cloud Firestore:** Sincronización en la nube de los datos locales de Room para respaldo y recuperación entre dispositivos.

* **API Externa:** Se utiliza ExerciseDB (mediante Ktor y OkHttp) como fuente para la obtención remota de nuevos ejercicios. Los metadatos obtenidos se guardan en Room para enriquecer la biblioteca local de la app a elección del usuario.

* **Control de versiones:** GitHub bajo el flujo de trabajo Gitflow, separando el desarrollo de nuevas funcionalidades de la versión estable del proyecto.

---

## 4. Arquitectura de Software y Patrones de Diseño
Para garantizar la escalabilidad, mantenibilidad y el cumplimiento de los estándares de desarrollo oficiales de Google, VANE se rige bajo una arquitectura limpia y modular fundamentada en los siguientes pilares:

### 4.1. Patrón Arquitectónico de UI: MVVM (Model-View-ViewModel)
La capa de presentación está estrictamente separada de la lógica de negocio y de los datos:
* **View (Compose):** Se limita exclusivamente a renderizar la interfaz de usuario de forma reactiva a partir de un estado estructurado. No maneja lógica interna ni persistencia.
* **ViewModel:** Actúa como el puente del flujo de datos. Conserva el estado de la pantalla frente a cambios de configuración, expone dicho estado y delega los eventos del usuario hacia las capas de dominio correspondientes.
* **Model:** Compuesto por las entidades puras del negocio y la definición de las estructuras de datos.

### 4.2. Capa de Datos: Patrón Repository (Single Source of Truth)
Toda interacción con orígenes de datos se realiza a través de Repositorios específicos. Las pantallas nunca consumen Room o Ktor de forma directa. El repositorio abstrae el origen físico de la información y centraliza las reglas de la arquitectura *offline-first*, coordinando de manera transparente la base de datos local (Room), las peticiones HTTP remotas (Ktor) y la sincronización con el BaaS (Firebase).

### 4.3. Gestión de Estado: Patrón UI State
Cada pantalla expone un único flujo de estado inmutable (representado mediante `StateFlow` en Kotlin y consumido mediante `collectAsState()` en Compose). Este objeto de estado (`ScreenUiState`) es una clase de datos estricta que encapsula de forma segura los diferentes estados generales o realidades posibles de la interfaz, ej. `Loading`, `Error`, `Success`, `Refreshing`. Esto elimina estados inconsistentes en la UI.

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
El menú inferior actúa como el ancla de la aplicación, dividiéndola en **cuatro pilares** accesibles en cualquier momento:

| # | Icono | Nombre                    | Destino           | Filosofía                                                                                                                   |
|:-:|:-----:|:--------------------------|:------------------|:----------------------------------------------------------------------------------------------------------------------------|
| 1 |  ⚒️   | **Taller/Dashboard/Home** | `DashboardScreen` | Muestra el día activo (solo lectura). Punto de partida para entrenar. Acceso a "Editar Plan/Rutina" y "Mis Planes/Rutinas". |
| 2 |  📚   | **Biblioteca**            | `LibraryScreen`   | Catálogo de ejercicios. Modo Exploración (libre) y Modo Selección (reutilizable desde el editor).                           |
| 3 |  📖   | **Codex**                 | `HistoryScreen`   | Registro cronológico de todas las sesiones. Volumen total, fecha, duración.                                                 |
| 4 |  📊   | **Análisis**              | `AnalyticsScreen` | Gráficas de evolución por ejercicio y análisis muscular con Volumen Efectivo.                                               |

### 5.2. Pantallas Externas (Sin BottomNav)
Estas pantallas no son destinos principales y se accede a ellas desde el Taller o desde flujos específicos:

| Pantalla                  | Acceso                                 | Rol                                                                                          |
|---------------------------|----------------------------------------|----------------------------------------------------------------------------------------------|
| **`RoutineEditorScreen`** | Botón "Editar Plan" desde el Taller    | CRUD completo de la rutina activa: días, ejercicios, series y reps planificadas.             |
| **`MyRoutinesScreen`**    | Botón "Mis Planes" desde el Taller     | Gestor de rutinas: listar todas las rutinas guardadas, activar, duplicar, eliminar y editar. |
| **`WorkoutActiveScreen`** | Botón "Iniciar Sesión" desde el Taller | Oculta BottomNav. Inmersión total. Solo un ejercicio a la vez.                               |

### 5.3. Comportamiento del Taller (Dashboard)
El Dashboard es **solo lectura + lanzamiento**. No tiene comportamiento dual.

* **Visualización:** Muestra un **único día** del plan activo (el seleccionado por el usuario o el sugerido como "siguiente lógico").
* **Navegación entre días:** Mediante botones `<` y `>` (muy sutiles) que permiten al usuario desplazarse entre los días del bloque de entrenamiento.
* **Indicador de posición:** Contador tipo "Día 3 de 6 - Push" en la parte superior.
* **Acciones disponibles:**
  * **"Iniciar Sesión"** → Navega a `WorkoutActiveScreen` (oculta BottomNav).
  * **"Editar Plan"** → Navega a `RoutineEditorScreen` (sin BottomNav).
  * **"Mis Planes"** → Navega a `MyRoutinesScreen` (sin BottomNav).

### 5.4. El Gestor de Rutinas (MyRoutinesScreen)
* **Propósito:** Almacén de todas las rutinas creadas por el usuario. Permite gestionar múltiples planes sin perder el historial.
* **Elementos:**
  * Lista de tarjetas con: Nombre, Sistema (PPL/Arnold/etc.), Fecha de creación, Número de días.
  * Badge o estrella **"★"** que indica la rutina activa (la que se carga en el Taller).
* **Acciones:**
  * **Activar:** Pulsar la estrella en una rutina inactiva la convierte en la activa.
  * **Editar:** Lápiz que navega al `RoutineEditorScreen` con esa rutina cargada.
  * **Duplicar:** Para crear una variante sin partir de cero.
  * **Eliminar:** Solo si no está activa.
* **Flujo de creación:** Al guardar una nueva rutina desde él `RoutineEditorScreen`, se muestra un diálogo: *"¿Activar esta rutina ahora o guardarla en el cofre?"*

### 5.5. La Biblioteca: Dos modos de uso
La misma pantalla de Biblioteca tiene dos comportamientos según cómo se acceda:

| Modo            | Acceso                                                  | Comportamiento                                                                                                                                                |
|:----------------|:--------------------------------------------------------|:--------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Exploración** | Desde la BottomNav                                      | Navegación libre. Buscador, filtros, y al pulsar un ejercicio se abre un Modal de Detalle (con GIF, descripción, músculos). No hay opción de añadir a rutina. |
| **Selección**   | Desde el Routine Builder (al añadir ejercicio a un día) | La misma interfaz, pero cada tarjeta tiene un checkbox o un botón de "+ Añadir". Al seleccionar, se añade al día correspondiente.                             |

### 5.6. Manejo de Casos de Uso y Flexibilidad
* **Libertad de Ejecución (Selección Dinámica):** La aplicación no impone rutas estrictas ni bloquea al usuario si altera su cronograma. El usuario elige siempre el día que prefiera entrenar, adaptándose a circunstancias de la vida real.
* **Entrenamiento en Segundo Plano (Pausa Implícita):** Si el usuario navega a otra pestaña durante sus descansos, el entrenamiento permanece vivo. Un banner persistente sobre el BottomNav (ej. *"Sesión en curso: Día 2"*) actúa como acceso rápido para volver al registro.
* **Bloqueo Preventivo de Integridad (Safe-Lock):** Si existe una sesión de entrenamiento activa (`endTimestamp` es nulo), el sistema bloquea la edición de la rutina para evitar inconsistencias.
* **Modo Entrenamiento (Ocultación del BottomNav):** Al iniciar una sesión desde el Taller, la BottomNav se oculta por completo. Solo existe el ejercicio, el peso y la repetición. El regreso al Taller se realiza al finalizar la sesión o mediante un gesto de cancelación.
* **Guardián del Tiempo (Límite de Cordura):** Durante la construcción de la rutina, la app muestra un contador de tiempo estimado. Si supera los 90 minutos, aparece un aviso. Si supera los 120 minutos, se requiere confirmación explícita para guardar. Ver sección 2.3.

---

# Flujo de la Aplicación y Lógica de Negocios - VANE

## 1. Módulo de Acceso e Inicialización
### Pantalla de Bienvenida / Login
* **Descripción:** Interfaz limpia que presenta la propuesta de valor y el logotipo de la aplicación.
* **Lógica de Negocios:** La autenticación se gestiona a través de Firebase Auth. Si el token de sesión del usuario es válido y activo, la aplicación omite esta pantalla y navega directamente al Dashboard. Si es un usuario completamente nuevo, al registrarse se le redirige al Módulo de Configuración.
* **Idea de Presentación:** En la pantalla de Login, en lugar de un eslogan comercial, aparece una línea del manifiesto de VANE, rotando cada vez que se abre la app.

---

## 2. Módulo de Configuración (Arquitectura de Rutina)
### 2.1. Pantalla de Selección de Sistema/Split
* **Descripción:** Galería de tarjetas que presentan los sistemas predefinidos de entrenamiento (PPL, Arnold Split, Upper/Lower, Full Body).
* **Lógica de Negocios:** Al elegir un sistema, se carga **"El Plano"**. Por ejemplo, al elegir PPL, se informa al usuario sobre la filosofía del esquema (los empujes enfocan el pectoral, el deltoides anterior y tríceps). El Blueprint funciona como una sugerencia, pero el usuario retiene la última palabra.

### 2.2. Pantalla de Construcción de Rutina
* **Descripción:** Vista donde el usuario define la longitud de su bloque de entrenamiento.
* **Interacción:** El usuario dispone de un lienzo para añadir sus días de entrenamiento y organizarlos visualmente (ej. asignarles la etiqueta de "Push" o "Legs" en un esquema PPL). La interfaz sugiere un flujo basado en la plantilla elegida, pero el usuario puede alterar este orden libremente o crear esquemas asimétricos (ej. Pull - Push - Legs).
* **Límites Flexibles:** El único límite real estructural del módulo es el tamaño del bloque de entrenamiento, permitiendo establecer un máximo de **6 días** de entrenamiento, protegiendo al usuario de construir un modelo insostenible.

### 2.3. Pantalla de Personalización de Rutina (Lienzo de Ejercicios) **[REFORMADO]**
* **Descripción:** Vista que representa un día específico de entrenamiento dentro de la rutina, listando sus ejercicios de forma secuencial.
* **Estructura y Flexibilidad:** El usuario se encuentra ante un lienzo en blanco. No existen restricciones reales sobre qué grupo muscular debe trabajarse, cuántos ejercicios por grupo muscular ni en qué orden específico. Si el usuario decide asignar un ejercicio de cuádriceps en un día etiquetado como "Push", el sistema confía en el sentido común del practicante.
* **Sistema de Cordura (Sustituye a los límites fijos de 9-12 ejercicios y 5-6 series):**
  * **Hard Cap (Límite Técnico Absoluto):**
    * Máximo **20 ejercicios** por día.
    * Máximo **15 series** por ejercicio.
    * Máximo **99 repeticiones** por serie.
    * Máximo **999 kg** por serie.
    * *Razón:* Proteger la integridad de la base de datos y la UI. Sin límites técnicos ni de negocio, la app no puede garantizar rendimiento ni coherencia de datos.
  * **Soft Warning (Advertencia):**
    * A partir de **12 ejercicios**. Mensaje no bloqueante: "Has superado los 12 ejercicios. Codex XIII: El progreso refina. El progreso elimina aquello que ya no sirve. ¿Realmente todos estos ejercicios aportan a tu objetivo o solo añaden fatiga innecesaria?"
    * A partir de **6 series** Mensaje no bloqueante: "6 series son el umbral de rendimiento efectivo. Codex XI: El descanso completa. Considera si este volumen extra no está restando calidad a tus series principales."
    * A partir de **12 repeticiones**, Mensaje no bloqueante: "Has planificado más de 12 repeticiones. Codex III: La técnica gobierna. Las repeticiones elevadas suelen comprometer la ejecución y desvían el estímulo hacia la resistencia. Considera si este rango se alinea realmente con tu objetivo." (Solo aplica si el usuario ha introducido un número específico, no si está en "Libre").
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
* **Destacado visual de músculos:** En la ficha de detalle, el **músculo primario** se muestra en color `primary` y los sinergistas en `onSurface`.
* **Modo Exploración:** Accesible desde la BottomNav. Es un destino independiente. El usuario puede explorar la biblioteca libremente, sin necesidad de estar editando una rutina.
* **Modo Selección:** Se activa al añadir ejercicios desde el Routine Builder. Las tarjetas muestran un checkbox o botón "+ Añadir".

---

## 3. Módulo de Entrenamiento (Ejecución en Vivo) **[REFORMADO]**
### 3.1. Pantalla de Dashboard de Entrenamiento (Taller) **[REFORMADO]**
* **Descripción:** Pantalla principal de la aplicación. Es **solo lectura**. Muestra un único día del plan activo.
* **Elementos:**
  * **Cabecera:** Indicador de posición (ej. "Día 3 de 6 - Push") con navegadores `<` y `>` para cambiar de día.
  * **Lista de ejercicios:** Tarjetas que muestran el nombre del ejercicio y un panel de **"Referencia Histórica"** (Peso y Repeticiones de la sesión anterior). **Este panel es obligatorio y siempre visible.**
  * **Acciones:**
    * **"Iniciar Sesión"** → Navega a `WorkoutActiveScreen` (oculta BottomNav).
    * **"Editar Plan"** → Navega a `RoutineEditorScreen` (sin BottomNav).
    * **"Mis Planes"** → Navega a `MyRoutinesScreen` (sin BottomNav).

### 3.2. Pantalla de Registro de Serie (Ficha Activa / Trance) **[CRÍTICO - REFORMADO]**
* **Descripción:** Al iniciar la sesión desde el Taller, se abre esta pantalla en modo **inmersión total**. La BottomNav se oculta completamente.
* **Visualización:**
  * **Fondo:** Negro profundo (`#0C0B0A`).
  * **Ejercicio actual:** Nombre en serif, grande.
  * **Peso:** Número enorme en color `primary`, rodeado por un círculo de progreso sutil que mide el avance dentro de la serie.
  * **Repeticiones:** Número en monoespaciado, frío y preciso.
  * **RIR:** Selector visual de 0 a 5, con opción "N/A". **Es obligatorio en TODAS las series.**
* **Campos de Entrada por Serie:**
  * **Peso:** Entrada numérica (kg/lb). Hard Cap: 999 kg.
  * **Repeticiones:** Entrada numérica entera. Hard Cap: 99 reps.
  * **RIR (Repeticiones en Reserva):** Selector visual de 0 a 5 con opción "N/A". Es obligatorio.
* **Cambios importantes:**
  * **Eliminación del Toggle de RIR:** El RIR es obligatorio. *Justificación (Codex II): "Llegar al límite no exige violencia. Exige lucidez."* Desactivar el RIR es entrenar sin lucidez.
  * **Opción "N/A":** Para calentamientos o series técnicas. Se registra en el histórico con Factor 0.2 en el análisis (no se contabiliza como estímulo real).
* **Lógica de Flujo:** Al registrar y validar una serie, el foco salta automáticamente a la siguiente serie del mismo ejercicio. Al terminar todas las series de ese ejercicio, se marca como completado y avanza al siguiente ejercicio. Al finalizar el día, vuelve al Taller.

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

| Estado del RIR                      | Grado de Esfuerzo Estimado                        | Factor_RIR Aplicado |
|:------------------------------------|:--------------------------------------------------|:--------------------|
| **RIR N/A (Calentamiento/Técnica)** | Esfuerzo no evaluado                              | **0.2**             |
| **RIR 5**                           | Estímulo bajo (Muy alejado del fallo)             | **0.5**             |
| **RIR 4**                           | Estímulo bajo (Muy alejado del fallo)             | **0.6**             |
| **RIR 3**                           | Estímulo medio (Zona óptima de hipertrofia)       | **0.7**             |
| **RIR 2**                           | Estímulo alto (Zona óptima de hipertrofia)        | **0.8**             |
| **RIR 1**                           | Estímulo casi máximo (Zona óptima de hipertrofia) | **0.9**             |
| **RIR 0**                           | Estímulo máximo (Cercanía total al fallo)         | **1.0**             |

* **Propósito:** Demostrar si el estímulo general sobre un grupo muscular específico mantiene una tendencia de sobrecarga progresiva real a través de los microciclos. Esto evita que el usuario interprete erróneamente que está progresando si solo añade series lejanas al fallo (volumen basura), validando la eficacia científica del sistema elegido.

---

## 5. Módulo de Descanso y Recuperación (NO IMPLEMENTADO - EN EVALUACIÓN)
> **Estado:** Pendiente de aprobación. No se implementará en la versión inicial.
* **Descripción:** Pantalla integrada en el Dashboard o accesible desde el mismo, donde el usuario registra su estado de recuperación diario.
* **Campos de Registro:**
  * **Calidad del Sueño:** Selector de 1 a 5 estrellas.
  * **Fatiga Percibida:** Selector de 1 a 5 (1 = Muy fatigado, 5 = Totalmente recuperado).
* **Visualización:** Un gráfico que superpone la fatiga percibida con el volumen efectivo de los días siguientes.
* *Justificación (Codex XI): "El esfuerzo propone. El descanso decide qué permanece."*

---

## 6. Resumen de Cambios Aplicados (Overload → VANE)

| Módulo                         | Cambio Aplicado                                                                                                                                               | Prioridad   |
|:-------------------------------|:--------------------------------------------------------------------------------------------------------------------------------------------------------------|:------------|
| **Login**                      | Añadir frase del manifiesto rotatoria.                                                                                                                        | Baja        |
| **Config (Split)**             | Renombrar "Guía" a "El Plano".                                                                                                                                | Baja        |
| **Config (Lienzo días)**       | Mantener límite de 6 días.                                                                                                                                    | -           |
| **Config (Lienzo ejercicios)** | Eliminar botón "?". Mostrar sugerencias incrustadas. Sustituir límites 9-12/5-6 por **Sistema de Cordura** (Hard Caps + Soft Warnings + Guardián del Tiempo). | Alta        |
| **Config (Librería)**          | Destacar músculo principal visualmente. Convertir en destino independiente (BottomNav). Dos modos: Exploración y Selección.                                   | Alta        |
| **Dashboard**                  | **Solo lectura.** Muestra un día con navegadores `<` `>`. Acceso a edición y a gestor de rutinas.                                                             | **Crítica** |
| **Registro Serie**             | **Eliminar el Toggle de RIR.** Añadir opción "N/A" con Factor 0.2.                                                                                            | **Crítica** |
| **Modo Entrenamiento**         | Ocultar BottomNav durante el entrenamiento activo.                                                                                                            | Alta        |
| **Análisis (Gráfica)**         | Cambiar fórmula de Volumen Crudo a **Volumen Efectivo** (con Factor_RIR).                                                                                     | Alta        |
| **Análisis (Muscular)**        | Corregir la Tabla de Factores RIR (penalizar "N/A" a 0.2, subir RIR 4-5 a 0.6).                                                                               | Alta        |
| **Nuevo Módulo**               | Añadir **Gestor de Rutinas (MyRoutinesScreen)** para múltiples planes.                                                                                        | **Crítica** |
| **Nuevo Módulo**               | Añadir **RoutineEditorScreen** separado del Dashboard.                                                                                                        | **Crítica** |
| **Nuevo Módulo**               | Registro de Sueño/Fatiga (Descanso) - **En evaluación**.                                                                                                      | Baja        |

---

Este documento refleja la **identidad completa de VANE** y sirve como guía definitiva para la refactorización. ¿Listo para empezar a codificar?