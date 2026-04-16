package com.example.para_app

import android.graphics.Color
import android.location.Location
import android.os.Bundle
import android.preference.PreferenceManager
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

class ProximityMapActivity : AppCompatActivity() {

    private lateinit var map: MapView

    private val stationCoordinates = mapOf(
        "Fernando Poe Jr." to Pair(14.6575, 121.0210), "Balintawak" to Pair(14.6573, 121.0035),
        "Monumento" to Pair(14.6540, 120.9839), "5th Avenue" to Pair(14.6444, 120.9835),
        "R. Papa" to Pair(14.6360, 120.9825), "Abad Santos" to Pair(14.6300, 120.9815),
        "Blumentritt" to Pair(14.6226, 120.9828), "Tayuman" to Pair(14.6167, 120.9824),
        "Bambang" to Pair(14.6111, 120.9822), "Doroteo Jose" to Pair(14.6054, 120.9818),
        "Carriedo" to Pair(14.5983, 120.9815), "Central Terminal" to Pair(14.5928, 120.9816),
        "U.N. Avenue" to Pair(14.5826, 120.9844), "Pedro Gil" to Pair(14.5772, 120.9878),
        "Quirino" to Pair(14.5702, 120.9916), "Vito Cruz" to Pair(14.5633, 120.9949),
        "Gil Puyat" to Pair(14.5542, 120.9975), "Libertad" to Pair(14.5476, 120.9986),
        "EDSA" to Pair(14.5385, 121.0006), "Baclaran" to Pair(14.5342, 120.9983),
        "Redemptorist" to Pair(14.5293, 120.9930), "MIA" to Pair(14.5240, 120.9915),
        "Asia World" to Pair(14.5120, 120.9880), "Ninoy Aquino" to Pair(14.5015, 120.9890),
        "Dr. Santos" to Pair(14.4715, 120.9910)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().load(applicationContext, PreferenceManager.getDefaultSharedPreferences(applicationContext))
        setContentView(R.layout.activity_proximity_map)

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        map = findViewById(R.id.proximityMapView)
        map.setMultiTouchControls(true)

        val userLat = intent.getDoubleExtra("USER_LAT", 14.5995)
        val userLng = intent.getDoubleExtra("USER_LNG", 120.9842)
        val userLocation = Location("").apply {
            latitude = userLat
            longitude = userLng
        }

        val userGeoPoint = GeoPoint(userLat, userLng)

        map.controller.setZoom(16.0)
        map.controller.setCenter(userGeoPoint)

        val userMarker = Marker(map).apply {
            position = userGeoPoint
            title = "You are here"
            val userIcon = resources.getDrawable(android.R.drawable.ic_menu_mylocation, null).mutate()
            userIcon.setTint(Color.BLUE)
            icon = userIcon
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        }
        map.overlays.add(userMarker)

        val searchRadiusMeters = 2000f

        for ((stationName, coords) in stationCoordinates) {
            val stationLoc = Location("").apply {
                latitude = coords.first
                longitude = coords.second
            }

            val distance = userLocation.distanceTo(stationLoc)

            if (distance <= searchRadiusMeters) {
                val stationMarker = Marker(map).apply {
                    position = GeoPoint(coords.first, coords.second)
                    title = "$stationName (${String.format("%.1f", distance / 1000)} km)"
                }
                map.overlays.add(stationMarker)
            }
        }

        map.invalidate() 
    }
}