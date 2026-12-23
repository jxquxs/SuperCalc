package com.supercalc.app.core.engine

data class FormulaItem(
    val id: String,
    val categoryEn: String,
    val categoryEs: String,
    val nameEn: String,
    val nameEs: String,
    val formula: String,
    val notesEn: String,
    val notesEs: String,
    val sampleExpr: String = "",
)

object FormulaLibrary {
    val all: List<FormulaItem> = listOf(
        // Math
        FormulaItem("quad", "Mathematics", "Matemáticas", "Quadratic Formula", "Fórmula cuadrática", "x = (−b ± √(b² − 4ac)) / 2a", "Roots of ax² + bx + c = 0", "Raíces de ax² + bx + c = 0", "(-(-5)+sqrt((-5)^2-4*1*6))/(2*1)"),
        FormulaItem("pyth", "Mathematics", "Matemáticas", "Pythagorean Theorem", "Teorema de Pitágoras", "c = √(a² + b²)", "Right triangle hypotenuse", "Hipotenusa de triángulo rectángulo", "sqrt(3^2+4^2)"),
        FormulaItem("dist", "Mathematics", "Matemáticas", "Euclidean Distance", "Distancia euclidiana", "d = √((x₂−x₁)² + (y₂−y₁)²)", "Distance between two 2D points", "Distancia entre dos puntos 2D", "sqrt((4-1)^2+(6-2)^2)"),
        FormulaItem("circle_a", "Mathematics", "Matemáticas", "Area of a Circle", "Área del círculo", "A = πr²", "r = radius", "r = radio", "pi*5^2"),
        FormulaItem("sphere_v", "Mathematics", "Matemáticas", "Volume of a Sphere", "Volumen de la esfera", "V = (4/3)πr³", "r = radius", "r = radio", "(4/3)*pi*3^3"),
        FormulaItem("euler", "Mathematics", "Matemáticas", "Euler's Identity", "Identidad de Euler", "e^(iπ) + 1 = 0", "Connects e, i, π, 1, 0", "Conecta e, i, π, 1 y 0"),
        // Physics
        FormulaItem("newton2", "Physics", "Física", "Newton's Second Law", "Segunda ley de Newton", "F = m · a", "Force (N) = mass (kg) × acceleration (m/s²)", "Fuerza (N) = masa (kg) × aceleración (m/s²)", "10*9.80665"),
        FormulaItem("kinetic", "Physics", "Física", "Kinetic Energy", "Energía cinética", "K = ½ m v²", "Joules", "Julios", "0.5*2*10^2"),
        FormulaItem("relativity", "Physics", "Física", "Mass-Energy Equivalence", "Equivalencia masa-energía", "E = m c²", "c = 299,792,458 m/s", "c = 299,792,458 m/s", "1*c^2"),
        FormulaItem("ohm", "Physics", "Física", "Ohm's Law", "Ley de Ohm", "V = I · R", "Voltage = current × resistance", "Voltaje = corriente × resistencia", "2.5*12"),
        FormulaItem("grav", "Physics", "Física", "Universal Gravitation", "Gravitación universal", "F = G m₁m₂ / r²", "G = 6.6743×10⁻¹¹", "G = 6.6743×10⁻¹¹"),
        // Chemistry
        FormulaItem("ideal_gas", "Chemistry", "Química", "Ideal Gas Law", "Ley de los gases ideales", "PV = nRT", "R = 8.31446 J/(mol·K)", "R = 8.31446 J/(mol·K)"),
        FormulaItem("ph", "Chemistry", "Química", "pH Definition", "Definición de pH", "pH = −log₁₀[H⁺]", "pH + pOH = 14 at 25°C", "pH + pOH = 14 a 25°C", "-log(0.001)"),
        FormulaItem("dilution", "Chemistry", "Química", "Dilution Equation", "Ecuación de dilución", "C₁V₁ = C₂V₂", "Concentration × volume conserved", "Concentración × volumen constante"),
        // Engineering
        FormulaItem("power_e", "Engineering", "Ingeniería", "Electrical Power", "Potencia eléctrica", "P = V · I = I²R = V²/R", "Watts", "Vatios", "120*10"),
        FormulaItem("db", "Engineering", "Ingeniería", "Decibel Power Ratio", "Relación en decibelios", "dB = 10 log₁₀(P₂/P₁)", "Logarithmic gain", "Ganancia logarítmica", "10*log(100/1)"),
        FormulaItem("stress", "Engineering", "Ingeniería", "Normal Stress", "Esfuerzo normal", "σ = F / A", "Pascals (N/m²)", "Pascales (N/m²)"),
        // Finance
        FormulaItem("compound", "Finance", "Finanzas", "Compound Interest", "Interés compuesto", "A = P(1 + r/n)^(nt)", "Future value with compounding", "Valor futuro con capitalización", "1000*(1+0.07/12)^(12*10)"),
        FormulaItem("cagr", "Finance", "Finanzas", "CAGR", "Tasa anual compuesta (CAGR)", "CAGR = (EV/BV)^(1/n) − 1", "Compound annual growth rate", "Crecimiento anual compuesto"),
        FormulaItem("roi", "Finance", "Finanzas", "Return on Investment", "Retorno de inversión (ROI)", "ROI = (Gain − Cost) / Cost × 100", "Percentage return", "Porcentaje de retorno"),
    )
}
