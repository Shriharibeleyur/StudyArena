package com.example.data

import com.example.model.ChapterInfo
import com.example.model.QuizQuestion
import com.example.model.SubjectInfo

object QuestionBank {

    val subjects: List<SubjectInfo> = listOf(
        SubjectInfo(
            id = "Physics",
            name = "Physics",
            shortCode = "PHY",
            tagline = "Mechanics, Electricity, Optics & Electronics",
            chapters = listOf(
                ChapterInfo("phy_units", "Physics", "Units and Measurements", 11, "Easy", "SI units, dimensional analysis, and error propagation"),
                ChapterInfo("phy_motion", "Physics", "Motion in a Straight Line", 11, "Easy", "Kinematics equations, relative velocity, and v-t graphs"),
                ChapterInfo("phy_laws", "Physics", "Laws of Motion", 11, "Medium", "Newton's laws, friction, momentum, and circular dynamics"),
                ChapterInfo("phy_work", "Physics", "Work, Energy and Power", 11, "Medium", "Work-energy theorem, conservative forces, and collisions"),
                ChapterInfo("phy_electrostatics", "Physics", "Electric Charges and Fields", 12, "Medium", "Coulomb's law, electric field, dipole, and Gauss's law"),
                ChapterInfo("phy_current", "Physics", "Current Electricity", 12, "Medium", "Ohm's law, Kirchhoff's rules, drift velocity, and circuits"),
                ChapterInfo("phy_optics", "Physics", "Ray Optics", 12, "Hard", "Reflection, refraction, total internal reflection, and lenses"),
                ChapterInfo("phy_semiconductors", "Physics", "Semiconductor Electronics", 12, "Easy", "p-n junction diodes, rectifiers, Zener diodes, and logic gates")
            )
        ),
        SubjectInfo(
            id = "Chemistry",
            name = "Chemistry",
            shortCode = "CHEM",
            tagline = "Physical, Inorganic & Organic Foundations",
            chapters = listOf(
                ChapterInfo("chem_atom", "Chemistry", "Structure of Atom", 11, "Easy", "Bohr model, quantum numbers, and electronic configuration"),
                ChapterInfo("chem_bonding", "Chemistry", "Chemical Bonding", 11, "Medium", "VSEPR theory, hybridization, bond order, and MOT"),
                ChapterInfo("chem_thermo", "Chemistry", "Thermodynamics", 11, "Hard", "Enthalpy, entropy, Gibbs energy, and spontaneity"),
                ChapterInfo("chem_solutions", "Chemistry", "Solutions", 12, "Medium", "Raoult's law, colligative properties, and van't Hoff factor"),
                ChapterInfo("chem_electro", "Chemistry", "Electrochemistry", 12, "Medium", "Nernst equation, conductance, and Faraday's laws"),
                ChapterInfo("chem_kinetics", "Chemistry", "Chemical Kinetics", 12, "Medium", "Rate laws, order, half-life, and Arrhenius equation"),
                ChapterInfo("chem_coord", "Chemistry", "Coordination Compounds", 12, "Hard", "IUPAC naming, CFT, isomerism, and magnetic moment"),
                ChapterInfo("chem_aldehydes", "Chemistry", "Aldehydes, Ketones and Carboxylic Acids", 12, "Hard", "Nucleophilic addition, aldol, Cannizzaro, and acidity")
            )
        ),
        SubjectInfo(
            id = "Mathematics",
            name = "Mathematics",
            shortCode = "MATH",
            tagline = "Algebra, Calculus, Vectors & Probability",
            chapters = listOf(
                ChapterInfo("math_sets", "Mathematics", "Sets", 11, "Easy", "Subsets, Venn diagrams, set operations, and cardinality"),
                ChapterInfo("math_trig", "Mathematics", "Trigonometric Functions", 11, "Medium", "Identities, compound angles, and general solutions"),
                ChapterInfo("math_matrices", "Mathematics", "Matrices", 12, "Easy", "Matrix algebra, transpose, symmetric, and inverse matrices"),
                ChapterInfo("math_det", "Mathematics", "Determinants", 12, "Medium", "Properties, minors, cofactors, and adjoint method"),
                ChapterInfo("math_diff", "Mathematics", "Continuity and Differentiability", 12, "Medium", "Chain rule, implicit, parametric, and logarithmic derivatives"),
                ChapterInfo("math_integrals", "Mathematics", "Integrals", 12, "Hard", "Substitution, by parts, partial fractions, and definite integrals"),
                ChapterInfo("math_vectors", "Mathematics", "Vector Algebra", 12, "Medium", "Dot product, cross product, projection, and unit vectors"),
                ChapterInfo("math_prob", "Mathematics", "Probability", 12, "Medium", "Conditional probability, Bayes' theorem, and distributions")
            )
        ),
        SubjectInfo(
            id = "Biology",
            name = "Biology",
            shortCode = "BIO",
            tagline = "Cell, Physiology, Genetics & Ecology",
            chapters = listOf(
                ChapterInfo("bio_cell", "Biology", "Cell Structure", 11, "Easy", "Prokaryotic vs eukaryotic cells, organelles, and membranes"),
                ChapterInfo("bio_plant", "Biology", "Plant Physiology", 11, "Medium", "Photosynthesis, respiration, and plant growth regulators"),
                ChapterInfo("bio_human", "Biology", "Human Physiology", 11, "Medium", "Breathing, circulation, excretion, and neural control"),
                ChapterInfo("bio_repro", "Biology", "Reproduction", 12, "Medium", "Flowering plants, gametogenesis, and human reproduction"),
                ChapterInfo("bio_genetics", "Biology", "Genetics", 12, "Hard", "Mendelian inheritance, linkage, DNA replication, and lac operon"),
                ChapterInfo("bio_biotech", "Biology", "Biotechnology", 12, "Medium", "Restriction enzymes, PCR, plasmids, and transgenic crops"),
                ChapterInfo("bio_ecology", "Biology", "Ecology", 12, "Easy", "Ecosystems, biodiversity, energy flow, and conservation")
            )
        )
    )

