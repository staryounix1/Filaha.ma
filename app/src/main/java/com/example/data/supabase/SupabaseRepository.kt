package com.example.data.supabase

import com.example.R
import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject

/**
 * Domain repository mapping Supabase PostgREST rows to Fellah Market models.
 */
class SupabaseRepository(
    private val client: SupabaseClient = SupabaseClient(),
) {
    val isConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    val currentSession: SupabaseSession?
        get() = client.session

    suspend fun signIn(email: String, password: String): SupabaseResult<SupabaseSession> =
        client.signIn(email, password)

    suspend fun signInWithGoogleIdToken(
        idToken: String,
        rawNonce: String,
        role: UserRole = UserRole.TRADER,
    ): SupabaseResult<SupabaseSession> =
        client.signInWithGoogleIdToken(idToken, rawNonce, role.name)

    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        role: UserRole,
    ): SupabaseResult<SupabaseSession?> =
        client.signUp(email, password, fullName, role.name)

    suspend fun signOut(): SupabaseResult<Unit> = client.signOut()

    suspend fun resetPassword(email: String): SupabaseResult<Unit> = client.resetPassword(email)

    suspend fun sendPhoneOtp(phone: String): SupabaseResult<Unit> = client.sendPhoneOtp(phone)

    suspend fun verifyPhoneOtp(
        phone: String,
        token: String,
        role: UserRole = UserRole.TRADER,
        fullName: String = "",
    ): SupabaseResult<SupabaseSession> = client.verifyPhoneOtp(phone, token, role.name, fullName)

    suspend fun registerDeviceToken(token: String, platform: String = "android"): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        if (token.isBlank()) return SupabaseResult.Error("رمز الإشعارات فارغ")
        val body = JSONObject().apply {
            put("user_id", uid)
            put("token", token.trim())
            put("platform", platform)
        }
        return client.insert("device_tokens", body, upsert = true)
    }

    // ------------------------------------------------------------------------
    // Profile
    // ------------------------------------------------------------------------

    suspend fun upsertProfile(
        fullName: String,
        email: String,
        phone: String,
        role: UserRole,
        region: String,
    ): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", uid)
            put("full_name", fullName)
            put("email", email)
            put("phone", phone)
            put("role", role.name)
            put("region", region)
        }
        return client.insert("profiles", body, upsert = true)
    }

    // ------------------------------------------------------------------------
    // Products
    // ------------------------------------------------------------------------

    suspend fun fetchProducts(): SupabaseResult<List<Product>> {
        val res = client.selectArray(
            table = "products",
            queryParams = mapOf(
                "select" to "*",
                "is_active" to "eq.true",
                "order" to "created_at.desc",
                "limit" to "100",
            ),
        )
        return when (res) {
            is SupabaseResult.Success -> SupabaseResult.Success(mapProducts(res.data))
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun uploadMediaBytes(
        folder: String,
        fileName: String,
        bytes: ByteArray,
        contentType: String = "image/jpeg",
    ): SupabaseResult<String> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("يرجى تسجيل الدخول لرفع الصور")
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return client.uploadObject(
            bucket = "fellah-media",
            objectPath = "$uid/$folder/$safeName",
            bytes = bytes,
            contentType = contentType,
            upsert = true,
        )
    }

    suspend fun insertProduct(product: Product): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("يرجى تسجيل الدخول لنشر المحصول")
        val coreBody = JSONObject().apply {
            put("id", product.id)
            put("seller_id", uid)
            put("name_ar", product.nameAr)
            put("subtitle_ar", product.subtitleAr)
            put("category_id", product.categoryId)
            put("price_mad", product.priceMad)
            put("unit_ar", product.unitAr)
            put("origin_ar", product.originAr)
            put("seller_name_ar", product.sellerNameAr)
            put("stock_kg", product.stockKg)
            put("cert_ar", product.certAr)
            put("description_ar", product.descriptionAr)
            val primaryRemote = product.imageUri?.takeIf { it.startsWith("https://") }
                ?: product.imageUris.firstOrNull { it.startsWith("https://") }
            if (primaryRemote != null) {
                put("image_url", primaryRemote)
            }
            put("is_active", true)
        }
        val extendedBody = JSONObject(coreBody.toString()).apply {
            val remoteList = product.imageUris.filter { it.startsWith("https://") }
            if (remoteList.isNotEmpty()) {
                put("image_urls", JSONArray(remoteList))
            }
            put("quality_grade", product.qualityGrade)
            if (!product.harvestDate.isNullOrBlank()) put("harvest_date", product.harvestDate)
            put("min_order_qty", product.minOrderQty.coerceAtLeast(1))
            if (product.wholesalePriceMad != null && product.wholesalePriceMad > 0) {
                put("wholesale_price_mad", product.wholesalePriceMad)
            }
            put("delivery_option", product.deliveryOption)
            if (!product.onssaCertNumber.isNullOrBlank()) put("onssa_cert_number", product.onssaCertNumber)
            if (!product.onssaCertUrl.isNullOrBlank() && product.onssaCertUrl.startsWith("https://")) {
                put("onssa_cert_url", product.onssaCertUrl)
            }
            put("harvest_readiness", product.harvestReadiness)
            put("allow_group_transport", product.allowGroupTransport)
        }
        val firstTry = client.insert("products", extendedBody)
        return if (firstTry is SupabaseResult.Error && (firstTry.code == 400 || firstTry.message.contains("column", ignoreCase = true))) {
            // Backwards-compatible fallback when extras.sql columns have not been applied yet
            client.insert("products", coreBody)
        } else {
            firstTry
        }
    }

    suspend fun updateProductPriceStock(
        productId: String,
        priceMad: Double,
        stockKg: Int,
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("price_mad", priceMad)
            put("stock_kg", stockKg)
        }
        return client.patch("products", mapOf("id" to "eq.$productId"), body)
    }

    suspend fun updateProductPaused(
        productId: String,
        isPaused: Boolean,
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("is_paused", isPaused)
        }
        return client.patch("products", mapOf("id" to "eq.$productId"), body)
    }

    suspend fun deleteProduct(productId: String): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        return client.delete("products", mapOf("id" to "eq.$productId"))
    }

    // ------------------------------------------------------------------------
    // Orders
    // ------------------------------------------------------------------------

    suspend fun fetchOrders(): SupabaseResult<List<FellahOrder>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "orders",
            queryParams = mapOf(
                "select" to "*",
                "order" to "created_at.desc",
                "limit" to "50",
            ),
        )
        return when (res) {
            is SupabaseResult.Success -> SupabaseResult.Success(mapOrders(res.data))
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertOrder(
        order: FellahOrder,
        address: String?,
        sellerId: String? = null,
        traderName: String? = null,
    ): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val coreBody = JSONObject().apply {
            put("id", order.id)
            put("buyer_id", uid)
            if (!sellerId.isNullOrBlank()) put("seller_id", sellerId)
            if (!traderName.isNullOrBlank()) put("trader_name", traderName)
            put("seller_ar", order.sellerAr)
            put("farmer_stage", FarmerOrderStage.NEW.name)
            put("items_summary_ar", order.itemsSummaryAr)
            put("items_count_label", order.itemsCountLabel)
            put("subtotal_mad", order.subtotalMad)
            put("delivery_fee_mad", order.deliveryFeeMad)
            put("discount_mad", order.discountMad)
            put("total_mad", order.totalMad)
            put("status", order.status.name)
            if (order.etaLabel != null) put("eta_label", order.etaLabel)
            put("payment_label", order.paymentLabel)
            if (!address.isNullOrBlank()) put("delivery_address", address)
        }
        val extendedBody = JSONObject(coreBody.toString()).apply {
            if (!order.deliveryPin.isNullOrBlank()) put("delivery_pin", order.deliveryPin)
            put("payment_term", order.paymentTerm.name)
            if (!order.transferReceiptUri.isNullOrBlank() && order.transferReceiptUri.startsWith("https://")) {
                put("transfer_receipt_url", order.transferReceiptUri)
            }
            if (!order.payoutReferenceCode.isNullOrBlank()) put("payout_ref_code", order.payoutReferenceCode)
        }
        val firstTry = client.insert("orders", extendedBody)
        return if (firstTry is SupabaseResult.Error && (firstTry.code == 400 || firstTry.message.contains("column", ignoreCase = true))) {
            client.insert("orders", coreBody)
        } else {
            firstTry
        }
    }

    suspend fun insertOrderItems(orderId: String, items: List<CartItem>): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        var lastResult: SupabaseResult<Unit> = SupabaseResult.Success(Unit)
        for (item in items) {
            val body = JSONObject().apply {
                put("order_id", orderId)
                put("product_id", item.product.id)
                put("name_ar", item.product.nameAr)
                put("qty_label", "${item.quantity} ${item.product.unitAr}")
                put("unit_price_mad", item.product.priceMad)
            }
            lastResult = client.insert("order_items", body)
        }
        return lastResult
    }

    suspend fun updateOrderStatus(
        orderId: String,
        status: OrderStatus,
        cancelReason: String? = null,
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("status", status.name)
            if (!cancelReason.isNullOrBlank()) put("cancel_reason", cancelReason)
        }
        return client.patch("orders", mapOf("id" to "eq.$orderId"), body)
    }

    suspend fun updateOrderCompleted(orderId: String): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("status", OrderStatus.COMPLETED.name)
            put("farmer_stage", FarmerOrderStage.COMPLETED.name)
        }
        return client.patch("orders", mapOf("id" to "eq.$orderId"), body)
    }

    suspend fun updateOrderRating(
        orderId: String,
        rating: Int,
        comment: String? = null,
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("rating_given", rating.coerceIn(1, 5))
            if (!comment.isNullOrBlank()) put("rating_comment", comment)
        }
        return client.patch("orders", mapOf("id" to "eq.$orderId"), body)
    }

    suspend fun fetchIncomingOrders(): SupabaseResult<List<IncomingOrder>> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "orders",
            queryParams = mapOf(
                "select" to "*",
                "seller_id" to "eq.$uid",
                "order" to "created_at.desc",
                "limit" to "50",
            ),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        val rawStage = o.optString("farmer_stage", "NEW")
                        val stage = try {
                            FarmerOrderStage.valueOf(rawStage)
                        } catch (_: Exception) {
                            when (o.optString("status")) {
                                "COMPLETED" -> FarmerOrderStage.COMPLETED
                                "CANCELLED" -> FarmerOrderStage.REJECTED
                                else -> FarmerOrderStage.NEW
                            }
                        }
                        add(
                            IncomingOrder(
                                id = o.optString("id"),
                                traderNameAr = o.optString("trader_name").takeIf { it.isNotBlank() && it != "null" }
                                    ?: "تاجر معتمد",
                                itemsSummaryAr = o.optString("items_summary_ar"),
                                locationAr = o.optString("delivery_address").takeIf { it.isNotBlank() && it != "null" }
                                    ?: "المغرب",
                                totalMad = o.optDouble("total_mad", 0.0),
                                stage = stage,
                                rejectReason = o.optString("cancel_reason").takeIf { it.isNotBlank() && it != "null" },
                                actualWeightKg = if (o.isNull("actual_weight_kg")) null else o.optInt("actual_weight_kg"),
                                cratesCount = o.optInt("crates_count", 0),
                                dateLabel = o.optString("created_at").take(10),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun updateOrderFarmerStage(
        orderId: String,
        stage: FarmerOrderStage,
        rejectReason: String? = null,
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("farmer_stage", stage.name)
            val statusMapped = when (stage) {
                FarmerOrderStage.REJECTED -> OrderStatus.CANCELLED.name
                FarmerOrderStage.COMPLETED -> OrderStatus.COMPLETED.name
                FarmerOrderStage.WAITING_TRANSPORT -> OrderStatus.DELIVERING.name
                else -> OrderStatus.PROCESSING.name
            }
            put("status", statusMapped)
            if (!rejectReason.isNullOrBlank()) put("cancel_reason", rejectReason)
        }
        return client.patch("orders", mapOf("id" to "eq.$orderId"), body)
    }

    suspend fun insertShipment(shipment: ShipmentTask): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val coreBody = JSONObject().apply {
            put("id", shipment.id)
            if (shipment.orderId.isNotBlank()) put("order_id", shipment.orderId)
            put("farmer_id", uid)
            put("pickup_region", shipment.pickupRegion)
            put("dropoff_address", shipment.dropoffAddress)
            put("cargo_summary", shipment.cargoSummary)
            put("estimated_weight_kg", shipment.estimatedWeightKg.coerceAtLeast(0))
            put("fee_mad", shipment.feeMad.coerceAtLeast(0.0))
            put("status", shipment.status)
        }
        val extendedBody = JSONObject(coreBody.toString()).apply {
            if (!shipment.deliveryPin.isNullOrBlank()) put("delivery_pin", shipment.deliveryPin)
            if (shipment.freightDistanceKm > 0) put("freight_distance_km", shipment.freightDistanceKm)
            if (shipment.originLat != null) put("origin_lat", shipment.originLat)
            if (shipment.originLng != null) put("origin_lng", shipment.originLng)
            if (shipment.destLat != null) put("dest_lat", shipment.destLat)
            if (shipment.destLng != null) put("dest_lng", shipment.destLng)
            put("is_consolidated_load", shipment.isConsolidatedLoad)
        }
        val firstTry = client.insert("shipments", extendedBody)
        return if (firstTry is SupabaseResult.Error && (firstTry.code == 400 || firstTry.message.contains("column", ignoreCase = true))) {
            client.insert("shipments", coreBody)
        } else {
            firstTry
        }
    }

    suspend fun fetchFarmerShipments(): SupabaseResult<List<ShipmentTask>> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "shipments",
            queryParams = mapOf(
                "select" to "*",
                "farmer_id" to "eq.$uid",
                "order" to "created_at.desc",
                "limit" to "50",
            ),
        )
        return parseShipmentsResult(res)
    }

    suspend fun fetchTransporterShipments(): SupabaseResult<List<ShipmentTask>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "shipments",
            queryParams = mapOf(
                "select" to "*",
                "order" to "created_at.desc",
                "limit" to "50",
            ),
        )
        return parseShipmentsResult(res)
    }

    suspend fun acceptTransporterShipment(shipmentId: String): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("transporter_id", uid)
            put("status", "ASSIGNED")
        }
        return client.patch("shipments", mapOf("id" to "eq.$shipmentId"), body)
    }

    suspend fun acceptTransporterShipmentAtomic(shipmentId: String): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.rpc(
            functionName = "accept_shipment_rpc",
            params = JSONObject().put("p_shipment_id", shipmentId),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "المهمة لم تعد متاحة"))
                } else {
                    SupabaseResult.Success(Unit)
                }
            }
            is SupabaseResult.Error -> {
                if (res.code == 404 || res.message.contains("accept_shipment_rpc", ignoreCase = true)) {
                    acceptTransporterShipment(shipmentId)
                } else {
                    res
                }
            }
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun updateTransporterShipmentStage(
        shipmentId: String,
        supabaseStatus: String,
        lat: Double? = null,
        lng: Double? = null,
        proofPhotoUrl: String? = null,
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("status", supabaseStatus)
            if (lat != null) put("current_lat", lat)
            if (lng != null) put("current_lng", lng)
            if (!proofPhotoUrl.isNullOrBlank()) put("proof_photo_url", proofPhotoUrl)
        }
        return client.patch("shipments", mapOf("id" to "eq.$shipmentId"), body)
    }

    suspend fun submitPodAtomic(
        shipmentId: String,
        orderId: String?,
        feeMad: Double,
        podCode: String,
        recipientName: String,
        notes: String,
        loadingPhotoUrl: String?,
        deliveryPhotoUrl: String?,
        destLat: Double,
        destLng: Double,
        actualWeightKg: Int? = null,
        cratesDelivered: Int = 0,
        cratesReturned: Int = 0,
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val baseParams = JSONObject().apply {
            put("p_shipment_id", shipmentId)
            put("p_pod_code", podCode)
            put("p_recipient_name", recipientName)
            put("p_pod_notes", notes)
            if (!loadingPhotoUrl.isNullOrBlank()) put("p_loading_photo_url", loadingPhotoUrl)
            if (!deliveryPhotoUrl.isNullOrBlank()) put("p_proof_photo_url", deliveryPhotoUrl)
        }
        val extendedParams = JSONObject(baseParams.toString()).apply {
            if (actualWeightKg != null && actualWeightKg > 0) put("p_actual_weight_kg", actualWeightKg)
            put("p_crates_delivered", cratesDelivered.coerceAtLeast(0))
            put("p_crates_returned", cratesReturned.coerceAtLeast(0))
        }
        var res = client.rpc("submit_shipment_pod_rpc", extendedParams)
        if (res is SupabaseResult.Error && (res.code == 404 || res.message.contains("p_actual_weight_kg", ignoreCase = true))) {
            res = client.rpc("submit_shipment_pod_rpc", baseParams)
        }
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر تأكيد التسليم"))
                } else {
                    SupabaseResult.Success(Unit)
                }
            }
            is SupabaseResult.Error -> {
                if (res.code == 404 || res.message.contains("submit_shipment_pod_rpc", ignoreCase = true)) {
                    val patchRes = updateTransporterShipmentStage(
                        shipmentId = shipmentId,
                        supabaseStatus = "DELIVERED",
                        lat = destLat,
                        lng = destLng,
                        proofPhotoUrl = deliveryPhotoUrl,
                    )
                    if (!orderId.isNullOrBlank()) {
                        updateOrderCompleted(orderId)
                    }
                    if (feeMad > 0) {
                        insertWalletTransaction(
                            WalletTransaction(
                                id = "ttx_$shipmentId",
                                titleAr = "أجرة شحنة $shipmentId",
                                dateAr = "اليوم",
                                amountMad = feeMad,
                                isCredit = true,
                                statusAr = "مكتملة",
                            )
                        )
                    }
                    patchRes
                } else {
                    res
                }
            }
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun requestWithdrawalAtomic(
        amountMad: Double,
        titleAr: String,
        rib: String = "",
        payoutMethod: String = "تحويل بنكي (RIB)",
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val baseParams = JSONObject().apply {
            put("p_amount_mad", amountMad)
            put("p_rib", rib)
        }
        val extendedParams = JSONObject(baseParams.toString()).apply {
            put("p_payout_method", payoutMethod)
        }
        var res = client.rpc("request_wallet_withdrawal_rpc", extendedParams)
        if (res is SupabaseResult.Error && (res.code == 404 || res.message.contains("p_payout_method", ignoreCase = true))) {
            res = client.rpc("request_wallet_withdrawal_rpc", baseParams)
        }
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر تنفيذ السحب"))
                } else {
                    SupabaseResult.Success(Unit)
                }
            }
            is SupabaseResult.Error -> {
                if (res.code == 404 || res.message.contains("request_wallet_withdrawal_rpc", ignoreCase = true)) {
                    insertWalletTransaction(
                        WalletTransaction(
                            id = "wd_${System.currentTimeMillis()}",
                            titleAr = titleAr,
                            dateAr = "اليوم",
                            amountMad = amountMad,
                            isCredit = false,
                            statusAr = "قيد التحويل",
                        )
                    )
                } else {
                    res
                }
            }
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertFieldIncident(
        incidentId: String,
        tripId: String,
        categoryAr: String,
        description: String,
        photoUrl: String? = null,
    ): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", incidentId)
            put("trip_id", tripId)
            put("user_id", uid)
            put("category_ar", categoryAr)
            put("description", description)
            if (!photoUrl.isNullOrBlank()) put("photo_url", photoUrl)
            put("status", "OPEN")
        }
        val res = client.insert("field_incidents", body)
        return if (res is SupabaseResult.Error && (res.code == 404 || res.message.contains("field_incidents", ignoreCase = true))) {
            insertSupportMessage(
                message = ChatMessage(
                    id = incidentId,
                    senderName = "ناقل ($tripId)",
                    text = "[بلاغ ميداني: $categoryAr] $description",
                    timeLabel = "الآن",
                    isFromUser = true,
                ),
                attachmentUrl = photoUrl,
            )
        } else {
            res
        }
    }

    private fun parseShipmentsResult(res: SupabaseResult<org.json.JSONArray>): SupabaseResult<List<ShipmentTask>> {
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            ShipmentTask(
                                id = o.optString("id"),
                                orderId = o.optString("order_id"),
                                pickupRegion = o.optString("pickup_region"),
                                dropoffAddress = o.optString("dropoff_address"),
                                cargoSummary = o.optString("cargo_summary"),
                                estimatedWeightKg = o.optInt("estimated_weight_kg", 0),
                                actualWeightKg = if (o.isNull("actual_weight_kg")) null else o.optInt("actual_weight_kg"),
                                cratesDelivered = o.optInt("crates_delivered", 0),
                                cratesReturned = o.optInt("crates_returned", 0),
                                isConsolidatedLoad = o.optBoolean("is_consolidated_load", false),
                                feeMad = o.optDouble("fee_mad", 0.0),
                                status = o.optString("status", "OPEN"),
                                currentLat = if (o.isNull("current_lat")) null else o.optDouble("current_lat"),
                                currentLng = if (o.isNull("current_lng")) null else o.optDouble("current_lng"),
                                proofPhotoUrl = o.optString("proof_photo_url").takeIf { it.isNotBlank() && it != "null" },
                                recipientName = o.optString("recipient_name").takeIf { it.isNotBlank() && it != "null" },
                                deliveryPin = o.optString("delivery_pin").takeIf { it.isNotBlank() && it != "null" },
                                freightDistanceKm = o.optInt("freight_distance_km", 0),
                                originLat = if (o.isNull("origin_lat")) null else o.optDouble("origin_lat"),
                                originLng = if (o.isNull("origin_lng")) null else o.optDouble("origin_lng"),
                                destLat = if (o.isNull("dest_lat")) null else o.optDouble("dest_lat"),
                                destLng = if (o.isNull("dest_lng")) null else o.optDouble("dest_lng"),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    // ------------------------------------------------------------------------
    // Addresses
    // ------------------------------------------------------------------------

    suspend fun fetchAddresses(): SupabaseResult<List<SavedAddress>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "saved_addresses",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            SavedAddress(
                                id = o.optString("id"),
                                labelAr = o.optString("label_ar"),
                                cityAr = o.optString("city_ar"),
                                districtAr = o.optString("district_ar"),
                                streetAr = o.optString("street_ar"),
                                phone = o.optString("phone"),
                                isDefault = o.optBoolean("is_default", false),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertAddress(address: SavedAddress): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", address.id)
            put("user_id", uid)
            put("label_ar", address.labelAr)
            put("city_ar", address.cityAr)
            put("district_ar", address.districtAr)
            put("street_ar", address.streetAr)
            put("phone", address.phone)
            put("is_default", address.isDefault)
        }
        return client.insert("saved_addresses", body)
    }

    suspend fun setDefaultAddress(addressId: String): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        client.patch(
            "saved_addresses",
            mapOf("user_id" to "eq.$uid"),
            JSONObject().apply { put("is_default", false) },
        )
        return client.patch(
            "saved_addresses",
            mapOf("id" to "eq.$addressId", "user_id" to "eq.$uid"),
            JSONObject().apply { put("is_default", true) },
        )
    }

    // ------------------------------------------------------------------------
    // Saved Payment Methods (metadata only — never full card number or CVV)
    // ------------------------------------------------------------------------

    suspend fun fetchPaymentMethods(): SupabaseResult<List<SavedPaymentCard>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "saved_payment_methods",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            SavedPaymentCard(
                                id = o.optString("id"),
                                brand = o.optString("brand", "Visa"),
                                last4 = o.optString("last4"),
                                expiry = o.optString("expiry"),
                                isPrimary = o.optBoolean("is_primary", false),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertPaymentMethod(card: SavedPaymentCard): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", card.id)
            put("user_id", uid)
            put("brand", card.brand)
            put("last4", card.last4)
            put("expiry", card.expiry)
            put("is_primary", card.isPrimary)
        }
        return client.insert("saved_payment_methods", body)
    }

    suspend fun deletePaymentMethod(cardId: String): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        return client.delete("saved_payment_methods", mapOf("id" to "eq.$cardId", "user_id" to "eq.$uid"))
    }

    // ------------------------------------------------------------------------
    // Coupons
    // ------------------------------------------------------------------------

    suspend fun fetchCoupons(): SupabaseResult<List<CouponInfo>> {
        val res = client.selectArray(
            table = "coupons",
            queryParams = mapOf("select" to "*", "is_active" to "eq.true"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            CouponInfo(
                                code = o.optString("code").uppercase(),
                                descriptionAr = o.optString("description_ar"),
                                discountPercent = o.optDouble("discount_percent", 0.0),
                                freeShipping = o.optBoolean("free_shipping", false),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    // ------------------------------------------------------------------------
    // Favorites
    // ------------------------------------------------------------------------

    suspend fun fetchFavorites(): SupabaseResult<Set<String>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray("favorites", mapOf("select" to "product_id"))
        return when (res) {
            is SupabaseResult.Success -> {
                val set = mutableSetOf<String>()
                for (i in 0 until res.data.length()) {
                    val id = res.data.optJSONObject(i)?.optString("product_id").orEmpty()
                    if (id.isNotBlank()) set += id
                }
                SupabaseResult.Success(set)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun setFavorite(productId: String, favorite: Boolean): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        return if (favorite) {
            val body = JSONObject().apply {
                put("user_id", uid)
                put("product_id", productId)
            }
            client.insert("favorites", body, upsert = true)
        } else {
            client.delete("favorites", mapOf("user_id" to "eq.$uid", "product_id" to "eq.$productId"))
        }
    }

    // ------------------------------------------------------------------------
    // Wallet & Support Chat
    // ------------------------------------------------------------------------

    suspend fun fetchWalletTransactions(): SupabaseResult<List<WalletTransaction>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "wallet_transactions",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc", "limit" to "50"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            WalletTransaction(
                                id = o.optString("id"),
                                titleAr = o.optString("title_ar"),
                                dateAr = o.optString("created_at").take(10),
                                amountMad = o.optDouble("amount_mad", 0.0),
                                isCredit = o.optBoolean("is_credit", false),
                                statusAr = o.optString("status_ar", "قيد التحويل"),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertWalletTransaction(tx: WalletTransaction): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", tx.id)
            put("user_id", uid)
            put("title_ar", tx.titleAr)
            put("amount_mad", tx.amountMad)
            put("is_credit", tx.isCredit)
            put("status_ar", tx.statusAr)
        }
        return client.insert("wallet_transactions", body)
    }

    suspend fun fetchSupportMessages(): SupabaseResult<List<ChatMessage>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "support_messages",
            queryParams = mapOf("select" to "*", "order" to "created_at.asc", "limit" to "100"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            ChatMessage(
                                id = o.optString("id"),
                                senderName = o.optString("sender_name"),
                                text = o.optString("body"),
                                timeLabel = o.optString("created_at").take(16).replace('T', ' '),
                                isFromUser = o.optBoolean("is_from_user", true),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertSupportMessage(message: ChatMessage, attachmentUrl: String? = null): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", message.id)
            put("user_id", uid)
            put("sender_name", message.senderName)
            put("body", message.text)
            put("is_from_user", message.isFromUser)
            if (!attachmentUrl.isNullOrBlank()) put("attachment_url", attachmentUrl)
        }
        return client.insert("support_messages", body)
    }

    suspend fun fetchDirectMessages(): SupabaseResult<List<DirectChatMessage>> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "direct_messages",
            queryParams = mapOf("select" to "*", "order" to "created_at.asc", "limit" to "100"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        val threadType = try {
                            ChatThreadType.valueOf(o.optString("thread_type", "TRADER"))
                        } catch (_: Exception) {
                            ChatThreadType.TRADER
                        }
                        val offerStatus = o.optString("offer_status").takeIf { it.isNotBlank() && it != "null" }?.let { raw ->
                            try { PriceOfferStatus.valueOf(raw) } catch (_: Exception) { null }
                        }
                        add(
                            DirectChatMessage(
                                id = o.optString("id"),
                                threadId = o.optString("thread_id"),
                                threadType = threadType,
                                partnerName = o.optString("partner_name", "تاجر معتمد"),
                                partnerPhone = o.optString("partner_phone", ""),
                                senderName = o.optString("sender_name", "مستخدم"),
                                text = o.optString("body"),
                                timeLabel = o.optString("created_at").take(16).replace('T', ' '),
                                isFromMe = o.optString("sender_id") == uid,
                                productId = o.optString("product_id").takeIf { it.isNotBlank() && it != "null" },
                                offerPriceMad = if (o.isNull("offer_price_mad")) null else o.optDouble("offer_price_mad"),
                                offerQty = if (o.isNull("offer_qty")) null else o.optInt("offer_qty"),
                                offerUnit = o.optString("offer_unit").takeIf { it.isNotBlank() && it != "null" },
                                offerStatus = offerStatus,
                                attachmentUri = o.optString("attachment_url").takeIf { it.startsWith("https://") },
                                recipientId = o.optString("recipient_id").takeIf { it.isNotBlank() && it != "null" },
                                voiceNoteUri = o.optString("voice_note_url").takeIf { it.isNotBlank() && it != "null" },
                                voiceDurationSec = o.optInt("voice_duration_sec", 0),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertDirectMessage(msg: DirectChatMessage, attachmentUrl: String? = null): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val coreBody = JSONObject().apply {
            put("id", msg.id)
            put("thread_id", msg.threadId)
            put("thread_type", msg.threadType.name)
            put("sender_id", uid)
            put("sender_name", msg.senderName)
            put("partner_name", msg.partnerName)
            put("partner_phone", msg.partnerPhone)
            put("body", msg.text)
            if (!msg.productId.isNullOrBlank()) put("product_id", msg.productId)
            if (msg.offerPriceMad != null) put("offer_price_mad", msg.offerPriceMad)
            if (msg.offerQty != null) put("offer_qty", msg.offerQty)
            if (!msg.offerUnit.isNullOrBlank()) put("offer_unit", msg.offerUnit)
            if (msg.offerStatus != null) put("offer_status", msg.offerStatus.name)
            if (!attachmentUrl.isNullOrBlank()) put("attachment_url", attachmentUrl)
        }
        val extendedBody = JSONObject(coreBody.toString()).apply {
            if (!msg.recipientId.isNullOrBlank()) put("recipient_id", msg.recipientId)
            if (!msg.voiceNoteUri.isNullOrBlank() && msg.voiceNoteUri.startsWith("https://")) {
                put("voice_note_url", msg.voiceNoteUri)
            }
            if (msg.voiceDurationSec > 0) put("voice_duration_sec", msg.voiceDurationSec)
        }
        val res = client.insert("direct_messages", extendedBody)
        return if (res is SupabaseResult.Error && (res.code == 400 || res.message.contains("column", ignoreCase = true))) {
            client.insert("direct_messages", coreBody)
        } else {
            res
        }
    }

    suspend fun updateDirectOfferStatus(messageId: String, status: PriceOfferStatus): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        return client.patch(
            "direct_messages",
            mapOf("id" to "eq.$messageId"),
            JSONObject().apply { put("offer_status", status.name) },
        )
    }

    // ------------------------------------------------------------------------
    // Notifications & Preferences
    // ------------------------------------------------------------------------

    suspend fun fetchNotificationPrefs(): SupabaseResult<NotificationPreferences?> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "notification_preferences",
            queryParams = mapOf("select" to "*", "limit" to "1"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val o = res.data.optJSONObject(0)
                if (o == null) SupabaseResult.Success(null)
                else SupabaseResult.Success(
                    NotificationPreferences(
                        orderUpdates = o.optBoolean("order_updates", true),
                        seasonalOffers = o.optBoolean("seasonal_offers", true),
                        wholesaleTenders = o.optBoolean("wholesale_tenders", true),
                        supportMessages = o.optBoolean("support_messages", true),
                    )
                )
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun upsertNotificationPrefs(prefs: NotificationPreferences): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("user_id", uid)
            put("order_updates", prefs.orderUpdates)
            put("seasonal_offers", prefs.seasonalOffers)
            put("wholesale_tenders", prefs.wholesaleTenders)
            put("support_messages", prefs.supportMessages)
        }
        return client.insert("notification_preferences", body, upsert = true)
    }

    suspend fun fetchNotifications(): SupabaseResult<List<NotificationItem>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "notifications",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc", "limit" to "50"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            NotificationItem(
                                id = o.optString("id"),
                                titleAr = o.optString("title_ar"),
                                timeAr = o.optString("created_at").take(10),
                                unread = o.optBoolean("is_unread", false),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun markAllNotificationsRead(): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        return client.patch(
            "notifications",
            mapOf("user_id" to "eq.$uid", "is_unread" to "eq.true"),
            JSONObject().apply { put("is_unread", false) },
        )
    }

    // ------------------------------------------------------------------------
    // B2B Wholesale: RFQs, Bids, Escrow Contracts & Clause Edits
    // ------------------------------------------------------------------------

    suspend fun insertRfqTender(draft: PendingRfqDraft): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", "rfq_${System.currentTimeMillis()}")
            put("buyer_id", uid)
            put("crop_name", draft.cropName)
            put("quantity_text", "${draft.quantityText} • ${draft.calibre}")
            put("max_price_per_kg", draft.maxPricePerKg)
            put("warehouse_name", draft.warehouseName)
            put("deadline_label", draft.deadline)
            put("status", "OPEN")
        }
        return client.insert("rfq_tenders", body)
    }

    suspend fun insertTenderBid(
        tenderId: String,
        pricePerKg: Double,
        quantityNote: String,
        bidderName: String,
        regionAr: String,
    ): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", "bid_${System.currentTimeMillis()}")
            put("tender_id", tenderId)
            put("bidder_id", uid)
            put("bidder_name", bidderName)
            put("region_ar", regionAr)
            put("price_per_kg", pricePerKg.coerceAtLeast(0.1))
            put("delivery_days", 2)
            put("note", quantityNote)
        }
        return client.insert("tender_bids", body)
    }

    suspend fun upsertEscrowContractSigned(contractId: String, totalMad: Double): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", contractId)
            put("buyer_id", uid)
            put("total_mad", totalMad)
            put("signed_by_buyer", true)
        }
        return client.insert("escrow_contracts", body, upsert = true)
    }

    suspend fun insertContractClauseEdit(
        contractId: String,
        clauseName: String,
        details: String,
    ): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("contract_id", contractId)
            put("requested_by", uid)
            put("clause_name", clauseName)
            put("details", details.ifBlank { clauseName })
            put("status", "PENDING")
        }
        return client.insert("contract_clause_edits", body)
    }

    // ------------------------------------------------------------------------
    // Admin Alerts
    // ------------------------------------------------------------------------

    suspend fun fetchAdminAlerts(): SupabaseResult<List<AdminAlert>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "admin_alerts",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            AdminAlert(
                                id = o.optString("id"),
                                titleAr = o.optString("title_ar"),
                                detailAr = o.optString("detail_ar"),
                                categoryAr = o.optString("category_ar"),
                                severityHigh = o.optBoolean("severity_high", false),
                                resolved = o.optBoolean("resolved", false),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun resolveAdminAlert(alertId: String): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        return client.patch(
            "admin_alerts",
            mapOf("id" to "eq.$alertId"),
            JSONObject().apply { put("resolved", true) },
        )
    }

    // ------------------------------------------------------------------------
    // Cooperative & Carrier Document Verification Pipeline
    // ------------------------------------------------------------------------

    suspend fun fetchProfileVerificationStatus(): SupabaseResult<VerificationStatus> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "profiles",
            queryParams = mapOf("select" to "is_verified,verification_status", "id" to "eq.$uid", "limit" to "1"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val o = res.data.optJSONObject(0)
                val status = VerificationStatus.fromBackend(
                    raw = o?.optString("verification_status"),
                    isVerifiedFlag = o?.optBoolean("is_verified", false) == true,
                )
                SupabaseResult.Success(status)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun fetchVerificationSubmissions(): SupabaseResult<List<VerificationSubmission>> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "verification_submissions",
            queryParams = mapOf("select" to "*", "user_id" to "eq.$uid", "order" to "created_at.desc", "limit" to "20"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            VerificationSubmission(
                                id = o.optString("id"),
                                role = UserRole.fromBackend(o.optString("role")) ?: UserRole.FARMER,
                                docTypeAr = o.optString("doc_type_ar", "وثيقة توثيق"),
                                docNumber = o.optString("doc_number"),
                                docUrl = o.optString("doc_url"),
                                status = VerificationStatus.fromBackend(o.optString("status")),
                                dateLabel = o.optString("created_at").take(10),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun submitVerificationDocument(
        submissionId: String,
        role: UserRole,
        docTypeAr: String,
        docNumber: String,
        docUrl: String,
    ): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val rpcRes = client.rpc(
            functionName = "submit_verification_doc_rpc",
            params = JSONObject().apply {
                put("p_id", submissionId)
                put("p_role", role.name)
                put("p_doc_type_ar", docTypeAr)
                put("p_doc_number", docNumber)
                put("p_doc_url", docUrl)
            },
        )
        return when (rpcRes) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(rpcRes.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر إرسال الوثيقة"))
                } else {
                    SupabaseResult.Success(Unit)
                }
            }
            is SupabaseResult.Error -> {
                if (rpcRes.code == 404 || rpcRes.message.contains("submit_verification_doc_rpc", ignoreCase = true)) {
                    client.insert(
                        "verification_submissions",
                        JSONObject().apply {
                            put("id", submissionId)
                            put("user_id", uid)
                            put("role", role.name)
                            put("doc_type_ar", docTypeAr)
                            put("doc_number", docNumber)
                            put("doc_url", docUrl)
                            put("status", "PENDING")
                        },
                        upsert = true,
                    )
                } else {
                    rpcRes
                }
            }
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    data class ProfileAccountMeta(
        val backendRole: String,
        val isAdmin: Boolean,
        val verificationStatus: VerificationStatus,
        val accountStatus: AdminUserAccountStatus = AdminUserAccountStatus.ACTIVE,
        val statusReasonAr: String = "",
    )

    suspend fun fetchProfileAccountMeta(): SupabaseResult<ProfileAccountMeta> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "profiles",
            queryParams = mapOf(
                "select" to "role,is_verified,verification_status,account_status,status_reason_ar",
                "id" to "eq.$uid",
                "limit" to "1",
            ),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val o = res.data.optJSONObject(0)
                val rawRole = o?.optString("role").orEmpty().trim().uppercase()
                val status = VerificationStatus.fromBackend(
                    raw = o?.optString("verification_status"),
                    isVerifiedFlag = o?.optBoolean("is_verified", false) == true,
                )
                val accountStatus = try {
                    AdminUserAccountStatus.valueOf(
                        o?.optString("account_status", "ACTIVE").orEmpty().ifBlank { "ACTIVE" }.uppercase()
                    )
                } catch (_: Exception) {
                    AdminUserAccountStatus.ACTIVE
                }
                SupabaseResult.Success(
                    ProfileAccountMeta(
                        backendRole = rawRole,
                        isAdmin = rawRole == "ADMIN",
                        verificationStatus = status,
                        accountStatus = accountStatus,
                        statusReasonAr = o?.optString("status_reason_ar").orEmpty().takeIf { it != "null" }.orEmpty(),
                    )
                )
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun fetchAdminVerifications(): SupabaseResult<List<AdminVerificationItem>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val rpcRes = client.rpc("admin_list_pending_verifications_rpc", JSONObject())
        return when (rpcRes) {
            is SupabaseResult.Success -> {
                val root = runCatching { JSONObject(rpcRes.data) }.getOrNull()
                if (root != null && !root.optBoolean("ok", true)) {
                    return SupabaseResult.Error(root.optString("error", "يتطلب صلاحيات الإدارة"))
                }
                val arr = root?.optJSONArray("items") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            AdminVerificationItem(
                                id = o.optString("id"),
                                userName = o.optString("user_name", "مستخدم"),
                                userPhone = o.optString("user_phone"),
                                role = UserRole.fromBackend(o.optString("role")) ?: UserRole.FARMER,
                                docTypeAr = o.optString("doc_type_ar", "وثيقة توثيق"),
                                docNumber = o.optString("doc_number"),
                                docUrl = o.optString("doc_url"),
                                status = VerificationStatus.fromBackend(o.optString("status")),
                                dateLabel = o.optString("created_at", "اليوم"),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> rpcRes
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun reviewVerificationAsAdmin(
        submissionId: String,
        approve: Boolean,
        note: String = "",
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.rpc(
            "admin_review_verification_rpc",
            JSONObject().apply {
                put("p_submission_id", submissionId)
                put("p_approve", approve)
                put("p_note", note)
            },
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر تنفيذ المراجعة"))
                } else {
                    SupabaseResult.Success(Unit)
                }
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun fetchAdminPendingWithdrawals(): SupabaseResult<List<PendingWithdrawalAdminItem>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val rpcRes = client.rpc("admin_list_pending_withdrawals_rpc", JSONObject())
        return when (rpcRes) {
            is SupabaseResult.Success -> {
                val root = runCatching { JSONObject(rpcRes.data) }.getOrNull()
                if (root != null && !root.optBoolean("ok", true)) {
                    return SupabaseResult.Error(root.optString("error", "يتطلب صلاحيات الإدارة"))
                }
                val arr = root?.optJSONArray("items") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val roleLabel = UserRole.fromBackend(o.optString("role"))?.labelAr ?: o.optString("role", "مستخدم")
                        add(
                            PendingWithdrawalAdminItem(
                                id = o.optString("id"),
                                userName = o.optString("user_name", "مستخدم"),
                                userPhone = o.optString("user_phone"),
                                roleLabelAr = roleLabel,
                                titleAr = o.optString("title_ar", "طلب سحب رصيد"),
                                amountMad = o.optDouble("amount_mad", 0.0),
                                statusAr = o.optString("status_ar", "قيد التحويل"),
                                dateLabel = o.optString("created_at", "اليوم"),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> rpcRes
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun reviewWithdrawalAsAdmin(
        txId: String,
        approve: Boolean,
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.rpc(
            "admin_approve_withdrawal_rpc",
            JSONObject().apply {
                put("p_tx_id", txId)
                put("p_approve", approve)
            },
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر تحديث طلب السحب"))
                } else {
                    SupabaseResult.Success(Unit)
                }
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    fun computeServerWalletBalance(transactions: List<WalletTransaction>): Double =
        transactions.sumOf { if (it.isCredit) it.amountMad else -it.amountMad }.coerceAtLeast(0.0)

    // ------------------------------------------------------------------------
    // Wholesale Prices, Cold Storage, Escrow Disputes & Mutual Ratings
    // ------------------------------------------------------------------------

    suspend fun fetchWholesalePrices(): SupabaseResult<List<WholesalePriceEntry>> {
        val res = client.selectArray(
            table = "wholesale_market_prices",
            queryParams = mapOf("select" to "*", "order" to "city.asc"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        val city = try {
                            WholesaleMarketCity.valueOf(o.optString("city", "CASABLANCA"))
                        } catch (_: Exception) {
                            WholesaleMarketCity.CASABLANCA
                        }
                        add(
                            WholesalePriceEntry(
                                id = o.optString("id"),
                                city = city,
                                cropNameAr = o.optString("crop_name_ar"),
                                unitAr = o.optString("unit_ar", "كغ"),
                                minPriceMad = o.optDouble("min_price_mad", 0.0),
                                maxPriceMad = o.optDouble("max_price_mad", 0.0),
                                avgPriceMad = o.optDouble("avg_price_mad", 0.0),
                                trendPercent = o.optDouble("trend_percent", 0.0),
                                updatedLabel = o.optString("updated_label", "اليوم"),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun fetchColdStorageHubs(): SupabaseResult<List<ColdStorageHub>> {
        val res = client.selectArray(
            table = "cold_storage_hubs",
            queryParams = mapOf("select" to "*", "order" to "region_ar.asc"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            ColdStorageHub(
                                id = o.optString("id"),
                                nameAr = o.optString("name_ar"),
                                regionAr = o.optString("region_ar"),
                                cityAr = o.optString("city_ar"),
                                capacityTons = o.optInt("capacity_tons", 0),
                                availableTons = o.optInt("available_tons", 0),
                                tempRangeLabel = o.optString("temp_range_label", "0°C - 6°C"),
                                ratePerTonDayMad = o.optDouble("rate_per_ton_day_mad", 25.0),
                                hasPackingStation = o.optBoolean("has_packing_station", true),
                                phone = o.optString("phone"),
                                certificationAr = o.optString("certification_ar", "ONSSA"),
                                isActive = o.optBoolean("is_active", true),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertColdStorageBooking(booking: ColdStorageBooking): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", booking.id)
            put("hub_id", booking.hubId)
            put("hub_name_ar", booking.hubNameAr)
            put("user_id", uid)
            put("crop_name_ar", booking.cropNameAr)
            put("quantity_tons", booking.quantityTons)
            put("duration_days", booking.durationDays)
            put("total_mad", booking.totalMad)
            put("status_ar", booking.statusAr)
        }
        return client.insert("cold_storage_bookings", body)
    }

    suspend fun fetchEscrowDisputes(): SupabaseResult<List<EscrowDispute>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "escrow_disputes",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc", "limit" to "50"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        val reason = try {
                            DisputeReason.valueOf(o.optString("reason", "WEIGHT_MISMATCH"))
                        } catch (_: Exception) {
                            DisputeReason.WEIGHT_MISMATCH
                        }
                        val status = try {
                            DisputeStatus.valueOf(o.optString("status", "OPEN"))
                        } catch (_: Exception) {
                            DisputeStatus.OPEN
                        }
                        add(
                            EscrowDispute(
                                id = o.optString("id"),
                                orderId = o.optString("order_id"),
                                openedByName = o.optString("opened_by_name"),
                                counterpartName = o.optString("counterpart_name"),
                                reason = reason,
                                description = o.optString("description"),
                                disputedAmountMad = o.optDouble("disputed_amount_mad", 0.0),
                                evidencePhotoUri = o.optString("evidence_photo_url").takeIf { it.startsWith("https://") },
                                status = status,
                                adminNote = o.optString("admin_note").takeIf { it.isNotBlank() && it != "null" },
                                createdAtLabel = o.optString("created_at").take(10),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertEscrowDispute(dispute: EscrowDispute, evidenceUrl: String? = null): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", dispute.id)
            put("order_id", dispute.orderId)
            put("opened_by", uid)
            put("opened_by_name", dispute.openedByName)
            put("counterpart_name", dispute.counterpartName)
            put("reason", dispute.reason.name)
            put("description", dispute.description)
            put("disputed_amount_mad", dispute.disputedAmountMad)
            if (!evidenceUrl.isNullOrBlank()) put("evidence_photo_url", evidenceUrl)
            put("status", dispute.status.name)
        }
        return client.insert("escrow_disputes", body)
    }

    suspend fun resolveDisputeAsAdmin(
        disputeId: String,
        resolution: DisputeStatus,
        note: String,
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.rpc(
            "resolve_escrow_dispute_rpc",
            JSONObject().apply {
                put("p_dispute_id", disputeId)
                put("p_resolution", resolution.name)
                put("p_admin_note", note)
            },
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر حل النزاع"))
                } else {
                    SupabaseResult.Success(Unit)
                }
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertMutualRating(rating: MutualRating): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", rating.id)
            put("order_id", rating.orderId)
            put("from_user_id", uid)
            put("from_name", rating.fromName)
            put("from_role", rating.fromRole.name)
            put("to_name", rating.toName)
            put("to_role", rating.toRole.name)
            put("stars", rating.stars.coerceIn(1, 5))
            put("comment", rating.comment)
        }
        return client.insert("mutual_ratings", body)
    }

    suspend fun fetchMutualRatings(): SupabaseResult<List<MutualRating>> {
        val res = client.selectArray(
            table = "mutual_ratings",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc", "limit" to "50"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            MutualRating(
                                id = o.optString("id"),
                                orderId = o.optString("order_id"),
                                fromName = o.optString("from_name"),
                                fromRole = UserRole.fromBackend(o.optString("from_role")) ?: UserRole.TRADER,
                                toName = o.optString("to_name"),
                                toRole = UserRole.fromBackend(o.optString("to_role")) ?: UserRole.FARMER,
                                stars = o.optInt("stars", 5),
                                comment = o.optString("comment"),
                                createdAtLabel = o.optString("created_at").take(10),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    // ------------------------------------------------------------------------
    // Cooperative Growth, Trust & Smart Farming Cloud APIs
    // ------------------------------------------------------------------------

    suspend fun fetchGroupInputDeals(): SupabaseResult<List<GroupInputDeal>> {
        val res = client.selectArray(
            table = "group_input_deals",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        val cat = try {
                            InputCategory.valueOf(o.optString("category", "FERTILIZER"))
                        } catch (_: Exception) {
                            InputCategory.FERTILIZER
                        }
                        add(
                            GroupInputDeal(
                                id = o.optString("id"),
                                titleAr = o.optString("title_ar"),
                                supplierAr = o.optString("supplier_ar"),
                                regionAr = o.optString("region_ar"),
                                category = cat,
                                unitAr = o.optString("unit_ar", "كيس 50 كغ"),
                                marketPriceMad = o.optDouble("market_price_mad", 0.0),
                                factoryPriceMad = o.optDouble("factory_price_mad", 0.0),
                                targetQty = o.optInt("target_qty", 100),
                                pledgedQty = o.optInt("pledged_qty", 0),
                                participantsCount = o.optInt("participants_count", 0),
                                deadlineLabel = o.optString("deadline_label", "خلال 5 أيام"),
                                isOpen = o.optBoolean("is_open", true),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun joinGroupInputDealAtomic(dealId: String, quantity: Int): SupabaseResult<Pair<Int, Int>> {
        if (client.session == null) return SupabaseResult.Error("يرجى تسجيل الدخول أولاً")
        val res = client.rpc(
            "join_group_input_deal_rpc",
            JSONObject().apply {
                put("p_deal_id", dealId)
                put("p_quantity", quantity)
            },
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر الانضمام للصفقة"))
                } else {
                    SupabaseResult.Success(
                        (obj?.optInt("pledged_qty", 0) ?: 0) to (obj?.optInt("participants_count", 0) ?: 0)
                    )
                }
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun updateGroupInputDealOpen(dealId: String, isOpen: Boolean): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        return client.patch(
            table = "group_input_deals",
            queryParams = mapOf("id" to "eq.$dealId"),
            body = JSONObject().put("is_open", isOpen),
        )
    }

    suspend fun fetchPreHarvestContracts(): SupabaseResult<List<PreHarvestContract>> {
        val res = client.selectArray(
            table = "pre_harvest_contracts",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        val freq = try {
                            ContractFrequency.valueOf(o.optString("frequency", "WEEKLY"))
                        } catch (_: Exception) {
                            ContractFrequency.WEEKLY
                        }
                        val status = try {
                            SupplyContractStatus.valueOf(o.optString("status", "OPEN"))
                        } catch (_: Exception) {
                            SupplyContractStatus.OPEN
                        }
                        add(
                            PreHarvestContract(
                                id = o.optString("id"),
                                buyerNameAr = o.optString("buyer_name_ar"),
                                farmerNameAr = o.optString("farmer_name_ar"),
                                cropNameAr = o.optString("crop_name_ar"),
                                qtyPerDeliveryKg = o.optInt("qty_per_delivery_kg", 0),
                                agreedPricePerKgMad = o.optDouble("agreed_price_per_kg_mad", 0.0),
                                frequency = freq,
                                harvestDateLabel = o.optString("harvest_date_label"),
                                regionAr = o.optString("region_ar"),
                                status = status,
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertPreHarvestContract(contract: PreHarvestContract): SupabaseResult<Unit> {
        val uid = client.session?.userId ?: return SupabaseResult.Error("يرجى تسجيل الدخول أولاً")
        val body = JSONObject().apply {
            put("id", contract.id)
            put("created_by", uid)
            put("buyer_name_ar", contract.buyerNameAr)
            put("farmer_name_ar", contract.farmerNameAr)
            put("crop_name_ar", contract.cropNameAr)
            put("qty_per_delivery_kg", contract.qtyPerDeliveryKg)
            put("agreed_price_per_kg_mad", contract.agreedPricePerKgMad)
            put("frequency", contract.frequency.name)
            put("harvest_date_label", contract.harvestDateLabel)
            put("region_ar", contract.regionAr)
            put("status", contract.status.name)
        }
        return client.insert("pre_harvest_contracts", body)
    }

    suspend fun updatePreHarvestContractStatus(contractId: String, status: SupplyContractStatus): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        return client.patch(
            table = "pre_harvest_contracts",
            queryParams = mapOf("id" to "eq.$contractId"),
            body = JSONObject().put("status", status.name),
        )
    }

    suspend fun fetchMachineryListings(): SupabaseResult<List<MachineryListing>> {
        val res = client.selectArray(
            table = "machinery_listings",
            queryParams = mapOf("select" to "*", "order" to "region_ar.asc"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        val type = try {
                            MachineryType.valueOf(o.optString("type", "TRACTOR"))
                        } catch (_: Exception) {
                            MachineryType.TRACTOR
                        }
                        add(
                            MachineryListing(
                                id = o.optString("id"),
                                titleAr = o.optString("title_ar"),
                                type = type,
                                ownerNameAr = o.optString("owner_name_ar"),
                                ownerPhone = o.optString("owner_phone"),
                                regionAr = o.optString("region_ar"),
                                pricePerDayMad = o.optDouble("price_per_day_mad", 0.0),
                                pricePerHaMad = o.optDouble("price_per_ha_mad", 0.0),
                                specsAr = o.optString("specs_ar"),
                                rating = o.optDouble("rating", 4.8),
                                available = o.optBoolean("available", true),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun fetchMachineryBookings(): SupabaseResult<List<MachineryBooking>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "machinery_bookings",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            MachineryBooking(
                                id = o.optString("id"),
                                listingId = o.optString("listing_id"),
                                listingTitleAr = o.optString("listing_id"),
                                unitLabel = o.optString("unit_label"),
                                quantity = o.optInt("quantity", 1),
                                totalMad = o.optDouble("total_mad", 0.0),
                                dateLabel = o.optString("date_label"),
                                statusAr = o.optString("status_ar", "مؤكد مبدئياً"),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun bookMachineryAtomic(
        listingId: String,
        unitLabel: String,
        quantity: Int,
        dateLabel: String,
    ): SupabaseResult<Pair<String, Double>> {
        if (client.session == null) return SupabaseResult.Error("يرجى تسجيل الدخول للحجز")
        val res = client.rpc(
            "book_machinery_rpc",
            JSONObject().apply {
                put("p_listing_id", listingId)
                put("p_unit_label", unitLabel)
                put("p_quantity", quantity)
                put("p_date_label", dateLabel)
            },
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر إتمام حجز الآلية"))
                } else {
                    SupabaseResult.Success(
                        (obj?.optString("id").orEmpty()) to (obj?.optDouble("total_mad", 0.0) ?: 0.0)
                    )
                }
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun updateMachineryAvailable(listingId: String, available: Boolean): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        return client.patch(
            table = "machinery_listings",
            queryParams = mapOf("id" to "eq.$listingId"),
            body = JSONObject().put("available", available),
        )
    }

    suspend fun updateColdStorageHubActive(hubId: String, isActive: Boolean): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        return client.patch(
            table = "cold_storage_hubs",
            queryParams = mapOf("id" to "eq.$hubId"),
            body = JSONObject().put("is_active", isActive),
        )
    }

    suspend fun fetchFlashAuctions(): SupabaseResult<List<FlashAuction>> {
        val res = client.selectArray(
            table = "flash_auctions",
            queryParams = mapOf("select" to "*", "order" to "ends_at.asc"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val now = System.currentTimeMillis()
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        val endsAtMillis = runCatching {
                            val raw = o.optString("ends_at")
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && raw.isNotBlank()) {
                                java.time.OffsetDateTime.parse(raw).toInstant().toEpochMilli()
                            } else {
                                now + 4 * 3_600_000L
                            }
                        }.getOrDefault(now + 4 * 3_600_000L)
                        val minutesRemaining = ((endsAtMillis - now) / 60_000L).toInt().coerceAtLeast(0)
                        add(
                            FlashAuction(
                                id = o.optString("id"),
                                cropNameAr = o.optString("crop_name_ar"),
                                sellerNameAr = o.optString("seller_name_ar"),
                                regionAr = o.optString("region_ar"),
                                weightKg = o.optInt("weight_kg", 0),
                                startPriceMad = o.optDouble("start_price_mad", 0.0),
                                currentBidMad = o.optDouble("current_bid_mad", 0.0),
                                highestBidderName = o.optString("highest_bidder_name"),
                                bidsCount = o.optInt("bids_count", 0),
                                minutesRemaining = minutesRemaining,
                                urgencyNoteAr = o.optString("urgency_note_ar", "حصاد اليوم — تصفية سريعة"),
                                isClosed = o.optBoolean("is_closed", false),
                                isPaused = o.optBoolean("is_paused", false),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun placeFlashAuctionBidAtomic(
        auctionId: String,
        bidderName: String,
        amountMad: Double,
    ): SupabaseResult<Pair<Double, Int>> {
        if (client.session == null) return SupabaseResult.Error("يرجى تسجيل الدخول للمزايدة")
        val res = client.rpc(
            "place_flash_auction_bid_rpc",
            JSONObject().apply {
                put("p_auction_id", auctionId)
                put("p_bidder_name", bidderName)
                put("p_amount_mad", amountMad)
            },
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر تسجيل المزايدة"))
                } else {
                    SupabaseResult.Success(
                        (obj?.optDouble("current_bid_mad", amountMad) ?: amountMad) to
                            (obj?.optInt("bids_count", 1) ?: 1)
                    )
                }
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun updateFlashAuctionPaused(auctionId: String, isPaused: Boolean): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        return client.patch(
            table = "flash_auctions",
            queryParams = mapOf("id" to "eq.$auctionId"),
            body = JSONObject().put("is_paused", isPaused),
        )
    }

    suspend fun updateFlashAuctionClosed(auctionId: String, isClosed: Boolean): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        return client.patch(
            table = "flash_auctions",
            queryParams = mapOf("id" to "eq.$auctionId"),
            body = JSONObject().put("is_closed", isClosed),
        )
    }

    suspend fun extendFlashAuctionAsAdmin(auctionId: String, extraHours: Int = 2): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.rpc(
            "admin_extend_flash_auction_rpc",
            JSONObject().apply {
                put("p_auction_id", auctionId)
                put("p_extra_hours", extraHours)
            },
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر تمديد المزاد"))
                } else {
                    SupabaseResult.Success(Unit)
                }
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun applyReferralCodeAtomic(referrerCode: String): SupabaseResult<Int> {
        if (client.session == null) return SupabaseResult.Error("يرجى تسجيل الدخول لتفعيل كود الدعوة")
        val res = client.rpc(
            "apply_referral_code_rpc",
            JSONObject().put("p_referrer_code", referrerCode),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر تفعيل كود الدعوة"))
                } else {
                    SupabaseResult.Success(obj?.optInt("discount_pct", 5) ?: 5)
                }
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    // ------------------------------------------------------------------------
    // Persistent Platform Settings, Admin Users, Wholesale & Audit Logs
    // ------------------------------------------------------------------------

    suspend fun fetchPlatformSettings(): SupabaseResult<PlatformSettingsPayload> {
        val res = client.selectArray(
            table = "platform_settings",
            queryParams = mapOf("select" to "*", "id" to "eq.default", "limit" to "1"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val o = res.data.optJSONObject(0)
                    ?: return SupabaseResult.Success(PlatformSettingsPayload())
                SupabaseResult.Success(
                    PlatformSettingsPayload(
                        featureFlags = AdminFeatureFlags(
                            flashAuctionsEnabled = o.optBoolean("flash_auctions_enabled", true),
                            groupInputBuyEnabled = o.optBoolean("group_input_buy_enabled", true),
                            preHarvestContractsEnabled = o.optBoolean("pre_harvest_contracts_enabled", true),
                            machineryRentalEnabled = o.optBoolean("machinery_rental_enabled", true),
                            coldStorageEnabled = o.optBoolean("cold_storage_enabled", true),
                            wholesalePricesEnabled = o.optBoolean("wholesale_prices_enabled", true),
                            qrPassportEnabled = o.optBoolean("qr_passport_enabled", true),
                            referralProgramEnabled = o.optBoolean("referral_program_enabled", true),
                            simpleVoiceModeEnabled = o.optBoolean("simple_voice_mode_enabled", true),
                            maintenanceModeEnabled = o.optBoolean("maintenance_mode_enabled", false),
                        ),
                        feeConfig = AdminFeeConfig(
                            commissionPct = o.optDouble("commission_pct", 3.5),
                            transportBaseFeeMad = o.optDouble("transport_base_fee_mad", 250.0),
                            escrowHoldHours = o.optInt("escrow_hold_hours", 48),
                            referralDiscountPct = o.optInt("referral_discount_pct", 5),
                        ),
                    )
                )
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun updatePlatformSettingsAsAdmin(
        flags: AdminFeatureFlags,
        fees: AdminFeeConfig,
        auditActionAr: String = "تحديث إعدادات المنصة",
        auditReasonAr: String = "",
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.rpc(
            "admin_update_platform_settings_rpc",
            JSONObject().apply {
                put("p_flash_auctions_enabled", flags.flashAuctionsEnabled)
                put("p_group_input_buy_enabled", flags.groupInputBuyEnabled)
                put("p_pre_harvest_contracts_enabled", flags.preHarvestContractsEnabled)
                put("p_machinery_rental_enabled", flags.machineryRentalEnabled)
                put("p_cold_storage_enabled", flags.coldStorageEnabled)
                put("p_wholesale_prices_enabled", flags.wholesalePricesEnabled)
                put("p_qr_passport_enabled", flags.qrPassportEnabled)
                put("p_referral_program_enabled", flags.referralProgramEnabled)
                put("p_simple_voice_mode_enabled", flags.simpleVoiceModeEnabled)
                put("p_maintenance_mode_enabled", flags.maintenanceModeEnabled)
                put("p_commission_pct", fees.commissionPct)
                put("p_transport_base_fee_mad", fees.transportBaseFeeMad)
                put("p_escrow_hold_hours", fees.escrowHoldHours)
                put("p_referral_discount_pct", fees.referralDiscountPct)
                put("p_audit_action_ar", auditActionAr)
                put("p_audit_reason_ar", auditReasonAr)
            },
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر حفظ الإعدادات"))
                } else {
                    SupabaseResult.Success(Unit)
                }
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun fetchAdminUsers(): SupabaseResult<List<AdminManagedUser>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.rpc("admin_list_users_rpc", JSONObject())
        return when (res) {
            is SupabaseResult.Success -> {
                val root = runCatching { JSONObject(res.data) }.getOrNull()
                if (root != null && !root.optBoolean("ok", true)) {
                    return SupabaseResult.Error(root.optString("error", "يتطلب صلاحيات الإدارة"))
                }
                val arr = root?.optJSONArray("items") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val status = try {
                            AdminUserAccountStatus.valueOf(o.optString("account_status", "ACTIVE"))
                        } catch (_: Exception) {
                            AdminUserAccountStatus.ACTIVE
                        }
                        add(
                            AdminManagedUser(
                                id = o.optString("id"),
                                nameAr = o.optString("name_ar", "مستخدم"),
                                phone = o.optString("phone"),
                                regionAr = o.optString("region_ar", "سوس ماسة"),
                                role = UserRole.fromBackend(o.optString("role")) ?: UserRole.TRADER,
                                verificationStatus = VerificationStatus.fromBackend(o.optString("verification_status")),
                                status = status,
                                rating = o.optDouble("rating", 4.8),
                                ordersCount = o.optInt("orders_count", 0),
                                statusReasonAr = o.optString("status_reason_ar"),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun updateAdminUserStatus(
        userId: String,
        status: AdminUserAccountStatus,
        reasonAr: String,
    ): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.rpc(
            "admin_update_user_status_rpc",
            JSONObject().apply {
                put("p_user_id", userId)
                put("p_status", status.name)
                put("p_reason_ar", reasonAr)
            },
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val obj = runCatching { JSONObject(res.data) }.getOrNull()
                if (obj != null && !obj.optBoolean("ok", true)) {
                    SupabaseResult.Error(obj.optString("error", "تعذر تحديث حالة المستخدم"))
                } else {
                    SupabaseResult.Success(Unit)
                }
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun fetchAdminAuditLogs(): SupabaseResult<List<AdminAuditEntry>> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.selectArray(
            table = "admin_audit_logs",
            queryParams = mapOf("select" to "*", "order" to "created_at.desc", "limit" to "60"),
        )
        return when (res) {
            is SupabaseResult.Success -> {
                val list = buildList {
                    for (i in 0 until res.data.length()) {
                        val o = res.data.optJSONObject(i) ?: continue
                        add(
                            AdminAuditEntry(
                                id = o.optString("id"),
                                actionLabelAr = o.optString("action_label_ar"),
                                targetLabelAr = o.optString("target_label_ar"),
                                reasonAr = o.optString("reason_ar"),
                                timeLabel = o.optString("created_at").take(16).replace("T", " "),
                            )
                        )
                    }
                }
                SupabaseResult.Success(list)
            }
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun logAdminAudit(actionLabelAr: String, targetLabelAr: String, reasonAr: String = ""): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val res = client.rpc(
            "admin_log_audit_rpc",
            JSONObject().apply {
                put("p_action_label_ar", actionLabelAr)
                put("p_target_label_ar", targetLabelAr)
                put("p_reason_ar", reasonAr)
            },
        )
        return when (res) {
            is SupabaseResult.Success -> SupabaseResult.Success(Unit)
            is SupabaseResult.Error -> res
            SupabaseResult.NotConfigured -> SupabaseResult.NotConfigured
        }
    }

    suspend fun insertWholesalePriceAsAdmin(entry: WholesalePriceEntry): SupabaseResult<Unit> {
        if (client.session == null) return SupabaseResult.Error("غير مسجل الدخول")
        val body = JSONObject().apply {
            put("id", entry.id)
            put("city", entry.city.name)
            put("crop_name_ar", entry.cropNameAr)
            put("unit_ar", entry.unitAr)
            put("min_price_mad", entry.minPriceMad)
            put("max_price_mad", entry.maxPriceMad)
            put("avg_price_mad", entry.avgPriceMad)
            put("trend_percent", entry.trendPercent)
            put("updated_label", entry.updatedLabel)
        }
        return client.insert("wholesale_market_prices", body)
    }

    // ------------------------------------------------------------------------
    // JSON Mappers
    // ------------------------------------------------------------------------

    private fun mapProducts(arr: JSONArray): List<Product> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val catId = o.optString("category_id", "produce")
            val remoteImg = o.optString("image_url").takeIf { it.startsWith("https://") }
            val galleryArr = o.optJSONArray("image_urls")
            val gallery = buildList {
                if (galleryArr != null) {
                    for (j in 0 until galleryArr.length()) {
                        val u = galleryArr.optString(j)
                        if (u.startsWith("https://")) add(u)
                    }
                }
                if (isEmpty() && remoteImg != null) add(remoteImg)
            }
            add(
                Product(
                    id = o.optString("id"),
                    nameAr = o.optString("name_ar"),
                    subtitleAr = o.optString("subtitle_ar"),
                    categoryId = catId,
                    priceMad = o.optDouble("price_mad", 0.0),
                    originalPriceMad = if (o.isNull("original_price_mad")) null else o.optDouble("original_price_mad"),
                    unitAr = o.optString("unit_ar", "كغ"),
                    badgeText = o.optString("badge_text").takeIf { it.isNotBlank() && it != "null" } ?: "مباشر",
                    badgeStyle = try { BadgeStyle.valueOf(o.optString("badge_style", "NEW")) } catch (_: Exception) { BadgeStyle.NEW },
                    imageRes = when (catId) {
                        "honey" -> R.drawable.img_prod_honey
                        "crops" -> R.drawable.img_prod_grains
                        "seeds" -> R.drawable.img_prod_seeds
                        "equipment", "tools" -> R.drawable.img_prod_irrigation
                        "produce" -> R.drawable.img_prod_tomatoes
                        else -> R.drawable.img_prod_grains
                    },
                    originAr = o.optString("origin_ar", "المغرب"),
                    sellerNameAr = o.optString("seller_name_ar", "فلاح معتمد"),
                    certAr = o.optString("cert_ar").takeIf { it.isNotBlank() && it != "null" } ?: "معيار السلامة الصحية ONSSA",
                    stockKg = o.optInt("stock_kg", 0),
                    isFeaturedOffer = o.optBoolean("is_featured_offer", false),
                    descriptionAr = o.optString("description_ar"),
                    imageUri = remoteImg ?: gallery.firstOrNull(),
                    sellerId = o.optString("seller_id").takeIf { it.isNotBlank() && it != "null" },
                    imageUris = gallery,
                    qualityGrade = o.optString("quality_grade").takeIf { it.isNotBlank() && it != "null" } ?: "ممتاز (Calibre A)",
                    harvestDate = o.optString("harvest_date").takeIf { it.isNotBlank() && it != "null" },
                    minOrderQty = o.optInt("min_order_qty", 1).coerceAtLeast(1),
                    wholesalePriceMad = if (o.isNull("wholesale_price_mad")) null else o.optDouble("wholesale_price_mad"),
                    deliveryOption = o.optString("delivery_option").takeIf { it.isNotBlank() && it != "null" } ?: "متوفر الشحن",
                    onssaCertNumber = o.optString("onssa_cert_number").takeIf { it.isNotBlank() && it != "null" },
                    onssaCertUrl = o.optString("onssa_cert_url").takeIf { it.startsWith("https://") },
                    isPaused = o.optBoolean("is_paused", false),
                    harvestReadiness = o.optString("harvest_readiness").takeIf { it.isNotBlank() && it != "null" } ?: "جاهز للجني فوراً",
                    allowGroupTransport = o.optBoolean("allow_group_transport", true),
                )
            )
        }
    }

    private fun mapOrders(arr: JSONArray): List<FellahOrder> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val status = try {
                OrderStatus.valueOf(o.optString("status", "PROCESSING"))
            } catch (_: Exception) {
                OrderStatus.PROCESSING
            }
            add(
                FellahOrder(
                    id = o.optString("id"),
                    dateLabel = o.optString("created_at").take(10),
                    status = status,
                    etaLabel = o.optString("eta_label").takeIf { it.isNotBlank() && it != "null" },
                    sellerAr = o.optString("seller_ar", "تعاونية فلاحية"),
                    itemsSummaryAr = o.optString("items_summary_ar"),
                    itemsCountLabel = o.optString("items_count_label", "1 منتج"),
                    totalMad = o.optDouble("total_mad", 0.0),
                    subtotalMad = o.optDouble("subtotal_mad", 0.0),
                    deliveryFeeMad = o.optDouble("delivery_fee_mad", 0.0),
                    discountMad = o.optDouble("discount_mad", 0.0),
                    ratingGiven = if (o.isNull("rating_given")) null else o.optInt("rating_given"),
                    ratingComment = o.optString("rating_comment").takeIf { it.isNotBlank() && it != "null" },
                    cancelReason = o.optString("cancel_reason").takeIf { it.isNotBlank() && it != "null" },
                    paymentLabel = o.optString("payment_label", "الدفع نقدًا عند الاستلام (COD)"),
                    paymentTerm = try {
                        PaymentTermOption.valueOf(o.optString("payment_term", "CASH_COD"))
                    } catch (_: Exception) {
                        PaymentTermOption.CASH_COD
                    },
                    transferReceiptUri = o.optString("transfer_receipt_url").takeIf { it.isNotBlank() && it != "null" },
                    payoutReferenceCode = o.optString("payout_ref_code").takeIf { it.isNotBlank() && it != "null" },
                    deliveryPin = o.optString("delivery_pin").takeIf { it.isNotBlank() && it != "null" },
                )
            )
        }
    }
}
