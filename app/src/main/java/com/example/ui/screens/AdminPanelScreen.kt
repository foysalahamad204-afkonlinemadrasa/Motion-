package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceBindingEntity
import com.example.data.LicenseEntity
import com.example.i18n.BnStrings
import com.example.ui.components.BrandLogo
import com.example.ui.theme.EditorColors
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Section 6: Admin Panel (/admin route), Bengali UI, Editor-grade dark design system.
 * Covers Login, ড্যাশবোর্ড, লাইসেন্স (single & bulk create, search, filter, copy key, revoke, extend, reset devices, delete),
 * ডিভাইস, ব্যবহার, and সেটিংস (gate contact link, announcement banner, managed provider API key).
 */
@Composable
fun AdminPanelScreen(
    isLoggedIn: Boolean,
    loginError: String?,
    licenses: List<LicenseEntity>,
    devices: List<DeviceBindingEntity>,
    newlyCreatedKeys: List<String>,
    gateContactLink: String,
    announcementBanner: String,
    onLogin: (String, String, String) -> Unit,
    onLogout: () -> Unit,
    onCreateLicense: (String, Int, Int, Int, String, Int) -> Unit,
    onClearNewKeys: () -> Unit,
    onRevokeLicense: (LicenseEntity) -> Unit,
    onExtendLicense: (LicenseEntity) -> Unit,
    onResetDevices: (String) -> Unit,
    onDeleteLicense: (String) -> Unit,
    onSaveSettings: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        BnStrings.ADMIN_TAB_DASHBOARD,
        BnStrings.ADMIN_TAB_LICENSES,
        BnStrings.ADMIN_TAB_DEVICES,
        BnStrings.ADMIN_TAB_USAGE,
        BnStrings.ADMIN_TAB_SETTINGS
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(EditorColors.Panel)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "পিছনে",
                    tint = EditorColors.TextPrimary
                )
            }
            BrandLogo(size = 28.dp, darkVariant = true)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = BnStrings.ADMIN_PANEL,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = EditorColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (isLoggedIn) {
                Text(
                    text = "লগআউট",
                    fontFamily = HindSiliguriFamily,
                    fontSize = 13.sp,
                    color = EditorColors.Red,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onLogout() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (!isLoggedIn) {
            AdminLoginView(
                errorMessage = loginError,
                onLogin = onLogin
            )
            return@Column
        }

        // Admin Navigation Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditorColors.Panel)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val selected = activeTab == index
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) EditorColors.Accent else EditorColors.Panel2)
                        .clickable { activeTab = index }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = title,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (selected) EditorColors.Bg else EditorColors.TextPrimary
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(EditorColors.Line)
        )

        when (activeTab) {
            0 -> AdminDashboardTab(licenses = licenses, devices = devices)
            1 -> AdminLicensesTab(
                licenses = licenses,
                newlyCreatedKeys = newlyCreatedKeys,
                onCreateLicense = onCreateLicense,
                onClearNewKeys = onClearNewKeys,
                onCopyKey = { k -> clipboard.setText(AnnotatedString(k)) },
                onRevoke = onRevokeLicense,
                onExtend = onExtendLicense,
                onResetDevices = onResetDevices,
                onDelete = onDeleteLicense
            )
            2 -> AdminDevicesTab(licenses = licenses, devices = devices, onResetDevices = onResetDevices)
            3 -> AdminUsageTab(licenses = licenses)
            4 -> AdminSettingsTab(
                gateContactLink = gateContactLink,
                announcementBanner = announcementBanner,
                onSave = onSaveSettings
            )
        }
    }
}