    val allQuestions: List<QuizQuestion> = listOf(
        // ---------------- PHYSICS ----------------
        QuizQuestion("phy_units_1", "Physics", "phy_units", "Units and Measurements", "Dimensional Analysis", "Easy",
            "Which of the following pairs of physical quantities have identical dimensions?",
            listOf("Work and Torque", "Force and Energy", "Pressure and Impulse", "Velocity and Acceleration"), 0,
            "Both Work (F·d) and Torque (r×F) have dimensions [M¹L²T⁻²].", "W = F·d, τ = r×F → [ML²T⁻²]"),
        QuizQuestion("phy_units_2", "Physics", "phy_units", "Units and Measurements", "Error Analysis", "Medium",
            "If the percentage error in measuring the radius of a sphere is 2%, what is the percentage error in its volume?",
            listOf("2%", "4%", "6%", "8%"), 2,
            "Volume V = (4/3)πr³. Therefore ΔV/V × 100 = 3 × (Δr/r × 100) = 3 × 2% = 6%.", "% error in V = 3(% error in r)"),
        QuizQuestion("phy_units_3", "Physics", "phy_units", "Units and Measurements", "Significant Figures", "Easy",
            "How many significant figures are present in the measurement 0.00450 m?",
            listOf("2", "3", "5", "6"), 1,
            "Leading zeros are not significant; trailing zeros after a decimal in a non-zero number are significant. Thus 4, 5, 0 give 3 significant figures."),
        QuizQuestion("phy_units_4", "Physics", "phy_units", "Units and Measurements", "Dimensional Analysis", "Medium",
            "What is the dimensional formula of Planck's constant h?",
            listOf("[ML²T⁻¹]", "[ML²T⁻²]", "[MLT⁻¹]", "[ML⁻¹T⁻²]"), 0,
            "Since E = hν, h = E/ν = [ML²T⁻²]/[T⁻¹] = [ML²T⁻¹].", "h = E / ν"),
        QuizQuestion("phy_units_5", "Physics", "phy_units", "Units and Measurements", "SI Units", "Easy",
            "The SI unit of luminous intensity is:",
            listOf("Lumen", "Lux", "Candela", "Weber"), 2,
            "Candela (cd) is the SI base unit of luminous intensity. Lumen is luminous flux and lux is illuminance."),

        QuizQuestion("phy_motion_1", "Physics", "phy_motion", "Motion in a Straight Line", "Free Fall", "Easy",
            "A ball is thrown vertically upward with a speed of 20 m/s. Taking g = 10 m/s², what is the maximum height reached?",
            listOf("10 m", "20 m", "40 m", "80 m"), 1,
            "At maximum height v = 0. Using v² = u² - 2gh gives h = u²/(2g) = 400/20 = 20 m.", "h = u² / (2g)"),
        QuizQuestion("phy_motion_2", "Physics", "phy_motion", "Motion in a Straight Line", "Velocity-Time Graphs", "Easy",
            "The area under a velocity-time graph between two instants of time represents:",
            listOf("Average acceleration", "Displacement", "Instantaneous speed", "Force applied"), 1,
            "Since v = dx/dt, ∫v dt gives the net displacement over the time interval.", "Δx = ∫ v dt"),
        QuizQuestion("phy_motion_3", "Physics", "phy_motion", "Motion in a Straight Line", "Relative Velocity", "Medium",
            "Two trains of length 100 m each move towards each other at 15 m/s and 25 m/s. How long do they take to cross completely?",
            listOf("4 s", "5 s", "6 s", "8 s"), 1,
            "Total distance = 100 + 100 = 200 m. Relative speed = 15 + 25 = 40 m/s. Time = 200 / 40 = 5 s.", "t = (L₁ + L₂) / (v₁ + v₂)"),
        QuizQuestion("phy_motion_4", "Physics", "phy_motion", "Motion in a Straight Line", "Kinematics Equations", "Medium",
            "A particle's position is x(t) = 3t² - 6t + 5 m. At what time is its velocity zero?",
            listOf("0 s", "1 s", "2 s", "3 s"), 1,
            "v = dx/dt = 6t - 6. Setting v = 0 gives t = 1 s.", "v = dx/dt = 6t - 6"),
        QuizQuestion("phy_motion_5", "Physics", "phy_motion", "Motion in a Straight Line", "Average Speed", "Medium",
            "A car covers the first half of a journey at 40 km/h and the second half at 60 km/h. What is its average speed?",
            listOf("48 km/h", "50 km/h", "52 km/h", "45 km/h"), 0,
            "For equal distances, v_avg = 2v₁v₂/(v₁ + v₂) = 2×40×60/(40+60) = 4800/100 = 48 km/h.", "v_avg = 2v₁v₂ / (v₁ + v₂)"),

        QuizQuestion("phy_laws_1", "Physics", "phy_laws", "Laws of Motion", "Impulse & Momentum", "Easy",
            "A cricket ball of mass 0.15 kg moving at 20 m/s is stopped in 0.1 s. What is the magnitude of the average force?",
            listOf("15 N", "30 N", "45 N", "60 N"), 1,
            "F = Δp / Δt = (0.15 × 20) / 0.1 = 3 / 0.1 = 30 N.", "F = mΔv / Δt"),
        QuizQuestion("phy_laws_2", "Physics", "phy_laws", "Laws of Motion", "Friction", "Medium",
            "A 5 kg block rests on a horizontal floor with μₛ = 0.4. Taking g = 10 m/s², what is the maximum static friction?",
            listOf("10 N", "15 N", "20 N", "50 N"), 2,
            "f_max = μₛN = μₛmg = 0.4 × 5 × 10 = 20 N.", "f_max = μₛ mg"),
        QuizQuestion("phy_laws_3", "Physics", "phy_laws", "Laws of Motion", "Circular Motion", "Medium",
            "The maximum safe speed of a car on a flat circular road of radius R with friction coefficient μ is:",
            listOf("√(μRg)", "μRg", "√(Rg/μ)", "μ²Rg"), 0,
            "Centripetal force is supplied by static friction: mv²/R ≤ μmg ⇒ v_max = √(μRg).", "v_max = √(μRg)"),
        QuizQuestion("phy_laws_4", "Physics", "phy_laws", "Laws of Motion", "Newton's Third Law", "Easy",
            "Action and reaction forces according to Newton's third law always act on:",
            listOf("The same body in same direction", "The same body in opposite directions", "Two different bodies simultaneously", "Only stationary bodies"), 2,
            "Action and reaction pairs are equal in magnitude, opposite in direction, and act on two distinct interacting bodies."),
        QuizQuestion("phy_laws_5", "Physics", "phy_laws", "Laws of Motion", "Conservation of Momentum", "Hard",
            "A 2 kg gun fires a 10 g bullet at 400 m/s. What is the recoil speed of the gun?",
            listOf("1 m/s", "2 m/s", "4 m/s", "0.5 m/s"), 1,
            "By momentum conservation: M·V = m·v ⇒ V = (0.01 × 400)/2 = 2 m/s.", "MV = mv"),

        QuizQuestion("phy_work_1", "Physics", "phy_work", "Work, Energy and Power", "Kinetic Energy", "Medium",
            "If the linear momentum of a body is doubled, its kinetic energy increases by a factor of:",
            listOf("2", "3", "4", "8"), 2,
            "Since K = p²/(2m), doubling p multiplies K by 2² = 4.", "K = p² / (2m)"),
        QuizQuestion("phy_work_2", "Physics", "phy_work", "Work, Energy and Power", "Power", "Easy",
            "A machine lifts 100 kg vertically by 10 m in 5 s (g = 10 m/s²). What is its average power?",
            listOf("500 W", "1000 W", "2000 W", "5000 W"), 2,
            "P = mgh / t = (100 × 10 × 10) / 5 = 2000 W.", "P = mgh / t"),
        QuizQuestion("phy_work_3", "Physics", "phy_work", "Work, Energy and Power", "Work-Energy Theorem", "Medium",
            "A force F = 10 N acts perpendicular to the displacement of a particle moving in a circle. The work done is:",
            listOf("10 J", "Zero", "Infinite", "Depends on radius"), 1,
            "W = F d cos(90°) = 0. Perpendicular forces like centripetal force do no work.", "W = F·d cosθ"),
        QuizQuestion("phy_work_4", "Physics", "phy_work", "Work, Energy and Power", "Collisions", "Medium",
            "In a perfectly elastic head-on collision between two equal masses, the two bodies:",
            listOf("Come to rest", "Stick together", "Exchange their velocities", "Move at half speed"), 2,
            "When m₁ = m₂ and e = 1, conservation of momentum and kinetic energy makes the particles swap velocities."),
        QuizQuestion("phy_work_5", "Physics", "phy_work", "Work, Energy and Power", "Spring Potential Energy", "Hard",
            "A spring of force constant 200 N/m is compressed by 0.1 m. The stored potential energy is:",
            listOf("0.5 J", "1 J", "2 J", "10 J"), 1,
            "U = ½kx² = ½ × 200 × (0.1)² = 100 × 0.01 = 1 J.", "U = ½kx²"),

        QuizQuestion("phy_electrostatics_1", "Physics", "phy_electrostatics", "Electric Charges and Fields", "Coulomb's Law", "Medium",
            "If the distance between two point charges is doubled, the electrostatic force between them becomes:",
            listOf("Double", "Four times", "One-half", "One-fourth"), 3,
            "Coulomb force F ∝ 1/r². Doubling r reduces F by 2² = 4 times.", "F = kq₁q₂ / r²"),
        QuizQuestion("phy_electrostatics_2", "Physics", "phy_electrostatics", "Electric Charges and Fields", "Gauss's Law", "Easy",
            "The electric flux through a closed surface enclosing a net charge q in vacuum is:",
            listOf("q·ε₀", "q/ε₀", "ε₀/q", "Zero"), 1,
            "By Gauss's law, Φ = ∮ E·dA = q_enclosed / ε₀.", "Φ = q / ε₀"),
        QuizQuestion("phy_electrostatics_3", "Physics", "phy_electrostatics", "Electric Charges and Fields", "Electric Dipole", "Medium",
            "The torque acting on an electric dipole of moment p placed in a uniform electric field E at angle θ is:",
            listOf("pE cosθ", "pE sinθ", "pE tanθ", "Zero for all θ"), 1,
            "τ = p × E, whose magnitude is pE sinθ. It is maximum at θ = 90°.", "τ = pE sinθ"),
        QuizQuestion("phy_electrostatics_4", "Physics", "phy_electrostatics", "Electric Charges and Fields", "SI Units", "Easy",
            "Which of the following is the SI unit of electric field intensity?",
            listOf("N·C", "J/C", "N/C", "C/m²"), 2,
            "Electric field E = F/q, so its unit is N/C (also equivalent to V/m).", "E = F / q"),
        QuizQuestion("phy_electrostatics_5", "Physics", "phy_electrostatics", "Electric Charges and Fields", "Gauss's Law", "Hard",
            "Inside a uniformly charged hollow spherical conducting shell, the electric field is:",
            listOf("kQ/R²", "kQ/r²", "Zero", "Infinite"), 2,
            "Since no charge resides inside a hollow conductor (q_enc = 0), by Gauss's law E = 0 everywhere inside."),

        QuizQuestion("phy_current_1", "Physics", "phy_current", "Current Electricity", "Equivalent Resistance", "Easy",
            "Two resistors of 6 Ω and 3 Ω are connected in parallel. Their equivalent resistance is:",
            listOf("9 Ω", "4.5 Ω", "2 Ω", "1 Ω"), 2,
            "R_eq = (R₁R₂)/(R₁ + R₂) = (6×3)/(6+3) = 18/9 = 2 Ω.", "1/R_eq = 1/R₁ + 1/R₂"),
        QuizQuestion("phy_current_2", "Physics", "phy_current", "Current Electricity", "Kirchhoff's Laws", "Easy",
            "Kirchhoff's junction rule is a direct consequence of the conservation of:",
            listOf("Energy", "Charge", "Momentum", "Mass"), 1,
            "No charge can accumulate at a junction in steady state, so ΣI_in = ΣI_out."),
        QuizQuestion("phy_current_3", "Physics", "phy_current", "Current Electricity", "Resistivity", "Medium",
            "A wire is stretched uniformly to double its original length. Its new resistance becomes:",
            listOf("2R", "3R", "4R", "R/2"), 2,
            "Volume stays constant, so doubling L halves A. Thus R' = ρ(2L)/(A/2) = 4R.", "R' = n²R"),
        QuizQuestion("phy_current_4", "Physics", "phy_current", "Current Electricity", "Electric Power", "Medium",
            "A 220 V, 100 W bulb has a filament resistance of approximately:",
            listOf("220 Ω", "484 Ω", "100 Ω", "2.2 Ω"), 1,
            "R = V²/P = 220²/100 = 48400/100 = 484 Ω.", "P = V² / R"),
        QuizQuestion("phy_current_5", "Physics", "phy_current", "Current Electricity", "Drift Velocity", "Hard",
            "With increase in temperature, the resistivity of a metallic conductor:",
            listOf("Decreases exponentially", "Increases", "Remains strictly constant", "Becomes zero"), 1,
            "Higher temperature increases lattice vibrations, reducing relaxation time τ, so ρ = m/(ne²τ) increases."),

        QuizQuestion("phy_optics_1", "Physics", "phy_optics", "Ray Optics", "Lens Power", "Easy",
            "What is the power of a convex lens of focal length 25 cm?",
            listOf("+2 D", "+4 D", "-4 D", "+0.25 D"), 1,
            "P = 100 / f(cm) = 100 / 25 = +4 Dioptres.", "P = 1 / f(m)"),
        QuizQuestion("phy_optics_2", "Physics", "phy_optics", "Ray Optics", "Total Internal Reflection", "Medium",
            "Total internal reflection occurs when light travels from:",
            listOf("Rarer to denser medium, i < i_c", "Denser to rarer medium, i > i_c", "Denser to rarer medium, i < i_c", "Rarer to denser medium, i > i_c"), 1,
            "TIR requires light moving from higher to lower refractive index with angle of incidence exceeding critical angle.", "sin(i_c) = n₂ / n₁"),
        QuizQuestion("phy_optics_3", "Physics", "phy_optics", "Ray Optics", "Lens Combination", "Medium",
            "Two thin lenses of powers +5 D and -2 D are placed in contact. The focal length of the combination is:",
            listOf("+33.3 cm", "-33.3 cm", "+30 cm", "+14.3 cm"), 0,
            "Net power P = +5 + (-2) = +3 D. Focal length f = 100/3 ≈ +33.3 cm.", "P_net = P₁ + P₂"),
        QuizQuestion("phy_optics_4", "Physics", "phy_optics", "Ray Optics", "Mirror Formula", "Hard",
            "An object is placed at the centre of curvature (2f) of a concave mirror. The image is formed:",
            listOf("At focus, diminished", "At 2f, real, inverted, same size", "Behind mirror, virtual", "At infinity"), 1,
            "Using 1/v + 1/(-2f) = 1/(-f) gives v = -2f and magnification m = -1."),
        QuizQuestion("phy_optics_5", "Physics", "phy_optics", "Ray Optics", "Refraction", "Hard",
            "Which property of light remains unchanged when it passes from air into glass?",
            listOf("Speed", "Wavelength", "Frequency", "Direction"), 2,
            "Frequency is determined solely by the source of light and stays constant across media."),

        QuizQuestion("phy_semiconductors_1", "Physics", "phy_semiconductors", "Semiconductor Electronics", "Logic Gates", "Easy",
            "Which logic gate outputs HIGH (1) only when both inputs are HIGH (1)?",
            listOf("OR", "AND", "NOR", "XOR"), 1,
            "An AND gate implements Boolean multiplication Y = A · B, which is 1 only when A = 1 and B = 1."),
        QuizQuestion("phy_semiconductors_2", "Physics", "phy_semiconductors", "Semiconductor Electronics", "p-n Junction", "Easy",
            "Under forward bias, the width of the depletion region in a p-n junction diode:",
            listOf("Increases", "Decreases", "Becomes infinite", "Does not change"), 1,
            "Forward bias opposes the barrier potential, reducing the depletion layer width and allowing current flow."),
        QuizQuestion("phy_semiconductors_3", "Physics", "phy_semiconductors", "Semiconductor Electronics", "Doping", "Medium",
            "Adding pentavalent impurities like Phosphorus to pure Silicon produces:",
            listOf("p-type semiconductor", "n-type semiconductor", "Insulator", "Superconductor"), 1,
            "Pentavalent donor atoms donate extra free electrons, creating an n-type extrinsic semiconductor."),
        QuizQuestion("phy_semiconductors_4", "Physics", "phy_semiconductors", "Semiconductor Electronics", "Zener Diode", "Medium",
            "A Zener diode is primarily operated in which region when used as a voltage regulator?",
            listOf("Forward active", "Reverse breakdown", "Zero bias", "Ohmic cutoff"), 1,
            "In reverse breakdown, voltage across a Zener diode stays nearly constant over a wide current range."),
        QuizQuestion("phy_semiconductors_5", "Physics", "phy_semiconductors", "Semiconductor Electronics", "Rectifiers", "Easy",
            "For an AC input of frequency 50 Hz, the ripple frequency at the output of a full-wave rectifier is:",
            listOf("25 Hz", "50 Hz", "100 Hz", "200 Hz"), 2,
            "A full-wave rectifier inverts negative half-cycles, doubling the output ripple frequency to 2f = 100 Hz."),

        // ---------------- CHEMISTRY ----------------
        QuizQuestion("chem_atom_1", "Chemistry", "chem_atom", "Structure of Atom", "Quantum Numbers", "Easy",
            "The maximum number of electrons that can occupy a shell with principal quantum number n = 3 is:",
            listOf("8", "18", "32", "6"), 1,
            "Maximum electrons in shell n equals 2n². For n = 3, 2(3²) = 18.", "Max e⁻ = 2n²"),
        QuizQuestion("chem_atom_2", "Chemistry", "chem_atom", "Structure of Atom", "Quantum Numbers", "Medium",
            "Which quantum number defines the three-dimensional shape of an atomic orbital?",
            listOf("Principal (n)", "Azimuthal (l)", "Magnetic (mₗ)", "Spin (mₛ)"), 1,
            "The azimuthal quantum number l determines orbital angular momentum and shape (s, p, d, f)."),
        QuizQuestion("chem_atom_3", "Chemistry", "chem_atom", "Structure of Atom", "Bohr Model", "Medium",
            "According to Bohr's model, the energy of an electron in the nth orbit of hydrogen is proportional to:",
            listOf("n", "n²", "1/n", "1/n²"), 3,
            "Eₙ = -13.6 / n² eV for hydrogen.", "Eₙ = -13.6 / n² eV"),
        QuizQuestion("chem_atom_4", "Chemistry", "chem_atom", "Structure of Atom", "de Broglie Wavelength", "Hard",
            "Which rule states that no two electrons in an atom can have the exact same set of four quantum numbers?",
            listOf("Hund's rule", "Aufbau principle", "Pauli exclusion principle", "Heisenberg principle"), 2,
            "Pauli's exclusion principle restricts each orbital to at most two electrons with opposite spins."),
        QuizQuestion("chem_atom_5", "Chemistry", "chem_atom", "Structure of Atom", "Electronic Config", "Easy",
            "The ground-state valence configuration of Chromium (Z = 24) is:",
            listOf("[Ar] 3d⁴ 4s²", "[Ar] 3d⁵ 4s¹", "[Ar] 3d⁶ 4s⁰", "[Ar] 3d³ 4s²"), 1,
            "Half-filled 3d⁵ configuration confers extra exchange-energy stability."),

        QuizQuestion("chem_bonding_1", "Chemistry", "chem_bonding", "Chemical Bonding", "VSEPR Theory", "Easy",
            "The molecular geometry of methane (CH₄) is:",
            listOf("Square planar", "Tetrahedral", "Trigonal pyramidal", "Bent"), 1,
            "Carbon in CH₄ has 4 bond pairs and 0 lone pairs (sp³ hybridized), yielding a tetrahedral shape with 109.5° bond angles."),
        QuizQuestion("chem_bonding_2", "Chemistry", "chem_bonding", "Chemical Bonding", "Bond Order", "Medium",
            "According to Molecular Orbital Theory, the bond order of the O₂ molecule is:",
            listOf("1", "1.5", "2", "3"), 2,
            "O₂ has 10 bonding and 6 antibonding electrons: BO = (10 - 6)/2 = 2.", "BO = (N_b - N_a) / 2"),
        QuizQuestion("chem_bonding_3", "Chemistry", "chem_bonding", "Chemical Bonding", "Hybridization", "Medium",
            "What is the hybridization of the central sulfur atom in SF₆?",
            listOf("sp³", "sp³d", "sp³d²", "dsp²"), 2,
            "Sulfur forms 6 σ-bonds with zero lone pairs, giving steric number 6 and sp³d² octahedral hybridization."),
        QuizQuestion("chem_bonding_4", "Chemistry", "chem_bonding", "Chemical Bonding", "Hydrogen Bonding", "Easy",
            "Which compound exhibits the strongest intermolecular hydrogen bonding?",
            listOf("HCl", "H₂S", "HF", "PH₃"), 2,
            "Fluorine has the highest electronegativity and smallest size, forming very strong H-bonds in HF."),

        QuizQuestion("chem_thermo_1", "Chemistry", "chem_thermo", "Thermodynamics", "Spontaneity", "Easy",
            "For a process to be spontaneous at constant temperature and pressure, the Gibbs energy change ΔG must be:",
            listOf("Positive", "Zero", "Negative", "Equal to ΔH"), 2,
            "ΔG = ΔH - TΔS < 0 is the criterion for spontaneity at constant T and P.", "ΔG = ΔH - TΔS"),
        QuizQuestion("chem_thermo_2", "Chemistry", "chem_thermo", "Thermodynamics", "State Functions", "Medium",
            "Which of the following is a path function and NOT a state function?",
            listOf("Enthalpy", "Entropy", "Work", "Internal energy"), 2,
            "Work (w) and heat (q) depend on the path taken between states, unlike U, H, S, and G."),
        QuizQuestion("chem_thermo_3", "Chemistry", "chem_thermo", "Thermodynamics", "First Law", "Medium",
            "In an isothermal expansion of an ideal gas, ΔU is equal to:",
            listOf("q", "w", "Zero", "nC_pΔT"), 2,
            "Internal energy of an ideal gas depends only on temperature. Since ΔT = 0, ΔU = 0."),
        QuizQuestion("chem_thermo_4", "Chemistry", "chem_thermo", "Thermodynamics", "Entropy", "Hard",
            "If ΔH > 0 and ΔS > 0, the reaction becomes spontaneous at:",
            listOf("Low temperature", "High temperature", "All temperatures", "Never spontaneous"), 1,
            "When T > ΔH/ΔS, the TΔS term dominates ΔH, making ΔG = ΔH - TΔS negative."),

        QuizQuestion("chem_solutions_1", "Chemistry", "chem_solutions", "Solutions", "Molarity & Molality", "Easy",
            "Which concentration term is independent of temperature?",
            listOf("Molarity", "Normality", "Molality", "Volume percentage"), 2,
            "Molality depends only on mass of solvent (moles/kg), which does not vary with temperature."),
        QuizQuestion("chem_solutions_2", "Chemistry", "chem_solutions", "Solutions", "van't Hoff Factor", "Medium",
            "For complete dissociation of Al₂(SO₄)₃ in dilute aqueous solution, the van't Hoff factor i is:",
            listOf("2", "3", "4", "5"), 3,
            "Al₂(SO₄)₃ → 2Al³⁺ + 3SO₄²⁻ gives 5 ions per formula unit, so i = 5."),
        QuizQuestion("chem_solutions_3", "Chemistry", "chem_solutions", "Solutions", "Raoult's Law", "Medium",
            "A mixture of ethanol and water forms an azeotrope showing:",
            listOf("Ideal behavior", "Positive deviation from Raoult's law", "Negative deviation", "Zero vapor pressure"), 1,
            "Water breaks ethanol H-bonds slightly, increasing escaping tendency and causing positive deviation."),
        QuizQuestion("chem_solutions_4", "Chemistry", "chem_solutions", "Solutions", "Colligative Properties", "Hard",
            "Which colligative property is best suited for determining molar masses of polymers and proteins?",
            listOf("Boiling point elevation", "Freezing point depression", "Osmotic pressure", "Vapor pressure lowering"), 2,
            "Osmotic pressure is measurable at room temperature with high magnitude even for very dilute macromolecular solutions.", "π = CRT"),

        QuizQuestion("chem_electro_1", "Chemistry", "chem_electro", "Electrochemistry", "Electrolysis", "Easy",
            "1 Faraday of electricity is equal to approximately:",
            listOf("9650 C", "96485 C", "19300 C", "6.022 × 10²³ C"), 1,
            "1 F = N_A × e ≈ 96485 C/mol (commonly rounded to 96500 C/mol)."),
        QuizQuestion("chem_electro_2", "Chemistry", "chem_electro", "Electrochemistry", "Cell Notation", "Medium",
            "In a galvanic cell, oxidation always occurs at the:",
            listOf("Cathode", "Anode", "Salt bridge", "Electrolyte only"), 1,
            "Oxidation happens at the anode (negative terminal in galvanic cells) and reduction at the cathode."),
        QuizQuestion("chem_electro_3", "Chemistry", "chem_electro", "Electrochemistry", "Conductance", "Medium",
            "The unit of molar conductivity (Λₘ) in SI terms is:",
            listOf("S·m⁻¹", "S·m²·mol⁻¹", "Ω·m", "S⁻¹·mol"), 1,
            "Λₘ = κ / c, giving S·m²·mol⁻¹.", "Λₘ = κ / c"),
        QuizQuestion("chem_electro_4", "Chemistry", "chem_electro", "Electrochemistry", "Nernst Equation", "Hard",
            "On dilution of a weak electrolyte, its molar conductivity:",
            listOf("Decreases", "Increases steeply", "Stays zero", "Turns negative"), 1,
            "Dilution sharply increases the degree of dissociation α of weak electrolytes (Ostwald's law)."),

        QuizQuestion("chem_kinetics_1", "Chemistry", "chem_kinetics", "Chemical Kinetics", "First-Order Reaction", "Easy",
            "For a first-order reaction, the half-life t₁/₂ is:",
            listOf("Directly proportional to [A]₀", "Independent of [A]₀", "Inversely proportional to [A]₀", "Zero"), 1,
            "t₁/₂ = 0.693 / k does not depend on initial reactant concentration.", "t₁/₂ = 0.693 / k"),
        QuizQuestion("chem_kinetics_2", "Chemistry", "chem_kinetics", "Chemical Kinetics", "Rate Constant Units", "Medium",
            "The unit of rate constant k for a zero-order reaction is:",
            listOf("s⁻¹", "mol·L⁻¹·s⁻¹", "L·mol⁻¹·s⁻¹", "L²·mol⁻²·s⁻¹"), 1,
            "For order n, unit is (mol·L⁻¹)¹⁻ⁿ s⁻¹. For n = 0, it is mol·L⁻¹·s⁻¹."),
        QuizQuestion("chem_kinetics_3", "Chemistry", "chem_kinetics", "Chemical Kinetics", "Catalysis", "Easy",
            "A catalyst increases the rate of a chemical reaction by:",
            listOf("Increasing ΔH", "Providing a pathway of lower activation energy", "Shifting equilibrium constant K", "Raising temperature"), 1,
            "Catalysts lower the activation energy Eₐ for both forward and reverse reactions equally."),

        QuizQuestion("chem_coord_1", "Chemistry", "chem_coord", "Coordination Compounds", "Oxidation State", "Easy",
            "What is the oxidation state of Iron (Fe) in K₄[Fe(CN)₆]?",
            listOf("+1", "+2", "+3", "+4"), 1,
            "4(+1) + x + 6(-1) = 0 ⇒ x = +2."),
        QuizQuestion("chem_coord_2", "Chemistry", "chem_coord", "Coordination Compounds", "Ligands", "Medium",
            "Ethylenediamine (en) acts as which type of ligand?",
            listOf("Monodentate", "Bidentate", "Tridentate", "Hexadentate"), 1,
            "Ethylenediamine coordinates through two nitrogen donor atoms, making it a bidentate chelating ligand."),
        QuizQuestion("chem_coord_3", "Chemistry", "chem_coord", "Coordination Compounds", "Coordination Number", "Medium",
            "The coordination number of Cobalt in [Co(en)₂Cl₂]⁺ is:",
            listOf("2", "4", "6", "8"), 2,
            "Two bidentate 'en' ligands (2×2 = 4) plus two monodentate Cl⁻ (2) give coordination number 6."),

        QuizQuestion("chem_aldehydes_1", "Chemistry", "chem_aldehydes", "Aldehydes, Ketones and Carboxylic Acids", "Identification Tests", "Easy",
            "Which reagent gives a silver mirror test with aldehydes but NOT with ketones?",
            listOf("Lucas reagent", "Tollens' reagent", "Grignard reagent", "Baeyer's reagent"), 1,
            "Ammoniacal AgNO₃ (Tollens' reagent) oxidizes aldehydes to carboxylate ions, depositing metallic Ag."),
        QuizQuestion("chem_aldehydes_2", "Chemistry", "chem_aldehydes", "Aldehydes, Ketones and Carboxylic Acids", "Named Reactions", "Medium",
            "Cannizzaro reaction is undergone by aldehydes that:",
            listOf("Have an α-hydrogen", "Lack an α-hydrogen", "Are aromatic ketones", "Contain a nitro group only"), 1,
            "Aldehydes without α-H (like HCHO, C₆H₅CHO) undergo disproportionation in concentrated alkali."),
        QuizQuestion("chem_aldehydes_3", "Chemistry", "chem_aldehydes", "Aldehydes, Ketones and Carboxylic Acids", "Acidity", "Hard",
            "Which of the following carboxylic acids is the strongest acid?",
            listOf("CH₃COOH", "ClCH₂COOH", "Cl₂CHCOOH", "Cl₃CCOOH"), 3,
            "Three electron-withdrawing -Cl atoms strongly stabilize the carboxylate anion via the -I effect."),

        // ---------------- MATHEMATICS ----------------
        QuizQuestion("math_sets_1", "Mathematics", "math_sets", "Sets", "Cardinality", "Easy",
            "If a finite set A has 4 elements, how many total subsets does A have?",
            listOf("8", "12", "16", "24"), 2,
            "A set of n elements has 2ⁿ subsets. For n = 4, 2⁴ = 16.", "|P(A)| = 2ⁿ"),
        QuizQuestion("math_sets_2", "Mathematics", "math_sets", "Sets", "Union & Intersection", "Easy",
            "If n(A) = 20, n(B) = 30, and n(A ∩ B) = 10, what is n(A ∪ B)?",
            listOf("40", "50", "60", "30"), 0,
            "n(A ∪ B) = n(A) + n(B) - n(A ∩ B) = 20 + 30 - 10 = 40.", "n(A∪B) = n(A)+n(B)-n(A∩B)"),
        QuizQuestion("math_sets_3", "Mathematics", "math_sets", "Sets", "De Morgan's Law", "Medium",
            "According to De Morgan's law, (A ∪ B)' equals:",
            listOf("A' ∪ B'", "A' ∩ B'", "A ∩ B", "A - B"), 1,
            "The complement of a union is the intersection of the complements."),

        QuizQuestion("math_trig_1", "Mathematics", "math_trig", "Trigonometric Functions", "Identities", "Easy",
            "The value of sin²(35°) + cos²(35°) is:",
            listOf("0", "1/2", "1", "√3/2"), 2,
            "By the fundamental Pythagorean identity, sin²θ + cos²θ = 1 for all real θ.", "sin²θ + cos²θ = 1"),
        QuizQuestion("math_trig_2", "Mathematics", "math_trig", "Trigonometric Functions", "Radians", "Easy",
            "Convert 150° into radians:",
            listOf("2π/3", "5π/6", "3π/4", "7π/6"), 1,
            "150° × π/180° = 5π/6 rad."),
        QuizQuestion("math_trig_3", "Mathematics", "math_trig", "Trigonometric Functions", "Double Angle", "Medium",
            "If sin(θ) = 3/5 and θ is in Quadrant I, what is sin(2θ)?",
            listOf("12/25", "24/25", "7/25", "16/25"), 1,
            "cos(θ) = 4/5, so sin(2θ) = 2 sinθ cosθ = 2(3/5)(4/5) = 24/25.", "sin(2θ) = 2sinθcosθ"),

        QuizQuestion("math_matrices_1", "Mathematics", "math_matrices", "Matrices", "Symmetric Matrices", "Easy",
            "A square matrix A is called skew-symmetric if:",
            listOf("Aᵀ = A", "Aᵀ = -A", "A² = I", "det(A) = 1"), 1,
            "Skew-symmetric matrices satisfy Aᵀ = -A, and all diagonal elements are zero."),
        QuizQuestion("math_matrices_2", "Mathematics", "math_matrices", "Matrices", "Matrix Order", "Easy",
            "If matrix A is of order 2 × 3 and B is of order 3 × 4, what is the order of AB?",
            listOf("2 × 4", "3 × 3", "4 × 2", "Not defined"), 0,
            "Product of (m × n) and (n × p) matrices has order (m × p) = 2 × 4."),
        QuizQuestion("math_matrices_3", "Mathematics", "math_matrices", "Matrices", "Transpose", "Medium",
            "For conformable matrices A and B, (AB)ᵀ equals:",
            listOf("AᵀBᵀ", "BᵀAᵀ", "ABᵀ", "BAᵀ"), 1,
            "The transpose of a product reverses the order of multiplication: (AB)ᵀ = BᵀAᵀ."),

        QuizQuestion("math_det_1", "Mathematics", "math_det", "Determinants", "2x2 Determinant", "Easy",
            "What is the value of the determinant | 3  4 ; 2  5 |?",
            listOf("7", "15", "8", "23"), 0,
            "det = (3×5) - (4×2) = 15 - 8 = 7.", "ad - bc"),
        QuizQuestion("math_det_2", "Mathematics", "math_det", "Determinants", "Scaling Property", "Medium",
            "If A is a square matrix of order 3 × 3 and |A| = 5, what is |2A|?",
            listOf("10", "25", "40", "125"), 2,
            "For an n × n matrix, |kA| = kⁿ|A|. Thus |2A| = 2³ × 5 = 40.", "|kA| = kⁿ|A|"),
        QuizQuestion("math_det_3", "Mathematics", "math_det", "Determinants", "Singular Matrix", "Easy",
            "A square matrix A has a multiplicative inverse A⁻¹ if and only if:",
            listOf("det(A) = 0", "det(A) ≠ 0", "A is symmetric", "Trace(A) = 0"), 1,
            "Only non-singular matrices (|A| ≠ 0) are invertible."),

        QuizQuestion("math_diff_1", "Mathematics", "math_diff", "Continuity and Differentiability", "Derivatives", "Easy",
            "What is d/dx (e³ˣ)?",
            listOf("e³ˣ", "3e³ˣ", "3x·e³ˣ⁻¹", "e³ˣ/3"), 1,
            "By chain rule, d/dx(e³ˣ) = e³ˣ · d/dx(3x) = 3e³ˣ."),
        QuizQuestion("math_diff_2", "Mathematics", "math_diff", "Continuity and Differentiability", "Chain Rule", "Medium",
            "The derivative of sin(x²) with respect to x is:",
            listOf("cos(x²)", "2x cos(x²)", "2x sin(x²)", "-2x cos(x²)"), 1,
            "By chain rule: cos(x²) · d/dx(x²) = 2x cos(x²)."),
        QuizQuestion("math_diff_3", "Mathematics", "math_diff", "Continuity and Differentiability", "Logarithmic", "Medium",
            "If y = logₑ(sin x), then dy/dx is:",
            listOf("tan x", "cot x", "sec x", "-cot x"), 1,
            "dy/dx = (1/sin x) · cos x = cot x."),

        QuizQuestion("math_integrals_1", "Mathematics", "math_integrals", "Integrals", "Definite Integral", "Easy",
            "Evaluate ∫₀¹ 3x² dx:",
            listOf("0", "1", "2", "3"), 1,
            "∫ 3x² dx = x³. Evaluating from 0 to 1 gives 1³ - 0³ = 1."),
        QuizQuestion("math_integrals_2", "Mathematics", "math_integrals", "Integrals", "Odd Functions", "Medium",
            "What is the value of ∫₋₂² x³ dx?",
            listOf("0", "4", "8", "16"), 0,
            "Since f(x) = x³ is an odd function (f(-x) = -f(x)), its integral over symmetric limits [-a, a] is 0."),
        QuizQuestion("math_integrals_3", "Mathematics", "math_integrals", "Integrals", "Standard Integrals", "Hard",
            "What is ∫ dx / (1 + x²)?",
            listOf("log|1+x²| + C", "tan⁻¹(x) + C", "sin⁻¹(x) + C", "sec⁻¹(x) + C"), 1,
            "The standard antiderivative of 1/(1 + x²) is tan⁻¹(x) + C."),

        QuizQuestion("math_vectors_1", "Mathematics", "math_vectors", "Vector Algebra", "Orthogonality", "Easy",
            "If two non-zero vectors a and b are perpendicular, then:",
            listOf("a × b = 0", "a · b = 0", "|a| = |b|", "a + b = 0"), 1,
            "a · b = |a||b|cos(90°) = 0."),
        QuizQuestion("math_vectors_2", "Mathematics", "math_vectors", "Vector Algebra", "Magnitude", "Easy",
            "Find the magnitude of vector a = 3î - 4ĵ + 12k̂:",
            listOf("11", "13", "15", "19"), 1,
            "|a| = √(3² + (-4)² + 12²) = √(9 + 16 + 144) = √169 = 13.", "|a| = √(x²+y²+z²)"),
        QuizQuestion("math_vectors_3", "Mathematics", "math_vectors", "Vector Algebra", "Cross Product", "Medium",
            "The value of î · (ĵ × k̂) + ĵ · (k̂ × î) + k̂ · (î × ĵ) is:",
            listOf("0", "1", "2", "3"), 3,
            "Each cyclic scalar triple product equals 1, so 1 + 1 + 1 = 3."),

        QuizQuestion("math_prob_1", "Mathematics", "math_prob", "Probability", "Basic Probability", "Easy",
            "A fair die is rolled once. What is the probability of getting a prime number?",
            listOf("1/6", "1/3", "1/2", "2/3"), 2,
            "Prime faces are {2, 3, 5}. P = 3/6 = 1/2."),
        QuizQuestion("math_prob_2", "Mathematics", "math_prob", "Probability", "Conditional Probability", "Medium",
            "If P(A) = 0.4, P(B) = 0.5, and A and B are independent, what is P(A ∩ B)?",
            listOf("0.1", "0.2", "0.45", "0.9"), 1,
            "For independent events, P(A ∩ B) = P(A) × P(B) = 0.4 × 0.5 = 0.2.", "P(A∩B) = P(A)·P(B)"),
        QuizQuestion("math_prob_3", "Mathematics", "math_prob", "Probability", "Complement", "Easy",
            "If the probability of an event E occurring is 0.72, what is P(not E)?",
            listOf("0.18", "0.28", "0.38", "0.72"), 1,
            "P(E') = 1 - P(E) = 1 - 0.72 = 0.28."),

        // ---------------- BIOLOGY ----------------
        QuizQuestion("bio_cell_1", "Biology", "bio_cell", "Cell Structure", "Organelles", "Easy",
            "Which cell organelle is known as the powerhouse of the cell for ATP synthesis?",
            listOf("Ribosome", "Golgi apparatus", "Mitochondrion", "Lysosome"), 2,
            "Mitochondria generate most of the cell's ATP via aerobic oxidative phosphorylation."),
        QuizQuestion("bio_cell_2", "Biology", "bio_cell", "Cell Structure", "Membrane Model", "Medium",
            "The Fluid Mosaic Model of the plasma membrane was proposed by:",
            listOf("Watson and Crick", "Singer and Nicolson", "Schleiden and Schwann", "Robert Hooke"), 1,
            "Singer and Nicolson (1972) described membranes as proteins floating in a fluid phospholipid bilayer."),
        QuizQuestion("bio_cell_3", "Biology", "bio_cell", "Cell Structure", "Ribosomes", "Easy",
            "Prokaryotic cells contain which type of ribosomes?",
            listOf("80S", "70S", "60S", "50S only"), 1,
            "Prokaryotes contain 70S ribosomes (composed of 50S and 30S subunits)."),

        QuizQuestion("bio_plant_1", "Biology", "bio_plant", "Plant Physiology", "Photosynthesis", "Easy",
            "During photosynthesis, oxygen gas is released from:",
            listOf("CO₂", "H₂O", "Glucose", "Chlorophyll"), 1,
            "Photolysis of water in Photosystem II splits H₂O molecules to release O₂."),
        QuizQuestion("bio_plant_2", "Biology", "bio_plant", "Plant Physiology", "Phytohormones", "Medium",
            "Which plant hormone promotes ripening of fruits?",
            listOf("Auxin", "Gibberellin", "Ethylene", "Cytokinin"), 2,
            "Ethylene is a gaseous plant hormone responsible for fruit ripening and abscission."),
        QuizQuestion("bio_plant_3", "Biology", "bio_plant", "Plant Physiology", "C4 Pathway", "Hard",
            "Kranz anatomy is a characteristic leaf structure of:",
            listOf("C3 plants", "C4 plants", "Bryophytes", "Algae"), 1,
            "C4 plants like maize and sugarcane have thick-walled bundle sheath cells arranged in Kranz anatomy."),

        QuizQuestion("bio_human_1", "Biology", "bio_human", "Human Physiology", "Circulation", "Easy",
            "Which node acts as the natural pacemaker of the human heart?",
            listOf("AV node", "SA node", "Bundle of His", "Purkinje fibers"), 1,
            "The sinoatrial (SA) node in the right atrium initiates cardiac action potentials (~70-75/min)."),
        QuizQuestion("bio_human_2", "Biology", "bio_human", "Human Physiology", "Excretion", "Easy",
            "The functional filtration unit of the human kidney is the:",
            listOf("Neuron", "Nephron", "Alveolus", "Hepatocyte"), 1,
            "Each human kidney has roughly one million nephrons performing filtration and reabsorption."),
        QuizQuestion("bio_human_3", "Biology", "bio_human", "Human Physiology", "Respiration", "Medium",
            "Most carbon dioxide in human blood is transported as:",
            listOf("Carbaminohemoglobin", "Dissolved CO₂", "Bicarbonate ions (HCO₃⁻)", "Carbon monoxide"), 2,
            "About 70% of CO₂ is carried as bicarbonate ions formed via carbonic anhydrase."),

        QuizQuestion("bio_repro_1", "Biology", "bio_repro", "Reproduction", "Pollination", "Easy",
            "Double fertilization is a unique feature of:",
            listOf("Gymnosperms", "Angiosperms", "Ferns", "Mosses"), 1,
            "In flowering plants (angiosperms), syngamy forms the zygote and triple fusion forms the endosperm."),
        QuizQuestion("bio_repro_2", "Biology", "bio_repro", "Reproduction", "Human Reproduction", "Medium",
            "Ovulation is triggered by a rapid surge of which hormone?",
            listOf("Progesterone", "Luteinizing Hormone (LH)", "Oxytocin", "Testosterone"), 1,
            "The mid-cycle LH surge ruptures the Graafian follicle to release the secondary oocyte."),

        QuizQuestion("bio_genetics_1", "Biology", "bio_genetics", "Genetics", "Mendelian Ratios", "Easy",
            "The phenotypic ratio of a Mendelian monohybrid cross in the F₂ generation is:",
            listOf("1 : 2 : 1", "3 : 1", "9 : 3 : 3 : 1", "2 : 1"), 1,
            "Monohybrid cross yields 3 dominant : 1 recessive phenotypically (and 1:2:1 genotypically)."),
        QuizQuestion("bio_genetics_2", "Biology", "bio_genetics", "Genetics", "Molecular Biology", "Medium",
            "Which enzyme synthesizes the new DNA strand during replication in the 5' → 3' direction?",
            listOf("RNA helicase", "DNA-dependent DNA polymerase", "DNA ligase", "Restriction endonuclease"), 1,
            "DNA polymerase catalyzes addition of dNTPs at the 3'-OH end of the growing strand."),
        QuizQuestion("bio_genetics_3", "Biology", "bio_genetics", "Genetics", "Transcription", "Hard",
            "In DNA, Adenine pairs with Thymine via:",
            listOf("Two hydrogen bonds", "Three hydrogen bonds", "Covalent peptide bonds", "Ionic bonds"), 0,
            "A=T has 2 hydrogen bonds, while G≡C has 3 hydrogen bonds."),

        QuizQuestion("bio_biotech_1", "Biology", "bio_biotech", "Biotechnology", "PCR", "Easy",
            "Which thermostable enzyme is essential for Polymerase Chain Reaction (PCR)?",
            listOf("EcoRI", "Taq polymerase", "DNA ligase", "Invertase"), 1,
            "Taq polymerase from Thermus aquaticus withstands high denaturation temperatures (~94°C)."),
        QuizQuestion("bio_biotech_2", "Biology", "bio_biotech", "Biotechnology", "Enzymes", "Medium",
            "Restriction endonucleases are commonly referred to as:",
            listOf("Molecular glue", "Molecular scissors", "Energy carriers", "Translators"), 1,
            "Restriction enzymes cut DNA at specific palindromic recognition sequences."),

        QuizQuestion("bio_ecology_1", "Biology", "bio_ecology", "Ecology", "Energy Flow", "Easy",
            "According to Lindeman's 10% law, how much energy passes from one trophic level to the next?",
            listOf("1%", "10%", "50%", "90%"), 1,
            "Roughly 10% of energy is stored as biomass at the next trophic level; the rest dissipates as heat."),
        QuizQuestion("bio_ecology_2", "Biology", "bio_ecology", "Ecology", "Biodiversity", "Medium",
            "Which of the following is an example of in-situ biodiversity conservation?",
            listOf("Botanical garden", "Seed bank", "National park", "Zoological park"), 2,
            "National parks conserve species within their natural ecosystems (in-situ).")
    )

