package ir.kitgroup.partnerManagement.core.ui.util

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.ImageVector
import ir.kitgroup.partnerManagement.R
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import java.io.File

import android.content.Context
import android.provider.OpenableColumns

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

enum class Status {
    DONE,
    PLANNED,
    CANCELLED
}

enum class OrganizationType(
    val code: Int,
    @StringRes val titleRes: Int
) {
    HOTEL(
        code = 1,
        titleRes = R.string.organization_type_hotel
    ),

    GOVERNMENT_OFFICE(
        code = 2,
        titleRes = R.string.organization_type_government_office
    ),

    PRIVATE_COMPANY(
        code = 3,
        titleRes = R.string.organization_type_private_company
    ),

    KIOSK(
        code = 4,
        titleRes = R.string.organization_type_kiosk
    ),

    ORGANIZATION_INSTITUTION(
        code = 5,
        titleRes = R.string.organization_type_organization_institution
    ),

    GUEST_HOUSE_INN(
        code = 6,
        titleRes = R.string.organization_type_guest_house_inn
    ),

    SUITE_APARTMENT_HOTEL(
        code = 7,
        titleRes = R.string.organization_type_suite_apartment_hotel
    ),

    RESIDENTIAL_COMPLEX_GUEST_HOUSE(
        code = 8,
        titleRes = R.string.organization_type_residential_complex_guest_house
    ),

    EDUCATIONAL_CULTURAL_RECREATIONAL_WELFARE(
        code = 9,
        titleRes = R.string.organization_type_educational_cultural_recreational_welfare
    ),

    HUSSEINIYAH_PILGRIM_HOUSE_ENDOWMENT(
        code = 10,
        titleRes = R.string.organization_type_husseiniyah_pilgrim_house_endowment
    );

    companion object {
        fun fromCode(code: Int): OrganizationType? {
            return entries.firstOrNull { it.code == code }
        }
    }
}

enum class OrganizationLevel(
    val code: Int,
    @StringRes val titleRes: Int
) {
    NORMAL(
        code = 0,
        titleRes = R.string.organization_level_normal
    ),

    MEDIUM(
        code = 1,
        titleRes = R.string.organization_level_medium
    ),

    ABOVE_MEDIUM(
        code = 2,
        titleRes = R.string.organization_level_above_medium
    ),

    EXCELLENT(
        code = 3,
        titleRes = R.string.organization_level_excellent
    );

    companion object {
        fun fromCode(code: Int): OrganizationLevel? {
            return entries.firstOrNull { it.code == code }
        }
    }
}


enum class AssignedStandFilterTab(val titleRes: Int) {
    All(R.string.label_all),
    Active(R.string.status_active),
    Draft(R.string.status_draft),
    Returned(R.string.status_returned),
    Cancelled(R.string.status_cancelled)
}


enum class OrganizationDetailTab(
    @StringRes val titleRes: Int
) {
    BASIC_INFO(
        titleRes = R.string.tab_organization_basic_info
    ),
    PERSONS(
        titleRes = R.string.tab_organization_persons
    ),
    GENERAL_INFO(
        titleRes = R.string.tab_organization_general_info
    ),
    VISITS(
        titleRes = R.string.tab_visits
    ),
    STANDS(
        titleRes = R.string.tab_organization_stands
    ),

    WARNING(
        titleRes = R.string.tab_organization_warnings
    ),
    SERIALS(
        titleRes = R.string.tab_organization_serials
    ),
    TICKET(
        titleRes = R.string.tab_organization_ticket
    ),
    VISITOR(
        titleRes = R.string.tab_organization_visitor
    ),
    CONTRACTS(
        titleRes = R.string.tab_organization_contracts
    )
}

enum class StatusColor {
    SUCCESS,
    ERROR,
    WARNING,
    INFO,
    PURPLE,
    NEUTRAL
}


enum class OrganizationStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {

