package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository

data class AdminCanteenItem(
    val id: Int,
    val name: String,
    val storeCount: Int,
    val imageUri: String? = null
)

data class AdminCanteenUiState(
    val canteens: List<AdminCanteenItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AdminCanteenViewModel(
    private val repository: CanteenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminCanteenUiState(isLoading = true)
    )
    val uiState = _uiState.asStateFlow()

    init {
        loadCanteens()
    }

    fun loadCanteens() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val items = repository.getAllWithStoreCount().map {
                    AdminCanteenItem(
                        id = it.canteenId,
                        name = it.canteenName,
                        storeCount = it.storeCount,
                        imageUri = it.image
                    )
                }

                _uiState.update {
                    it.copy(canteens = items, isLoading = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Unable to load canteens. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    fun onErrorShown() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}