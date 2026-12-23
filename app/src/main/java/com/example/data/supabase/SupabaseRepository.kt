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

    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        role: UserRole,
    ): SupabaseResult<SupabaseSession?> =
        client.signUp(email, password, fullName, role.name)

    suspend fun signOut(): SupabaseResult<Unit> = client.signOut()

    suspend fun resetPassword(email: String): SupabaseResult<Unit> = client.resetPassword(email)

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
        val body = JSONObject().apply {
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
        return client.insert("orders", body)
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
        val body = JSONObject().apply {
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
        return client.insert("shipments", body)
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
                                feeMad = o.optDouble("fee_mad", 0.0),
                                status = o.optString("status", "OPEN"),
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
                )
            )
        }
    }
}
