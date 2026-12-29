package com.supercalc.app.core.engine

import com.supercalc.app.core.localization.AppStrings
import com.supercalc.app.core.model.AngleMode
import com.supercalc.app.core.model.AppLanguage
import com.supercalc.app.core.model.SearchCommand
import com.supercalc.app.core.model.SearchResultItem
import com.supercalc.app.core.model.ToolDestination
import java.math.BigDecimal

object NaturalLanguageSearch {

    private val unitAliases: Map<String, Pair<String, String>> = mapOf(
        // Length
        "m" to ("length" to "m"), "meter" to ("length" to "m"), "meters" to ("length" to "m"),
        "metre" to ("length" to "m"), "metres" to ("length" to "m"),
        "metro" to ("length" to "m"), "metros" to ("length" to "m"),
        "km" to ("length" to "km"), "kilometer" to ("length" to "km"), "kilometers" to ("length" to "km"),
        "kilometre" to ("length" to "km"), "kilometres" to ("length" to "km"),
        "kilometro" to ("length" to "km"), "kilómetros" to ("length" to "km"), "kilometros" to ("length" to "km"),
        "cm" to ("length" to "cm"), "centimeter" to ("length" to "cm"), "centimeters" to ("length" to "cm"),
        "centimetre" to ("length" to "cm"), "centimetres" to ("length" to "cm"),
        "centimetro" to ("length" to "cm"), "centímetros" to ("length" to "cm"), "centimetros" to ("length" to "cm"),
        "mm" to ("length" to "mm"), "millimeter" to ("length" to "mm"), "millimeters" to ("length" to "mm"),
        "millimetre" to ("length" to "mm"), "milimetro" to ("length" to "mm"), "milímetros" to ("length" to "mm"), "milimetros" to ("length" to "mm"),
        "um" to ("length" to "um"), "µm" to ("length" to "um"), "micrometer" to ("length" to "um"), "micrometers" to ("length" to "um"),
        "nm" to ("length" to "nm"), "nanometer" to ("length" to "nm"), "nanometers" to ("length" to "nm"),
        "mi" to ("length" to "mi"), "mile" to ("length" to "mi"), "miles" to ("length" to "mi"),
        "milla" to ("length" to "mi"), "millas" to ("length" to "mi"),
        "yd" to ("length" to "yd"), "yds" to ("length" to "yd"), "yard" to ("length" to "yd"), "yards" to ("length" to "yd"),
        "yarda" to ("length" to "yd"), "yardas" to ("length" to "yd"),
        "ft" to ("length" to "ft"), "foot" to ("length" to "ft"), "feet" to ("length" to "ft"),
        "pie" to ("length" to "ft"), "pies" to ("length" to "ft"),
        "in" to ("length" to "in"), "inch" to ("length" to "in"), "inches" to ("length" to "in"),
        "pulgada" to ("length" to "in"), "pulgadas" to ("length" to "in"),
        "nmi" to ("length" to "nmi"),
        // Area
        "m2" to ("area" to "m2"), "sqm" to ("area" to "m2"), "m²" to ("area" to "m2"),
        "km2" to ("area" to "km2"), "km²" to ("area" to "km2"),
        "cm2" to ("area" to "cm2"), "cm²" to ("area" to "cm2"),
        "ft2" to ("area" to "ft2"), "sqft" to ("area" to "ft2"), "ft²" to ("area" to "ft2"),
        "in2" to ("area" to "in2"), "sqin" to ("area" to "in2"), "in²" to ("area" to "in2"),
        "ha" to ("area" to "ha"), "hectare" to ("area" to "ha"), "hectares" to ("area" to "ha"), "hectarea" to ("area" to "ha"),
        "acre" to ("area" to "acre"), "acres" to ("area" to "acre"), "ac" to ("area" to "acre"),
        // Temperature
        "c" to ("temperature" to "c"), "°c" to ("temperature" to "c"), "celsius" to ("temperature" to "c"), "centigrade" to ("temperature" to "c"),
        "f" to ("temperature" to "f"), "°f" to ("temperature" to "f"), "fahrenheit" to ("temperature" to "f"),
        "k" to ("temperature" to "k"), "kelvin" to ("temperature" to "k"),
        "r" to ("temperature" to "r"), "°r" to ("temperature" to "r"), "rankine" to ("temperature" to "r"),
        // Mass / Engineering
        "kg" to ("engineering" to "kg"), "kilogram" to ("engineering" to "kg"), "kilograms" to ("engineering" to "kg"),
        "kilo" to ("engineering" to "kg"), "kilos" to ("engineering" to "kg"),
        "kilogramo" to ("engineering" to "kg"), "kilogramos" to ("engineering" to "kg"),
        "lb" to ("engineering" to "lb"), "lbs" to ("engineering" to "lb"), "pound" to ("engineering" to "lb"), "pounds" to ("engineering" to "lb"),
        "libra" to ("engineering" to "lb"), "libras" to ("engineering" to "lb"),
        "g" to ("engineering" to "g"), "gram" to ("engineering" to "g"), "grams" to ("engineering" to "g"),
        "gramo" to ("engineering" to "g"), "gramos" to ("engineering" to "g"),
        "oz" to ("engineering" to "oz"), "ounce" to ("engineering" to "oz"), "ounces" to ("engineering" to "oz"),
        "onza" to ("engineering" to "oz"), "onzas" to ("engineering" to "oz"),
        "st" to ("engineering" to "st"), "stone" to ("engineering" to "st"), "stones" to ("engineering" to "st"),
        "ton" to ("engineering" to "t"), "tons" to ("engineering" to "t"), "tonelada" to ("engineering" to "t"),
        // Volume
        "l" to ("volume" to "l"), "liter" to ("volume" to "l"), "liters" to ("volume" to "l"),
        "litre" to ("volume" to "l"), "litres" to ("volume" to "l"),
        "litro" to ("volume" to "l"), "litros" to ("volume" to "l"),
        "ml" to ("volume" to "ml"), "milliliter" to ("volume" to "ml"), "milliliters" to ("volume" to "ml"),
        "mililitro" to ("volume" to "ml"), "mililitros" to ("volume" to "ml"),
        "gal" to ("volume" to "gal"), "gallon" to ("volume" to "gal"), "gallons" to ("volume" to "gal"),
        "galon" to ("volume" to "gal"), "galón" to ("volume" to "gal"), "galones" to ("volume" to "gal"),
        "qt" to ("volume" to "qt"), "quart" to ("volume" to "qt"), "quarts" to ("volume" to "qt"),
        "pt" to ("volume" to "pt"), "pint" to ("volume" to "pt"), "pints" to ("volume" to "pt"),
        "cup" to ("volume" to "cup"), "cups" to ("volume" to "cup"), "taza" to ("volume" to "cup"), "tazas" to ("volume" to "cup"),
        "tbsp" to ("volume" to "tbsp"), "tsp" to ("volume" to "tsp"),
        // Speed
        "mph" to ("speed" to "mph"),
        "kmh" to ("speed" to "kmh"), "km/h" to ("speed" to "kmh"), "kph" to ("speed" to "kmh"),
        "m/s" to ("speed" to "ms"), "ms" to ("speed" to "ms"),
        "kn" to ("speed" to "kn"), "knot" to ("speed" to "kn"), "knots" to ("speed" to "kn"),
        "mach" to ("speed" to "mach"),
        // Time
        "s" to ("time" to "s"), "sec" to ("time" to "s"), "second" to ("time" to "s"), "seconds" to ("time" to "s"),
        "min" to ("time" to "min"), "minute" to ("time" to "min"), "minutes" to ("time" to "min"),
        "minuto" to ("time" to "min"), "minutos" to ("time" to "min"),
        "h" to ("time" to "h"), "hr" to ("time" to "h"), "hrs" to ("time" to "h"), "hour" to ("time" to "h"), "hours" to ("time" to "h"),
        "hora" to ("time" to "h"), "horas" to ("time" to "h"),
        "d" to ("time" to "d"), "day" to ("time" to "d"), "days" to ("time" to "d"), "dia" to ("time" to "d"), "dias" to ("time" to "d"),
        "wk" to ("time" to "wk"), "week" to ("time" to "wk"), "weeks" to ("time" to "wk"),
        "yr" to ("time" to "yr"), "year" to ("time" to "yr"), "years" to ("time" to "yr"),
        // Pressure
        "pa" to ("pressure" to "pa"), "kpa" to ("pressure" to "kpa"), "bar" to ("pressure" to "bar"),
        "atm" to ("pressure" to "atm"), "psi" to ("pressure" to "psi"), "mmhg" to ("pressure" to "mmhg"), "torr" to ("pressure" to "mmhg"),
        // Energy & Power
        "j" to ("energy" to "j"), "joule" to ("energy" to "j"), "joules" to ("energy" to "j"),
        "kj" to ("energy" to "kj"), "cal" to ("energy" to "cal"), "calorie" to ("energy" to "cal"), "calories" to ("energy" to "cal"),
        "kcal" to ("energy" to "kcal"), "wh" to ("energy" to "wh"), "kwh" to ("energy" to "kwh"), "btu" to ("energy" to "btu"),
        "w" to ("power" to "w"), "watt" to ("power" to "w"), "watts" to ("power" to "w"),
        "kw" to ("power" to "kw"), "mw" to ("power" to "mw"), "hp" to ("power" to "hp"),
        // Data
        "b" to ("data" to "b"), "byte" to ("data" to "b"), "bytes" to ("data" to "b"),
        "kb" to ("data" to "kb"), "mb" to ("data" to "mb"), "gb" to ("data" to "gb"), "tb" to ("data" to "tb"),
        "kib" to ("data" to "kib"), "mib" to ("data" to "mib"), "gib" to ("data" to "gib"), "tib" to ("data" to "tib"),
        // Frequency & Angle
        "hz" to ("frequency" to "hz"), "khz" to ("frequency" to "khz"), "mhz" to ("frequency" to "mhz"), "ghz" to ("frequency" to "ghz"), "rpm" to ("frequency" to "rpm"),
        "deg" to ("angle" to "deg"), "degree" to ("angle" to "deg"), "degrees" to ("angle" to "deg"), "grados" to ("angle" to "deg"),
        "rad" to ("angle" to "rad"), "radian" to ("angle" to "rad"), "radians" to ("angle" to "rad"), "radianes" to ("angle" to "rad"),
        "grad" to ("angle" to "grad"),
    )