    INITIAL_REGISTRATION(0, R.string.status_initial_registration, StatusColor.PURPLE),
    ACTIVE(1, R.string.status_active, StatusColor.SUCCESS),
    YELLOW(5, R.string.status_yellow, StatusColor.WARNING),
    INACTIVE(2, R.string.status_inactive, StatusColor.ERROR),
    ORANGE(6, R.string.status_orange, StatusColor.WARNING);

    companion object {
        fun fromId(id: Int?): OrganizationStatus =
            entries.find { it.id == id } ?: INITIAL_REGISTRATION
    }
}

enum class VisitorOrganizationStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {
    INITIAL_REGISTRATION(0, R.string.status_initial_registration, StatusColor.INFO),
    ACTIVE(1, R.string.status_active, StatusColor.SUCCESS),
    INACTIVE(2, R.string.status_inactive, StatusColor.ERROR);

    companion object {
        fun fromId(id: Int?): VisitorOrganizationStatus =
            entries.find { it.id == id } ?: ACTIVE
    }
}


enum class PersonOrganizationStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {
    DRAFT(0, R.string.status_draft, StatusColor.INFO),
    ACTIVE(1, R.string.status_active, StatusColor.SUCCESS),
    INACTIVE(3, R.string.status_inactive, StatusColor.ERROR),
    BLOCK(3, R.string.status_blocked, StatusColor.ERROR);

    companion object {
        fun fromId(id: Int?): PersonOrganizationStatus =
            entries.find { it.id == id } ?: DRAFT
    }
}

enum class MeetingStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {
    PLANNED(0, R.string.status_planned, StatusColor.INFO),
    DONE(1, R.string.status_done, StatusColor.SUCCESS),
    CANCELLED(2, R.string.status_cancelled, StatusColor.ERROR);

    companion object {
        fun fromId(id: Int?): MeetingStatus =
            MeetingStatus.entries.find { it.id == id } ?: PLANNED
    }
}


enum class MeetingType(
    val value: Int,
    @StringRes val titleRes: Int,
    val icon: ImageVector
) {
    PHONE(
        value = 0,
        titleRes = R.string.visit_type_phone, // تلفنی
        icon = Icons.Default.Phone
    ),
    PLANNED_IN_PERSON(
        value = 1,
        titleRes = R.string.visit_type_planned_in_person, // حضوری برنامه‌ریزی شده
        icon = Icons.Default.Schedule
    ),
    UNPLANNED_IN_PERSON(
        value = 2,
        titleRes = R.string.visit_type_unplanned_in_person, // حضوری غیر برنامه‌ریزی شده
        icon = Icons.Default.DirectionsWalk
    ),
    URGENT_IN_PERSON(
        value = 3,
        titleRes = R.string.visit_type_urgent_in_person, // حضوری فوری
        icon = Icons.Default.FlashOn
    );

    companion object {
        fun fromValue(value: Int?): MeetingType {
            return entries.firstOrNull { it.value == value } ?: PHONE
        }
    }
}


enum class DisplayType(val id: Int, @StringRes val titleRes: Int) {
    PRINT(0, R.string.display_type_print),           // چاپی
    DIGITAL(1, R.string.display_type_digital),       // دیجیتال
    INTERACTIVE(2, R.string.display_type_interactive); // تعاملی

    companion object {
        fun fromId(id: Int?): DisplayType? = entries.find { it.id == id }
    }
}

enum class InstallationType(val id: Int, @StringRes val titleRes: Int) {
    FIXED(0, R.string.installation_type_fixed),       // ثابت
    PORTABLE(1, R.string.installation_type_portable), // پرتال
    WALL(2, R.string.installation_type_wall),         // دیواری
    HANGING(3, R.string.installation_type_hanging),   // آویزی
    STANDING(4, R.string.installation_type_standing), // ایستاده
    DESKTOP(5, R.string.installation_type_desktop);   // رومیزی

    companion object {
        fun fromId(id: Int?): InstallationType? = entries.find { it.id == id }
    }
}

