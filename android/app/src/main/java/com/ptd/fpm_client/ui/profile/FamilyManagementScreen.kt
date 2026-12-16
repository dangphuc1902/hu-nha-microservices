package com.ptd.fpm_client.ui.profile

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.data.remote.models.CreateFamilyRequest
import com.ptd.fpm_client.data.remote.models.FamilyDto
import com.ptd.fpm_client.data.remote.models.FamilyInvitationDto
import com.ptd.fpm_client.data.remote.models.FamilyMemberDto
import com.ptd.fpm_client.data.remote.models.WalletDto
import com.ptd.fpm_client.data.repository.RemoteRepository
import com.ptd.fpm_client.ui.auth.AuthViewModel
import com.ptd.fpm_client.ui.components.AvatarStack
import com.ptd.fpm_client.ui.components.GlassCard
import com.ptd.fpm_client.ui.theme.AccentPink
import com.ptd.fpm_client.ui.theme.ColorExpense
import com.ptd.fpm_client.ui.theme.ColorIncome
import com.ptd.fpm_client.ui.theme.ColorTransfer
import com.ptd.fpm_client.ui.theme.DarkBackgroundStart
import com.ptd.fpm_client.ui.theme.PrimaryTeal
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyManagementScreen(
    viewModel: FamilyViewModel,
    authViewModel: AuthViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val families by viewModel.families.collectAsState()
    val invitations by viewModel.invitations.collectAsState()
    val state by viewModel.state.collectAsState()
    val userProfile by authViewModel.userProfile.collectAsState()
    val userEmail = userProfile?.email ?: ""

    // local list of shared wallets
    var sharedWallets by remember { mutableStateOf<List<WalletDto>>(emptyList()) }
    var selectedTabIndex by remember { mutableStateOf(0) }
    var showCreateFamilyDialog by remember { mutableStateOf(false) }

    // Fetch repository reference from ViewModel via reflection to keep APIs clean,
    // or just let the VM handle operations. We also load shared wallets locally.
    val remoteRepositoryField = runCatching {
        val field = FamilyViewModel::class.java.getDeclaredField("remoteRepository")
        field.isAccessible = true
        field.get(viewModel) as RemoteRepository
    }.getOrNull()

    LaunchedEffect(userEmail) {
        viewModel.loadFamilies()
        if (userEmail.isNotEmpty()) {
            viewModel.loadInvitations(userEmail)
        }
        remoteRepositoryField?.let { repo ->
            repo.getWallets().onSuccess { list ->
                sharedWallets = list.filter { it.familyId != null }
            }
        }
    }

    // handle feedback message toast
    LaunchedEffect(state) {
        if (state is FamilyState.Success) {
            Toast.makeText(context, (state as FamilyState.Success).message, Toast.LENGTH_SHORT).show()
        } else if (state is FamilyState.Error) {
            Toast.makeText(context, (state as FamilyState.Error).error, Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DarkBackgroundStart, com.ptd.fpm_client.ui.theme.DarkBackgroundEnd)
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Gia đình",
                            fontWeight = FontWeight.ExtraBold,
                            color = com.ptd.fpm_client.ui.theme.TextPrimary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = com.ptd.fpm_client.ui.theme.TextPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            },
            floatingActionButton = {
                if (selectedTabIndex == 0) {
                    FloatingActionButton(
                        onClick = { showCreateFamilyDialog = true },
                        containerColor = PrimaryTeal,
                        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Create Family")
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Sleek TabRow switcher
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color.Transparent,
                    contentColor = PrimaryTeal,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                            color = PrimaryTeal
                        )
                    },
                    divider = {}
                ) {
                    val tabs = listOf("Gia đình", "Ví chung", "Lời mời & Mời")
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = {
                                Text(
                                    text = title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (selectedTabIndex == index) PrimaryTeal else com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f)
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    when (selectedTabIndex) {
                        0 -> FamilyTabContent(
                            families = families,
                            viewModel = viewModel,
                            remoteRepository = remoteRepositoryField
                        )
                        1 -> SharedWalletsTabContent(
                            wallets = sharedWallets
                        )
                        2 -> InviteTabContent(
                            invitations = invitations,
                            families = families,
                            viewModel = viewModel,
                            userEmail = userEmail
                        )
                    }
                }
            }
        }
    }

    if (showCreateFamilyDialog && remoteRepositoryField != null) {
        CreateFamilyDialog(
            onDismiss = { showCreateFamilyDialog = false },
            onCreate = { name, desc ->
                scope.launch {
                    remoteRepositoryField.createFamily(CreateFamilyRequest(name, desc)).onSuccess {
                        Toast.makeText(context, "Tạo gia đình thành công!", Toast.LENGTH_SHORT).show()
                        viewModel.loadFamilies()
                        showCreateFamilyDialog = false
                    }.onFailure {
                        Toast.makeText(context, "Thất bại: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

// ─────────────────────────────────────────────
// Tab 1: Gia Đình
// ─────────────────────────────────────────────
@Composable
fun FamilyTabContent(
    families: List<FamilyDto>,
    viewModel: FamilyViewModel,
    remoteRepository: RemoteRepository?
) {
    if (families.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.People,
                    contentDescription = null,
                    tint = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.3f),
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Bạn chưa tham gia nhóm gia đình nào",
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp
                )
                Text(
                    text = "Hãy nhấn nút + ở góc để tạo nhóm gia đình mới của riêng bạn",
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(families) { family ->
                FamilyGlassCard(
                    family = family,
                    viewModel = viewModel,
                    remoteRepository = remoteRepository
                )
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

@Composable
fun FamilyGlassCard(
    family: FamilyDto,
    viewModel: FamilyViewModel,
    remoteRepository: RemoteRepository?
) {
    var expanded by remember { mutableStateOf(false) }
    var membersList by remember { mutableStateOf<List<FamilyMemberDto>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(family.id) {
        if (remoteRepository != null) {
            remoteRepository.getFamilyMembers(family.id).onSuccess {
                membersList = it
            }
        }
    }

    GlassCard {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = family.name,
                        color = PrimaryTeal,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = family.description ?: "Gia đình yêu thương",
                        color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                // Mini member stack indicators
                if (!expanded && membersList.isNotEmpty()) {
                    AvatarStack(
                        names = membersList.map { it.fullName },
                        avatarSize = 28.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { expanded = !expanded },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (expanded) AccentPink else com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f),
                    contentColor = com.ptd.fpm_client.ui.theme.TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (expanded) "Ẩn thành viên" else "Xem chi tiết thành viên")
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Divider(color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f), modifier = Modifier.padding(bottom = 12.dp))
                    
                    if (membersList.isEmpty()) {
                        CircularProgressIndicator(
                            color = PrimaryTeal,
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.CenterHorizontally)
                        )
                    } else {
                        membersList.forEach { member ->
                            GlassMemberRow(member)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassMemberRow(member: FamilyMemberDto) {
    val isOwner = member.role == "OWNER"
    val badgeColor = if (isOwner) AccentPink else PrimaryTeal
    val roleText = if (isOwner) "Chủ hộ" else "Thành viên"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.04f)),
        border = BorderStroke(0.5.dp, com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.fullName,
                    fontWeight = FontWeight.Bold,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary,
                    fontSize = 14.sp
                )
                Text(
                    text = member.joinedAt?.take(10) ?: "Đã tham gia",
                    fontSize = 11.sp,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor.copy(alpha = 0.15f))
                    .border(BorderStroke(1.dp, badgeColor.copy(alpha = 0.3f)), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = roleText,
                    color = badgeColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// Tab 2: Ví Chung
// ─────────────────────────────────────────────
@Composable
fun SharedWalletsTabContent(wallets: List<WalletDto>) {
    if (wallets.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Wallet,
                    contentDescription = null,
                    tint = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.3f),
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Không tìm thấy ví chung nào",
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp
                )
                Text(
                    text = "Ví chung được chia sẻ trong nhóm gia đình sẽ hiển thị ở đây",
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(wallets) { wallet ->
                GlassWalletCard(wallet)
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

@Composable
fun GlassWalletCard(wallet: WalletDto) {
    val formatter = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))
    
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(PrimaryTeal.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Wallet,
                    contentDescription = null,
                    tint = PrimaryTeal,
                    modifier = Modifier.size(22.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = wallet.name,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Ví liên kết nhóm: ID ${wallet.familyId}",
                    fontSize = 11.sp,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f)
                )
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatter.format(wallet.balance),
                    color = ColorIncome,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(PrimaryTeal.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Ví Chung",
                        color = PrimaryTeal,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// Tab 3: Mời & Lời Mời
// ─────────────────────────────────────────────
@Composable
fun InviteTabContent(
    invitations: List<FamilyInvitationDto>,
    families: List<FamilyDto>,
    viewModel: FamilyViewModel,
    userEmail: String
) {
    var inviteeEmail by remember { mutableStateOf("") }
    var selectedFamilyId by remember { mutableStateOf<Long?>(null) }
    var isSending by remember { mutableStateOf(false) }

    LaunchedEffect(families) {
        if (families.isNotEmpty() && selectedFamilyId == null) {
            selectedFamilyId = families.first().id
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Section: Lời mời gia nhập
        if (invitations.isNotEmpty()) {
            item {
                Text(
                    text = "Lời mời đang chờ duyệt",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = PrimaryTeal
                )
            }
            
            items(invitations) { invitation ->
                GlassInvitationItem(
                    invitation = invitation,
                    onAccept = { viewModel.acceptInvitation(invitation.id, userEmail) },
                    onReject = { viewModel.rejectInvitation(invitation.id, userEmail) }
                )
            }
        }

        // Section: Gửi lời mời mới
        item {
            Text(
                text = "Gửi lời mời thành viên",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = PrimaryTeal
            )
        }

        item {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "Mời người thân vào nhóm gia đình để chia sẻ hạn mức ví",
                        color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )

                    if (families.isEmpty()) {
                        Text(
                            text = "⚠️ Hãy tạo nhóm gia đình trước khi mời thành viên khác",
                            color = AccentPink,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    } else {
                        // Dropdown selection for family groups
                        var expandedDropDown by remember { mutableStateOf(false) }
                        val activeFamilyName = families.find { it.id == selectedFamilyId }?.name ?: "Chọn nhóm gia đình"

                        Column {
                            Text(
                                text = "Chọn nhóm gia đình:",
                                color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f),
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.05f))
                                    .border(BorderStroke(1.dp, com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f)), RoundedCornerShape(12.dp))
                                    .clickable { expandedDropDown = true }
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = activeFamilyName, color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Icon(imageVector = Icons.Default.People, contentDescription = null, tint = PrimaryTeal)
                                }

                                DropdownMenu(
                                    expanded = expandedDropDown,
                                    onDismissRequest = { expandedDropDown = false },
                                    modifier = Modifier.background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    families.forEach { f ->
                                        DropdownMenuItem(
                                            text = { Text(f.name, color = com.ptd.fpm_client.ui.theme.TextPrimary) },
                                            onClick = {
                                                selectedFamilyId = f.id
                                                expandedDropDown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Email input textfield
                        Column {
                            Text(
                                text = "Email của người nhận lời mời:",
                                color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f),
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = inviteeEmail,
                                onValueChange = { inviteeEmail = it },
                                placeholder = { Text("example@gmail.com", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.3f)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrimaryTeal,
                                    unfocusedBorderColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f),
                                    focusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary,
                                    unfocusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary
                                )
                            )
                        }

                        Button(
                            onClick = {
                                if (selectedFamilyId != null && inviteeEmail.contains("@")) {
                                    viewModel.inviteMember(selectedFamilyId!!, inviteeEmail)
                                    inviteeEmail = ""
                                }
                            },
                            enabled = inviteeEmail.contains("@") && selectedFamilyId != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryTeal,
                                contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gửi Lời Mời Ngay")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
fun GlassInvitationItem(
    invitation: FamilyInvitationDto,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PrimaryTeal.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Mail,
                    contentDescription = null,
                    tint = PrimaryTeal,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = invitation.familyName ?: "Nhóm Gia Đình Mới",
                    color = com.ptd.fpm_client.ui.theme.TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
                Text(
                    text = "Người mời: ID ${invitation.inviterId}",
                    fontSize = 11.sp,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onReject,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ColorExpense.copy(alpha = 0.15f),
                        contentColor = ColorExpense
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Từ chối", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ColorIncome.copy(alpha = 0.15f),
                        contentColor = ColorIncome
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Nhận", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CreateFamilyDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tạo nhóm Gia đình", fontWeight = FontWeight.Bold, color = com.ptd.fpm_client.ui.theme.TextPrimary) },
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Nhập thông tin cho nhóm gia đình mới của bạn:", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.7f), fontSize = 13.sp)
                
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên Gia Đình", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary,
                        unfocusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary,
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f)
                    )
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Mô tả ngắn", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f)) },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary,
                        unfocusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary,
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f)
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, desc) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary)
            ) {
                Text("Tạo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f))
            }
        }
    )
}
