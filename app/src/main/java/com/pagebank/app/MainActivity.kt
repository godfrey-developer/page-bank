package com.pagebank.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.pagebank.app.data.model.DefaultCollections
import com.pagebank.app.data.util.UrlExtractor
import com.pagebank.app.ui.MainViewModel
import com.pagebank.app.ui.PageBankScreen
import com.pagebank.app.ui.PendingIncomingLink
import com.pagebank.app.ui.theme.PageBankTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as PageBankApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            PageBankTheme {
                PageBankScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                if (intent.type?.startsWith("text/") == true) {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                    val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
                    val url = UrlExtractor.extractUrl(sharedText) ?: UrlExtractor.normalizeInputUrl(sharedText)
                    if (url != null) {
                        val cleanedNote = sharedText.replace(url, "").trim()
                            .takeIf { it.isNotBlank() && it != sharedSubject }
                            .orEmpty()
                        viewModel.setPendingIncomingLink(
                            PendingIncomingLink(
                                url = url,
                                suggestedTitle = sharedSubject,
                                suggestedNote = cleanedNote
                            )
                        )
                    }
                }
            }

            Intent.ACTION_VIEW -> {
                val data = intent.data ?: return
                if (data.scheme == "pagebank" && data.host == "save") {
                    val targetUrl = data.getQueryParameter("url")?.let { UrlExtractor.normalizeInputUrl(it) }
                    if (targetUrl != null) {
                        viewModel.setPendingIncomingLink(
                            PendingIncomingLink(
                                url = targetUrl,
                                suggestedTitle = data.getQueryParameter("title").orEmpty(),
                                suggestedNote = data.getQueryParameter("note").orEmpty(),
                                suggestedCollection = data.getQueryParameter("collection")
                                    ?.takeIf { it.isNotBlank() }
                                    ?: DefaultCollections.WATCH_LATER
                            )
                        )
                    }
                }
            }
        }
    }
}
