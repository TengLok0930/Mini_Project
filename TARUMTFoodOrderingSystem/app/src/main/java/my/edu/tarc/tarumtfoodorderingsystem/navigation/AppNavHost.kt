package my.edu.tarc.tarumtfoodorderingsystem.navigation

import android.content.pm.ApplicationInfo
import android.widget.Toast
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.io.IOException
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.SupabaseClient
import my.edu.tarc.tarumtfoodorderingsystem.data.local.UserPreferencesRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenImageStorageImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.customer.CustomerRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemImageStorage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemImageStorageImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.menu.MenuRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.menu.MenuRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.report.ReportRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreImageStorageImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.OrderRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.otpCode.OtpRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.worker.WorkerRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.adminPanel.AdminPanelRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.adminPanel.AdminPanelViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance.AdminCanteenRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance.AdminCanteenViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance.addCanteen.AdminAddCanteenRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance.addCanteen.AdminAddCanteenViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance.editCanteen.AdminEditCanteenRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance.editCanteen.AdminEditCanteenViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.menuMaintenance.AdminMenuAction
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.menuMaintenance.AdminMenuRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.menuMaintenance.AdminMenuViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.menuMaintenance.addMenuItem.AdminAddItemRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.menuMaintenance.addMenuItem.AdminAddItemViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.AdminReportRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.AdminReportViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.editReport.AdminEditReportRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.editReport.AdminEditReportViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.reportDetails.AdminReportDetailRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.reportDetails.AdminReportDetailViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.saveReport.AdminSaveReportRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.saveReport.AdminSaveReportViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.AdminStoreRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.AdminStoreViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.addStore.AdminAddStoreRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.addStore.AdminAddStoreViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.editStore.AdminEditStoreRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.editStore.AdminEditStoreViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.LoginRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.LoginViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.UserRole
import my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.emailLogin.EmailLoginRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.emailLogin.EmailLoginViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.otp.OTPLoginRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.otp.OTPLoginViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.register.RegisterRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.register.RegisterViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.canteen.CanteenRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.canteen.CanteenViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.cart.CartRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.cart.CartViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.menu.MenuRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.menu.MenuViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.orderItem.OrderItemRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.orderItem.OrderItemViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.payment.PaymentRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.payment.PaymentViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.payment.paymentSuccess.PaymentSuccessRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.payment.paymentSuccess.PaymentSuccessViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.store.StoreRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.store.StoreViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.info.InformationRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.info.InformationViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.OrdersRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.OrdersViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.purchaseHistory.PurchaseHistoryRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.purchaseHistory.PurchaseHistoryViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.profile.CustomerProfileRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.profile.CustomerProfileViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.profile.voucher.VoucherRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.profile.voucher.VoucherViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.completedOrders.WorkerCompletedOrderRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.completedOrders.WorkerCompletedOrderViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.items.WorkerItemRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.items.WorkerItemViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.items.editItem.WorkerItemEditRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.items.editItem.WorkerItemEditViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.orders.WorkerOrderRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.orders.WorkerOrderViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.orders.pendingOrders.WorkerPendingOrderAction
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.orders.pendingOrders.WorkerPendingOrderRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.orders.pendingOrders.WorkerPendingOrderViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.orders.pickupOrders.WorkerPickupOrderRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.orders.pickupOrders.WorkerPickupOrderViewModel
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.profile.WorkerProfileRoute
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.profile.WorkerProfileViewModel
import my.edu.tarc.tarumtfoodorderingsystem.ui.components.AppNoticeDialog

object AppRoutes {

    // Auth
    const val AUTH_GATE = "auth_gate"
    const val LOGIN = "login"
    const val EMAIL_LOGIN = "email_login"
    const val OTP_LOGIN = "otp_login"
    const val REGISTER = "register"

    // Customer
    const val CUSTOMER = "customer"
    const val CUSTOMER_INFORMATION = "customer_information"
    const val CUSTOMER_STORES = "customer_stores/{canteenId}"

    fun customerStores(canteenId: Int): String {
        return "customer_stores/$canteenId"
    }

    const val CUSTOMER_MENU = "customer_menu/{storeId}?storeName={storeName}&canteenName={canteenName}"

    fun customerMenu(
        storeId: Int,
        storeName: String,
        canteenName: String
    ): String {
        val encodedStoreName = android.net.Uri.encode(storeName)
        val encodedCanteenName = android.net.Uri.encode(canteenName)

        return "customer_menu/$storeId" +
                "?storeName=$encodedStoreName" +
                "&canteenName=$encodedCanteenName"
    }

    const val CUSTOMER_ORDER_ITEM =
        "customer_order_item/{itemId}"

    fun customerOrderItem(
        itemId: Int
    ): String {
        return "customer_order_item/$itemId"
    }

    const val CUSTOMER_CART =
        "customer_cart/{storeId}?storeName={storeName}&canteenName={canteenName}"

    fun customerCart(
        storeId: Int,
        storeName: String,
        canteenName: String
    ): String {
        val encodedStoreName = android.net.Uri.encode(storeName)
        val encodedCanteenName = android.net.Uri.encode(canteenName)

        return "customer_cart/$storeId" +
                "?storeName=$encodedStoreName" +
                "&canteenName=$encodedCanteenName"
    }

    const val CUSTOMER_PAYMENT = "customer_payment"
    const val CUSTOMER_PAYMENT_SUCCESS = "customer_payment_success/{orderId}"

    fun customerPaymentSuccess(orderId: Int): String {
        return "customer_payment_success/$orderId"
    }

    // Order side
    const val CUSTOMER_ORDERS = "customer_orders"
    const val CUSTOMER_PURCHASE_HISTORY = "customer_purchase_history"

    // Profile side
    const val CUSTOMER_PROFILE = "customer_profile"
    const val CUSTOMER_VOUCHERS = "customer_vouchers"

    // Worker
    const val WORKER = "worker"
    const val WORKER_ACTIVE_ORDERS = "worker_active_orders"
    const val WORKER_PICKUPS = "worker_pickups"

    // Completed Order side
    const val WORKER_COMPLETED_ORDERS = "worker_completed_orders"

    // Items side
    const val WORKER_ITEMS = "worker_items"
    const val WORKER_EDIT_ITEM = "worker_edit_item/{itemId}"

    fun workerEditItemRoute(itemId: Int): String {
        return "worker_edit_item/$itemId"
    }

    const val WORKER_PROFILE = "worker_profile"

    // Admin
    const val ADMIN = "admin"
    const val CANTEEN_MAINTENANCE = "canteen_maintenance"
    const val CREATE_CANTEEN = "create_canteen"
    const val EDIT_CANTEEN = "edit_canteen/{canteenId}"

    fun editCanteen(canteenId: Int): String {
        return "edit_canteen/$canteenId"
    }

