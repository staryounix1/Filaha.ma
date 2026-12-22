package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.*
import com.example.state.formatMad
import com.example.ui.components.*
import com.example.ui.theme.*

/**
 * Sheet #3: AccountCoreSheet (fellah_market_14 part 1) — 4 tabs: addresses, payments, notifications, profile
 */
@Composable
fun AccountCoreSheet(
    initialTab: AccountCoreTab,
    addresses: List<SavedAddress>,
    cards: List<SavedPaymentCard>,
    prefs: NotificationPreferences,
    userName: String,
    userPhone: String,
    userEmail: String,
    onDismiss: () -> Unit,
    onSetDefaultAddress: (String) -> Unit,
    onSaveAddress: (city: String, district: String, street: String, phone: String) -> Unit,
    onAddCard: (number: String, expiry: String) -> Unit,
    onDeleteCard: (String) -> Unit,
    onSavePrefs: (NotificationPreferences) -> Unit,
    onSaveProfile: (name: String, phone: String, email: String) -> Unit,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    // Address form
    var city by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var addrPhone by remember { mutableStateOf(userPhone) }

    // Card form
    var cardNum by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv by remember { mutableStateOf("") }

    // Prefs
    var localPrefs by remember(prefs) { mutableStateOf(prefs) }

    // Profile form
    var editName by remember(userName) { mutableStateOf(userName) }
    var editPhone by remember(userPhone) { mutableStateOf(userPhone) }
    var editEmail by remember(userEmail) { mutableStateOf(userEmail) }

    FellahSheetContainer(
        onDismiss = onDismiss,
        topPills = {
            FellahSheetTabPills(
                items = AccountCoreTab.entries,
                selected = activeTab,
                labelProvider = { it.labelAr },
                onSelect = { activeTab = it },
            )
        },
    ) {
        when (activeTab) {
            AccountCoreTab.ADDRESSES -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.LocationOn,
                    title = "عناوين التوصيل",
                    subtitle = "إدارة عناوينك المحفوظة وإضافة عنوان جديد",
                    onClose = onDismiss,
                )

                addresses.forEach { addr ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (addr.isDefault) PrimarySoft else SurfaceLightSheet,
                        border = BorderStroke(1.dp, if (addr.isDefault) PrimaryHarvest else OutlineVariantSheet.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSetDefaultAddress(addr.id) },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.HomeWork, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(addr.labelAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                                    if (addr.isDefault) {
                                        Surface(color = PrimaryHarvest, shape = RoundedCornerShape(999.dp)) {
                                            Text("افتراضي", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                                Text("${addr.districtAr}، ${addr.streetAr}، ${addr.cityAr}", style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(addr.phone, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextSecondarySheet)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SurfaceContainerSheet)
                Text("إضافة عنوان جديد", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("المدينة") }, shape = RoundedCornerShape(14.dp), colors = fellahSheetFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("الحي") }, shape = RoundedCornerShape(14.dp), colors = fellahSheetFieldColors(), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("الشارع ورقم الباب") }, shape = RoundedCornerShape(14.dp), colors = fellahSheetFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = addrPhone, onValueChange = { addrPhone = it }, label = { Text("رقم الهاتف") }, shape = RoundedCornerShape(14.dp), colors = fellahSheetFieldColors(), modifier = Modifier.fillMaxWidth())
                FellahSheetPrimaryButton(
                    text = "حفظ العنوان الجديد",
                    icon = Icons.Rounded.AddLocationAlt,
                    onClick = {
                        onSaveAddress(city, district, street, addrPhone)
                        city = ""; district = ""; street = ""
                    },
                )
            }

            AccountCoreTab.PAYMENTS -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.CreditCard,
                    title = "طرق الدفع المحفوظة",
                    subtitle = "بطاقاتك المؤمنة بتشفير بنكي كامل",
                    onClose = onDismiss,
                )

                cards.forEach { card ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (card.isPrimary) PrimarySoft else SurfaceLightSheet,
                        border = BorderStroke(1.dp, if (card.isPrimary) PrimaryHarvest else OutlineVariantSheet.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SurfaceLowest),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            "${card.brand} •••• ${card.last4}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = TextPrimarySheet,
                                        )
                                    }
                                    if (card.isPrimary) {
                                        Surface(color = PrimaryHarvest, shape = RoundedCornerShape(999.dp)) {
                                            Text("أساسية", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                                Text("تنتهي في ${card.expiry}", style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                            }
                            if (!card.isPrimary) {
                                IconButton(onClick = { onDeleteCard(card.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف البطاقة", tint = ErrorRed)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SurfaceContainerSheet)
                Text("إضافة بطاقة جديدة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                OutlinedTextField(
                    value = cardNum,
                    onValueChange = { if (it.length <= 19) cardNum = it },
                    label = { Text("رقم البطاقة (16 رقم)") },
                    shape = RoundedCornerShape(14.dp),
                    colors = fellahSheetFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cardExpiry, onValueChange = { cardExpiry = it }, label = { Text("MM/YY") }, shape = RoundedCornerShape(14.dp), colors = fellahSheetFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = cardCvv, onValueChange = { if (it.length <= 4) cardCvv = it }, label = { Text("CVV") }, shape = RoundedCornerShape(14.dp), colors = fellahSheetFieldColors(), modifier = Modifier.weight(1f))
                }
                val cardDigits = cardNum.filter { it.isDigit() }
                val cvvDigits = cardCvv.filter { it.isDigit() }
                var cardError by remember { mutableStateOf<String?>(null) }
                if (cardError != null) {
                    Text(cardError!!, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                }
                FellahSheetPrimaryButton(
                    text = "حفظ البطاقة",
                    icon = Icons.Rounded.AddCard,
                    onClick = {
                        when {
                            cardDigits.length < 12 -> cardError = "يرجى إدخال رقم بطاقة صحيح (12 رقم على الأقل)"
                            cardExpiry.length < 4 -> cardError = "يرجى إدخال تاريخ الصلاحية بصيغة MM/YY"
                            cvvDigits.length !in 3..4 -> cardError = "يرجى إدخال رمز CVV المكون من 3 أو 4 أرقام"
                            else -> {
                                cardError = null
                                onAddCard(cardDigits, cardExpiry)
                                cardNum = ""; cardExpiry = ""; cardCvv = ""
                            }
                        }
                    },
                )
            }

            AccountCoreTab.NOTIFICATIONS -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "إعدادات الإشعارات",
                    subtitle = "تحكم في نوع التنبيهات التي تصلك",
                    onClose = onDismiss,
                )

                TogglePrefRow("تحديثات الطلبات والشحن", "حالة التحضير، خروج الموزع، والتسليم", localPrefs.orderUpdates) {
                    localPrefs = localPrefs.copy(orderUpdates = it)
                }
                TogglePrefRow("العروض والتخفيضات الموسمية", "أفضل أسعار الخضر والفواكه يومياً", localPrefs.seasonalOffers) {
                    localPrefs = localPrefs.copy(seasonalOffers = it)
                }
                TogglePrefRow("مناقصات سوق الجملة", "عروض الأسعار وطلبات الشراء B2B", localPrefs.wholesaleTenders) {
                    localPrefs = localPrefs.copy(wholesaleTenders = it)
                }
                TogglePrefRow("رسائل الدعم الفني", "ردود الفريق الفلاحي الفورية", localPrefs.supportMessages) {
                    localPrefs = localPrefs.copy(supportMessages = it)
                }

                FellahSheetPrimaryButton(
                    text = "حفظ التفضيلات",
                    icon = Icons.Rounded.Check,
                    onClick = { onSavePrefs(localPrefs) },
                )
            }

            AccountCoreTab.PROFILE -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Person,
                    title = "معلوماتي الشخصية",
                    subtitle = "تحديث الاسم ورقم الهاتف والبريد الإلكتروني",
                    onClose = onDismiss,
                )

                OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("الاسم الكامل") }, leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = PrimaryHarvest) }, shape = RoundedCornerShape(14.dp), colors = fellahSheetFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, label = { Text("رقم الهاتف") }, leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = PrimaryHarvest) }, shape = RoundedCornerShape(14.dp), colors = fellahSheetFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = editEmail, onValueChange = { editEmail = it }, label = { Text("البريد الإلكتروني") }, leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = PrimaryHarvest) }, shape = RoundedCornerShape(14.dp), colors = fellahSheetFieldColors(), modifier = Modifier.fillMaxWidth())

                FellahSheetPrimaryButton(
                    text = "حفظ التعديلات",
                    icon = Icons.Rounded.Save,
                    onClick = { onSaveProfile(editName, editPhone, editEmail) },
                )
            }
        }
    }
}

