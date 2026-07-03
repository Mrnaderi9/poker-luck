package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.PokerApp
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.PokerViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: PokerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                PokerApp(viewModel = viewModel)
            }
        }
    }
}