enum class StandType(val id: Int, @StringRes val titleRes: Int) {
    BANNER(0, R.string.stand_type_banner),             // بنری
    BROCHURE_STAND(1, R.string.stand_type_brochure),   // استند بروشور
    DESKTOP_STAND(2, R.string.stand_type_desktop),     // استند رومیزی
    BACKLIGHT(3, R.string.stand_type_backlight),       // بک لایت
    ROLLUP(4, R.string.stand_type_rollup),             // رول آپ
    X_STAND(5, R.string.stand_type_xstand),            // ایکس استند
    POPUP(6, R.string.stand_type_popup),               // پاپ آپ
    KIOSK(7, R.string.stand_type_kiosk),               // کیوسک
    GUIDE(8, R.string.stand_type_guide),               // راهنما
    BRANDING(9, R.string.stand_type_branding),         // برندینگ
    OTHER(10, R.string.stand_type_other);              // سایر

    companion object {
        fun fromId(id: Int?): StandType? = entries.find { it.id == id }
    }
}

enum class AssignmentType(val id: Int, @StringRes val titleRes: Int) {
    ASSIGN_TO_ORGANIZATION(1, R.string.assign_type_to_organization), // تخصیص به سازمان
    ASSIGN_TO_VISITOR(2, R.string.assign_type_to_visitor),      // تخصیص به بازاریاب
    RETURN(3, R.string.assign_type_return),                          // عودت
    COLLECT(4, R.string.assign_type_collect),                        // جمع آوری
    TERMINATE(5, R.string.assign_type_terminate);                    // خاتمه

    companion object {
        fun fromId(id: Int?): AssignmentType? = entries.find { it.id == id }
    }
}

enum class AssignmentMode(val id: Int, @StringRes val titleRes: Int) {
    TABLIGHATI(0, R.string.assign_mode_tablighati), // تبلیغاتی
    AMANI(1, R.string.assign_mode_amani),           // امانی
    EJAREHI(2, R.string.assign_mode_ejarehi);       // اجاره‌ای

    companion object {
        fun fromId(id: Int?): AssignmentMode? = entries.find { it.id == id }
    }
}

enum class StandAssignmentStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {
    DRAFT(0, R.string.status_draft, StatusColor.INFO),
    ACTIVE_DELIVERED(1, R.string.status_active_delivered, StatusColor.SUCCESS),
    RETURNED(2, R.string.status_returned, StatusColor.ERROR),
    CANCELED(3, R.string.status_cancelled, StatusColor.ERROR);

    companion object {
        fun fromId(id: Int?): StandAssignmentStatus =
            entries.find { it.id == id } ?: DRAFT
    }
}

enum class OfferPlanStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {
    DRAFT(0, R.string.status_draft, StatusColor.INFO),
    ACTIVE(1, R.string.status_active, StatusColor.SUCCESS),
    SUSPENDED(2, R.string.status_inactive_suspended, StatusColor.ERROR),
    CLOSED(3, R.string.status_closed, StatusColor.ERROR);

    companion object {
        fun fromId(id: Int?): OfferPlanStatus =
            entries.find { it.id == id } ?: DRAFT
    }
}


enum class CommissionType(
    val id: Int,
    @StringRes val titleRes: Int
) {
    NONE(0, R.string.commission_none),
    PERCENTAGE(1, R.string.commission_percentage),
    FIXED_AMOUNT(2, R.string.commission_fixed);

    companion object {
        fun fromId(id: Int?): CommissionType =
            entries.find { it.id == id } ?: NONE
    }
}

enum class DiscountType(
    val id: Int,
    @StringRes val titleRes: Int
) {
    NONE(0, R.string.discount_none),
    PERCENTAGE(1, R.string.discount_percentage),
    FIXED_AMOUNT(2, R.string.discount_fixed);

    companion object {
        fun fromId(id: Int?): DiscountType =
            entries.find { it.id == id } ?: NONE
    }
}

