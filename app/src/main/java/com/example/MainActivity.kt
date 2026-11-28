package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.example.ui.navigation.KadaiOrderApp

class MainActivity : FragmentActivity() {
    private var backgroundLockCallback: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KadaiOrderApp(
                onRegisterBackgroundLock = { callback ->
                    backgroundLockCallback = callback
                }
            )
        }
    }

    override fun onStop() {
        super.onStop()
        backgroundLockCallback?.invoke()
    }
}
