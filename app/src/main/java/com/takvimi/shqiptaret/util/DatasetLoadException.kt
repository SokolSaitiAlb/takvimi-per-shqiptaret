package com.takvimi.shqiptaret.util

class DatasetLoadException(
    val cityId: String,
    val file: String,
    val reason: String,
    cause: Throwable? = null
) : RuntimeException("Failed to load dataset for city '$cityId' (file: '$file'): $reason", cause)
