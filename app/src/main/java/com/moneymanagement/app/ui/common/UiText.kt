package com.moneymanagement.app.ui.common

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/**
 * Locale-independent text descriptor so pure Kotlin domain/view-model logic
 * can emit resource-backed copy without holding a Context reference.
 */
sealed interface UiText {
    data class Plain(val value: String) : UiText

    class Res(
        @StringRes val resId: Int,
        vararg val args: Any,
    ) : UiText {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Res) return false
            return resId == other.resId && args.contentEquals(other.args)
        }

        override fun hashCode(): Int = 31 * resId + args.contentHashCode()
    }

    class Plural(
        @PluralsRes val resId: Int,
        val quantity: Int,
        vararg val args: Any,
    ) : UiText {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Plural) return false
            return resId == other.resId && quantity == other.quantity && args.contentEquals(other.args)
        }

        override fun hashCode(): Int {
            var result = resId
            result = 31 * result + quantity
            result = 31 * result + args.contentHashCode()
            return result
        }
    }

    data class Joined(
        val separator: String,
        val parts: List<UiText>,
    ) : UiText

    fun resolve(context: Context): String = when (this) {
        is Plain -> value
        is Res -> {
            if (args.isEmpty()) {
                context.getString(resId)
            } else {
                val resolvedArgs = Array(args.size) { index ->
                    val arg = args[index]
                    if (arg is UiText) arg.resolve(context) else arg
                }
                context.getString(resId, *resolvedArgs)
            }
        }
        is Plural -> {
            if (args.isEmpty()) {
                context.resources.getQuantityString(resId, quantity)
            } else {
                val resolvedArgs = Array(args.size) { index ->
                    val arg = args[index]
                    if (arg is UiText) arg.resolve(context) else arg
                }
                context.resources.getQuantityString(resId, quantity, *resolvedArgs)
            }
        }
        is Joined -> parts.joinToString(separator) { it.resolve(context) }
    }

    @Composable
    fun asString(): String {
        // Reading LocalConfiguration subscribes this composable to locale configuration changes.
        LocalConfiguration.current
        return resolve(LocalContext.current)
    }
}
