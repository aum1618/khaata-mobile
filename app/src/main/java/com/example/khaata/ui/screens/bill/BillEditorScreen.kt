package com.example.khaata.ui.screens.bill

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.khaata.data.Account
import com.example.khaata.data.AppRepository
import com.example.khaata.data.accountOf
import com.example.khaata.data.Currency
import com.example.khaata.data.Money
import com.example.khaata.data.SplitCalculator
import com.example.khaata.data.SplitResult
import com.example.khaata.data.SplitType
import com.example.khaata.data.accountOf
import com.example.khaata.data.friends
import com.example.khaata.data.me
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.Avatar
import com.example.khaata.ui.components.ConfirmDialog
import com.example.khaata.ui.components.KhaataScaffold
import com.example.khaata.ui.components.KhaataTextField
import com.example.khaata.ui.components.KhaataTopBar
import com.example.khaata.ui.components.CompactNumberField
import com.example.khaata.ui.components.MessageState
import com.example.khaata.ui.components.PrimaryButton
import com.example.khaata.ui.components.ScreenPadding
import com.example.khaata.ui.components.StepIndicator
import com.example.khaata.ui.components.TextAction
import com.example.khaata.ui.theme.AvatarTone
import com.example.khaata.ui.theme.KhaataColors
import com.example.khaata.util.Validators

@Composable
fun BillEditorScreen(
    onClose: () -> Unit,
    onFinished: () -> Unit,
    onAddFriends: () -> Unit,
    viewModel: BillEditorViewModel = viewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val app by AppRepository.state.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val goBack: () -> Unit = { if (!viewModel.previous()) onClose() }
    BackHandler(onBack = goBack)

    val stepTitle = when (ui.step) {
        1 -> "Step 1: The basics"
        2 -> "Step 2: With who?"
        else -> "Step 3: Split style"
    }
    val amount = Validators.parseAmount(ui.amount) ?: 0.0
    // Bills are shared: people already on a bill stay pickable even when they are not my friends.
    val pickable = (app.friends + ui.selectedFriendIds.mapNotNull { app.accountOf(it) }).distinctBy { it.id }
    val people = listOfNotNull(app.me) + pickable.filter { it.id in ui.selectedFriendIds }
    // Live validation for the split step so "Create bill" mirrors the design's disabled state.
    val splitFailure = (SplitCalculator.calculate(ui.splitType, amount, people.map { it.id }, ui.inputs, app.currency) as? SplitResult.Failure)?.message

    val canContinue = when (ui.step) {
        1 -> ui.titleError == null && ui.amountError == null
        2 -> pickable.isNotEmpty() && ui.friendsError == null
        else -> splitFailure == null
    }

    KhaataScaffold(
        topBar = { KhaataTopBar(title = if (ui.isEditing) "Edit bill" else "Add a bill", onBack = goBack) },
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StepIndicator(ui.step, LastStep)
                Text(stepTitle, style = MaterialTheme.typography.headlineSmall, color = KhaataColors.OnBackground)
                when (ui.step) {
                    1 -> BasicsStep(ui, app.currency, viewModel)
                    2 -> FriendsStep(ui, app.currency, amount, pickable, viewModel)
                    else -> SplitStep(ui, app.currency, amount, app.me, app.accountOf(ui.payerId), people, splitFailure, viewModel)
                }
            }
            Footer(
                step = ui.step,
                isEditing = ui.isEditing,
                saving = ui.saving,
                canContinue = canContinue,
                onBack = goBack,
                onNext = viewModel::next,
                onSave = { viewModel.save(onFinished) },
                onDelete = { confirmDelete = true },
            )
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete this bill?",
            confirmLabel = "Delete",
            loading = ui.deleting,
            onConfirm = { viewModel.delete(onFinished) },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun Footer(
    step: Int,
    isEditing: Boolean,
    saving: Boolean,
    canContinue: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (step > 1) TextAction("Back", onBack, enabled = !saving)
        if (step < LastStep) {
            PrimaryButton("Next", onNext, enabled = canContinue, trailingIcon = AppIcons.Chevron, modifier = Modifier.weight(1f))
        } else {
            if (isEditing) {
                PrimaryButton(
                    "Delete bill", onDelete, enabled = !saving,
                    containerColor = KhaataColors.NegativeContainer, contentColor = KhaataColors.Negative,
                    modifier = Modifier.weight(1f),
                )
            }
            PrimaryButton(
                if (isEditing) "Update bill" else "Create bill", onSave,
                enabled = canContinue, loading = saving, modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BasicsStep(ui: BillEditorUiState, currency: Currency, vm: BillEditorViewModel) {
    KhaataTextField(
        value = ui.title, onValueChange = vm::onTitle,
        label = "What is this?", placeholder = "e.g. Dinner, groceries...",
        leadingIcon = AppIcons.Receipt, error = ui.titleError,
    )
    KhaataTextField(
        value = ui.amount, onValueChange = vm::onAmount,
        label = "Amount", placeholder = "${currency.symbol} 0.00",
        leadingIcon = AppIcons.Wallet, keyboardType = KeyboardType.Decimal, error = ui.amountError,
        largeValue = true,
    )
    KhaataTextField(
        value = ui.notes, onValueChange = vm::onNotes,
        label = "Notes (optional)", placeholder = "Any extra context...",
        leadingIcon = AppIcons.Notes, singleLine = false, minHeight = 140.dp,
    )
}

/** Title + amount recap shown at the top of steps 2 and 3. */
@Composable
private fun BillSummary(title: String, amountText: String, amountBelow: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(KhaataColors.Surface).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcons.Receipt, null, tint = KhaataColors.Primary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(16.dp))
        if (amountBelow) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = KhaataColors.OnBackground, maxLines = 1)
                Text(amountText, style = MaterialTheme.typography.bodyLarge, color = KhaataColors.Muted)
            }
        } else {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = KhaataColors.OnBackground, modifier = Modifier.weight(1f), maxLines = 1)
            Text(amountText, style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = KhaataColors.OnBackground)
        }
    }
}

