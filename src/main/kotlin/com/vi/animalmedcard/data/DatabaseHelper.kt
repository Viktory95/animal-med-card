package com.vi.animalmedcard.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE animals (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                species TEXT NOT NULL,
                name TEXT NOT NULL,
                breed TEXT NOT NULL DEFAULT '',
                age TEXT NOT NULL DEFAULT '',
                owner TEXT NOT NULL DEFAULT ''
            )"""
        )
        db.execSQL(
            """CREATE TABLE vaccinations (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                animal_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                date INTEGER NOT NULL,
                next_date INTEGER,
                note TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(animal_id) REFERENCES animals(id) ON DELETE CASCADE
            )"""
        )
        db.execSQL(
            """CREATE TABLE treatments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                animal_id INTEGER NOT NULL,
                type TEXT NOT NULL,
                product TEXT NOT NULL DEFAULT '',
                date INTEGER NOT NULL,
                next_date INTEGER,
                note TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(animal_id) REFERENCES animals(id) ON DELETE CASCADE
            )"""
        )
        db.execSQL(
            """CREATE TABLE exams (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                animal_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                date INTEGER NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                image_path TEXT,
                FOREIGN KEY(animal_id) REFERENCES animals(id) ON DELETE CASCADE
            )"""
        )
        db.execSQL(
            """CREATE TABLE schedule_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                animal_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                kind TEXT NOT NULL DEFAULT 'Прививка',
                date INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(animal_id) REFERENCES animals(id) ON DELETE CASCADE
            )"""
        )
        db.execSQL(
            """CREATE TABLE medications (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                animal_id INTEGER NOT NULL,
                name TEXT NOT NULL,
                dose TEXT NOT NULL DEFAULT '',
                schedule_at INTEGER NOT NULL,
                repeat_daily INTEGER NOT NULL DEFAULT 0,
                note TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(animal_id) REFERENCES animals(id) ON DELETE CASCADE
            )"""
        )
        db.execSQL(
            """CREATE TABLE exam_images (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                exam_id INTEGER NOT NULL,
                path TEXT NOT NULL,
                position INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(exam_id) REFERENCES exams(id) ON DELETE CASCADE
            )"""
        )
        db.execSQL("CREATE INDEX idx_vacc_animal ON vaccinations(animal_id)")
        db.execSQL("CREATE INDEX idx_treat_animal ON treatments(animal_id)")
        db.execSQL("CREATE INDEX idx_exam_animal ON exams(animal_id)")
        db.execSQL("CREATE INDEX idx_exam_images_exam ON exam_images(exam_id)")
        db.execSQL("CREATE INDEX idx_sched_animal ON schedule_items(animal_id)")
        db.execSQL("CREATE INDEX idx_med_animal ON medications(animal_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS exam_images (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    exam_id INTEGER NOT NULL,
                    path TEXT NOT NULL,
                    position INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(exam_id) REFERENCES exams(id) ON DELETE CASCADE
                )"""
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_exam_images_exam ON exam_images(exam_id)")
            db.execSQL(
                """INSERT INTO exam_images(exam_id, path, position)
                   SELECT id, image_path, 0 FROM exams
                   WHERE image_path IS NOT NULL AND image_path <> ''"""
            )
        }
    }

    // Animals
    fun getAnimals(): List<Animal> {
        val result = mutableListOf<Animal>()
        readableDatabase.query("animals", null, null, null, null, null, "name COLLATE NOCASE").use { c ->
            while (c.moveToNext()) result.add(c.toAnimal())
        }
        return result
    }

    fun getAnimal(id: Long): Animal? {
        readableDatabase.query("animals", null, "id=?", arrayOf(id.toString()), null, null, null).use { c ->
            return if (c.moveToFirst()) c.toAnimal() else null
        }
    }

    fun insertAnimal(a: Animal): Long {
        val cv = ContentValues().apply {
            put("species", a.species)
            put("name", a.name)
            put("breed", a.breed)
            put("age", a.age)
            put("owner", a.owner)
        }
        return writableDatabase.insert("animals", null, cv)
    }

    fun updateAnimal(a: Animal) {
        val cv = ContentValues().apply {
            put("species", a.species)
            put("name", a.name)
            put("breed", a.breed)
            put("age", a.age)
            put("owner", a.owner)
        }
        writableDatabase.update("animals", cv, "id=?", arrayOf(a.id.toString()))
    }

    fun deleteAnimal(id: Long) {
        writableDatabase.delete("animals", "id=?", arrayOf(id.toString()))
    }

    // Vaccinations
    fun getVaccinations(animalId: Long): List<Vaccination> {
        val result = mutableListOf<Vaccination>()
        readableDatabase.query("vaccinations", null, "animal_id=?", arrayOf(animalId.toString()), null, null, "date DESC").use { c ->
            while (c.moveToNext()) result.add(c.toVaccination())
        }
        return result
    }

    fun getVaccination(id: Long): Vaccination? {
        readableDatabase.query("vaccinations", null, "id=?", arrayOf(id.toString()), null, null, null).use { c ->
            return if (c.moveToFirst()) c.toVaccination() else null
        }
    }

    fun insertVaccination(v: Vaccination): Long {
        val cv = ContentValues().apply {
            put("animal_id", v.animalId)
            put("title", v.title)
            put("date", v.date)
            put("next_date", v.nextDate)
            put("note", v.note)
        }
        return writableDatabase.insert("vaccinations", null, cv)
    }

    fun updateVaccination(v: Vaccination) {
        val cv = ContentValues().apply {
            put("title", v.title)
            put("date", v.date)
            put("next_date", v.nextDate)
            put("note", v.note)
        }
        writableDatabase.update("vaccinations", cv, "id=?", arrayOf(v.id.toString()))
    }

    fun deleteVaccination(id: Long) {
        writableDatabase.delete("vaccinations", "id=?", arrayOf(id.toString()))
    }

    // Treatments
    fun getTreatments(animalId: Long): List<Treatment> {
        val result = mutableListOf<Treatment>()
        readableDatabase.query("treatments", null, "animal_id=?", arrayOf(animalId.toString()), null, null, "date DESC").use { c ->
            while (c.moveToNext()) result.add(c.toTreatment())
        }
        return result
    }

    fun getTreatment(id: Long): Treatment? {
        readableDatabase.query("treatments", null, "id=?", arrayOf(id.toString()), null, null, null).use { c ->
            return if (c.moveToFirst()) c.toTreatment() else null
        }
    }

    fun insertTreatment(t: Treatment): Long {
        val cv = ContentValues().apply {
            put("animal_id", t.animalId)
            put("type", t.type)
            put("product", t.product)
            put("date", t.date)
            put("next_date", t.nextDate)
            put("note", t.note)
        }
        return writableDatabase.insert("treatments", null, cv)
    }

    fun updateTreatment(t: Treatment) {
        val cv = ContentValues().apply {
            put("type", t.type)
            put("product", t.product)
            put("date", t.date)
            put("next_date", t.nextDate)
            put("note", t.note)
        }
        writableDatabase.update("treatments", cv, "id=?", arrayOf(t.id.toString()))
    }

    fun deleteTreatment(id: Long) {
        writableDatabase.delete("treatments", "id=?", arrayOf(id.toString()))
    }

    // Exams
    fun getExams(animalId: Long): List<Exam> {
        val result = mutableListOf<Exam>()
        readableDatabase.query("exams", null, "animal_id=?", arrayOf(animalId.toString()), null, null, "date DESC").use { c ->
            while (c.moveToNext()) result.add(c.toExam())
        }
        return result
    }

    fun getExam(id: Long): Exam? {
        readableDatabase.query("exams", null, "id=?", arrayOf(id.toString()), null, null, null).use { c ->
            return if (c.moveToFirst()) c.toExam() else null
        }
    }

    fun insertExam(e: Exam): Long {
        val cv = ContentValues().apply {
            put("animal_id", e.animalId)
            put("title", e.title)
            put("date", e.date)
            put("description", e.description)
            put("image_path", e.imagePath)
        }
        return writableDatabase.insert("exams", null, cv)
    }

    fun updateExam(e: Exam) {
        val cv = ContentValues().apply {
            put("title", e.title)
            put("date", e.date)
            put("description", e.description)
            put("image_path", e.imagePath)
        }
        writableDatabase.update("exams", cv, "id=?", arrayOf(e.id.toString()))
    }

    fun deleteExam(id: Long) {
        writableDatabase.delete("exams", "id=?", arrayOf(id.toString()))
    }

    fun getExamImages(examId: Long): List<ExamImage> {
        val result = mutableListOf<ExamImage>()
        readableDatabase.query(
            "exam_images", null, "exam_id=?", arrayOf(examId.toString()),
            null, null, "position ASC, id ASC"
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    ExamImage(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        examId = c.getLong(c.getColumnIndexOrThrow("exam_id")),
                        path = c.getString(c.getColumnIndexOrThrow("path")) ?: "",
                        position = c.getInt(c.getColumnIndexOrThrow("position"))
                    )
                )
            }
        }
        return result
    }

    fun replaceExamImages(examId: Long, paths: List<String>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("exam_images", "exam_id=?", arrayOf(examId.toString()))
            paths.forEachIndexed { index, path ->
                val cv = ContentValues().apply {
                    put("exam_id", examId)
                    put("path", path)
                    put("position", index)
                }
                db.insert("exam_images", null, cv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // Schedule
    fun getScheduleItems(animalId: Long): List<ScheduleItem> {
        val result = mutableListOf<ScheduleItem>()
        readableDatabase.query("schedule_items", null, "animal_id=?", arrayOf(animalId.toString()), null, null, "date ASC").use { c ->
            while (c.moveToNext()) result.add(c.toScheduleItem())
        }
        return result
    }

    fun getScheduleItem(id: Long): ScheduleItem? {
        readableDatabase.query("schedule_items", null, "id=?", arrayOf(id.toString()), null, null, null).use { c ->
            return if (c.moveToFirst()) c.toScheduleItem() else null
        }
    }

    fun insertScheduleItem(s: ScheduleItem): Long {
        val cv = ContentValues().apply {
            put("animal_id", s.animalId)
            put("title", s.title)
            put("kind", s.kind)
            put("date", s.date)
            put("note", s.note)
        }
        return writableDatabase.insert("schedule_items", null, cv)
    }

    fun updateScheduleItem(s: ScheduleItem) {
        val cv = ContentValues().apply {
            put("title", s.title)
            put("kind", s.kind)
            put("date", s.date)
            put("note", s.note)
        }
        writableDatabase.update("schedule_items", cv, "id=?", arrayOf(s.id.toString()))
    }

    fun deleteScheduleItem(id: Long) {
        writableDatabase.delete("schedule_items", "id=?", arrayOf(id.toString()))
    }

    fun getFutureScheduleItems(): List<ScheduleItem> {
        val result = mutableListOf<ScheduleItem>()
        val now = System.currentTimeMillis()
        readableDatabase.query("schedule_items", null, "date>?", arrayOf(now.toString()), null, null, "date ASC").use { c ->
            while (c.moveToNext()) result.add(c.toScheduleItem())
        }
        return result
    }

    // Medications
    fun getMedications(animalId: Long): List<Medication> {
        val result = mutableListOf<Medication>()
        readableDatabase.query("medications", null, "animal_id=?", arrayOf(animalId.toString()), null, null, "schedule_at ASC").use { c ->
            while (c.moveToNext()) result.add(c.toMedication())
        }
        return result
    }

    fun getMedication(id: Long): Medication? {
        readableDatabase.query("medications", null, "id=?", arrayOf(id.toString()), null, null, null).use { c ->
            return if (c.moveToFirst()) c.toMedication() else null
        }
    }

    fun insertMedication(m: Medication): Long {
        val cv = ContentValues().apply {
            put("animal_id", m.animalId)
            put("name", m.name)
            put("dose", m.dose)
            put("schedule_at", m.scheduleAt)
            put("repeat_daily", if (m.repeatDaily) 1 else 0)
            put("note", m.note)
        }
        return writableDatabase.insert("medications", null, cv)
    }

    fun updateMedication(m: Medication) {
        val cv = ContentValues().apply {
            put("name", m.name)
            put("dose", m.dose)
            put("schedule_at", m.scheduleAt)
            put("repeat_daily", if (m.repeatDaily) 1 else 0)
            put("note", m.note)
        }
        writableDatabase.update("medications", cv, "id=?", arrayOf(m.id.toString()))
    }

    fun deleteMedication(id: Long) {
        writableDatabase.delete("medications", "id=?", arrayOf(id.toString()))
    }

    fun getFutureMedications(): List<Medication> {
        val result = mutableListOf<Medication>()
        val now = System.currentTimeMillis()
        readableDatabase.query("medications", null, "schedule_at>? OR repeat_daily=1", arrayOf(now.toString()), null, null, "schedule_at ASC").use { c ->
            while (c.moveToNext()) result.add(c.toMedication())
        }
        return result
    }

    private fun Cursor.toAnimal() = Animal(
        id = getLong(getColumnIndexOrThrow("id")),
        species = getString(getColumnIndexOrThrow("species")) ?: "",
        name = getString(getColumnIndexOrThrow("name")) ?: "",
        breed = getString(getColumnIndexOrThrow("breed")) ?: "",
        age = getString(getColumnIndexOrThrow("age")) ?: "",
        owner = getString(getColumnIndexOrThrow("owner")) ?: ""
    )

    private fun Cursor.toVaccination() = Vaccination(
        id = getLong(getColumnIndexOrThrow("id")),
        animalId = getLong(getColumnIndexOrThrow("animal_id")),
        title = getString(getColumnIndexOrThrow("title")) ?: "",
        date = getLong(getColumnIndexOrThrow("date")),
        nextDate = nullableLong("next_date"),
        note = getString(getColumnIndexOrThrow("note")) ?: ""
    )

    private fun Cursor.toTreatment() = Treatment(
        id = getLong(getColumnIndexOrThrow("id")),
        animalId = getLong(getColumnIndexOrThrow("animal_id")),
        type = getString(getColumnIndexOrThrow("type")) ?: "",
        product = getString(getColumnIndexOrThrow("product")) ?: "",
        date = getLong(getColumnIndexOrThrow("date")),
        nextDate = nullableLong("next_date"),
        note = getString(getColumnIndexOrThrow("note")) ?: ""
    )

    private fun Cursor.toExam() = Exam(
        id = getLong(getColumnIndexOrThrow("id")),
        animalId = getLong(getColumnIndexOrThrow("animal_id")),
        title = getString(getColumnIndexOrThrow("title")) ?: "",
        date = getLong(getColumnIndexOrThrow("date")),
        description = getString(getColumnIndexOrThrow("description")) ?: "",
        imagePath = getStringOrNull("image_path")
    )

    private fun Cursor.toScheduleItem() = ScheduleItem(
        id = getLong(getColumnIndexOrThrow("id")),
        animalId = getLong(getColumnIndexOrThrow("animal_id")),
        title = getString(getColumnIndexOrThrow("title")) ?: "",
        kind = getString(getColumnIndexOrThrow("kind")) ?: "",
        date = getLong(getColumnIndexOrThrow("date")),
        note = getString(getColumnIndexOrThrow("note")) ?: ""
    )

    private fun Cursor.toMedication() = Medication(
        id = getLong(getColumnIndexOrThrow("id")),
        animalId = getLong(getColumnIndexOrThrow("animal_id")),
        name = getString(getColumnIndexOrThrow("name")) ?: "",
        dose = getString(getColumnIndexOrThrow("dose")) ?: "",
        scheduleAt = getLong(getColumnIndexOrThrow("schedule_at")),
        repeatDaily = getInt(getColumnIndexOrThrow("repeat_daily")) != 0,
        note = getString(getColumnIndexOrThrow("note")) ?: ""
    )

    private fun Cursor.nullableLong(column: String): Long? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getLong(index)
    }

    private fun Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }

    companion object {
        private const val DB_NAME = "animal_med_cards.db"
        private const val DB_VERSION = 2
    }
}