    const val STORE_MAINTENANCE = "store_maintenance"
    const val CREATE_STORE = "create_store/{canteenId}"

    fun createStore(canteenId: Int): String {
        return "create_store/$canteenId"
    }

    const val EDIT_STORE = "edit_store/{storeId}"

    fun editStore(storeId: Int): String {
        return "edit_store/$storeId"
    }
    const val MENU_MAINTENANCE = "menu_maintenance"
    const val CREATE_MENU_ITEM = "create_menu_item/{storeId}"

    fun createMenuItem(storeId: Int): String {
        return "create_menu_item/$storeId"
    }

    // Sales Reporting Side
    const val SALES_REPORTING = "sales_reporting"

    const val ADMIN_REPORT_DETAILS = "admin_report_details/{reportId}"
    fun adminReportDetails(reportId: Int) = "admin_report_details/$reportId"

    const val ADMIN_SAVE_REPORT =
        "admin_save_report/{storeId}/{startDateMillis}/{endDateMillis}"

    fun adminSaveReport(
        storeId: Int,
        startDateMillis: Long,
        endDateMillis: Long
    ): String {
        return "admin_save_report/$storeId/$startDateMillis/$endDateMillis"
    }

    const val ADMIN_EDIT_REPORT = "admin_edit_report/{reportId}"
    fun adminEditReport(reportId: Int) = "admin_edit_report/$reportId"
}

// When implementing backend remember to delete authRepository, registrationService (they are placeholders for front end)

