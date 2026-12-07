/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.about

import android.content.res.Configuration
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.ScreenScaffold
import me.zhanghai.android.files.compose.theme.MaterialFilesTheme

@Composable
fun AboutScreen(
    onNavigateUp: () -> Unit,
    onOpenUrl: (Uri) -> Unit,
    onShowLicenses: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScreenScaffold(
        title = stringResource(R.string.about_title),
        onNavigateUp = onNavigateUp,
        modifier = modifier
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(R.mipmap.launcher_icon_foreground),
                                contentDescription = null,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = stringResource(R.string.app_version),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        AboutRow(
                            iconRes = R.drawable.information_icon_white_24dp,
                            titleRes = R.string.about_version_title,
                            onClick = null
                        )
                        AboutRow(
                            iconRes = R.drawable.github_icon_white_24dp,
                            titleRes = R.string.about_github_title,
                            onClick = { onOpenUrl(GITHUB_URI) }
                        )
                        AboutRow(
                            iconRes = R.drawable.text_file_icon_white_24dp,
                            titleRes = R.string.about_licenses_title,
                            onClick = onShowLicenses
                        )
//#ifdef NONFREE
                        AboutRow(
                            iconRes = R.drawable.lock_icon_white_24dp,
                            titleRes = R.string.about_privacy_policy_title,
                            onClick = { onOpenUrl(PRIVACY_POLICY_URI) }
                        )
//#endif
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.about_author_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                        AboutRow(
                            iconRes = R.drawable.person_icon_white_24dp,
                            titleRes = R.string.about_author_name_title,
                            onClick = { onOpenUrl(AUTHOR_RESUME_URI) }
                        )
                        AboutRow(
                            iconRes = R.drawable.github_icon_white_24dp,
                            titleRes = R.string.about_author_github_title,
                            onClick = { onOpenUrl(AUTHOR_GITHUB_URI) }
                        )
                        AboutRow(
                            iconRes = R.drawable.twitter_icon_white_24dp,
                            titleRes = R.string.about_author_twitter_title,
                            onClick = { onOpenUrl(AUTHOR_TWITTER_URI) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutRow(
    @DrawableRes iconRes: Int,
    @StringRes titleRes: Int,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(enabled = onClick != null, onClick = { onClick?.invoke() })
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1
        )
    }
}

private val GITHUB_URI = Uri.parse("https://github.com/zhanghai/MaterialFiles")
private val PRIVACY_POLICY_URI =
    Uri.parse("https://github.com/zhanghai/MaterialFiles/blob/master/PRIVACY.md")
private val AUTHOR_RESUME_URI = Uri.parse("https://resume.zhanghai.me/")
private val AUTHOR_GITHUB_URI = Uri.parse("https://github.com/zhanghai")
private val AUTHOR_TWITTER_URI = Uri.parse("https://twitter.com/zhanghai95")

@Preview(showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun AboutScreenPreview() {
    MaterialFilesTheme {
        AboutScreen(onNavigateUp = {}, onOpenUrl = {}, onShowLicenses = {})
    }
}
