package com.shredlab.app.today

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shredlab.app.R

/** Only the way to the weight entry for now: the rest comes in its own PR (docs/BACKLOG.md). */
@Composable
fun TodayScreen(onEnterWeight: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Button(onClick = onEnterWeight) { Text(stringResource(R.string.today_enter_weight)) }
    }
}
