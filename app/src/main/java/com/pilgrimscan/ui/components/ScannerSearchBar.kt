package com.pilgrimscan.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimBorderHover
import com.pilgrimscan.ui.theme.PilgrimInputBg
import com.pilgrimscan.ui.theme.PilgrimStatusGreen
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@Composable
fun ScannerSearchBar(
    query: String,
    hasActiveFilter: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterClick: () -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.search_placeholder), color = PilgrimTextSec) },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
        trailingIcon = {
            IconButton(onClick = onFilterClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_filter),
                    contentDescription = null,
                    tint = if (hasActiveFilter) PilgrimStatusGreen else PilgrimTextSec,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = PilgrimTextWhite,
                unfocusedTextColor = PilgrimTextWhite,
                focusedBorderColor = PilgrimBorderHover,
                unfocusedBorderColor = PilgrimBorder,
                focusedContainerColor = PilgrimInputBg,
                unfocusedContainerColor = PilgrimInputBg,
            ),
    )
}