enum class PersonCategory(
    val id: Int,
    @StringRes val titleRes: Int
) {
    UNASSIGNED(0, R.string.gender_none),
    ADULT(1, R.string.label_category_adult),
    CHILD(2, R.string.label_category_child);

    companion object {
        fun fromId(id: Int?): PersonCategory {
            return entries.firstOrNull { it.id == id } ?: UNASSIGNED
        }
    }
}

enum class GenderType(
    val id: Int,
    @StringRes val titleRes: Int
) {
    UNASSIGNED(0, R.string.gender_none),
    MALE(1, R.string.gender_male),
    FEMALE(2, R.string.gender_female),
    NOT_REQUIRED(3, R.string.gender_not_required);

    companion object {
        fun fromId(id: Int?): GenderType =
            entries.find { it.id == id } ?: UNASSIGNED
    }
}

enum class PersonGenderType(
    val id: Int,
    @StringRes val titleRes: Int
) {
    MALE(
        id = 0,
        titleRes = R.string.gender_male
    ),
    FEMALE(
        id = 1,
        titleRes = R.string.gender_female
    );

    companion object {
        fun fromId(id: Int?): PersonGenderType? {
            return entries.firstOrNull { it.id == id }
        }
    }
}

enum class CustomerType(
    val id: Int,
    @StringRes val titleRes: Int
) {
    MALE(
        id = 1,
        titleRes = R.string.label_iran
    ),
    FEMALE(
        id = 2,
        titleRes = R.string.label_foreign
    );

    companion object {
        fun fromId(id: Int?): CustomerType? {
            return entries.firstOrNull { it.id == id }
        }
    }
}

enum class OfferDetailPlanStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {
    ACTIVE(0, R.string.status_active, StatusColor.SUCCESS),
    TEMPORARILY_STOPPED(1, R.string.status_temporarily_stopped, StatusColor.WARNING),
    REVOKED(2, R.string.status_revoked, StatusColor.ERROR);

    companion object {
        fun fromId(id: Int?): OfferDetailPlanStatus =
            entries.find { it.id == id } ?: ACTIVE
    }
}


enum class CooperationModel(
    val id: Int,
    @StringRes val titleRes: Int
) {
    REFERRAL_VOUCHER(0, R.string.cooperation_model_referral_voucher),
    DIRECT_ORGANIZATION_PURCHASE(1, R.string.cooperation_model_direct_organization_purchase);

    companion object {
        fun fromId(id: Int?): CooperationModel? = entries.firstOrNull { it.id == id }
    }
}


enum class SettlementPeriodType(
    val id: Int,
    @StringRes val titleRes: Int
) {
    NONE(0, R.string.settlement_none),
    DAILY(1, R.string.settlement_daily),
    WEEKLY(2, R.string.settlement_weekly),
    MONTHLY(3, R.string.settlement_monthly),
    OTHER(4, R.string.settlement_other);

    companion object {
        fun fromId(id: Int?): SettlementPeriodType? = entries.firstOrNull { it.id == id }
    }
}

enum class ContractStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {

    DRAFT(0, R.string.status_draft, StatusColor.INFO),
    ACTIVE(1, R.string.status_active, StatusColor.SUCCESS),
    SUSPENDED(2, R.string.status_suspend, StatusColor.ERROR),
    INACTIVE(3, R.string.status_inactive, StatusColor.ERROR);

    companion object {
        fun fromId(id: Int?): ContractStatus =
            entries.find { it.id == id } ?: DRAFT
    }
}


enum class ContractOfferStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {

    DRAFT(0, R.string.status_draft, StatusColor.INFO),
    ACTIVE(1, R.string.status_allocated_active, StatusColor.SUCCESS),
    SUSPENDED(2, R.string.status_suspended, StatusColor.ERROR),
    EXHAUSTED(3, R.string.status_quota_exhausted, StatusColor.ERROR);

    companion object {
        fun fromId(id: Int?): ContractOfferStatus =
            entries.find { it.id == id } ?: DRAFT
    }
}