@Composable
private fun AdminLoginView(
    errorMessage: String?,
    onLogin: (String, String, String) -> Unit
) {
    var username by remember { mutableStateOf("admin") }
    var password by remember { mutableStateOf("ab2026") }
    var totp by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BrandLogo(size = 56.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = BnStrings.ADMIN_LOGIN,
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = EditorColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text(BnStrings.USERNAME, fontFamily = HindSiliguriFamily) },
            singleLine = true,
            colors = editorTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(BnStrings.PASSWORD, fontFamily = HindSiliguriFamily) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            colors = editorTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = totp,
            onValueChange = { totp = it },
            label = { Text(BnStrings.TOTP_CODE, fontFamily = HindSiliguriFamily) },
            singleLine = true,
            colors = editorTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorMessage,
                fontFamily = HindSiliguriFamily,
                fontSize = 13.sp,
                color = EditorColors.Red
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = { onLogin(username, password, totp) },
            colors = ButtonDefaults.buttonColors(
                containerColor = EditorColors.Accent,
                contentColor = EditorColors.Bg
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_login_submit")
        ) {
            Text(
                text = BnStrings.LOGIN_BTN,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun AdminDashboardTab(
    licenses: List<LicenseEntity>,
    devices: List<DeviceBindingEntity>
) {
    val activeCount = licenses.count { it.status == "active" }
    val totalExports = licenses.sumOf { it.exportsCount }
    val totalTokens = licenses.sumOf { it.agentTokensUsed }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                label = BnStrings.ACTIVE_LICENSES,
                value = BnStrings.toBnDigits(activeCount),
                accent = EditorColors.Accent,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = BnStrings.ACTIVE_DEVICES_TODAY,
                value = BnStrings.toBnDigits(devices.size),
                accent = EditorColors.Green,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                label = BnStrings.EXPORTS_TODAY,
                value = BnStrings.toBnDigits(totalExports),
                accent = EditorColors.Pink,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = BnStrings.AGENT_TOKENS_TODAY,
                value = BnStrings.toBnDigits(totalTokens),
                accent = EditorColors.Amber,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(EditorColors.Panel2)
            .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Text(
            text = label,
            fontFamily = HindSiliguriFamily,
            fontSize = 13.sp,
            color = EditorColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = accent
        )
    }
}

@Composable
private fun AdminLicensesTab(
    licenses: List<LicenseEntity>,
    newlyCreatedKeys: List<String>,
    onCreateLicense: (String, Int, Int, Int, String, Int) -> Unit,
    onClearNewKeys: () -> Unit,
    onCopyKey: (String) -> Unit,
    onRevoke: (LicenseEntity) -> Unit,
    onExtend: (LicenseEntity) -> Unit,
    onResetDevices: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    var customerLabel by remember { mutableStateOf("") }
    var durationDays by remember { mutableStateOf("30") }
    var deviceLimit by remember { mutableStateOf("2") }
    var dailyTokenCap by remember { mutableStateOf("100000") }
    var note by remember { mutableStateOf("") }
    var bulkCount by remember { mutableStateOf("1") }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    val filtered = licenses.filter { lic ->
        val matchesSearch = searchQuery.isBlank() ||
            lic.customerLabel.contains(searchQuery, ignoreCase = true) ||
            lic.keyPrefix.contains(searchQuery, ignoreCase = true)
        val matchesStatus = statusFilter == "all" || lic.status == statusFilter
        matchesSearch && matchesStatus
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Newly created plain keys banner (shown once at creation per Section 6)
        if (newlyCreatedKeys.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EditorColors.Panel2)
                        .border(1.dp, EditorColors.Accent, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "নতুন তৈরি করা লাইসেন্স কী (এখনই কপি করে রাখুন, পরে হ্যাশ হিসেবে সংরক্ষিত থাকবে):",
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = EditorColors.Accent
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    newlyCreatedKeys.forEach { plainKey ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = plainKey,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = EditorColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onCopyKey(plainKey) }) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "কপি",
                                    tint = EditorColors.Accent
                                )
                            }
                        }
                    }
                    Text(
                        text = "বন্ধ করুন",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 12.sp,
                        color = EditorColors.TextSecondary,
                        modifier = Modifier
                            .align(Alignment.End)
                            .clickable { onClearNewKeys() }
                            .padding(4.dp)
                    )
                }
            }
        }

        // Create License Form Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EditorColors.Panel2)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = BnStrings.CREATE_LICENSE,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = EditorColors.TextPrimary
                )
                OutlinedTextField(
                    value = customerLabel,
                    onValueChange = { customerLabel = it },
                    label = { Text(BnStrings.CUSTOMER_LABEL, fontFamily = HindSiliguriFamily) },
                    singleLine = true,
                    colors = editorTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationDays,
                        onValueChange = { durationDays = it },
                        label = { Text(BnStrings.DURATION_DAYS, fontFamily = HindSiliguriFamily, fontSize = 11.sp) },
                        singleLine = true,
                        colors = editorTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = deviceLimit,
                        onValueChange = { deviceLimit = it },
                        label = { Text(BnStrings.DEVICE_LIMIT, fontFamily = HindSiliguriFamily, fontSize = 11.sp) },
                        singleLine = true,
                        colors = editorTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyTokenCap,
                        onValueChange = { dailyTokenCap = it },
                        label = { Text(BnStrings.TOKEN_CAP, fontFamily = HindSiliguriFamily, fontSize = 11.sp) },
                        singleLine = true,
                        colors = editorTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bulkCount,
                        onValueChange = { bulkCount = it },
                        label = { Text("সংখ্যা (Bulk N)", fontFamily = HindSiliguriFamily, fontSize = 11.sp) },
                        singleLine = true,
                        colors = editorTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        onCreateLicense(
                            customerLabel.ifBlank { "প্রো ইউজার" },
                            durationDays.toIntOrNull() ?: 30,
                            deviceLimit.toIntOrNull() ?: 2,
                            dailyTokenCap.toIntOrNull() ?: 100000,
                            note,
                            bulkCount.toIntOrNull() ?: 1
                        )
                        customerLabel = ""
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EditorColors.Accent,
                        contentColor = EditorColors.Bg
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("create_license_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "লাইসেন্স কী তৈরি করুন",
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Search & Filter Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("গ্রাহক বা কী প্রিফিক্স দিয়ে খুঁজুন...", fontFamily = HindSiliguriFamily) },
                    singleLine = true,
                    colors = editorTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "সব", "active" to "সক্রিয়", "revoked" to "বাতিল", "expired" to "মেয়াদোত্তীর্ণ").forEach { (code, label) ->
                        val active = statusFilter == code
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) EditorColors.Accent else EditorColors.Panel2)
                                .clickable { statusFilter = code }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                fontFamily = HindSiliguriFamily,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) EditorColors.Bg else EditorColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // License List
        items(filtered, key = { it.id }) { lic ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EditorColors.Panel2)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = null,
                        tint = EditorColors.Amber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = lic.keyPrefix,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = EditorColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    val badgeColor = when (lic.status) {
                        "active" -> EditorColors.Green
                        "revoked" -> EditorColors.Red
                        else -> EditorColors.Amber
                    }
                    val badgeLabel = when (lic.status) {
                        "active" -> "সক্রিয়"
                        "revoked" -> "বাতিল"
                        else -> "মেয়াদ শেষ"
                    }
                    Text(
                        text = badgeLabel,
                        fontFamily = HindSiliguriFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${lic.customerLabel} • ডিভাইস সীমা: ${BnStrings.toBnDigits(lic.deviceLimit)} • মেয়াদ: ${if (lic.durationDays == 0) "আজীবন" else "${BnStrings.toBnDigits(lic.durationDays)} দিন"}",
                    fontFamily = HindSiliguriFamily,
                    fontSize = 12.sp,
                    color = EditorColors.TextSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminActionChip(
                        text = BnStrings.REVOKE,
                        color = EditorColors.Red,
                        onClick = { onRevoke(lic) }
                    )
                    AdminActionChip(
                        text = BnStrings.EXTEND,
                        color = EditorColors.Accent,
                        onClick = { onExtend(lic) }
                    )
                    AdminActionChip(
                        text = BnStrings.RESET_DEVICES,
                        color = EditorColors.Amber,
                        onClick = { onResetDevices(lic.id) }
                    )
                    AdminActionChip(
                        text = "মুছুন",
                        color = EditorColors.TextSecondary,
                        onClick = { onDelete(lic.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminActionChip(
    text: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(EditorColors.Panel3)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            fontFamily = HindSiliguriFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

@Composable
private fun AdminDevicesTab(
    licenses: List<LicenseEntity>,
    devices: List<DeviceBindingEntity>,
    onResetDevices: (String) -> Unit
) {
    val sdf = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(devices, key = { "${it.licenseId}_${it.deviceId}" }) { dev ->
            val lic = licenses.firstOrNull { it.id == dev.licenseId }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EditorColors.Panel2)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Devices,
                    contentDescription = null,
                    tint = EditorColors.Accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dev.deviceName,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = EditorColors.TextPrimary
                    )
                    Text(
                        text = "লাইসেন্স: ${lic?.customerLabel ?: dev.licenseId} (${lic?.keyPrefix ?: ""})",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 12.sp,
                        color = EditorColors.TextSecondary
                    )
                    Text(
                        text = "সর্বশেষ সক্রিয়: ${sdf.format(Date(dev.lastSeen))}",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 11.sp,
                        color = EditorColors.TextHint
                    )
                }
                IconButton(onClick = { onResetDevices(dev.licenseId) }) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = BnStrings.RESET_DEVICES,
                        tint = EditorColors.Amber
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminUsageTab(licenses: List<LicenseEntity>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(licenses, key = { it.id }) { lic ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EditorColors.Panel2)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "${lic.customerLabel} (${lic.keyPrefix})",
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = EditorColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "মোট MP4 এক্সপোর্ট: ${BnStrings.toBnDigits(lic.exportsCount)}",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 13.sp,
                        color = EditorColors.Pink
                    )
                    Text(
                        text = "এজেন্ট টোকেন: ${BnStrings.toBnDigits(lic.agentTokensUsed)} / ${BnStrings.toBnDigits(lic.dailyTokenCap)}",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 13.sp,
                        color = EditorColors.Accent
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsTab(
    gateContactLink: String,
    announcementBanner: String,
    onSave: (String, String, String) -> Unit
) {
    var link by remember(gateContactLink) { mutableStateOf(gateContactLink) }
    var banner by remember(announcementBanner) { mutableStateOf(announcementBanner) }
    var managedKey by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = link,
            onValueChange = { link = it },
            label = { Text("লাইসেন্স গেট যোগাযোগ লিংক (Telegram / WhatsApp)", fontFamily = HindSiliguriFamily) },
            singleLine = true,
            colors = editorTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = banner,
            onValueChange = { banner = it },
            label = { Text("অ্যাপের ভেতরের ঘোষণা ব্যানার (ফাঁকা রাখলে বন্ধ)", fontFamily = HindSiliguriFamily) },
            singleLine = true,
            colors = editorTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = managedKey,
            onValueChange = { managedKey = it },
            label = { Text("অ্যাডমিন প্রদত্ত এআই প্রোভাইডার API কী (ঐচ্ছিক)", fontFamily = HindSiliguriFamily) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            colors = editorTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onSave(link, banner, managedKey) },
            colors = ButtonDefaults.buttonColors(
                containerColor = EditorColors.Accent,
                contentColor = EditorColors.Bg
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Text(
                text = BnStrings.SAVE,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun editorTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EditorColors.Accent,
    unfocusedBorderColor = EditorColors.Line,
    focusedLabelColor = EditorColors.Accent,
    unfocusedLabelColor = EditorColors.TextSecondary,
    focusedTextColor = EditorColors.TextPrimary,
    unfocusedTextColor = EditorColors.TextPrimary,
    focusedContainerColor = EditorColors.Panel2,
    unfocusedContainerColor = EditorColors.Panel2,
    cursorColor = EditorColors.Accent
)