    private val currencyAliases: Map<String, String> = mapOf(
        "usd" to "USD", "dollar" to "USD", "dollars" to "USD", "dolar" to "USD", "dolares" to "USD", "dólares" to "USD",
        "eur" to "EUR", "euro" to "EUR", "euros" to "EUR",
        "gbp" to "GBP", "sterling" to "GBP",
        "jpy" to "JPY", "yen" to "JPY",
        "chf" to "CHF", "cad" to "CAD", "aud" to "AUD", "cny" to "CNY",
        "mxn" to "MXN", "pab" to "PAB", "brl" to "BRL", "cop" to "COP", "ars" to "ARS",
    )

    private val nameToFormula = mapOf(
        "water" to "H2O", "agua" to "H2O",
        "salt" to "NaCl", "table salt" to "NaCl", "sal" to "NaCl",
        "glucose" to "C6H12O6", "glucosa" to "C6H12O6",
        "sugar" to "C12H22O11", "sucrose" to "C12H22O11", "azucar" to "C12H22O11",
        "carbon dioxide" to "CO2", "dioxido de carbono" to "CO2", "dióxido de carbono" to "CO2",
        "ammonia" to "NH3", "amoniaco" to "NH3", "amoníaco" to "NH3",
        "sulfuric acid" to "H2SO4", "acido sulfurico" to "H2SO4", "ácido sulfúrico" to "H2SO4",
        "ethanol" to "C2H5OH", "alcohol" to "C2H5OH", "etanol" to "C2H5OH",
        "oxygen" to "O2", "oxigeno" to "O2", "oxígeno" to "O2",
        "hydrogen" to "H2", "hidrogeno" to "H2",
        "methane" to "CH4", "metano" to "CH4",
        "baking soda" to "NaHCO3", "bicarbonato" to "NaHCO3",
    )

