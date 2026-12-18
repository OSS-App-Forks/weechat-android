package com.ubergeek42.WeechatAndroid.relay

import android.graphics.Color
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.test.core.app.ApplicationProvider
import com.ubergeek42.WeechatAndroid.service.P
import com.ubergeek42.WeechatAndroid.service.P.Alignment
import com.ubergeek42.WeechatAndroid.utils.applicationContext
import com.ubergeek42.WeechatAndroid.views.RoundedBackgroundColorSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config


@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class PrecomputedLineLayoutTest {
    private lateinit var paint: TextPaint

    @Before fun setUp() {
        applicationContext = ApplicationProvider.getApplicationContext()
        P.init(applicationContext)
        paint = TextPaint().apply { textSize = 16f }
    }

    private fun layout(
        timestamp: String? = "12:34:56",
        prefix: Spanned = SpannableString("alice"),
        message: Spanned = SpannableString("hello world"),
        enclosePrefix: Boolean = true,
        alignment: Alignment = Alignment.Timestamp,
    ) = PrecomputedLineLayout(
        timestamp = timestamp,
        prefix = prefix,
        message = message,
        enclosePrefix = enclosePrefix,
        maxPrefixWidthInChars = 10,
        alignment = alignment,
        textPaint = paint,
    )

    @Test fun `timestamp alignment places message on new line aligned to timestamp width`() {
        val message = SpannableString("hello world").apply {
            setSpan(ForegroundColorSpan(Color.RED), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(RoundedBackgroundColorSpan(Color.BLUE), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val result = layout(message = message, alignment = Alignment.Timestamp)

        assertEquals(0f, result.leadingMessageIndent, 0f)
        assertEquals(result.nickPrefixOffset, result.messageOffset, 0f)
        assertTrue(result.messageOffset > 0f)
        assertEquals("\nhello world", result.messagePrecomputedText.toString())
        assertEquals("hello world", message.toString())

        val fgSpans = result.messagePrecomputedText.getSpans(0, result.messagePrecomputedText.length, ForegroundColorSpan::class.java)
        assertEquals(1, fgSpans.size)
        assertEquals(1, result.messagePrecomputedText.getSpanStart(fgSpans[0]))
        assertEquals(6, result.messagePrecomputedText.getSpanEnd(fgSpans[0]))

        val bgSpans = result.messagePrecomputedText.getSpans(0, result.messagePrecomputedText.length, RoundedBackgroundColorSpan::class.java)
        assertEquals(1, bgSpans.size)
        assertEquals(1, result.messagePrecomputedText.getSpanStart(bgSpans[0]))
        assertEquals(6, result.messagePrecomputedText.getSpanEnd(bgSpans[0]))

        val staticLayout = result.obtainMessageLayout(viewWidth = 1000, lineHeight = 1f, textPaint = paint)
        assertEquals(2, staticLayout.lineCount)
        assertEquals(1, staticLayout.getLineStart(1))
    }

    @Test fun `timestamp alignment skips leading newline when header or message is empty`() {
        val noHeader = layout(timestamp = null, prefix = SpannableString(""), enclosePrefix = false)
        assertEquals("hello world", noHeader.messagePrecomputedText.toString())
        assertEquals(0f, noHeader.messageOffset, 0f)

        val emptyMessage = layout(message = SpannableString(""))
        assertEquals("", emptyMessage.messagePrecomputedText.toString())
    }

    @Test fun `other alignments keep message on same line as header`() {
        val left = layout(alignment = Alignment.Left)
        assertEquals("hello world", left.messagePrecomputedText.toString())
        assertEquals(0f, left.messageOffset, 0f)
        assertTrue(left.leadingMessageIndent > 0f)

        val prefixLeft = layout(alignment = Alignment.PrefixLeft)
        assertEquals("hello world", prefixLeft.messagePrecomputedText.toString())

        val prefixRight = layout(alignment = Alignment.PrefixRight)
        assertEquals("hello world", prefixRight.messagePrecomputedText.toString())
    }
}
