package com.example

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.example.model.DisputeReason
import com.example.model.DisputeStatus
import com.example.model.FellahScreen
import com.example.model.PaymentTermOption
import com.example.model.UserRole
import com.example.state.FellahViewModel
import com.example.ui.components.MutualRatingDialog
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
class MarketGapFeaturesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `welcome screen toggles to manual phone otp login inputs`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("welcome_method_phone_otp").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_phone_input").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `wholesale prices screen renders entries and filters by city`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.FARMER)
        viewModel.navigateTo(FellahScreen.WHOLESALE_PRICES)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("wholesale_prices_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("wholesale_city_inezgane").performClick()
        composeRule.waitForIdle()
        val inezganeEntry = viewModel.uiState.value.wholesalePrices.first { it.city.name == "INEZGANE" }
        composeRule.onNodeWithTag("wholesale_prices_screen")
            .performScrollToNode(hasTestTag("wholesale_card_${inezganeEntry.id}"))
        composeRule.onNodeWithTag("wholesale_card_${inezganeEntry.id}").assertIsDisplayed()
    }

    @Test
    fun `cold storage screen books room and decreases available capacity`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.FARMER)
        val firstHub = viewModel.uiState.value.coldStorageHubs.first()
        val beforeTons = firstHub.availableTons
        viewModel.navigateTo(FellahScreen.COLD_STORAGE)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("cold_storage_screen")
            .performScrollToNode(hasTestTag("cold_book_btn_${firstHub.id}"))
        composeRule.onNodeWithTag("cold_book_btn_${firstHub.id}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("cold_booking_crop_input").performTextReplacement("رمان سوس")
        composeRule.onNodeWithTag("cold_booking_confirm_button").performClick()
        composeRule.waitForIdle()

        assertEquals(1, viewModel.uiState.value.coldStorageBookings.size)
        assertEquals("رمان سوس", viewModel.uiState.value.coldStorageBookings.first().cropNameAr)
        assertTrue(viewModel.uiState.value.coldStorageHubs.first().availableTons < beforeTons)
    }

    @Test
    fun `escrow dispute creation and admin mediation update dispute status`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.TRADER)
        viewModel.navigateTo(FellahScreen.DISPUTES)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("disputes_screen")
            .performScrollToNode(hasTestTag("dispute_description_input"))
        composeRule.onNodeWithTag("dispute_description_input")
            .performTextReplacement("نقص 40 كلغ في وزن الباسكول عند الوصول")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("disputes_screen")
            .performScrollToNode(hasTestTag("dispute_submit_button"))
        composeRule.onNodeWithTag("dispute_submit_button").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        val createdDispute = viewModel.uiState.value.escrowDisputes.first()
        assertEquals(DisputeStatus.OPEN, createdDispute.status)
        assertTrue(createdDispute.description.contains("40 كلغ"))

        // Switch to Admin Governance Disputes tab and resolve
        composeRule.runOnIdle {
            viewModel.navigateTo(FellahScreen.ADMIN_GOVERNANCE)
        }
        composeRule.waitForIdle()

        composeRule.mainClock.advanceTimeBy(4500)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_tab_disputes").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_governance_screen")
            .performScrollToNode(hasTestTag("admin_dispute_refund_${createdDispute.id}"))
        composeRule.onNodeWithTag("admin_dispute_refund_${createdDispute.id}")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        assertEquals(
            DisputeStatus.RESOLVED_REFUND,
            viewModel.uiState.value.escrowDisputes.first { it.id == createdDispute.id }.status,
        )
    }

    @Test
    fun `transporter posts empty return trip backhaul into requests board`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.TRANSPORTER)
        val beforeCount = viewModel.uiState.value.transporterJobs.size
        viewModel.switchTab(FellahScreen.TRANSPORTER_HOME)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("transporter_requests_screen")
            .performScrollToNode(hasTestTag("open_post_return_trip_button"))
        composeRule.onNodeWithTag("open_post_return_trip_button").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("return_trip_origin_input").performTextReplacement("الدار البيضاء")
        composeRule.onNodeWithTag("return_trip_submit_button").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        assertEquals(beforeCount + 1, viewModel.uiState.value.transporterJobs.size)
        assertTrue(viewModel.uiState.value.transporterJobs.first().isReturnTrip)
    }

    @Test
    fun `weather screen displays interactive agronomy estimator card`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.FARMER)
        viewModel.navigateTo(FellahScreen.WEATHER)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("weather_screen_list")
            .performScrollToNode(hasTestTag("agronomy_estimator_card"))
        composeRule.onNodeWithTag("agronomy_estimator_card").assertIsDisplayed()
        composeRule.onNodeWithTag("agronomy_area_input").performScrollTo().performTextReplacement("3")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("agronomy_estimator_card").assertIsDisplayed()
    }

    @Test
    fun `legal cndp screen renders law 09-08 disclosures`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.navigateTo(FellahScreen.LEGAL_CNDP)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                FellahMarketApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("legal_cndp_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("legal_cndp_back_button").assertIsDisplayed()
    }

    @Test
    fun `mutual rating dialog submits stars and b2b order stores payment terms`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        viewModel.setRole(UserRole.TRADER)
        viewModel.placeOrder(
            paymentLabel = "كاش بلوس / وفاكاش",
            addressOverride = "الدار البيضاء - عين السبع",
            paymentTerm = PaymentTermOption.NET_15,
            transferReceiptUri = "content://receipt.jpg",
            payoutReferenceCode = "CP-778899",
        )
        val order = viewModel.uiState.value.orders.first()
        assertEquals(PaymentTermOption.NET_15, order.paymentTerm)
        assertEquals("CP-778899", order.payoutReferenceCode)
        assertEquals("content://receipt.jpg", order.transferReceiptUri)

        composeRule.setContent {
            FellahMarketTheme(darkTheme = false, language = "العربية") {
                MutualRatingDialog(
                    orderId = order.id,
                    targetName = "تعاونية سوس",
                    targetRole = UserRole.FARMER,
                    onDismiss = {},
                    onSubmit = { stars, comment ->
                        viewModel.submitMutualRating(order.id, "تعاونية سوس", UserRole.FARMER, stars, comment)
                    },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mutual_rating_star_4").performClick()
        composeRule.onNodeWithTag("mutual_rating_comment_input").performTextReplacement("سلعة ممتازة ووزن مضبوط")
        composeRule.onNodeWithTag("mutual_rating_submit_button").performClick()
        composeRule.waitForIdle()

        assertEquals(1, viewModel.uiState.value.mutualRatings.size)
        assertEquals(4, viewModel.uiState.value.mutualRatings.first().stars)
    }

    @Test
    fun `viewmodel direct voice note appends playable message`() {
        val viewModel = FellahViewModel()
        viewModel.setOffline(true)
        val before = viewModel.uiState.value.directMessages.size
        viewModel.sendDirectVoiceNote(
            threadId = "thread_trader_1",
            threadType = com.example.model.ChatThreadType.TRADER,
            partnerName = "تاجر الدار البيضاء",
            partnerPhone = "+212612345678",
            voicePath = "/tmp/sample.m4a",
            durationSec = 6,
        )
        assertEquals(before + 1, viewModel.uiState.value.directMessages.size)
        val msg = viewModel.uiState.value.directMessages.last()
        assertEquals("/tmp/sample.m4a", msg.voiceNoteUri)
        assertEquals(6, msg.voiceDurationSec)
    }
}
