package com.hood.parentcontrol

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

// Material Design 3 — semantic roles, applied in code so light/dark both work.
// Screens use these roles only; no scattered raw colours in screen code.
data class Palette(
    val primary: Int, val onPrimary: Int, val primaryContainer: Int, val onPrimaryContainer: Int,
    val secondary: Int, val tertiary: Int,
    val error: Int, val errorContainer: Int, val onErrorContainer: Int,
    val surface: Int, val onSurface: Int, val surfaceVariant: Int, val onSurfaceVariant: Int,
    val surfaceContainer: Int, val surfaceContainerHigh: Int,
    val outline: Int, val outlineVariant: Int
)

fun paletteFor(dark: Boolean): Palette = if (dark) Palette(
    primary = 0xFFA8C7FA.toInt(), onPrimary = 0xFF003A6D.toInt(),
    primaryContainer = 0xFF00458F.toInt(), onPrimaryContainer = 0xFFD3E3FD.toInt(),
    secondary = 0xFFBDC7DC.toInt(), tertiary = 0xFF6DD58C.toInt(),
    error = 0xFFFFB4AB.toInt(), errorContainer = 0xFF93000A.toInt(), onErrorContainer = 0xFFFFDAD6.toInt(),
    surface = 0xFF131316.toInt(), onSurface = 0xFFE3E2E6.toInt(),
    surfaceVariant = 0xFF43474E.toInt(), onSurfaceVariant = 0xFFC3C6CF.toInt(),
    surfaceContainer = 0xFF1F1F23.toInt(), surfaceContainerHigh = 0xFF2A2A2F.toInt(),
    outline = 0xFF8E9199.toInt(), outlineVariant = 0xFF43474E.toInt()
) else Palette(
    primary = 0xFF0B57D0.toInt(), onPrimary = 0xFFFFFFFF.toInt(),
    primaryContainer = 0xFFD3E3FD.toInt(), onPrimaryContainer = 0xFF041E49.toInt(),
    secondary = 0xFF535F70.toInt(), tertiary = 0xFF146C2E.toInt(),
    error = 0xFFBA1A1A.toInt(), errorContainer = 0xFFFFDAD6.toInt(), onErrorContainer = 0xFF410002.toInt(),
    surface = 0xFFFEFBFF.toInt(), onSurface = 0xFF1A1C1E.toInt(),
    surfaceVariant = 0xFFE1E2EC.toInt(), onSurfaceVariant = 0xFF44474E.toInt(),
    surfaceContainer = 0xFFEFF1F6.toInt(), surfaceContainerHigh = 0xFFE9ECF1.toInt(),
    outline = 0xFF74777F.toInt(), outlineVariant = 0xFFC4C6D0.toInt()
)

class Ui(val ctx: Context) {
    val dark: Boolean =
        (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val p: Palette = paletteFor(dark)

    fun dp(n: Int): Int = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, n.toFloat(), ctx.resources.displayMetrics).toInt()
    fun sp(n: Int): Float = n.toFloat()

