package ir.kitgroup.partnerManagement.feature.update

enum class UpdateType { NONE, OPTIONAL, FORCED }

data class AppUpdateState(
    val type: UpdateType = UpdateType.NONE,
    val newVersion: String = "",
    val updateLink: String = "",
    val dismissed: Boolean = false
) {
    val shouldShow: Boolean
        get() = type != UpdateType.NONE && !(type == UpdateType.OPTIONAL && dismissed)
}
