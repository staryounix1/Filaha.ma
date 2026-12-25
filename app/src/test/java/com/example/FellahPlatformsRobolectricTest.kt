package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.example.data.FellahOfflineCache
import com.example.data.QueuedOfflineAction
import com.example.model.FarmerOrderStage
import com.example.model.FellahScreen
import com.example.model.OrderStatus
import com.example.model.PriceOfferStatus
import com.example.model.TransporterTripStatus
import com.example.model.UserRole
import com.example.model.VerificationStatus
import com.example.state.FellahViewModel
import com.example.ui.theme.FellahMarketTheme
import com.example.util.MoroccanLogisticsCalculator
import com.example.util.formatMoroccanWhatsAppNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FellahPlatformsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `farmer platform isolates navigation tabs and switches to orders`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.FARMER)
        viewModel.switchTab(FellahScreen.FARMER_HOME)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("farmer_nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("farmer_nav_crops").assertIsDisplayed()
        composeRule.onNodeWithTag("farmer_nav_orders").assertIsDisplayed()
        composeRule.onNodeWithTag("farmer_nav_wallet").assertIsDisplayed()
        composeRule.onNodeWithTag("farmer_nav_account").assertIsDisplayed()

        assertEquals(0, composeRule.onAllNodesWithTag("trader_nav_home").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("transporter_nav_requests").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("farmer_nav_orders").performClick()
        composeRule.waitForIdle()
        assertEquals(FellahScreen.FARMER_ORDERS, viewModel.uiState.value.currentScreen)
    }

    @Test
    fun `trader platform isolates navigation tabs and renders openstreetmap tracking`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.TRADER)
        viewModel.switchTab(FellahScreen.HOME)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("trader_nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("trader_nav_wholesale").assertIsDisplayed()
        composeRule.onNodeWithTag("trader_nav_cart").assertIsDisplayed()
        composeRule.onNodeWithTag("trader_nav_orders").assertIsDisplayed()
        composeRule.onNodeWithTag("trader_nav_profile").assertIsDisplayed()

        assertEquals(0, composeRule.onAllNodesWithTag("farmer_nav_home").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("transporter_nav_requests").fetchSemanticsNodes().size)

        composeRule.runOnIdle {
            viewModel.navigateTo(FellahScreen.ORDER_TRACKING)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("order_tracking_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("osm_live_map").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_full_route_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `transporter platform isolates tabs and renders live map with coarse gps button`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.TRANSPORTER)
        viewModel.switchTab(FellahScreen.TRANSPORTER_HOME)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("transporter_nav_requests").assertIsDisplayed()
        composeRule.onNodeWithTag("transporter_nav_trips").assertIsDisplayed()
        composeRule.onNodeWithTag("transporter_nav_map").assertIsDisplayed()
        composeRule.onNodeWithTag("transporter_nav_wallet").assertIsDisplayed()
        composeRule.onNodeWithTag("transporter_nav_account").assertIsDisplayed()

        assertEquals(0, composeRule.onAllNodesWithTag("farmer_nav_home").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("trader_nav_home").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("transporter_nav_map").performClick()
        composeRule.waitForIdle()
        assertEquals(FellahScreen.TRANSPORTER_MAP, viewModel.uiState.value.currentScreen)
        composeRule.onNodeWithTag("transporter_live_map_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("osm_live_map").assertIsDisplayed()
        composeRule.onNodeWithTag("transporter_live_map_screen")
            .performScrollToNode(hasTestTag("broadcast_real_gps_button"))
        composeRule.onNodeWithTag("broadcast_real_gps_button").assertIsDisplayed()
    }

    @Test
    fun `end to end trader farmer transporter cycle updates orders shipments and wallet`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)

        // 1. Trader places an order from initial cart
        viewModel.setRole(UserRole.TRADER)
        viewModel.placeOrder(paymentLabel = "الدفع نقدًا عند الاستلام (COD)", addressOverride = "مخزن برشيد المركزي")
        val createdOrder = viewModel.uiState.value.orders.first()
        assertEquals(OrderStatus.PROCESSING, createdOrder.status)

        // 2. Farmer receives incoming order, accepts, and requests transport
        viewModel.setRole(UserRole.FARMER)
        val incoming = viewModel.uiState.value.incomingOrders.firstOrNull { it.id == createdOrder.id }
        assertNotNull("Expected Trader order to appear in Farmer incomingOrders", incoming)
        viewModel.acceptIncomingOrder(createdOrder.id)
        assertEquals(
            FarmerOrderStage.PREPARING,
            viewModel.uiState.value.incomingOrders.first { it.id == createdOrder.id }.stage,
        )

        viewModel.requestTransportForOrder(viewModel.uiState.value.incomingOrders.first { it.id == createdOrder.id }, 450.0)
        assertEquals(
            FarmerOrderStage.WAITING_TRANSPORT,
            viewModel.uiState.value.incomingOrders.first { it.id == createdOrder.id }.stage,
        )

        // 3. Transporter accepts the new shipment job and executes 5 steps + POD
        viewModel.setRole(UserRole.TRANSPORTER)
        val job = viewModel.uiState.value.transporterJobs.firstOrNull { it.orderId == createdOrder.id }
        assertNotNull("Expected Farmer transport request to appear in Transporter jobs", job)
        val jobId = job!!.id

        val initialBalance = viewModel.uiState.value.transporterWalletBalanceMad
        val initialPending = viewModel.uiState.value.transporterPendingBalanceMad

        viewModel.acceptTransporterTask(jobId, openTripsAfter = false)
        assertEquals(TransporterTripStatus.BOOKED, viewModel.uiState.value.transporterJobs.first { it.id == jobId }.status)
        assertEquals(initialPending + 450.0, viewModel.uiState.value.transporterPendingBalanceMad, 0.01)

        viewModel.startBookedTrip(jobId) // step 1
        assertEquals(1, viewModel.uiState.value.transporterJobs.first { it.id == jobId }.executionStep)

        viewModel.advanceTripExecutionStep(jobId) // step 2
        viewModel.advanceTripExecutionStep(jobId) // step 3 (in transit)
        viewModel.advanceTripExecutionStep(jobId) // step 4 (arrived)
        assertEquals(4, viewModel.uiState.value.transporterJobs.first { it.id == jobId }.executionStep)

        viewModel.updateLiveTruckCoordinates(jobId, 32.1234, -8.5678)
        val updatedShipment = viewModel.uiState.value.shipments.first { it.orderId == createdOrder.id }
        assertEquals(32.1234, updatedShipment.currentLat ?: 0.0, 0.0001)
        assertEquals(-8.5678, updatedShipment.currentLng ?: 0.0, 0.0001)

        val initialFarmerBalance = viewModel.uiState.value.walletBalanceMad
        val expectedPin = createdOrder.deliveryPin
        assertNotNull("Expected dynamic 4-digit delivery PIN on order", expectedPin)
        assertEquals(4, expectedPin!!.length)

        // Short POD code or wrong 4-digit PIN should fail validation
        viewModel.submitTransporterPod(jobId, "12", "رشيد بنعلي", "تجربة", null, null)
        assertEquals(initialBalance, viewModel.uiState.value.transporterWalletBalanceMad, 0.01)

        val wrongPin = if (expectedPin == "0000") "9999" else "0000"
        viewModel.submitTransporterPod(jobId, wrongPin, "رشيد بنعلي", "تجربة", null, null)
        assertEquals(initialBalance, viewModel.uiState.value.transporterWalletBalanceMad, 0.01)
        assertEquals(TransporterTripStatus.IN_TRANSIT, viewModel.uiState.value.transporterJobs.first { it.id == jobId }.status)

        // Valid dynamic 4-digit PIN completes trip, updates Trader & Farmer orders, and splits escrow payout
        viewModel.submitTransporterPod(jobId, expectedPin, "رشيد بنعلي", "الحمولة سليمة", null, "https://example.com/pod.jpg")
        val completedJob = viewModel.uiState.value.transporterJobs.first { it.id == jobId }
        assertEquals(TransporterTripStatus.COMPLETED, completedJob.status)
        assertEquals(5, completedJob.executionStep)
        assertEquals(initialBalance + 450.0, viewModel.uiState.value.transporterWalletBalanceMad, 0.01)
        assertEquals(initialPending, viewModel.uiState.value.transporterPendingBalanceMad, 0.01)

        val expectedNetFarmer = ((createdOrder.totalMad * 0.95) - 450.0).coerceAtLeast(0.0)
        assertEquals(initialFarmerBalance + expectedNetFarmer, viewModel.uiState.value.walletBalanceMad, 0.05)

        assertEquals(OrderStatus.COMPLETED, viewModel.uiState.value.orders.first { it.id == createdOrder.id }.status)
        assertEquals(FarmerOrderStage.COMPLETED, viewModel.uiState.value.incomingOrders.first { it.id == createdOrder.id }.stage)
        assertEquals("DELIVERED", viewModel.uiState.value.shipments.first { it.orderId == createdOrder.id }.status)
    }

    @Test
    fun `transporter withdrawal enforces minimum 100 mad and available balance`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        val startBalance = viewModel.uiState.value.transporterWalletBalanceMad

        assertFalse(viewModel.requestTransporterWithdrawal(50.0))
        assertEquals(startBalance, viewModel.uiState.value.transporterWalletBalanceMad, 0.01)

        assertFalse(viewModel.requestTransporterWithdrawal(startBalance + 500.0))
        assertEquals(startBalance, viewModel.uiState.value.transporterWalletBalanceMad, 0.01)

        assertTrue(viewModel.requestTransporterWithdrawal(500.0))
        assertEquals(startBalance - 500.0, viewModel.uiState.value.transporterWalletBalanceMad, 0.01)
    }

    @Test
    fun `moroccan logistics calculator estimates realistic distance and auto fills freight`() {
        val soussToCasa = MoroccanLogisticsCalculator.estimateMoroccanFreight(
            originText = "سوس ماسة",
            destText = "الدار البيضاء",
            weightKg = 1200,
            requiresCooling = true,
        )
        val meknesToRabat = MoroccanLogisticsCalculator.estimateMoroccanFreight(
            originText = "مكناس",
            destText = "الرباط",
            weightKg = 500,
            requiresCooling = false,
        )

        assertTrue("Expected Souss->Casa road distance between 400 and 600 km", soussToCasa.distanceKm in 400..600)
        assertTrue("Long refrigerated haul should cost more than short standard haul", soussToCasa.suggestedFeeMad > meknesToRabat.suggestedFeeMad)

        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.TRADER)
        viewModel.placeOrder(paymentLabel = "الدفع نقدًا", addressOverride = "الدار البيضاء")
        val order = viewModel.uiState.value.orders.first()
        viewModel.setRole(UserRole.FARMER)
        viewModel.acceptIncomingOrder(order.id)
        val farmerOrder = viewModel.uiState.value.incomingOrders.first { it.id == order.id }

        viewModel.requestTransportForOrder(farmerOrder, feeMad = null)
        val createdJob = viewModel.uiState.value.transporterJobs.first { it.orderId == order.id }
        assertTrue(createdJob.distanceKm > 0)
        assertTrue(createdJob.feeMad >= 150.0)
    }

    @Test
    fun `verification submission moves status to pending and prepends record`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)

        viewModel.submitVerificationDocument(
            role = UserRole.FARMER,
            docTypeAr = "شهادة ONSSA",
            docNumber = "MA-4491",
            localUri = "content://cert.jpg",
            context = null,
        )

        val state = viewModel.uiState.value
        assertEquals(VerificationStatus.PENDING, state.verificationStatus)
        assertTrue(state.verificationSubmissions.isNotEmpty())
        assertEquals("MA-4491", state.verificationSubmissions.first().docNumber)
        assertEquals("شهادة ONSSA", state.verificationSubmissions.first().docTypeAr)
    }

    @Test
    fun `production mode hides sample seed items while keeping newly placed real records`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)

        assertTrue(viewModel.uiState.value.visibleOrders.isNotEmpty())
        assertTrue(viewModel.uiState.value.visibleTransporterJobs.isNotEmpty())

        viewModel.setProductionModeOnly(true)
        assertTrue(viewModel.uiState.value.visibleOrders.isEmpty())
        assertTrue(viewModel.uiState.value.visibleIncomingOrders.isEmpty())
        assertTrue(viewModel.uiState.value.visibleTransporterJobs.isEmpty())
        assertTrue(viewModel.uiState.value.visibleWalletTransactions.isEmpty())

        viewModel.setRole(UserRole.TRADER)
        viewModel.placeOrder(paymentLabel = "التحويل البنكي", addressOverride = "الرباط")
        assertEquals(1, viewModel.uiState.value.visibleOrders.size)
        assertEquals(1, viewModel.uiState.value.visibleIncomingOrders.size)
    }

    @Test
    fun `offline outbox queue persists actions deduplicates and clears items`() {
        val context = RuntimeEnvironment.getApplication()
        val cache = FellahOfflineCache(context)
        cache.saveOutbox(emptyList())

        cache.enqueueOutbox(
            QueuedOfflineAction(id = "gps_ship1_1", type = "LIVE_GPS", payloadJson = "{\"lat\":31.0}"),
            dedupKeyPrefix = "gps_ship1_",
        )
        cache.enqueueOutbox(
            QueuedOfflineAction(id = "gps_ship1_2", type = "LIVE_GPS", payloadJson = "{\"lat\":31.5}"),
            dedupKeyPrefix = "gps_ship1_",
        )
        cache.enqueueOutbox(
            QueuedOfflineAction(id = "order_acc_1", type = "ACCEPT_ORDER", payloadJson = "{\"orderId\":\"o1\"}"),
        )

        val loaded = cache.loadOutbox()
        assertEquals(2, loaded.size)
        assertEquals("gps_ship1_2", loaded.first().id)

        val remaining = cache.removeOutboxItem("gps_ship1_2")
        assertEquals(1, remaining.size)
        assertEquals("order_acc_1", remaining.first().id)
    }

    @Test
    fun `duplicate crop prefills wizard draft and navigates to add crop`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.FARMER)
        val sourceProduct = viewModel.uiState.value.products.first()

        viewModel.duplicateCropToWizard(sourceProduct)
        val state = viewModel.uiState.value
        assertEquals(FellahScreen.ADD_CROP, state.currentScreen)
        assertTrue(state.cropDraft.name.contains(sourceProduct.nameAr))
        assertEquals(sourceProduct.priceMad, state.cropDraft.priceMad, 0.01)
        assertEquals(sourceProduct.unitAr, state.cropDraft.unitAr)
    }

    @Test
    fun `admin governance approves verification and bank withdrawal requests`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.navigateTo(FellahScreen.ADMIN_GOVERNANCE)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_governance_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_approve_verif_ver_demo_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(
            VerificationStatus.VERIFIED,
            viewModel.uiState.value.adminPendingVerifications.first { it.id == "ver_demo_1" }.status,
        )

        composeRule.mainClock.advanceTimeBy(4500)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_tab_withdrawals").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_governance_screen").performScrollToNode(hasTestTag("admin_approve_withdraw_wd_demo_1"))
        composeRule.onNodeWithTag("admin_approve_withdraw_wd_demo_1").performClick()
        composeRule.waitForIdle()
        assertEquals(
            "مكتملة",
            viewModel.uiState.value.adminPendingWithdrawals.first { it.id == "wd_demo_1" }.statusAr,
        )
    }

    @Test
    fun `whatsapp number formatter normalizes moroccan numbers to international 212 prefix`() {
        assertEquals("212661208419", formatMoroccanWhatsAppNumber("0661208419"))
        assertEquals("212612345678", formatMoroccanWhatsAppNumber("+212 6 12 34 56 78"))
        assertEquals("212661208419", formatMoroccanWhatsAppNumber("661208419"))
    }

    @Test
    fun `farmer account messaging button opens dedicated chat screen sends text and accepts price offer`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.FARMER)
        viewModel.switchTab(FellahScreen.FARMER_ACCOUNT)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("farmer_account_screen")
            .performScrollToNode(hasTestTag("farmer_account_messages_button"))
        composeRule.onNodeWithTag("farmer_account_messages_button").performClick()
        composeRule.waitForIdle()

        assertEquals(FellahScreen.FARMER_CHAT, viewModel.uiState.value.currentScreen)
        composeRule.onNodeWithTag("fellah_chat_screen").assertIsDisplayed()

        // Accept initial pending offer dm_2 in thread_trader_1
        composeRule.onNodeWithTag("chat_messages_list")
            .performScrollToNode(hasTestTag("chat_accept_offer_dm_2"))
        composeRule.onNodeWithTag("chat_accept_offer_dm_2").performClick()
        composeRule.waitForIdle()
        assertEquals(
            PriceOfferStatus.ACCEPTED,
            viewModel.uiState.value.directMessages.first { it.id == "dm_2" }.offerStatus,
        )

        // Dismiss snackbar from offer acceptance before typing in the bottom composer
        composeRule.mainClock.advanceTimeBy(4500)
        composeRule.waitForIdle()

        // Send a direct reply text
        val beforeCount = viewModel.uiState.value.directMessages.size
        composeRule.onNodeWithTag("chat_message_input").performTextReplacement("السلعة واجدة فالمزرعة وغادي نصيفطها اليوم")
        composeRule.onNodeWithTag("chat_send_button").performClick()
        composeRule.waitForIdle()

        assertEquals(beforeCount + 1, viewModel.uiState.value.directMessages.size)
        assertTrue(viewModel.uiState.value.directMessages.last().text.contains("السلعة واجدة"))
    }

    @Test
    fun `trader proposes price offer from product details into direct chat screen`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.TRADER)
        val targetProduct = viewModel.uiState.value.products.first()
        viewModel.openProduct(targetProduct)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("product_negotiate_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("product_offer_price_input").performTextReplacement("4.25")
        composeRule.onNodeWithTag("product_offer_qty_input").performTextReplacement("300")
        composeRule.onNodeWithTag("product_submit_offer_button").performClick()
        composeRule.waitForIdle()

        assertEquals(FellahScreen.FARMER_CHAT, viewModel.uiState.value.currentScreen)
        val offerMsg = viewModel.uiState.value.directMessages.last()
        assertEquals(4.25, offerMsg.offerPriceMad ?: 0.0, 0.01)
        assertEquals(300, offerMsg.offerQty)
        assertEquals(PriceOfferStatus.PENDING, offerMsg.offerStatus)
    }

    @Test
    fun `scale weight crates consolidated load and cashplus withdrawal update domain state`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.TRADER)
        viewModel.placeOrder(paymentLabel = "الدفع نقدًا عند الاستلام (COD)", addressOverride = "الدار البيضاء")
        val order = viewModel.uiState.value.orders.first()

        viewModel.setRole(UserRole.FARMER)
        viewModel.acceptIncomingOrder(order.id)
        viewModel.updateIncomingOrderWeight(order.id, actualWeightKg = 1180, cratesCount = 42)
        val weighed = viewModel.uiState.value.incomingOrders.first { it.id == order.id }
        assertEquals(1180, weighed.actualWeightKg)
        assertEquals(42, weighed.cratesCount)

        viewModel.requestTransportForOrder(weighed, feeMad = 650.0, isConsolidatedLoad = true)
        val job = viewModel.uiState.value.transporterJobs.first { it.orderId == order.id }
        assertTrue(job.isConsolidatedLoad)
        assertEquals(1180, job.actualWeightKg)
        assertEquals(42, job.cratesDelivered)

        // Farmer CashPlus withdrawal records agency label & CIN
        val farmerBefore = viewModel.uiState.value.walletBalanceMad
        viewModel.requestWithdrawal(1000.0, methodLabel = "كاش بلوس (CashPlus)", destinationRef = "CIN: BK449120")
        assertEquals(farmerBefore - 1000.0, viewModel.uiState.value.walletBalanceMad, 0.01)
        assertTrue(viewModel.uiState.value.walletTransactions.first().titleAr.contains("CashPlus"))
        assertTrue(viewModel.uiState.value.walletTransactions.first().titleAr.contains("BK449120"))

        // Transporter submits POD with actual scale weight + delivered & returned empty crates
        viewModel.setRole(UserRole.TRANSPORTER)
        viewModel.acceptTransporterTask(job.id, openTripsAfter = false)
        viewModel.submitTransporterPod(
            jobId = job.id,
            code = order.deliveryPin ?: "1234",
            recipientName = "سعيد التاجر",
            notes = "استرجاع الكاجوات الفارغة",
            loadingPhotoUri = null,
            deliveryPhotoUri = null,
            actualWeightKg = 1175,
            cratesDelivered = 42,
            cratesReturned = 40,
        )
        val doneJob = viewModel.uiState.value.transporterJobs.first { it.id == job.id }
        assertEquals(1175, doneJob.actualWeightKg)
        assertEquals(42, doneJob.cratesDelivered)
        assertEquals(40, doneJob.cratesReturned)
    }
}