@Composable
fun AppNavHost(
    userPreferencesRepository: UserPreferencesRepository,
    isDarkTheme: Boolean,
    onDarkThemeChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
){
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // REPOSITORY (PUT BACKEND REPOSITORY HERE)
    val customerRepository = remember { CustomerRepositoryImpl(SupabaseClient.supabase) }
    val canteenRepository = remember { CanteenRepositoryImpl(SupabaseClient.supabase) }
    val canteenImageStorage = remember { CanteenImageStorageImpl(SupabaseClient.supabase) }
    val storeRepository = remember { StoreRepositoryImpl(SupabaseClient.supabase) }
    val storeImageStorage = remember { StoreImageStorageImpl(SupabaseClient.supabase) }
    val workerRepository = remember { WorkerRepositoryImpl(SupabaseClient.supabase) }
    val menuRepository = remember { MenuRepositoryImpl(SupabaseClient.supabase) }
    val itemRepository = remember { ItemRepositoryImpl(SupabaseClient.supabase) }
    val itemImageStorage = remember { ItemImageStorageImpl(SupabaseClient.supabase) }
    val reportRepository = remember { ReportRepositoryImpl(SupabaseClient.supabase) }
    val orderRepository = remember { OrderRepositoryImpl(SupabaseClient.supabase) }
    val otpCodeRepository = remember { OtpRepositoryImpl(SupabaseClient.supabase) }

    // FACTORIES (private vals)
    val workerPendingOrderFactory = remember {
        viewModelFactory {
            initializer {
                WorkerPendingOrderViewModel(
                    userPreferencesRepository = userPreferencesRepository,
                    storeRepository = storeRepository,
                    canteenRepository = canteenRepository,
                    orderRepository = orderRepository
                )
            }
        }
    }

    // Navigation helpers
    fun navigateAfterLogin(role: UserRole, userId: Int? = null) {
        scope.launch {
            try {
                userPreferencesRepository.saveLogin(role.name, userId)
            } catch (exception: IOException) {
                Toast.makeText(
                    context,
                    "Signed in, but your login could not be remembered.",
                    Toast.LENGTH_LONG
                ).show()
            }

            val destination = when (role) {
                UserRole.CUSTOMER -> AppRoutes.CUSTOMER
                UserRole.WORKER -> AppRoutes.WORKER
                UserRole.ADMIN -> AppRoutes.ADMIN
            }

            navController.navigate(destination) {
                popUpTo(AppRoutes.LOGIN) {
                    inclusive = true
                }

                launchSingleTop = true
            }
        }
    }

    fun navigateToCustomerOrders() {
        navController.navigate(AppRoutes.CUSTOMER_ORDERS) {
            popUpTo(AppRoutes.CUSTOMER) {
                inclusive = false
            }

            launchSingleTop = true
        }
    }

    fun navigateToCustomerProfile() {
        navController.navigate(AppRoutes.CUSTOMER_PROFILE) {
            popUpTo(AppRoutes.CUSTOMER) {
                inclusive = false
            }

            launchSingleTop = true
        }
    }

    fun navigateToInformation() {
        navController.navigate(
            AppRoutes.CUSTOMER_INFORMATION
        ) {
            launchSingleTop = true
        }
    }

    fun navigateToWorkerDestination(
        route: String
    ) {
        if (route == AppRoutes.WORKER) {
            navController.popBackStack(
                route = AppRoutes.WORKER,
                inclusive = false
            )
        } else {
            navController.navigate(route) {
                popUpTo(AppRoutes.WORKER) {
                    inclusive = false
                }

                launchSingleTop = true
            }
        }
    }

    fun navigateToWorkerProfile() {
        navController.navigate(AppRoutes.WORKER_PROFILE) {
            launchSingleTop = true
        }
    }

    fun logoutUser() {
        scope.launch {
            try {
                userPreferencesRepository.clearLogin()

                navController.navigate(AppRoutes.LOGIN) {
                    popUpTo(navController.graph.id) {
                        inclusive = true
                    }

                    launchSingleTop = true
                }
            } catch (exception: IOException) {
                Toast.makeText(
                    context,
                    "Unable to clear your saved login. Please try again.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppRoutes.AUTH_GATE,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        enterTransition = {
            fadeIn(
                animationSpec = tween(280)
            ) + slideInHorizontally(
                initialOffsetX = { width -> width / 12 },
                animationSpec = tween(280)
            )
        },
        exitTransition = {
            fadeOut(
                animationSpec = tween(220)
            ) + slideOutHorizontally(
                targetOffsetX = { width -> width / 12 },
                animationSpec = tween(280)
            )
        },
        popEnterTransition = {
            fadeIn(
                animationSpec = tween(280)
            ) + slideInHorizontally(
                initialOffsetX = { width -> -width / 12 },
                animationSpec = tween(280)
            )
        },
        popExitTransition = {
            fadeOut(
                animationSpec = tween(220)
            ) + slideOutHorizontally(
                targetOffsetX = { width -> width / 12 },
                animationSpec = tween(280)
            )
        }
    ) {
        composable(
            route = AppRoutes.AUTH_GATE,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None }
        ) {
            LaunchedEffect(userPreferencesRepository) {
                val role = userPreferencesRepository.userRole.first()

                val destination = when (role) {
                    "CUSTOMER" -> AppRoutes.CUSTOMER
                    "WORKER" -> AppRoutes.WORKER
                    "ADMIN" -> AppRoutes.ADMIN
                    else -> AppRoutes.LOGIN
                }

                navController.navigate(destination) {
                    popUpTo(AppRoutes.AUTH_GATE) {
                        inclusive = true
                    }

                    launchSingleTop = true
                }
            }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        /////////////////////////////////////////////////////////
        //////////////////// AUTH SCREENS ///////////////////////
        /////////////////////////////////////////////////////////
        composable(
            route = AppRoutes.LOGIN,
            exitTransition = {
                if (targetState.destination.route == AppRoutes.EMAIL_LOGIN) {
                    ExitTransition.None
                } else {
                    null
                }
            },
            popEnterTransition = {
                if (initialState.destination.route == AppRoutes.EMAIL_LOGIN) {
                    EnterTransition.None
                } else {
                    null
                }
            }
        ) {
            val loginViewModel: LoginViewModel = viewModel {
                LoginViewModel(
                    customerRepositoryImpl = customerRepository,
                    workerRepositoryImpl = workerRepository
                )
            }

            LoginRoute(
                viewModel = loginViewModel,
                isDarkTheme = isDarkTheme,
                onDarkThemeChanged = onDarkThemeChanged,
                onNavigateToOTPLogin = {
                    navController.navigate(AppRoutes.EMAIL_LOGIN) {
                        launchSingleTop = true
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(AppRoutes.REGISTER) {
                        launchSingleTop = true
                    }
                },
                onLoginSuccess = { role ->
                    navigateAfterLogin(role, loginViewModel.uiState.value.loggedInUserId)
                }
            )
        }

        composable(
            route = AppRoutes.EMAIL_LOGIN,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            val emailLoginViewModel: EmailLoginViewModel = viewModel {
                EmailLoginViewModel(
                    otpRepositoryImpl = otpCodeRepository
                )
            }

            EmailLoginRoute(
                viewModel = emailLoginViewModel,
                isDarkTheme = isDarkTheme,
                onDarkThemeChanged = onDarkThemeChanged,
                onBackToPasswordLogin = {
                    navController.popBackStack()
                },
                onContinueToOTP = { email ->
                    // Temporarily hand the validated email to the OTP destination. (Need change later on backend)
                    navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.set("otp_email", email)

                    navController.navigate(AppRoutes.OTP_LOGIN) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(AppRoutes.OTP_LOGIN) { backStackEntry ->
            val context = LocalContext.current

            val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

            val email = remember(backStackEntry) {
                navController.previousBackStackEntry
                    ?.savedStateHandle
                    ?.get<String>("otp_email")
                    .orEmpty()
            }

            if (email.isBlank()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNoticeDialog(
                        title = "Email missing",
                        message = "Please return and enter your registered " +
                                "email before requesting a verification code.",
                        confirmText = "Back to email",
                        onClose = {
                            navController.popBackStack()
                        }
                    )
                }
            } else {
                val otpViewModel: OTPLoginViewModel = viewModel {
                    OTPLoginViewModel(
                        email = email,
                        customerRepositoryImpl = customerRepository,
                        otpRepositoryImpl = otpCodeRepository
                    )
                }

                OTPLoginRoute(
                    viewModel = otpViewModel,

                    onNavigateBack = {
                        navController.popBackStack()
                    },

                    onChangeEmail = {
                        navController.popBackStack()
                    },

                    onVerificationSuccess = {
                        val role = if (
                            email.trim().equals(
                                other = "worker@tarc.edu.my",
                                ignoreCase = true
                            )
                        ) {
                            UserRole.WORKER
                        } else {
                            UserRole.CUSTOMER
                        }

                        navigateAfterLogin(role)
                    }
                )
            }
        }

        composable(AppRoutes.REGISTER) {
            val registerViewModel: RegisterViewModel = viewModel {
                RegisterViewModel(
                    customerRepositoryImpl = customerRepository,
                    otpRepositoryImpl = otpCodeRepository
                )
            }

            RegisterRoute(
                viewModel = registerViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onRegistrationSuccess = {
                    navController.popBackStack(
                        route = AppRoutes.LOGIN,
                        inclusive = false
                    )
                }
            )
        }

        /////////////////////////////////////////////////////////
        ////////////////// CUSTOMER SCREEN //////////////////////
        /////////////////////////////////////////////////////////

        composable(AppRoutes.CUSTOMER) {
            val canteenViewModel: CanteenViewModel = viewModel(
                factory = viewModelFactory{
                    initializer { CanteenViewModel(canteenRepository) }
                }
            )

            CanteenRoute(
                viewModel = canteenViewModel,
                onNavigateToStores = { canteenId ->
                    navController.navigate(AppRoutes.customerStores(canteenId)) {
                        launchSingleTop = true
                    }
                },
                onNavigateToOrders = {
                    navigateToCustomerOrders()
                },
                onNavigateToProfile = {
                    navigateToCustomerProfile()
                },
                onNavigateToInformation = {
                    navigateToInformation()
                }
            )
        }

        // Home side
        composable(
            route = AppRoutes.CUSTOMER_STORES,
            arguments = listOf(
                navArgument("canteenId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val context = LocalContext.current

            val canteenId = requireNotNull(
                backStackEntry.arguments
            ).getInt("canteenId")

            val storeViewModel: StoreViewModel = viewModel {
                StoreViewModel(
                    canteenId = canteenId,
                    canteenRepository = canteenRepository,
                    storeRepository = storeRepository
                )
            }

            StoreRoute(
                viewModel = storeViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToMenu = { storeId ->
                    val state = storeViewModel.uiState.value

                    val selectedStore = state.availableStores.firstOrNull {
                        it.id == storeId
                    }

                    val selectedCanteen = state.canteen

                    if (selectedStore != null && selectedCanteen != null) {
                        navController.navigate(
                            AppRoutes.customerMenu(
                                storeId = selectedStore.id,
                                storeName = selectedStore.name,
                                canteenName = selectedCanteen.name
                            )
                        ) {
                            launchSingleTop = true
                        }
                    } else {
                        Toast.makeText(
                            context,
                            "This store is unavailable. Please select another store.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onNavigateToOrders = {
                    navigateToCustomerOrders()
                },
                onNavigateToHome = {
                    navController.popBackStack(
                        route = AppRoutes.CUSTOMER,
                        inclusive = false
                    )
                },
                onNavigateToProfile = {
                    navigateToCustomerProfile()
                },
                onNavigateToInformation = {
                    navigateToInformation()
                }
            )
        }

        composable(
            route = AppRoutes.CUSTOMER_MENU,
            arguments = listOf(
                navArgument("storeId") {
                    type = NavType.IntType
                },
                navArgument("storeName") {
                    type = NavType.StringType
                    defaultValue = "Store"
                },
                navArgument("canteenName") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val arguments = requireNotNull(
                backStackEntry.arguments
            )

            val storeId = arguments.getInt("storeId")

            val storeName = arguments.getString("storeName")
                ?: "Store"

            val canteenName = arguments.getString("canteenName")
                .orEmpty()

            val menuViewModel: MenuViewModel = viewModel {
                MenuViewModel(
                    storeId = storeId,
                    storeName = storeName,
                    canteenName = canteenName
                )
            }

            MenuRoute(
                viewModel = menuViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToCart = {
                    val state = menuViewModel.uiState.value

                    navController.navigate(
                        AppRoutes.customerCart(
                            storeId = state.storeId,
                            storeName = state.storeName,
                            canteenName = state.canteenName
                        )
                    ) {
                        launchSingleTop = true
                    }
                },
                onNavigateToItemDetails = { itemId ->
                    navController.navigate(
                        AppRoutes.customerOrderItem(
                            itemId = itemId
                        )
                    ) {
                        launchSingleTop = true
                    }
                },
                onNavigateToInformation = {
                    navigateToInformation()
                }
            )
        }

        composable(
            route = AppRoutes.CUSTOMER_ORDER_ITEM,
            arguments = listOf(
                navArgument("itemId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val itemId = requireNotNull(
                backStackEntry.arguments
            ).getInt("itemId")

            val menuEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.CUSTOMER_MENU
                )
            }

            val menuViewModel = customerMenuViewModel(
                menuEntry = menuEntry
            )

            val cartViewModel = customerCartViewModel(
                menuEntry = menuEntry
            )

            val cartState by cartViewModel.uiState.collectAsStateWithLifecycle()

            val menuState by menuViewModel.uiState.collectAsStateWithLifecycle()

            val item = menuState.storeItems.firstOrNull {
                it.id == itemId
            }

            if (item == null) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNoticeDialog(
                        title = "Item unavailable",
                        message = "This item is no longer available. " +
                                "Please return to the menu and select another item.",
                        confirmText = "Back to menu",
                        onClose = {
                            navController.popBackStack()
                        }
                    )
                }
            } else {
                val quantityAlreadyInCart = cartState.items
                    .filter {
                        it.menuItemId == item.id
                    }
                    .sumOf {
                        it.quantity
                    }

                val availableQuantity = (
                        item.quantityRemaining - quantityAlreadyInCart
                        ).coerceAtLeast(0)

                val orderItemViewModel: OrderItemViewModel = viewModel {
                    OrderItemViewModel(
                        item = item
                    )
                }

                OrderItemRoute(
                    viewModel = orderItemViewModel,
                    availableQuantity = availableQuantity,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onAddToCart = { draft ->
                        val added = cartViewModel.addItem(
                            draft = draft
                        )

                        if (added) {
                            Toast.makeText(
                                context,
                                "Added to cart",
                                Toast.LENGTH_SHORT
                            ).show()

                            navController.popBackStack()
                        } else {
                            Toast.makeText(
                                context,
                                "Unable to add this quantity. Please check availability.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )
            }
        }

        // Cart side (From menu)
        composable(
            route = AppRoutes.CUSTOMER_CART,
            arguments = listOf(
                navArgument("storeId") {
                    type = NavType.IntType
                },
                navArgument("storeName") {
                    type = NavType.StringType
                    defaultValue = "Store"
                },
                navArgument("canteenName") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val menuEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.CUSTOMER_MENU
                )
            }

            val cartViewModel = customerCartViewModel(
                menuEntry = menuEntry
            )

            CartRoute(
                viewModel = cartViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToPayment = {
                    navController.navigate(
                        AppRoutes.CUSTOMER_PAYMENT
                    ) {
                        launchSingleTop = true
                    }
                }
            )
        }

        // Payment
        composable(
            route = AppRoutes.CUSTOMER_PAYMENT
        ) { backStackEntry ->
            val menuEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.CUSTOMER_MENU
                )
            }

            val customerEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.CUSTOMER
                )
            }

            val cartViewModel = customerCartViewModel(
                menuEntry = menuEntry
            )

            val ordersViewModel: OrdersViewModel = viewModel(
                viewModelStoreOwner = customerEntry
            )

            val paymentViewModel: PaymentViewModel = viewModel {
                PaymentViewModel(
                    cartState = cartViewModel.uiState
                )
            }

            PaymentRoute(
                viewModel = paymentViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onRequestPayment = { request ->
                    val cartState = cartViewModel.uiState.value

                    val order = ordersViewModel.completeDemoPayment(
                        request = request,
                        storeName = cartState.storeName,
                        canteenName = cartState.canteenName
                    )

                    if (order == null) {
                        paymentViewModel.allowPaymentRetry()

                        Toast.makeText(
                            context,
                            "All pickup numbers are currently in use. Please try again later.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        navController.navigate(
                            AppRoutes.customerPaymentSuccess(
                                orderId = order.id
                            )
                        ) {
                            popUpTo(AppRoutes.CUSTOMER) {
                                inclusive = false
                            }

                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(
            route = AppRoutes.CUSTOMER_PAYMENT_SUCCESS,
            arguments = listOf(
                navArgument("orderId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val orderId = requireNotNull(
                backStackEntry.arguments
            ).getInt("orderId")

            val customerEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.CUSTOMER
                )
            }

            val ordersViewModel: OrdersViewModel = viewModel(
                viewModelStoreOwner = customerEntry
            )

            val ordersState by ordersViewModel.uiState.collectAsStateWithLifecycle()

            val order = ordersState.orders.firstOrNull {
                it.id == orderId
            }

            if (order == null) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNoticeDialog(
                        title = "Receipt unavailable",
                        message = "This receipt could not be found. " +
                                "Demo orders are stored in memory only and " +
                                "may no longer be available after the app restarts. " +
                                "You can return to Orders to check the current list.",
                        confirmText = "View orders",
                        onClose = {
                            navigateToCustomerOrders()
                        }
                    )
                }
            } else {
                val paymentSuccessViewModel: PaymentSuccessViewModel = viewModel {
                    PaymentSuccessViewModel(
                        order = order
                    )
                }

                PaymentSuccessRoute(
                    viewModel = paymentSuccessViewModel,
                    onNavigateToOrders = {
                        navigateToCustomerOrders()
                    }
                )
            }
        }

        // Order side
        composable(
            route = AppRoutes.CUSTOMER_ORDERS,
            exitTransition = {
                if (targetState.destination.route == AppRoutes.CUSTOMER_PURCHASE_HISTORY) {
                    ExitTransition.None
                } else {
                    null
                }
            },
            popEnterTransition = {
                if (initialState.destination.route == AppRoutes.CUSTOMER_PURCHASE_HISTORY) {
                    EnterTransition.None
                } else {
                    null
                }
            }
        ) { backStackEntry ->
            val customerEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.CUSTOMER
                )
            }

            val ordersViewModel: OrdersViewModel = viewModel(
                viewModelStoreOwner = customerEntry
            )

            OrdersRoute(
                viewModel = ordersViewModel,
                isDarkTheme = isDarkTheme,
                onNavigateToPurchaseHistory = {
                    navController.navigate(
                        AppRoutes.CUSTOMER_PURCHASE_HISTORY
                    ) {
                        launchSingleTop = true
                    }
                },
                onNavigateToHome = {
                    navController.popBackStack(
                        route = AppRoutes.CUSTOMER,
                        inclusive = false
                    )
                },
                onNavigateToProfile = {
                    navigateToCustomerProfile()
                }
            )
        }

        composable(
            route = AppRoutes.CUSTOMER_PURCHASE_HISTORY,
            exitTransition = {
                if (targetState.destination.route == AppRoutes.CUSTOMER_ORDERS) {
                    ExitTransition.None
                } else {
                    null
                }
            },
            popEnterTransition = {
                if (initialState.destination.route == AppRoutes.CUSTOMER_ORDERS) {
                    EnterTransition.None
                } else {
                    null
                }
            }
        ) {
            val purchaseHistoryViewModel: PurchaseHistoryViewModel = viewModel()

            PurchaseHistoryRoute(
                viewModel = purchaseHistoryViewModel,
                isDarkTheme = isDarkTheme,
                onNavigateToOrders = {
                    val returnedToOrders = navController.popBackStack(
                        route = AppRoutes.CUSTOMER_ORDERS,
                        inclusive = false
                    )

                    if (!returnedToOrders) {
                        navigateToCustomerOrders()
                    }
                },
                onNavigateToHome = {
                    navController.popBackStack(
                        route = AppRoutes.CUSTOMER,
                        inclusive = false
                    )
                },
                onNavigateToProfile = {
                    navigateToCustomerProfile()
                }
            )
        }

        // Profile side
        composable(
            route = AppRoutes.CUSTOMER_PROFILE
        ) {
            val customerProfileViewModel: CustomerProfileViewModel = viewModel()

            CustomerProfileRoute(
                viewModel = customerProfileViewModel,
                isDarkTheme = isDarkTheme,
                onDarkThemeChanged = onDarkThemeChanged,
                onNavigateToOrders = {
                    navigateToCustomerOrders()
                },
                onNavigateToHome = {
                    navController.popBackStack(
                        route = AppRoutes.CUSTOMER,
                        inclusive = false
                    )
                },
                onNavigateToVouchers = {
                    navController.navigate(
                        AppRoutes.CUSTOMER_VOUCHERS
                    ) {
                        launchSingleTop = true
                    }
                },
                onLogoutRequested = {
                    logoutUser()
                },
                onDeleteAccountRequested =  {
                    // TODO: Once backend exists, delete account first then logout
                    logoutUser()
                }
            )
        }

        composable(
            route = AppRoutes.CUSTOMER_VOUCHERS
        ) {
            val voucherViewModel: VoucherViewModel = viewModel()

            VoucherRoute(
                viewModel = voucherViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToOrders = {
                    navigateToCustomerOrders()
                },
                onNavigateToHome = {
                    navController.popBackStack(
                        route = AppRoutes.CUSTOMER,
                        inclusive = false
                    )
                },
                onNavigateToProfile = {
                    val returnedToProfile = navController.popBackStack(
                        route = AppRoutes.CUSTOMER_PROFILE,
                        inclusive = false
                    )

                    if (!returnedToProfile) {
                        navigateToCustomerProfile()
                    }
                }
            )
        }

        // Information
        composable(
            route = AppRoutes.CUSTOMER_INFORMATION
        ) {
            val informationViewModel: InformationViewModel = viewModel()

            InformationRoute(
                viewModel = informationViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        /////////////////////////////////////////////////////////
        /////////////////// WORKER SCREEN ///////////////////////
        /////////////////////////////////////////////////////////

        // Order side
        composable(
            route = AppRoutes.WORKER,
            enterTransition = {
                EnterTransition.None
            },
            exitTransition = {
                ExitTransition.None
            },
            popEnterTransition = {
                EnterTransition.None
            },
            popExitTransition = {
                ExitTransition.None
            }
        ) {
            val workerPendingOrderViewModel: WorkerPendingOrderViewModel = viewModel(
                factory = workerPendingOrderFactory
            )

            WorkerPendingOrderRoute(
                viewModel = workerPendingOrderViewModel,
                onNavigateToCompletedOrders = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_COMPLETED_ORDERS
                    )
                },
                onNavigateToItems = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_ITEMS
                    )
                },
                onNavigateToActiveOrders = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_ACTIVE_ORDERS
                    )
                },
                onNavigateToPickups = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_PICKUPS
                    )
                },
                onNavigateToWorkerProfile = {
                    navigateToWorkerProfile()
                }
            )
        }

        composable(
            route = AppRoutes.WORKER_ACTIVE_ORDERS,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) { backStackEntry ->
            val workerEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.WORKER
                )
            }

            val workerPendingOrderViewModel: WorkerPendingOrderViewModel = viewModel(
                viewModelStoreOwner = workerEntry,
                factory = workerPendingOrderFactory
            )

            val workerOrderViewModel: WorkerOrderViewModel = viewModel {
                WorkerOrderViewModel(
                    sharedState = workerPendingOrderViewModel.uiState
                )
            }

            WorkerOrderRoute(
                viewModel = workerOrderViewModel,
                onNavigateToPendingOrders = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER
                    )
                },
                onNavigateToPickups = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_PICKUPS
                    )
                },
                onNavigateToCompletedOrders = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_COMPLETED_ORDERS
                    )
                },
                onNavigateToItems = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_ITEMS
                    )
                },
                onAcceptingOrdersChanged = { accepting ->
                    workerPendingOrderViewModel.onAction(
                        WorkerPendingOrderAction.AcceptingOrdersChanged(
                            accepting = accepting
                        )
                    )
                },
                onMarkReadyForPickup = { orderId ->
                    workerPendingOrderViewModel.markOrderReady(
                        orderId = orderId
                    )
                },
                onNavigateToWorkerProfile = {
                    navigateToWorkerProfile()
                }
            )
        }

        composable(
            route = AppRoutes.WORKER_PICKUPS,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) { backStackEntry ->
            val workerEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.WORKER
                )
            }

            val workerPendingOrderViewModel: WorkerPendingOrderViewModel = viewModel(
                viewModelStoreOwner = workerEntry,
                factory = workerPendingOrderFactory
            )

            val workerPickupOrderViewModel:
                    WorkerPickupOrderViewModel = viewModel {
                WorkerPickupOrderViewModel(
                    sharedState = workerPendingOrderViewModel.uiState
                )
            }

            WorkerPickupOrderRoute(
                viewModel = workerPickupOrderViewModel,
                onNavigateToPendingOrders = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER
                    )
                },
                onNavigateToActiveOrders = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_ACTIVE_ORDERS
                    )
                },
                onNavigateToCompletedOrders = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_COMPLETED_ORDERS
                    )
                },
                onNavigateToItems = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_ITEMS
                    )
                },
                onAcceptingOrdersChanged = { accepting ->
                    workerPendingOrderViewModel.onAction(
                        WorkerPendingOrderAction.AcceptingOrdersChanged(
                            accepting = accepting
                        )
                    )
                },
                onConfirmCollection = { orderId ->
                    workerPendingOrderViewModel.confirmOrderCollection(
                        orderId = orderId
                    )
                },
                onNavigateToWorkerProfile = {
                    navigateToWorkerProfile()
                }
            )
        }

        // Completed order side
        composable(
            route = AppRoutes.WORKER_COMPLETED_ORDERS
        ) { backStackEntry ->
            val workerEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.WORKER
                )
            }

            val workerPendingOrderViewModel: WorkerPendingOrderViewModel = viewModel(
                viewModelStoreOwner = workerEntry,
                factory = workerPendingOrderFactory
            )

            val workerCompletedOrderViewModel:
                    WorkerCompletedOrderViewModel = viewModel {
                WorkerCompletedOrderViewModel(
                    sharedState = workerPendingOrderViewModel.uiState
                )
            }

            WorkerCompletedOrderRoute(
                viewModel = workerCompletedOrderViewModel,
                onNavigateToOrders = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER
                    )
                },
                onNavigateToItems = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_ITEMS
                    )
                },
                onNavigateToWorkerProfile = {
                    navigateToWorkerProfile()
                }
            )
        }

        // Items side
        composable(
            route = AppRoutes.WORKER_ITEMS
        ) { backStackEntry ->
            val workerEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.WORKER
                )
            }

            val workerPendingOrderViewModel: WorkerPendingOrderViewModel = viewModel(
                viewModelStoreOwner = workerEntry,
                factory = workerPendingOrderFactory
            )

            val workerItemViewModel: WorkerItemViewModel = viewModel(
                viewModelStoreOwner = workerEntry
            ) {
                WorkerItemViewModel(
                    userPreferencesRepository = userPreferencesRepository,
                    storeRepository = storeRepository,
                    canteenRepository = canteenRepository,
                    itemRepository = itemRepository
                )
            }

            WorkerItemRoute(
                viewModel = workerItemViewModel,
                onNavigateToOrders = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER
                    )
                },
                onNavigateToCompletedOrders = {
                    navigateToWorkerDestination(
                        AppRoutes.WORKER_COMPLETED_ORDERS
                    )
                },
                onNavigateToEditItem = { itemId ->
                    navController.navigate(
                        AppRoutes.workerEditItemRoute(
                            itemId = itemId
                        )
                    ) {
                        launchSingleTop = true
                    }
                },
                onNavigateToWorkerProfile = {
                    navigateToWorkerProfile()
                }
            )
        }

        composable(
            route = AppRoutes.WORKER_EDIT_ITEM,
            arguments = listOf(
                navArgument("itemId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val itemId = requireNotNull(
                backStackEntry.arguments
            ).getInt("itemId")

            val workerEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.WORKER
                )
            }

            val workerItemViewModel: WorkerItemViewModel = viewModel(
                viewModelStoreOwner = workerEntry
            ) {
                WorkerItemViewModel(
                    userPreferencesRepository = userPreferencesRepository,
                    storeRepository = storeRepository,
                    canteenRepository = canteenRepository,
                    itemRepository = itemRepository
                )
            }

            val workerItemEditViewModel: WorkerItemEditViewModel = viewModel {
                val itemState = workerItemViewModel.uiState.value

                WorkerItemEditViewModel(
                    itemId = itemId,
                    initialItem = workerItemViewModel.findItem(itemId),
                    storeName = itemState.storeName,
                    canteenName = itemState.canteenName
                )
            }

            WorkerItemEditRoute(
                viewModel = workerItemEditViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSaveChanges = { values ->
                    workerItemViewModel.updateItem(
                        itemId = values.itemId,
                        priceInSen = values.priceInSen,
                        availableQuantity = values.availableQuantity
                    )
                }
            )
        }

        composable(route = AppRoutes.WORKER_PROFILE) {
            val workerId by produceState<Int?>(initialValue = null) {
                value = userPreferencesRepository.userId.first() ?: 0
            }

            val id = workerId
            if (id == null) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                val workerProfileViewModel: WorkerProfileViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            WorkerProfileViewModel(
                                userPreferencesRepository = userPreferencesRepository,
                                workerRepository = workerRepository
                            )
                        }
                    }
                )

                WorkerProfileRoute(
                    viewModel = workerProfileViewModel,
                    isDarkTheme = isDarkTheme,
                    onDarkThemeChanged = onDarkThemeChanged,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onLogoutRequested = {
                        logoutUser()
                    }
                )
            }
        }

        /////////////////////////////////////////////////////////
        //////////////////// ADMIN SCREEN ///////////////////////
        /////////////////////////////////////////////////////////

        composable(AppRoutes.ADMIN) {
            val adminPanelViewModel: AdminPanelViewModel = viewModel()

            AdminPanelRoute(
                viewModel = adminPanelViewModel,

                onNavigateToCanteenMaintenance = {
                    navController.navigate(AppRoutes.CANTEEN_MAINTENANCE) {
                        launchSingleTop = true
                    }
                },

                onNavigateToStoreMaintenance = {
                    navController.navigate(AppRoutes.STORE_MAINTENANCE) {
                        launchSingleTop = true
                    }
                },

                onNavigateToMenuMaintenance = {
                    navController.navigate(AppRoutes.MENU_MAINTENANCE) {
                        launchSingleTop = true
                    }
                },

                onNavigateToSalesReporting = {
                    navController.navigate(AppRoutes.SALES_REPORTING) {
                        launchSingleTop = true
                    }
                },

                onLogout = {
                    logoutUser()
                }
            )
        }

        // Canteen Maintenance side
        composable(AppRoutes.CANTEEN_MAINTENANCE) {
            val adminCanteenViewModel: AdminCanteenViewModel = viewModel( factory = adminCanteenViewModelFactory(canteenRepository) )

            AdminCanteenRoute(
                viewModel = adminCanteenViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToCreateCanteen = {
                    navController.navigate(AppRoutes.CREATE_CANTEEN) {
                        launchSingleTop = true
                    }
                },
                onNavigateToEditCanteen = { canteenId ->
                    navController.navigate(
                        AppRoutes.editCanteen(canteenId)
                    ) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(AppRoutes.CREATE_CANTEEN) { backStackEntry ->
            val context = LocalContext.current

            val adminAddCanteenViewModel: AdminAddCanteenViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        AdminAddCanteenViewModel(
                            repository = canteenRepository,
                            imageStorage = canteenImageStorage
                        )
                    }
                }
            )

            val maintenanceEntry = remember(backStackEntry) {
                navController.getBackStackEntry(AppRoutes.CANTEEN_MAINTENANCE)
            }
            val maintenanceViewModel: AdminCanteenViewModel = viewModel(
                viewModelStoreOwner = maintenanceEntry,
                factory = adminCanteenViewModelFactory(canteenRepository)
            )

            AdminAddCanteenRoute(
                viewModel = adminAddCanteenViewModel,
                onNavigateBack = { navController.popBackStack() },
                onCanteenCreated = {
                    maintenanceViewModel.loadCanteens()

                    Toast.makeText(
                        context,
                        "Canteen created.",
                        Toast.LENGTH_SHORT
                    ).show()

                    navController.popBackStack()
                }
            )
        }

        composable(
            route = AppRoutes.EDIT_CANTEEN,
            arguments = listOf(
                navArgument("canteenId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val context = LocalContext.current

            val canteenId = requireNotNull(
                backStackEntry.arguments
            ).getInt("canteenId")

            // Reuse the ViewModel belonging to the maintenance destination.
            val maintenanceEntry = remember(backStackEntry) {
                navController.getBackStackEntry(
                    AppRoutes.CANTEEN_MAINTENANCE
                )
            }

            val maintenanceViewModel: AdminCanteenViewModel = viewModel(
                viewModelStoreOwner = maintenanceEntry,
                factory = adminCanteenViewModelFactory(canteenRepository)
            )

            val editViewModel: AdminEditCanteenViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        AdminEditCanteenViewModel(
                            canteen = maintenanceViewModel.uiState.value
                                .canteens
                                .firstOrNull { it.id == canteenId },
                            repository = canteenRepository,
                            imageStorage = canteenImageStorage
                        )
                    }
                }
            )

            AdminEditCanteenRoute(
                viewModel = editViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onCanteenUpdated = {
                    maintenanceViewModel.loadCanteens()

                    Toast.makeText(
                        context,
                        "Canteen updated.",
                        Toast.LENGTH_SHORT
                    ).show()

                    navController.popBackStack()
                },
                onCanteenDeleted = {
                    maintenanceViewModel.loadCanteens()

                    Toast.makeText(
                        context,
                        "Canteen deleted.",
                        Toast.LENGTH_SHORT
                    ).show()

                    navController.popBackStack()
                }
            )
        }

        // Store Maintenance side
        composable(AppRoutes.STORE_MAINTENANCE) {
            val adminStoreViewModel: AdminStoreViewModel = viewModel(factory = adminStoreViewModelFactory(canteenRepository, storeRepository, menuRepository, itemRepository) )

            AdminStoreRoute(
                viewModel = adminStoreViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToCreateStore = { canteenId ->
                    navController.navigate(
                        AppRoutes.createStore(canteenId)
                    ) {
                        launchSingleTop = true
                    }
                },
                onNavigateToEditStore = { storeId ->
                    navController.navigate(
                        AppRoutes.editStore(storeId)
                    ) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = AppRoutes.CREATE_STORE,
            arguments = listOf(
                navArgument("canteenId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val context = LocalContext.current

            val canteenId = requireNotNull(
                backStackEntry.arguments
            ).getInt("canteenId")

            val adminAddStoreViewModel: AdminAddStoreViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        AdminAddStoreViewModel(
                            initialCanteenId = canteenId,
                            canteenRepository = canteenRepository,
                            workerRepository = workerRepository,
                            imageStorage = storeImageStorage
                        )
                    }
                }
            )

            val maintenanceEntry = remember(backStackEntry) {
                navController.getBackStackEntry(AppRoutes.STORE_MAINTENANCE)
            }
            val maintenanceViewModel: AdminStoreViewModel = viewModel(
                viewModelStoreOwner = maintenanceEntry,
                factory = adminStoreViewModelFactory(canteenRepository, storeRepository, menuRepository, itemRepository)
            )

            AdminAddStoreRoute(
                viewModel = adminAddStoreViewModel,
                onNavigateBack = { navController.popBackStack() },
                onStoreCreated = { workerId, workerEmail ->
                    maintenanceViewModel.loadAll()
                    Toast.makeText(
                        context,
                        "Store created. ID: $workerId, e-mail: $workerEmail",
                        Toast.LENGTH_LONG
                    ).show()
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = AppRoutes.EDIT_STORE,
            arguments = listOf(
                navArgument("storeId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val context = LocalContext.current

            val storeId = requireNotNull(backStackEntry.arguments).getInt("storeId")

            val maintenanceEntry = remember(backStackEntry) {
                navController.getBackStackEntry(AppRoutes.STORE_MAINTENANCE)
            }
            val maintenanceViewModel: AdminStoreViewModel = viewModel(
                viewModelStoreOwner = maintenanceEntry,
                factory = adminStoreViewModelFactory(canteenRepository, storeRepository, menuRepository, itemRepository)
            )

            val editViewModel: AdminEditStoreViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val state = maintenanceViewModel.uiState.value
                        val store = state.stores.firstOrNull { it.id == storeId }
                        val canteen = state.canteens.firstOrNull { it.id == store?.canteenId }

                        AdminEditStoreViewModel(
                            store = store,
                            canteen = canteen,
                            workerRepository = workerRepository,
                            imageStorage = storeImageStorage
                        )
                    }
                }
            )

            AdminEditStoreRoute(
                viewModel = editViewModel,
                onNavigateBack = { navController.popBackStack() },
                onStoreUpdated = {
                    maintenanceViewModel.loadAll()
                    Toast.makeText(context, "Store updated.", Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                },
                onStoreDeleted = {
                    maintenanceViewModel.loadAll()
                    Toast.makeText(context, "Store deleted.", Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                }
            )
        }

        // Menu Maintenance side
        composable(AppRoutes.MENU_MAINTENANCE) {
            val adminMenuViewModel: AdminMenuViewModel = viewModel(
                factory = adminMenuViewModelFactory(
                    canteenRepository = canteenRepository,
                    storeRepository = storeRepository,
                    menuRepository = menuRepository,
                    itemRepository = itemRepository,
                    itemImageStorage = itemImageStorage
                )
            )

            AdminMenuRoute(
                viewModel = adminMenuViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToCreateMenuItem = { storeId ->
                    navController.navigate(
                        AppRoutes.createMenuItem(storeId)
                    ) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = AppRoutes.CREATE_MENU_ITEM,
            arguments = listOf(navArgument("storeId") { type = NavType.IntType })
        ) { backStackEntry ->
            val context = LocalContext.current

            val storeId = requireNotNull(backStackEntry.arguments).getInt("storeId")

            val menuEntry = remember(backStackEntry) {
                navController.getBackStackEntry(AppRoutes.MENU_MAINTENANCE)
            }
            val adminMenuViewModel: AdminMenuViewModel = viewModel(
                viewModelStoreOwner = menuEntry,
                factory = viewModelFactory {
                    initializer {
                        AdminMenuViewModel(
                            storeRepository = storeRepository,
                            canteenRepository = canteenRepository,
                            menuRepository = menuRepository,
                            itemRepository = itemRepository,
                            imageStorage = itemImageStorage
                        )
                    }
                }
            )

            val adminAddItemViewModel: AdminAddItemViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        AdminAddItemViewModel(
                            storeId = storeId,
                            storeRepository = storeRepository,
                            canteenRepository = canteenRepository,
                            menuRepository = menuRepository,
                            itemRepository = itemRepository,
                            imageStorage = itemImageStorage
                        )
                    }
                }
            )

            AdminAddItemRoute(
                viewModel = adminAddItemViewModel,
                onNavigateBack = { navController.popBackStack() },
                onItemPublished = { publishedStoreId, itemName ->
                    adminMenuViewModel.onAction(AdminMenuAction.StoreSelected(publishedStoreId))
                    Toast.makeText(context, "\"$itemName\" published.", Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                }
            )
        }

        // Sales Reporting side
        composable(AppRoutes.SALES_REPORTING) { backStackEntry ->
            val adminReportViewModel: AdminReportViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        AdminReportViewModel(
                            storeRepository = storeRepository,
                            canteenRepository = canteenRepository,
                            reportRepository = reportRepository
                        )
                    }
                }
            )

            val reportSaved by backStackEntry.savedStateHandle
                .getStateFlow("report_saved", false)
                .collectAsStateWithLifecycle()

            LaunchedEffect(reportSaved) {
                if (reportSaved) {
                    adminReportViewModel.clearDateRange()
                    backStackEntry.savedStateHandle["report_saved"] = false
                }
            }

            AdminReportRoute(
                viewModel = adminReportViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToReportDetails = { reportId ->
                    navController.navigate(
                        AppRoutes.adminReportDetails(reportId)
                    ) { launchSingleTop = true }
                },
                onNavigateToSaveReport = { storeId, start, end ->
                    navController.navigate(
                        AppRoutes.adminSaveReport(storeId, start, end)
                    ) { launchSingleTop = true }
                }
            )
        }

        composable(
            route = AppRoutes.ADMIN_SAVE_REPORT,
            arguments = listOf(
                navArgument("storeId") { type = NavType.IntType },
                navArgument("startDateMillis") { type = NavType.LongType },
                navArgument("endDateMillis") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val context = LocalContext.current
            val arguments = requireNotNull(backStackEntry.arguments)

            val saveReportViewModel: AdminSaveReportViewModel = viewModel {
                AdminSaveReportViewModel(
                    storeId = arguments.getInt("storeId"),
                    startDateMillis = arguments.getLong("startDateMillis"),
                    endDateMillis = arguments.getLong("endDateMillis"),
                    reportRepository = reportRepository,
                    storeRepository = storeRepository,
                    canteenRepository = canteenRepository
                )
            }

            AdminSaveReportRoute(
                viewModel = saveReportViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onReportSaved = { reportName ->
                    Toast.makeText(
                        context,
                        "Saved \"$reportName\".",
                        Toast.LENGTH_SHORT
                    ).show()

                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("report_saved", true)

                    navController.popBackStack()
                }
            )
        }

        composable(
            route = AppRoutes.ADMIN_REPORT_DETAILS,
            arguments = listOf(navArgument("reportId") { type = NavType.IntType })
        ) { backStackEntry ->
            val reportId = requireNotNull(backStackEntry.arguments).getInt("reportId")
            val reportDetailViewModel: AdminReportDetailViewModel = viewModel {
                AdminReportDetailViewModel(
                    reportId, reportRepository, storeRepository, canteenRepository
                )
            }
            AdminReportDetailRoute(
                viewModel = reportDetailViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToEditReport = { id ->
                    navController.navigate(AppRoutes.adminEditReport(id)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = AppRoutes.ADMIN_EDIT_REPORT,
            arguments = listOf(navArgument("reportId") { type = NavType.IntType })
        ) { backStackEntry ->
            val context = LocalContext.current
            val reportId = requireNotNull(backStackEntry.arguments).getInt("reportId")
            val editReportViewModel: AdminEditReportViewModel = viewModel {
                AdminEditReportViewModel(
                    reportId, reportRepository, storeRepository, canteenRepository
                )
            }

            AdminEditReportRoute(
                viewModel = editReportViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onReportSaved = { reportName ->
                    Toast.makeText(
                        context,
                        "Updated \"$reportName\".",
                        Toast.LENGTH_SHORT
                    ).show()

                    navController.popBackStack()
                },
                onReportDeleted = {
                    Toast.makeText(
                        context,
                        "Report deleted.",
                        Toast.LENGTH_SHORT
                    ).show()

                    // Skip Report Details and return to the Sales Reporting list.
                    navController.popBackStack(
                        route = AppRoutes.SALES_REPORTING,
                        inclusive = false
                    )
                }
            )
        }
    }
}

@Composable
private fun customerMenuViewModel(
    menuEntry: NavBackStackEntry
): MenuViewModel {
    val arguments = requireNotNull(
        menuEntry.arguments
    )

    return viewModel(
        viewModelStoreOwner = menuEntry
    ) {
        MenuViewModel(
            storeId = arguments.getInt("storeId"),
            storeName = arguments.getString("storeName")
                ?: "Store",
            canteenName = arguments.getString("canteenName")
                .orEmpty()
        )
    }
}

@Composable
private fun customerCartViewModel(
    menuEntry: NavBackStackEntry
): CartViewModel {
    val arguments = requireNotNull(
        menuEntry.arguments
    )

    return viewModel(
        viewModelStoreOwner = menuEntry
    ) {
        CartViewModel(
            storeId = arguments.getInt("storeId"),
            storeName = arguments.getString("storeName")
                ?: "Store",
            canteenName = arguments.getString("canteenName")
                .orEmpty()
        )
    }
}

// ViewModel Factory
private fun adminCanteenViewModelFactory(
    repository: CanteenRepository
): ViewModelProvider.Factory = viewModelFactory {
    initializer { AdminCanteenViewModel(repository) }
}

private fun adminStoreViewModelFactory(
    canteenRepository: CanteenRepository,
    storeRepository: StoreRepository,
    menuRepository: MenuRepository,
    itemRepository: ItemRepository
): ViewModelProvider.Factory = viewModelFactory {
    initializer { AdminStoreViewModel(canteenRepository, storeRepository, menuRepository, itemRepository) }
}

private fun adminMenuViewModelFactory(
    storeRepository: StoreRepository,
    canteenRepository: CanteenRepository,
    menuRepository: MenuRepository,
    itemRepository: ItemRepository,
    itemImageStorage: ItemImageStorage
): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        AdminMenuViewModel(storeRepository, canteenRepository, menuRepository, itemRepository, itemImageStorage)
    }
}
