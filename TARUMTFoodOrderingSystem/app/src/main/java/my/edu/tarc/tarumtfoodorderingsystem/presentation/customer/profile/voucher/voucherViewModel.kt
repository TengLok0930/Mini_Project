package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.profile.voucher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.local.UserPreferencesRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.voucher.Voucher
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.voucher.VoucherRepository

data class VoucherUiState(
    val vouchers: List<Voucher> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class VoucherViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val voucherRepository: VoucherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VoucherUiState())
    val uiState = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            try {
                val userId = userPreferencesRepository.userId.first() ?: 0

                if (userId <= 0) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Please log out and sign in again."
                        )
                    }
                    return@launch
                }

                val vouchers = voucherRepository
                    .getByOwner(userId)
                    .sortedByDescending { it.voucherId }

                _uiState.update {
                    it.copy(
                        vouchers = vouchers,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Unable to load your vouchers right now."
                    )
                }
            }
        }
    }
}