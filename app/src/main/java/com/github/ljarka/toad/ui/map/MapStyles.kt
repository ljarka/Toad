package com.github.ljarka.toad.ui.map

/**
 * Calm Deep Forest vector map style powered by OpenFreeMap (OpenStreetMap vector tiles,
 * free & open-source, no API key — ADR-0002). Highlights forests, water, and woodland trails
 * while muting urban roads into a serene dark-green mindfulness palette.
 */
internal const val OSM_MAP_STYLE_JSON = """
{
  "version": 8,
  "name": "Toad Calm Forest",
  "glyphs": "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
  "sources": {
    "openmaptiles": {
      "type": "vector",
      "url": "https://tiles.openfreemap.org/planet"
    }
  },
  "layers": [
    {
      "id": "background",
      "type": "background",
      "paint": { "background-color": "#16291D" }
    },
    {
      "id": "landuse-residential",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "landuse",
      "filter": ["in", "class", "residential", "suburb", "neighbourhood"],
      "paint": { "fill-color": "#192D21", "fill-opacity": 0.6 }
    },
    {
      "id": "landcover-grass",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "landcover",
      "filter": ["in", "class", "grass", "farmland", "wetland"],
      "paint": { "fill-color": "#1B3324", "fill-opacity": 0.75 }
    },
    {
      "id": "park",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "park",
      "paint": { "fill-color": "#1E3B29", "fill-opacity": 0.85 }
    },
    {
      "id": "landcover-wood",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "landcover",
      "filter": ["==", "class", "wood"],
      "paint": { "fill-color": "#265338", "fill-opacity": 0.92 }
    },
    {
      "id": "landuse-forest",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "landuse",
      "filter": ["==", "class", "forest"],
      "paint": { "fill-color": "#2A5B3E", "fill-opacity": 0.9 }
    },
    {
      "id": "water",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "water",
      "paint": { "fill-color": "#143742" }
    },
    {
      "id": "waterway",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "waterway",
      "paint": {
        "line-color": "#1E5161",
        "line-width": ["interpolate", ["linear"], ["zoom"], 8, 1.0, 14, 2.8]
      }
    },
    {
      "id": "forest-paths",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "transportation",
      "filter": ["in", "class", "path", "track"],
      "paint": {
        "line-color": "#B39B7D",
        "line-opacity": 0.85,
        "line-dasharray": [2, 2],
        "line-width": ["interpolate", ["linear"], ["zoom"], 10, 0.9, 15, 2.2]
      }
    },
    {
      "id": "roads-minor",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "transportation",
      "filter": ["in", "class", "minor", "service", "tertiary"],
      "paint": {
        "line-color": "#385644",
        "line-width": ["interpolate", ["linear"], ["zoom"], 10, 0.8, 15, 2.5]
      }
    },
    {
      "id": "roads-major",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "transportation",
      "filter": ["in", "class", "secondary", "primary", "trunk", "motorway"],
      "paint": {
        "line-color": "#4A6E58",
        "line-width": ["interpolate", ["linear"], ["zoom"], 5, 1.0, 14, 3.6]
      }
    },
    {
      "id": "boundary-admin",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "boundary",
      "filter": ["==", "admin_level", 2],
      "paint": {
        "line-color": "#3C5E4A",
        "line-width": 1.2,
        "line-dasharray": [4, 3]
      }
    },
    {
      "id": "place-villages",
      "type": "symbol",
      "source": "openmaptiles",
      "source-layer": "place",
      "minzoom": 10,
      "filter": ["in", "class", "village", "hamlet", "suburb"],
      "layout": {
        "text-field": "{name}",
        "text-font": ["Noto Sans Regular"],
        "text-size": 11
      },
      "paint": {
        "text-color": "#9BB5A3",
        "text-halo-color": "#0E2116",
        "text-halo-width": 1.2
      }
    },
    {
      "id": "place-cities",
      "type": "symbol",
      "source": "openmaptiles",
      "source-layer": "place",
      "filter": ["in", "class", "city", "town"],
      "layout": {
        "text-field": "{name}",
        "text-font": ["Noto Sans Regular"],
        "text-size": ["interpolate", ["linear"], ["zoom"], 5, 11, 10, 14]
      },
      "paint": {
        "text-color": "#D4E4D8",
        "text-halo-color": "#0E2116",
        "text-halo-width": 1.4
      }
    }
  ]
}
"""