    private fun cleanInputNumber(raw: String): String {
        val cleaned = raw.replace(",", "").trim()
        val bd = cleaned.toBigDecimalOrNull() ?: return cleaned
        val stripped = bd.stripTrailingZeros()
        return if (stripped.compareTo(BigDecimal.ZERO) == 0) "0" else stripped.toPlainString()
    }

    private fun resolveCurrency(token: String): String? {
        val low = token.lowercase().trim()
        return currencyAliases[low]
    }

    fun search(query: String, strings: AppStrings, angleMode: AngleMode): List<SearchResultItem> {
        val q = SearchNormalizer.normalize(query)
        if (q.isEmpty()) return emptyList()
        val ql = q.lowercase()
        val results = mutableListOf<SearchResultItem>()
        val isEs = strings.language == AppLanguage.ES

        // 1. Unit or Currency conversion pattern:
        //    e.g. "150 cm to feet", "convert 50 miles to kilometers", "25 USD to EUR", "100 °C in F"
        val convRegex = Regex(
            """(?:convert|convierte|convertir|what\s+is|cuanto\s+es|cuánto\s+es)?\s*(-?\d+(?:,\d{3})*(?:\.\d+)?)\s*([a-zA-Z°µ/²³]+)\s+(?:to|a|in|en|into|->|→)\s+([a-zA-Z°µ/²³]+)""",
            RegexOption.IGNORE_CASE,
        )
        convRegex.find(q)?.let { m ->
            val rawNum = cleanInputNumber(m.groupValues[1])
            val value = rawNum.toDoubleOrNull()
            val fromRaw = m.groupValues[2].trim()
            val toRaw = m.groupValues[3].trim().trimEnd('.', '?')

            val fromFx = resolveCurrency(fromRaw)
            val toFx = resolveCurrency(toRaw)
            if (value != null && fromFx != null && toFx != null) {
                results.add(
                    SearchResultItem(
                        id = "fx_${fromFx}_$toFx",
                        title = "$rawNum $fromFx → $toFx",
                        subtitle = "${strings.toolName(ToolDestination.FINANCE)} · ${strings.currencyTab}",
                        previewValue = strings.currencyTab,
                        target = ToolDestination.FINANCE,
                        payload = "fx:$rawNum:$fromFx:$toFx",
                        command = SearchCommand.CurrencyConversion(
                            fromCurrency = fromFx,
                            toCurrency = toFx,
                            rawValue = rawNum,
                            numericValue = value,
                        ),
                    )
                )
            } else if (value != null) {
                val f = unitAliases[fromRaw.lowercase()]
                val t = unitAliases[toRaw.lowercase()]
                if (f != null && t != null && f.first == t.first) {
                    val cat = UnitConverterEngine.categories.first { it.id == f.first }
                    val fromDef = cat.units.first { it.id == f.second }
                    val toDef = cat.units.first { it.id == t.second }
                    val (out, _) = UnitConverterEngine.convert(value, fromDef, toDef, cat.id)
                    val catLabel = if (isEs) cat.nameEs else cat.nameEn
                    results.add(
                        SearchResultItem(
                            id = "unit_${cat.id}_${fromDef.id}_${toDef.id}",
                            title = "$rawNum ${fromDef.symbol} → ${toDef.symbol}",
                            subtitle = "${strings.unitConverter} · $catLabel",
                            previewValue = "${strings.formatNumber(out, 6)} ${toDef.symbol}",
                            target = ToolDestination.CONVERTERS,
                            payload = "unit:${cat.id}:${fromDef.id}:${toDef.id}:$rawNum",
                            command = SearchCommand.UnitConversion(
                                categoryId = cat.id,
                                fromUnitId = fromDef.id,
                                toUnitId = toDef.id,
                                rawValue = rawNum,
                                numericValue = value,
                                previewResult = out,
                            ),
                        )
                    )
                }
            }
        }

        // 2. Graph request: "graph x²", "graph x squared", "plot sin(x)", "grafica cos x"
        val graphRegex = Regex("""^(?:graph|plot|grafica|graficar|dibujar|draw)\s+(.+)$""", RegexOption.IGNORE_CASE)
        graphRegex.find(q)?.let { m ->
            val rawExpr = m.groupValues[1]
                .replace("y =", "", true)
                .replace("y=", "", true)
                .replace("f(x) =", "", true)
                .replace("f(x)=", "", true)
                .replace("x squared", "x^2", true)
                .replace("x al cuadrado", "x^2", true)
                .replace("x cubed", "x^3", true)
                .replace("x al cubo", "x^3", true)
                .replace("squared", "^2", true)
                .replace("cubed", "^3", true)
                .replace("²", "^2")
                .replace("³", "^3")
                .replace("sine", "sin", true)
                .replace("cosine", "cos", true)
                .replace("tangent", "tan", true)
                .replace("seno", "sin", true)
                .replace("coseno", "cos", true)
                .replace("tangente", "tan", true)
                .replace("√", "sqrt")
                .trim()
                .trimEnd('.', '?')
            if (rawExpr.isNotEmpty()) {
                val displayExpr = rawExpr.replace("^2", "²").replace("^3", "³")
                results.add(
                    SearchResultItem(
                        id = "graph_$rawExpr",
                        title = "y = $displayExpr",
                        subtitle = "${strings.toolName(ToolDestination.GRAPHING)} · ${strings.cartesian}",
                        previewValue = strings.cartesian,
                        target = ToolDestination.GRAPHING,
                        payload = "graph:$rawExpr",
                        command = SearchCommand.GraphExpression(rawExpr),
                    )
                )
            }
        }

        // 3. Chemistry molar mass: "find the molar mass of water", "molar mass H2O", "masa molar de agua"
        val molarRegex = Regex(
            """(?:find\s+(?:the\s+)?|calculate\s+(?:the\s+)?|busca(?:r)?\s+(?:la\s+)?)?(?:molar\s+mass|molecular\s+mass|molecular\s+weight|masa\s+molar|peso\s+molecular)(?:\s+of|\s+for|\s+de)?\s+(.+)""",
            RegexOption.IGNORE_CASE,
        )
        molarRegex.find(q)?.let { m ->
            val rawSub = m.groupValues[1].trim().trimEnd('.', '?')
            val mapped = nameToFormula[rawSub.lowercase()] ?: rawSub
            val res = ChemistryEngine.molarMass(mapped)
            if (res != null) {
                results.add(
                    SearchResultItem(
                        id = "chem_$mapped",
                        title = "${strings.molarMass}: ${res.formula}",
                        subtitle = res.breakdown.joinToString(" · ") { "${it.symbol}×${it.count}" },
                        previewValue = "${strings.formatNumber(res.totalMass, 4)} g/mol",
                        target = ToolDestination.CHEMISTRY,
                        payload = "chem:$mapped",
                        command = SearchCommand.ChemistryMolarMass(mapped),
                    )
                )
            } else {
                results.add(
                    SearchResultItem(
                        id = "chem_amb",
                        title = strings.molarMass,
                        subtitle = strings.searchAmbiguous,
                        target = ToolDestination.CHEMISTRY,
                        command = SearchCommand.ChemistryMolarMass(mapped),
                        isAmbiguous = true,
                    )
                )
            }
        }

        // 4. Financial calculator keyword routing
        val financeMatches = listOf(
            listOf("compound interest", "interés compuesto", "interes compuesto", "compound") to FinanceCalcType.COMPOUND,
            listOf("simple interest", "interés simple", "interes simple") to FinanceCalcType.SIMPLE,
            listOf("mortgage", "hipoteca", "loan", "préstamo", "prestamo", "amortization") to FinanceCalcType.LOAN,
            listOf("investment", "inversión", "inversion", "savings growth") to FinanceCalcType.INVESTMENT,
            listOf("roi", "return on investment") to FinanceCalcType.ROI,
            listOf("profit margin", "margin", "margen") to FinanceCalcType.MARGIN,
            listOf("profit and loss", "profit & loss", "ganancia y pérdida", "ganancia y perdida") to FinanceCalcType.PROFIT_LOSS,
            listOf("currency profit", "fx profit", "ganancia divisas") to FinanceCalcType.FX_PROFIT,
            listOf("tax", "impuesto", "iva", "sales tax") to FinanceCalcType.TAX,
            listOf("discount", "descuento", "sale price") to FinanceCalcType.DISCOUNT,
            listOf("inflation", "inflación", "inflacion") to FinanceCalcType.INFLATION,
            listOf("percentage", "porcentaje", "percent change") to FinanceCalcType.PERCENT,
        )
        financeMatches.forEach { (keys, type) ->
            if (keys.any { ql.contains(it) }) {
                val title = if (isEs) type.titleEs else type.titleEn
                results.add(
                    SearchResultItem(
                        id = "fin_${type.name}",
                        title = title,
                        subtitle = "${strings.toolName(ToolDestination.FINANCE)} · ${strings.calculatorsTab}",
                        previewValue = strings.openTool,
                        target = ToolDestination.FINANCE,
                        payload = "fin:${type.name}",
                        command = SearchCommand.FinanceCalculator(type.name),
                    )
                )
            }
        }

        // 5. Direct math expression evaluation (avoid firing on pure conversion queries)
        val looksLikeConversion = convRegex.containsMatchIn(q)
        if (!looksLikeConversion && (q == "π" || q.any { it.isDigit() }) &&
            (q == "π" || q.any { it in "+-*/^()×÷−√²³!" } || ql.contains("sin") || ql.contains("cos") || ql.contains("tan") || ql.contains("sqrt") || ql.contains("log") || ql.contains("ln"))
        ) {
            val cleanedExpr = q
                .replace(Regex("""^(?:calculate|calc|eval|evaluate|compute|what\s+is|calcula(?:r)?|cuanto\s+es|cuánto\s+es)\s+""", RegexOption.IGNORE_CASE), "")
                .trimEnd('?', '.')
                .trim()
            when (val ev = ExpressionEngine.evaluate(cleanedExpr, angleMode)) {
                is EvalResult.ExactDecimal -> results.add(
                    SearchResultItem(
                        id = "expr_exact",
                        title = cleanedExpr,
                        subtitle = strings.toolName(ToolDestination.CALCULATOR),
                        previewValue = strings.formatBigDecimal(ev.value, 8),
                        target = ToolDestination.CALCULATOR,
                        payload = "calc:$cleanedExpr",
                        command = SearchCommand.CalcExpression(cleanedExpr, ToolDestination.CALCULATOR),
                    )
                )
                is EvalResult.NumberValue -> {
                    val isSci = cleanedExpr.any { it.isLetter() || it in "√^!" }
                    val target = if (isSci) ToolDestination.SCIENTIFIC else ToolDestination.CALCULATOR
                    results.add(
                        SearchResultItem(
                            id = "expr_num",
                            title = cleanedExpr,
                            subtitle = strings.toolName(target),
                            previewValue = strings.formatNumber(ev.value, 8),
                            target = target,
                            payload = "calc:$cleanedExpr",
                            command = SearchCommand.CalcExpression(cleanedExpr, target),
                        )
                    )
                }
                else -> {}
            }
        }

        // 6. Periodic table element quick hit
        PeriodicTableData.all.firstOrNull {
            it.symbol.equals(q, true) || it.nameEn.equals(q, true) || it.nameEs.equals(q, true)
        }?.let { el ->
            results.add(
                SearchResultItem(
                    id = "el_${el.number}",
                    title = "${el.symbol} · ${if (isEs) el.nameEs else el.nameEn}",
                    subtitle = "${strings.atomicNumber} ${el.number} · ${el.electronConfig}",
                    previewValue = "${el.mass} u",
                    target = ToolDestination.CHEMISTRY,
                    payload = "el:${el.symbol}",
                    command = SearchCommand.PeriodicElement(el.symbol),
                )
            )
        }

        // 7. Quick category jump for "currency", "converter", "periodic table", etc.
        if (ql.contains("currency") || ql.contains("divisa") || ql.contains("exchange rate") || ql.contains("fx")) {
            results.add(
                SearchResultItem(
                    id = "jump_fx",
                    title = strings.currencyTab,
                    subtitle = strings.toolName(ToolDestination.FINANCE),
                    target = ToolDestination.FINANCE,
                    command = SearchCommand.CurrencyConversion("USD", "EUR", "100", 100.0),
                )
            )
        }

        // 8. Tool name / subtitle match across all sections (Safe Space excluded for privacy)
        ToolDestination.entries.forEach { dest ->
            if (dest == ToolDestination.SAFE_SPACE) return@forEach
            val n = strings.toolName(dest).lowercase()
            val s = strings.toolSubtitle(dest).lowercase()
            if (n.contains(ql) || s.contains(ql)) {
                results.add(
                    SearchResultItem(
                        id = "tool_${dest.route}",
                        title = strings.toolName(dest),
                        subtitle = strings.toolSubtitle(dest),
                        target = dest,
                        command = SearchCommand.OpenTool(dest),
                    )
                )
            }
        }

        return results.distinctBy { it.id }.take(8)
    }
}
