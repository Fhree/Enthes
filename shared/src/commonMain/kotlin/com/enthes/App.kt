package com.enthes

import androidx.compose.runtime.Composable
import com.enthes.presentation.navigation.EnthesNavigationShell
import com.enthes.presentation.theme.EnthesTheme

@Composable
fun App() {
    EnthesTheme {
        EnthesNavigationShell()
    }
}
