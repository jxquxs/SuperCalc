package com.supercalc.app.core.engine

import kotlin.math.pow

enum class FinanceCalcType(val titleEn: String, val titleEs: String) {
    COMPOUND("Compound Interest", "Interés compuesto"),
    SIMPLE("Simple Interest", "Interés simple"),
    LOAN("Loan / Mortgage", "Préstamo / Hipoteca"),
    INVESTMENT("Investment Growth", "Crecimiento inversión"),
    INFLATION("Inflation", "Inflación"),
    PERCENT("Percentage", "Porcentaje"),
    DISCOUNT("Discount", "Descuento"),
    TAX("Tax", "Impuesto"),
    MARGIN("Profit Margin", "Margen"),
    PROFIT_LOSS("Profit & Loss", "Ganancia y pérdida"),
    ROI("ROI", "Retorno (ROI)"),
    FX_PROFIT("Currency Profit", "Ganancia divisas"),
}

data class FinanceMetric(val label: String, val value: String, val highlight: Boolean = false)

object FinanceCalcEngine {
    fun compoundInterest(principal: Double, annualRatePct: Double, years: Double, compoundsPerYear: Int): List<FinanceMetric> {
        val r = annualRatePct / 100.0
        val n = compoundsPerYear.coerceAtLeast(1).toDouble()
        val amount = principal * (1.0 + r / n).pow(n * years)
        val interest = amount - principal
        return listOf(
            FinanceMetric("Final Amount", fmt(amount), true),
            FinanceMetric("Interest Earned", fmt(interest)),
            FinanceMetric("Principal", fmt(principal)),
            FinanceMetric("Effective APY", "${fmtPct(((1.0 + r / n).pow(n) - 1.0) * 100.0)}%"),
        )
    }

    fun simpleInterest(principal: Double, annualRatePct: Double, years: Double): List<FinanceMetric> {
        val interest = principal * (annualRatePct / 100.0) * years
        val total = principal + interest
        return listOf(
            FinanceMetric("Total Amount", fmt(total), true),
            FinanceMetric("Total Interest", fmt(interest)),
            FinanceMetric("Monthly Interest", fmt(if (years > 0) interest / (years * 12.0) else 0.0)),
        )
    }

    fun loanPayment(principal: Double, annualRatePct: Double, years: Double): List<FinanceMetric> {
        val n = (years * 12.0).coerceAtLeast(1.0)
        val r = (annualRatePct / 100.0) / 12.0
        val payment = if (r == 0.0) principal / n
        else principal * (r * (1.0 + r).pow(n)) / ((1.0 + r).pow(n) - 1.0)
        val totalPaid = payment * n
        val totalInterest = totalPaid - principal
        return listOf(
            FinanceMetric("Monthly Payment", fmt(payment), true),
            FinanceMetric("Total Paid", fmt(totalPaid)),
            FinanceMetric("Total Interest", fmt(totalInterest)),
            FinanceMetric("Payments", "${n.toInt()}"),
        )
    }

    fun investmentGrowth(initial: Double, monthlyContrib: Double, annualRatePct: Double, years: Double): List<FinanceMetric> {
        val r = (annualRatePct / 100.0) / 12.0
        val n = (years * 12.0).coerceAtLeast(1.0)
        val fvInitial = initial * (1.0 + r).pow(n)
        val fvContrib = if (r == 0.0) monthlyContrib * n else monthlyContrib * ((1.0 + r).pow(n) - 1.0) / r
        val total = fvInitial + fvContrib
        val contributed = initial + monthlyContrib * n
        return listOf(
            FinanceMetric("Projected Value", fmt(total), true),
            FinanceMetric("Total Contributed", fmt(contributed)),
            FinanceMetric("Compound Growth", fmt(total - contributed)),
        )
    }

    fun inflation(amount: Double, annualInflationPct: Double, years: Double): List<FinanceMetric> {
        val r = annualInflationPct / 100.0
        val futureEquivalent = amount * (1.0 + r).pow(years)
        val purchasingPower = amount / (1.0 + r).pow(years)
        return listOf(
            FinanceMetric("Equivalent Future Cost", fmt(futureEquivalent), true),
            FinanceMetric("Future Purchasing Power", fmt(purchasingPower)),
            FinanceMetric("Cumulative Inflation", "${fmtPct(((1.0 + r).pow(years) - 1.0) * 100.0)}%"),
        )
    }

