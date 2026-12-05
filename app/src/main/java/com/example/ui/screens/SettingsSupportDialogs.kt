package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppCopy
import com.example.core.AppLanguage
import com.example.ui.components.RoyalEmblemBadge
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.LocalRoyalPalette
import com.example.ui.theme.RoyalBrushes

const val SUPPORT_EMAIL = "support@saddamaipro.app"

data class LegalDocumentSection(
    val heading: String,
    val body: String,
)

data class FaqItem(
    val id: String,
    val question: String,
    val answer: String,
)

fun buildPrivacyPolicySections(language: AppLanguage): List<LegalDocumentSection> = when (language) {
    AppLanguage.ENGLISH -> listOf(
        LegalDocumentSection(
            heading = "1. Account & Authentication",
            body = "SADDAM AI PRO uses Google Sign-In with Firebase Authentication. We never see or store your Google password, and your session is securely maintained by Android and Firebase.",
        ),
        LegalDocumentSection(
            heading = "2. Private Conversations",
            body = "Your chat messages and history are stored under your unique authenticated user ID with strict per-user access rules. Other users cannot read or access your conversations.",
        ),
        LegalDocumentSection(
            heading = "3. Voice & Microphone Privacy",
            body = "Microphone access is requested only when you choose to speak. Audio is processed solely while you actively tap the microphone button and is never recorded in the background.",
        ),
        LegalDocumentSection(
            heading = "4. Secure AI Backend",
            body = "All AI responses are generated through protected backend infrastructure with Firebase App Check. No private API keys are exposed inside the application.",
        ),
        LegalDocumentSection(
            heading = "5. Your Control Over Data",
            body = "You can edit your display name, delete individual conversations, clear your entire chat history, or sign out at any time from History and Settings.",
        ),
    )

    AppLanguage.HINDI -> listOf(
        LegalDocumentSection(
            heading = "1. खाता और प्रमाणीकरण",
            body = "SADDAM AI PRO Firebase Authentication के साथ Google साइन-इन का उपयोग करता है। हम आपका Google पासवर्ड कभी नहीं देखते या सहेजते।",
        ),
        LegalDocumentSection(
            heading = "2. निजी बातचीत",
            body = "आपके सभी चैट संदेश और इतिहास आपके विशिष्ट खाता ID के अंतर्गत सख्त सुरक्षा नियमों के साथ सहेजे जाते हैं। कोई अन्य उपयोगकर्ता आपकी बातचीत नहीं देख सकता।",
        ),
        LegalDocumentSection(
            heading = "3. वॉइस और माइक्रोफ़ोन गोपनीयता",
            body = "माइक्रोफ़ोन की अनुमति केवल तब ली जाती है जब आप बोलना चुनते हैं। ऑडियो केवल माइक बटन दबाने पर सुना जाता है और बैकग्राउंड में कभी रिकॉर्ड नहीं होता।",
        ),
        LegalDocumentSection(
            heading = "4. सुरक्षित AI बैकएंड",
            body = "सभी AI उत्तर Firebase App Check और सुरक्षित बैकएंड के माध्यम से तैयार होते हैं। ऐप के भीतर कोई भी निजी API कुंजी उजागर नहीं की जाती।",
        ),
        LegalDocumentSection(
            heading = "5. डेटा पर आपका नियंत्रण",
            body = "आप जब चाहें अपना नाम बदल सकते हैं, किसी एक चैट को हटा सकते हैं, पूरा चैट इतिहास साफ़ कर सकते हैं या सुरक्षित रूप से साइन आउट कर सकते हैं।",
        ),
    )
}

