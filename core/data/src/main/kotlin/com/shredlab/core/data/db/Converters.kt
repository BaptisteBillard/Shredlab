package com.shredlab.core.data.db

import androidx.room.TypeConverter
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Stored form of a target's reason: its field names are part of the database format. */
@Serializable
data class ReasonJson(val situation: String, val notes: Set<String> = emptySet())

/** Dates are stored as ISO text (`2026-01-31`): readable in an export, and in date order. */
class Converters {
    @TypeConverter
    fun dateToText(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun textToDate(text: String?): LocalDate? = text?.let(LocalDate::parse)

    @TypeConverter
    fun parametersToJson(parameters: Map<String, Double>): String = Json.encodeToString(parameters)

    @TypeConverter
    fun jsonToParameters(json: String): Map<String, Double> = Json.decodeFromString(json)

    @TypeConverter
    fun reasonToJson(reason: ReasonJson): String = Json.encodeToString(reason)

    @TypeConverter
    fun jsonToReason(json: String): ReasonJson = Json.decodeFromString(json)
}