    @Volatile
    private var publishedRemoteQuestions: List<QuizQuestion> = emptyList()

    private val combinedQuestions: List<QuizQuestion>
        get() = if (publishedRemoteQuestions.isEmpty()) allQuestions else allQuestions + publishedRemoteQuestions

    fun updatePublishedQuestions(records: List<com.example.model.AdminQuestionRecord>) {
        publishedRemoteQuestions = records.mapNotNull { rec ->
            if (rec.publicationStatus != "PUBLISHED" || rec.questionText.isBlank()) return@mapNotNull null
            val validOpts = rec.options.map { it.trim() }.filter { it.isNotBlank() }
            if (validOpts.size < 2) return@mapNotNull null
            val ansIdx = when (rec.correctAnswer.trim().uppercase().removePrefix("(").removeSuffix(")")) {
                "A", "1" -> 0
                "B", "2" -> 1
                "C", "3" -> 2
                "D", "4" -> 3
                else -> validOpts.indexOfFirst { it.equals(rec.correctAnswer.trim(), ignoreCase = true) }
                    .takeIf { it >= 0 } ?: 0
            }.coerceIn(0, validOpts.lastIndex)
            val matchedChapter = subjects.flatMap { it.chapters }.firstOrNull {
                it.subjectId.equals(rec.subject, ignoreCase = true) &&
                    it.title.equals(rec.chapter, ignoreCase = true)
            }
            val chapId = matchedChapter?.id
                ?: "remote_${rec.subject.lowercase()}_${rec.chapter.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')}"
            val diffLabel = rec.difficulty.lowercase().replaceFirstChar { it.uppercase() }
                .takeIf { it in listOf("Easy", "Medium", "Hard") } ?: "Medium"
            QuizQuestion(
                id = "fb_${rec.id.ifBlank { rec.questionText.hashCode().toString() }}",
                subjectId = rec.subject.ifBlank { "Physics" },
                chapterId = chapId,
                chapterTitle = matchedChapter?.title ?: rec.chapter.ifBlank { "General" },
                topic = rec.topic.ifBlank { rec.chapter.ifBlank { "General" } },
                difficulty = diffLabel,
                text = rec.questionText.trim(),
                options = validOpts,
                correctAnswerIndex = ansIdx,
                explanation = rec.explanation.ifBlank { "Verified StudyArena question." },
                formula = rec.formula
            )
        }
    }

