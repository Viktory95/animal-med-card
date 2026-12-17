package com.vi.animalmedcard.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import com.vi.animalmedcard.R
import com.vi.animalmedcard.data.Animal

class AnimalAdapter(
    private val context: Context,
    private val items: List<Animal>
) : BaseAdapter() {

    override fun getCount(): Int = items.size
    override fun getItem(position: Int): Animal = items[position]
    override fun getItemId(position: Int): Long = items[position].id

    @SuppressLint("SetTextI18n")
    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_animal, parent, false)
        val animal = items[position]
        view.findViewById<TextView>(R.id.tvAnimalName).text = "${animal.name} • ${animal.species}"
        val details = buildString {
            if (animal.breed.isNotBlank()) append(animal.breed)
            if (animal.age.isNotBlank()) {
                if (isNotEmpty()) append(", ")
                append(animal.age)
            }
            if (animal.owner.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append("Хозяин: ${animal.owner}")
            }
        }
        view.findViewById<TextView>(R.id.tvAnimalDetails).text = details.ifBlank { "Нет дополнительных данных" }
        return view
    }
}
