package ir.kitgroup.partnerManagement.navigation


sealed class Screen(val route: String) {

    data object Splash : Screen("splash")
    data object Login : Screen("login")
    data object Map : Screen("map")

    data object VisitorRoute : Screen("visitor_route")
    data object VisitorRouteDate : Screen("visitor_route_date/{visitorId}/{name}?date={date}") {
        fun createRoute(id: String, name: String, date: String? = null): String {
            val base = "visitor_route_date/${android.net.Uri.encode(id)}/${android.net.Uri.encode(name)}"
            return if (!date.isNullOrBlank()) {
                "$base?date=${android.net.Uri.encode(date)}"
            } else {
                base
            }
        }
    }


    data object Settings : Screen("settings")
    data object ThemeMode : Screen("themeMode")
    data object CenterInfo : Screen("center_info")
    data object AttendanceHistory :
        Screen("attendance_history?visitorId={visitorId}") {

        fun createRoute(visitorId: String? = null): String {
            return if (visitorId.isNullOrBlank()) {
                "attendance_history"
            } else {
                "attendance_history?visitorId=${android.net.Uri.encode(visitorId)}"
            }
        }
    }

    data object AttendanceLocation : Screen("attendance_location/{lat}/{lng}") {
        fun createRoute(lat: Double, lng: Double) = "attendance_location/$lat/$lng"
    }

    data object DashboardReportFilter : Screen("dashboard_report_filter")

    // Organization
    data object AddOrganization : Screen("add_organization")

    data object EditOrganization : Screen("add_organization/{organizationId}") {
        fun createRoute(organizationId: String) = "add_organization/$organizationId"
    }

    data object OrganizationDetail : Screen("organization_detail/{organizationId}") {
        fun createRoute(organizationId: String) = "organization_detail/$organizationId"
    }

    data object AssignVisitor :
        Screen("assign_visitor/{organizationId}")

    // Meetings
    data object MeetingDetail : Screen("meeting_detail/{meetingId}") {
        fun createRoute(meetingId: String): String {
            return "meeting_detail/$meetingId"
        }
    }

    data object EditMeeting :
        Screen("edit_meeting/{meetingId}") {

        fun createRoute(
            meetingId: String
        ): String {
            return "edit_meeting/$meetingId"
        }
    }

    data object AddMeeting : Screen("add_meeting?meetingId={meetingId}&organizationId={organizationId}&organizationIds={organizationIds}") {
        fun createRoute(meetingId: String? = null, organizationId: String? = null, organizationIds: String? = null): String {
            val params = mutableListOf<String>()
            if (meetingId != null) params.add("meetingId=$meetingId")
            if (organizationId != null) params.add("organizationId=$organizationId")
            if (organizationIds != null) params.add("organizationIds=$organizationIds")
            return if (params.isEmpty()) "add_meeting" else "add_meeting?${params.joinToString("&")}"
        }
    }


    //  Stand Types
    data object AdvertisingStandMenu : Screen("advertising_stand_menu")

    data object StandTypesList : Screen("stand_types_list")

    data object AddStandTypes : Screen(
        route = "add_stand_types/{standTypeId}"
    ) {
        const val ITEM_ID_ARGUMENT = "standTypeId"
        const val NEW_ITEM_ID = "new"

        fun createRoute(
            standTypeId: String = NEW_ITEM_ID
        ): String {
            return "add_stand_types/$standTypeId"
        }
    }

    data object AssignedStandsVisitorList :
        Screen("assigned_stands_visitor_list")

    data object AddAssignedStandsVisitorVisitor :
        Screen("add_assigned_stands_visitor")

    data object AssignedStandsOrganizationList :
        Screen("assigned_stands_organization_list")


    data object AddAssignedStandsOrganization : Screen(
        "add_assigned_stands_org?organizationId={organizationId}&assignedStandId={assignedStandId}&meetingId={meetingId}"
    ) {
        const val BASE_ROUTE = "add_assigned_stands_org"
        const val ORGANIZATION_ID_ARGUMENT = "organizationId"
        const val ASSIGNED_STAND_ID_ARGUMENT = "assignedStandId"
        const val MEETING_ID_ARGUMENT = "meetingId"

        fun createRoute(
            organizationId: String? = null,
            assignedStandId: String? = null,
            meetingId: String? = null
        ): String {
            val params = buildList {
                if (!organizationId.isNullOrBlank()) {
                    add("$ORGANIZATION_ID_ARGUMENT=$organizationId")
                }
                if (!assignedStandId.isNullOrBlank()) {
                    add("$ASSIGNED_STAND_ID_ARGUMENT=$assignedStandId")
                }
                if (!meetingId.isNullOrBlank()) {
                    add("$MEETING_ID_ARGUMENT=$meetingId")
                }
            }

            return if (params.isEmpty()) {
                BASE_ROUTE
            } else {
                "$BASE_ROUTE?${params.joinToString("&")}"
            }
        }
    }


    data object AssignedStandsDetail : Screen(
        route = "assigned_stands_detail/{assignedStandId}"
    ) {
        fun createRoute(assignedStandId: String): String {
            return "assigned_stands_detail/$assignedStandId"
        }
    }

    //Report
    data object ReportMenu : Screen("report_menu")
    data object VisitorList : Screen("visitor_list")
    data object VisitorsPerformance : Screen("visitors_performance_dashboard")
    data object ReportContract : Screen("report_contract")
    data object OrganizationPerformance : Screen("organization_performance")


    // Contracts
    data object ContractsList : Screen("contract_list")

    data object ContractDetail : Screen("contract_detail/{contractId}") {
        fun createRoute(contractId: String) = "contract_detail/$contractId"
    }

    data object AddContract : Screen("addContract") {