    private fun rounded(fill: Int, radiusDp: Int, stroke: Int = 0, strokeWidthDp: Int = 0): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = dp(radiusDp).toFloat()
        d.setColor(fill)
        if (strokeWidthDp > 0) d.setStroke(dp(strokeWidthDp), stroke)
        return d
    }

    fun column(padDp: Int = 16): LinearLayout {
        val l = LinearLayout(ctx)
        l.orientation = LinearLayout.VERTICAL
        l.layoutDirection = View.LAYOUT_DIRECTION_RTL
        l.setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp))
        l.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        return l
    }

    fun scroll(child: View): ScrollView {
        val s = ScrollView(ctx)
        s.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        s.addView(child)
        return s
    }

    fun card(): LinearLayout {
        val l = LinearLayout(ctx)
        l.orientation = LinearLayout.VERTICAL
        l.layoutDirection = View.LAYOUT_DIRECTION_RTL
        l.background = rounded(p.surfaceContainer, 16)
        l.setPadding(dp(16), dp(16), dp(16), dp(16))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(8)
        l.layoutParams = lp
        return l
    }

    fun title(text: String, sizeSp: Int = 22): TextView {
        val t = TextView(ctx)
        t.text = text
        t.textSize = sizeSp.toFloat()
        t.setTypeface(null, Typeface.BOLD)
        t.setTextColor(p.onSurface)
        t.layoutDirection = View.LAYOUT_DIRECTION_RTL
        return t
    }

    fun titleMed(text: String): TextView {
        val t = TextView(ctx)
        t.text = text
        t.textSize = 16f
        t.setTypeface(null, Typeface.BOLD)
        t.setTextColor(p.onSurface)
        return t
    }

    fun body(text: String, color: Int? = null): TextView {
        val t = TextView(ctx)
        t.text = text
        t.textSize = 14f
        t.setTextColor(color ?: p.onSurfaceVariant)
        return t
    }

    fun section(text: String): TextView {
        val t = titleMed(text)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(16); lp.bottomMargin = dp(8)
        t.layoutParams = lp
        return t
    }

    fun spacer(hDp: Int): View {
        val v = View(ctx)
        v.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(hDp))
        return v
    }

    fun divider(): View {
        val v = View(ctx)
        v.setBackgroundColor(p.outlineVariant)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
        lp.topMargin = dp(8); lp.bottomMargin = dp(8)
        v.layoutParams = lp
        return v
    }

    fun filledButton(text: String, onClick: () -> Unit): Button {
        val b = Button(ctx)
        b.text = text
        b.isAllCaps = false
        b.textSize = 15f
        b.setTextColor(p.onPrimary)
        b.background = rounded(p.primary, 24)
        b.minHeight = dp(48)
        b.setPadding(dp(16), dp(8), dp(16), dp(8))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(8)
        b.layoutParams = lp
        b.setOnClickListener { onClick() }
        return b
    }

    fun outlinedButton(text: String, onClick: () -> Unit): Button {
        val b = Button(ctx)
        b.text = text
        b.isAllCaps = false
        b.textSize = 15f
        b.setTextColor(p.primary)
        b.background = rounded(Color.TRANSPARENT, 24, p.outline, 1)
        b.minHeight = dp(48)
        b.setPadding(dp(16), dp(8), dp(16), dp(8))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(8)
        b.layoutParams = lp
        b.setOnClickListener { onClick() }
        return b
    }

    fun chip(text: String, selected: Boolean, onClick: () -> Unit): Button {
        val b = Button(ctx)
        b.text = text
        b.isAllCaps = false
        b.textSize = 13f
        if (selected) {
            b.setTextColor(p.onPrimaryContainer)
            b.background = rounded(p.primaryContainer, 12)
        } else {
            b.setTextColor(p.onSurfaceVariant)
            b.background = rounded(p.surfaceContainerHigh, 12)
        }
        b.minHeight = dp(36)
        b.setPadding(dp(12), dp(4), dp(12), dp(4))
        b.setOnClickListener { onClick() }
        return b
    }

    fun input(hint: String, numeric: Boolean = false): EditText {
        val e = EditText(ctx)
        e.hint = hint
        e.textSize = 15f
        e.setTextColor(p.onSurface)
        e.setHintTextColor(p.onSurfaceVariant)
        e.background = rounded(p.surface, 12, p.outline, 1)
        e.setPadding(dp(14), dp(12), dp(14), dp(12))
        e.layoutDirection = View.LAYOUT_DIRECTION_RTL
        if (numeric) e.inputType = InputType.TYPE_CLASS_NUMBER
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(8)
        e.layoutParams = lp
        return e
    }

    fun switchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit): LinearLayout {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL
        row.gravity = Gravity.CENTER_VERTICAL
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(8); lp.bottomMargin = dp(8)
        row.layoutParams = lp
        val texts = LinearLayout(ctx)
        texts.orientation = LinearLayout.VERTICAL
        texts.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        texts.addView(titleMed(title))
        texts.addView(body(subtitle))
        val sw = Switch(ctx)
        sw.isChecked = checked
        sw.thumbTintList = ColorStateList.valueOf(p.primary)
        sw.trackTintList = ColorStateList.valueOf(p.primaryContainer)
        sw.setOnCheckedChangeListener { _, v -> onChange(v) }
        row.addView(texts)
        row.addView(sw)
        return row
    }

    fun statusRow(label: String, value: String): LinearLayout {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(4); lp.bottomMargin = dp(4)
        row.layoutParams = lp
        val a = body(label)
        a.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        val b = body(value, p.onSurface)
        row.addView(a)
        row.addView(b)
        return row
    }
}
