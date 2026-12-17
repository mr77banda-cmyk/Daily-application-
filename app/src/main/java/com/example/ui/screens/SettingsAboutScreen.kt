package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppUserPrefs
import com.example.data.model.AppSettings
import com.example.data.model.UserAccount
import com.example.ui.components.DeveloperAndSupportFooter
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple

@Composable
fun SettingsAboutScreen(
    user: UserAccount,
    appSettings: AppSettings,
    prefs: AppUserPrefs,
    isOnline: Boolean,
    isAuthenticated: Boolean,
    isAdmin: Boolean,
    onToggleLanguage: () -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetOfflineMode: (Boolean) -> Unit,
    onNavigateRoute: (String) -> Unit,
    onSignOut: () -> Unit,
    onGoToAuth: () -> Unit
) {
    val isArabic = prefs.language == "ar"
    var activeModal by remember { mutableStateOf<String?>(null) } // ABOUT, HELP, PRIVACY, TERMS

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isArabic) "الإعدادات وحول التطبيق" else "Settings & About YOMI",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Quick Account & Admin Navigation
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsNavRow(
                        icon = Icons.Default.Person,
                        title = if (isArabic) "الملف الشخصي والخصوصية (${user.displayName})" else "Profile & Privacy",
                        onClick = { onNavigateRoute("profile") }
                    )
                    SettingsNavRow(
                        icon = Icons.Default.Mosque,
                        title = if (isArabic) "إعدادات الأذان والمؤذنين والقبلة" else "Prayer & Adhan Settings",
                        onClick = { onNavigateRoute("prayer") }
                    )
                    SettingsNavRow(
                        icon = Icons.Default.Notifications,
                        title = if (isArabic) "التنبيهات والتذكيرات" else "Notifications & Reminders",
                        onClick = { onNavigateRoute("reminders") }
                    )
                    if (isAdmin) {
                        SettingsNavRow(
                            icon = Icons.Default.AdminPanelSettings,
                            title = if (isArabic) "لوحة تحكم الإدارة (Admin)" else "Admin Control Panel",
                            onClick = { onNavigateRoute("admin") }
                        )
                    }
                }
            }
        }

        // Language, Theme, Online/Offline
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = RoyalPurple)
                            Column {
                                Text(if (isArabic) "اللغة (RTL / LTR)" else "Language", fontWeight = FontWeight.Bold)
                                Text(if (isArabic) "العربية" else "English", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Button(onClick = onToggleLanguage, modifier = Modifier.testTag("toggle_language_button")) {
                            Text(if (isArabic) "English" else "العربية")
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = GoldBright)
                        Text(if (isArabic) "المظهر" else "Appearance", fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "DARK" to (if (isArabic) "داكن" else "Dark"),
                            "LIGHT" to (if (isArabic) "نهاري" else "Light"),
                            "SYSTEM" to (if (isArabic) "النظام" else "System")
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CloudOff, contentDescription = null, tint = GoldBright)
                            Column {
                                Text(if (isArabic) "تفضيل وضع الأوفلاين" else "Prefer Offline Mode", fontWeight = FontWeight.Bold)
                                Text(if (isOnline) (if (isArabic) "متصل ومتزامن الآن" else "Online") else (if (isArabic) "وضع الأوفلاين نشط" else "Offline active"), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Switch(
                            checked = prefs.forceOfflineMode,
                            onCheckedChange = onSetOfflineMode,
                            modifier = Modifier.testTag("settings_offline_switch")
                        )
                    }
                }
            }
        }

        // About, Help, Legal
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsNavRow(Icons.Default.Info, if (isArabic) "حول تطبيق YOMI" else "About YOMI") { activeModal = "ABOUT" }
                    SettingsNavRow(Icons.Default.Help, if (isArabic) "المساعدة والأسئلة الشائعة" else "Help & Support") { activeModal = "HELP" }
                    SettingsNavRow(Icons.Default.Policy, if (isArabic) "سياسة الخصوصية" else "Privacy Policy") { activeModal = "PRIVACY" }
                    SettingsNavRow(Icons.Default.Description, if (isArabic) "الشروط والأحكام" else "Terms & Conditions") { activeModal = "TERMS" }
                }
            }
        }

        // Auth Action
        item {
            if (isAuthenticated) {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "تسجيل الخروج" else "Sign Out")
                }
            } else {
                Button(
                    onClick = onGoToAuth,
                    modifier = Modifier.fillMaxWidth().testTag("settings_sign_in_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "تسجيل الدخول بحساب Google للمزامنة السحابية" else "Sign in with Google for Cloud Sync")
                }
            }
        }

        // Mandatory Developer & Dynamic Support Footer
        item {
            DeveloperAndSupportFooter(
                supportPhone = appSettings.supportPhone,
                isArabic = isArabic
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (activeModal != null) {
        val title = when (activeModal) {
            "ABOUT" -> if (isArabic) "حول تطبيق YOMI | يومي" else "About YOMI"
            "HELP" -> if (isArabic) "المساعدة والدعم" else "Help & Support"
            "PRIVACY" -> if (isArabic) "سياسة الخصوصية" else "Privacy Policy"
            else -> if (isArabic) "الشروط والأحكام" else "Terms & Conditions"
        }
        val body = when (activeModal) {
            "ABOUT" -> if (isArabic) "تطبيق YOMI | يومي\nيومك له قيمة... وكل إنجاز يقربك من هدفك.\nيجمع بين 90,000 مهمة متجددة، مواقيت الصلاة والأذان في الخلفية أوفلاين، الجدول اليومي والدروس، الأصدقاء والدردشة الحية، المحفظة، ومساعد YOMI AI." else "YOMI is your all-in-one productivity, prayer, study, social & rewards companion."
            "HELP" -> if (isArabic) "لأي استفسار حول النقاط، السحب، أو الأذان تواصل معنا مباشرة عبر الاتصال أو واتساب أدناه." else "Reach our support team directly via Call or WhatsApp below."
            "PRIVACY" -> if (isArabic) "نحترم خصوصيتك بالكامل. يمكنك التحكم في إظهار حالة الاتصال، الجدول، والإنجازات من صفحة الملف الشخصي، وتتم مزامنة بياناتك بشكل آمن عبر Firebase." else "Your data is protected with Firebase security rules and granular privacy switches."
            else -> if (isArabic) "يمنع التلاعب بالنقاط أو تكرار المهام بشكل آلي. تخضع طلبات السحب (الحد الأدنى 300 نقطة = 20 ج.م) للمراجعة الإدارية لحماية جميع المستخدمين." else "Automated cheating is prohibited. Withdrawals (min 300 pts = 20 EGP) undergo admin verification."
        }

        AlertDialog(
            onDismissRequest = { activeModal = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(body, style = MaterialTheme.typography.bodyMedium)
                    DeveloperAndSupportFooter(supportPhone = appSettings.supportPhone, isArabic = isArabic)
                }
            },
            confirmButton = {
                TextButton(onClick = { activeModal = null }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }
}

@Composable
private fun SettingsNavRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = GoldBright)
        Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}
