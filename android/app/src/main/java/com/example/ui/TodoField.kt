package com.example.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.example.R
import design0.platform.LocalD0
import design0.platform.R as D0R
import design0.platform.d0IconPainter

/** 必填说明始终可见。空白草稿在离开字段时提示，修正立即清除。 */
@Composable
internal fun TodoField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes labelRes: Int,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    enabled: Boolean = true,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge
) {
    val label = stringResource(labelRes)
    var focused by remember { mutableStateOf(false) }
    var edited by rememberSaveable { mutableStateOf(false) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    val showError = required && enabled && invalid && value.isBlank()
    val message = stringResource(R.string.required_message, label)
    val tokens = LocalD0.current
    OutlinedTextField(
        value = value,
        onValueChange = {
            edited = true
            if (it.isNotBlank()) invalid = false
            onValueChange(it)
        },
        label = {
            Row {
                Text(label)
                if (required) Text(" · " + stringResource(R.string.required_label))
            }
        },
        modifier = modifier.onFocusChanged {
            if (focused && !it.isFocused && (edited || value.isNotEmpty())) {
                invalid = value.isBlank()
            }
            focused = it.isFocused
        }.semantics { if (showError) error(message) },
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = textStyle,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = if (singleLine) MaterialTheme.shapes.small else MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = tokens.colorTextStrong,
            unfocusedTextColor = tokens.colorTextStrong,
            focusedLabelColor = tokens.colorTextStrong,
            focusedBorderColor = tokens.colorFocus,
            cursorColor = tokens.colorTextStrong,
            focusedContainerColor = tokens.colorSurfaceRaised,
            unfocusedContainerColor = tokens.colorSurfaceRaised,
            errorContainerColor = tokens.colorSurfaceRaised,
            unfocusedBorderColor = tokens.colorStrokeControl,
            errorBorderColor = tokens.colorStrokeControl
        ),
        isError = showError,
        trailingIcon = if (showError) {
            { Icon(d0IconPainter(D0R.drawable.d0_triangle_exclamation_point_md), null) }
        } else null,
        supportingText = if (required) {
            { Text(if (showError) message else " ") }
        } else null
    )
}
