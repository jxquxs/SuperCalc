package com.supercalc.app.core.engine

import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sqrt

data class PracticalToolDef(
    val id: String,
    val nameEn: String,
    val nameEs: String,
    val categoryEn: String,
    val categoryEs: String,
    val inputLabels: List<Pair<String, String>>, // (EN, ES)
    val defaults: List<String>,
    val compute: (List<Double>, Boolean) -> String,
)

object SpecializedToolsEngine {

    private fun gcdInt(a: Int, b: Int): Int {
        var x = abs(a); var y = abs(b)
        while (y != 0) { val t = y; y = x % y; x = t }
        return x.coerceAtLeast(1)
    }

    val all: List<PracticalToolDef> = listOf(
        PracticalToolDef("bmi", "BMI Calculator", "Calculadora IMC", "Health", "Salud",
            listOf("Weight (kg)" to "Peso (kg)", "Height (cm)" to "Altura (cm)"), listOf("72", "175")) { v, es ->
            val h = v[1] / 100.0
            if (h <= 0) return@PracticalToolDef "—"
            val bmi = v[0] / (h * h)
            val cat = when {
                bmi < 18.5 -> if (es) "Bajo peso" else "Underweight"
                bmi < 25.0 -> if (es) "Normal" else "Normal"
                bmi < 30.0 -> if (es) "Sobrepeso" else "Overweight"
                else -> if (es) "Obesidad" else "Obesity"
            }
            "BMI: %.1f (%s)".format(bmi, cat)
        },
        PracticalToolDef("date_diff", "Date Difference (Days)", "Diferencia días", "Time", "Tiempo",
            listOf("Year/Month/Day Start (YYYYMMDD)" to "Inicio (AAAAMMDD)", "End (YYYYMMDD)" to "Fin (AAAAMMDD)"), listOf("20250101", "20261222")) { v, es ->
            try {
                fun parse(n: Double): java.time.LocalDate {
                    val i = n.toInt()
                    return java.time.LocalDate.of(i / 10000, (i / 100) % 100, i % 100)
                }
                val days = java.time.temporal.ChronoUnit.DAYS.between(parse(v[0]), parse(v[1]))
                if (es) "$days días (%.1f semanas)".format(days / 7.0) else "$days days (%.1f weeks)".format(days / 7.0)
            } catch (_: Throwable) { if (es) "Usa formato AAAAMMDD" else "Use YYYYMMDD format" }
        },
        PracticalToolDef("age", "Age Calculator", "Calculadora de edad", "Time", "Tiempo",
            listOf("Birth Year" to "Año nac.", "Current Year" to "Año actual"), listOf("1998", "2026")) { v, es ->
            val yrs = (v[1] - v[0]).toInt()
            if (es) "$yrs años (~${yrs * 12} meses · ~${yrs * 365} días)" else "$yrs years (~${yrs * 12} months · ~${yrs * 365} days)"
        },
        PracticalToolDef("time_dur", "Time Duration", "Duración de tiempo", "Time", "Tiempo",
            listOf("Start (hr)" to "Inicio (h)", "End (hr)" to "Fin (h)", "Break (min)" to "Pausa (min)"), listOf("9", "17.5", "30")) { v, es ->
            val hrs = (v[1] - v[0]) - (v[2] / 60.0)
            val m = (hrs * 60).toInt()
            if (es) "%.2f h (%d h %d min)".format(hrs, m / 60, abs(m % 60)) else "%.2f hrs (%d hr %d min)".format(hrs, m / 60, abs(m % 60))
        },
        PracticalToolDef("timezone", "Time Zone Offset", "Zona horaria", "Time", "Tiempo",
            listOf("Hour (0–23)" to "Hora (0–23)", "From UTC Offset" to "Desde UTC", "To UTC Offset" to "Hacia UTC"), listOf("14", "-5", "1")) { v, _ ->
            var h = ((v[0] - v[1] + v[2]) % 24.0 + 24.0) % 24.0
            val hr = h.toInt(); val mn = ((h - hr) * 60).toInt()
            "%02d:%02d (UTC%+.0f)".format(hr, mn, v[2])
        },
        PracticalToolDef("work_hrs", "Work Hours & Pay", "Horas laborales y pago", "Finance", "Finanzas",
            listOf("Hours / Week" to "Horas / semana", "Hourly Rate" to "Tarifa / hora", "Overtime (>40h mult)" to "Mult. extra"), listOf("45", "25", "1.5")) { v, _ ->
            val reg = minOf(v[0], 40.0) * v[1]
            val ot = maxOf(0.0, v[0] - 40.0) * v[1] * v[2]
            "Total: %.2f (Reg: %.2f · OT: %.2f)".format(reg + ot, reg, ot)
        },
        PracticalToolDef("speed_dist", "Speed / Distance / Time", "Velocidad y distancia", "Travel", "Viajes",
            listOf("Distance (km)" to "Distancia (km)", "Speed (km/h)" to "Velocidad (km/h)"), listOf("240", "90")) { v, _ ->
            if (v[1] <= 0) "—" else "%.2f h (%d min)".format(v[0] / v[1], ((v[0] / v[1]) * 60).toInt())
        },
        PracticalToolDef("fuel_cost", "Fuel Trip Cost", "Costo de combustible", "Travel", "Viajes",
            listOf("Distance (km)" to "Distancia (km)", "Economy (km/L)" to "Rendimiento (km/L)", "Price / L" to "Precio / L"), listOf("400", "14", "1.25")) { v, _ ->
            if (v[1] <= 0) "—" else {
                val liters = v[0] / v[1]
                "%.2f L · Cost: %.2f".format(liters, liters * v[2])
            }
        },
        PracticalToolDef("electricity", "Electricity Consumption", "Consumo eléctrico", "Energy", "Energía",
            listOf("Watts (W)" to "Vatios (W)", "Hours / Day" to "Horas / día", "Rate / kWh" to "Tarifa / kWh"), listOf("1500", "4", "0.16")) { v, _ ->
            val kwhDay = v[0] * v[1] / 1000.0
            "%.2f kWh/day · %.2f/mo (30d)".format(kwhDay, kwhDay * 30 * v[2])
        },
        PracticalToolDef("battery", "Battery Runtime", "Duración batería", "Tech", "Tecnología",
            listOf("Capacity (mAh)" to "Capacidad (mAh)", "Load (mA)" to "Consumo (mA)", "Efficiency %" to "Eficiencia %"), listOf("5000", "450", "85")) { v, _ ->
            if (v[1] <= 0) "—" else "%.2f hours".format((v[0] * v[2] / 100.0) / v[1])
        },
        PracticalToolDef("power_vi", "Power Consumption (W)", "Consumo (P = V×I)", "Energy", "Energía",
            listOf("Voltage (V)" to "Voltaje (V)", "Current (A)" to "Corriente (A)"), listOf("120", "8.5")) { v, _ ->
            val w = v[0] * v[1]
            "%.2f W · %.3f kW · R = %.2f Ω".format(w, w / 1000.0, if (v[1] != 0.0) v[0] / v[1] else 0.0)
        },
        PracticalToolDef("aspect", "Screen Aspect Ratio", "Relación de aspecto", "Display", "Pantalla",
            listOf("Width (px)" to "Ancho (px)", "Height (px)" to "Alto (px)"), listOf("2556", "1179")) { v, _ ->
            val w = v[0].toInt().coerceAtLeast(1); val h = v[1].toInt().coerceAtLeast(1)
            val g = gcdInt(w, h)
            "${w / g}:${h / g} (%.2f:1)".format(w.toDouble() / h.toDouble())
        },
        PracticalToolDef("ppi", "Resolution & PPI", "Resolución y PPI", "Display", "Pantalla",
            listOf("Width (px)" to "Ancho (px)", "Height (px)" to "Alto (px)", "Diagonal (in)" to "Diagonal (pulg)"), listOf("2556", "1179", "6.1")) { v, _ ->
            if (v[2] <= 0) "—" else {
                val diagPx = sqrt(v[0] * v[0] + v[1] * v[1])
                "%.1f PPI · %.2f MP".format(diagPx / v[2], (v[0] * v[1]) / 1e6)
            }
        },
        PracticalToolDef("transfer_time", "Data Transfer Time", "Tiempo transferencia", "Tech", "Tecnología",
            listOf("File Size (GB)" to "Tamaño (GB)", "Speed (Mbps)" to "Velocidad (Mbps)"), listOf("25", "300")) { v, _ ->
            if (v[1] <= 0) "—" else {
                val sec = (v[0] * 8000.0) / v[1]
                "%.1f s (%.2f min)".format(sec, sec / 60.0)
            }
        },
        PracticalToolDef("storage", "Storage Decimal vs Binary", "Almacenamiento SI vs GiB", "Tech", "Tecnología",
            listOf("Advertised GB" to "GB anunciados"), listOf("512")) { v, _ ->
            "%.2f GiB · %.2f MiB".format(v[0] * 1e9 / 1073741824.0, v[0] * 1e9 / 1048576.0)
        },
        PracticalToolDef("exposure", "Photography Exposure (EV)", "Exposición fotográfica", "Photo", "Foto",
            listOf("Aperture (f/)" to "Apertura (f/)", "Shutter (1/s)" to "Obturador (1/s)", "ISO" to "ISO"), listOf("2.8", "250", "100")) { v, _ ->
            if (v[0] <= 0 || v[1] <= 0 || v[2] <= 0) "—" else {
                val ev100 = log2((v[0] * v[0]) * v[1])
                val ev = ev100 - log2(v[2] / 100.0)
                "EV: %.2f (EV100: %.2f)".format(ev, ev100)
            }
        },
        PracticalToolDef("focal", "Focal Length Equivalent", "Distancia focal equiv.", "Photo", "Foto",
            listOf("Focal Length (mm)" to "Focal (mm)", "Crop Factor" to "Factor recorte"), listOf("35", "1.5")) { v, _ ->
            "%.1f mm (Full-Frame equiv.)".format(v[0] * v[1])
        },
        PracticalToolDef("sound_freq", "Sound Note / Frequency", "Frecuencia musical", "Audio", "Audio",
            listOf("MIDI / Semitones from A4" to "Semitonos desde A4", "Ref A4 (Hz)" to "Ref A4 (Hz)"), listOf("0", "440")) { v, _ ->
            val hz = v[1] * 2.0.pow(v[0] / 12.0)
            val wl = 343.0 / hz
            "%.2f Hz · λ = %.3f m".format(hz, wl)
        },
        PracticalToolDef("recipe", "Recipe Scaling", "Escalar receta", "Daily", "Diario",
            listOf("Original Servings" to "Porciones orig.", "Target Servings" to "Porciones obj.", "Ingredient Amount" to "Cantidad"), listOf("4", "6", "250")) { v, _ ->
            if (v[0] <= 0) "—" else {
                val f = v[1] / v[0]
                "%.2f (×%.2f factor)".format(v[2] * f, f)
            }
        },
        PracticalToolDef("construction", "Construction Area / Board", "Construcción (Área/Pies)", "Build", "Obra",
            listOf("Length (m)" to "Largo (m)", "Width (m)" to "Ancho (m)", "Waste %" to "Merma %"), listOf("5.2", "4.0", "10")) { v, _ ->
            val area = v[0] * v[1]
            val withWaste = area * (1.0 + v[2] / 100.0)
            "%.2f m² (w/ waste: %.2f m² · %.1f ft²)".format(area, withWaste, withWaste * 10.7639)
        },
    )
}
