package com.lumora.learning

object LessonContent {

    val chapters = mapOf(
        "Physics" to LessonChapter(
            subject = "Physics",
            chapter = "Heat And Thermodynamics",
            description = "Study of heat, temperature, and their relation to energy and work. Covers laws of thermodynamics, heat transfer, and thermal properties of matter.",
            keyConcepts = listOf(
                "Zeroth Law of Thermodynamics - Thermal equilibrium",
                "First Law - Conservation of energy (ΔU = Q - W)",
                "Second Law - Entropy always increases",
                "Third Law - Absolute zero cannot be reached",
                "Heat transfer: Conduction, Convection, Radiation",
                "Carnot cycle and efficiency",
                "Entropy and the arrow of time"
            ),
            examples = listOf(
                "Heat engine efficiency: η = W/Q₁ = 1 - T₂/T₁",
                "Specific heat capacity: Q = mcΔT",
                "Latent heat: Q = mL",
                "Thermal expansion: ΔL = αL₀ΔT"
            )
        ),
        "Mathematics" to LessonChapter(
            subject = "Mathematics",
            chapter = "Calculus",
            description = "The mathematical study of continuous change. Covers limits, derivatives, integrals, and their applications.",
            keyConcepts = listOf(
                "Limits and continuity",
                "Derivatives: Power rule, Product rule, Quotient rule, Chain rule",
                "Applications of derivatives: Optimization, Related rates",
                "Integration: Antiderivatives, Definite integrals",
                "Fundamental Theorem of Calculus",
                "Applications of integration: Area, Volume",
                "Differential equations"
            ),
            examples = listOf(
                "Derivative: d/dx(xⁿ) = nxⁿ⁻¹",
                "Chain rule: d/dx[f(g(x))] = f'(g(x)) · g'(x)",
                "Integration: ∫xⁿ dx = xⁿ⁺¹/(n+1) + C",
                "Definite integral: ∫ₐᵇ f(x)dx = F(b) - F(a)"
            )
        ),
        "Chemistry" to LessonChapter(
            subject = "Chemistry",
            chapter = "Benzene Reactions",
            description = "Organic chemistry of aromatic compounds. Covers benzene structure, electrophilic aromatic substitution, and reactions of aromatic compounds.",
            keyConcepts = listOf(
                "Benzene structure: Kekulé structure and resonance",
                "Aromaticity: Hückel's rule (4n+2 π electrons)",
                "Electrophilic Aromatic Substitution (EAS)",
                "Electrophiles and activating/deactivating groups",
                "Ortho/para and meta directors",
                "Nitration, Sulfonation, Halogenation, Friedel-Crafts",
                "Side-chain reactions of alkylbenzenes"
            ),
            examples = listOf(
                "Nitration: C₆H₆ + HNO₃ → C₆H₅NO₂ + H₂O",
                "Friedel-Crafts Alkylation: C₆H₆ + R-Cl → C₆H₅-R + HCl",
                "Halogenation: C₆H₆ + Br₂ → C₆H₅Br + HBr (FeBr₃ catalyst)",
                "Resonance stabilization energy: ~150 kJ/mol"
            )
        ),
        "Biology" to LessonChapter(
            subject = "Biology",
            chapter = "Cell",
            description = "The fundamental unit of life. Covers cell structure, organelles, cell membrane, cell division, and cellular processes.",
            keyConcepts = listOf(
                "Cell theory: All living things are made of cells",
                "Prokaryotic vs Eukaryotic cells",
                "Cell membrane: Phospholipid bilayer, Selective permeability",
                "Organelles: Nucleus, Mitochondria, Ribosomes, ER, Golgi",
                "Cytoskeleton: Microtubules, Microfilaments, Intermediate filaments",
                "Cell division: Mitosis and Meiosis",
                "Cellular transport: Diffusion, Osmosis, Active transport"
            ),
            examples = listOf(
                "Mitochondria: Powerhouse of the cell (ATP production)",
                "Ribosome: Protein synthesis site",
                "Nucleus: Contains genetic material (DNA)",
                "Cell membrane: Fluid mosaic model"
            )
        )
    )

    fun getChapter(subject: String): LessonChapter? = chapters[subject]
}
