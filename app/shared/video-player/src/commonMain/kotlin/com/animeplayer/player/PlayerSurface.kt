package com.animeplayer.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun PlayerSurface(controller: PlayerController, modifier: Modifier)