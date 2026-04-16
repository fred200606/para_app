package com.example.para_app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.preference.PreferenceManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.abs

class LiveTrackingActivity : AppCompatActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var alertTriggered = false
    private var alertManager: CommuterAlertManager? = null
    private lateinit var notificationManager: NotificationManager
    private val TRACKING_NOTIFICATION_ID = 1001
    private val TRACKING_CHANNEL_ID = "live_tracking_channel"
    private lateinit var map: MapView
    private var userMarker: Marker? = null

    private val orderedStations = listOf(
        "Fernando Poe Jr.", "Balintawak", "Monumento", "5th Avenue", "R. Papa",
        "Abad Santos", "Blumentritt", "Tayuman", "Bambang", "Doroteo Jose",
        "Carriedo", "Central Terminal", "U.N. Avenue", "Pedro Gil", "Quirino",
        "Vito Cruz", "Gil Puyat", "Libertad", "EDSA", "Baclaran",
        "Redemptorist", "MIA", "Asia World", "Ninoy Aquino", "Dr. Santos"
    )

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

    private val stationTrivia = mapOf(
        "Fernando Poe Jr." to "Did you know? This station was formerly called Roosevelt and was renamed after the famous actor Fernando Poe Jr.",
        "Balintawak" to "Did you know? This station is near the historic Bonifacio Monument and serves as a major EDSA transport hub.",
        "Monumento" to "Did you know? Named after the Andres Bonifacio Monument located right beside it and is one of the busiest stations.",
        "5th Avenue" to "Did you know? This station serves a mix of residential and industrial areas in Caloocan.",
        "R. Papa" to "Did you know? This station is located in a densely populated residential district in Manila.",
        "Abad Santos" to "Did you know? Named after Chief Justice Jose Abad Santos, a WWII hero executed during the Japanese occupation.",
        "Blumentritt" to "Did you know? This station is named after Ferdinand Blumentritt, a close friend of Jose Rizal.",
        "Tayuman" to "Did you know? This station is near SM San Lazaro and several hospitals, making it a busy stop for shoppers and workers.",
        "Bambang" to "Did you know? This area is known as a hub for medical supplies and equipment in Manila.",
        "Doroteo Jose" to "Did you know? This station connects to LRT-2 Recto, making it a key transfer point for commuters.",
        "Carriedo" to "Did you know? This is the closest station to Quiapo Church and a gateway to Binondo Chinatown.",
        "Central Terminal" to "Did you know? This station is right next to Manila City Hall and close to Intramuros.",
        "U.N. Avenue" to "Did you know? This drops you right at Rizal Park (Luneta) and several national museums.",
        "Pedro Gil" to "Did you know? This station is commonly used by students from UP Manila and nearby universities.",
        "Quirino" to "Did you know? Named after President Elpidio Quirino and serves both residential and nightlife areas.",
        "Vito Cruz" to "Did you know? This is the primary station for DLSU and CSB students.",
        "Gil Puyat" to "Did you know? Formerly known as Buendia, this is a major hub for buses going to South Luzon.",
        "Libertad" to "Did you know? This is one of the quieter stations, mainly serving local markets and residents.",
        "EDSA" to "Did you know? This station connects to MRT-3 Taft Avenue, making it one of the busiest transfer points.",
        "Baclaran" to "Did you know? This station is famous for its proximity to Baclaran Church and busy flea markets.",
        "Redemptorist" to "Did you know? This station serves Entertainment City and the Aseana business district with modern facilities.",
        "MIA" to "Did you know? This station provides access to NAIA routes and coastal developments along Roxas Boulevard.",
        "Asia World" to "Did you know? This station is directly connected to the Parañaque Integrated Terminal Exchange (PITX), a major provincial bus hub.",
        "Ninoy Aquino" to "Did you know? This station improves access to residential areas and routes leading to NAIA.",
        "Dr. Santos" to "Did you know? Formerly called Sucat, this is the current southern terminal of LRT-1."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().load(applicationContext, PreferenceManager.getDefaultSharedPreferences(applicationContext))

        setContentView(R.layout.activity_live_tracking)

        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createTrackingNotificationChannel()

        val serviceIntent = Intent(this, CommuterForegroundService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }

        val targetStation = intent.getStringExtra("TARGET_STATION") ?: "Baclaran"
        val alertZoneString = intent.getStringExtra("ALERT_ZONE") ?: "300 Meters"
        var alertDistanceThreshold = alertZoneString.split(" ")[0].toFloatOrNull() ?: 300f

        if (alertDistanceThreshold < 50f) {
            alertDistanceThreshold = 50f
        }

        val tvStation = findViewById<TextView>(R.id.tvTargetStation)
        val tvDistanceLeft = findViewById<TextView>(R.id.tvDistanceLeft)
        val tvPassing = findViewById<TextView>(R.id.tvCurrentPassingStation)
        val tvStops = findViewById<TextView>(R.id.tvStopsLeft)
        val tvTrivia = findViewById<TextView>(R.id.tvTrivia)
        val btnStop = findViewById<Button>(R.id.btnStopTracking)

        map = findViewById(R.id.mapView)
        setupMap()
        drawLrtRoute()

        tvStation.text = "To: $targetStation"

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                for (location in locationResult.locations) {

                    val userGeoPoint = GeoPoint(location.latitude, location.longitude)

                    if (userMarker == null) {
                        userMarker = Marker(map)

                        val originalDrawable = resources.getDrawable(R.drawable.your_train_image, null)
                        val bitmap = (originalDrawable as android.graphics.drawable.BitmapDrawable).bitmap
                        val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, 100, 100, true)
                        userMarker?.icon = android.graphics.drawable.BitmapDrawable(resources, scaledBitmap)

                        userMarker?.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        userMarker?.infoWindow = null
                        map.overlays.add(userMarker)
                    }

                    userMarker?.position = userGeoPoint
                    map.controller.animateTo(userGeoPoint)
                    map.invalidate()


                    var closestStationToUser = "Unknown"
                    var shortestDistanceToUser = Float.MAX_VALUE
                    var distanceToTarget = 0f

                    for ((stationName, coords) in stationCoordinates) {
                        val stationLoc = Location("").apply {
                            latitude = coords.first
                            longitude = coords.second
                        }

                        val dist = location.distanceTo(stationLoc)

                        if (dist < shortestDistanceToUser) {
                            shortestDistanceToUser = dist
                            closestStationToUser = stationName
                        }

                        if (stationName == targetStation) {
                            distanceToTarget = dist
                        }
                    }

                    tvDistanceLeft.text = "Distance: ${distanceToTarget.toInt()}m"
                    tvPassing.text = "Currently passing: $closestStationToUser"
                    val funFact = stationTrivia[closestStationToUser] ?: "Enjoy your ride on the LRT-1!"
                    tvTrivia.text = funFact

                    var stopsLeft = 0 
                    val currentIndex = orderedStations.indexOf(closestStationToUser)
                    val targetIndex = orderedStations.indexOf(targetStation)

                    if (currentIndex != -1 && targetIndex != -1) {
                        stopsLeft = abs(targetIndex - currentIndex)

                        if (stopsLeft == 0) {
                            tvStops.text = "Stops remaining: Arriving!"
                            tvStops.setTextColor(android.graphics.Color.parseColor("#CC0000"))
                        } else {
                            tvStops.text = "Stops remaining: $stopsLeft"
                        }
                    }

                    val shortText = if (stopsLeft == 0) "Arriving at destination!" else "Passing: $closestStationToUser • Stops: $stopsLeft"
                    val expandedText = "$shortText\n\n💡 $funFact"

                    val notificationBuilder = NotificationCompat.Builder(this@LiveTrackingActivity, TRACKING_CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                        .setContentTitle("To: $targetStation (${distanceToTarget.toInt()}m)")
                        .setContentText(shortText) 
                        .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText)) 
                        .setOngoing(true)
                        .setOnlyAlertOnce(true)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

                    notificationManager.notify(TRACKING_NOTIFICATION_ID, notificationBuilder.build())

                    if (distanceToTarget <= alertDistanceThreshold && !alertTriggered) {
                        alertTriggered = true

                        alertManager = CommuterAlertManager(this@LiveTrackingActivity)
                        alertManager?.triggerMultimodalAlert(targetStation, "${distanceToTarget.toInt()}m")
                    }
                }
            }
        }

        startLocationUpdates()

        btnStop.setOnClickListener {
            alertManager?.stopAlerts()

            notificationManager.cancel(TRACKING_NOTIFICATION_ID)

            stopService(Intent(this@LiveTrackingActivity, CommuterForegroundService::class.java))

            fusedLocationClient.removeLocationUpdates(locationCallback)
            finish()
        }
    }

    private fun setupMap() {
        map.setMultiTouchControls(true)
        val mapController = map.controller
        mapController.setZoom(15.0)

        val startPoint = GeoPoint(14.5995, 120.9842)
        mapController.setCenter(startPoint)
    }

    private fun drawLrtRoute() {
        val routePoints = ArrayList<GeoPoint>()

        for (stationName in orderedStations) {
            val coords = stationCoordinates[stationName]
            if (coords != null) {
                routePoints.add(GeoPoint(coords.first, coords.second))
            }
        }

        val line = Polyline(map)
        line.setPoints(routePoints)
        line.color = android.graphics.Color.parseColor("#E53935") 
        line.width = 10f
        map.overlays.add(line)
    }

    private fun createTrackingNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                TRACKING_CHANNEL_ID,
                "Live Commute Status",
                NotificationManager.IMPORTANCE_LOW 
            ).apply {
                description = "Shows your live distance and stops remaining on the lock screen."
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        super.onPause()
        map.onPause()
    }

    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000)
            .setWaitForAccurateLocation(false)
            .setMinUpdateIntervalMillis(3000)
            .build()

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        alertManager?.stopAlerts()
        notificationManager.cancel(TRACKING_NOTIFICATION_ID)

        stopService(Intent(this, CommuterForegroundService::class.java))

        fusedLocationClient.removeLocationUpdates(locationCallback)
    }
}