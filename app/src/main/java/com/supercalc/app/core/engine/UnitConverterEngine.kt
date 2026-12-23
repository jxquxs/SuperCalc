package com.supercalc.app.core.engine

import kotlin.math.abs

data class UnitDef(
    val id: String,
    val nameEn: String,
    val nameEs: String,
    val symbol: String,
    val factorToBase: Double,
    val isTemperature: Boolean = false,
)

data class UnitCategory(
    val id: String,
    val nameEn: String,
    val nameEs: String,
    val baseUnit: String,
    val units: List<UnitDef>,
)

object UnitConverterEngine {

    val categories: List<UnitCategory> = listOf(
        UnitCategory("length", "Length", "Longitud", "m", listOf(
            UnitDef("m", "Meter", "Metro", "m", 1.0),
            UnitDef("km", "Kilometer", "Kilómetro", "km", 1000.0),
            UnitDef("cm", "Centimeter", "Centímetro", "cm", 0.01),
            UnitDef("mm", "Millimeter", "Milímetro", "mm", 0.001),
            UnitDef("um", "Micrometer", "Micrómetro", "µm", 1e-6),
            UnitDef("nm", "Nanometer", "Nanómetro", "nm", 1e-9),
            UnitDef("mi", "Mile", "Milla", "mi", 1609.344),
            UnitDef("yd", "Yard", "Yarda", "yd", 0.9144),
            UnitDef("ft", "Foot", "Pie", "ft", 0.3048),
            UnitDef("in", "Inch", "Pulgada", "in", 0.0254),
            UnitDef("nmi", "Nautical Mile", "Milla náutica", "nmi", 1852.0),
        )),
        UnitCategory("area", "Area", "Área", "m²", listOf(
            UnitDef("m2", "Square Meter", "Metro cuadrado", "m²", 1.0),
            UnitDef("km2", "Square Kilometer", "Kilómetro cuadrado", "km²", 1e6),
            UnitDef("cm2", "Square Centimeter", "Centímetro cuadrado", "cm²", 1e-4),
            UnitDef("ha", "Hectare", "Hectárea", "ha", 10000.0),
            UnitDef("acre", "Acre", "Acre", "ac", 4046.8564224),
            UnitDef("ft2", "Square Foot", "Pie cuadrado", "ft²", 0.09290304),
            UnitDef("in2", "Square Inch", "Pulgada cuadrada", "in²", 0.00064516),
            UnitDef("mi2", "Square Mile", "Milla cuadrada", "mi²", 2.589988110336e6),
        )),
        UnitCategory("volume", "Volume", "Volumen", "L", listOf(
            UnitDef("l", "Liter", "Litro", "L", 1.0),
            UnitDef("ml", "Milliliter", "Mililitro", "mL", 0.001),
            UnitDef("m3", "Cubic Meter", "Metro cúbico", "m³", 1000.0),
            UnitDef("gal", "US Gallon", "Galón (EE.UU.)", "gal", 3.785411784),
            UnitDef("qt", "US Quart", "Cuarto (EE.UU.)", "qt", 0.946352946),
            UnitDef("pt", "US Pint", "Pinta (EE.UU.)", "pt", 0.473176473),
            UnitDef("cup", "US Cup", "Taza (EE.UU.)", "cup", 0.2365882365),
            UnitDef("floz", "US Fluid Oz", "Onza líquida", "fl oz", 0.02957352956),
            UnitDef("tbsp", "Tablespoon", "Cucharada", "tbsp", 0.01478676478),
            UnitDef("tsp", "Teaspoon", "Cucharadita", "tsp", 0.00492892159),
            UnitDef("ig", "Imperial Gallon", "Galón imperial", "imp gal", 4.54609),
        )),
        UnitCategory("temperature", "Temperature", "Temperatura", "K", listOf(
            UnitDef("c", "Celsius", "Celsius", "°C", 1.0, true),
            UnitDef("f", "Fahrenheit", "Fahrenheit", "°F", 1.0, true),
            UnitDef("k", "Kelvin", "Kelvin", "K", 1.0, true),
            UnitDef("r", "Rankine", "Rankine", "°R", 1.0, true),
        )),
        UnitCategory("speed", "Speed", "Velocidad", "m/s", listOf(
            UnitDef("ms", "Meter/second", "Metro/segundo", "m/s", 1.0),
            UnitDef("kmh", "Kilometer/hour", "Kilómetro/hora", "km/h", 1.0 / 3.6),
            UnitDef("mph", "Mile/hour", "Milla/hora", "mph", 0.44704),
            UnitDef("kn", "Knot", "Nudo", "kn", 0.514444444),
            UnitDef("fts", "Foot/second", "Pie/segundo", "ft/s", 0.3048),
            UnitDef("mach", "Mach (sea level)", "Mach", "Mach", 340.29),
        )),
        UnitCategory("time", "Time", "Tiempo", "s", listOf(
            UnitDef("s", "Second", "Segundo", "s", 1.0),
            UnitDef("ms", "Millisecond", "Milisegundo", "ms", 0.001),
            UnitDef("min", "Minute", "Minuto", "min", 60.0),
            UnitDef("h", "Hour", "Hora", "h", 3600.0),
            UnitDef("d", "Day", "Día", "d", 86400.0),
            UnitDef("wk", "Week", "Semana", "wk", 604800.0),
            UnitDef("yr", "Year (365.25d)", "Año (365.25d)", "yr", 31557600.0),
        )),
        UnitCategory("pressure", "Pressure", "Presión", "Pa", listOf(
            UnitDef("pa", "Pascal", "Pascal", "Pa", 1.0),
            UnitDef("kpa", "Kilopascal", "Kilopascal", "kPa", 1000.0),
            UnitDef("bar", "Bar", "Bar", "bar", 100000.0),
            UnitDef("atm", "Atmosphere", "Atmósfera", "atm", 101325.0),
            UnitDef("psi", "PSI", "PSI", "psi", 6894.757293),
            UnitDef("mmhg", "mmHg / Torr", "mmHg / Torr", "mmHg", 133.322368),
        )),
        UnitCategory("energy", "Energy", "Energía", "J", listOf(
            UnitDef("j", "Joule", "Julio", "J", 1.0),
            UnitDef("kj", "Kilojoule", "Kilojulio", "kJ", 1000.0),
            UnitDef("cal", "Calorie", "Caloría", "cal", 4.184),
            UnitDef("kcal", "Kilocalorie", "Kilocaloría", "kcal", 4184.0),
            UnitDef("wh", "Watt-hour", "Vatio-hora", "Wh", 3600.0),
            UnitDef("kwh", "Kilowatt-hour", "Kilovatio-hora", "kWh", 3.6e6),
            UnitDef("btu", "BTU", "BTU", "BTU", 1055.05585),
            UnitDef("ev", "Electron-volt", "Electronvoltio", "eV", 1.602176634e-19),
        )),
        UnitCategory("power", "Power", "Potencia", "W", listOf(
            UnitDef("w", "Watt", "Vatio", "W", 1.0),
            UnitDef("kw", "Kilowatt", "Kilovatio", "kW", 1000.0),
            UnitDef("mw", "Megawatt", "Megavatio", "MW", 1e6),
            UnitDef("hp", "Horsepower (mech)", "Caballo de fuerza", "hp", 745.699872),
            UnitDef("btuh", "BTU/hour", "BTU/hora", "BTU/h", 0.29307107),
        )),
        UnitCategory("force", "Force", "Fuerza", "N", listOf(
            UnitDef("n", "Newton", "Newton", "N", 1.0),
            UnitDef("kn", "Kilonewton", "Kilonewton", "kN", 1000.0),
            UnitDef("lbf", "Pound-force", "Libra-fuerza", "lbf", 4.448221615),
            UnitDef("kgf", "Kilogram-force", "Kilogramo-fuerza", "kgf", 9.80665),
            UnitDef("dyn", "Dyne", "Dina", "dyn", 1e-5),
        )),
        UnitCategory("density", "Density", "Densidad", "kg/m³", listOf(
            UnitDef("kgm3", "kg/m³", "kg/m³", "kg/m³", 1.0),
            UnitDef("gcm3", "g/cm³", "g/cm³", "g/cm³", 1000.0),
            UnitDef("gl", "g/L", "g/L", "g/L", 1.0),
            UnitDef("lbft3", "lb/ft³", "lb/ft³", "lb/ft³", 16.018463),
        )),
        UnitCategory("frequency", "Frequency", "Frecuencia", "Hz", listOf(
            UnitDef("hz", "Hertz", "Hercio", "Hz", 1.0),
            UnitDef("khz", "Kilohertz", "Kilohercio", "kHz", 1000.0),
            UnitDef("mhz", "Megahertz", "Megahercio", "MHz", 1e6),
            UnitDef("ghz", "Gigahertz", "Gigahercio", "GHz", 1e9),
            UnitDef("rpm", "RPM", "RPM", "rpm", 1.0 / 60.0),
        )),
        UnitCategory("angle", "Angle", "Ángulo", "rad", listOf(
            UnitDef("deg", "Degree", "Grado", "°", Math.PI / 180.0),
            UnitDef("rad", "Radian", "Radián", "rad", 1.0),
            UnitDef("grad", "Gradian", "Gradián", "grad", Math.PI / 200.0),
            UnitDef("turn", "Turn", "Vuelta", "rev", 2.0 * Math.PI),
        )),
        UnitCategory("data", "Data Storage", "Almacenamiento", "B", listOf(
            UnitDef("b", "Byte", "Byte", "B", 1.0),
            UnitDef("kb", "Kilobyte (SI)", "Kilobyte (SI)", "KB", 1e3),
            UnitDef("kib", "Kibibyte", "Kibibyte", "KiB", 1024.0),
            UnitDef("mb", "Megabyte (SI)", "Megabyte (SI)", "MB", 1e6),
            UnitDef("mib", "Mebibyte", "Mebibyte", "MiB", 1048576.0),
            UnitDef("gb", "Gigabyte (SI)", "Gigabyte (SI)", "GB", 1e9),
            UnitDef("gib", "Gibibyte", "Gibibyte", "GiB", 1073741824.0),
            UnitDef("tb", "Terabyte (SI)", "Terabyte (SI)", "TB", 1e12),
            UnitDef("tib", "Tebibyte", "Tebibyte", "TiB", 1099511627776.0),
        )),
        UnitCategory("transfer", "Transfer Speed", "Velocidad datos", "bps", listOf(
            UnitDef("bps", "bit/s", "bit/s", "bps", 1.0),
            UnitDef("kbps", "Kbps", "Kbps", "Kbps", 1e3),
            UnitDef("mbps", "Mbps", "Mbps", "Mbps", 1e6),
            UnitDef("gbps", "Gbps", "Gbps", "Gbps", 1e9),
            UnitDef("mbs", "MB/s", "MB/s", "MB/s", 8e6),
            UnitDef("gbs", "GB/s", "GB/s", "GB/s", 8e9),
        )),
        UnitCategory("fuel", "Fuel Economy", "Consumo", "km/L", listOf(
            UnitDef("kml", "km/L", "km/L", "km/L", 1.0),
            UnitDef("mpg_us", "MPG (US)", "MPG (EE.UU.)", "mpg", 0.425143707),
            UnitDef("mpg_uk", "MPG (UK)", "MPG (R.U.)", "imp mpg", 0.35400619),
            UnitDef("l100km", "L/100km (inverse)", "L/100km (inv.)", "L/100km", -1.0), // special inverse
        )),
        UnitCategory("cooking", "Cooking", "Cocina", "mL", listOf(
            UnitDef("ml", "Milliliter", "Mililitro", "mL", 1.0),
            UnitDef("tsp", "Teaspoon", "Cucharadita", "tsp", 4.92892),
            UnitDef("tbsp", "Tablespoon", "Cucharada", "tbsp", 14.7868),
            UnitDef("cup", "US Cup", "Taza", "cup", 236.588),
            UnitDef("floz", "Fluid Oz", "Onza líquida", "fl oz", 29.5735),
            UnitDef("l", "Liter", "Litro", "L", 1000.0),
        )),
        UnitCategory("astronomy", "Astronomy", "Astronomía", "m", listOf(
            UnitDef("au", "Astronomical Unit", "Unidad astronómica", "AU", 1.495978707e11),
            UnitDef("ly", "Light-Year", "Año luz", "ly", 9.4607304725808e15),
            UnitDef("pc", "Parsec", "Pársec", "pc", 3.0856775814913673e16),
            UnitDef("km", "Kilometer", "Kilómetro", "km", 1000.0),
        )),
        UnitCategory("engineering", "Engineering (Mass/Torque)", "Ingeniería (Masa/Torque)", "kg", listOf(
            UnitDef("kg", "Kilogram", "Kilogramo", "kg", 1.0),
            UnitDef("g", "Gram", "Gramo", "g", 0.001),
            UnitDef("lb", "Pound", "Libra", "lb", 0.45359237),
            UnitDef("oz", "Ounce", "Onza", "oz", 0.028349523125),
            UnitDef("ozt", "Troy Ounce", "Onza troy", "oz t", 0.0311034768),
            UnitDef("t", "Metric Ton", "Tonelada métrica", "t", 1000.0),
            UnitDef("st", "Stone", "Stone", "st", 6.35029318),
        )),
    )

