package ir.kitgroup.partnerManagement.feature.ticket_issue.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.network.model.TicketIssueResponseDto
import ir.kitgroup.partnerManagement.feature.ticket_issue.repository.SerialSearchRepository
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * مدل نگهداری وضعیت فیلدهای فرم صدور و مصرف آنی
 */
data class IssueDialogFormState(
    val customerName: String = "",
    val customerMobile: String = "",
    val ticketCount: String = "1",
    val personCategory: Int = 0, // 0: ایرانی, 1: اتباع خارجی
    val gender: Int? = null,
    val ageCategory: Int? = null,
    val issuedDate: String = "1405/10/06"
)

@HiltViewModel
class SerialSearchViewModel @Inject constructor(
    private val serialSearchRepository: SerialSearchRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    // --- وضعیت‌های بخش جستجو ---
    var searchQuery by mutableStateOf("")
        private set

    var searchResult by mutableStateOf<TicketIssueResponseDto?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var isActionLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    // --- وضعیت‌های دیالوگ صدور و مصرف ---
    var showIssueDialog by mutableStateOf(false)
        private set

    var selectedTicketForIssue by mutableStateOf<TicketIssueResponseDto?>(null)
        private set

    var formState by mutableStateOf(IssueDialogFormState())
        private set

    // --- توابع مدیریت جستجو و ورودی‌ها ---
    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun clearSearchQuery() {
        searchQuery = ""
    }

    fun clearError() {
        errorMessage = null
    }

    // --- توابع مدیریت دیالوگ و فیلدهای فرم ---
    fun openIssueDialog(ticket: TicketIssueResponseDto) {
        selectedTicketForIssue = ticket
        formState = IssueDialogFormState() // ریست کردن فرم به مقادیر اولیه
        showIssueDialog = true
    }

    fun dismissIssueDialog() {
        showIssueDialog = false
        selectedTicketForIssue = null
    }

    fun updateCustomerName(name: String) {
        formState = formState.copy(customerName = name)
    }

    fun updateCustomerMobile(mobile: String) {
        formState = formState.copy(customerMobile = mobile)
    }

    fun updateTicketCount(count: String) {
        formState = formState.copy(ticketCount = count)
    }

    fun updatePersonCategory(category: Int) {
        formState = formState.copy(personCategory = category)
    }

    fun updateGender(gender: Int?) {
        formState = formState.copy(gender = gender)
    }

    fun updateAgeCategory(ageCategory: Int?) {
        formState = formState.copy(ageCategory = ageCategory)
    }

    fun updateIssuedDate(date: String) {
        formState = formState.copy(issuedDate = date)
    }

    // --- عملیات شبکه ---
    fun searchSerial(isOnline: Boolean) {
        val serial = searchQuery.trim()
        if (serial.isBlank()) {
            errorMessage = context.getString(R.string.error_serial_empty)
            return
        }

        viewModelScope.launch {
            if (!isOnline) {
                errorMessage = context.getString(R.string.error_network_internet)
                return@launch
            }

            isLoading = true
            errorMessage = null
            searchResult = null

            val result = serialSearchRepository.getSerialDetails(serial)
            result.onSuccess { data ->
                searchResult = data
                if (data == null) {
                    errorMessage = context.getString(R.string.msg_no_item_found)
                }
            }.onFailure { e ->
                errorMessage = e.localizedMessage ?: context.getString(R.string.msg_server_error)
            }
            isLoading = false
        }
    }

    /**
     * ثبت نهایی، صدور و مصرف بلیت همراه با ارسال داده‌های فرم دیالوگ
     */
    fun confirmAndIssueTicket(ticketId: String, isOnline: Boolean) {
        if (ticketId.isBlank()) return

        viewModelScope.launch {
            if (!isOnline) {
                errorMessage = context.getString(R.string.error_network_internet)
                return@launch
            }

            isActionLoading = true
            // در صورت اضافه شدن پارامترهای فرم به متد Repository، مقادیر formState به آن پاس داده می‌شوند
            val result = serialSearchRepository.changeSerialStatus(ticketId, status = 1)
            result.onSuccess {
                errorMessage = context.getString(R.string.msg_ticket_issued_and_consumed_success)
                dismissIssueDialog()
                searchSerial(isOnline = true)
            }.onFailure { e ->
                errorMessage = e.localizedMessage ?: context.getString(R.string.msg_server_error)
            }
            isActionLoading = false
        }
    }

    /**
     * ابطال سریال
     */
    fun cancelSerial(ticketId: String, isOnline: Boolean) {
        if (ticketId.isBlank()) return

        viewModelScope.launch {
            if (!isOnline) {
                errorMessage = context.getString(R.string.error_network_internet)
                return@launch
            }

            isActionLoading = true
            val result = serialSearchRepository.changeSerialStatus(ticketId, status = 2)
            result.onSuccess {
                errorMessage = context.getString(R.string.msg_serial_cancelled_success)
                searchSerial(isOnline = true)
            }.onFailure { e ->
                errorMessage = e.localizedMessage ?: context.getString(R.string.msg_server_error)
            }
            isActionLoading = false
        }
    }
}
