package com.vi.animalmedcard.ui

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import com.vi.animalmedcard.R
import com.vi.animalmedcard.data.Animal
import com.vi.animalmedcard.data.DatabaseHelper

class AnimalEditActivity : Activity() {
    private lateinit var db: DatabaseHelper
    private var animalId = 0L

    private lateinit var etSpecies: EditText
    private lateinit var etName: EditText
    private lateinit var etBreed: EditText
    private lateinit var etAge: EditText
    private lateinit var etOwner: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_animal_edit)

        db = DatabaseHelper(this)
        animalId = intent.getLongExtra("animal_id", 0L)

        etSpecies = findViewById(R.id.etSpecies)
        etName = findViewById(R.id.etName)
        etBreed = findViewById(R.id.etBreed)
        etAge = findViewById(R.id.etAge)
        etOwner = findViewById(R.id.etOwner)

        if (animalId > 0) {
            title = "Редактирование карточки"
            db.getAnimal(animalId)?.let { animal ->
                etSpecies.setText(animal.species)
                etName.setText(animal.name)
                etBreed.setText(animal.breed)
                etAge.setText(animal.age)
                etOwner.setText(animal.owner)
            }
        } else {
            title = "Новая карточка животного"
        }

        findViewById<Button>(R.id.btnSaveAnimal).setOnClickListener { save() }
    }

    private fun save() {
        val species = etSpecies.text.toString().trim()
        val name = etName.text.toString().trim()
        if (species.isBlank() || name.isBlank()) {
            Toast.makeText(this, "Укажите вид и кличку животного", Toast.LENGTH_SHORT).show()
            return
        }

        val animal = Animal(
            id = animalId,
            species = species,
            name = name,
            breed = etBreed.text.toString().trim(),
            age = etAge.text.toString().trim(),
            owner = etOwner.text.toString().trim()
        )

        if (animalId == 0L) {
            db.insertAnimal(animal)
        } else {
            db.updateAnimal(animal)
        }
        Toast.makeText(this, "Карточка сохранена", Toast.LENGTH_SHORT).show()
        finish()
    }
}
