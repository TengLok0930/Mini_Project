package my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.items.editItem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@Composable
fun WorkerItemEditRoute(
    viewModel: WorkerItemEditViewModel,
    onNavigateBack: () -> Unit,
    onSaveChanges: suspend (WorkerItemEditValues) -> Boolean,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    WorkerItemEditScreen(
        uiState = uiState,
        modifier = modifier,
        onAction = { action ->
            when (action) {
                WorkerItemEditAction.BackClicked -> onNavigateBack()

                WorkerItemEditAction.SaveChangesClicked -> {
                    val values = viewModel.validateForSave()
                    if (values != null) {
                        scope.launch {
                            if (onSaveChanges(values)) {
                                onNavigateBack()
                            } else {
                                viewModel.onSaveFailed()
                            }
                        }
                    }
                }

                else -> viewModel.onAction(action)
            }
        }
    )
}