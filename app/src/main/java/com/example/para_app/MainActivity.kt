package com.example.para_app

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.bottomnavigation.BottomNavigationView
import android.location.Geocoder
import android.app.Activity
import android.media.RingtoneManager
import android.net.Uri
import android.util.TypedValue
import android.view.Gravity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SwitchCompat
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan

class MainActivity : AppCompatActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var ringtoneLauncher: ActivityResultLauncher<Intent>
    private var btnSelectRingtone: Button? = null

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
        setContentView(R.layout.activity_main)

        ringtoneLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val uri: Uri? = result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                val prefs = getSharedPreferences("ParaAppPrefs", Context.MODE_PRIVATE)

                if (uri != null) {
                    prefs.edit().putString("PREF_RINGTONE_URI", uri.toString()).apply()
                    val ringtone = RingtoneManager.getRingtone(this, uri)
                    btnSelectRingtone?.text = ringtone.getTitle(this)
                } else {
                    prefs.edit().putString("PREF_RINGTONE_URI", "Silent").apply()
                    btnSelectRingtone?.text = "Silent"
                }
            }
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        val fragmentContainer = findViewById<ViewGroup>(R.id.fragment_container)

        val homeView = layoutInflater.inflate(R.layout.fragment_home, fragmentContainer, true)
        setupHomeTab(homeView)

        bottomNavigation.setOnItemSelectedListener { item ->
            fragmentContainer.removeAllViews()

            when (item.itemId) {
                R.id.nav_home -> {
                    val view = layoutInflater.inflate(R.layout.fragment_home, fragmentContainer, true)
                    setupHomeTab(view)
                    true
                }
                R.id.nav_train -> {
                    val view = layoutInflater.inflate(R.layout.fragment_tracking_setup, fragmentContainer, true)
                    setupTrackingButton(view)
                    true
                }
                R.id.nav_settings -> {
                    val view = layoutInflater.inflate(R.layout.fragment_settings, fragmentContainer, true)
                    setupSettingsTab(view)
                    true
                }
                else -> false
            }
        }
    }

    private fun setupHomeTab(view: View) {
        val btnAddRoute = view.findViewById<TextView>(R.id.btnAddSavedRoute)
        val gridRoutes = view.findViewById<GridLayout>(R.id.gridSavedRoutes)

        refreshSavedRoutesUI(gridRoutes)

        btnAddRoute.setOnClickListener {
            showAddRouteDialog(gridRoutes)
        }

        val tvNearest = view.findViewById<TextView>(R.id.tvNearestStation)

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            tvNearest.text = "Detecting location..."

            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { userLocation ->
                    if (userLocation != null) {
                        var closestStationName = "Unknown"
                        var shortestDistance = Float.MAX_VALUE

                        for ((stationName, coords) in stationCoordinates) {
                            val stationLocation = Location("").apply {
                                latitude = coords.first
                                longitude = coords.second
                            }

                            val distance = userLocation.distanceTo(stationLocation)
                            if (distance < shortestDistance) {
                                shortestDistance = distance
                                closestStationName = stationName
                            }
                        }

                        val km = String.format("%.1f", shortestDistance / 1000)
                        val fullText = "📍 $closestStationName\n--$km km away--\n[ Tap to view map ]"
                        val spannable = SpannableString(fullText)
                        
                        tvNearest.setTextColor(android.graphics.Color.BLACK)
                        tvNearest.textSize = 20f
                        tvNearest.setTypeface(null, android.graphics.Typeface.BOLD)
                        
                        val kmAwayStart = fullText.indexOf("--$km km away--")
                        if (kmAwayStart >= 0) {
                            val kmAwayEnd = kmAwayStart + "--$km km away--".length
                            spannable.setSpan(
                                ForegroundColorSpan(android.graphics.Color.parseColor("#616161")),
                                kmAwayStart,
                                kmAwayEnd,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                            )
                            spannable.setSpan(
                                RelativeSizeSpan(0.80f),
                                kmAwayStart,
                                kmAwayEnd,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                            )
                        }
                        
                        val tapToViewStart = fullText.indexOf("[ Tap to view map ]")
                        if (tapToViewStart >= 0) {
                            val tapToViewEnd = tapToViewStart + "[ Tap to view map ]".length
                            spannable.setSpan(
                                ForegroundColorSpan(android.graphics.Color.parseColor("#0D47A1")),
                                tapToViewStart,
                                tapToViewEnd,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                            )
                            spannable.setSpan(
                                RelativeSizeSpan(0.85f),
                                tapToViewStart,
                                tapToViewEnd,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                            )
                        }
                        
                        tvNearest.text = spannable

                        tvNearest.setOnClickListener {
                            val intent = Intent(this@MainActivity, ProximityMapActivity::class.java)
                            intent.putExtra("USER_LAT", userLocation.latitude)
                            intent.putExtra("USER_LNG", userLocation.longitude)
                            startActivity(intent)
                        }

                    } else {
                        tvNearest.text = "Ensure GPS is turned on."
                    }
                }
        } else {
            tvNearest.text = "GPS Permission Required"
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 100)
        }

        val etSearch = view.findViewById<android.widget.EditText>(R.id.etSearchLandmark)
        val btnSearch = view.findViewById<Button>(R.id.btnSearchLandmark)
        val tvResult = view.findViewById<TextView>(R.id.tvSearchResult)

        btnSearch.setOnClickListener {
            val query = etSearch.text.toString()

            if (query.isBlank()) {
                tvResult.text = "Please enter a place first!"
                return@setOnClickListener
            }

            tvResult.text = "Searching..."

            try {
                val geocoder = Geocoder(this)
                val addresses = geocoder.getFromLocationName("$query, Metro Manila, Philippines", 1)

                if (addresses != null && addresses.isNotEmpty()) {
                    val location = addresses[0]
                    val landmarkLocation = Location("").apply {
                        latitude = location.latitude
                        longitude = location.longitude
                    }

                    var closestStationName = "Unknown"
                    var shortestDistance = Float.MAX_VALUE

                    for ((stationName, coords) in stationCoordinates) {
                        val stationLoc = Location("").apply {
                            latitude = coords.first
                            longitude = coords.second
                        }

                        val distance = landmarkLocation.distanceTo(stationLoc)
                        if (distance < shortestDistance) {
                            shortestDistance = distance
                            closestStationName = stationName
                        }
                    }

                    val km = String.format("%.1f", shortestDistance / 1000)
                    tvResult.text = "Closest Station to '$query':\n📍 $closestStationName ($km km walk)"
                    tvResult.setTextColor(android.graphics.Color.BLACK)
                    tvResult.setTypeface(null, android.graphics.Typeface.BOLD)

                } else {
                    tvResult.text = "Could not find that location. Try being more specific!"
                }
            } catch (e: Exception) {
                tvResult.text = "Search failed. Check internet connection."
            }
        }
    }

    private fun setupTrackingButton(view: View) {
        val lrt1Stations = stationCoordinates.keys.toTypedArray()
        val adapter = ArrayAdapter(this, R.layout.spinner_item, lrt1Stations)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        val spinnerCurrent = view.findViewById<Spinner>(R.id.spinnerCurrentStation)
        val spinnerTarget = view.findViewById<Spinner>(R.id.spinnerTargetStation)
        spinnerCurrent.adapter = adapter
        spinnerTarget.adapter = adapter

        val radioGroup = view.findViewById<RadioGroup>(R.id.radioGroupAlertZone)
        val startButton = view.findViewById<View>(R.id.btnStartTracking)

        startButton.setOnClickListener {
            val targetStation = spinnerTarget.adapter.getItem(spinnerTarget.selectedItemPosition).toString()
            val selectedRadioId = radioGroup.checkedRadioButtonId

            if (selectedRadioId == -1) {
                Toast.makeText(this, "Please select an Alert Zone!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedRadioButton = view.findViewById<RadioButton>(selectedRadioId)
            val alertZone = selectedRadioButton.text.toString()

            val intent = Intent(this, LiveTrackingActivity::class.java)
            intent.putExtra("TARGET_STATION", targetStation)
            intent.putExtra("ALERT_ZONE", alertZone)
            startActivity(intent)
        }
    }

    private fun refreshSavedRoutesUI(grid: GridLayout) {
        grid.removeAllViews()
        val prefs = getSharedPreferences("ParaAppPrefs", Context.MODE_PRIVATE)
        val savedRoutes = (prefs.getStringSet("SAVED_ROUTES", mutableSetOf()) ?: mutableSetOf()).toMutableList().sorted()

        if (savedRoutes.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = "No saved routes yet. Tap '+ ADD' to create one."
                setTextColor(android.graphics.Color.GRAY)
                setPadding(32, 32, 32, 32)
                gravity = Gravity.CENTER
                layoutParams = GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f)
                ).apply {
                    width = GridLayout.LayoutParams.MATCH_PARENT
                }
            }
            grid.addView(emptyText)
            return
        }

        val margin = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 6f, resources.displayMetrics).toInt()
        val buttonHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 84f, resources.displayMetrics).toInt()
        val buttonWidth = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 148f, resources.displayMetrics).toInt()

        for (route in savedRoutes) {
            val btn = Button(this).apply {
                text = route
                isAllCaps = false
                textSize = 12.5f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(android.graphics.Color.parseColor("#1976D2"))
                gravity = Gravity.CENTER
                setPadding(16, 8, 16, 8)

                val shape = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16f, resources.displayMetrics) 
                    setColor(android.graphics.Color.WHITE) 
                    setStroke(
                        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1.5f, resources.displayMetrics).toInt(),
                        android.graphics.Color.parseColor("#1976D2")
                    )
                }
                background = shape
                stateListAnimator = null 
                elevation = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 2f, resources.displayMetrics)

                val params = GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED)
                ).apply {
                    width = buttonWidth
                    height = buttonHeight
                    setMargins(margin, margin, margin, margin)
                }
                layoutParams = params

                setOnClickListener {
                    val targetStation = route.split(" to ")[1]
                    val intent = Intent(this@MainActivity, LiveTrackingActivity::class.java)
                    intent.putExtra("TARGET_STATION", targetStation)
                    intent.putExtra("ALERT_ZONE", "300 Meters")
                    startActivity(intent)
                }

                setOnLongClickListener {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Delete Route")
                        .setMessage("Are you sure you want to remove '$route'?")
                        .setPositiveButton("Delete") { _, _ ->
                            val currentRoutes = prefs.getStringSet("SAVED_ROUTES", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
                            currentRoutes.remove(route)
                            prefs.edit().putStringSet("SAVED_ROUTES", currentRoutes).apply()
                            refreshSavedRoutesUI(grid)
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                    true
                }
            }
            grid.addView(btn)
        }
    }

    private fun showAddRouteDialog(grid: GridLayout) {
        val lrt1Stations = stationCoordinates.keys.toTypedArray()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(60, 40, 60, 10)
        }

        val startLabel = TextView(this).apply { text = "Starting Station:" }
        val spinnerStart = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, lrt1Stations)
        }

        val endLabel = TextView(this).apply {
            text = "Destination Station:"
            setPadding(0, 30, 0, 0)
        }
        val spinnerEnd = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, lrt1Stations)
        }

        layout.addView(startLabel)
        layout.addView(spinnerStart)
        layout.addView(endLabel)
        layout.addView(spinnerEnd)

        AlertDialog.Builder(this)
            .setTitle("Create Custom Route")
            .setView(layout)
            .setPositiveButton("Save Route") { _, _ ->
                val start = spinnerStart.selectedItem.toString()
                val end = spinnerEnd.selectedItem.toString()

                if (start == end) {
                    Toast.makeText(this, "Stations cannot be the same!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val routeString = "$start to $end"

                val prefs = getSharedPreferences("ParaAppPrefs", Context.MODE_PRIVATE)
                val currentRoutes = prefs.getStringSet("SAVED_ROUTES", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
                currentRoutes.add(routeString)

                prefs.edit().putStringSet("SAVED_ROUTES", currentRoutes).apply()
                refreshSavedRoutesUI(grid)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setupSettingsTab(view: View) {
        val switchVibration = view.findViewById<SwitchCompat>(R.id.switchVibration)
        val switchAudio = view.findViewById<SwitchCompat>(R.id.switchAudio)
        btnSelectRingtone = view.findViewById(R.id.btnSelectRingtone)
        val btnTestAlert = view.findViewById<Button>(R.id.btnTestAlert)
        val btnStopTest = view.findViewById<Button>(R.id.btnStopTest)

        val prefs = getSharedPreferences("ParaAppPrefs", Context.MODE_PRIVATE)

        switchVibration.isChecked = prefs.getBoolean("PREF_VIBRATE", true)
        switchAudio.isChecked = prefs.getBoolean("PREF_AUDIO", true)

        val savedUriString = prefs.getString("PREF_RINGTONE_URI", null)
        if (savedUriString != null && savedUriString != "Silent") {
            val uri = Uri.parse(savedUriString)
            val ringtone = RingtoneManager.getRingtone(this, uri)
            btnSelectRingtone?.text = ringtone.getTitle(this) ?: "Custom Ringtone"
        } else if (savedUriString == "Silent") {
            btnSelectRingtone?.text = "Silent"
        }

        switchVibration.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("PREF_VIBRATE", isChecked).apply()
        }

        switchAudio.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("PREF_AUDIO", isChecked).apply()
        }

        btnSelectRingtone?.setOnClickListener {
            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_NOTIFICATION)
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)

            val currentUriStr = prefs.getString("PREF_RINGTONE_URI", null)
            if (currentUriStr != null && currentUriStr != "Silent") {
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(currentUriStr))
            }

            ringtoneLauncher.launch(intent)
        }

        btnTestAlert.setOnClickListener {
            val alertManager = CommuterAlertManager(this)
            alertManager.triggerMultimodalAlert("Test Station", "0m", true)
        }

        btnStopTest.setOnClickListener {
            val alertManager = CommuterAlertManager(this)
            alertManager.stopAlerts()
            Toast.makeText(this, "All test alerts stopped", Toast.LENGTH_SHORT).show()
        }
    }
}