enum class TicketStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {
    ASSIGNED_NOT_ISSUED(-1, R.string.status_ticket_assigned_not_issued, StatusColor.WARNING),
    ISSUED(0, R.string.status_issued, StatusColor.SUCCESS),
    CONSUMED(1, R.string.status_consumed, StatusColor.INFO),
    CANCELLATION(2, R.string.status_cancellation, StatusColor.ERROR);

    companion object {
        fun fromId(id: Int?): TicketStatus =
            entries.find { it.id == id } ?: ASSIGNED_NOT_ISSUED
    }
}


enum class UserRole(
    val code: String,
    val title: String,
    @StringRes val titleRes: Int? = null
) {
    MARKETER(code = "0", title = "بازاریاب", titleRes = R.string.role_visitor),
    SUPERVISOR(code = "1", title = "سرپرست", titleRes = R.string.role_supervisor),
    RECEPTION(code = "2", title = "پذیرش", titleRes = R.string.role_reception),
    FINANCE(code = "3", title = "مالی", titleRes = R.string.role_finance),
    OTHER(code = "4", title = "سایر", titleRes = R.string.role_other),
    ADMIN(code = "ADMIN", title = "مدیر سیستم", titleRes = R.string.role_admin);

    companion object {

        fun fromCode(codeOrName: String?): UserRole {
            if (codeOrName.isNullOrBlank()) return ADMIN
            val byCode = entries.find { it.code.equals(codeOrName.trim(), ignoreCase = true) }
            if (byCode != null) return byCode
            return entries.find { it.name.equals(codeOrName.trim(), ignoreCase = true) } ?: ADMIN
        }
    }
}


enum class PersonOrganizationRole(
    val id: Int,
    @StringRes val titleRes: Int
) {
    EMPLOYEE(
        id = 0,
        titleRes = R.string.role_organization_employee
    ),

    SUPERVISOR(
        id = 1,
        titleRes = R.string.role_supervisor
    ),

    MANAGER(
        id = 3,
        titleRes = R.string.role_manager
    );

    companion object {
        fun fromId(id: Int?): PersonOrganizationRole? {
            return entries.firstOrNull { it.id == id }
        }
    }
}

enum class SecondaryButtonVariant {
    OUTLINED,
    FILLED
}

enum class SyncStatus {
    SYNCED,          // ارسال شده و همگام با سرور
    PENDING_INSERT,  // جدید در دستگاه ایجاد شده و هنوز سرور ندیده
    PENDING_UPDATE,  // ویرایش آفلاین شده
    PENDING_DELETE   // در آفلاین حذف/خاتمه یافته
}

enum class AttachmentContext {
    ORGANIZATION,
    MEETING
}

enum class AttachmentFileType(
    val id: Int,
    @StringRes val titleRes: Int
) {
    SIGNBOARD_IMAGE(
        id = 2,
        titleRes = R.string.attachment_type_signboard_image
    ),
    LOBBY_IMAGE(
        id = 1,
        titleRes = R.string.attachment_type_lobby_image
    ),
    OTHER_IMAGES(
        id = 3,
        titleRes = R.string.attachment_type_other
    ),
    CONTRACT(
        id = 10,
        titleRes = R.string.attachment_type_contract
    ),
    INTRODUCTION_LETTER(
        id = 11,
        titleRes = R.string.attachment_type_introduction_letter
    ),
    RECEIPT(
        id = 13,
        titleRes = R.string.attachment_type_receipt
    )
    ;

    companion object {
        fun fromId(id: Int?): AttachmentFileType? {
            return entries.firstOrNull { it.id == id }
        }

        fun getAvailableTypes(
            context: AttachmentContext,
            isDocument: Boolean = false
        ): List<AttachmentFileType> {
            return when (context) {
                AttachmentContext.ORGANIZATION -> {
                    //  اگر فایل (ورد/پی‌دی‌اف) بود سردر و لابی حذف شوند، اگر عکس بود همه بیایند
                    if (isDocument) {
                        entries.filter { it != SIGNBOARD_IMAGE && it != LOBBY_IMAGE }
                    } else {
                        entries
                    }
                }

                AttachmentContext.MEETING -> {
                    entries.filter { it != SIGNBOARD_IMAGE && it != LOBBY_IMAGE }
                }
            }
        }


    }
}