fun buildTermsSections(language: AppLanguage): List<LegalDocumentSection> = when (language) {
    AppLanguage.ENGLISH -> listOf(
        LegalDocumentSection(
            heading = "1. Responsible AI Usage",
            body = "SADDAM AI PRO is designed to assist with productivity, learning, writing, and bilingual Hindi/English communication. Please verify critical medical, legal, or financial decisions independently.",
        ),
        LegalDocumentSection(
            heading = "2. Account Responsibility",
            body = "You are responsible for maintaining access to your Google account and ensuring your use of SADDAM AI PRO complies with applicable laws.",
        ),
        LegalDocumentSection(
            heading = "3. Service Availability",
            body = "AI responses and cloud history sync require an active internet connection. We continuously improve performance and reliability while keeping your data protected.",
        ),
        LegalDocumentSection(
            heading = "4. Respectful Conduct",
            body = "Do not use the assistant to generate harmful, abusive, or unlawful content or attempt to bypass authentication and App Check security controls.",
        ),
    )

    AppLanguage.HINDI -> listOf(
        LegalDocumentSection(
            heading = "1. जिम्मेदार AI उपयोग",
            body = "SADDAM AI PRO उत्पादकता, सीखने, लेखन और हिंदी/अंग्रेज़ी सहायता के लिए बनाया गया है। महत्वपूर्ण चिकित्सा, कानूनी या वित्तीय निर्णयों की स्वतंत्र पुष्टि अवश्य करें।",
        ),
        LegalDocumentSection(
            heading = "2. खाते की जिम्मेदारी",
            body = "अपने Google खाते की सुरक्षा बनाए रखना और लागू कानूनों के अनुसार SADDAM AI PRO का उपयोग करना आपकी जिम्मेदारी है।",
        ),
        LegalDocumentSection(
            heading = "3. सेवा की उपलब्धता",
            body = "AI उत्तर और क्लाउड इतिहास सिंक के लिए सक्रिय इंटरनेट कनेक्शन आवश्यक है। हम आपके डेटा को सुरक्षित रखते हुए सेवा में निरंतर सुधार करते हैं।",
        ),
        LegalDocumentSection(
            heading = "4. मर्यादित आचरण",
            body = "हानिकारक या अवैध सामग्री बनाने या सुरक्षा और प्रमाणीकरण नियंत्रणों को बाईपास करने का प्रयास न करें।",
        ),
    )
}

fun buildSettingsFaqs(language: AppLanguage): List<FaqItem> = when (language) {
    AppLanguage.ENGLISH -> listOf(
        FaqItem(
            id = "faq_login",
            question = "Why does SADDAM AI PRO keep me signed in automatically?",
            answer = "Once you sign in with Google, Firebase securely preserves your session across app restarts so you go straight to your Home Screen without logging in again. Tap Sign Out whenever you want to switch accounts.",
        ),
        FaqItem(
            id = "faq_language",
            question = "How do I switch between Hindi and English?",
            answer = "You can switch anytime using the EN / हिं button in the top bar or in Settings > App & AI Language. Both the app interface and AI responses update immediately and stay saved.",
        ),
        FaqItem(
            id = "faq_voice",
            question = "How does the Royal Voice Studio work?",
            answer = "Open the Voice tab, allow microphone access, and tap the royal orb to speak in Hindi or English. You can also adjust voice volume, mute/unmute, play or stop replies, or type questions directly.",
        ),
        FaqItem(
            id = "faq_history",
            question = "Are my previous chats private and saved automatically?",
            answer = "Yes. Every conversation is automatically saved privately to your authenticated account. Open History to search, continue, delete individual chats, or clear all history.",
        ),
        FaqItem(
            id = "faq_theme",
            question = "Will my Dark/Light Mode and Font Size stay saved?",
            answer = "Yes. Your chosen display mode, Royal Blue & Gold theme preset, font size, language, and notification preferences are stored on your device and restored whenever you reopen the app.",
        ),
    )

    AppLanguage.HINDI -> listOf(
        FaqItem(
            id = "faq_login",
            question = "SADDAM AI PRO मुझे अपने आप लॉग इन क्यों रखता है?",
            answer = "Google से साइन इन करने के बाद Firebase आपका सेशन सुरक्षित रूप से सहेज लेता है ताकि ऐप दोबारा खोलने पर आप सीधे होम स्क्रीन पर पहुँचें। खाता बदलने के लिए कभी भी साइन आउट करें।",
        ),
        FaqItem(
            id = "faq_language",
            question = "हिंदी और अंग्रेज़ी के बीच भाषा कैसे बदलें?",
            answer = "ऊपर दिए गए EN / हिं बटन या सेटिंग्स > ऐप और AI भाषा से कभी भी भाषा बदलें। पूरा ऐप और AI के उत्तर तुरंत चुनी गई भाषा में अपडेट हो जाते हैं।",
        ),
        FaqItem(
            id = "faq_voice",
            question = "शाही वॉइस स्टूडियो कैसे काम करता है?",
            answer = "वॉइस टैब खोलें, माइक्रोफ़ोन की अनुमति दें और बोलने के लिए शाही ऑर्ब पर टैप करें। आप वॉल्यूम नियंत्रित कर सकते हैं, उत्तर चला/रोक सकते हैं या टाइप भी कर सकते हैं।",
        ),
        FaqItem(
            id = "faq_history",
            question = "क्या मेरी पुरानी चैट निजी और अपने आप सहेजी जाती हैं?",
            answer = "हाँ। हर बातचीत केवल आपके खाते में सुरक्षित रूप से सहेजी जाती है। इतिहास टैब में आप पुरानी चैट खोज सकते हैं, जारी रख सकते हैं या हटा सकते हैं।",
        ),
        FaqItem(
            id = "faq_theme",
            question = "क्या डार्क/लाइट मोड और फ़ॉन्ट आकार सहेजा जाता है?",
            answer = "हाँ। आपका डिस्प्ले मोड, रॉयल ब्लू और गोल्ड थीम, फ़ॉन्ट आकार, भाषा और सूचना प्राथमिकताएँ सहेजी जाती हैं और ऐप दोबारा खोलने पर स्वतः लागू होती हैं।",
        ),
    )
}

