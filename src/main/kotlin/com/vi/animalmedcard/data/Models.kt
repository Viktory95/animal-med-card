package com.vi.animalmedcard.data

data class Animal(
    val id: Long = 0,
    val species: String,
    val name: String,
    val breed: String,
    val age: String,
    val owner: String
)

data class Vaccination(
    val id: Long = 0,
    val animalId: Long,
    val title: String,
    val date: Long,
    val nextDate: Long? = null,
    val note: String = ""
)

data class Treatment(
    val id: Long = 0,
    val animalId: Long,
    val type: String,
    val product: String,
    val date: Long,
    val nextDate: Long? = null,
    val note: String = ""
)

data class Exam(
    val id: Long = 0,
    val animalId: Long,
    val title: String,
    val date: Long,
    val description: String = "",
    val imagePath: String? = null
)

data class ExamImage(
    val id: Long = 0,
    val examId: Long,
    val path: String,
    val position: Int = 0
)

data class ScheduleItem(
    val id: Long = 0,
    val animalId: Long,
    val title: String,
    val kind: String,
    val date: Long,
    val note: String = ""
)

data class Medication(
    val id: Long = 0,
    val animalId: Long,
    val name: String,
    val dose: String,
    val scheduleAt: Long,
    val repeatDaily: Boolean,
    val note: String = ""
)