    fun percentage(base: Double, pct: Double): List<FinanceMetric> {
        val part = base * pct / 100.0
        return listOf(
            FinanceMetric("${fmtPct(pct)}% of ${fmt(base)}", fmt(part), true),
            FinanceMetric("Increase (+${fmtPct(pct)}%)", fmt(base + part)),
            FinanceMetric("Decrease (−${fmtPct(pct)}%)", fmt(base - part)),
        )
    }

    fun discount(price: Double, discountPct: Double, taxPct: Double = 0.0): List<FinanceMetric> {
        val saved = price * discountPct / 100.0
        val sub = price - saved
        val tax = sub * taxPct / 100.0
        return listOf(
            FinanceMetric("Final Price", fmt(sub + tax), true),
            FinanceMetric("You Save", fmt(saved)),
            FinanceMetric("Tax Added", fmt(tax)),
        )
    }

    fun tax(subtotal: Double, taxRatePct: Double): List<FinanceMetric> {
        val taxAmt = subtotal * taxRatePct / 100.0
        return listOf(
            FinanceMetric("Total w/ Tax", fmt(subtotal + taxAmt), true),
            FinanceMetric("Tax Amount", fmt(taxAmt)),
            FinanceMetric("Pre-tax (if inclusive)", fmt(subtotal / (1.0 + taxRatePct / 100.0))),
        )
    }

    fun margin(cost: Double, sellPrice: Double): List<FinanceMetric> {
        val profit = sellPrice - cost
        val marginPct = if (sellPrice != 0.0) profit / sellPrice * 100.0 else 0.0
        val markupPct = if (cost != 0.0) profit / cost * 100.0 else 0.0
        return listOf(
            FinanceMetric("Gross Margin", "${fmtPct(marginPct)}%", true),
            FinanceMetric("Markup", "${fmtPct(markupPct)}%"),
            FinanceMetric("Profit", fmt(profit)),
        )
    }

    fun profitLoss(buyPrice: Double, sellPrice: Double, quantity: Double): List<FinanceMetric> {
        val cost = buyPrice * quantity
        val revenue = sellPrice * quantity
        val net = revenue - cost
        val pct = if (cost != 0.0) net / cost * 100.0 else 0.0
        return listOf(
            FinanceMetric("Net P&L", "${if (net >= 0) "+" else ""}${fmt(net)}", true),
            FinanceMetric("Return %", "${fmtPct(pct)}%"),
            FinanceMetric("Total Cost", fmt(cost)),
            FinanceMetric("Total Value", fmt(revenue)),
        )
    }

    fun roi(invested: Double, returned: Double, years: Double): List<FinanceMetric> {
        val net = returned - invested
        val roiPct = if (invested != 0.0) net / invested * 100.0 else 0.0
        val cagr = if (invested > 0 && returned > 0 && years > 0) ((returned / invested).pow(1.0 / years) - 1.0) * 100.0 else 0.0
        return listOf(
            FinanceMetric("ROI", "${fmtPct(roiPct)}%", true),
            FinanceMetric("Annualized CAGR", "${fmtPct(cagr)}%"),
            FinanceMetric("Net Profit", fmt(net)),
        )
    }

    fun fxProfit(amountBase: Double, entryRate: Double, exitRate: Double, feePct: Double): List<FinanceMetric> {
        val converted = amountBase * entryRate
        val backGross = if (exitRate != 0.0) converted / exitRate else 0.0
        val fees = amountBase * (feePct / 100.0)
        val net = backGross - amountBase - fees
        val pct = if (amountBase != 0.0) net / amountBase * 100.0 else 0.0
        return listOf(
            FinanceMetric("Net Profit / Loss", fmt(net), true),
            FinanceMetric("Net Return %", "${fmtPct(pct)}%"),
            FinanceMetric("Fees Estimated", fmt(fees)),
        )
    }

    private fun fmt(v: Double): String = if (!v.isFinite()) "—" else "%,.2f".format(java.util.Locale.US, v)
    private fun fmtPct(v: Double): String = if (!v.isFinite()) "—" else "%.2f".format(java.util.Locale.US, v)
}
