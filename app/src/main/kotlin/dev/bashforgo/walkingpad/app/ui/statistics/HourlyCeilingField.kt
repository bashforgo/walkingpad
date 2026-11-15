package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * A field of [hourlyCeilingSetting]'s value in its [unit], under [label]. A number over 0 at its
 * precision and at most its maximum goes to [onValueChange] once the field is done (the
 * keyboard's done, or the focus leaving); any other shows as an error while typed, goes nowhere,
 * and gives way to the value when done. A trailing clear icon, enabled where the value is
 * non-default, resets it to default through [onResetToDefault]. Digits are ASCII, the decimal
 * separator the locale's.
 */
@Composable
fun HourlyCeilingField(
    label: String,
    hourlyCeilingSetting: HourlyCeilingSetting,
    unit: String,
    onValueChange: (Double) -> Unit,
    onResetToDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val numberOfFractionDigits = hourlyCeilingSetting.numberOfFractionDigits
    val isNonDefault = hourlyCeilingSetting.isNonDefault
    val decimalSeparator =
        DecimalFormatSymbols.getInstance(LocalConfiguration.current.locales[0]).decimalSeparator
    val valueText = String.format(
        Locale.ROOT,
        "%.${numberOfFractionDigits}f",
        hourlyCeilingSetting.value,
    )
        .replace('.', decimalSeparator)
    var text by remember(valueText, isNonDefault) { mutableStateOf(valueText) }
    val number = text.replace(decimalSeparator, '.').toDoubleOrNull()?.takeIf { number ->
        val isOverZero =
            number.isFinite() && (number * 10.0.pow(numberOfFractionDigits)).roundToLong() > 0
        isOverZero && number <= hourlyCeilingSetting.maximum
    }
    val focusManager = LocalFocusManager.current
    val keyboardType = if (numberOfFractionDigits ==
        0
    ) {
        KeyboardType.Number
    } else {
        KeyboardType.Decimal
    }
    OutlinedTextField(
        text,
        onValueChange = { changedText -> text = changedText },
        modifier.onFocusChanged { focusState ->
            val isDone = !focusState.isFocused && text != valueText
            if (isDone) number?.let(onValueChange) ?: run { text = valueText }
        },
        label = { Text(label) },
        trailingIcon = {
            IconButton(onClick = onResetToDefault, enabled = isNonDefault) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    stringResource(R.string.statistics_settings_reset_to_default),
                )
            }
        },
        suffix = { Text(unit) },
        isError = number == null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        singleLine = true,
    )
}

@PreviewLightDark
@Composable
private fun HourlyCeilingFieldPreview() = Theme {
    Surface {
        HourlyCeilingField(
            stringResource(R.string.statistics_settings_distance),
            HourlyCeilingSetting(
                value = 5.0,
                defaultValue = 4.0,
                maximum = 30.0,
                numberOfFractionDigits = 1,
            ),
            stringResource(R.string.statistics_settings_km),
            onValueChange = {},
            onResetToDefault = {},
        )
    }
}
