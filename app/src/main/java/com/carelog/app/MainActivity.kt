package com.carelog.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var database: CareLogDatabase
    private lateinit var pageTitle: TextView
    private lateinit var pageBody: LinearLayout
    private var selectedTab = Tab.HOME

    private enum class Tab(val label: String) {
        HOME("Home"),
        HEALTH("Health"),
        MEDICATIONS("Medicines"),
        APPOINTMENTS("Visits")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        database = CareLogDatabase(this)
        MedicationReminderScheduler.ensureChannel(this)
        render()
    }

    override fun onDestroy() {
        database.close()
        super.onDestroy()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(CANVAS)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(12))
        }
        header.addView(text("CARELOG", 12, TEAL, bold = true))
        pageTitle = text(selectedTab.label, 26, INK, bold = true)
        header.addView(pageTitle)
        root.addView(header)

        val scrollView = ScrollView(this)
        pageBody = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(4), dp(18), dp(18))
        }
        scrollView.addView(pageBody)
        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        root.addView(buildNavigation())
        setContentView(root)
        renderPage()
    }

    private fun buildNavigation(): View {
        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(WHITE)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            elevation = dp(8).toFloat()
        }
        Tab.values().forEach { tab ->
            val item = TextView(this).apply {
                text = tab.label
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(12), dp(4), dp(12))
                setTextColor(if (tab == selectedTab) TEAL else MUTED)
                setOnClickListener {
                    if (selectedTab != tab) {
                        selectedTab = tab
                        render()
                    }
                }
            }
            navigation.addView(
                item,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
        return navigation
    }

    private fun renderPage() {
        pageBody.removeAllViews()
        when (selectedTab) {
            Tab.HOME -> renderHome()
            Tab.HEALTH -> renderHealth()
            Tab.MEDICATIONS -> renderMedications()
            Tab.APPOINTMENTS -> renderAppointments()
        }
    }

    private fun renderHome() {
        val name = getProfileValue("name").ifBlank { "there" }
        pageBody.addView(card {
            addView(text("Good day, $name", 21, INK, bold = true))
            addView(text("Keep your personal health information in one place.", 14, MUTED))
            addView(
                actionButton("Edit health profile", TEAL) { showProfileDialog() },
                spacedTop()
            )
        })

        val measurements = database.measurements()
        val medications = database.medications()
        val appointments = database.appointments()
        pageBody.addView(
            text("Your overview", 18, INK, bold = true),
            spacedTop()
        )
        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stats.addView(statCard("Measurements", measurements.size.toString()), weightParams())
        stats.addView(statCard("Medicines", medications.size.toString()), weightParams())
        stats.addView(statCard("Visits", appointments.size.toString()), weightParams())
        pageBody.addView(stats)

        pageBody.addView(
            text("Recent health readings", 18, INK, bold = true),
            spacedTop()
        )
        if (measurements.isEmpty()) {
            pageBody.addView(emptyCard("No readings yet. Add your first measurement to begin."))
        } else {
            measurements.take(3).forEach { pageBody.addView(measurementCard(it)) }
        }

        pageBody.addView(
            text("Next appointment", 18, INK, bold = true),
            spacedTop()
        )
        val nextAppointment = appointments.firstOrNull()
        pageBody.addView(
            if (nextAppointment == null) {
                emptyCard("No appointments saved yet.")
            } else {
                appointmentCard(nextAppointment)
            }
        )
        pageBody.addView(
            text(
                "CareLog stores information on this device. It is a personal organizer, not medical advice.",
                12,
                MUTED
            ),
            spacedTop()
        )
    }

    private fun renderHealth() {
        pageBody.addView(
            text("Record blood pressure, pulse, or body weight. Add notes if useful.", 14, MUTED)
        )
        pageBody.addView(
            actionButton("＋  Add a measurement", TEAL) { showMeasurementTypeDialog() },
            spacedBottom()
        )
        val measurements = database.measurements()
        if (measurements.isEmpty()) {
            pageBody.addView(emptyCard("Your health history will appear here."))
        } else {
            measurements.forEach { measurement ->
                pageBody.addView(measurementCard(measurement))
            }
        }
    }

    private fun renderMedications() {
        pageBody.addView(
            text("Save medication details and set a daily reminder time.", 14, MUTED)
        )
        pageBody.addView(
            actionButton("＋  Add medication", TEAL) { showMedicationDialog() },
            spacedBottom()
        )
        pageBody.addView(
            text("Press and hold a medicine to remove it.", 12, MUTED),
            spacedBottom()
        )
        val medications = database.medications()
        if (medications.isEmpty()) {
            pageBody.addView(emptyCard("No medications saved yet."))
        } else {
            medications.forEach { medication ->
                val item = card {
                    addView(text(medication.name, 17, INK, bold = true))
                    addView(text(medication.dosage, 14, MUTED))
                    addView(
                        text("Daily reminder · ${medication.reminderTime}", 13, TEAL),
                        spacedTop()
                    )
                }
                item.setOnLongClickListener {
                    AlertDialog.Builder(this)
                        .setTitle("Remove ${medication.name}?")
                        .setMessage("The saved daily reminder will also be cancelled.")
                        .setNegativeButton("Keep", null)
                        .setPositiveButton("Remove") { _, _ ->
                            database.deleteMedication(medication.id)
                            MedicationReminderScheduler.cancel(this, medication)
                            renderPage()
                        }
                        .show()
                    true
                }
                pageBody.addView(item)
            }
        }
    }

    private fun renderAppointments() {
        pageBody.addView(
            text("Keep upcoming medical appointments and visit notes together.", 14, MUTED)
        )
        pageBody.addView(
            actionButton("＋  Add appointment", TEAL) { showAppointmentDialog() },
            spacedBottom()
        )
        val appointments = database.appointments()
        if (appointments.isEmpty()) {
            pageBody.addView(emptyCard("No appointments saved yet."))
        } else {
            appointments.forEach { pageBody.addView(appointmentCard(it)) }
        }
    }

    private fun showProfileDialog() {
        val name = input("Your name", getProfileValue("name"))
        val emergencyContact = input(
            "Emergency contact (optional)",
            getProfileValue("emergency_contact"),
            InputType.TYPE_CLASS_PHONE
        )
        val content = dialogFields(name, emergencyContact)
        AlertDialog.Builder(this)
            .setTitle("Personal health profile")
            .setView(content)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create()
            .also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        if (name.text.toString().trim().isEmpty()) {
                            name.error = "Enter your name"
                            return@setOnClickListener
                        }
                        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                            .putString("name", name.text.toString().trim())
                            .putString("emergency_contact", emergencyContact.text.toString().trim())
                            .apply()
                        dialog.dismiss()
                        renderPage()
                    }
                }
                dialog.show()
            }
    }

    private fun showMeasurementTypeDialog() {
        val types = arrayOf("Blood pressure", "Pulse", "Weight")
        AlertDialog.Builder(this)
            .setTitle("Choose measurement")
            .setItems(types) { _, selected -> showMeasurementDialog(types[selected]) }
            .show()
    }

    private fun showMeasurementDialog(type: String) {
        val isPressure = type == "Blood pressure"
        val value = input(
            if (isPressure) "Value (for example 120/80)" else "Value",
            inputType = if (isPressure) {
                InputType.TYPE_CLASS_TEXT
            } else {
                InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            }
        )
        val note = input("Note (optional)")
        val content = dialogFields(value, note)
        showFormDialog("Add $type", content) {
            val enteredValue = value.text.toString().trim()
            if (!validMeasurement(type, enteredValue)) {
                value.error = if (isPressure) {
                    "Use the format 120/80"
                } else {
                    "Enter a valid positive number"
                }
                false
            } else {
                val unit = when (type) {
                    "Blood pressure" -> "mmHg"
                    "Pulse" -> "bpm"
                    else -> "kg"
                }
                database.addMeasurement(type, enteredValue, unit, note.text.toString().trim())
                true
            }
        }
    }

    private fun showMedicationDialog() {
        val name = input("Medication name")
        val dosage = input("Dosage or instructions")
        val reminderTime = input("Daily reminder time (24-hour HH:mm)", "08:00")
        val content = dialogFields(name, dosage, reminderTime)
        showFormDialog("Add medication", content) {
            val medicationName = name.text.toString().trim()
            val medicationDosage = dosage.text.toString().trim()
            val time = reminderTime.text.toString().trim()
            if (medicationName.isEmpty()) {
                name.error = "Enter a medication name"
                false
            } else if (medicationDosage.isEmpty()) {
                dosage.error = "Enter dosage or instructions"
                false
            } else if (!time.matches(Regex("^(?:[01]\\d|2[0-3]):[0-5]\\d$"))) {
                reminderTime.error = "Use 24-hour HH:mm, for example 08:30"
                false
            } else {
                val id = database.addMedication(medicationName, medicationDosage, time)
                MedicationReminderScheduler.schedule(
                    this,
                    Medication(id, medicationName, medicationDosage, time)
                )
                requestNotificationPermissionIfNeeded()
                true
            }
        }
    }

    private fun showAppointmentDialog() {
        val title = input("Appointment (for example, clinic visit)")
        val provider = input("Doctor or clinic (optional)")
        val location = input("Location (optional)")
        val dateTime = input("Date and time (yyyy-MM-dd HH:mm)", defaultAppointmentTime())
        val note = input("Notes (optional)")
        val content = dialogFields(title, provider, location, dateTime, note)
        showFormDialog("Add appointment", content) {
            val appointmentTitle = title.text.toString().trim()
            val appointmentDateTime = dateTime.text.toString().trim()
            if (appointmentTitle.isEmpty()) {
                title.error = "Enter an appointment name"
                false
            } else if (!isValidDateTime(appointmentDateTime)) {
                dateTime.error = "Use yyyy-MM-dd HH:mm, for example 2026-12-03 09:30"
                false
            } else {
                database.addAppointment(
                    appointmentTitle,
                    provider.text.toString().trim(),
                    location.text.toString().trim(),
                    appointmentDateTime,
                    note.text.toString().trim()
                )
                true
            }
        }
    }

    private fun showFormDialog(
        title: String,
        content: View,
        onSave: () -> Boolean
    ) {
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(content)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                try {
                    if (onSave()) {
                        dialog.dismiss()
                        renderPage()
                    }
                } catch (error: android.database.SQLException) {
                    Toast.makeText(this, "Could not save: ${error.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
        dialog.show()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NOTIFICATION_REQUEST)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NOTIFICATION_REQUEST) {
            val message = if (
                grantResults.firstOrNull() ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                "Medication reminders are enabled."
            } else {
                "Allow notifications in Settings to receive medication reminders."
            }
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun measurementCard(measurement: Measurement): View = card {
        addView(text(measurement.type, 15, MUTED))
        addView(
            text("${measurement.value} ${measurement.unit}", 20, INK, bold = true),
            spacedTop()
        )
        addView(text(formatDate(measurement.recordedAt), 12, MUTED), spacedTop())
        if (measurement.note.isNotBlank()) {
            addView(text(measurement.note, 13, MUTED), spacedTop())
        }
    }

    private fun appointmentCard(appointment: Appointment): View = card {
        addView(text(appointment.title, 17, INK, bold = true))
        if (appointment.provider.isNotBlank()) {
            addView(text(appointment.provider, 14, MUTED), spacedTop())
        }
        addView(
            text(formatAppointmentDate(appointment.dateTime), 13, TEAL, bold = true),
            spacedTop()
        )
        if (appointment.location.isNotBlank()) {
            addView(text(appointment.location, 13, MUTED), spacedTop())
        }
        if (appointment.note.isNotBlank()) {
            addView(text(appointment.note, 13, MUTED), spacedTop())
        }
    }

    private fun statCard(label: String, value: String): View = card {
        addView(text(value, 23, TEAL, bold = true))
        addView(text(label, 11, MUTED), spacedTop())
    }

    private fun emptyCard(message: String): View = card {
        addView(text(message, 14, MUTED))
    }

    private fun card(content: LinearLayout.() -> Unit): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = roundedBackground(WHITE, dp(18))
            elevation = dp(2).toFloat()
        }
        card.content()
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(12)
        }
        card.layoutParams = params
        return card
    }

    private fun actionButton(label: String, color: Int, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 14f
            setTextColor(WHITE)
            setBackgroundColor(color)
            isAllCaps = false
            setOnClickListener { onClick() }
        }

    private fun text(
        value: String,
        size: Int,
        color: Int,
        bold: Boolean = false
    ): TextView = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun input(
        hint: String,
        initialValue: String = "",
        inputType: Int = InputType.TYPE_CLASS_TEXT
    ): EditText = EditText(this).apply {
        this.hint = hint
        setText(initialValue)
        this.inputType = inputType
        textSize = 16f
        setSingleLine(inputType != InputType.TYPE_CLASS_TEXT)
    }

    private fun dialogFields(vararg fields: EditText): ScrollView =
        ScrollView(this).apply {
            val column = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(4), dp(20), dp(4))
            }
            fields.forEach { field ->
                column.addView(
                    field,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                )
            }
            addView(column)
        }

    private fun getProfileValue(key: String): String =
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).getString(key, "").orEmpty()

    private fun validMeasurement(type: String, value: String): Boolean {
        if (type == "Blood pressure") {
            return value.matches(Regex("^\\d{2,3}/\\d{2,3}$"))
        }
        val number = value.toDoubleOrNull() ?: return false
        return when (type) {
            "Pulse" -> number in 1.0..300.0
            "Weight" -> number in 0.1..1000.0
            else -> false
        }
    }

    private fun isValidDateTime(value: String): Boolean {
        val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).apply {
            isLenient = false
        }
        return runCatching { parser.parse(value) }.getOrNull() != null
    }

    private fun defaultAppointmentTime(): String {
        val calendar = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
        }
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            .format(calendar.time)
    }

    private fun formatDate(time: Long): String =
        SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()).format(Date(time))

    private fun formatAppointmentDate(value: String): String {
        val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val date = parser.parse(value) ?: return value
        return SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()).format(date)
    }

    private fun spacedTop(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) }

    private fun spacedBottom(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) }

    private fun weightParams(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(5)
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun roundedBackground(color: Int, radius: Int): android.graphics.drawable.Drawable =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }

    companion object {
        private const val PREFERENCES = "carelog_profile"
        private const val NOTIFICATION_REQUEST = 41
        private const val CANVAS = 0xFFF5F7FB.toInt()
        private const val WHITE = 0xFFFFFFFF.toInt()
        private const val INK = 0xFF1E2A36.toInt()
        private const val MUTED = 0xFF647483.toInt()
        private const val TEAL = 0xFF167D78.toInt()
    }
}
