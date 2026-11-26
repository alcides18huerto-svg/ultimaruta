# ÚLTIMA RUTA

**Sistema Inteligente de Simulación y Resiliencia Vial.**

**Prototipo funcional para el Desafío 4 (resiliencia del transporte) del WFEO Hackathon 2027.**

La versión 0.1 incluye: escritorio Swing con visor JavaFX 3D, motor **Dijkstra implementado en Java 21**, cierre virtual de tramos y recálculo de ruta, API REST opcional, árbol **ID3 educativo implementado en Java**, y pruebas automatizadas.

## IMPORTANTE: naturaleza demostrativa

- **TODOS** los nombres, coordenadas y kilómetros de la red son **sintéticos**, NO son tramos reales del Perú.
- El módulo de IA utiliza **16 ejemplos sintéticos inventados** para demostrar entrenamiento/recorrido de ID3. La evaluación leave-one-out usa las 12 combinaciones únicas; su exactitud es solo educativa y **no está validada con datos MTC** ni indica seguridad o peligros reales.
- No monitorea carreteras ni emite alertas en tiempo real.
- **Supabase NO está conectado todavía**. Se integra en el Sprint 2, una vez revisados los datos de prueba y el esquema. No debes copiar claves ni contraseñas al frontend.
- No hay autenticación de operadores: **ejecutar solo localmente**, no desplegar públicamente sin agregar controles de acceso.

## Requisitos

- Java JDK 21.
- Maven 3.6.3+ y conexión a internet para descargar dependencias en el primer arranque.
- NetBeans 32 puede abrir el proyecto porque contiene `pom.xml`.

## Ejecutar desde PowerShell en Windows

### Vista preliminar JavaFX nativa

Después de compilar con `package`, se puede abrir la nueva vista preliminar
programática JavaFX con:

```powershell
& "$env:JAVA_HOME\bin\javaw.exe" -jar target\viaresiliente-ai-0.1.0-SNAPSHOT.jar --fx-preview
```

La vista permite elegir nodos, seleccionar un tramo en el visor y calcular un
escenario. Guarda el resultado en el historial SQLite compartido y permite
consultar y restaurar escenarios, incluso con varios cierres guardados. La
escena y sus distancias son sintéticas. Esta vista aún no sustituye todas las
funciones del escritorio anterior ni implementa los modelos 3D finales.

### Interfaz de escritorio en Java (Swing)

La interfaz Swing utiliza directamente los servicios Java de simulación e IA, sin necesitar navegador ni servidor HTTP. Requiere una sesión gráfica y JDK 21. Desde la carpeta del proyecto:

En este equipo, Maven está incluido en NetBeans y `JAVA_HOME` puede apuntar a Java 17. Para compilar con Java 21 y ejecutar el archivo generado:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
& "$HOME\Downloads\netbeans-32-bin\netbeans\java\maven\bin\mvn.cmd" package
& "$env:JAVA_HOME\bin\javaw.exe" -jar target\viaresiliente-ai-0.1.0-SNAPSHOT.jar
```

```powershell
mvn spring-boot:run
```

También puede ejecutarse `ViaResilienteApplication` en NetBeans sin argumentos. La distribución de pantallas está en `DesktopApplication.java` y el diseño compartido en `DesktopDesign.java`, ambos con componentes Swing. El panel general y el simulador contienen la pestaña **Vista 3D**, implementada en JavaFX 3D e incrustada en Swing; arrastra para rotar y usa la rueda del ratón para acercar. La pestaña **Esquema 2D** conserva la vista anterior. Al calcular una simulación en Swing, ambas vistas 3D resaltan la ruta y el cierre calculados. JavaFX requiere soporte gráfico 3D; si no está disponible se muestra un mensaje y sigue disponible el esquema 2D.

En **Simulador vial** selecciona origen, destino y escenario y pulsa **Calcular rutas**. Si existe una ruta, tres vehículos ilustrativos inician automáticamente y siguen exclusivamente los tramos del resultado calculado; usa **Pausar** o **Iniciar / reanudar vehículos** para controlar la animación. Si no hay ruta, no aparecen vehículos. Cambiar la configuración invalida el resultado anterior. Selecciona una carretera en la vista 3D para inspeccionarla y usa los botones para bloquearla o reabrirla; la lista de tramos también permite seleccionar un cierre. El botón de recuperación habilita un tramo por pulsación; vuelve a calcular para actualizar la ruta. La sección **Alertas** muestra bloqueos y reaperturas de la sesión actual; su historial no se guarda al cerrar.

Los escenarios de inundación cierran T-02 y T-09; el crítico cierra T-03, T-06 y T-08, aislando D. Las posiciones del modelo son unidades visuales arbitrarias, no coordenadas geográficas: el cálculo utiliza las distancias declaradas en Java. La animación es didáctica y no modela tráfico, seguridad ni tiempos reales.

### API opcional

Para iniciar únicamente la API REST en `http://localhost:8080`, ejecuta:

```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--api"
```

Para detener el servidor, pulsa `Ctrl + C` en la terminal.

## API de prueba

- `GET /api/health`
- `GET /api/network`
- `GET /api/simulate?origin=H&destination=D`
- `GET /api/simulate?origin=H&destination=D&blockedEdge=T-03`
- `POST /api/scenarios` con JSON `{"origin":"H","destination":"D","blockedEdges":["T-03","T-06","T-08"]}` calcula múltiples cierres y nodos desconectados del origen.
- `GET /api/ml/status`
- `GET /api/ml/evaluation` devuelve aciertos, exactitud y matriz de confusión (filas: clase real; columnas: clase predicha) mediante leave-one-out sobre las 12 combinaciones sintéticas únicas. Cada iteración entrena un árbol nuevo sin la combinación evaluada; no es validación externa ni evaluación del árbol entrenado con las 16 filas.
- `POST /api/ml/classify` con JSON `{"evento":"DESLIZAMIENTO","lluvia":"ALTA","pendiente":"ALTA"}`

## Pruebas

```powershell
& "$HOME\Downloads\netbeans-32-bin\netbeans\java\maven\bin\mvn.cmd" test
```

Las pruebas `RouteEngineTest` verifican que Dijkstra entrega la ruta más corta, evita el tramo bloqueado, identifica destinos desconectados y rechaza nodos desconocidos. `DecisionTreeId3Test` comprueba la entropía y una división aprendida. `ApiIntegrationTest` comprueba respuestas REST y errores.

El historial guarda los escenarios calculados en la base SQLite `~/.viaresiliente/scenarios.db`. En el primer acceso importa los registros de `~/.viaresiliente/historial.json` si existe, sin modificar ese archivo. Desde **Historial** se pueden buscar y abrir para restaurar sus cierres y resultados en las vistas, seleccionar dos filas para comparar y exportar a CSV los registros visibles tras aplicar el filtro. La pantalla **Resiliencia 4R** muestra conectividad y tramos disponibles; las demás dimensiones aún no se miden.

### Entrenamiento experimental ID3

En **Laboratorio IA**, usa **Importar CSV y entrenar**. El archivo debe estar en UTF-8, con una observación por línea y esta cabecera exacta:

```text
fecha,tramo,evento,lluvia,pendiente,estado
2025-01-01,T-01,INUNDACION,ALTA,BAJA,RESTRINGIDO
```

La fila es solo un ejemplo de formato, no un dato real. Fecha usa `AAAA-MM-DD`; evento admite `DESLIZAMIENTO`, `INUNDACION` o `MANTENIMIENTO`; lluvia y pendiente `ALTA` o `BAJA`; estado observado `OPERATIVO`, `RESTRINGIDO` o `INTERRUMPIDO`. No incluir observaciones desconocidas ni deducir operatividad por ausencia de reportes. Se necesitan al menos 10 observaciones únicas, dos fechas distintas y dos clases en entrenamiento. Se rechazan observaciones múltiples por tramo y fecha; los duplicados exactos se eliminan. No se admiten campos multilínea.

Las fechas más recientes (aproximadamente el último 20 % de fechas distintas) se reservan para prueba, sin mezclar registros del mismo día. Se muestran exactitud, matriz de confusión y precisión, recall y F1 por clase; si el denominador es cero se muestra 0. El botón **Clasificar con modelo importado** usa los controles de evento, lluvia y pendiente. El modelo permanece en memoria hasta cerrar la aplicación. La procedencia y calidad del archivo son responsabilidad del usuario; el resultado está **NO VALIDADO** y no predice interrupciones futuras. La división temporal por sí sola no garantiza ausencia de sesgos o fuga de información en el CSV.

Consulta [ESTADO_VIARESILIENTE_2.md](ESTADO_VIARESILIENTE_2.md) para la arquitectura, el alcance real, las limitaciones, las fuentes pendientes y la viabilidad de los requisitos ampliados.

## Estructura

```text
src/main/java/pe/viaresiliente/
├── ViaResilienteApplication.java
├── desktop/ (interfaz Swing y visor JavaFX)
├── roads/ (grafo, Dijkstra, simulación y API)
└── ml/    (ID3, datos didácticos y API)
src/test/java/...
```

## Siguiente sprint (no implementado aún)

1. Auditar los datos oficiales del MTC y seleccionar corredor piloto.
2. Integrar Supabase/PostGIS con esquema seguro y trazabilidad.
3. Importar geometrías verificadas y asociarlas a incidentes.
4. Entrenar/evaluar ID3 con un conjunto histórico y evaluar F1/recall sin fuga de información.
5. Incorporar un mapa geográfico real con Leaflet y atribución de fuentes.
6. Añadir autenticación y controles de acceso antes de un despliegue público.

**No introducir credenciales reales en `pom.xml`, JavaScript ni archivos del ZIP.**