enum class RequestStatus(
    override val id: Int,
    override val titleRes: Int,
    override val colorType: StatusColor
) : AppStatus {
    INITIAL_REGISTRATION(0, R.string.status_initial_registration, StatusColor.INFO),
    REVIRE(1, R.string.status_review, StatusColor.WARNING),
    DONE(2, R.string.status_done_confirm, StatusColor.SUCCESS),
    REJECTED(3, R.string.status_rejected, StatusColor.ERROR);

    companion object {
        fun fromId(id: Int?): RequestStatus =
            RequestStatus.entries.find { it.id == id } ?: INITIAL_REGISTRATION
    }
}

fun openDownloadedFile(context: Context, file: File) {
    if (!file.exists()) return

    // استخراج MimeType بر اساس پسوند فایل
    val extension = android.webkit.MimeTypeMap.getFileExtensionFromUrl(file.absolutePath)
    val mimeType =
        android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase())
            ?: "*/*"

    val uri = androidx.core.content.FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )

    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

fun isDocumentUri(context: Context, uri: Uri): Boolean {
    // بررسی MimeType از طریق سیستم‌عامل
    val mimeType = context.contentResolver.getType(uri)?.lowercase()
    if (mimeType != null) {
        if (mimeType.startsWith("image/")) return false
        if (mimeType.contains("pdf") ||
            mimeType.contains("msword") ||
            mimeType.contains("wordprocessingml") ||
            mimeType.contains("officedocument")
        ) {
            return true
        }
    }

    //  بررسی نام واقعی فایل از ContentResolver
    var fileName: String? = null
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) {
                fileName = cursor.getString(nameIndex)
            }
        }
    } catch (_: Exception) {
    }

    val targetName = fileName ?: uri.lastPathSegment.orEmpty()
    val ext = targetName.substringAfterLast('.', "").lowercase()

    return ext in listOf("pdf", "doc", "docx")
}

const val NESHAN_STYLE_URL =
    "https://static.neshan.org/sdk/maplibre/styles/dark.json"


enum class AttendanceType(
    val value: Int,
    val title: String,
    @StringRes val stringResId: Int
) {
    ENTRY(
        value = 1,
        title = "ورود",
        stringResId = R.string.attendance_type_entry
    ),
    EXIT(
        value = 2,
        title = "خروج",
        stringResId = R.string.attendance_type_exit
    ),
    LEAVE(
        value = 3,
        title = "مرخصی",
        stringResId = R.string.attendance_type_leave
    ),
    MISSION(
        value = 4,
        title = "ماموریت",
        stringResId = R.string.attendance_type_mission
    );

    companion object {
        fun fromValue(value: Int?): AttendanceType? {
            return entries.firstOrNull { it.value == value }
        }

        fun fromValueOrDefault(value: Int?, default: AttendanceType = ENTRY): AttendanceType {
            return entries.firstOrNull { it.value == value } ?: default
        }
    }
}

enum class VisitorType(val id: Int, @StringRes val titleRes: Int) {
    NOTHING(0, R.string.label_unknown), // هیچی
    INPERSON(1, R.string.visit_type_in_person),      // حضوری
    PHONE(2, R.string.visit_type_phone);        // تلفنی

    companion object {
        fun fromId(id: Int?): VisitorType? = entries.find { it.id == id }
    }
}

enum class VisitDateFilter(val title: String) {
    NOT_VISITED("بازدید نشده"),
    TODAY("امروز"),
    YESTERDAY("دیروز"),
    TOMORROW("فردا"),
    LAST_WEEK("هفته گذشته"),
    LAST_TWO_WEEKS("دو هفته قبل"),
    LAST_MONTH("ماه گذشته"),
    NEXT_WEEK("هفته آینده"),
    NEXT_TWO_WEEKS("دو هفته بعد"),
    NEXT_MONTH("ماه آینده")
}
