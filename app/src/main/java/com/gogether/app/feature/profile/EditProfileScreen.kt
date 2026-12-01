package com.gogether.app.feature.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gogether.app.core.account.AccountRules
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(user: User, busy: Boolean, save: (ProfileUpdate) -> Unit, back: () -> Unit) {
    var name by rememberSaveable(user.id) { mutableStateOf(user.displayName) }
    var interests by rememberSaveable(user.id) { mutableStateOf(user.interests.map { it.name }) }
    var avatar by rememberSaveable(user.id) { mutableStateOf(user.avatarUri) }
    var cover by rememberSaveable(user.id) { mutableStateOf(user.coverUri) }
    var gender by rememberSaveable(user.id) { mutableStateOf(user.gender.name) }
    var showGender by rememberSaveable(user.id) { mutableStateOf(user.showGender) }
    var signature by rememberSaveable(user.id) { mutableStateOf(user.signature) }
    var genderMenu by remember { mutableStateOf(false) }
    var choosingCover by rememberSaveable { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val isCover = choosingCover
            importing = true
            scope.launch {
                try {
                    val result = importProfilePhoto(context, uri)
                    if (isCover) cover = result else avatar = result
                    imageError = null
                } catch (cancel: CancellationException) { throw cancel }
                catch (error: Exception) { imageError = error.message ?: "Could not open this photo." }
                finally { importing = false }
            }
        }
    }
    val draft = ProfileUpdate(name, interests.map(Category::valueOf).toSet(), avatar, cover,
        Gender.valueOf(gender), showGender, signature)
    val original = ProfileUpdate(user.displayName, user.interests, user.avatarUri, user.coverUri,
        user.gender, user.showGender, user.signature)
    val error = runCatching { AccountRules.name(name) }.exceptionOrNull()?.message
    val enabled = !busy && !importing
    Column(Modifier.fillMaxSize().imePadding().background(RefreshDesign.Colors.Canvas).testTag("edit_profile_page")) {
        AppPageHeader("Edit profile", onBack = back, backModifier = Modifier.testTag("edit_profile_back"), actions = {
            CompactProfileAction(if (busy) "Saving…" else "Save", { save(draft) },
                Modifier.padding(end = 16.dp).testTag("save_profile"), enabled && draft != original && error == null)
        })
        RefreshPage(Modifier.weight(1f)) {
            Surface(shape = RefreshDesign.Shapes.Card, color = RefreshDesign.Colors.Surface) {
                Column {
                    Box(Modifier.fillMaxWidth().height(160.dp)) {
                        ProfilePhoto(cover.ifBlank { defaultCover(context) }, "Profile cover",
                            Modifier.fillMaxSize().testTag("edit_profile_cover"))
                        Surface(Modifier.align(Alignment.BottomEnd).padding(12.dp), color = Color.White.copy(alpha = .96f),
                            shape = RefreshDesign.Shapes.Chip) {
                            TextButton({ choosingCover = true; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                enabled = enabled, modifier = Modifier.testTag("change_cover")) {
                                Text("Change cover", style = RefreshDesign.Typography.Metadata)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        ProfileAvatar(user.copy(displayName = name, avatarUri = avatar, gender = Gender.valueOf(gender), showGender = showGender),
                            Modifier.testTag("edit_profile_avatar"), size = 64.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Your photo", style = RefreshDesign.Typography.CardTitle)
                            TextButton({ choosingCover = false; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                enabled = enabled, modifier = Modifier.testTag("change_avatar"),
                                contentPadding = PaddingValues(horizontal = 0.dp)) {
                                Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (importing) "Opening photo…" else "Change photo", style = RefreshDesign.Typography.Metadata)
                            }
                        }
                    }
                }
            }
            imageError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            RefreshSection {
                Text("About you", style = RefreshDesign.Typography.SectionTitle)
                AppOutlinedTextField(name, { name = it }, enabled = enabled, singleLine = true,
                    label = { Text("Nickname") }, isError = error != null,
                    textStyle = RefreshDesign.Typography.Body,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name"))
                error?.let { Text(it, style = RefreshDesign.Typography.Metadata, color = MaterialTheme.colorScheme.error) }
                Box {
                    AppOutlinedPickerField("Gender", Gender.valueOf(gender).label, "gender", Modifier.fillMaxWidth().testTag("profile_gender"),
                        enabled = enabled, textStyle = RefreshDesign.Typography.Body, onClick = { genderMenu = true })
                    DropdownMenu(genderMenu, { genderMenu = false }) {
                        Gender.entries.forEach { option -> DropdownMenuItem(text = { Text(option.label) },
                            onClick = { gender = option.name; if (option == Gender.UNDISCLOSED) showGender = false; genderMenu = false },
                            modifier = Modifier.testTag("gender_${option.name}")) }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Show on profile", Modifier.weight(1f), style = RefreshDesign.Typography.Body)
                    Switch(showGender, { showGender = it }, enabled = enabled && gender != Gender.UNDISCLOSED.name,
                        modifier = Modifier.testTag("profile_gender_visible"))
                }
                Text("Signature", style = RefreshDesign.Typography.CardTitle)
                AppCommentField(signature, { signature = it }, enabled = enabled,
                    textStyle = RefreshDesign.Typography.Body,
                    minLines = 2, maxLines = 4, placeholder = { Text(DefaultSignature) },
                    modifier = Modifier.fillMaxWidth().testTag("profile_signature"))
            }
            RefreshSection {
                Text("Your interests", style = RefreshDesign.Typography.SectionTitle)
                Text("Choose what you enjoy doing together.", style = RefreshDesign.Typography.Body,
                    color = RefreshDesign.Colors.SecondaryText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Category.entries.forEach { category ->
                        AppFilterChip(category.name in interests,
                            { interests = if (category.name in interests) interests - category.name else interests + category.name },
                            label = { CategoryArtworkLabel(category) }, enabled = enabled,
                            modifier = Modifier.testTag("interest_${category.name}"))
                    }
                }
            }
        }
    }
}