        const val ORGANIZATION_ID_ARGUMENT = "organizationId"
        const val MEETING_ID_ARGUMENT = "meetingId"
        const val CONTRACT_ID_ARGUMENT = "contractId"

        fun createRoute(
            organizationId: String? = null,
            meetingId: String? = null,
            contractId: String? = null
        ): String {
            val params = buildList {
                if (!organizationId.isNullOrBlank()) {
                    add("$ORGANIZATION_ID_ARGUMENT=$organizationId")
                }
                if (!meetingId.isNullOrBlank()) {
                    add("$MEETING_ID_ARGUMENT=$meetingId")
                }
                if (!contractId.isNullOrBlank()) {
                    add("$CONTRACT_ID_ARGUMENT=$contractId")
                }
            }

            return if (params.isEmpty()) {
                route
            } else {
                "$route?${params.joinToString("&")}"
            }
        }
    }

    data object EditContract : Screen("edit_contract/{contractId}") {

        const val CONTRACT_ID_ARGUMENT = "contractId"

        fun createRoute(
            contractId: String
        ): String {
            return "edit_contract/$contractId"
        }
    }


    data object AddSerialOffer : Screen(
        "add_serialOffer?organizationId={organizationId}&meetingId={meetingId}"
    ) {
        const val BASE_ROUTE = "add_serialOffer"
        const val ORGANIZATION_ID_ARGUMENT = "organizationId"
        const val MEETING_ID_ARGUMENT = "meetingId"

        fun createRoute(
            organizationId: String? = null,
            meetingId: String? = null
        ): String {
            val params = buildList {
                if (!organizationId.isNullOrBlank()) {
                    add("$ORGANIZATION_ID_ARGUMENT=$organizationId")
                }
                if (!meetingId.isNullOrBlank()) {
                    add("$MEETING_ID_ARGUMENT=$meetingId")
                }
            }

            return if (params.isEmpty()) {
                BASE_ROUTE
            } else {
                "$BASE_ROUTE?${params.joinToString("&")}"
            }
        }
    }


    data object EditSerialOffer : Screen("edit_serialOffer/{serialId}") {
        fun createRoute(serialId: String): String =
            "edit_serialOffer/$serialId"
    }

    data object AssignedSerialDetail : Screen("assigned_serial_detail/{serialId}") {
        fun createRoute(serialId: String) = "assigned_serial_detail/$serialId"
    }

    // add Offer
    data object AddOffer : Screen("add_Offer")

    data object EditOffer : Screen("edit_offer/{offerId}") {
        fun createRoute(offerId: String): String =
            "edit_offer/$offerId"
    }

    // offer detail list
    data object OfferDetailList : Screen("offer_detail_list/{offerId}") {
        fun createRoute(offerId: String) = "offer_detail_list/$offerId"
    }

    // add Offer detail
    data object AddOfferDetail :
        Screen("add_offer_detail/{offerTicketPlanId}?offerTicketPlanName={offerTicketPlanName}") {
        fun createRoute(offerTicketPlanId: String, offerTicketPlanName: String = ""): String {
            val encodedName = runCatching {
                java.net.URLEncoder.encode(offerTicketPlanName, "UTF-8")
            }.getOrDefault("")
            return "add_offer_detail/$offerTicketPlanId?offerTicketPlanName=$encodedName"
        }
    }

    data object EditOfferDetail : Screen("edit_offer_detail/{offerDetailId}") {
        fun createRoute(offerDetailId: String): String = "edit_offer_detail/$offerDetailId"
    }

    // offer detail
    data object OfferDetail : Screen("offer_detail/{offerDetailId}") {
        fun createRoute(offerDetailId: String) = "offer_detail/$offerDetailId"
    }


    // درون شیء مربوط به مسیرها، مثلاً Screen.Map
    object MapScreen {
        const val ROUTE = "map_screen?lat={lat}&lng={lng}&isReadOnly={isReadOnly}"

        fun createRoute(
            latitude: Double? = null,
            longitude: Double? = null,
            isReadOnly: Boolean = false
        ): String {
            return if (latitude != null && longitude != null) {
                "map_screen?lat=$latitude&lng=$longitude&isReadOnly=$isReadOnly"
            } else {
                "map_screen?isReadOnly=$isReadOnly"
            }
        }
    }

    object VisitorRouteMap {
        const val route = "visitor_route_map/{visitorId}/{from}/{to}/{type}"

        fun createRoute(visitorId: String, from: Long, to: Long, type: String): String =
            "visitor_route_map/${android.net.Uri.encode(visitorId)}/$from/$to/$type"
    }


    data object AddEditRequest :
        Screen("add_request?visitorRequestId={visitorRequestId}") {

        fun createRoute(
            visitorRequestId: String? = null,
        ): String {
            val params = mutableListOf<String>()
            if (!visitorRequestId.isNullOrBlank()) {
                params.add("visitorRequestId=$visitorRequestId")
            }

            return if (params.isEmpty()) {
                "add_request"
            } else {
                "add_request?${params.joinToString("&")}"
            }
        }
    }

    data object RequestDetail : Screen("Request_detail/{visitorRequestId}") {
        fun createRoute(visitorRequestId: String): String {
            return "Request_detail/$visitorRequestId"
        }
    }

    data object OrganizationLocation :
        Screen("organization_location/{lat}/{lng}") {

        fun createRoute(lat: Double, lng: Double): String {
            return "organization_location/$lat/$lng"
        }
    }


    // در Screen.kt
    object OptimizedRouteMap : Screen("visitor_route_map_optimized/{sortedIds}") {
        fun createRoute(sortedIds: String): String = "visitor_route_map_optimized/$sortedIds"
    }

    object SerialSearch : Screen("serial_search")


}