@Composable
private fun FriendsStep(
    ui: BillEditorUiState,
    currency: Currency,
    amount: Double,
    friends: List<Account>,
    vm: BillEditorViewModel,
) {
    BillSummary(ui.title, Money.format(amount, currency), amountBelow = true)
    Text("Pick friends", style = MaterialTheme.typography.titleMedium, color = KhaataColors.OnBackground)
    if (friends.isEmpty()) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(KhaataColors.Surface).padding(vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Box(
                Modifier.size(72.dp).clip(RoundedCornerShape(28.dp)).background(KhaataColors.SurfaceHigh),
                contentAlignment = Alignment.Center,
            ) { Icon(AppIcons.Squad, null, tint = KhaataColors.Primary, modifier = Modifier.size(30.dp)) }
            Text("No squad yet.", style = MaterialTheme.typography.titleLarge, color = KhaataColors.Muted)
        }
        Text("Pick at least one friend", style = MaterialTheme.typography.bodyMedium, color = KhaataColors.Negative, modifier = Modifier.padding(horizontal = 8.dp))
        return
    }
    friends.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { friend ->
                FriendTile(friend, friend.id in ui.selectedFriendIds, { vm.toggleFriend(friend.id) }, Modifier.weight(1f))
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    ui.friendsError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = KhaataColors.Negative, modifier = Modifier.padding(horizontal = 8.dp)) }
}

@Composable
private fun FriendTile(friend: Account, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val content = if (selected) KhaataColors.OnSecondaryContainer else KhaataColors.OnBackground
    Column(
        modifier
            .clip(RoundedCornerShape(28.dp))
            .background(if (selected) KhaataColors.SecondaryContainer else KhaataColors.Surface)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Avatar(friend.name, size = 44.dp, photo = friend.photo)
            Spacer(Modifier.weight(1f))
            if (selected) Icon(AppIcons.Check, contentDescription = "Selected", tint = content, modifier = Modifier.size(26.dp))
        }
        Text(friend.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), color = content, maxLines = 1)
    }
}

