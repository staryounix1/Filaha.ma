package com.example

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.model.FellahScreen
import com.example.state.FellahViewModel
import com.example.ui.screens.AdminCommandCenterScreen
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.theme.FellahMarketTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminCommandCenterRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun commandCenter_displaysExactSpecContentAndFiltersByPlatform() {
        composeTestRule.setContent {
            FellahMarketTheme {
                AdminCommandCenterScreen(
                    onBack = {},
                    onOpenGovernance = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Top Header & KPI Strip
        composeTestRule.onNodeWithText("فلاح ماركت").assertIsDisplayed()
        composeTestRule.onNodeWithText("مركز القيادة الموحد").assertIsDisplayed()
        composeTestRule.onNodeWithText("148,500 د.م").assertIsDisplayed()
        composeTestRule.onNodeWithText("64 نشط").assertIsDisplayed()
        composeTestRule.onNodeWithText("18 شاحنة").assertExists()
        composeTestRule.onNodeWithText("7 ملفات").assertExists()

        // Switch platform to Farmer -> only #ORD-8842 remains
        composeTestRule.onNodeWithTag("command_platform_farmer")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("command_center_list")
            .performScrollToNode(hasTestTag("command_filter_label"))
        composeTestRule.onNodeWithTag("command_filter_label").assertTextEquals("منصة الفلاح")
        composeTestRule.onNodeWithTag("command_center_list")
            .performScrollToNode(hasTestTag("command_op_#ORD-8842"))
        composeTestRule.onNodeWithTag("command_op_#ORD-8842").assertExists()
        composeTestRule.onNodeWithTag("command_op_#RFQ-3019").assertDoesNotExist()
        composeTestRule.onNodeWithTag("command_op_#TRP-9041").assertDoesNotExist()
    }

    @Test
    fun commandCenter_searchFiltersAndExportModalOpensAndCloses() {
        composeTestRule.setContent {
            FellahMarketTheme {
                AdminCommandCenterScreen(
                    onBack = {},
                    onOpenGovernance = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Search filters operations feed
        composeTestRule.onNodeWithTag("command_search_input").performTextInput("RFQ-3019")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("command_center_list")
            .performScrollToNode(hasTestTag("command_op_#RFQ-3019"))
        composeTestRule.onNodeWithTag("command_op_#RFQ-3019").assertExists()
        composeTestRule.onNodeWithTag("command_op_#ORD-8842").assertDoesNotExist()

        // Open export modal and verify exact PDF/CSV buttons
        composeTestRule.onNodeWithTag("command_export_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("command_export_modal").assertIsDisplayed()
        composeTestRule.onNodeWithText("تصدير التقرير الشامل").assertIsDisplayed()
        composeTestRule.onNodeWithTag("command_export_pdf_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("command_export_csv_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("command_export_close_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("command_export_modal").assertDoesNotExist()
    }

    @Test
    fun commandCenter_verificationQueueApproveAndReviewWork() {
        var governanceOpened = false
        var approvedNotified = false

        composeTestRule.setContent {
            FellahMarketTheme {
                AdminCommandCenterScreen(
                    onBack = {},
                    onOpenGovernance = { governanceOpened = true },
                    onNotify = { if (it.contains("تادلة")) approvedNotified = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("command_center_list")
            .performScrollToNode(hasTestTag("command_review_queue_button"))
        composeTestRule.onNodeWithTag("command_review_queue_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertTrue(governanceOpened)

        composeTestRule.onNodeWithTag("command_approve_tadla_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertTrue(approvedNotified)
        composeTestRule.onNodeWithText("تم الاعتماد").assertExists()
    }

    @Test
    fun adminLoginScreen_validatesInputShowsErrorsAndSubmits() {
        var submittedEmail = ""
        var submittedPassword = ""
        composeTestRule.setContent {
            FellahMarketTheme {
                AdminLoginScreen(
                    isLoading = false,
                    errorMessage = "هذا الحساب لا يملك صلاحيات الإدارة.",
                    isSupabaseConfigured = true,
                    lockoutSecondsLeft = 0,
                    onSubmit = { e, p ->
                        submittedEmail = e
                        submittedPassword = p
                    },
                    onClearError = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_login_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_login_error_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_login_submit_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("admin_login_email_input").performTextInput("admin@fellah.ma")
        composeTestRule.onNodeWithTag("admin_login_password_input").performTextInput("secret123")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_login_submit_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("admin_login_submit_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()

        assertEquals("admin@fellah.ma", submittedEmail)
        assertEquals("secret123", submittedPassword)
    }

    @Test
    fun viewModel_openAdminLoginNavigatesAndVolumeHoldConstantIs5Seconds() {
        assertEquals(5_000L, MainActivity.ADMIN_LOGIN_HOLD_MS)
        val vm = FellahViewModel()
        val initialScreen = vm.uiState.value.currentScreen
        vm.openAdminLogin()
        assertEquals(FellahScreen.ADMIN_LOGIN, vm.uiState.value.currentScreen)
        val stackSize = vm.uiState.value.backStack.size
        // Calling again while already on ADMIN_LOGIN must not push duplicate
        vm.openAdminLogin()
        assertEquals(stackSize, vm.uiState.value.backStack.size)
        vm.navigateBack()
        assertEquals(initialScreen, vm.uiState.value.currentScreen)
    }

    @Test
    fun viewModel_adminControlsBanFlagsAuctionsAndAuditLogWork() {
        val vm = FellahViewModel()

        // Ban a user with reason and confirm audit log records it
        val user = vm.uiState.value.adminManagedUsers.first()
        val beforeAuditCount = vm.uiState.value.adminAuditLog.size
        vm.updateAdminManagedUserStatus(
            user.id,
            com.example.model.AdminUserAccountStatus.BANNED,
            "احتيال مالي",
        )
        val bannedUser = vm.uiState.value.adminManagedUsers.first { it.id == user.id }
        assertEquals(com.example.model.AdminUserAccountStatus.BANNED, bannedUser.status)
        assertEquals("احتيال مالي", bannedUser.statusReasonAr)
        assertEquals(beforeAuditCount + 1, vm.uiState.value.adminAuditLog.size)

        // Reactivate clears reason
        vm.updateAdminManagedUserStatus(
            user.id,
            com.example.model.AdminUserAccountStatus.ACTIVE,
            "تم التحقق",
        )
        assertEquals(
            com.example.model.AdminUserAccountStatus.ACTIVE,
            vm.uiState.value.adminManagedUsers.first { it.id == user.id }.status,
        )

        // Flash auction pause / extend / close
        val auc = vm.uiState.value.flashAuctions.first()
        val initialMinutes = auc.minutesRemaining
        vm.toggleAuctionPaused(auc.id)
        assertTrue(vm.uiState.value.flashAuctions.first { it.id == auc.id }.isPaused)
        vm.extendAuctionTime(auc.id, 120)
        assertEquals(initialMinutes + 120, vm.uiState.value.flashAuctions.first { it.id == auc.id }.minutesRemaining)
        vm.toggleAuctionClosed(auc.id)
        assertTrue(vm.uiState.value.flashAuctions.first { it.id == auc.id }.isClosed)

        // Group input deal / machinery / cold storage toggles
        val dealId = vm.uiState.value.groupInputDeals.first().id
        vm.toggleGroupDealOpen(dealId)
        assertTrue(!vm.uiState.value.groupInputDeals.first { it.id == dealId }.isOpen)

        val machId = vm.uiState.value.machineryListings.first().id
        vm.toggleMachineryAvailable(machId)
        assertTrue(!vm.uiState.value.machineryListings.first { it.id == machId }.available)

        val hubId = vm.uiState.value.coldStorageHubs.first().id
        vm.toggleColdStorageHubActive(hubId)
        assertTrue(!vm.uiState.value.coldStorageHubs.first { it.id == hubId }.isActive)

        // Wholesale price index update
        val beforeWp = vm.uiState.value.wholesalePrices.size
        vm.adminAddWholesalePrice(com.example.model.WholesaleMarketCity.CASABLANCA, "بصل أحمر", 4.5)
        assertEquals(beforeWp + 1, vm.uiState.value.wholesalePrices.size)

        // Feature flags toggle
        vm.updateAdminFeatureFlags({ it.copy(maintenanceModeEnabled = true) }, "وضع الصيانة العام", true)
        assertTrue(vm.uiState.value.adminFeatureFlags.maintenanceModeEnabled)

        // Fee config update
        vm.updateAdminFeeConfig(com.example.model.AdminFeeConfig(commissionPct = 4.0, transportBaseFeeMad = 300.0, escrowHoldHours = 72, referralDiscountPct = 10))
        assertEquals(4.0, vm.uiState.value.adminFeeConfig.commissionPct, 0.01)
        assertEquals(72, vm.uiState.value.adminFeeConfig.escrowHoldHours)
    }

    @Test
    fun moroccanRegions_coversAllTwelveAndMatchesVariants() {
        val regions = com.example.model.MoroccanRegions.allTwelve
        assertEquals(12, regions.size)
        assertTrue(com.example.model.MoroccanRegions.matches("جهة سوس ماسة - تارودانت", "سوس ماسة"))
        assertTrue(com.example.model.MoroccanRegions.matches("الداخلة", "الداخلة - وادي الذهب"))
        assertTrue(com.example.model.MoroccanRegions.matches("بساتين بركان، الجهة الشرقية", "الجهة الشرقية"))
        assertTrue(com.example.model.MoroccanRegions.matches("أي مكان", com.example.model.MoroccanRegions.ALL))
        assertTrue(!com.example.model.MoroccanRegions.matches("سوس ماسة", "طنجة - تطوان - الحسيمة"))
    }

    @Test
    fun viewModel_enforcesFeatureFlagsAndClosedEntityGuards() {
        val vm = FellahViewModel()

        // Closed group input deal rejects new pledge
        val deal = vm.uiState.value.groupInputDeals.first()
        val initialPledged = deal.pledgedQty
        vm.toggleGroupDealOpen(deal.id)
        vm.joinGroupInputDeal(deal.id, 10)
        assertEquals(initialPledged, vm.uiState.value.groupInputDeals.first { it.id == deal.id }.pledgedQty)

        // Re-open deal, then disable feature flag globally -> rejects pledge
        vm.toggleGroupDealOpen(deal.id)
        vm.updateAdminFeatureFlags({ it.copy(groupInputBuyEnabled = false) }, "الشراء الجماعي", false)
        vm.joinGroupInputDeal(deal.id, 10)
        assertEquals(initialPledged, vm.uiState.value.groupInputDeals.first { it.id == deal.id }.pledgedQty)

        // Unavailable machinery rejects booking
        val mach = vm.uiState.value.machineryListings.first()
        vm.toggleMachineryAvailable(mach.id)
        val initialBookings = vm.uiState.value.machineryBookings.size
        vm.bookMachinery(mach.copy(available = false), byHectare = false, qty = 2, dateLabel = "غداً")
        assertEquals(initialBookings, vm.uiState.value.machineryBookings.size)
    }

    @Test
    fun guardScreens_renderMaintenancePausedAndRestrictedStates() {
        var retried = false
        composeTestRule.setContent {
            FellahMarketTheme {
                com.example.ui.screens.PlatformMaintenanceScreen(onRetrySync = { retried = true })
            }
        }
        composeTestRule.onNodeWithTag("maintenance_retry_button").performClick()
        assertTrue(retried)
    }

    @Test
    fun featurePausedScreen_rendersAndTriggersBack() {
        var backed = false
        composeTestRule.setContent {
            FellahMarketTheme {
                com.example.ui.screens.FeaturePausedScreen(
                    featureTitleAr = "المزاد اليومي السريع",
                    onBack = { backed = true },
                )
            }
        }
        composeTestRule.onNodeWithTag("feature_paused_back_button").performClick()
        assertTrue(backed)
    }
}

