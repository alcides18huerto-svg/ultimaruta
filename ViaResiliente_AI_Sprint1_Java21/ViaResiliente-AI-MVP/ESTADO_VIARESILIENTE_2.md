# ÚLTIMA RUTA — estado y viabilidad

## Arquitectura actual

Aplicación Java 21/Maven; Swing organiza las pantallas, JavaFX genera la escena 3D, `roads` contiene el grafo y Dijkstra, y `ml` contiene ID3 educativo. Spring Boot expone opcionalmente una API REST. El escritorio ejecuta los servicios directamente. El historial usa SQLite en `~/.viaresiliente/scenarios.db` e importa una vez el JSON anterior. No se incluye ningún recurso web en el proyecto.

La red `red-sintetica-1`, sus distancias y posiciones son inventadas. La escena es ilustrativa; no corresponde a una ubicación peruana. El árbol ID3 se entrena con 16 ejemplos inventados. No hay un modelo predictivo validado ni datos meteorológicos o de elevación incorporados.

## Funcionalidades

| Área | Estado | Alcance y trabajo pendiente |
|---|---|---|
| Escritorio | Parcial | Swing con panel, simulador, laboratorio, historial, indicadores y datos. Faltan tema oscuro, administración y rediseño completo. |
| 3D | Parcial | JavaFX 3D, cámara, selección, vehículos y cierres; geometría ilustrativa. Faltan DEM, texturas geográficas, eventos ambientales, cámara de seguimiento e inspector completo. |
| Rutas | Implementado para grafo sintético | Dijkstra, cierres múltiples, desconexión y recuperación manual. Faltan tiempos, población y red real. |
| Historial | Parcial | SQLite local, búsqueda, ordenación, comparación, exportación y restauración para la versión actual de la red. Faltan paginación, eliminación y permisos. |
| 4R | Parcial | Conectividad desde origen y cantidad de tramos disponibles. Esta última no demuestra redundancia de rutas. Respuesta y rapidez no están medidas. No existe un analizador 4R previo en esta copia. |
| ML | Parcial | ID3 educativo y entrenamiento experimental desde CSV aportado por el usuario con evaluación temporal por fecha. MODELO NO VALIDADO; el modelo importado permanece en memoria. Faltan datasets verificados, validación externa, persistencia y registro de modelos. |
| Datos y GIS | Pendiente | No hay datos oficiales verificados, importadores, metadatos de licencia, DEM ni integración espacial. |
| Persistencia PostgreSQL/PostGIS | Pendiente | Requiere diseñar migraciones, configuración, permisos y pruebas con servidor real. No se presenta el historial local como PostGIS. |
| Seguridad | Pendiente | No hay usuarios ni control de acceso; ejecutar localmente. |

## Fuentes externas por evaluar

MTC/PROVÍAS, SENAMHI, CENEPRED, INDECI/SINPAD, NASA SRTM, Copernicus DEM, OpenStreetMap, INEI y RENIPRESS son candidatos de investigación, no datasets ya integrados. Antes de importar se debe documentar para cada producto concreto su URL, cobertura, fecha, licencia y calidad; validar coordenadas, cronología y permisos de uso. No inferir estado operativo por ausencia de reportes.

## Viabilidad y siguientes pasos

Para un gemelo territorial basado en evidencia se requieren un corredor elegido, derechos de acceso, geometría vial y activos verificables, DEM con licencia, datos de incidentes con fechas y validación espacial. El modelado y la evaluación temporal dependen de disponer de esas fuentes; sin ellas no se pueden afirmar predicciones ni rendimiento real. Se recomienda implementar repositorios transaccionales PostgreSQL/PostGIS y migraciones, importadores con trazabilidad y controles de calidad, y solo después construir modelos y métricas con separación temporal sin fuga de información.

El historial actual restaura datos de la red versionada guardada, pero no migra registros entre versiones del grafo. Deben realizarse copias de seguridad del archivo local. El guardado no proporciona concurrencia entre procesos ni control de acceso.