@Composable
private fun TogglePrefRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceLightSheet,
        border = BorderStroke(1.dp, SurfaceContainerSheet),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SurfaceLowest,
                    checkedTrackColor = PrimaryHarvest,
                ),
            )
        }
    }
}

/**
 * Sheet #4: AccountExtrasSheet (fellah_market_14 part 2) — 4 tabs: favorites, coupons, settings, legal
 */
@Composable
fun AccountExtrasSheet(
    initialTab: AccountExtrasTab,
    favoriteProducts: List<Product>,
    availableCoupons: List<CouponInfo> = emptyList(),
    selectedLanguage: String,
    darkModeEnabled: Boolean,
    soundEnabled: Boolean,
    appliedCouponCode: String?,
    onDismiss: () -> Unit,
    onAddFavoriteToCart: (Product) -> Unit,
    onRemoveFavorite: (String) -> Unit = {},
    onApplyCoupon: (String) -> Unit,
    onSaveSettings: (lang: String, darkMode: Boolean, soundEnabled: Boolean) -> Unit,
    onCopied: (String) -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var couponInput by remember { mutableStateOf(appliedCouponCode ?: "") }
    var localLang by remember(selectedLanguage) { mutableStateOf(selectedLanguage) }
    var localDark by remember(darkModeEnabled) { mutableStateOf(darkModeEnabled) }
    var localSound by remember(soundEnabled) { mutableStateOf(soundEnabled) }
    val legalTabs = listOf("سياسة الخصوصية", "الشروط والأحكام", "حول التطبيق")
    var selectedLegal by remember { mutableStateOf(legalTabs.first()) }
    val displayFavs = favoriteProducts
    val displayCoupons = availableCoupons.ifEmpty {
        listOf(
            CouponInfo("FELLAH20", "خصم 20% على سلة المحاصيل الطازجة", 20.0, false),
            CouponInfo("FREESHIP", "توصيل مجاني لجميع الطلبات الطازجة", 0.0, true),
        )
    }

    FellahSheetContainer(
        onDismiss = onDismiss,
        topPills = {
            FellahSheetTabPills(
                items = AccountExtrasTab.entries,
                selected = activeTab,
                labelProvider = { it.labelAr },
                onSelect = { activeTab = it },
            )
        },
    ) {
        when (activeTab) {
            AccountExtrasTab.FAVORITES -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Favorite,
                    title = "المنتجات المفضلة",
                    subtitle = "${displayFavs.size} منتجات محفوظة للطلب السريع",
                    onClose = onDismiss,
                    iconTint = ErrorRed,
                    iconBg = ErrorContainerLight,
                )

                if (displayFavs.isEmpty()) {
                    FellahSheetCard {
                        Text(
                            text = "لا توجد منتجات في المفضلة حالياً. اضغط على أيقونة القلب لإضافة منتجاتك المفضلة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondarySheet,
                        )
                    }
                } else {
                    displayFavs.forEach { prod ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceLightSheet,
                            border = BorderStroke(1.dp, SurfaceContainerSheet),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Image(
                                    painter = painterResource(prod.imageRes),
                                    contentDescription = prod.nameAr,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.nameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet, maxLines = 1)
                                    Text(prod.subtitleAr, style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet, maxLines = 1)
                                    Text(formatMad(prod.priceMad), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = PrimaryHarvest)
                                }
                                IconButton(onClick = { onRemoveFavorite(prod.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "إزالة من المفضلة", tint = ErrorRed)
                                }
                                Button(
                                    onClick = { onAddFavoriteToCart(prod) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("أضف", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }

            AccountExtrasTab.COUPONS -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.ConfirmationNumber,
                    title = "الكوبونات والخصومات",
                    subtitle = "أدخل رمز الكوبون أو انسخ أحد العروض النشطة",
                    onClose = onDismiss,
                    iconTint = SecondaryAmber,
                    iconBg = WarningSoft,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = couponInput,
                        onValueChange = { couponInput = it },
                        label = { Text("أدخل كود الخصم") },
                        shape = RoundedCornerShape(14.dp),
                        colors = fellahSheetFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onApplyCoupon(couponInput) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                        modifier = Modifier.height(54.dp),
                    ) {
                        Text("تطبيق", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                displayCoupons.forEach { coupon ->
                    CouponDashedCard(
                        code = coupon.code,
                        title = coupon.descriptionAr.ifBlank {
                            if (coupon.freeShipping) "توصيل مجاني" else "خصم ${coupon.discountPercent.toInt()}%"
                        },
                        expiry = if (appliedCouponCode == coupon.code) "مفعّل حالياً ✓" else "متاح للاستخدام",
                        onCopy = {
                            copyToClipboard(context, "كوبون", coupon.code)
                            couponInput = coupon.code
                            onCopied("تم نسخ الكوبون ${coupon.code}")
                        },
                    )
                }
            }

            AccountExtrasTab.SETTINGS -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Settings,
                    title = "إعدادات التطبيق",
                    subtitle = "اللغة والمظهر والتنبيهات الصوتية",
                    onClose = onDismiss,
                )

                Text("لغة التطبيق", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("العربية", "Français", "ⵜⴰⵎⴰⵣⵉⵖⵜ").forEach { lang ->
                        val picked = localLang == lang
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (picked) PrimaryHarvest else SurfaceLowSheet,
                            border = if (picked) null else BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { localLang = lang },
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = lang,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (picked) SurfaceLowest else TextPrimarySheet,
                                )
                            }
                        }
                    }
                }

                TogglePrefRow("الوضع الليلي", "مظهر مريح للعين في الإضاءة المنخفضة", localDark) { localDark = it }
                TogglePrefRow("صوت الإشعارات", "تشغيل تنبيه صوتي عند وصول تحديثات الطلب", localSound) { localSound = it }

                FellahSheetPrimaryButton(
                    text = "حفظ الإعدادات",
                    icon = Icons.Rounded.Check,
                    onClick = { onSaveSettings(localLang, localDark, localSound) },
                )
            }

            AccountExtrasTab.LEGAL -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Policy,
                    title = "السياسات وحول التطبيق",
                    subtitle = "فلاح ماركت • الإصدار 2.4.0",
                    onClose = onDismiss,
                )

                FellahSheetTabPills(
                    items = legalTabs,
                    selected = selectedLegal,
                    labelProvider = { it },
                    onSelect = { selectedLegal = it },
                )

                FellahSheetCard {
                    Text(
                        text = selectedLegal,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = PrimaryHarvest,
                    )
                    Text(
                        text = when (selectedLegal) {
                            "سياسة الخصوصية" -> "نلتزم في فلاح ماركت بحماية بياناتك الشخصية وفق القانون المغربي رقم 09-08 المتعلق بحماية الأشخاص الذاتيين تجاه معالجة المعطيات ذات الطابع الشخصي. لا نشارك معلوماتك مع أي طرف ثالث إلا لغرض تنفيذ عمليات الشحن والدفع الموثقة."
                            "الشروط والأحكام" -> "تعمل منصة فلاح ماركت كوسيط رقمي موثوق بين الفلاحين والتعاونيات والمشترين. يتم ضمان جودة المحاصيل الطازجة وفق معايير السلامة الصحية ONSSA، مع إتاحة خدمة الوساطة وحماية المبالغ عبر نظام الضمان (Escrow) في صفقات الجملة."
                            else -> "فلاح ماركت منصة فلاحية مغربية رقمية تربط المستهلكين وتجار الجملة مباشرة بأكثر من 1,200 فلاح وتعاونية معتمدة في مختلف جهات المملكة، بهدف تقليل الوسطاء ودعم الفلاح المغربي وضمان منتجات طازجة بأفضل سعر."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                        color = TextPrimarySheet,
                    )
                    HorizontalDivider(color = OutlineVariantSheet.copy(alpha = 0.5f))
                    FellahSheetInfoRow("رقم الإصدار", "2.4.0", mono = true)
                    FellahSheetInfoRow("الدعم الرسمي", "support@fellahmarket.ma", valueBold = false)
                }
            }
        }
    }
}

@Composable
private fun CouponDashedCard(
    code: String,
    title: String,
    expiry: String,
    onCopy: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PrimarySoft.copy(alpha = 0.7f),
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = PrimaryHarvest,
                    cornerRadius = CornerRadius(16.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))),
                )
            },
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SurfaceLowest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = code,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = PrimaryHarvest,
                    )
                }
                Text(title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = TextPrimarySheet)
                Text(expiry, style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
            }
            TextButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ", tint = PrimaryHarvest, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("نسخ", color = PrimaryHarvest, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
