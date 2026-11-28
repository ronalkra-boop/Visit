package com.example.visits.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object ServicesRoute

@Serializable
data object NewVisitorsRoute

@Serializable
data object MembersRoute

@Serializable
data object StatsRoute

@Serializable
data object SettingsRoute

@Serializable
data object AbsentMembersRoute

@Serializable
data class AttendanceRoute(val visitId: String)

@Serializable
data class VisitorProfileRoute(val visitorId: String)
