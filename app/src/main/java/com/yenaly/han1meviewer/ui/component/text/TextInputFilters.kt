package com.yenaly.han1meviewer.ui.component.text

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.byValue

fun digitsOnlyTransformation(maxLength: Int = Int.MAX_VALUE): InputTransformation =
    InputTransformation.byValue { _, proposed ->
        proposed.filter(Char::isDigit).take(maxLength)
    }

fun rejectOverLengthTransformation(maxLength: Int): InputTransformation =
    InputTransformation.byValue { current, proposed ->
        if (proposed.length <= maxLength) proposed else current
    }

fun truncateTransformation(maxLength: Int): InputTransformation =
    InputTransformation.byValue { _, proposed -> proposed.take(maxLength) }

val NoNewlineTransformation: InputTransformation =
    InputTransformation.byValue { _, proposed -> proposed.filterNot { it == '\n' || it == '\r' } }
