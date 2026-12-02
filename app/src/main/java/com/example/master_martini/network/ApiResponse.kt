package com.example.master_martini.network

import com.google.gson.JsonElement

data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T?,
    val error: JsonElement?
)