@Composable
fun RoyalLegalDocumentDialog(
    title: String,
    sections: List<LegalDocumentSection>,
    closeLabel: String,
    onDismiss: () -> Unit,
    testTagId: String,
) {
    val palette = LocalRoyalPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.goldHighlight,
        textContentColor = palette.textPrimary,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                sections.forEachIndexed { index, section ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = section.heading,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.goldAccent,
                        )
                        Text(
                            text = section.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    if (index < sections.lastIndex) {
                        HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.6f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = palette.goldAccent),
                modifier = Modifier.testTag("${testTagId}_close"),
            ) {
                Text(text = closeLabel, fontWeight = FontWeight.SemiBold)
            }
        },
        modifier = Modifier.testTag(testTagId),
    )
}

@Composable
fun HelpCenterFaqDialog(
    title: String,
    faqHeading: String,
    faqs: List<FaqItem>,
    contactLabel: String,
    closeLabel: String,
    onContactSupport: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalRoyalPalette.current
    var expandedId by remember { mutableStateOf(faqs.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.goldHighlight,
        textContentColor = palette.textPrimary,
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = faqHeading,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                faqs.forEach { faq ->
                    val expanded = expandedId == faq.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (expanded) palette.selectedCard.copy(alpha = 0.72f) else palette.card.copy(alpha = 0.8f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (expanded) palette.goldAccent.copy(alpha = 0.8f) else palette.borderSubtle,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { expandedId = if (expanded) null else faq.id }
                            .testTag(faq.id),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = faq.question,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = palette.goldAccent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                Text(
                                    text = faq.answer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onContactSupport()
                },
                colors = ButtonDefaults.textButtonColors(contentColor = palette.goldAccent),
                modifier = Modifier.testTag("help_center_contact_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Email,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = contactLabel)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = palette.textSecondary),
                modifier = Modifier.testTag("help_center_close"),
            ) {
                Text(text = closeLabel)
            }
        },
        modifier = Modifier.testTag("help_center_dialog"),
    )
}

@Composable
fun AboutAppDialog(
    copy: AppCopy,
    versionName: String,
    versionCode: Int,
    onDismiss: () -> Unit,
) {
    val palette = LocalRoyalPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.goldHighlight,
        textContentColor = palette.textPrimary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoyalEmblemBadge(size = 44.dp)
                Column {
                    Text(
                        text = copy.brandTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            brush = if (palette.isDark) RoyalBrushes.goldShimmerGradient else null,
                        ),
                        color = palette.goldHighlight,
                    )
                    Text(
                        text = copy.aboutAppSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = copy.aboutAppDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.card.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = copy.appVersionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                        )
                        Text(
                            text = "v$versionName ($versionCode)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.goldAccent,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = copy.googleAuthBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = palette.goldAccent),
                modifier = Modifier.testTag("about_app_close"),
            ) {
                Text(text = copy.closeAction, fontWeight = FontWeight.SemiBold)
            }
        },
        modifier = Modifier.testTag("about_app_dialog"),
    )
}

@Composable
fun SignOutConfirmDialog(
    copy: AppCopy,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalRoyalPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.goldHighlight,
        textContentColor = palette.textPrimary,
        title = {
            Text(
                text = copy.logoutDialogTitle,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = copy.logoutDialogBody,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("logout_cancel_button"),
            ) {
                Text(text = copy.cancelAction, color = palette.textSecondary)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = palette.danger),
                modifier = Modifier.testTag("logout_confirm_button"),
            ) {
                Text(text = copy.logoutConfirmAction, fontWeight = FontWeight.Bold)
            }
        },
        modifier = Modifier.testTag("logout_confirm_dialog"),
    )
}
