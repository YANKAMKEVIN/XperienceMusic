package com.xperiencemusic.shared.ui.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.xperiencemusic.shared.ui.theme.AppTypography
import com.xperiencemusic.shared.ui.theme.BrandColors
import com.xperiencemusic.shared.ui.theme.Sizes
import com.xperiencemusic.shared.ui.theme.Spacing

private val emailKeyboard = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send)
private val passwordKeyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Send)

/**
 * A pill with the send button inside it, like a message box: type, tap the arrow.
 * [isPassword] hides the text, for the store reviewers' account only.
 */
@Composable
fun EmailFieldPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    sendLabel: String,
    isError: Boolean,
    canSend: Boolean,
    isSending: Boolean,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        // Locked while the code is being sent: the address it goes to cannot change under it.
        enabled = !isSending,
        singleLine = true,
        interactionSource = interaction,
        keyboardOptions = if (isPassword) passwordKeyboard else emailKeyboard,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardActions = KeyboardActions(onSend = { onSend() }),
        textStyle = AppTypography.fieldInput.copy(color = if (isSending) colors.onSurfaceVariant else colors.onSurface),
        cursorBrush = BrandColors.gradient,
        modifier = modifier.fillMaxWidth(),
        decorationBox = { field ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .alpha(if (isSending) 0.6f else 1f)
                    .background(colors.surfaceContainerHigh, CircleShape)
                    .border(
                        Sizes.hairline,
                        when {
                            isError -> SolidColor(colors.error)
                            isFocused && !isSending -> BrandColors.gradient
                            else -> SolidColor(colors.outlineVariant)
                        },
                        CircleShape,
                    )
                    .padding(start = Spacing.l, end = Spacing.xsm, top = Spacing.xsm, bottom = Spacing.xsm),
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = AppTypography.fieldPlaceholder, color = colors.onSurfaceVariant)
                    field()
                }
                Box(
                    Modifier
                        .size(Sizes.compactTarget)
                        .clip(CircleShape)
                        .background(if (canSend || isSending) BrandColors.gradient else SolidColor(colors.surfaceContainer))
                        .clickable(enabled = canSend, onClickLabel = sendLabel, role = Role.Button, onClick = onSend),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSending) {
                        CircularProgressIndicator(color = BrandColors.onGradient, strokeWidth = Sizes.stroke, modifier = Modifier.size(Sizes.iconM))
                    } else {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = sendLabel,
                            tint = if (canSend) BrandColors.onGradient else colors.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    )
}
