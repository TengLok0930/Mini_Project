package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance

sealed interface AdminCanteenAction {

    data object BackClicked : AdminCanteenAction

    data object CreateCanteenClicked : AdminCanteenAction

    data object RetryClicked : AdminCanteenAction

    data class EditCanteenClicked(
        val canteenId: Int
    ) : AdminCanteenAction
}