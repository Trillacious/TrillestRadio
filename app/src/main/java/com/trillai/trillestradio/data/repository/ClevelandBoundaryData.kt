package com.trillai.trillestradio.data.repository

import org.json.JSONArray
import org.json.JSONObject

/** Simplified geometry retrieved from Tennessee's official ArcGIS administrative-boundary service.
 * The source queries are retained here so the overlay can be verified and refreshed independently.
 */
object ClevelandBoundaryData {
    const val CITY_SOURCE_URL =
        "https://tnmap.tn.gov/arcgis/rest/services/ADMINISTRATIVE_BOUNDARIES/COUNTY_BOUNDARIES_AND_CITY_BOUNDARIES/MapServer/0/query?where=NAME%3D%27Cleveland%27&outFields=NAME&returnGeometry=true&outSR=4326&geometryPrecision=4&maxAllowableOffset=0.01&f=geojson"
    const val COUNTY_SOURCE_URL =
        "https://tnmap.tn.gov/arcgis/rest/services/ADMINISTRATIVE_BOUNDARIES/COUNTY_BOUNDARIES_AND_CITY_BOUNDARIES/MapServer/1/query?where=NAME20%3D%27Bradley%27&outFields=NAME20&returnGeometry=true&outSR=4326&geometryPrecision=4&maxAllowableOffset=0.01&f=geojson"

    const val GEOJSON = """{
  "type": "FeatureCollection",
  "features": [
    {
      "type": "Feature",
      "properties": {"name": "Cleveland, Tennessee", "source": "Tennessee ArcGIS City Boundaries"},
      "geometry": {
        "type": "Polygon",
        "coordinates": [[
          [-84.9179,35.198],[-84.8954,35.1897],[-84.91,35.1812],[-84.8919,35.1733],
          [-84.8966,35.1537],[-84.9477,35.1615],[-84.9715,35.1361],[-84.9512,35.1468],
          [-84.9392,35.1322],[-84.8995,35.1515],[-84.9178,35.1283],[-84.9091,35.1195],
          [-84.8902,35.1325],[-84.8864,35.1187],[-84.8615,35.1267],[-84.8563,35.1504],
          [-84.8248,35.1482],[-84.7887,35.2218],[-84.817,35.1891],[-84.8377,35.194],
          [-84.8175,35.2293],[-84.8446,35.2424],[-84.8128,35.2881],[-84.8619,35.2208],
          [-84.8933,35.2254],[-84.911,35.2044],[-84.9225,35.2158],[-84.9309,35.2029],
          [-84.9179,35.198]
        ]]
      }
    },
    {
      "type": "Feature",
      "properties": {"name": "Bradley County, Tennessee", "source": "Tennessee ArcGIS County Boundaries"},
      "geometry": {
        "type": "Polygon",
        "coordinates": [[
          [-85.0085,35.0927],[-84.9952,35.0752],[-85.0015,35.0457],[-84.9612,35.0152],
          [-84.977,34.9877],[-84.7759,34.9877],[-84.7353,35.0814],[-84.7474,35.086],
          [-84.6999,35.171],[-84.697,35.2284],[-84.716,35.2329],[-84.6975,35.2527],
          [-84.7404,35.2565],[-84.7526,35.274],[-84.7265,35.2763],[-84.7267,35.2907],
          [-84.7516,35.2881],[-84.8776,35.3579],[-84.8841,35.3292],[-84.9275,35.2889],
          [-84.9402,35.2977],[-85.0032,35.1961],[-85.0266,35.1362],[-85.0085,35.0927]
        ]]
      }
    }
  ]
}"""

    /** Adds custom polygon features while preserving the verified Cleveland/Bradley base overlay. */
    fun withCustomPolygons(customJson: String): String {
        if (customJson.isBlank()) return GEOJSON
        return runCatching {
            val base = JSONObject(GEOJSON)
            val custom = JSONObject(customJson)
            val baseFeatures = base.getJSONArray("features")
            val customFeatures = custom.optJSONArray("features") ?: return@runCatching GEOJSON
            for (index in 0 until customFeatures.length()) {
                val feature = customFeatures.optJSONObject(index) ?: continue
                val geometry = feature.optJSONObject("geometry") ?: continue
                val type = geometry.optString("type")
                if (type == "Polygon" || type == "MultiPolygon") baseFeatures.put(feature)
            }
            base.toString()
        }.getOrDefault(GEOJSON)
    }
}
