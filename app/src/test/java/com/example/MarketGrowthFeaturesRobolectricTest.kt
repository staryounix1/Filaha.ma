package com.example

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.FellahSampleData
import com.example.model.*
import com.example.state.FellahViewModel
import com.example.ui.screens.*
import com.example.ui.theme.FellahMarketTheme
import com.example.util.QrCodeGenerator
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MarketGrowthFeaturesRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun qrCodeGenerator_producesValidVersion3MatrixWithFinders() {
        val matrix = QrCodeGenerator.encode("https://fellahmarket.ma/qr/FM-QR-TEST01")
        assertEquals(29, matrix.size)
        assertTrue(matrix.all { it.size == 29 })
        // Top-left 7x7 finder corners must be dark
        assertTrue(matrix[0][0])
        assertTrue(matrix[0][6])
        assertTrue(matrix[6][0])
        assertTrue(matrix[6][6])
        // Center of top-left finder (3,3) must be dark
        assertTrue(matrix[3][3])
        // Top-right and bottom-left finder corners must be dark
        assertTrue(matrix[0][28])
        assertTrue(matrix[28][0])
        // Separator around top-left finder must be light
        assertFalse(matrix[0][7])
        assertFalse(matrix[7][0])
    }

    @Test
    fun viewModel_growthActionsUpdateStateProperly() {
        val vm = FellahViewModel()

        // Group input buy
        val initialDeal = vm.uiState.value.groupInputDeals.first()
        val beforePledged = initialDeal.pledgedQty
        vm.joinGroupInputDeal(initialDeal.id, 10)
        val afterDeal = vm.uiState.value.groupInputDeals.first { it.id == initialDeal.id }
        assertEquals(beforePledged + 10, afterDeal.pledgedQty)
        assertEquals(10, afterDeal.joinedByMeQty)

        // Pre-harvest contract create + activate
        val initialContractsCount = vm.uiState.value.preHarvestContracts.size
        vm.createPreHarvestContract(
            buyerName = "فندق أطلس",
            cropName = "أفوكادو هاس",
            qtyKg = 250,
            pricePerKg = 19.5,
            frequency = ContractFrequency.WEEKLY,
            harvestDateLabel = "يناير 2027",
            region = "سوس ماسة",
        )
        assertEquals(initialContractsCount + 1, vm.uiState.value.preHarvestContracts.size)
        val createdContract = vm.uiState.value.preHarvestContracts.first()
        assertEquals(SupplyContractStatus.OPEN, createdContract.status)
        vm.updateContractStatus(createdContract.id, SupplyContractStatus.ACTIVE)
        assertEquals(
            SupplyContractStatus.ACTIVE,
            vm.uiState.value.preHarvestContracts.first { it.id == createdContract.id }.status,
        )

        // Machinery booking
        val tractor = vm.uiState.value.machineryListings.first()
        vm.bookMachinery(tractor, byHectare = true, qty = 3, dateLabel = "غداً")
        assertEquals(1, vm.uiState.value.machineryBookings.size)
        assertEquals(tractor.pricePerHaMad * 3, vm.uiState.value.machineryBookings.first().totalMad, 0.01)

        // Flash auction bid + create
        val auc = vm.uiState.value.flashAuctions.first()
        val higherBid = auc.currentBidMad + 100.0
        vm.placeAuctionBid(auc.id, higherBid)
        assertEquals(higherBid, vm.uiState.value.flashAuctions.first { it.id == auc.id }.currentBidMad, 0.01)
        val beforeAucCount = vm.uiState.value.flashAuctions.size
        vm.createFlashAuction("تين شوكي طازج", 120, 600.0, 4, "مراكش - آسفي")
        assertEquals(beforeAucCount + 1, vm.uiState.value.flashAuctions.size)

        // Referral self-code rejected, friend code accepted
        val myCode = vm.uiState.value.referralSummary.myCode
        val beforeInvited = vm.uiState.value.referralSummary.invitedCount
        vm.redeemReferralCode(myCode)
        assertEquals(beforeInvited, vm.uiState.value.referralSummary.invitedCount)
        vm.redeemReferralCode("FM-FRIEND9")
        assertTrue(vm.uiState.value.referralSummary.redeemedCodes.contains("FM-FRIEND9"))
        assertEquals(beforeInvited + 1, vm.uiState.value.referralSummary.invitedCount)

        // Simple voice mode toggle
        assertFalse(vm.uiState.value.simpleVoiceModeEnabled)
        vm.setSimpleVoiceMode(true)
        assertTrue(vm.uiState.value.simpleVoiceModeEnabled)
    }

    @Test
    fun groupInputBuyScreen_rendersAndJoinsDeal() {
        val vm = FellahViewModel()
        val targetId = vm.uiState.value.groupInputDeals.first().id

        composeTestRule.setContent {
            FellahMarketTheme {
                GroupInputBuyScreen(
                    deals = vm.uiState.value.groupInputDeals,
                    onJoinDeal = vm::joinGroupInputDeal,
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("group_buy_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("group_buy_screen")
            .performScrollToNode(hasTestTag("group_buy_join_$targetId"))
        composeTestRule.onNodeWithTag("group_buy_join_$targetId")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("group_buy_confirm_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()

        assertTrue(vm.uiState.value.groupInputDeals.first { it.id == targetId }.joinedByMeQty > 0)
    }

    @Test
    fun preHarvestContractsScreen_rendersAndActivatesOpenContract() {
        val vm = FellahViewModel()
        val openContract = vm.uiState.value.preHarvestContracts.first { it.status == SupplyContractStatus.OPEN }

        composeTestRule.setContent {
            FellahMarketTheme {
                PreHarvestContractsScreen(
                    contracts = vm.uiState.value.preHarvestContracts,
                    userName = "تعاونية سوس",
                    defaultRegion = "سوس ماسة",
                    onCreateContract = vm::createPreHarvestContract,
                    onUpdateStatus = vm::updateContractStatus,
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("contracts_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("contracts_screen")
            .performScrollToNode(hasTestTag("contract_activate_${openContract.id}"))
        composeTestRule.onNodeWithTag("contract_activate_${openContract.id}")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()

        assertEquals(
            SupplyContractStatus.ACTIVE,
            vm.uiState.value.preHarvestContracts.first { it.id == openContract.id }.status,
        )
    }

    @Test
    fun machineryRentalScreen_filtersAndBooksListing() {
        val vm = FellahViewModel()
        val drone = vm.uiState.value.machineryListings.first { it.type == MachineryType.DRONE_SPRAYER }

        composeTestRule.setContent {
            FellahMarketTheme {
                MachineryRentalScreen(
                    listings = vm.uiState.value.machineryListings,
                    bookings = vm.uiState.value.machineryBookings,
                    onBookMachinery = vm::bookMachinery,
                    onBack = {},
                    onShowMessage = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("machinery_type_drone_sprayer")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("machinery_card_${drone.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("machinery_book_${drone.id}")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("machinery_confirm_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()

        assertEquals(1, vm.uiState.value.machineryBookings.size)
        assertEquals(drone.id, vm.uiState.value.machineryBookings.first().listingId)
    }

    @Test
    fun qrPassportScreen_rendersRealQrCanvasAndSwitchesProduct() {
        val products = FellahSampleData.products.take(2)
        composeTestRule.setContent {
            FellahMarketTheme {
                QrPassportScreen(
                    products = products,
                    farmerRegion = "سوس ماسة",
                    farmerName = "تعاونية سوس",
                    onBack = {},
                    onShowMessage = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qr_passport_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qr_code_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qr_product_${products[1].id}")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText(products[1].nameAr).assertCountEquals(2)
    }

    @Test
    fun flashAuctionsScreen_rendersAndPlacesBid() {
        val vm = FellahViewModel()
        val firstAuction = vm.uiState.value.flashAuctions.first()

        composeTestRule.setContent {
            FellahMarketTheme {
                FlashAuctionsScreen(
                    auctions = vm.uiState.value.flashAuctions,
                    defaultRegion = "سوس ماسة",
                    onPlaceBid = vm::placeAuctionBid,
                    onCreateAuction = vm::createFlashAuction,
                    onBack = {},
                    onShowMessage = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auctions_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auction_bid_btn_${firstAuction.id}")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auction_confirm_bid_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()

        assertTrue(vm.uiState.value.flashAuctions.first { it.id == firstAuction.id }.currentBidMad > firstAuction.currentBidMad)
    }

    @Test
    fun referralAndAnnualStatementScreens_renderAndRedeemCode() {
        val vm = FellahViewModel()
        val myCode = vm.uiState.value.referralSummary.myCode

        composeTestRule.setContent {
            FellahMarketTheme {
                ReferralLoyaltyScreen(
                    summary = vm.uiState.value.referralSummary,
                    onRedeemCode = vm::redeemReferralCode,
                    onBack = {},
                    onShowMessage = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("referral_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText(myCode).assertExists()

        composeTestRule.onNodeWithTag("referral_screen")
            .performScrollToNode(hasTestTag("referral_redeem_input"))
        composeTestRule.onNodeWithTag("referral_redeem_input").performTextInput("FM-SOUS77")
        composeTestRule.onNodeWithTag("referral_screen")
            .performScrollToNode(hasTestTag("referral_redeem_button"))
        composeTestRule.onNodeWithTag("referral_redeem_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()

        assertTrue(vm.uiState.value.referralSummary.redeemedCodes.contains("FM-SOUS77"))
    }

    @Test
    fun annualStatementScreen_rendersCropProfitabilityAndExportButton() {
        val vm = FellahViewModel()
        composeTestRule.setContent {
            FellahMarketTheme {
                AnnualStatementScreen(
                    cooperativeName = "تعاونية سوس الفلاحية",
                    lines = vm.uiState.value.annualProfitLines,
                    onBack = {},
                    onShowMessage = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("annual_statement_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("statement_export_pdf_button").assertIsDisplayed()
        composeTestRule.onNodeWithText(vm.uiState.value.annualProfitLines.first().cropNameAr).assertExists()
    }
}
