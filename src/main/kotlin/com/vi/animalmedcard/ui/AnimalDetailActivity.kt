package com.vi.animalmedcard.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.vi.animalmedcard.R
import com.vi.animalmedcard.data.DatabaseHelper
import com.vi.animalmedcard.data.Exam
import com.vi.animalmedcard.reminders.ReminderScheduler
import com.vi.animalmedcard.util.Dates
import com.vi.animalmedcard.util.FileStorage
import kotlin.math.abs

class AnimalDetailActivity : Activity() {
    private lateinit var db: DatabaseHelper
    private var animalId = 0L
    private lateinit var animal: com.vi.animalmedcard.data.Animal

    private lateinit var tvHeader: TextView
    private lateinit var tvSubHeader: TextView
    private lateinit var tvOwner: TextView

    private lateinit var vaccinationsContainer: LinearLayout
    private lateinit var treatmentsContainer: LinearLayout
    private lateinit var examsContainer: LinearLayout
    private lateinit var scheduleContainer: LinearLayout
    private lateinit var medicationsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_animal_detail)

        db = DatabaseHelper(this)
        animalId = intent.getLongExtra("animal_id", 0L)

        tvHeader = findViewById(R.id.tvHeader)
        tvSubHeader = findViewById(R.id.tvSubHeader)
        tvOwner = findViewById(R.id.tvOwner)

        vaccinationsContainer = findViewById(R.id.containerVaccinations)
        treatmentsContainer = findViewById(R.id.containerTreatments)
        examsContainer = findViewById(R.id.containerExams)
        scheduleContainer = findViewById(R.id.containerSchedule)
        medicationsContainer = findViewById(R.id.containerMedications)

        findViewById<View>(R.id.btnEditAnimal).setOnClickListener {
            val i = Intent(this, AnimalEditActivity::class.java)
            i.putExtra("animal_id", animalId)
            startActivity(i)
        }
        findViewById<View>(R.id.btnAddVaccination).setOnClickListener { openEntry("vaccination") }
        findViewById<View>(R.id.btnAddTreatment).setOnClickListener { openEntry("treatment") }
        findViewById<View>(R.id.btnAddExam).setOnClickListener { openEntry("exam") }
        findViewById<View>(R.id.btnAddSchedule).setOnClickListener { openEntry("schedule") }
        findViewById<View>(R.id.btnAddMedication).setOnClickListener { openEntry("medication") }
    }

    override fun onResume() {
        super.onResume()
        val loaded = db.getAnimal(animalId)
        if (loaded == null) {
            finish()
            return
        }
        animal = loaded
        bindAnimal()
        renderAll()
    }

    private fun bindAnimal() {
        title = animal.name
        tvHeader.text = "${animal.name} • ${animal.species}"
        tvSubHeader.text = listOf(animal.breed, animal.age)
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { "Порода и возраст не указаны" }
        tvOwner.text = if (animal.owner.isBlank()) "Хозяин не указан" else "Хозяин: ${animal.owner}"
    }

    private fun renderAll() {
        renderVaccinations()
        renderTreatments()
        renderExams()
        renderSchedule()
        renderMedications()
    }

    private fun renderVaccinations() {
        vaccinationsContainer.removeAllViews()
        val list = db.getVaccinations(animalId)
        if (list.isEmpty()) addEmpty(vaccinationsContainer, "Прививок пока нет")
        list.forEach { item ->
            var text = "${item.title}\n${Dates.date(item.date)}"
            if (item.nextDate != null) text += " • следующая: ${Dates.date(item.nextDate)}"
            if (item.note.isNotBlank()) text += "\n${item.note}"
            addRow(
                vaccinationsContainer,
                text,
                onEdit = { openEntry("vaccination", item.id) },
                onDelete = { confirmDelete("Удалить прививку?") { db.deleteVaccination(item.id); renderVaccinations() } }
            )
        }
    }

    private fun renderTreatments() {
        treatmentsContainer.removeAllViews()
        val list = db.getTreatments(animalId)
        if (list.isEmpty()) addEmpty(treatmentsContainer, "Обработок пока нет")
        list.forEach { item ->
            var text = "${item.type}"
            if (item.product.isNotBlank()) text += " • ${item.product}"
            text += "\n${Dates.date(item.date)}"
            if (item.nextDate != null) text += " • следующая: ${Dates.date(item.nextDate)}"
            if (item.note.isNotBlank()) text += "\n${item.note}"
            addRow(
                treatmentsContainer,
                text,
                onEdit = { openEntry("treatment", item.id) },
                onDelete = { confirmDelete("Удалить обработку?") { db.deleteTreatment(item.id); renderTreatments() } }
            )
        }
    }

    private fun renderExams() {
        examsContainer.removeAllViews()
        val list = db.getExams(animalId)
        if (list.isEmpty()) addEmpty(examsContainer, "Обследований пока нет")
        list.forEach { item ->
            val imageCount = db.getExamImages(item.id).size
            var text = "${item.title}\n${Dates.date(item.date)}"
            if (item.description.isNotBlank()) {
                val short = item.description.replace('\n', ' ')
                text += "\n${short.take(80)}${if (short.length > 80) "…" else ""}"
            }
            if (imageCount > 0) text += "\nСнимков: $imageCount • нажмите для просмотра"
            addRow(
                examsContainer,
                text,
                onOpen = { showExamDetails(item) },
                onEdit = { openEntry("exam", item.id) },
                onDelete = {
                    confirmDelete("Удалить обследование и все его снимки?") {
                        db.getExamImages(item.id).forEach { FileStorage.deleteFile(this, it.path) }
                        FileStorage.deleteFile(this, item.imagePath)
                        db.deleteExam(item.id)
                        renderExams()
                    }
                }
            )
        }
    }

    private fun renderSchedule() {
        scheduleContainer.removeAllViews()
        val list = db.getScheduleItems(animalId)
        if (list.isEmpty()) addEmpty(scheduleContainer, "Расписание пусто")
        list.forEach { item ->
            var text = "${item.title}\n${Dates.dateTime(item.date)}"
            if (item.note.isNotBlank()) text += "\n${item.note}"
            addRow(
                scheduleContainer,
                text,
                onEdit = { openEntry("schedule", item.id) },
                onDelete = {
                    confirmDelete("Удалить напоминание?") {
                        ReminderScheduler.cancel(this, ReminderScheduler.idFor("schedule", item.id))
                        db.deleteScheduleItem(item.id)
                        renderSchedule()
                    }
                }
            )
        }
    }

    private fun renderMedications() {
        medicationsContainer.removeAllViews()
        val list = db.getMedications(animalId)
        if (list.isEmpty()) addEmpty(medicationsContainer, "Лекарства не назначены")
        list.forEach { item ->
            var text = "${item.name}"
            if (item.dose.isNotBlank()) text += " • ${item.dose}"
            text += "\n${Dates.dateTime(item.scheduleAt)}"
            if (item.repeatDaily) text += " • ежедневно"
            if (item.note.isNotBlank()) text += "\n${item.note}"
            addRow(
                medicationsContainer,
                text,
                onEdit = { openEntry("medication", item.id) },
                onDelete = {
                    confirmDelete("Удалить приём лекарства?") {
                        ReminderScheduler.cancel(this, ReminderScheduler.idFor("medication", item.id))
                        db.deleteMedication(item.id)
                        renderMedications()
                    }
                }
            )
        }
    }

    private fun addRow(
        container: LinearLayout,
        text: String,
        onOpen: (() -> Unit)? = null,
        onEdit: () -> Unit,
        onDelete: () -> Unit
    ) {
        val row = LayoutInflater.from(this).inflate(R.layout.item_entry, container, false)
        row.findViewById<TextView>(R.id.tvEntry).text = text
        row.findViewById<View>(R.id.btnEditEntry).setOnClickListener { onEdit() }
        row.findViewById<View>(R.id.btnDeleteEntry).setOnClickListener { onDelete() }
        attachSwipe(row, onOpen)
        container.addView(row)
    }

    private fun attachSwipe(row: View, onOpen: (() -> Unit)?) {
        val content = row.findViewById<View>(R.id.entryContent)
        val actionsWidth = dp(96).toFloat()
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var startX = 0f
        var startY = 0f
        var startTranslation = 0f
        var dragging = false

        content.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    startTranslation = view.translationX
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startX
                    val dy = event.rawY - startY
                    if (!dragging && abs(dx) > slop && abs(dx) > abs(dy)) {
                        dragging = true
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    if (dragging) {
                        view.translationX = (startTranslation + dx).coerceIn(-actionsWidth, 0f)
                        true
                    } else {
                        false
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        if (view.translationX < -actionsWidth / 2f) {
                            view.animate().translationX(-actionsWidth).setDuration(150).start()
                        } else {
                            view.animate().translationX(0f).setDuration(150).start()
                        }
                        true
                    } else if (abs(event.rawX - startX) < slop && abs(event.rawY - startY) < slop) {
                        if (view.translationX < -1f) {
                            view.animate().translationX(0f).setDuration(150).start()
                        } else {
                            onOpen?.invoke()
                        }
                        true
                    } else {
                        false
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        view.animate().translationX(0f).setDuration(150).start()
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    private fun showExamDetails(exam: Exam) {
        val images = db.getExamImages(exam.id).map { it.path }
            .ifEmpty { listOfNotNull(exam.imagePath) }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }

        val description = TextView(this).apply {
            text = if (exam.description.isBlank()) "Описание не заполнено" else exam.description
            textSize = 16f
            setTextColor(0xFF333333.toInt())
            setLineSpacing(dp(2).toFloat(), 1f)
        }
        content.addView(description)

        images.forEach { path ->
            val image = ImageView(this)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(240)
            ).apply { topMargin = dp(12) }
            image.layoutParams = params
            image.scaleType = ImageView.ScaleType.CENTER_INSIDE
            image.setBackgroundColor(0xFFEEEEEE.toInt())
            val bitmap = BitmapFactory.decodeFile(path)
            if (bitmap != null) image.setImageBitmap(bitmap)
            image.setOnClickListener { showFullImage(path) }
            content.addView(image)
        }

        scroll.addView(content)
        AlertDialog.Builder(this)
            .setTitle(exam.title)
            .setView(scroll)
            .setPositiveButton("Закрыть", null)
            .show()
    }

    private fun showFullImage(path: String) {
        val bitmap = BitmapFactory.decodeFile(path)
        if (bitmap == null) {
            Toast.makeText(this, "Не удалось открыть снимок", Toast.LENGTH_SHORT).show()
            return
        }
        val imageView = ImageView(this)
        imageView.setImageBitmap(bitmap)
        imageView.adjustViewBounds = true
        AlertDialog.Builder(this)
            .setTitle("Снимок обследования")
            .setView(imageView)
            .setPositiveButton("Закрыть", null)
            .show()
    }

    private fun addEmpty(container: LinearLayout, text: String) {
        val tv = TextView(this)
        tv.text = text
        tv.setPadding(0, dp(6), 0, dp(6))
        tv.setTextColor(0xFF777777.toInt())
        container.addView(tv)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun confirmDelete(message: String, action: () -> Unit) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton("Удалить") { _, _ -> action() }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun openEntry(type: String, entryId: Long = 0L) {
        val i = Intent(this, EntryEditActivity::class.java)
        i.putExtra("animal_id", animalId)
        i.putExtra("entry_type", type)
        i.putExtra("entry_id", entryId)
        startActivity(i)
    }
}