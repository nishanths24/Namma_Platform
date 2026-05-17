package com.example.nammaplatform

import android.app.TimePickerDialog
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

// 1. Updated Data Class with trainNumber and route
data class Train(
    val trainNumber: String,
    val route: String,
    val trainName: String,
    val time: String,
    val platform: String,
    val kannadaTts: String,
    val coaches: List<String>
)

data class Station(
    val stationName: String,
    val trains: List<Train>
)

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var spinnerStations: Spinner? = null
    private var trainsContainer: LinearLayout? = null
    private var btnSelectTime: Button? = null

    private var stationList = mutableListOf<Station>()
    private var isTtsReady = false

    private var selectedHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    private var activeSpeakerButton: Button? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 2. Load the Greeting from LoginActivity
        val tvGreeting = findViewById<TextView>(R.id.tvGreeting)
        val sharedPreferences = getSharedPreferences("NammaAppPrefs", Context.MODE_PRIVATE)
        val savedJsonString = sharedPreferences.getString("USER_PROFILE_JSON", null)

        if (savedJsonString != null) {
            val userJson = JSONObject(savedJsonString)
            val userName = userJson.getString("name")
            tvGreeting?.text = "Namaskara, $userName! 👋"
        }

        spinnerStations = findViewById(R.id.spinnerStations)
        trainsContainer = findViewById(R.id.trainsContainer)
        btnSelectTime = findViewById(R.id.btnSelectTime)

        tts = TextToSpeech(this, this)

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                runOnUiThread {
                    activeSpeakerButton?.text = "🔇 ಕೇಳಿ"
                    activeSpeakerButton = null
                }
            }

            override fun onError(utteranceId: String?) {
                runOnUiThread {
                    activeSpeakerButton?.text = "🔇 ಕೇಳಿ"
                    activeSpeakerButton = null
                }
            }
        })

        btnSelectTime?.text = String.format("%02d:00 🕒", selectedHour)

        loadJsonData()
        setupSpinner()
        setupTimePicker()
    }

    private fun loadJsonData() {
        try {
            val jsonString = assets.open("train_data.json").bufferedReader().use { it.readText() }
            val jsonObject = JSONObject(jsonString)
            val stationsArray = jsonObject.getJSONArray("stations")

            stationList.add(Station("Select a Station...", emptyList()))

            for (i in 0 until stationsArray.length()) {
                val s = stationsArray.getJSONObject(i)
                val trainArray = s.getJSONArray("trains")
                val trainsForStation = mutableListOf<Train>()

                for (j in 0 until trainArray.length()) {
                    val t = trainArray.getJSONObject(j)
                    val coachList = mutableListOf<String>()
                    val coachJson = t.getJSONArray("coaches")
                    for (k in 0 until coachJson.length()) coachList.add(coachJson.getString(k))

                    // 3. Extract the new data from JSON
                    trainsForStation.add(
                        Train(
                            trainNumber = t.getString("train_number"),
                            route = t.getString("route"),
                            trainName = t.getString("train_name"),
                            time = t.getString("time"),
                            platform = t.getString("platform"),
                            kannadaTts = t.getString("kannada_tts"),
                            coaches = coachList
                        )
                    )
                }
                stationList.add(Station(s.getString("station_name"), trainsForStation))
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error loading JSON: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupSpinner() {
        val stationNames = stationList.map { it.stationName }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, stationNames)
        spinnerStations?.adapter = adapter

        spinnerStations?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                tts?.stop()
                activeSpeakerButton = null

                if (position == 0) {
                    trainsContainer?.removeAllViews()
                } else {
                    drawTrainsForStation(stationList[position])
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupTimePicker() {
        btnSelectTime?.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, _ ->
                selectedHour = hour
                btnSelectTime?.text = String.format("%02d:00 🕒", hour)

                val currentPosition = spinnerStations?.selectedItemPosition ?: 0
                if (currentPosition > 0) {
                    drawTrainsForStation(stationList[currentPosition])
                }
            }, cal.get(Calendar.HOUR_OF_DAY), 0, true).show()
        }
    }

    private fun drawTrainsForStation(station: Station) {
        trainsContainer?.removeAllViews()
        val inflater = LayoutInflater.from(this)

        val filteredTrains = station.trains.filter { train ->
            val trainHour = train.time.split(":")[0].toInt()
            trainHour >= selectedHour
        }

        if (filteredTrains.isEmpty()) {
            val emptyMessage = TextView(this).apply {
                text = "No trains departing after ${String.format("%02d:00", selectedHour)}"
                setTextColor(Color.WHITE)
                textSize = 16f
                gravity = Gravity.CENTER
                setPadding(0, 40, 0, 0)
            }
            trainsContainer?.addView(emptyMessage)
            return
        }

        for (train in filteredTrains) {
            val cardView = inflater.inflate(R.layout.train_card, trainsContainer, false)

            // 4. Find all the Views inside the card
            val tvTime = cardView.findViewById<TextView>(R.id.cardTime)
            val tvName = cardView.findViewById<TextView>(R.id.cardTrainName)
            val tvNumber = cardView.findViewById<TextView>(R.id.cardTrainNumber)
            val tvRoute = cardView.findViewById<TextView>(R.id.cardRoute)
            val tvPlatform = cardView.findViewById<TextView>(R.id.cardPlatform)
            val btnSpeak = cardView.findViewById<Button>(R.id.cardBtnSpeak)
            val coachContainer = cardView.findViewById<LinearLayout>(R.id.cardCoachContainer)

            // 5. SET the text to overwrite the XML placeholders!
            tvTime.text = train.time
            tvName.text = train.trainName
            tvNumber.text = train.trainNumber
            tvRoute.text = train.route
            tvPlatform.text = "🟡 Platform: ${train.platform}"

            btnSpeak.text = "🔇 ಕೇಳಿ"

            btnSpeak.setOnClickListener {
                if (isTtsReady) {
                    if (activeSpeakerButton == btnSpeak) {
                        tts?.stop()
                        btnSpeak.text = "🔇 ಕೇಳಿ"
                        activeSpeakerButton = null
                    } else {
                        tts?.stop()
                        activeSpeakerButton?.text = "🔇 ಕೇಳಿ"

                        activeSpeakerButton = btnSpeak
                        btnSpeak.text = "🔊 ನಿಲ್ಲಿಸಿ"

                        tts?.speak(train.kannadaTts, TextToSpeech.QUEUE_FLUSH, null, "TTS_ID")
                    }
                }
            }

            for (coach in train.coaches) {
                val coachView = TextView(this).apply {
                    text = coach
                    textSize = 14f
                    setTextColor(Color.parseColor("#002244"))
                    setBackgroundColor(Color.parseColor(if (coach == "General") "#FFD700" else "#CCCCCC"))
                    setPadding(24, 16, 24, 16)
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(8, 0, 8, 0) }
                }
                coachContainer.addView(coachView)
            }

            trainsContainer?.addView(cardView)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setLanguage(Locale("kn", "IN"))
            isTtsReady = true
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}