package com.yenaly.han1meviewer.ui.component.text

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.byValue

/**
 * 状态式文本框的常用输入过滤。
 *
 * 旧的 `onValueChange` 里直接过滤/拒绝输入的写法，在 `rememberSyncedTextFieldState` 下
 * 可能因父级值未变化而不会回写输入框，所以过滤需要放进 [InputTransformation]。
 */

/** 只保留数字，并可限制最大位数（超出部分被截断）。 */
fun digitsOnlyTransformation(maxLength: Int = Int.MAX_VALUE): InputTransformation =
    InputTransformation.byValue { _, proposed ->
        proposed.filter(Char::isDigit).take(maxLength)
    }

/** 超过 [maxLength] 个字符时整体拒绝本次输入（保持当前内容），与旧的 `if (it.length <= n)` 行为一致。 */
fun rejectOverLengthTransformation(maxLength: Int): InputTransformation =
    InputTransformation.byValue { current, proposed ->
        if (proposed.length <= maxLength) proposed else current
    }

/** 超过 [maxLength] 个字符时截断。 */
fun truncateTransformation(maxLength: Int): InputTransformation =
    InputTransformation.byValue { _, proposed -> proposed.take(maxLength) }

/** 去掉换行符（单行语义的多行输入框）。 */
val NoNewlineTransformation: InputTransformation =
    InputTransformation.byValue { _, proposed -> proposed.filterNot { it == '\n' || it == '\r' } }
