package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepository

internal suspend fun loadStoreDisplayName(
    storeRepository: StoreRepository,
    canteenRepository: CanteenRepository,
    storeId: Int
): String = coroutineScope {
    val stores = async { storeRepository.getAll() }
    val canteens = async { canteenRepository.getAll() }
    val store = stores.await().firstOrNull { it.storeId == storeId }
        ?: return@coroutineScope ""
    val canteen = canteens.await()
        .firstOrNull { it.canteenId == store.canteenId }?.canteenName.orEmpty()
    "${store.storeName} · $canteen"
}