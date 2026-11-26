# ÚLTIMA RUTA — modernization status

## Implemented in this increment

* Both 3D views share procedural textured terrain and selectable triangle-mesh
  road surfaces, an illustrative stream and bridge, and a health-center marker.
  The terrain has no geographic coordinates or real elevation and keeps flat
  corridors around the existing straight graph edges. It is not an engineering
  terrain model; curved graded roads and detailed vehicle models remain pending.
* Recovery options are evaluated against the existing Dijkstra road graph.
  For each closed edge the planner evaluates reopening that edge alone, ranks
  destination reachability first, then the number of nodes reachable from the
  selected origin, then route distance, and finally the edge ID. It does not
  assess repair time, cost, safety, asset condition or multiple-edge recovery.
  The simulator displays the best option and its recovery control reopens it;
  running the scenario remains necessary to save the resulting simulation.
* Scenario records are stored in a local SQLite database; existing JSON history
  is imported once without modifying the original file. GIS import is pending.

## Source review, not imported datasets

* [OpenStreetMap copyright and licence](https://www.openstreetmap.org/copyright):
  OSM data is available under ODbL, with attribution and share-alike conditions.
  A particular extract, date, geographic coverage and licensing obligations
  still need verification before use.
* [NASA Earthdata SRTM](https://www.earthdata.nasa.gov/data/instruments/srtm):
  source for elevation products. The appropriate product, spatial coverage,
  resolution, vertical datum, access and licence must be verified individually.

No geographical data has been downloaded or represented as real. MTC,
PROVÍAS, Geofabrik, Copernicus, SENAMHI, SIGRID, SINPAD, INEI and health
registries still require dataset-level access, licence, currency and coverage
reviews. Raster/vector import, CRS transformation and provenance are pending.

## Outstanding acceptance criteria

This increment is not a complete platform. Detailed curved, graded road
geometry; bridges, rivers, assets, textures and weather; event timelines and
advanced cameras; a measured JavaFX/jMonkeyEngine comparison; a spatial database;
real-data ML; and end-to-end Windows/NetBeans visual and performance testing
remain outstanding. Existing graphics and the current ID3 model are educational,
not validated physical or predictive models.

## Verification

On 2026-11-21 the project was packaged with Java 21 and the Maven bundled with
NetBeans. The normal suite reported 27 tests, 0 failures and 1 skipped optional
3D test. The optional `Road3DAnimationTest` was then explicitly enabled and
passed. The packaged desktop application was launched and its window reported
that it was responding. This does not constitute a visual quality or full
interactive acceptance review.
