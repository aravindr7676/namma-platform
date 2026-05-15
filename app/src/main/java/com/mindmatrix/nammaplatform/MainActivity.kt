package com.mindmatrix.nammaplatform

import android.app.Activity
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONException
import java.io.IOException
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var stationDropdownButton: TextView
    private lateinit var stationOptions: LinearLayout
    private lateinit var trainList: LinearLayout
    private lateinit var ttsButton: Button
    private lateinit var ttsStatus: TextView
    private lateinit var selectedTrainText: TextView
    private var textToSpeech: TextToSpeech? = null
    private var currentStation: Station? = null
    private var currentTrain: Train? = null
    private var kannadaVoiceReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        stationDropdownButton = findViewById(R.id.stationDropdownButton)
        stationOptions = findViewById(R.id.stationOptions)
        trainList = findViewById(R.id.trainList)
        ttsButton = findViewById(R.id.ttsButton)
        ttsStatus = findViewById(R.id.ttsStatus)
        selectedTrainText = findViewById(R.id.selectedTrainText)

        val stations = loadStationsOrFallback()
        setupStationPicker(stations)

        textToSpeech = TextToSpeech(this, this)
        ttsButton.setOnClickListener { speakCurrentTrain() }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            ttsStatus.text = getString(R.string.tts_not_ready)
            ttsButton.isEnabled = false
            return
        }

        val result = textToSpeech?.setLanguage(Locale("kn", "IN"))
        kannadaVoiceReady = result != TextToSpeech.LANG_MISSING_DATA &&
            result != TextToSpeech.LANG_NOT_SUPPORTED
        ttsStatus.text = if (kannadaVoiceReady) {
            getString(R.string.tts_ready)
        } else {
            getString(R.string.tts_install_kannada)
        }
        ttsButton.isEnabled = true
    }

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }

    private fun setupStationPicker(stations: List<Station>) {
        stationOptions.removeAllViews()
        stationDropdownButton.setOnClickListener {
            val isOpening = stationOptions.visibility != View.VISIBLE
            stationOptions.visibility = if (isOpening) View.VISIBLE else View.GONE
            currentStation?.let { updateStationButton(it, isOpening) }
        }

        stations.forEach { station ->
            val option = TextView(this).apply {
                text = "${station.nameKannada} / ${station.nameEnglish}"
                setTextColor(getColor(R.color.black))
                textSize = 17f
                setPadding(dp(14), 0, dp(14), 0)
                minHeight = dp(52)
                gravity = android.view.Gravity.CENTER_VERTICAL
                background = getDrawable(R.drawable.station_option_background)
                setOnClickListener {
                    selectStation(station)
                    stationOptions.visibility = View.GONE
                    updateStationButton(station, false)
                }
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
            }
            stationOptions.addView(option, params)
        }

        stations.firstOrNull()?.let { selectStation(it) }
    }

    private fun selectStation(station: Station) {
        currentStation = station
        updateStationButton(station, false)
        renderTrains(station.trains.take(3))
    }

    private fun updateStationButton(station: Station, isOpen: Boolean) {
        val stationName = "${station.nameKannada} / ${station.nameEnglish}"
        stationDropdownButton.text = if (isOpen) {
            getString(R.string.station_dropdown_open, stationName)
        } else {
            getString(R.string.station_dropdown_closed, stationName)
        }
    }

    private fun renderTrains(trains: List<Train>) {
        trainList.removeAllViews()
        currentTrain = trains.firstOrNull()
        currentTrain?.let { updateSelectedTrainText(it) }
        trains.forEachIndexed { index, train ->
            val row = layoutInflater.inflate(R.layout.item_train, trainList, false)
            row.findViewById<TextView>(R.id.trainName).text =
                getString(R.string.train_name, train.number, train.nameKannada, train.nameEnglish)
            row.findViewById<TextView>(R.id.platformText).text =
                getString(R.string.platform_info, train.platform)
            row.findViewById<TextView>(R.id.timeText).text =
                getString(R.string.departure_info, train.departure)
            row.findViewById<TextView>(R.id.coachStrip).text = train.coachSequence.joinToString("  ->  ")
            row.isSelected = index == 0
            row.setOnClickListener {
                currentTrain = train
                updateSelectedTrainText(train)
                updateSelectedRow(it)
            }
            trainList.addView(row)
        }
    }

    private fun updateSelectedTrainText(train: Train) {
        selectedTrainText.text = getString(
            R.string.selected_train,
            "${train.nameKannada} / ${train.nameEnglish}",
            train.platform
        )
    }

    private fun updateSelectedRow(selectedView: View) {
        for (i in 0 until trainList.childCount) {
            trainList.getChildAt(i).isSelected = trainList.getChildAt(i) == selectedView
        }
    }

    private fun speakCurrentTrain() {
        val station = currentStation ?: return
        val train = currentTrain ?: return
        val announcement = getString(
            R.string.kannada_announcement,
            station.nameKannada,
            train.nameKannada,
            train.platform,
            train.coachSequence.joinToString(", ")
        )
        textToSpeech?.speak(announcement, TextToSpeech.QUEUE_FLUSH, null, "namma-platform")
    }

    private fun loadStations(): List<Station> {
        val json = assets.open("stations.json").bufferedReader().use { it.readText() }
        val stationArray = JSONArray(json)
        return List(stationArray.length()) { index ->
            val stationObject = stationArray.getJSONObject(index)
            val trainArray = stationObject.getJSONArray("trains")
            Station(
                nameEnglish = stationObject.getString("nameEnglish"),
                nameKannada = stationObject.getString("nameKannada"),
                trains = List(trainArray.length()) { trainIndex ->
                    val trainObject = trainArray.getJSONObject(trainIndex)
                    val coachArray = trainObject.getJSONArray("coachSequence")
                    Train(
                        number = trainObject.getString("number"),
                        nameEnglish = trainObject.getString("nameEnglish"),
                        nameKannada = trainObject.getString("nameKannada"),
                        platform = trainObject.getInt("platform"),
                        departure = trainObject.getString("departure"),
                        coachSequence = List(coachArray.length()) { coachArray.getString(it) }
                    )
                }
            )
        }
    }

    private fun loadStationsOrFallback(): List<Station> {
        return try {
            loadStations().ifEmpty { fallbackStations() }
        } catch (error: IOException) {
            showFallbackNotice()
            fallbackStations()
        } catch (error: JSONException) {
            showFallbackNotice()
            fallbackStations()
        }
    }

    private fun showFallbackNotice() {
        ttsStatus.text = getString(R.string.data_fallback_notice)
    }

    private fun fallbackStations(): List<Station> {
        return listOf(
            Station(
                nameEnglish = "Mandya",
                nameKannada = "ಮಂಡ್ಯ",
                trains = listOf(
                    Train(
                        number = "16220",
                        nameEnglish = "Tirupati Express",
                        nameKannada = "ತಿರುಪತಿ ಎಕ್ಸ್‌ಪ್ರೆಸ್",
                        platform = 2,
                        departure = "06:40 PM",
                        coachSequence = listOf("Engine", "General", "Ladies", "S1", "S2", "S3")
                    ),
                    Train(
                        number = "07345",
                        nameEnglish = "Bengaluru MEMU",
                        nameKannada = "ಬೆಂಗಳೂರು ಮೆಮು",
                        platform = 1,
                        departure = "07:05 PM",
                        coachSequence = listOf("Engine", "General", "Ladies", "General")
                    ),
                    Train(
                        number = "06255",
                        nameEnglish = "Mysuru Passenger",
                        nameKannada = "ಮೈಸೂರು ಪ್ಯಾಸೆಂಜರ್",
                        platform = 3,
                        departure = "07:30 PM",
                        coachSequence = listOf("Engine", "General", "Ladies", "General", "Chair Car")
                    )
                )
            )
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}

data class Station(
    val nameEnglish: String,
    val nameKannada: String,
    val trains: List<Train>
)

data class Train(
    val number: String,
    val nameEnglish: String,
    val nameKannada: String,
    val platform: Int,
    val departure: String,
    val coachSequence: List<String>
)
