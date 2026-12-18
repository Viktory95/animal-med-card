package com.vi.animalmedcard.ui

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.vi.animalmedcard.R
import com.vi.animalmedcard.data.DatabaseHelper
import com.vi.animalmedcard.data.Exam
import com.vi.animalmedcard.data.Medication
import com.vi.animalmedcard.data.ScheduleItem
import com.vi.animalmedcard.data.Treatment
import com.vi.animalmedcard.data.Vaccination
import com.vi.animalmedcard.reminders.ReminderScheduler
import com.vi.animalmedcard.util.Dates
import com.vi.animalmedcard.util.FileStorage
import java.util.Calendar

class EntryEditActivity : Activity() {
    private lateinit var db: DatabaseHelper
    private var animalId = 0L
    private var entryId = 0L
    private lateinit var entryType: String

    private lateinit var etTitle: EditText
    private lateinit var etProduct: EditText
    private lateinit var etDose: EditText
    private lateinit var etDate: EditText
    private lateinit var etNextDate: EditText
    private lateinit var etDescription: EditText
    private lateinit var cbRepeatDaily: CheckBox
    private lateinit var containerImages: LinearLayout
    private lateinit var btnPickImage: Button

    private var selectedDate = System.currentTimeMillis()
    private var selectedNextDate: Long? = null
    private val selectedImagePaths = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_entry_edit)

        db = DatabaseHelper(this)
        animalId = intent.getLongExtra("animal_id", 0L)
        entryId = intent.getLongExtra("entry_id", 0L)
        entryType = intent.getStringExtra("entry_type") ?: "vaccination"

        etTitle = findViewById(R.id.etEntryTitle)
        etProduct = findViewById(R.id.etProduct)
        etDose = findViewById(R.id.etDose)
        etDate = findViewById(R.id.etDate)
        etNextDate = findViewById(R.id.etNextDate)
        etDescription = findViewById(R.id.etDescription)
        cbRepeatDaily = findViewById(R.id.cbRepeatDaily)
        containerImages = findViewById(R.id.containerExamImages)
        btnPickImage = findViewById(R.id.btnPickImage)

        configureForm()

        etDate.setOnClickListener { pickDate(selectedDate) { selectedDate = it; updateDateViews() } }
        etNextDate.setOnClickListener { pickDate(selectedNextDate ?: System.currentTimeMillis()) { selectedNextDate = it; updateDateViews() } }
        etNextDate.setOnLongClickListener {
            selectedNextDate = null
            updateDateViews()
            true
        }

        btnPickImage.setOnClickListener {
            val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            }
            startActivityForResult(picker, REQUEST_IMAGE)
        }

        findViewById<Button>(R.id.btnSaveEntry).setOnClickListener { save() }

        if (entryId > 0) loadEntry()
        updateDateViews()
        renderSelectedImages()
    }

    private fun configureForm() {
        etProduct.visibility = View.GONE
        etDose.visibility = View.GONE
        cbRepeatDaily.visibility = View.GONE
        btnPickImage.visibility = View.GONE
        containerImages.visibility = View.GONE

        when (entryType) {
            "vaccination" -> {
                title = "Прививка"
                etTitle.hint = "Заголовок прививки"
                etDescription.hint = "Примечание"
                etNextDate.visibility = View.VISIBLE
            }
            "treatment" -> {
                title = "Обработка"
                etTitle.hint = "Тип обработки (от блох, от гельминтов)"
                etProduct.visibility = View.VISIBLE
                etProduct.hint = "Препарат"
                etDescription.hint = "Примечание"
                etNextDate.visibility = View.VISIBLE
            }
            "exam" -> {
                title = "Обследование"
                etTitle.hint = "Заголовок обследования"
                etDescription.hint = "Полное описание и заключение"
                etNextDate.visibility = View.GONE
                btnPickImage.visibility = View.VISIBLE
                containerImages.visibility = View.VISIBLE
            }
            "schedule" -> {
                title = "Расписание процедуры"
                etTitle.hint = "Что запланировано (прививка, обработка)"
                etDescription.hint = "Комментарий"
                etNextDate.visibility = View.GONE
            }
            "medication" -> {
                title = "Приём лекарства"
                etTitle.hint = "Название лекарства"
                etDose.visibility = View.VISIBLE
                etDose.hint = "Дозировка"
                etDescription.hint = "Комментарий"
                etNextDate.visibility = View.GONE
                cbRepeatDaily.visibility = View.VISIBLE
            }
        }
    }

    private fun pickDate(initial: Long, onPicked: (Long) -> Unit) {
        val calendar = Calendar.getInstance().apply { timeInMillis = initial }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    timeInMillis = initial
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                if (entryType == "schedule" || entryType == "medication") {
                    TimePickerDialog(
                        this,
                        { _, hour, minute ->
                            picked.set(Calendar.HOUR_OF_DAY, hour)
                            picked.set(Calendar.MINUTE, minute)
                            picked.set(Calendar.SECOND, 0)
                            picked.set(Calendar.MILLISECOND, 0)
                            onPicked(picked.timeInMillis)
                        },
                        calendar.get(Calendar.HOUR_OF_DAY),
                        calendar.get(Calendar.MINUTE),
                        true
                    ).show()
                } else {
                    picked.set(Calendar.HOUR_OF_DAY, 12)
                    picked.set(Calendar.MINUTE, 0)
                    onPicked(picked.timeInMillis)
                }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateDateViews() {
        val withTime = entryType == "schedule" || entryType == "medication"
        etDate.setText(if (withTime) Dates.dateTime(selectedDate) else Dates.date(selectedDate))
        etNextDate.setText(
            if (selectedNextDate == null) "Не указана (долгое нажатие — очистить)"
            else Dates.date(selectedNextDate)
        )
    }

    private fun loadEntry() {
        when (entryType) {
            "vaccination" -> db.getVaccination(entryId)?.let {
                etTitle.setText(it.title)
                selectedDate = it.date
                selectedNextDate = it.nextDate
                etDescription.setText(it.note)
            }
            "treatment" -> db.getTreatment(entryId)?.let {
                etTitle.setText(it.type)
                etProduct.setText(it.product)
                selectedDate = it.date
                selectedNextDate = it.nextDate
                etDescription.setText(it.note)
            }
            "exam" -> db.getExam(entryId)?.let {
                etTitle.setText(it.title)
                selectedDate = it.date
                etDescription.setText(it.description)
                selectedImagePaths.clear()
                selectedImagePaths.addAll(db.getExamImages(it.id).map { image -> image.path })
                if (selectedImagePaths.isEmpty() && !it.imagePath.isNullOrBlank()) {
                    selectedImagePaths.add(it.imagePath)
                }
            }
            "schedule" -> db.getScheduleItem(entryId)?.let {
                etTitle.setText(it.title)
                selectedDate = it.date
                etDescription.setText(it.note)
            }
            "medication" -> db.getMedication(entryId)?.let {
                etTitle.setText(it.name)
                etDose.setText(it.dose)
                selectedDate = it.scheduleAt
                cbRepeatDaily.isChecked = it.repeatDaily
                etDescription.setText(it.note)
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_IMAGE || resultCode != RESULT_OK || data == null) return

        val uris = mutableListOf<Uri>()
        val clipData = data.clipData
        if (clipData != null) {
            for (i in 0 until clipData.itemCount) {
                clipData.getItemAt(i).uri?.let { uris.add(it) }
            }
        } else {
            data.data?.let { uris.add(it) }
        }

        uris.forEach { uri ->
            FileStorage.copyExamImage(this, uri)?.let { path ->
                selectedImagePaths.add(path)
            }
        }
        renderSelectedImages()
    }

    private fun renderSelectedImages() {
        containerImages.removeAllViews()
        if (selectedImagePaths.isEmpty()) {
            val hint = TextView(this).apply {
                text = "Снимки не прикреплены"
                setTextColor(0xFF777777.toInt())
                setPadding(0, dp(6), 0, dp(6))
            }
            containerImages.addView(hint)
            return
        }

        selectedImagePaths.forEachIndexed { index, path ->
            val frame = FrameLayout(this)
            val size = dp(96)
            val params = LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(8) }
            frame.layoutParams = params

            val image = ImageView(this)
            image.layoutParams = FrameLayout.LayoutParams(size, size)
            image.scaleType = ImageView.ScaleType.CENTER_CROP
            val bitmap = BitmapFactory.decodeFile(path)
            if (bitmap != null) image.setImageBitmap(bitmap)
            frame.addView(image)

            val remove = TextView(this).apply {
                text = "×"
                textSize = 20f
                gravity = Gravity.CENTER
                setTextColor(0xFFFFFFFF.toInt())
                setBackgroundColor(0x99000000.toInt())
                layoutParams = FrameLayout.LayoutParams(dp(28), dp(28), Gravity.TOP or Gravity.END)
                setOnClickListener {
                    val removedPath = selectedImagePaths.removeAt(index)
                    val persisted = entryId > 0L &&
                            db.getExamImages(entryId).any { it.path == removedPath }
                    if (!persisted) {
                        FileStorage.deleteFile(this@EntryEditActivity, removedPath)
                    }
                    renderSelectedImages()
                }
            }
            frame.addView(remove)
            containerImages.addView(frame)
        }
    }

    private fun save() {
        val titleText = etTitle.text.toString().trim()
        if (titleText.isBlank()) {
            Toast.makeText(this, "Заполните заголовок", Toast.LENGTH_SHORT).show()
            return
        }

        when (entryType) {
            "vaccination" -> {
                val item = Vaccination(entryId, animalId, titleText, selectedDate, selectedNextDate, etDescription.text.toString().trim())
                if (entryId == 0L) db.insertVaccination(item) else db.updateVaccination(item)
            }
            "treatment" -> {
                val item = Treatment(entryId, animalId, titleText, etProduct.text.toString().trim(), selectedDate, selectedNextDate, etDescription.text.toString().trim())
                if (entryId == 0L) db.insertTreatment(item) else db.updateTreatment(item)
            }
            "exam" -> {
                val item = Exam(entryId, animalId, titleText, selectedDate, etDescription.text.toString().trim(), null)
                val examId = if (entryId == 0L) {
                    db.insertExam(item)
                } else {
                    db.updateExam(item)
                    entryId
                }
                val oldPaths = db.getExamImages(examId).map { it.path }
                db.replaceExamImages(examId, selectedImagePaths)
                oldPaths.filter { it !in selectedImagePaths }.forEach { FileStorage.deleteFile(this, it) }
            }
            "schedule" -> {
                val item = ScheduleItem(entryId, animalId, titleText, "Прививка/обработка", selectedDate, etDescription.text.toString().trim())
                val id = if (entryId == 0L) db.insertScheduleItem(item) else { db.updateScheduleItem(item); entryId }
                val notifId = ReminderScheduler.idFor("schedule", id)
                ReminderScheduler.cancel(this, notifId)
                ReminderScheduler.schedule(this, notifId, "Запланировано: $titleText", selectedDate)
            }
            "medication" -> {
                val item = Medication(entryId, animalId, titleText, etDose.text.toString().trim(), selectedDate, cbRepeatDaily.isChecked, etDescription.text.toString().trim())
                val id = if (entryId == 0L) db.insertMedication(item) else { db.updateMedication(item); entryId }
                val notifId = ReminderScheduler.idFor("medication", id)
                ReminderScheduler.cancel(this, notifId)
                val alarmTitle = "Лекарство: $titleText" + if (etDose.text.isNotBlank()) " (${etDose.text})" else ""
                if (cbRepeatDaily.isChecked) {
                    ReminderScheduler.scheduleDaily(this, notifId, alarmTitle, selectedDate)
                } else {
                    ReminderScheduler.schedule(this, notifId, alarmTitle, selectedDate)
                }
            }
        }
        Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_IMAGE = 200
    }
}