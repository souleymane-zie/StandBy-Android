package com.standby.ios

import com.standby.ios.data.stocks.YahooFinanceParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YahooFinanceParserTest {

    @Test
    fun parseChartJson_positiveMoveAndSparkline() {
        val json = """
            {
              "chart": {
                "result": [{
                  "meta": {
                    "symbol": "AAPL",
                    "shortName": "Apple Inc.",
                    "currency": "USD",
                    "regularMarketPrice": 337.33,
                    "chartPreviousClose": 330.00
                  },
                  "indicators": {
                    "quote": [{
                      "close": [330.0, 332.5, null, 335.0, 337.33]
                    }]
                  }
                }],
                "error": null
              }
            }
        """.trimIndent()

        val quote = YahooFinanceParser.parseChartJson("AAPL", json, nowMillis = 1234L)
        assertNotNull(quote)
        assertEquals("AAPL", quote!!.symbol)
        assertEquals("Apple Inc.", quote.name)
        assertEquals("337.33", quote.price)
        assertTrue(quote.isPositive)
        assertTrue(quote.changePercent.startsWith("+"))
        assertEquals(4, quote.sparkline.size)
        assertTrue(quote.sparkline.all { it in 0f..1f })
    }

    @Test
    fun parseChartJson_negativePercentFromMeta() {
        val json = """
            {
              "chart": {
                "result": [{
                  "meta": {
                    "symbol": "NVDA",
                    "regularMarketPrice": 140.5,
                    "chartPreviousClose": 142.0,
                    "regularMarketChangePercent": -1.056
                  },
                  "indicators": { "quote": [{ "close": [142.0, 141.0, 140.5] }] }
                }],
                "error": null
              }
            }
        """.trimIndent()

        val quote = YahooFinanceParser.parseChartJson("NVDA", json, nowMillis = 999L)
        assertNotNull(quote)
        assertFalse(quote!!.isPositive)
        assertEquals("-1.06%", quote.changePercent)
    }

    @Test
    fun parseChartJson_invalidOrErrorReturnsNull() {
        assertNull(YahooFinanceParser.parseChartJson("BAD", """{"chart":{"result":null,"error":{"code":"Not Found"}}}""", 0L))
        assertNull(YahooFinanceParser.parseChartJson("BAD", "{invalid", 0L))
    }
}
