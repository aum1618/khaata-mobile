package com.example.khaata.ui.screens.main

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.khaata.navigation.Routes
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.KhaataBottomBar
import com.example.khaata.ui.components.KhaataScaffold
import com.example.khaata.ui.components.TabItem
import com.example.khaata.ui.theme.KhaataColors

/** Shared shell for the tab screens: bottom navigation and the "Add a bill" button. */
@Composable
fun MainScaffold(
    currentRoute: String,
    onTabSelected: (String) -> Unit,
    onAddBill: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val tabs = listOf(
        TabItem(Routes.Hub, "Hub", AppIcons.Home),
        TabItem(Routes.Squad, "Squad", AppIcons.Squad),
        TabItem(Routes.Settings, "Me", AppIcons.Settings),
    )
    KhaataScaffold(
        bottomBar = { KhaataBottomBar(tabs, currentRoute, onTabSelected) },
        floatingActionButton = { if (onAddBill != null) AddBillButton(onAddBill) },
        content = content,
    )
}

@Composable
fun AddBillButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 58.dp),
        shape = RoundedCornerShape(30.dp),
        containerColor = KhaataColors.Primary,
        contentColor = KhaataColors.OnPrimary,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
    ) {
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text("Add a bill", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}