    fun subjectById(id: String): SubjectInfo =
        subjects.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: subjects.first()

    fun questionsForChapter(chapterId: String, difficulty: String = "Mixed"): List<QuizQuestion> {
        val byChapter = combinedQuestions.filter { it.chapterId == chapterId }
        val filtered = if (difficulty.equals("Mixed", ignoreCase = true)) byChapter
        else byChapter.filter { it.difficulty.equals(difficulty, ignoreCase = true) }
        return if (filtered.isNotEmpty()) filtered else byChapter
    }

    fun questionsForSubject(subjectId: String, count: Int = 5, difficulty: String = "Mixed"): List<QuizQuestion> {
        val bySubject = combinedQuestions.filter { it.subjectId.equals(subjectId, ignoreCase = true) }
        val filtered = if (difficulty.equals("Mixed", ignoreCase = true)) bySubject
        else bySubject.filter { it.difficulty.equals(difficulty, ignoreCase = true) }
        val pool = if (filtered.size >= count) filtered else bySubject
        return pool.shuffled().take(count.coerceAtMost(pool.size))
    }

    fun questionsForTopic(topicName: String, subjectId: String? = null): List<QuizQuestion> {
        val exact = combinedQuestions.filter { it.topic.equals(topicName, ignoreCase = true) }
        if (exact.size >= 3) return exact
        val subjectFallback = if (subjectId != null) {
            combinedQuestions.filter { it.subjectId.equals(subjectId, ignoreCase = true) && it.id !in exact.map { q -> q.id } }
        } else emptyList()
        return (exact + subjectFallback).take(5)
    }

    fun questionCountForChapter(chapterId: String): Int =
        combinedQuestions.count { it.chapterId == chapterId }

    fun chapterById(chapterId: String): ChapterInfo? =
        subjects.flatMap { it.chapters }.firstOrNull { it.id == chapterId }
}
