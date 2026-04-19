package com.example.smartfoodtrackingmanagement.ui

data class Food(
    val id: String = "",
    val name: String = "",
    val quantity: String = "",
    val expiry: String = "",
    val expiryTime: Long = 0
)