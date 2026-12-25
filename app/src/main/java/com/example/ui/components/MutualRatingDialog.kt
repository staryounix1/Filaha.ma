package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.UserRole
import com.example.ui.theme.FarmGreenAction
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineSage

/**
 * Post-delivery mutual trust rating dialog shared between Farmer, Trader, and Transporter.
 */
@Composable
fun MutualRatingDialog(
    orderId: String,
    targetName: String,
    targetRole: UserRole,
    onDismiss: () -> Unit,
    onSubmit: (stars: Int, comment: String) -> Unit,
) {
    var stars by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "تقييم ${targetRole.labelAr}",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "شارك تقييمك للطلب #$orderId مع $targetName لتعزيز الثقة في السوق.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { idx ->
                        IconButton(
                            onClick = { stars = idx },
                            modifier = Modifier.size(48.dp).testTag("mutual_rating_star_$idx"),
                        ) {
                            Icon(
                                imageVector = if (idx <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "$idx نجوم",
                                tint = if (idx <= stars) HarvestGold else OutlineSage,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("ملاحظة قصيرة (اختياري)") },
                    singleLine = false,
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("mutual_rating_comment_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(stars, comment.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                modifier = Modifier.heightIn(min = 48.dp).testTag("mutual_rating_submit_button"),
            ) {
                Text("إرسال التقييم")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("إلغاء")
            }
        },
    )
}
