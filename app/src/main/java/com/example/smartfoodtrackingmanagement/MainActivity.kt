package com.example.smartfoodtrackingmanagement

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.smartfoodtrackingmanagement.R
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: FoodAdapter
    private val foodList = mutableListOf<Food>()
    private val calendar = Calendar.getInstance()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Toast.makeText(this, "Notification permission granted", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val db = FirebaseFirestore.getInstance()

        // UI setup
        val nameInput = findViewById<EditText>(R.id.foodName)
        val expiryInput = findViewById<EditText>(R.id.expiryDate)
        val quantityInput = findViewById<EditText>(R.id.quantity)
        val addBtn = findViewById<Button>(R.id.addBtn)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)

        // Make expiryInput read-only and show DatePicker on click
        expiryInput.isFocusable = false
        expiryInput.setOnClickListener {
            showDatePicker(expiryInput)
        }

        // RecyclerView setup
        adapter = FoodAdapter(foodList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        addBtn.setOnClickListener {
            val name = nameInput.text.toString().trim()
            val expiryStr = expiryInput.text.toString().trim()
            val quantity = quantityInput.text.toString().trim()

            if (name.isNotEmpty() && expiryStr.isNotEmpty() && quantity.isNotEmpty()) {
                val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
                val expiryMillis = try {
                    sdf.parse(expiryStr)?.time ?: 0
                } catch (e: Exception) {
                    0L
                }

                val foodMap = hashMapOf(
                    "name" to name,
                    "expiry" to expiryStr,
                    "quantity" to quantity,
                    "expiryTime" to expiryMillis,
                    "time" to System.currentTimeMillis()
                )

                db.collection("foods")
                    .add(foodMap)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Added successfully!", Toast.LENGTH_SHORT).show()
                        nameInput.text.clear()
                        expiryInput.text.clear()
                        quantityInput.text.clear()
                    }
                    .addOnFailureListener { e ->
                        Log.e("Firestore", "Error adding document", e)
                    }
            } else {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }

        listenForData(db)
        askNotificationPermission()
        scheduleExpiryCheck()
    }

    private fun showDatePicker(editText: EditText) {
        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, month, dayOfMonth ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            
            val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            editText.setText(sdf.format(calendar.time))
        }

        DatePickerDialog(
            this,
            dateSetListener,
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun scheduleExpiryCheck() {
        val request = PeriodicWorkRequestBuilder<ExpiryWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(this).enqueue(request)
    }

    private fun listenForData(db: FirebaseFirestore) {
        db.collection("foods")
            .addSnapshotListener { value, error ->
                if (error != null) {
                    Log.w("Firestore", "Listen failed.", error)
                    return@addSnapshotListener
                }

                foodList.clear()
                if (value != null) {
                    for (doc in value) {
                        try {
                            val food = Food(
                                id = doc.id,
                                name = doc.get("name")?.toString() ?: "",
                                quantity = doc.get("quantity")?.toString() ?: "",
                                expiry = doc.get("expiry")?.toString() ?: "",
                                expiryTime = doc.getLong("expiryTime") ?: 0L
                            )
                            foodList.add(food)
                        } catch (e: Exception) {
                            Log.e("Firestore", "Error parsing food doc", e)
                        }
                    }
                }
                adapter.notifyDataSetChanged()
            }
    }
}