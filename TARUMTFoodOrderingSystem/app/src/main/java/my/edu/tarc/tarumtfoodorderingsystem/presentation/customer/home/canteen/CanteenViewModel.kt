package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.canteen

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository

data class CustomerCanteenItem(
    val id: Int,
    val name: String,
    val imageUrl: String? = null,
    @DrawableRes val imageRes: Int? = null,
    val isAvailable: Boolean = true
)

data class CanteenUiState(
    val canteens: List<CustomerCanteenItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val availableCanteens: List<CustomerCanteenItem>
        get() = canteens.filter {
            it.isAvailable
        }
}

class CanteenViewModel(
    private val repository: CanteenRepository): ViewModel() {

    private val _uiState = MutableStateFlow(
        CanteenUiState()
    )

    val uiState = _uiState.asStateFlow()

    init {
        loadCanteens()
    }

    private fun loadCanteens() {
        viewModelScope.launch {
            _uiState.value = CanteenUiState(isLoading = true)

            try {
                val canteenList = repository.getAll()

                val itemList = mutableListOf<CustomerCanteenItem>()
                for (canteen in canteenList) {
                    itemList.add(
                        CustomerCanteenItem(
                            id = canteen.canteenId,
                            name = canteen.canteenName,
                            imageUrl = canteen.image
                        )
                    )
                }

                _uiState.value = CanteenUiState(canteens = itemList)
            } catch (e: Exception) {
                _uiState.value = CanteenUiState(
                    errorMessage = "Failed to load canteens."
                )
            }
        }
    }
}