    fun convert(value: Double, from: UnitDef, to: UnitDef, categoryId: String): Pair<Double, String> {
        if (from.id == to.id) return value to "1 ${from.symbol} = 1 ${to.symbol}"
        if (categoryId == "temperature") {
            val kelvin = when (from.id) {
                "c" -> value + 273.15
                "f" -> (value - 32.0) * 5.0 / 9.0 + 273.15
                "r" -> value * 5.0 / 9.0
                else -> value
            }
            val out = when (to.id) {
                "c" -> kelvin - 273.15
                "f" -> (kelvin - 273.15) * 9.0 / 5.0 + 32.0
                "r" -> kelvin * 9.0 / 5.0
                else -> kelvin
            }
            val formula = when ("${from.id}_${to.id}") {
                "c_f" -> "°F = (°C × 9/5) + 32"
                "f_c" -> "°C = (°F − 32) × 5/9"
                "c_k" -> "K = °C + 273.15"
                "k_c" -> "°C = K − 273.15"
                "f_k" -> "K = (°F − 32) × 5/9 + 273.15"
                "k_f" -> "°F = (K − 273.15) × 9/5 + 32"
                else -> "Via Kelvin (K)"
            }
            return out to formula
        }
        if (categoryId == "fuel") {
            val kml = if (from.id == "l100km") {
                if (value == 0.0) return Double.NaN to "100 / (L/100km)"
                100.0 / value
            } else value * from.factorToBase
            val out = if (to.id == "l100km") {
                if (kml == 0.0) return Double.NaN to "100 / (km/L)"
                100.0 / kml
            } else kml / to.factorToBase
            return out to if (from.id == "l100km" || to.id == "l100km") "Inverse relation: 100 / value"
            else "× ${(from.factorToBase / to.factorToBase).let { "%.6g".format(it) }}"
        }
        val base = value * from.factorToBase
        val out = base / to.factorToBase
        val ratio = from.factorToBase / to.factorToBase
        val ratioStr = if (abs(ratio) >= 1e-4 && abs(ratio) < 1e6) "%.6g".format(java.util.Locale.US, ratio)
        else "%.4e".format(java.util.Locale.US, ratio)
        return out to "1 ${from.symbol} = $ratioStr ${to.symbol}"
    }
}
