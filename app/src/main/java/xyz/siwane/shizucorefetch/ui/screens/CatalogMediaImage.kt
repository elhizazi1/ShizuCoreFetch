package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

/** Media artwork only; avoid animated loaders in the dense icon lists. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CatalogMediaImage(
    model: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    onSuccess: () -> Unit = {},
    onError: () -> Unit = {}
) {
    var loading by remember(model) { mutableStateOf(model.isNotBlank()) }
    var showSpinner by remember(model) { mutableStateOf(false) }
    LaunchedEffect(model, loading) {
        showSpinner = false
        if (loading) {
            delay(200)
            showSpinner = true
        }
    }

    Box(modifier = modifier, propagateMinConstraints = true) {
        AsyncImage(
            model = model.takeIf { it.isNotBlank() },
            contentDescription = contentDescription,
            contentScale = contentScale,
            onLoading = { loading = model.isNotBlank() },
            onSuccess = {
                loading = false
                onSuccess()
            },
            onError = {
                loading = false
                onError()
            }
        )
        if (loading && showSpinner) {
            // The overlay does not participate in image measurement.
            Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                ContainedLoadingIndicator(
                    modifier = Modifier.size(36.dp),
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    indicatorColor = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
