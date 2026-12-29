package com.supercalc.app.core.engine

import com.supercalc.app.core.model.SearchResultItem
import com.supercalc.app.core.model.ToolDestination
import com.supercalc.app.data.local.MarketCacheEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** "Valor de Bitcoin", "0.5 BTC", "ETH price": answered from fetched quotes only. */
object MarketSearch {
    private val assets = mapOf(
        "BTC" to "bitcoin|bitcon|bitcoim|btc", "ETH" to "ethereum|etherium|ether|eth", "SOL" to "solana|sol",
        "XAU" to "gold|oro|xau", "XAG" to "silver|plata|xag",
    )

    fun symbolFor(query: String): String? = assets.entries.firstOrNull { (_, names) ->
        Regex("(?i)(?<![a-z])(?:$names)(?![a-z(])").containsMatchIn(query)
    }?.key

    fun result(query: String, quotes: List<MarketCacheEntity>, isEs: Boolean): SearchResultItem? {
        val symbol = symbolFor(query) ?: return null
        val quote = quotes.firstOrNull { (it.category == "crypto" || it.category == "metal") && it.symbol == symbol } ?: return null
        val amount = Regex("""\d+(?:\.\d+)?""").find(query)?.value?.toDoubleOrNull() ?: 1.0
        val time = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(quote.fetchedAtEpochMs))
        val updated = if (isEs) "Actualizado" else "Updated"
        return SearchResultItem(
            id = "market_$symbol",
            title = "${if (amount == 1.0) "1" else amount.toString()} $symbol · %+.2f%% 24h".format(Locale.US, quote.change24hPct),
            subtitle = "${quote.source} · $updated $time",
            previewValue = "%,.2f USD".format(Locale.US, amount * quote.price),
            target = ToolDestination.FINANCE,
        )
    }
}
