package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LicenseCrypto
import com.example.engine.BuiltInAssets
import com.example.i18n.BnStrings
import com.example.ui.components.BrandLogo
import com.example.ui.components.InteractivePreviewCanvas
import com.example.ui.theme.EditorColors
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily

/**
 * Section 5: Licence Gate Screen matching Screenshot 1 pixel-for-pixel.
 * All-black screen, 60dp centered logo tile, bold title "অটোমেশন বাংলা",
 * subtitle "কোড পেস্ট করুন, ভিডিও তৈরি হয়ে যাবে", looping live demo preview card
 * rendered by the real engine, feature rows with panel-2 tiles,
 * monospace auto-uppercase key field with amber key icon and paste button,
 * 52dp full-width accent pill "সক্রিয় করুন", and "লাইসেন্স কীভাবে পাবেন" link.
 */
@Composable
fun LicenseGateScreen(
    isChecking: Boolean,
    errorMessageBn: String?,
    contactLink: String,
    onActivateKey: (String) -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var licenseInput by remember { mutableStateOf("") }
    var demoTimeSec by remember { mutableFloatStateOf(2.8f) }
    val demoProject = remember { BuiltInAssets.defaultHookProject() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorColors.Bg)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 430.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // 60dp Brand Logo Tile
            BrandLogo(size = 64.dp)

            Spacer(modifier = Modifier.height(16.dp))

            // App Name in Bold White
            Text(
                text = BnStrings.APP_NAME,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = EditorColors.TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Tagline
            Text(
                text = BnStrings.GATE_TAGLINE,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                color = EditorColors.TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Looping Live Mini-Preview in a 16dp rounded card rendered by the real engine
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A1D2C))
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(16.dp))
            ) {
                InteractivePreviewCanvas(
                    project = demoProject,
                    currentTimeSec = demoTimeSec,
                    isPlaying = true,
                    selectedLayerId = null,
                    showSelectionOverlay = false,
                    onAdvanceFrame = { delta ->
                        var next = demoTimeSec + delta
                        if (next > 8.5f) next = 2.0f
                        demoTimeSec = next
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Bottom-left "লাইভ ডেমো" label in accent #25F4EE
                Text(
                    text = BnStrings.LIVE_DEMO,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = EditorColors.Accent,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3 Primary Feature Rows matching Screenshot 1
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GateFeatureRow(
                    icon = Icons.Outlined.Code,
                    iconTint = EditorColors.Accent,
                    title = BnStrings.FEATURE_1_TITLE
                )
                GateFeatureRow(
                    icon = Icons.Outlined.TouchApp,
                    iconTint = EditorColors.Pink,
                    title = BnStrings.FEATURE_2_TITLE
                )
                GateFeatureRow(
                    icon = Icons.Outlined.AutoAwesome,
                    iconTint = EditorColors.Amber,
                    title = BnStrings.FEATURE_3_TITLE
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Compact 3-chip row for remaining 3 feature cards in Section 5
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    BnStrings.FEATURE_4_TITLE,
                    BnStrings.FEATURE_5_TITLE,
                    BnStrings.FEATURE_6_TITLE
                ).forEach { badge ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(EditorColors.Panel2)
                            .padding(vertical = 7.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badge,
                            fontFamily = HindSiliguriFamily,
                            fontSize = 11.sp,
                            color = EditorColors.TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Licence Key Field (panel-2, 12dp radius, amber key icon, auto-uppercase monospace, paste button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EditorColors.Panel2)
                    .border(
                        width = 1.dp,
                        color = if (errorMessageBn != null) EditorColors.Red else EditorColors.Line,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Key,
                    contentDescription = "লাইসেন্স কী",
                    tint = EditorColors.Amber,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Box(modifier = Modifier.weight(1f)) {
                    if (licenseInput.isEmpty()) {
                        Text(
                            text = BnStrings.LICENSE_PLACEHOLDER,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 15.sp,
                            color = EditorColors.TextHint
                        )
                    }
                    BasicTextField(
                        value = licenseInput,
                        onValueChange = { raw ->
                            licenseInput = formatLicenseKeyInput(raw)
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = EditorColors.TextPrimary
                        ),
                        cursorBrush = SolidColor(EditorColors.Accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("license_key_input")
                    )
                }

                IconButton(
                    onClick = {
                        val clip = clipboardManager.getText()?.text.orEmpty()
                        if (clip.isNotBlank()) {
                            licenseInput = formatLicenseKeyInput(clip)
                        } else {
                            licenseInput = LicenseCrypto.DEFAULT_STARTER_KEY
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("paste_license_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentPaste,
                        contentDescription = BnStrings.PASTE,
                        tint = EditorColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Error Message in Bengali
            if (!errorMessageBn.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessageBn,
                    fontFamily = HindSiliguriFamily,
                    fontSize = 13.sp,
                    color = EditorColors.Red,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Full-Width 52dp Accent Pill Button "সক্রিয় করুন" with Bold Black Text
            Button(
                onClick = { onActivateKey(licenseInput) },
                enabled = !isChecking,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorColors.Accent,
                    contentColor = EditorColors.Bg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("activate_license_button")
            ) {
                if (isChecking) {
                    CircularProgressIndicator(
                        color = EditorColors.Bg,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = BnStrings.CHECKING_LICENSE,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = EditorColors.Bg
                    )
                } else {
                    Text(
                        text = BnStrings.ACTIVATE_BTN,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = EditorColors.Bg
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // "লাইসেন্স কীভাবে পাবেন" link in accent
            Text(
                text = BnStrings.HOW_TO_GET_LICENSE,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = EditorColors.Accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(contactLink))
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("how_to_get_license_link")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quick starter key fill & /admin route access
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ডেমো কী: ${LicenseCrypto.DEFAULT_STARTER_KEY}",
                    fontFamily = HindSiliguriFamily,
                    fontSize = 12.sp,
                    color = EditorColors.TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(EditorColors.Panel2)
                        .clickable {
                            licenseInput = LicenseCrypto.DEFAULT_STARTER_KEY
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("fill_demo_key_chip")
                )

                Text(
                    text = BnStrings.ADMIN_PANEL,
                    fontFamily = HindSiliguriFamily,
                    fontSize = 12.sp,
                    color = EditorColors.TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(EditorColors.Panel2)
                        .clickable { onOpenAdminPanel() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("open_admin_panel_chip")
                )
            }
        }
    }
}

@Composable
private fun GateFeatureRow(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(EditorColors.Panel2),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = EditorColors.TextPrimary
        )
    }
}

private fun formatLicenseKeyInput(raw: String): String {
    val upper = raw.uppercase().trim()
    if (upper.startsWith("AB-")) {
        return upper.take(17)
    }
    val alnum = upper.filter { it in 'A'..'Z' || it in '0'..'9' }
    val body = if (alnum.startsWith("AB")) alnum.drop(2) else alnum
    if (body.isEmpty()) return ""
    val chunks = body.take(12).chunked(4)
    return "AB-" + chunks.joinToString("-")
}