@Composable
private fun SplitStep(
    ui: BillEditorUiState,
    currency: Currency,
    amount: Double,
    me: Account?,
    payer: Account?,
    people: List<Account>,
    splitFailure: String?,
    vm: BillEditorViewModel,
) {
    BillSummary(ui.title, Money.format(amount, currency), amountBelow = false)

    // Payer
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(KhaataColors.Surface)
                .clickable { menuOpen = true }
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcons.Person, null, tint = KhaataColors.Muted, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Who paid?", style = MaterialTheme.typography.labelMedium, color = KhaataColors.Primary)
                Text(
                    if (payer?.id == me?.id) "You" else payer?.name.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge, color = KhaataColors.OnBackground,
                )
            }
            Icon(AppIcons.Expand, null, tint = KhaataColors.Muted)
        }
        DropdownMenu(
            expanded = menuOpen, onDismissRequest = { menuOpen = false },
            containerColor = KhaataColors.SurfaceHigh, shape = RoundedCornerShape(24.dp),
            modifier = Modifier.widthIn(min = 240.dp),
        ) {
            people.forEach { person ->
                val selected = person.id == payer?.id
                DropdownMenuItem(
                    text = {
                        Text(
                            if (person.id == me?.id) "You" else person.name.substringBefore(' '),
                            color = if (selected) KhaataColors.OnPrimaryContainer else KhaataColors.OnBackground,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    },
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) KhaataColors.PrimaryContainer else androidx.compose.ui.graphics.Color.Transparent),
                    onClick = { vm.setPayer(person.id); menuOpen = false },
                )
            }
        }
    }

    // Split style
    Text("How do we split?", style = MaterialTheme.typography.titleMedium, color = KhaataColors.OnBackground)
    val types = SplitType.entries
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        types.forEachIndexed { index, type ->
            val selected = type == ui.splitType
            val outer = 28.dp
            val inner = 12.dp
            val shape = RoundedCornerShape(
                topStart = if (index == 0) outer else inner, bottomStart = if (index == 0) outer else inner,
                topEnd = if (index == types.lastIndex) outer else inner, bottomEnd = if (index == types.lastIndex) outer else inner,
            )
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(if (selected) KhaataColors.PrimaryContainer else KhaataColors.SurfaceHigh)
                    .clickable { vm.setSplitType(type) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    type.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) KhaataColors.OnPrimaryContainer else KhaataColors.Muted,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }

    // Per-person values
    if (ui.splitType == SplitType.EQUAL) {
        EqualSplitCard(people, amount, currency, me?.id)
        return
    }
    val sum = people.sumOf { (ui.inputs[it.id]?.toDoubleOrNull() ?: 0.0) }
    val remaining = when (ui.splitType) {
        SplitType.UNEQUAL -> amount - sum
        SplitType.PERCENTAGE -> 100.0 - sum
        else -> null
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(KhaataColors.Surface).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (remaining != null) {
            val ok = kotlin.math.abs(remaining) < 0.005
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Remaining", style = MaterialTheme.typography.bodyLarge, color = KhaataColors.Muted, modifier = Modifier.weight(1f))
                val text = if (ui.splitType == SplitType.PERCENTAGE) "${trimNumber(remaining)}%"
                else (if (remaining < 0) "-" else "") .let { sign -> Money.format(kotlin.math.abs(remaining), currency).let { "${currency.symbol} $sign${it.removePrefix("${currency.symbol} ")}" } }
                Text(
                    text,
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (ok) KhaataColors.Positive else KhaataColors.Negative,
                )
            }
        }
        people.forEach { person ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(person.name, size = 44.dp, tone = if (person.id == me?.id) AvatarTone.Indigo else AvatarTone.forName(person.name), photo = person.photo)
                Spacer(Modifier.width(12.dp))
                Text(
                    if (person.id == me?.id) "You" else person.name.substringBefore(' '),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                    color = KhaataColors.OnBackground, modifier = Modifier.weight(1f),
                )
                CompactNumberField(
                    value = ui.inputs[person.id].orEmpty(),
                    onValueChange = { vm.setInput(person.id, it) },
                    placeholder = "0",
                    prefix = if (ui.splitType == SplitType.UNEQUAL) "${currency.symbol} " else "",
                    suffix = if (ui.splitType == SplitType.PERCENTAGE) "%" else "",
                    modifier = Modifier.width(150.dp),
                )
            }
        }
        if (ui.splitType == SplitType.SHARES) Spacer(Modifier.height(40.dp)) else Spacer(Modifier.height(8.dp))
    }
    splitFailure?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = KhaataColors.Negative, modifier = Modifier.padding(horizontal = 8.dp))
    }
}

@Composable
private fun EqualSplitCard(people: List<Account>, amount: Double, currency: Currency, meId: String?) {
    val each = if (people.isEmpty()) 0.0 else amount / people.size
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(KhaataColors.Surface).padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Each person pays:", style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), color = KhaataColors.Muted)
        Text(
            Money.format(each, currency),
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
            color = KhaataColors.Primary, maxLines = 1,
        )
        Row(horizontalArrangement = Arrangement.spacedBy((-12).dp)) {
            people.forEach {
                Avatar(it.name, size = 44.dp, tone = if (it.id == meId) AvatarTone.Indigo else AvatarTone.forName(it.name), photo = it.photo)
            }
        }
        Text("${people.size} people splitting equally", style = MaterialTheme.typography.bodyLarge, color = KhaataColors.Muted)
    }
}

private fun trimNumber(v: Double): String =
    if (kotlin.math.abs(v - v.toLong()) < 0.005) v.toLong().toString() else String.format(java.util.Locale.US, "%.2f", v)
