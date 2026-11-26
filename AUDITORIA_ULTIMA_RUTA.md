# ÚLTIMA RUTA — auditoría y estado de modernización

**Sistema Inteligente de Simulación y Resiliencia Vial**

## Matriz de componentes

| Componente | Estado | Decisión |
| --- | --- | --- |
| `ViaResilienteApplication` | Entrada Java 21; escritorio por defecto y API opcional | Conservar nombre interno por compatibilidad; migrar la entrada a JavaFX al sustituir la interfaz |
| `DesktopApplication`, `DesktopDesign` | Pantallas Swing existentes | Reemplazar progresivamente por JavaFX programático; aún no migradas |
| `FxPreview` | Vista JavaFX opcional con cálculo, selección 3D e historial SQLite compartido y restauración | Mejorar y completar antes de convertirla en interfaz predeterminada |
| `Road3DPanel` | JavaFX 3D; terreno, superficies viales rectas y activos ilustrativos compartidos con la vista JavaFX | Refactorizar para un visor JavaFX independiente y geometría vial realista |
| `RoadNetwork`, `RouteEngine`, `SimulationService` | Grafo sintético y rutas funcionales | Conservar y mejorar, sin presentar como geografía real |
| `RecoveryPlanner` | Prioridad de reapertura calculada con conectividad y distancia | Conservar; no evalúa factibilidad ni tiempos de reparación |
| `SqliteScenarioHistory`, `ScenarioHistory`, `HistoryReport` | SQLite local, importación JSON, comparación y exportación | Ampliar filtros y administración; conservar compatibilidad de importación |
| ID3 y entrenamiento CSV | Modelo educativo y entrenamiento experimental | Conservar; verificar datos y evaluación antes de afirmar validación |
| API Spring Boot | API de datos opcional; no renderiza la interfaz | Conservar hasta evaluar sus consumidores |

## Identidad

El nombre visible, título de ventana, logotipo proporcionado, encabezado,
metadatos de aplicación, respuesta de salud y título del informe de comparación
usan ÚLTIMA RUTA. Se mantienen los paquetes, artefacto Maven y ruta de datos
existentes para no romper integraciones ni perder el historial. El logotipo se
empaqueta desde `src/main/java/assets/logo_horizontal.jpeg`; el símbolo vectorial
se utiliza como alternativa cuando el recurso no está disponible.

## Pendiente respecto a la instrucción maestra

La aplicación **todavía no es una interfaz íntegramente JavaFX**. Faltan la
ventana JavaFX nativa completa, el sistema de diseño, las pantallas y controles solicitados,
la reconstrucción avanzada de escenarios, carreteras curvas con elevación,
puentes, vehículos detallados, eventos, cámaras avanzadas, importación GIS y ML
basado en fuentes reales verificadas. Tampoco se han realizado comparaciones de
rendimiento o de calidad visual. El modelo y los datos presentes son sintéticos.
No se han eliminado módulos funcionales ni datos existentes.

La vista `--fx-preview` usa el motor existente y guarda escenarios en la misma
base SQLite que la interfaz anterior. El historial JSON anterior se importa una
vez y permanece intacto. La vista JavaFX restaura los resultados de la versión
actual de la red y puede conservar varios cierres guardados; la edición directa
de múltiples cierres en esa vista sigue pendiente.
