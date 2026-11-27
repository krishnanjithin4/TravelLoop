package com.example.travelloop.domain.util

import com.example.travelloop.domain.model.Post
import com.example.travelloop.domain.model.TravelSubtype
import com.example.travelloop.domain.model.Weekday
import java.text.SimpleDateFormat
import java.util.*

object ScheduleEvaluator {
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    fun isActiveOn(post: Post, date: Date): Boolean {
        if (post.status != "Active" && post.status != "In Progress" && post.status != "Scheduled") return false
        
        val travelDetails = post.travelDetails
        
        // 1. Recurring Office Commute Check
        if (travelDetails?.subType == TravelSubtype.OFFICE) {
            val startDateStr = travelDetails.startDate
            val endDateStr = travelDetails.endDate

            val startDateTime = if (!startDateStr.isNullOrBlank()) {
                try {
                    val cal = Calendar.getInstance()
                    cal.time = dateFormat.parse(startDateStr)!!
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                } catch (e: Exception) { null }
            } else null

            val endDateTime = if (!endDateStr.isNullOrBlank()) {
                try {
                    val cal = Calendar.getInstance()
                    cal.time = dateFormat.parse(endDateStr)!!
                    cal.set(Calendar.HOUR_OF_DAY, 23)
                    cal.set(Calendar.MINUTE, 59)
                    cal.set(Calendar.SECOND, 59)
                    cal.set(Calendar.MILLISECOND, 999)
                    cal.timeInMillis
                } catch (e: Exception) { null }
            } else null

            val targetCal = Calendar.getInstance()
            targetCal.time = date
            val targetTime = targetCal.timeInMillis

            if (startDateTime != null && targetTime < startDateTime) return false
            if (endDateTime != null && targetTime > endDateTime) return false

            if (travelDetails.recurringDays.isNotEmpty()) {
                val weekday = when (targetCal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> Weekday.MONDAY
                    Calendar.TUESDAY -> Weekday.TUESDAY
                    Calendar.WEDNESDAY -> Weekday.WEDNESDAY
                    Calendar.THURSDAY -> Weekday.THURSDAY
                    Calendar.FRIDAY -> Weekday.FRIDAY
                    Calendar.SATURDAY -> Weekday.SATURDAY
                    Calendar.SUNDAY -> Weekday.SUNDAY
                    else -> Weekday.MONDAY
                }
                return travelDetails.recurringDays.contains(weekday)
            }
            return true
        }

        // 2. Single-Date Check (General Travel, Airport, Parcel, Shopping)
        val targetDateStr = dateFormat.format(date)
        val postDate = post.departureDate ?: ""
        val scheduledTime = post.scheduledTime ?: ""

        val todayCal = Calendar.getInstance()
        todayCal.set(Calendar.HOUR_OF_DAY, 0)
        todayCal.set(Calendar.MINUTE, 0)
        todayCal.set(Calendar.SECOND, 0)
        todayCal.set(Calendar.MILLISECOND, 0)

        val targetCal = Calendar.getInstance()
        targetCal.time = date
        targetCal.set(Calendar.HOUR_OF_DAY, 0)
        targetCal.set(Calendar.MINUTE, 0)
        targetCal.set(Calendar.SECOND, 0)
        targetCal.set(Calendar.MILLISECOND, 0)

        val diffDays = ((targetCal.timeInMillis - todayCal.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()

        if (diffDays == 0) { // TODAY
            if (scheduledTime.contains("I'm shopping now", ignoreCase = true) ||
                scheduledTime.contains("Today", ignoreCase = true) ||
                scheduledTime.contains("Flexible", ignoreCase = true)
            ) {
                return true
            }
        } else if (diffDays == 1) { // TOMORROW
            if (scheduledTime.contains("Tomorrow", ignoreCase = true)) {
                return true
            }
        }

        return postDate.contains(targetDateStr, ignoreCase = true) || scheduledTime.contains(targetDateStr, ignoreCase = true)
    }

    fun getNextOccurrence(post: Post, fromDate: Date): Date? {
        val travelDetails = post.travelDetails ?: return null
        if (travelDetails.subType != TravelSubtype.OFFICE) return null
        if (travelDetails.recurringDays.isEmpty()) return null
        
        val calendar = Calendar.getInstance()
        calendar.time = fromDate
        
        for (i in 0..30) {
            if (isActiveOn(post, calendar.time)) {
                return calendar.time
            }
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        
        return null
    }
}
