package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.ui.GameViewModel
import com.example.ui.screens.GameScreen
import com.example.ui.screens.IntroLoadingScreen
import com.example.ui.theme.BlockShotTheme

class MainActivity : ComponentActivity() {

    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            BlockShotTheme {
                var showIntro by rememberSaveable { mutableStateOf(true) }

                AnimatedContent(
                    targetState = showIntro,
                    transitionSpec = {
                        (fadeIn(tween(420)) + scaleIn(initialScale = 0.96f, animationSpec = tween(420)))
                            .togetherWith(fadeOut(tween(320)))
                    },
                    label = "intro_to_game"
                ) { isIntro ->
                    if (isIntro) {
                        IntroLoadingScreen(onFinished = { showIntro = false })
                    } else {
                        GameScreen(viewModel = gameViewModel)
                    }
                }
            }
        }
    }
}
