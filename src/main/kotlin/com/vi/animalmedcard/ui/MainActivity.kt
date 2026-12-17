package com.vi.animalmedcard.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import com.vi.animalmedcard.R
import com.vi.animalmedcard.data.Animal
import com.vi.animalmedcard.data.DatabaseHelper

class MainActivity : Activity() {
    private lateinit var db: DatabaseHelper
    private lateinit var listView: ListView
    private lateinit var emptyView: TextView
    private val animals = mutableListOf<Animal>()
    private lateinit var adapter: AnimalAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = DatabaseHelper(this)
        listView = findViewById(R.id.listAnimals)
        emptyView = findViewById(R.id.tvEmpty)
        adapter = AnimalAdapter(this, animals)
        listView.adapter = adapter
        listView.emptyView = emptyView

        listView.setOnItemClickListener { _, _, position, _ ->
            openAnimal(adapter.getItem(position).id)
        }

        findViewById<Button>(R.id.btnAddAnimal).setOnClickListener {
            startActivity(Intent(this, AnimalEditActivity::class.java))
        }

        requestNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun reload() {
        animals.clear()
        animals.addAll(db.getAnimals())
        adapter.notifyDataSetChanged()
    }

    private fun openAnimal(id: Long) {
        val intent = Intent(this, AnimalDetailActivity::class.java)
        intent.putExtra("animal_id", id)
        startActivity(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
    }
}
