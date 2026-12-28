package com.example

import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FellahOfflineCache
import com.example.data.FellahSampleData
import com.example.data.observeNetworkAvailability
import com.example.model.*
import com.example.state.FellahViewModel
import com.example.ui.components.FarmerBottomNavBar
import com.example.ui.components.FarmerTopBar
import com.example.ui.components.MutualRatingDialog
import com.example.ui.components.TraderBottomNavBar
import com.example.ui.components.TraderTopBar
import com.example.ui.components.TransporterBottomNavBar
import com.example.ui.components.TransporterTopBar
import com.example.ui.i18n.LocalFellahStrings
import com.example.ui.screens.*
import com.example.ui.sheets.*
import com.example.ui.theme.*
import com.example.util.exportDeliveryWaybillPdf
import com.example.util.exportSalesReportPdf
import com.example.util.openExternalNavigationMap
import com.example.util.openPhoneDialer
import com.example.util.openWhatsAppChat

class MainActivity : ComponentActivity() {
    private val appViewModel: FellahViewModel by viewModels()
    private var volumeUpHoldJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by appViewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                appViewModel.attachOfflineCache(FellahOfflineCache(context))
                appViewModel.syncFromSupabaseIfConfigured(context = context)
                observeNetworkAvailability(context).collect { online ->
                    appViewModel.setOffline(!online)
                }
            }

            FellahMarketTheme(
                darkTheme = state.darkModeEnabled,
                language = state.selectedLanguage,
            ) {
                FellahMarketApp(viewModel = appViewModel)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP && event?.repeatCount == 0 && volumeUpHoldJob?.isActive != true) {
            volumeUpHoldJob = lifecycleScope.launch {
                delay(ADMIN_LOGIN_HOLD_MS)
                window?.decorView?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                appViewModel.openAdminLogin()
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            cancelVolumeUpHold()
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onPause() {
        cancelVolumeUpHold()
        super.onPause()
    }

    override fun onDestroy() {
        cancelVolumeUpHold()
        super.onDestroy()
    }

    private fun cancelVolumeUpHold() {
        volumeUpHoldJob?.cancel()
        volumeUpHoldJob = null
    }

    companion object {
        const val ADMIN_LOGIN_HOLD_MS = 5_000L
    }
}

@Composable
fun FellahMarketApp(
    viewModel: FellahViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val s = LocalFellahStrings.current
    val cs = MaterialTheme.colorScheme

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearMessage()
        }
    }

    var ratingTarget by remember { mutableStateOf<Triple<String, String, UserRole>?>(null) }

    ratingTarget?.let { (orderId, targetName, targetRole) ->
        MutualRatingDialog(
            orderId = orderId,
            targetName = targetName,
            targetRole = targetRole,
            onDismiss = { ratingTarget = null },
            onSubmit = { stars, comment ->
                viewModel.submitMutualRating(orderId, targetName, targetRole, stars, comment)
                ratingTarget = null
            },
        )
    }

    LaunchedEffect(state.isLoggedIn, state.isOffline, state.supabaseConfigured, state.authUserId) {
        if (state.isLoggedIn && !state.isOffline && state.supabaseConfigured && state.authUserId != null) {
            viewModel.startRealtimeIfAuthenticated()
            while (true) {
                delay(25_000L)
                viewModel.syncFromSupabaseIfConfigured(showFeedback = false, context = context)
            }
        }
    }

    when (val sheet = state.activeSheet) {
        ActiveSheet.None -> Unit
        ActiveSheet.Checkout -> CheckoutPaymentSheet(
            cartItems = state.cartItems,
            savedCards = state.savedCards,
            deliveryFeeMad = state.effectiveDeliveryFee,
            discountMad = state.cartDiscount,
            totalMad = state.cartTotal,
            defaultAddress = state.savedAddresses.firstOrNull { it.isDefault }?.let { "${it.districtAr}، ${it.streetAr}، ${it.cityAr}" } ?: "حي الرياض، زنقة 14، رقم 8، مراكش",
            onDismiss = viewModel::closeSheet,
            onConfirmOrder = { payLabel, addr -> viewModel.placeOrder(payLabel, addr) },
            onConfirmOrderDetailed = { payLabel, addr, term, receiptUri, refCode ->
                viewModel.placeOrder(payLabel, addr, term, receiptUri, refCode)
            },
            onCopied = viewModel::showMessage,
        )
        is ActiveSheet.Orders -> OrdersModalsSheet(
            order = sheet.order,
            initialTab = sheet.tab,
            onDismiss = viewModel::closeSheet,
            onRateOrder = viewModel::rateOrder,
            onCancelOrder = viewModel::cancelOrder,
            onActionMessage = viewModel::showMessage,
        )
        is ActiveSheet.AccountCore -> AccountCoreSheet(
            initialTab = sheet.tab,
            addresses = state.savedAddresses,
            cards = state.savedCards,
            prefs = state.notificationPrefs,
            userName = state.userName,
            userPhone = state.userPhone,
            userEmail = state.userEmail,
            onDismiss = viewModel::closeSheet,
            onSetDefaultAddress = viewModel::setDefaultAddress,
            onSaveAddress = viewModel::saveAddress,
            onAddCard = viewModel::addPaymentCard,
            onDeleteCard = viewModel::deletePaymentCard,
            onSavePrefs = viewModel::saveNotificationPrefs,
            onSaveProfile = viewModel::updateProfileInfo,
        )
        is ActiveSheet.AccountExtras -> AccountExtrasSheet(
            initialTab = sheet.tab,
            favoriteProducts = state.products.filter { it.id in state.favoriteIds },
            availableCoupons = state.availableCoupons,
            selectedLanguage = state.selectedLanguage,
            darkModeEnabled = state.darkModeEnabled,
            soundEnabled = state.notificationSoundEnabled,
            appliedCouponCode = state.appliedCouponCode,
            onDismiss = viewModel::closeSheet,
            onAddFavoriteToCart = { viewModel.addToCart(it) },
            onRemoveFavorite = viewModel::toggleFavorite,
            onApplyCoupon = viewModel::applyCoupon,
            onSaveSettings = viewModel::saveGeneralSettings,
            onCopied = viewModel::showMessage,
        )
        is ActiveSheet.FarmerCrop -> FarmerDashboardModalsSheet(
            product = sheet.product,
            walletBalanceMad = state.effectiveFarmerWalletBalanceMad,
            initialTab = sheet.tab,
            onDismiss = viewModel::closeSheet,
            onSavePriceStock = viewModel::updateCropPriceStock,
            onPromoteCrop = viewModel::promoteCrop,
            onDeleteCrop = viewModel::deleteCrop,
        )
        is ActiveSheet.WalletWithdraw -> WalletWithdrawSheet(
            availableBalanceMad = state.effectiveFarmerWalletBalanceMad,
            initialTab = sheet.tab,
            onDismiss = viewModel::closeSheet,
            onConfirmWithdraw = viewModel::requestWithdrawal,
        )
        is ActiveSheet.AddCrop -> AddCropModalsSheet(
            draft = sheet.draft,
            initialTab = sheet.tab,
            isPublishing = state.isPublishingCrop,
            onDismiss = viewModel::closeSheet,
            onConfirmPublish = { d ->
                viewModel.publishNewCrop(d, context)
            },
            onConfirmDeleteDraft = {
                viewModel.closeSheet()
                viewModel.clearCropDraft()
                viewModel.showMessage("تم حذف مسودة المحصول")
                viewModel.navigateBack()
            },
        )
        is ActiveSheet.NewTenderConfirm -> NewTenderConfirmSheet(
            draft = sheet.draft,
            onDismiss = viewModel::closeSheet,
            onPublishTender = { d ->
                viewModel.closeSheet()
                viewModel.submitRfq(d)
            },
        )
        is ActiveSheet.TenderMarket -> TenderMarketModalsSheet(
            initialTab = sheet.tab,
            selectedWarehouse = state.selectedWarehouseAr,
            onDismiss = viewModel::closeSheet,
            onSubmitBid = viewModel::submitTenderBid,
            onConfirmAccept = {
                viewModel.closeSheet()
                viewModel.showMessage("تم قبول عرض تعاونية دكالة وإعداد عقد الضمان")
                viewModel.navigateTo(FellahScreen.ESCROW_CONTRACT)
            },
            onSelectWarehouse = viewModel::setSelectedWarehouse,
        )
        is ActiveSheet.AdminModals -> AdminModalsSheet(
            initialTab = sheet.tab,
            onDismiss = viewModel::closeSheet,
            onActionMessage = { msg ->
                if (msg.contains("تصدير التقرير")) {
                    exportSalesReportPdf(context, "دجنبر 2026", FellahSampleData.monthlySalesData)
                }
                viewModel.showMessage(msg)
            },
            onAdminDecision = viewModel::recordAdminDecision,
        )
        ActiveSheet.OrderFullRoute -> OrderTrackingFullRouteSheet(
            order = state.trackedOrder,
            onDismiss = viewModel::closeSheet,
            onCallCourier = {
                viewModel.closeSheet()
                val ok = openPhoneDialer(context, "+212612345678")
                if (!ok) viewModel.showMessage("رقم الموزع: +212 6 12 34 56 78")
            },
        )
        ActiveSheet.WholesaleEditClause -> WholesaleEditClauseSheet(
            onDismiss = viewModel::closeSheet,
            onSubmitClause = viewModel::submitClauseEdit,
        )
        is ActiveSheet.AuthSupport -> AuthSupportModalsSheet(
            initialTab = sheet.tab,
            notifications = state.notifications,
            onDismiss = viewModel::closeSheet,
            onActionMessage = viewModel::showMessage,
            onResetPassword = viewModel::requestPasswordReset,
            onSendAttachment = viewModel::sendSupportAttachment,
        )
    }

    val isFarmerTab = state.currentScreen in setOf(
        FellahScreen.FARMER_HOME,
        FellahScreen.FARMER_CROPS,
        FellahScreen.FARMER_ORDERS,
        FellahScreen.FARMER_WALLET_TAB,
        FellahScreen.FARMER_ACCOUNT,
    )

    val isTraderMainTab = state.currentScreen in setOf(
        FellahScreen.HOME,
        FellahScreen.WHOLESALER,
        FellahScreen.CART,
        FellahScreen.ORDERS,
        FellahScreen.PROFILE,
    )

    val isTraderScreen = state.userRole == UserRole.TRADER && state.currentScreen in setOf(
        FellahScreen.HOME,
        FellahScreen.WHOLESALER,
        FellahScreen.CART,
        FellahScreen.ORDERS,
        FellahScreen.PROFILE,
        FellahScreen.CATALOG,
        FellahScreen.PRODUCT_DETAILS,
        FellahScreen.CREATE_RFQ,
        FellahScreen.TENDER_DETAILS,
        FellahScreen.ESCROW_CONTRACT,
        FellahScreen.ORDER_TRACKING,
        FellahScreen.SUPPORT_CHAT,
    )

    val isTransporterMainTab = state.userRole == UserRole.TRANSPORTER && state.currentScreen in setOf(
        FellahScreen.TRANSPORTER_HOME,
        FellahScreen.TRANSPORTER_TRIPS,
        FellahScreen.TRANSPORTER_MAP,
        FellahScreen.TRANSPORTER_WALLET,
        FellahScreen.TRANSPORTER_ACCOUNT,
    )

    val isTransporterScreen = state.userRole == UserRole.TRANSPORTER && state.currentScreen in setOf(
        FellahScreen.TRANSPORTER_HOME,
        FellahScreen.TRANSPORTER_TRIPS,
        FellahScreen.TRANSPORTER_MAP,
        FellahScreen.TRANSPORTER_WALLET,
        FellahScreen.TRANSPORTER_ACCOUNT,
        FellahScreen.TRANSPORTER_TASK_DETAILS,
        FellahScreen.TRANSPORTER_TRIP_EXECUTION,
        FellahScreen.TRANSPORTER_POD,
        FellahScreen.TRANSPORTER_VEHICLE,
        FellahScreen.TRANSPORTER_REPORTS,
        FellahScreen.TRANSPORTER_SUPPORT,
        FellahScreen.SUPPORT_CHAT,
    )

    Scaffold(
        containerColor = cs.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                when {
                    isFarmerTab -> FarmerTopBar(
                        unreadNotifications = state.unreadNotifications,
                        onNotificationClick = { viewModel.setShowNotifications(true) },
                    )
                    isTraderMainTab -> TraderTopBar(
                        unreadNotifications = state.unreadNotifications,
                        onNotificationClick = { viewModel.setShowNotifications(true) },
                    )
                    isTransporterMainTab -> TransporterTopBar(
                        currentScreen = state.currentScreen,
                        isAvailable = state.transporterAvailable,
                        activeTripsCount = state.activeTransporterTripsCount,
                        onToggleAvailability = viewModel::toggleTransporterAvailability,
                    )
                }
                if (state.isOffline) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WarningSoft)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = OnWarningSoft, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.pendingOutboxCount > 0) {
                                    "${s.offlineBannerTitle} • ${state.pendingOutboxCount} بانتظار المزامنة"
                                } else s.offlineBannerTitle,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = OnWarningSoft,
                            )
                            Text(s.offlineBannerSubtitle, style = MaterialTheme.typography.labelSmall, color = OnWarningSoft.copy(alpha = 0.85f))
                        }
                    }
                } else if (
                    state.isLoggedIn && state.currentScreen !in setOf(
                        FellahScreen.WELCOME,
                        FellahScreen.FARMER_CHAT,
                        FellahScreen.SUPPORT_CHAT,
                        FellahScreen.WHOLESALE_PRICES,
                        FellahScreen.COLD_STORAGE,
                        FellahScreen.DISPUTES,
                        FellahScreen.LEGAL_CNDP,
                        FellahScreen.GROUP_INPUT_BUY,
                        FellahScreen.PRE_HARVEST_CONTRACTS,
                        FellahScreen.MACHINERY_RENTAL,
                        FellahScreen.QR_PASSPORT,
                        FellahScreen.FLASH_AUCTIONS,
                        FellahScreen.REFERRAL_LOYALTY,
                        FellahScreen.ANNUAL_STATEMENT,
                        FellahScreen.ADMIN_LOGIN,
                        FellahScreen.ADMIN_DASHBOARD,
                        FellahScreen.ADMIN_GOVERNANCE,
                    )
                ) {
                    val liveMode = state.isLiveCloudSession
                    val hasPendingOutbox = state.pendingOutboxCount > 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                when {
                                    hasPendingOutbox -> WarningSoft
                                    liveMode -> PrimarySoft.copy(alpha = 0.72f)
                                    else -> cs.surfaceContainerHigh
                                }
                            )
                            .clickable(enabled = liveMode || hasPendingOutbox) {
                                if (hasPendingOutbox) viewModel.flushOfflineOutbox()
                                if (liveMode) viewModel.syncFromSupabaseIfConfigured(showFeedback = true, context = context)
                            }
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                            .testTag("data_mode_status_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = when {
                                    hasPendingOutbox -> Icons.Rounded.Sync
                                    liveMode -> Icons.Rounded.CloudDone
                                    else -> Icons.Rounded.Science
                                },
                                contentDescription = null,
                                tint = when {
                                    hasPendingOutbox -> OnWarningSoft
                                    liveMode -> PrimaryHarvest
                                    else -> cs.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = when {
                                    hasPendingOutbox -> "بانتظار الرفع (${state.pendingOutboxCount}) — اضغط للمزامنة الآن"
                                    liveMode -> "بيانات حية متزامنة • Supabase"
                                    else -> "وضع المعاينة المحلي (بيانات تجريبية)"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    hasPendingOutbox -> OnWarningSoft
                                    liveMode -> PrimaryHarvest
                                    else -> cs.onSurfaceVariant
                                },
                            )
                        }
                        if (liveMode || hasPendingOutbox) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "تحديث الآن",
                                tint = if (hasPendingOutbox) OnWarningSoft else PrimaryHarvest,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            when {
                isFarmerTab -> FarmerBottomNavBar(
                    currentScreen = state.currentScreen,
                    newOrdersCount = state.newIncomingOrdersCount,
                    onSelectTab = { viewModel.switchTab(it) },
                )
                isTraderScreen -> TraderBottomNavBar(
                    currentScreen = state.currentScreen,
                    cartBadgeCount = state.cartBadgeCount,
                    onSelectTab = { viewModel.switchTab(it) },
                )
                isTransporterScreen -> TransporterBottomNavBar(
                    currentScreen = state.currentScreen,
                    activeTripsCount = state.activeTransporterTripsCount,
                    onSelectTab = { viewModel.switchTab(it) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isAdminRoute = state.currentScreen in setOf(
                FellahScreen.ADMIN_LOGIN,
                FellahScreen.ADMIN_DASHBOARD,
                FellahScreen.ADMIN_GOVERNANCE,
            )
            val isAccountBlocked = state.isLoggedIn && !state.isAdminAccount &&
                state.currentUserAccountStatus in setOf(
                    AdminUserAccountStatus.BANNED,
                    AdminUserAccountStatus.SUSPENDED,
                )
            val showMaintenance = state.adminFeatureFlags.maintenanceModeEnabled &&
                !state.isAdminAccount && !isAdminRoute

            if (showMaintenance) {
                PlatformMaintenanceScreen(
                    onRetrySync = { viewModel.syncFromSupabaseIfConfigured(showFeedback = true, context = context) },
                )
            } else if (isAccountBlocked && !isAdminRoute) {
                AccountRestrictedScreen(
                    status = state.currentUserAccountStatus,
                    reasonAr = state.currentUserStatusReasonAr,
                    onSignOut = viewModel::signOut,
                    onRetrySync = { viewModel.syncFromSupabaseIfConfigured(showFeedback = true, context = context) },
                )
            } else when (state.currentScreen) {
                FellahScreen.WELCOME -> {
                    var autoOneTapTried by remember { mutableStateOf(false) }
                    LaunchedEffect(state.isLoggedIn) {
                        if (!autoOneTapTried &&
                            !state.isLoggedIn &&
                            com.example.data.supabase.SupabaseConfig.isConfigured &&
                            com.example.data.supabase.SupabaseConfig.isGoogleSignInConfigured
                        ) {
                            autoOneTapTried = true
                            kotlinx.coroutines.delay(450L)
                            when (val outcome = com.example.util.GoogleSignInHelper.requestGoogleOneTap(
                                context = context,
                                autoTrigger = true,
                            )) {
                                is com.example.util.GoogleSignInOutcome.Success -> {
                                    viewModel.setGoogleAuthStage("جاري التحقق...")
                                    viewModel.signInWithGoogleIdToken(
                                        idToken = outcome.idToken,
                                        rawNonce = outcome.rawNonce,
                                        displayNameHint = outcome.displayName,
                                    )
                                }
                                is com.example.util.GoogleSignInOutcome.Error -> {
                                    viewModel.setAuthError(outcome.messageAr)
                                }
                                is com.example.util.GoogleSignInOutcome.Cancelled -> Unit
                            }
                        }
                    }
                    WelcomeScreen(
                        selectedRole = state.userRole,
                        selectedLanguage = state.selectedLanguage,
                        initialEmail = if (state.rememberMe) state.userEmail else "",
                        initialRememberMe = state.rememberMe,
                        authError = state.authError,
                        authLoading = state.authLoading,
                        supabaseConfigured = com.example.data.supabase.SupabaseConfig.isConfigured,
                        googleSignInConfigured = com.example.data.supabase.SupabaseConfig.isGoogleSignInConfigured,
                        googleAuthStageText = state.googleAuthStageText,
                        onRoleSelected = viewModel::setRole,
                        onLanguageSelected = viewModel::setLanguage,
                        onRememberMeChange = viewModel::setRememberMe,
                        onClearAuthError = viewModel::clearAuthError,
                        onSignIn = viewModel::signIn,
                        onSendPhoneOtp = viewModel::sendPhoneOtp,
                        onVerifyPhoneOtp = viewModel::verifyPhoneOtp,
                        otpCodeSent = state.otpCodeSent,
                        onForgotPassword = { viewModel.openSheet(ActiveSheet.AuthSupport(AuthSupportTab.RESET)) },
                        onGoogleSignIn = {
                            viewModel.clearAuthError()
                            viewModel.setGoogleAuthStage("فتح Google...")
                            scope.launch {
                                when (val outcome = com.example.util.GoogleSignInHelper.requestGoogleOneTap(context, autoTrigger = false)) {
                                    is com.example.util.GoogleSignInOutcome.Success -> {
                                        viewModel.setGoogleAuthStage("جاري التحقق...")
                                        viewModel.signInWithGoogleIdToken(
                                            idToken = outcome.idToken,
                                            rawNonce = outcome.rawNonce,
                                            displayNameHint = outcome.displayName,
                                        )
                                    }
                                    is com.example.util.GoogleSignInOutcome.Cancelled -> {
                                        val detail = outcome.reason.trim().takeIf { it.isNotBlank() }
                                        val msg = if (detail != null) {
                                            "توقفت نافذة Google ($detail). إن لم تضغط رجوع، جرّب حساب youness065220@gmail.com أو تحقق من Test Users وSHA-1."
                                        } else {
                                            "أُغلقت نافذة Google دون إتمام الدخول. إن لم تضغط رجوع، جرّب حساب youness065220@gmail.com أو أضف الحساب في Test Users داخل Google Cloud."
                                        }
                                        viewModel.setAuthError(msg)
                                    }
                                    is com.example.util.GoogleSignInOutcome.Error -> {
                                        viewModel.setAuthError(outcome.messageAr)
                                    }
                                }
                            }
                        },
                        onOAuthUnavailable = { provider ->
                            viewModel.showMessage("تسجيل الدخول عبر $provider يتطلب تفعيل OAuth في لوحة Supabase أولاً")
                        },
                    )
                }

                FellahScreen.FARMER_HOME -> {
                    val myCrops = if (state.authUserId != null) {
                        state.products.filter { it.sellerId == state.authUserId }
                    } else state.products
                    FarmerHomeScreen(
                        farmerName = state.userName,
                        farmerRegion = state.selectedRegion,
                        activeCropsCount = myCrops.count { !it.isPaused && it.stockKg > 0 },
                        newOrdersCount = state.newIncomingOrdersCount,
                        walletBalanceMad = state.effectiveFarmerWalletBalanceMad,
                        liveWeather = state.liveWeather,
                        latestNewOrder = state.visibleIncomingOrders.firstOrNull { it.stage == FarmerOrderStage.NEW },
                        onAddCrop = { viewModel.navigateTo(FellahScreen.ADD_CROP) },
                        onOpenOrders = { viewModel.switchTab(FellahScreen.FARMER_ORDERS) },
                        onOpenWeather = { viewModel.navigateTo(FellahScreen.WEATHER) },
                        onOpenReports = { viewModel.navigateTo(FellahScreen.SALES_REPORTS) },
                        onAcceptOrder = viewModel::acceptIncomingOrder,
                    )
                }

                FellahScreen.FARMER_CROPS -> FarmerCropsScreen(
                    products = state.products,
                    currentUserId = state.authUserId,
                    onAddCrop = { viewModel.navigateTo(FellahScreen.ADD_CROP) },
                    onDuplicateCrop = viewModel::duplicateCropToWizard,
                    onOpenCropModal = { prod, tab -> viewModel.openSheet(ActiveSheet.FarmerCrop(prod, tab)) },
                    onTogglePause = viewModel::toggleCropPaused,
                    onDeleteCrop = viewModel::deleteCrop,
                )

                FellahScreen.FARMER_ORDERS -> FarmerIncomingOrdersScreen(
                    orders = state.visibleIncomingOrders,
                    farmerRegion = state.selectedRegion,
                    onAcceptOrder = viewModel::acceptIncomingOrder,
                    onRejectOrder = viewModel::rejectIncomingOrder,
                    onRequestTransport = viewModel::requestTransportForOrder,
                    onTrackShipment = { order ->
                        viewModel.showMessage("الشحنة ${order.id} بانتظار قبول أحد أصحاب النقل (${order.locationAr})")
                    },
                    onUpdateOrderWeight = viewModel::updateIncomingOrderWeight,
                    onWhatsAppTrader = { order ->
                        val ok = openWhatsAppChat(
                            context = context,
                            phoneNumber = "+212612345678",
                            prefilledMessage = "السلام عليكم ${order.traderNameAr}، بخصوص طلبية ${order.id} (${order.itemsSummaryAr}) على فلاح ماركت.",
                        )
                        if (!ok) viewModel.showMessage("تعذر فتح واتساب على هذا الجهاز")
                    },
                    onExportOrderPdf = { order ->
                        val file = exportDeliveryWaybillPdf(
                            context = context,
                            referenceId = order.id,
                            titleAr = "وصل تجهيز طلبية",
                            partyName = order.traderNameAr,
                            originAr = state.selectedRegion,
                            destAr = order.locationAr,
                            cargoSummary = order.itemsSummaryAr,
                            weightLabel = "${order.estimatedWeightKg} kg",
                            amountMad = order.totalMad,
                        )
                        if (file == null) viewModel.showMessage("تعذر إنشاء ملف PDF")
                    },
                )

                FellahScreen.FARMER_WALLET_TAB -> FarmerWalletTabScreen(
                    balanceMad = state.effectiveFarmerWalletBalanceMad,
                    pendingMad = state.pendingBalanceMad,
                    transactions = state.visibleWalletTransactions,
                    onWithdrawClick = { viewModel.openSheet(ActiveSheet.WalletWithdraw(WithdrawStateTab.FORM)) },
                )

                FellahScreen.FARMER_ACCOUNT -> {
                    val pendingApprovalsCount = state.adminPendingVerifications.count { it.status == VerificationStatus.PENDING } +
                        state.adminPendingWithdrawals.count { it.statusAr == "قيد التحويل" }
                    FarmerAccountScreen(
                        farmerName = state.userName,
                        farmerRegion = state.selectedRegion,
                        avatarUri = state.avatarUri,
                        selectedLanguage = state.selectedLanguage,
                        darkModeEnabled = state.darkModeEnabled,
                        instantNotifsEnabled = state.instantOrderNotifsEnabled,
                        productionModeOnly = state.productionModeOnly,
                        isAdminAccount = state.isAdminAccount,
                        isRoleLocked = state.isRoleLocked,
                        pendingApprovalsCount = pendingApprovalsCount,
                        pendingMessagesCount = state.pendingDirectOffersCount,
                        verificationStatus = state.verificationStatus,
                        isSubmittingVerification = state.isSubmittingVerification,
                        supabaseConfigured = state.supabaseConfigured,
                        supabaseSyncing = state.supabaseSyncing,
                        supabaseStatusText = state.supabaseStatusText,
                        onAvatarPicked = viewModel::setAvatarUri,
                        onLanguageSelected = viewModel::setLanguage,
                        onDarkModeChange = viewModel::setDarkMode,
                        onInstantNotifsChange = viewModel::setInstantOrderNotifs,
                        onProductionModeChange = viewModel::setProductionModeOnly,
                        onOpenAdminConsole = { viewModel.navigateTo(FellahScreen.ADMIN_DASHBOARD) },
                        onSubmitVerification = { docType, docNum, uri ->
                            viewModel.submitVerificationDocument(UserRole.FARMER, docType, docNum, uri, context)
                        },
                        onSyncSupabase = { viewModel.syncFromSupabaseIfConfigured(showFeedback = true, context = context) },
                        onOpenMessages = { viewModel.openDirectChat() },
                        onOpenWholesalePrices = { viewModel.navigateTo(FellahScreen.WHOLESALE_PRICES) },
                        onOpenColdStorage = { viewModel.navigateTo(FellahScreen.COLD_STORAGE) },
                        onOpenDisputes = { viewModel.navigateTo(FellahScreen.DISPUTES) },
                        onOpenLegalCndp = { viewModel.navigateTo(FellahScreen.LEGAL_CNDP) },
                        onOpenGroupBuy = { viewModel.navigateTo(FellahScreen.GROUP_INPUT_BUY) },
                        onOpenContracts = { viewModel.navigateTo(FellahScreen.PRE_HARVEST_CONTRACTS) },
                        onOpenMachinery = { viewModel.navigateTo(FellahScreen.MACHINERY_RENTAL) },
                        onOpenQrPassport = { viewModel.navigateTo(FellahScreen.QR_PASSPORT) },
                        onOpenFlashAuctions = { viewModel.navigateTo(FellahScreen.FLASH_AUCTIONS) },
                        onOpenReferral = { viewModel.navigateTo(FellahScreen.REFERRAL_LOYALTY) },
                        onOpenAnnualStatement = { viewModel.navigateTo(FellahScreen.ANNUAL_STATEMENT) },
                        simpleVoiceModeEnabled = state.simpleVoiceModeEnabled,
                        onSimpleVoiceModeChange = viewModel::setSimpleVoiceMode,
                        onOpenSupport = { viewModel.navigateTo(FellahScreen.SUPPORT_CHAT) },
                        onSignOut = viewModel::signOut,
                    )
                }

                FellahScreen.FARMER_CHAT -> FellahChatScreen(
                    messages = state.directMessages,
                    activeThreadId = state.activeChatThreadId,
                    onSelectThread = viewModel::selectChatThread,
                    onSendMessage = { threadId, threadType, partnerName, partnerPhone, text, attachmentUri, offerPriceMad, offerQty, offerUnit, productNameAr ->
                        viewModel.sendDirectChatMessage(
                            threadId = threadId,
                            threadType = threadType,
                            partnerName = partnerName,
                            partnerPhone = partnerPhone,
                            text = text,
                            attachmentUri = attachmentUri,
                            offerPriceMad = offerPriceMad,
                            offerQty = offerQty,
                            offerUnit = offerUnit,
                            productNameAr = productNameAr,
                            context = context,
                        )
                    },
                    onRespondOffer = viewModel::respondToDirectOffer,
                    onSendVoiceNote = viewModel::sendDirectVoiceNote,
                    onBack = viewModel::navigateBack,
                    onShowMessage = viewModel::showMessage,
                )

                FellahScreen.TRANSPORTER_HOME -> TransporterRequestsScreen(
                    jobs = state.visibleTransporterJobs,
                    vehicleProfile = state.vehicleProfile,
                    todayTripsCount = state.visibleTransporterJobs.count { it.status == TransporterTripStatus.COMPLETED },
                    todayEarningsMad = state.visibleTransporterJobs.filter { it.status == TransporterTripStatus.COMPLETED }.sumOf { it.feeMad },
                    onOpenTaskDetails = viewModel::openTransporterTask,
                    onAcceptTask = { jobId -> viewModel.acceptTransporterTask(jobId) },
                    onPostReturnTrip = viewModel::postReturnTrip,
                )

                FellahScreen.TRANSPORTER_TRIPS -> TransporterTripsScreen(
                    jobs = state.visibleTransporterJobs,
                    onTrackTrip = viewModel::openTransporterTripOnMap,
                    onUpdateStatusTrip = viewModel::openTransporterTripExecution,
                    onStartBookedTrip = { trip -> viewModel.startBookedTrip(trip.id) },
                    onOpenDetails = viewModel::openTransporterTask,
                    onCallParty = { trip ->
                        val ok = openPhoneDialer(context, trip.traderPhone)
                        if (!ok) viewModel.showMessage("رقم التاجر: ${trip.traderPhone}")
                    },
                )

                FellahScreen.TRANSPORTER_MAP -> TransporterLiveMapScreen(
                    trip = state.activeTrackedTrip,
                    isOffline = state.isOffline,
                    isDark = state.darkModeEnabled,
                    onSyncLiveGps = viewModel::syncLiveGpsStepOnMap,
                    onBroadcastDeviceCoordinates = { jobId, lat, lng ->
                        viewModel.updateLiveTruckCoordinates(jobId, lat, lng)
                    },
                    onOpenGoogleMaps = { trip ->
                        val ok = openExternalNavigationMap(
                            context = context,
                            destLat = trip.destLat,
                            destLng = trip.destLng,
                            destLabel = trip.destinationAddressAr,
                            preferWaze = false,
                        )
                        if (!ok) viewModel.showMessage("تعذر فتح تطبيق الخرائط على هذا الجهاز")
                    },
                    onOpenWaze = { trip ->
                        val ok = openExternalNavigationMap(
                            context = context,
                            destLat = trip.destLat,
                            destLng = trip.destLng,
                            destLabel = trip.destinationAddressAr,
                            preferWaze = true,
                        )
                        if (!ok) viewModel.showMessage("تطبيق Waze غير مثبت على هذا الجهاز")
                    },
                    onCallWarehouse = { trip ->
                        val ok = openPhoneDialer(context, trip.traderPhone)
                        if (!ok) viewModel.showMessage("رقم مخزن ${trip.traderNameAr}: ${trip.traderPhone}")
                    },
                    onOpenExecution = viewModel::openTransporterTripExecution,
                )

                FellahScreen.TRANSPORTER_WALLET -> TransporterWalletScreen(
                    availableBalanceMad = state.effectiveTransporterWalletBalanceMad,
                    pendingBalanceMad = state.transporterPendingBalanceMad,
                    transactions = state.visibleTransporterWalletTransactions,
                    onRequestWithdraw = viewModel::requestTransporterWithdrawal,
                )

                FellahScreen.TRANSPORTER_ACCOUNT -> {
                    val pendingApprovalsCount = state.adminPendingVerifications.count { it.status == VerificationStatus.PENDING } +
                        state.adminPendingWithdrawals.count { it.statusAr == "قيد التحويل" }
                    TransporterAccountScreen(
                        driverName = state.userName,
                        vehicleProfile = state.vehicleProfile,
                        completedTripsCount = state.visibleTransporterJobs.count { it.status == TransporterTripStatus.COMPLETED },
                        selectedLanguage = state.selectedLanguage,
                        darkModeEnabled = state.darkModeEnabled,
                        instantNotifsEnabled = state.instantOrderNotifsEnabled,
                        verificationStatus = state.verificationStatus,
                        productionModeOnly = state.productionModeOnly,
                        isAdminAccount = state.isAdminAccount,
                        isRoleLocked = state.isRoleLocked,
                        pendingApprovalsCount = pendingApprovalsCount,
                        onLanguageSelected = viewModel::setLanguage,
                        onDarkModeChange = viewModel::setDarkMode,
                        onInstantNotifsChange = viewModel::setInstantOrderNotifs,
                        onProductionModeChange = viewModel::setProductionModeOnly,
                        onOpenAdminConsole = { viewModel.navigateTo(FellahScreen.ADMIN_DASHBOARD) },
                        onOpenVehicle = { viewModel.navigateTo(FellahScreen.TRANSPORTER_VEHICLE) },
                        onOpenReports = { viewModel.navigateTo(FellahScreen.TRANSPORTER_REPORTS) },
                        onOpenColdStorage = { viewModel.navigateTo(FellahScreen.COLD_STORAGE) },
                        onOpenDisputes = { viewModel.navigateTo(FellahScreen.DISPUTES) },
                        onOpenLegalCndp = { viewModel.navigateTo(FellahScreen.LEGAL_CNDP) },
                        onOpenReferral = { viewModel.navigateTo(FellahScreen.REFERRAL_LOYALTY) },
                        onOpenSupport = { viewModel.navigateTo(FellahScreen.TRANSPORTER_SUPPORT) },
                        onSignOut = viewModel::signOut,
                    )
                }

                FellahScreen.TRANSPORTER_TASK_DETAILS -> TransporterTaskDetailsScreen(
                    task = state.selectedTransporterJob,
                    onBack = viewModel::navigateBack,
                    onCallFarmer = { task ->
                        val ok = openPhoneDialer(context, task.farmerPhone)
                        if (!ok) viewModel.showMessage("رقم ${task.farmerNameAr}: ${task.farmerPhone}")
                    },
                    onWhatsAppFarmer = { task ->
                        val ok = openWhatsAppChat(
                            context = context,
                            phoneNumber = task.farmerPhone,
                            prefilledMessage = "السلام عليكم ${task.farmerNameAr}، بخصوص مهمة النقل ${task.id} (${task.productTitleAr}) من ${task.originTitleAr}.",
                        )
                        if (!ok) viewModel.showMessage("تعذر فتح واتساب على هذا الجهاز")
                    },
                    onExportWaybill = { task ->
                        val file = exportDeliveryWaybillPdf(
                            context = context,
                            referenceId = task.id,
                            titleAr = "وصل شحن الناقل",
                            partyName = "${task.farmerNameAr} -> ${task.traderNameAr}",
                            originAr = task.originTitleAr,
                            destAr = task.destinationTitleAr,
                            cargoSummary = task.cargoSummaryAr,
                            weightLabel = task.weightLabelAr,
                            amountMad = task.feeMad,
                        )
                        if (file == null) viewModel.showMessage("تعذر إنشاء وصل الشحن PDF")
                    },
                    onAcceptTask = { jobId -> viewModel.acceptTransporterTask(jobId) },
                    onOpenExecution = viewModel::openTransporterTripExecution,
                )

                FellahScreen.TRANSPORTER_TRIP_EXECUTION -> TransporterTripExecutionScreen(
                    trip = state.selectedTransporterJob,
                    onBack = viewModel::navigateBack,
                    onAdvanceStep = viewModel::advanceTripExecutionStep,
                    onOpenPod = { jobId ->
                        viewModel.navigateTo(FellahScreen.TRANSPORTER_POD)
                    },
                    onWhatsAppTrader = { trip ->
                        val ok = openWhatsAppChat(
                            context = context,
                            phoneNumber = trip.traderPhone,
                            prefilledMessage = "السلام عليكم ${trip.traderNameAr}، بخصوص الرحلة ${trip.id} نحو ${trip.destinationTitleAr} عبر فلاح ماركت.",
                        )
                        if (!ok) viewModel.showMessage("تعذر فتح واتساب على هذا الجهاز")
                    },
                    onExportWaybill = { trip ->
                        val file = exportDeliveryWaybillPdf(
                            context = context,
                            referenceId = trip.id,
                            titleAr = "وصل شحن وتنفيذ",
                            partyName = "${trip.farmerNameAr} -> ${trip.traderNameAr}",
                            originAr = trip.originTitleAr,
                            destAr = trip.destinationTitleAr,
                            cargoSummary = trip.cargoSummaryAr,
                            weightLabel = trip.weightLabelAr,
                            amountMad = trip.feeMad,
                        )
                        if (file == null) viewModel.showMessage("تعذر إنشاء وصل الشحن PDF")
                    },
                    onReportIssue = { tripId, category, desc ->
                        viewModel.submitTransporterIncident(tripId, category, desc)
                    },
                )

                FellahScreen.TRANSPORTER_POD -> TransporterPodScreen(
                    trip = state.selectedTransporterJob,
                    onBack = viewModel::navigateBack,
                    onSubmitPod = { jobId, code, recipientName, notes, loadingUri, deliveryUri, actualWeightKg, cratesDelivered, cratesReturned ->
                        viewModel.submitTransporterPod(
                            jobId = jobId,
                            code = code,
                            recipientName = recipientName,
                            notes = notes,
                            loadingPhotoUri = loadingUri,
                            deliveryPhotoUri = deliveryUri,
                            context = context,
                            actualWeightKg = actualWeightKg,
                            cratesDelivered = cratesDelivered,
                            cratesReturned = cratesReturned,
                        )
                    },
                )

                FellahScreen.TRANSPORTER_VEHICLE -> TransporterVehicleScreen(
                    vehicleProfile = state.vehicleProfile,
                    verificationStatus = state.verificationStatus,
                    submissions = state.verificationSubmissions,
                    isSubmittingVerification = state.isSubmittingVerification,
                    onBack = viewModel::navigateBack,
                    onSaveVehicle = viewModel::saveVehicleProfile,
                    onUploadVerificationDoc = { docType, docNum, uri ->
                        viewModel.submitVerificationDocument(UserRole.TRANSPORTER, docType, docNum, uri, context)
                    },
                )

                FellahScreen.TRANSPORTER_REPORTS -> TransporterReportsScreen(
                    onBack = viewModel::navigateBack,
                    onFeedback = viewModel::showMessage,
                )

                FellahScreen.TRANSPORTER_SUPPORT -> TransporterSupportScreen(
                    activeTripId = state.activeTrackedTrip.id,
                    onBack = viewModel::navigateBack,
                    onCallDispatch = {
                        val ok = openPhoneDialer(context, "+212522481020")
                        if (!ok) viewModel.showMessage("رقم الدعم اللوجستي: +212 5 22 48 10 20")
                    },
                    onSubmitIncident = { tripId, category, description, photoUri ->
                        viewModel.submitTransporterIncident(
                            tripId = tripId,
                            categoryAr = category,
                            description = description,
                            photoUri = photoUri,
                            context = context,
                        )
                    },
                    onOpenLiveChat = { viewModel.navigateTo(FellahScreen.SUPPORT_CHAT) },
                )

                FellahScreen.HOME -> HomeScreen(
                    searchQuery = state.searchQuery,
                    favoriteIds = state.favoriteIds,
                    products = state.products.filter { !it.isPaused },
                    userRole = state.userRole,
                    onSearchChange = viewModel::updateSearchQuery,
                    onCategoryClick = { catId -> viewModel.selectCategory(catId, openCatalog = true) },
                    onViewAllCatalog = { viewModel.selectCategory("all", openCatalog = true) },
                    onProductClick = viewModel::openProduct,
                    onFavoriteClick = viewModel::toggleFavorite,
                    onAddToCart = { viewModel.addToCart(it) },
                    onNavigate = { viewModel.navigateTo(it) },
                )

                FellahScreen.CATALOG -> CatalogScreen(
                    products = state.products.filter { !it.isPaused },
                    selectedCategoryId = state.selectedCategoryId,
                    searchQuery = state.searchQuery,
                    favoriteIds = state.favoriteIds,
                    onSearchChange = viewModel::updateSearchQuery,
                    onCategorySelected = { viewModel.selectCategory(it, openCatalog = false) },
                    onProductClick = viewModel::openProduct,
                    onFavoriteClick = viewModel::toggleFavorite,
                    onAddToCart = { viewModel.addToCart(it) },
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.PRODUCT_DETAILS -> ProductDetailsScreen(
                    product = state.selectedProduct,
                    relatedProducts = state.products.filter { !it.isPaused },
                    isFavorite = state.selectedProduct.id in state.favoriteIds,
                    isFollowing = state.selectedProduct.sellerNameAr in state.followedSellers,
                    onBack = viewModel::navigateBack,
                    onFavoriteClick = { viewModel.toggleFavorite(state.selectedProduct.id) },
                    onFollowClick = { viewModel.toggleFollowSeller(state.selectedProduct.sellerNameAr) },
                    onVisitFarm = { seller ->
                        viewModel.updateSearchQuery(seller)
                        viewModel.selectCategory("all", openCatalog = true)
                    },
                    onAddToCart = { p, qty -> viewModel.addToCart(p, qty) },
                    onBuyNow = { p, qty ->
                        viewModel.addToCart(p, qty)
                        viewModel.switchTab(FellahScreen.CART)
                    },
                    onRelatedClick = viewModel::openProduct,
                    onChatSeller = {
                        val p = state.selectedProduct
                        viewModel.openDirectChat(
                            threadId = "thread_offer_${p.id}",
                            partnerName = p.sellerNameAr.ifBlank { "تعاونية سوس الفلاحية" },
                            partnerPhone = "+212661208419",
                            threadType = ChatThreadType.TRADER,
                        )
                    },
                    onProposePriceOffer = viewModel::proposeProductPriceOffer,
                )

                FellahScreen.CART -> CartScreen(
                    cartItems = state.cartItems,
                    selectedDelivery = state.selectedDelivery,
                    subtotalMad = state.selectedCartSubtotal,
                    discountMad = state.cartDiscount,
                    totalMad = state.cartTotal,
                    deliveryFeeMad = state.effectiveDeliveryFee,
                    appliedCouponCode = state.appliedCouponCode,
                    onToggleSelect = viewModel::toggleCartItemSelection,
                    onQuantityChange = viewModel::updateCartQuantity,
                    onRemoveItem = viewModel::removeFromCart,
                    onSelectDelivery = viewModel::selectDelivery,
                    onApplyCoupon = viewModel::applyCoupon,
                    onCheckout = { viewModel.openSheet(ActiveSheet.Checkout) },
                    onBrowseCatalog = { viewModel.navigateTo(FellahScreen.CATALOG) },
                )

                FellahScreen.ORDERS -> OrdersScreen(
                    orders = state.visibleOrders,
                    selectedFilter = state.selectedOrderFilter,
                    onSelectFilter = viewModel::setOrderFilter,
                    onTrackOrder = viewModel::openOrderTracking,
                    onReorder = viewModel::reorder,
                    onOpenSupport = { viewModel.navigateTo(FellahScreen.SUPPORT_CHAT) },
                    onOpenOrderModal = { order, tab -> viewModel.openSheet(ActiveSheet.Orders(order, tab)) },
                )

                FellahScreen.ORDER_TRACKING -> {
                    val matchedShipment = state.shipments.firstOrNull { it.orderId == state.trackedOrder.id }
                    OrderTrackingScreen(
                        order = state.trackedOrder,
                        trackedShipment = matchedShipment,
                        isOffline = state.isOffline,
                        isDark = state.darkModeEnabled,
                        onRefreshTracking = { viewModel.syncFromSupabaseIfConfigured(showFeedback = true, context = context) },
                        onBack = viewModel::navigateBack,
                        onCallDriver = {
                            val ok = openPhoneDialer(context, "+212612345678")
                            if (!ok) viewModel.showMessage("رقم السائق: +212 6 12 34 56 78")
                        },
                        onCallFarmer = {
                            val ok = openPhoneDialer(context, "+212661208419")
                            if (!ok) viewModel.showMessage("رقم الفلاح: +212 6 61 20 84 19")
                        },
                        onWhatsAppDriver = {
                            val ok = openWhatsAppChat(
                                context = context,
                                phoneNumber = "+212612345678",
                                prefilledMessage = "السلام عليكم، أتابع الشحنة ${state.trackedOrder.id} (${state.trackedOrder.itemsSummaryAr}) عبر منصة فلاح ماركت.",
                            )
                            if (!ok) viewModel.showMessage("تعذر فتح واتساب على هذا الجهاز")
                        },
                        onExportWaybillPdf = {
                            val file = exportDeliveryWaybillPdf(
                                context = context,
                                referenceId = state.trackedOrder.id,
                                titleAr = "وصل شحن التاجر",
                                partyName = state.trackedOrder.sellerAr,
                                originAr = matchedShipment?.pickupRegion ?: state.trackedOrder.sellerAr,
                                destAr = matchedShipment?.dropoffAddress ?: state.selectedRegion,
                                cargoSummary = state.trackedOrder.itemsSummaryAr,
                                weightLabel = state.trackedOrder.itemsCountLabel,
                                amountMad = state.trackedOrder.totalMad,
                                deliveryPin = state.trackedOrder.deliveryPin,
                            )
                            if (file == null) viewModel.showMessage("تعذر إنشاء وصل الشحن PDF")
                        },
                        onMessageDriver = { viewModel.navigateTo(FellahScreen.SUPPORT_CHAT) },
                        onViewFullRoute = { viewModel.openSheet(ActiveSheet.OrderFullRoute) },
                        onConfirmDelivery = {
                            viewModel.confirmOrderDelivered(state.trackedOrder.id)
                            ratingTarget = Triple(
                                state.trackedOrder.id,
                                state.trackedOrder.sellerAr.ifBlank { "تعاونية سوس الفلاحية" },
                                UserRole.FARMER,
                            )
                        },
                    )
                }

                FellahScreen.PROFILE -> {
                    val pendingApprovalsCount = state.adminPendingVerifications.count { it.status == VerificationStatus.PENDING } +
                        state.adminPendingWithdrawals.count { it.statusAr == "قيد التحويل" }
                    ProfileScreen(
                        userName = state.userName,
                        userEmail = state.userEmail,
                        userPhone = state.userPhone,
                        selectedRegion = state.selectedRegion,
                        selectedLanguage = state.selectedLanguage,
                        darkModeEnabled = state.darkModeEnabled,
                        instantNotifsEnabled = state.instantOrderNotifsEnabled,
                        productionModeOnly = state.productionModeOnly,
                        isAdminAccount = state.isAdminAccount,
                        isRoleLocked = state.isRoleLocked,
                        pendingApprovalsCount = pendingApprovalsCount,
                        followedSellers = state.followedSellers,
                        avatarUri = state.avatarUri,
                        onAvatarPicked = viewModel::setAvatarUri,
                        onNavigate = { viewModel.navigateTo(it) },
                        onSignOut = viewModel::signOut,
                        onOpenAccountCore = { tab -> viewModel.openSheet(ActiveSheet.AccountCore(tab)) },
                        onOpenAccountExtras = { tab -> viewModel.openSheet(ActiveSheet.AccountExtras(tab)) },
                        onLanguageSelected = viewModel::setLanguage,
                        onDarkModeChange = viewModel::setDarkMode,
                        onInstantNotifsChange = viewModel::setInstantOrderNotifs,
                        onProductionModeChange = viewModel::setProductionModeOnly,
                        onOpenAdminConsole = { viewModel.navigateTo(FellahScreen.ADMIN_DASHBOARD) },
                        onUnfollowSeller = viewModel::toggleFollowSeller,
                        onVisitSeller = { seller ->
                            viewModel.updateSearchQuery(seller)
                            viewModel.selectCategory("all", openCatalog = true)
                        },
                        supabaseConfigured = state.supabaseConfigured,
                        supabaseSyncing = state.supabaseSyncing,
                        supabaseStatusText = state.supabaseStatusText,
                        onSyncSupabase = { viewModel.syncFromSupabaseIfConfigured(showFeedback = true, context = context) },
                    )
                }

                FellahScreen.FARMER_DASHBOARD -> FarmerDashboardScreen(
                    products = state.products,
                    currentUserId = state.authUserId,
                    farmerName = state.userName,
                    farmerRegion = state.selectedRegion,
                    walletBalanceMad = state.effectiveFarmerWalletBalanceMad,
                    onBack = viewModel::navigateBack,
                    onAddCrop = { viewModel.navigateTo(FellahScreen.ADD_CROP) },
                    onOpenWallet = { viewModel.navigateTo(FellahScreen.FARMER_WALLET) },
                    onOpenReports = { viewModel.navigateTo(FellahScreen.SALES_REPORTS) },
                    onOpenWeather = { viewModel.navigateTo(FellahScreen.WEATHER) },
                    onOpenCropModal = { prod, tab -> viewModel.openSheet(ActiveSheet.FarmerCrop(prod, tab)) },
                )

                FellahScreen.ADD_CROP -> AddCropWizardScreen(
                    initialDraft = state.cropDraft,
                    isSignedIn = state.authUserId != null && !state.isOffline,
                    onDraftChanged = viewModel::saveCropDraft,
                    onBack = viewModel::navigateBack,
                    onPublish = { n, c, p, q, r -> viewModel.publishNewCrop(n, c, p, q, r) },
                    onOpenAddCropSheet = { draft, tab -> viewModel.openSheet(ActiveSheet.AddCrop(draft, tab)) },
                )

                FellahScreen.FARMER_WALLET -> FarmerWalletScreen(
                    balanceMad = state.effectiveFarmerWalletBalanceMad,
                    pendingMad = state.pendingBalanceMad,
                    transactions = state.visibleWalletTransactions,
                    onBack = viewModel::navigateBack,
                    onWithdraw = { amt -> viewModel.requestWithdrawal(amt) },
                    onOpenWithdrawSheet = { viewModel.openSheet(ActiveSheet.WalletWithdraw(WithdrawStateTab.FORM)) },
                )

                FellahScreen.SALES_REPORTS -> SalesReportsScreen(
                    selectedRange = state.selectedSalesRange,
                    onSelectRange = viewModel::setSalesRange,
                    onExport = { fmt -> viewModel.showMessage("تم تجهيز ومشاركة تقرير المبيعات بصيغة $fmt") },
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.WEATHER -> WeatherScreen(
                    selectedRegion = state.selectedRegion,
                    liveWeather = state.liveWeather,
                    isLoading = state.weatherLoading,
                    onRegionSelected = viewModel::setRegion,
                    onRefreshWeather = { viewModel.refreshWeather() },
                    onShowMessage = viewModel::showMessage,
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.SUPPORT_CHAT -> SupportChatScreen(
                    messages = state.chatMessages,
                    onSendMessage = viewModel::sendChatMessage,
                    onBack = viewModel::navigateBack,
                    onQuickAction = viewModel::showMessage,
                    onAttachClick = { viewModel.openSheet(ActiveSheet.AuthSupport(AuthSupportTab.ATTACH)) },
                    hasBottomNav = isTraderScreen || isTransporterScreen,
                )

                FellahScreen.WHOLESALER -> WholesalerScreen(
                    onBack = viewModel::navigateBack,
                    onOpenTender = { viewModel.navigateTo(FellahScreen.TENDER_DETAILS) },
                    onCreateRfq = { viewModel.navigateTo(FellahScreen.CREATE_RFQ) },
                    onOpenContract = { viewModel.navigateTo(FellahScreen.ESCROW_CONTRACT) },
                    selectedWarehouse = state.selectedWarehouseAr,
                    onOpenTenderMarket = { tab -> viewModel.openSheet(ActiveSheet.TenderMarket(tab)) },
                )

                FellahScreen.TENDER_DETAILS -> TenderDetailsScreen(
                    selectedBidId = state.selectedTenderBidId,
                    onBack = viewModel::navigateBack,
                    onAcceptBid = viewModel::acceptTenderBid,
                    onOpenContract = { viewModel.navigateTo(FellahScreen.ESCROW_CONTRACT) },
                    onOpenTenderMarket = { tab -> viewModel.openSheet(ActiveSheet.TenderMarket(tab)) },
                )

                FellahScreen.CREATE_RFQ -> CreateRfqScreen(
                    onBack = viewModel::navigateBack,
                    onSubmitRfq = viewModel::submitRfq,
                    onConfirmRfq = { draft -> viewModel.openSheet(ActiveSheet.NewTenderConfirm(draft)) },
                )

                FellahScreen.ESCROW_CONTRACT -> EscrowContractScreen(
                    contractSigned = state.contractSigned,
                    onBack = viewModel::navigateBack,
                    onSignContract = viewModel::signEscrowContract,
                    onRequestClauseEdit = { viewModel.openSheet(ActiveSheet.WholesaleEditClause) },
                )

                FellahScreen.ADMIN_LOGIN -> AdminLoginScreen(
                    isLoading = state.adminLoginLoading,
                    errorMessage = state.adminLoginError,
                    isSupabaseConfigured = state.supabaseConfigured,
                    lockoutSecondsLeft = state.adminLoginLockoutSecondsLeft,
                    onSubmit = viewModel::signInAsAdmin,
                    onClearError = viewModel::clearAdminLoginError,
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.ADMIN_DASHBOARD -> AdminDashboardScreen(
                    alertsCount = state.adminAlerts.count { !it.resolved },
                    pendingVerificationsCount = state.adminPendingVerifications.count { it.status == VerificationStatus.PENDING },
                    pendingWithdrawalsCount = state.adminPendingWithdrawals.count { it.statusAr == "قيد التحويل" },
                    verifications = state.adminPendingVerifications,
                    withdrawals = state.adminPendingWithdrawals,
                    disputes = state.escrowDisputes,
                    alerts = state.adminAlerts,
                    managedUsers = state.adminManagedUsers,
                    flashAuctions = state.flashAuctions,
                    products = state.products,
                    groupDeals = state.groupInputDeals,
                    contracts = state.preHarvestContracts,
                    machinery = state.machineryListings,
                    coldHubs = state.coldStorageHubs,
                    wholesalePrices = state.wholesalePrices,
                    featureFlags = state.adminFeatureFlags,
                    feeConfig = state.adminFeeConfig,
                    referralSummary = state.referralSummary,
                    auditLog = state.adminAuditLog,
                    callbacks = AdminCommandCallbacks(
                        onReviewVerification = viewModel::reviewVerificationAsAdmin,
                        onReviewWithdrawal = viewModel::reviewWithdrawalAsAdmin,
                        onResolveDispute = viewModel::resolveEscrowDisputeAsAdmin,
                        onResolveAlert = viewModel::resolveAlert,
                        onUpdateUserStatus = viewModel::updateAdminManagedUserStatus,
                        onToggleAuctionPaused = viewModel::toggleAuctionPaused,
                        onExtendAuction = { id -> viewModel.extendAuctionTime(id) },
                        onToggleAuctionClosed = viewModel::toggleAuctionClosed,
                        onToggleProductPaused = viewModel::toggleCropPaused,
                        onDeleteProduct = viewModel::deleteCrop,
                        onToggleGroupDealOpen = viewModel::toggleGroupDealOpen,
                        onUpdateContractStatus = viewModel::updateContractStatus,
                        onToggleMachineryAvailable = viewModel::toggleMachineryAvailable,
                        onToggleColdStorageActive = viewModel::toggleColdStorageHubActive,
                        onAddWholesalePrice = viewModel::adminAddWholesalePrice,
                        onUpdateFeatureFlags = viewModel::updateAdminFeatureFlags,
                        onUpdateFeeConfig = viewModel::updateAdminFeeConfig,
                    ),
                    onBack = viewModel::navigateBack,
                    onOpenGovernance = { viewModel.navigateTo(FellahScreen.ADMIN_GOVERNANCE) },
                    onOpenAdminModal = { tab -> viewModel.openSheet(ActiveSheet.AdminModals(tab)) },
                    onNotify = viewModel::showMessage,
                )

                FellahScreen.ADMIN_GOVERNANCE -> AdminGovernanceScreen(
                    alerts = state.adminAlerts,
                    verifications = state.adminPendingVerifications,
                    withdrawals = state.adminPendingWithdrawals,
                    disputes = state.escrowDisputes,
                    onResolveAlert = viewModel::resolveAlert,
                    onReviewVerification = viewModel::reviewVerificationAsAdmin,
                    onReviewWithdrawal = viewModel::reviewWithdrawalAsAdmin,
                    onResolveDispute = viewModel::resolveEscrowDisputeAsAdmin,
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.WHOLESALE_PRICES -> if (!state.adminFeatureFlags.wholesalePricesEnabled && !state.isAdminAccount) {
                    FeaturePausedScreen("أسعار أسواق الجملة", onBack = viewModel::navigateBack)
                } else WholesalePricesScreen(
                    prices = state.wholesalePrices,
                    myProducts = if (state.authUserId != null) {
                        state.products.filter { it.sellerId == state.authUserId }
                    } else state.products,
                    onBack = viewModel::navigateBack,
                    onRefresh = viewModel::refreshWholesalePrices,
                )

                FellahScreen.COLD_STORAGE -> if (!state.adminFeatureFlags.coldStorageEnabled && !state.isAdminAccount) {
                    FeaturePausedScreen("التبريد والتلفيف", onBack = viewModel::navigateBack)
                } else ColdStorageScreen(
                    hubs = state.coldStorageHubs,
                    bookings = state.coldStorageBookings,
                    onBookStorage = viewModel::bookColdStorage,
                    onBack = viewModel::navigateBack,
                    onShowMessage = viewModel::showMessage,
                )

                FellahScreen.DISPUTES -> EscrowDisputeScreen(
                    disputes = state.escrowDisputes,
                    defaultOrderId = state.trackedOrder.id.ifBlank { "FM-2041" },
                    defaultCounterpartName = state.trackedOrder.sellerAr.ifBlank { "الطرف الثاني في المعاملة" },
                    defaultAmountMad = state.trackedOrder.totalMad.takeIf { it > 0.0 } ?: 1250.0,
                    onCreateDispute = { orderId, counterpart, reason, desc, amountMad, photoUri ->
                        viewModel.createEscrowDispute(
                            orderId = orderId,
                            counterpart = counterpart,
                            reason = reason,
                            description = desc,
                            amountMad = amountMad,
                            photoUri = photoUri,
                            context = context,
                        )
                    },
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.LEGAL_CNDP -> LegalCndpScreen(
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.GROUP_INPUT_BUY -> if (!state.adminFeatureFlags.groupInputBuyEnabled && !state.isAdminAccount) {
                    FeaturePausedScreen("الشراء الجماعي للمدخلات", onBack = viewModel::navigateBack)
                } else GroupInputBuyScreen(
                    deals = state.groupInputDeals,
                    onJoinDeal = viewModel::joinGroupInputDeal,
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.PRE_HARVEST_CONTRACTS -> if (!state.adminFeatureFlags.preHarvestContractsEnabled && !state.isAdminAccount) {
                    FeaturePausedScreen("العقود الموسمية", onBack = viewModel::navigateBack)
                } else PreHarvestContractsScreen(
                    contracts = state.preHarvestContracts,
                    userName = state.userName,
                    defaultRegion = state.selectedRegion,
                    onCreateContract = viewModel::createPreHarvestContract,
                    onUpdateStatus = viewModel::updateContractStatus,
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.MACHINERY_RENTAL -> if (!state.adminFeatureFlags.machineryRentalEnabled && !state.isAdminAccount) {
                    FeaturePausedScreen("كراء الآليات الفلاحية", onBack = viewModel::navigateBack)
                } else MachineryRentalScreen(
                    listings = state.machineryListings,
                    bookings = state.machineryBookings,
                    onBookMachinery = viewModel::bookMachinery,
                    onBack = viewModel::navigateBack,
                    onShowMessage = viewModel::showMessage,
                )

                FellahScreen.QR_PASSPORT -> if (!state.adminFeatureFlags.qrPassportEnabled && !state.isAdminAccount) {
                    FeaturePausedScreen("بطاقة التتبع QR وONSSA", onBack = viewModel::navigateBack)
                } else QrPassportScreen(
                    products = state.products,
                    farmerRegion = state.selectedRegion,
                    farmerName = state.userName,
                    onBack = viewModel::navigateBack,
                    onShowMessage = viewModel::showMessage,
                )

                FellahScreen.FLASH_AUCTIONS -> if (!state.adminFeatureFlags.flashAuctionsEnabled && !state.isAdminAccount) {
                    FeaturePausedScreen("المزاد اليومي السريع", onBack = viewModel::navigateBack)
                } else FlashAuctionsScreen(
                    auctions = state.flashAuctions,
                    defaultRegion = state.selectedRegion,
                    onPlaceBid = viewModel::placeAuctionBid,
                    onCreateAuction = viewModel::createFlashAuction,
                    onBack = viewModel::navigateBack,
                    onShowMessage = viewModel::showMessage,
                )

                FellahScreen.REFERRAL_LOYALTY -> if (!state.adminFeatureFlags.referralProgramEnabled && !state.isAdminAccount) {
                    FeaturePausedScreen("برنامج الولاء والإحالة", onBack = viewModel::navigateBack)
                } else ReferralLoyaltyScreen(
                    summary = state.referralSummary,
                    onRedeemCode = viewModel::redeemReferralCode,
                    onBack = viewModel::navigateBack,
                    onShowMessage = viewModel::showMessage,
                )

                FellahScreen.ANNUAL_STATEMENT -> AnnualStatementScreen(
                    cooperativeName = state.userName.ifBlank { "تعاونية فلاح ماركت" },
                    lines = state.annualProfitLines,
                    onBack = viewModel::navigateBack,
                    onShowMessage = viewModel::showMessage,
                )
            }
        }
    }
}
