package com.example.repbook.core.designsystem

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.core.text.htmlEncode

/**
 * A string resource that contains <b>bold</b> parts (written as &lt;b> in strings.xml).
 * Arguments are escaped, so names from program files can't add their own formatting.
 */
@Composable
fun htmlString(@StringRes id: Int, vararg args: String): AnnotatedString {
    val escaped = args.map { it.htmlEncode() }.toTypedArray()
    return AnnotatedString.fromHtml(stringResource(id, *escaped))
}
