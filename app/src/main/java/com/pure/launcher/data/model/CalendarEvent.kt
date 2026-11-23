package com.pure.launcher.data.model

data class CalendarEvent(
    val id: String,
    val time: String,
    val title: String,
    val location: String? = null
)
