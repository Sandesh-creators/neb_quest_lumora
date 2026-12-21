-- ==============================================================================
-- Lumora — Seed Data (subjects, starter lessons, study materials, 109 questions)
-- Run AFTER schema.sql, rls_policies.sql and storage.sql.
-- Requires the pgcrypto extension (enabled by default on Supabase).
-- Safe to re-run: uses deterministic UUIDs with ON CONFLICT ... DO UPDATE.
-- ==============================================================================

-- ------------------------------------------------------------------ subjects ---
insert into public.subjects (id, slug, name, color_hex, description, is_active) values
  ('a0000000-0000-4000-8000-000000000001', 'physics', 'Physics', '#3B82F6', 'Mechanics, heat, waves, electricity & modern physics for NEB Grade 11–12.', true),
  ('a0000000-0000-4000-8000-000000000002', 'mathematics', 'Mathematics', '#8B5CF6', 'Algebra, calculus, vectors & analytic geometry for NEB Grade 11–12.', true),
  ('a0000000-0000-4000-8000-000000000003', 'chemistry', 'Chemistry', '#10B981', 'Physical, organic & inorganic chemistry for NEB Grade 11–12.', true),
  ('a0000000-0000-4000-8000-000000000004', 'biology', 'Biology', '#F59E0B', 'Cell biology, genetics, physiology & ecology for NEB Grade 11–12.', true)
on conflict (id) do update set slug = excluded.slug, name = excluded.name, color_hex = excluded.color_hex, description = excluded.description, is_active = true;

-- ------------------------------------------------------------------- lessons ---
insert into public.lessons (id, subject_id, chapter_title, summary, content_markdown, key_concepts, examples, estimated_minutes, difficulty, order_index, is_published) values (
  'b0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000001', 'Heat And Thermodynamics', 'Thermal expansion, specific heat capacity, first & second laws of thermodynamics, and heat engines.', '# Heat And Thermodynamics

**Heat** is energy in transit due to a temperature difference. **Temperature** measures the average kinetic energy of particles in a body.

## 1. Thermal Expansion
When a solid is heated, its dimensions increase:
- Linear expansion: ΔL = L₀ α ΔT
- Area expansion: ΔA = A₀ β ΔT, where β = 2α
- Volume expansion: ΔV = V₀ γ ΔT, where γ = 3α

## 2. Heat Capacity & Specific Heat
The heat needed to raise temperature is Q = m c ΔT.
- **Specific heat capacity (c)** is the heat required to raise 1 kg of a substance by 1 K.
- Water has a high specific heat (4200 J/kg·K), so it resists temperature change and moderates climate.
- **Latent heat** is absorbed or released during a phase change at constant temperature: Q = mL.

## 3. First Law of Thermodynamics
Energy is conserved: ΔU = Q − W, where ΔU is change in internal energy, Q is heat added to the system, and W is work done by the system.
- In an **isothermal** process, temperature is constant (ΔU = 0 for an ideal gas), so Q = W.
- In an **adiabatic** process, no heat is exchanged (Q = 0), so ΔU = −W.
- In an **isochoric** process, volume is constant (W = 0), so ΔU = Q.

## 4. Second Law & Heat Engines
Heat spontaneously flows from a hotter body to a colder body; entropy of an isolated system never decreases.
- Efficiency of a heat engine: η = W/Q₁ = 1 − Q₂/Q₁.
- Carnot efficiency (maximum possible): η = 1 − T₂/T₁, with temperatures in kelvin.

## Key Ideas for NEB
1. Convert all temperatures to kelvin for gas laws and Carnot efficiency.
2. Ideal gas equation: PV = nRT.
3. Work done by a gas at constant pressure: W = PΔV.
4. Real engines are always less efficient than the Carnot engine because of friction and heat loss.',
  '["Thermal expansion: ΔL = L₀αΔT", "Q = mcΔT and Q = mL", "First law: ΔU = Q − W", "Carnot efficiency: η = 1 − T₂/T₁"]'::jsonb, '["A 2 kg iron block (c = 450 J/kg·K) heated by 30 K absorbs Q = 2 × 450 × 30 = 27,000 J.", "A Carnot engine between 500 K and 300 K has η = 1 − 300/500 = 40%."]'::jsonb, 25, 'intermediate', 0, true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, chapter_title = excluded.chapter_title, summary = excluded.summary,
  content_markdown = excluded.content_markdown, key_concepts = excluded.key_concepts, examples = excluded.examples,
  estimated_minutes = excluded.estimated_minutes, difficulty = excluded.difficulty, order_index = excluded.order_index,
  is_published = excluded.is_published, updated_at = now();

insert into public.lessons (id, subject_id, chapter_title, summary, content_markdown, key_concepts, examples, estimated_minutes, difficulty, order_index, is_published) values (
  'b0000000-0000-4000-8000-000000000002', 'a0000000-0000-4000-8000-000000000002', 'Calculus', 'Limits, derivatives, rules of differentiation, integration and definite integrals.', '# Calculus

Calculus studies change and accumulation. **Differential calculus** measures instantaneous rates of change; **integral calculus** measures area and total accumulation.

## 1. Limits & Continuity
The limit lim(x→a) f(x) describes the value f(x) approaches as x approaches a. A function is continuous at a if the limit exists and equals f(a).

## 2. Derivatives
The derivative is the slope of the tangent: f′(x) = lim(h→0) [f(x+h) − f(x)] / h.
- Power rule: d/dx (xⁿ) = n xⁿ⁻¹
- Product rule: (uv)′ = u′v + uv′
- Quotient rule: (u/v)′ = (u′v − uv′)/v²
- Chain rule: d/dx f(g(x)) = f′(g(x)) · g′(x)
- Standard results: d/dx(sin x) = cos x, d/dx(cos x) = −sin x, d/dx(eˣ) = eˣ, d/dx(ln x) = 1/x

## 3. Applications of Derivatives
- The derivative gives velocity when position is a function of time, and acceleration when velocity is.
- A function has a local maximum or minimum where f′(x) = 0 (stationary point) and f′ changes sign.
- The second derivative f″(x) tells concavity: f″ > 0 is concave up (local minimum), f″ < 0 is concave down (local maximum).

## 4. Integration
Indefinite integration is the reverse of differentiation: ∫xⁿ dx = xⁿ⁺¹/(n+1) + C for n ≠ −1.
- The definite integral ∫ₐᵇ f(x) dx equals the signed area under the curve between a and b.
- Fundamental theorem: ∫ₐᵇ f(x) dx = F(b) − F(a), where F′ = f.
- Common results: ∫sin x dx = −cos x + C, ∫cos x dx = sin x + C, ∫eˣ dx = eˣ + C.

## Key Ideas for NEB
1. Always check for chain rule when the inside of a function is not just x.
2. Use the product/quotient rules carefully and simplify before substituting.
3. For definite integrals, evaluate F(b) − F(a) and watch signs.',
  '["Power rule: d/dx xⁿ = n xⁿ⁻¹", "Product, quotient & chain rules", "Stationary points where f′(x) = 0", "Definite integral: F(b) − F(a)"]'::jsonb, '["d/dx (3x² + 5x − 2) = 6x + 5.", "∫₀² (2x + 1) dx = [x² + x]₀² = 6."]'::jsonb, 25, 'intermediate', 0, true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, chapter_title = excluded.chapter_title, summary = excluded.summary,
  content_markdown = excluded.content_markdown, key_concepts = excluded.key_concepts, examples = excluded.examples,
  estimated_minutes = excluded.estimated_minutes, difficulty = excluded.difficulty, order_index = excluded.order_index,
  is_published = excluded.is_published, updated_at = now();

insert into public.lessons (id, subject_id, chapter_title, summary, content_markdown, key_concepts, examples, estimated_minutes, difficulty, order_index, is_published) values (
  'b0000000-0000-4000-8000-000000000003', 'a0000000-0000-4000-8000-000000000003', 'Benzene Reactions', 'Aromaticity of benzene, electrophilic substitution (nitration, halogenation, alkylation) and addition reactions.', '# Benzene Reactions

Benzene (C₆H₆) is a planar, cyclic aromatic hydrocarbon with six delocalised π electrons in alternating double bonds. Its extra stability (resonance energy) makes it prefer **electrophilic aromatic substitution** over addition.

## 1. Aromaticity
Benzene obeys Hückel''s rule: it is cyclic, planar, fully conjugated, and has (4n + 2) π electrons with n = 1 → 6 π electrons. All C–C bonds are equal in length (139 pm), intermediate between single and double bonds.

## 2. Electrophilic Substitution Reactions
In each case an electrophile replaces a hydrogen atom on the ring:
- **Nitration**: benzene + conc. HNO₃ + conc. H₂SO₄ at 50–55 °C → nitrobenzene + H₂O. The electrophile is NO₂⁺.
- **Halogenation**: benzene + Cl₂ (or Br₂) in presence of anhydrous FeCl₃ (or AlCl₃) → chlorobenzene (bromobenzene) + HCl. The electrophile is Cl⁺/Br⁺.
- **Sulphonation**: benzene + conc. H₂SO₄ (fuming) → benzenesulphonic acid + H₂O.
- **Friedel–Crafts alkylation**: benzene + CH₃Cl in presence of anhydrous AlCl₃ → toluene + HCl.
- **Friedel–Crafts acylation**: benzene + CH₃COCl / AlCl₃ → acetophenone + HCl.

## 3. Addition Reactions
Because of aromatic stability, addition is difficult:
- Hydrogenation: benzene + 3H₂ with Ni catalyst at 150–200 °C → cyclohexane.
- Chlorination under UV light: benzene + 3Cl₂ → benzene hexachloride (gammexane).
- Ozonolysis and combustion (in excess oxygen → CO₂ + H₂O) also break the aromatic ring.

## 4. Mechanism (Electrophilic Substitution)
1. The π-electron cloud attacks the electrophile E⁺, forming a carbocation intermediate (arenium ion / σ-complex).
2. A base removes the proton from the carbon bearing both H and E.
3. Aromaticity is restored. The arenium ion is stabilised by resonance, which explains why the ring resists addition.

## Key Ideas for NEB
- Benzene undergoes substitution, not addition, under normal conditions because substitution preserves aromaticity.
- Groups like –NO₂ deactivate and direct meta; –CH₃, –OH, –NH₂ activate and direct ortho/para.',
  '["Hückel rule: 4n + 2 π electrons (benzene n = 1)", "Nitration electrophile: NO₂⁺", "Halogenation requires Lewis acid FeCl₃/AlCl₃", "Addition gives cyclohexane (Ni, 150–200 °C)"]'::jsonb, '["C₆H₆ + HNO₃ → C₆H₅NO₂ + H₂O (conc. H₂SO₄, 50–55 °C).", "C₆H₆ + CH₃Cl → C₆H₅CH₃ + HCl (anhydrous AlCl₃)."]'::jsonb, 25, 'intermediate', 0, true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, chapter_title = excluded.chapter_title, summary = excluded.summary,
  content_markdown = excluded.content_markdown, key_concepts = excluded.key_concepts, examples = excluded.examples,
  estimated_minutes = excluded.estimated_minutes, difficulty = excluded.difficulty, order_index = excluded.order_index,
  is_published = excluded.is_published, updated_at = now();

insert into public.lessons (id, subject_id, chapter_title, summary, content_markdown, key_concepts, examples, estimated_minutes, difficulty, order_index, is_published) values (
  'b0000000-0000-4000-8000-000000000004', 'a0000000-0000-4000-8000-000000000004', 'Cell', 'Cell theory, prokaryotic vs eukaryotic cells, organelles and transport across membranes.', '# Cell — Structure & Function

The **cell** is the basic structural and functional unit of life. All living organisms are made of one or more cells (cell theory: Schleiden & Schwann, extended by Virchow — all cells arise from pre-existing cells).

## 1. Prokaryotic vs Eukaryotic Cells
- **Prokaryotic cells** (bacteria, cyanobacteria) lack a membrane-bound nucleus and membrane-bound organelles. Their DNA lies in the **nucleoid** region; they have 70S ribosomes and a peptidoglycan cell wall.
- **Eukaryotic cells** (plants, animals, fungi, protists) have a true nucleus bounded by a nuclear envelope, 80S ribosomes, and membrane-bound organelles such as mitochondria, ER and Golgi bodies.

## 2. Main Organelles
- **Plasma membrane**: selectively permeable phospholipid bilayer with proteins; controls entry and exit.
- **Nucleus**: stores DNA and directs protein synthesis through mRNA.
- **Mitochondria**: site of aerobic respiration and ATP production ("powerhouse").
- **Ribosomes**: site of protein synthesis.
- **Endoplasmic reticulum**: rough ER synthesises proteins; smooth ER synthesises lipids and detoxifies.
- **Golgi apparatus**: modifies, sorts and packages proteins for secretion.
- **Lysosomes**: contain hydrolytic enzymes for intracellular digestion.
- **Chloroplasts** (plant cells): site of photosynthesis containing chlorophyll.
- **Vacuole** (plant cells): large central vacuole maintains turgor pressure.

## 3. Transport Across the Membrane
- **Passive transport** (no ATP): simple diffusion (O₂, CO₂), facilitated diffusion (glucose via carrier proteins), osmosis (movement of water across a semipermeable membrane from high to low water potential).
- **Active transport** (uses ATP): Na⁺/K⁺ pump moves ions against their concentration gradient.
- **Endocytosis/exocytosis**: bulk transport using vesicles.

## Key Ideas for NEB
1. Prokaryotes lack a membrane-bound nucleus and mitochondria; their genetic material lies in the nucleoid.
2. Mitochondria and chloroplasts have their own DNA and ribosomes (semi-autonomous organelles).
3. Osmosis is the diffusion of water through a selectively permeable membrane.
4. ATP is the universal energy currency produced mainly in mitochondria.',
  '["Cell theory: all living things are made of cells; cells come from pre-existing cells", "Prokaryotes lack a membrane-bound nucleus", "Mitochondria: ATP production via aerobic respiration", "Osmosis: water moves from higher to lower water potential"]'::jsonb, '["Red blood cells swell and burst in hypotonic solution due to osmosis.", "The Na⁺/K⁺ pump uses ATP to move 3 Na⁺ out and 2 K⁺ into the cell."]'::jsonb, 20, 'beginner', 0, true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, chapter_title = excluded.chapter_title, summary = excluded.summary,
  content_markdown = excluded.content_markdown, key_concepts = excluded.key_concepts, examples = excluded.examples,
  estimated_minutes = excluded.estimated_minutes, difficulty = excluded.difficulty, order_index = excluded.order_index,
  is_published = excluded.is_published, updated_at = now();

-- ----------------------------------------------------------- study materials ---
insert into public.study_materials (id, lesson_id, subject_id, title, material_type, note_text, is_required) values (
  'c0000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000001', 'Heat And Thermodynamics — Core Revision Notes', 'note', 'Core revision notes — Heat & Thermodynamics
• Temperature is in kelvin for all gas-law and Carnot calculations (0 °C = 273 K).
• Q = mcΔT for temperature change; Q = mL for phase change at constant temperature.
• First law: ΔU = Q − W. Work done BY the gas is positive.
• Isothermal: ΔU = 0 → Q = W. Adiabatic: Q = 0 → ΔU = −W. Isochoric: W = 0 → ΔU = Q.
• Carnot efficiency η = 1 − T₂/T₁ is the theoretical maximum; real engines lose energy to friction and exhaust.
• Practice: always list known quantities with units, convert to SI, then substitute.', true
)
on conflict (id) do update set
  lesson_id = excluded.lesson_id, subject_id = excluded.subject_id, title = excluded.title,
  material_type = excluded.material_type, note_text = excluded.note_text, is_required = excluded.is_required;

insert into public.study_materials (id, lesson_id, subject_id, title, material_type, note_text, is_required) values (
  'c0000000-0000-4000-8000-000000000002', 'b0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000001', 'Heat And Thermodynamics — Quick Practice Tip', 'note', 'Optional practice: after revising Heat And Thermodynamics, attempt the Physics Knowledge Check in Lumora and review the explanation for every wrong answer.', false
)
on conflict (id) do update set
  lesson_id = excluded.lesson_id, subject_id = excluded.subject_id, title = excluded.title,
  material_type = excluded.material_type, note_text = excluded.note_text, is_required = excluded.is_required;

insert into public.study_materials (id, lesson_id, subject_id, title, material_type, note_text, is_required) values (
  'c0000000-0000-4000-8000-000000000003', 'b0000000-0000-4000-8000-000000000002', 'a0000000-0000-4000-8000-000000000002', 'Calculus — Core Revision Notes', 'note', 'Core revision notes — Calculus
• Derivative = instantaneous rate of change = slope of tangent.
• Power rule, product rule, quotient rule, chain rule — identify which structure the expression has.
• Trig derivatives: sin → cos, cos → −sin. Exponential eˣ stays eˣ. ln x → 1/x.
• Stationary points: solve f′(x) = 0, then test concavity with f″(x).
• Integration reverses differentiation; include + C for indefinite integrals.
• Definite integral ∫ₐᵇ f(x)dx = F(b) − F(a) gives signed area.', true
)
on conflict (id) do update set
  lesson_id = excluded.lesson_id, subject_id = excluded.subject_id, title = excluded.title,
  material_type = excluded.material_type, note_text = excluded.note_text, is_required = excluded.is_required;

insert into public.study_materials (id, lesson_id, subject_id, title, material_type, note_text, is_required) values (
  'c0000000-0000-4000-8000-000000000004', 'b0000000-0000-4000-8000-000000000002', 'a0000000-0000-4000-8000-000000000002', 'Calculus — Quick Practice Tip', 'note', 'Optional practice: after revising Calculus, attempt the Mathematics Knowledge Check in Lumora and review the explanation for every wrong answer.', false
)
on conflict (id) do update set
  lesson_id = excluded.lesson_id, subject_id = excluded.subject_id, title = excluded.title,
  material_type = excluded.material_type, note_text = excluded.note_text, is_required = excluded.is_required;

insert into public.study_materials (id, lesson_id, subject_id, title, material_type, note_text, is_required) values (
  'c0000000-0000-4000-8000-000000000005', 'b0000000-0000-4000-8000-000000000003', 'a0000000-0000-4000-8000-000000000003', 'Benzene Reactions — Core Revision Notes', 'note', 'Core revision notes — Benzene Reactions
• Benzene = planar hexagonal ring, 6 delocalised π electrons, aromatic (Hückel 4n+2 with n=1).
• Electrophilic substitution mechanism: attack of E⁺ → arenium ion → loss of H⁺ → aromaticity restored.
• Nitration: HNO₃ + H₂SO₄, 50–55 °C, electrophile NO₂⁺ → nitrobenzene.
• Halogenation: Cl₂/Br₂ + anhydrous FeCl₃/AlCl₃ → halobenzene.
• Friedel–Crafts alkylation/acylation needs anhydrous AlCl₃.
• Addition only under harsh conditions: +3H₂/Ni → cyclohexane; +3Cl₂/UV → BHC.
• Substitution is favoured because it restores aromatic resonance stabilisation.', true
)
on conflict (id) do update set
  lesson_id = excluded.lesson_id, subject_id = excluded.subject_id, title = excluded.title,
  material_type = excluded.material_type, note_text = excluded.note_text, is_required = excluded.is_required;

insert into public.study_materials (id, lesson_id, subject_id, title, material_type, note_text, is_required) values (
  'c0000000-0000-4000-8000-000000000006', 'b0000000-0000-4000-8000-000000000003', 'a0000000-0000-4000-8000-000000000003', 'Benzene Reactions — Quick Practice Tip', 'note', 'Optional practice: after revising Benzene Reactions, attempt the Chemistry Knowledge Check in Lumora and review the explanation for every wrong answer.', false
)
on conflict (id) do update set
  lesson_id = excluded.lesson_id, subject_id = excluded.subject_id, title = excluded.title,
  material_type = excluded.material_type, note_text = excluded.note_text, is_required = excluded.is_required;

insert into public.study_materials (id, lesson_id, subject_id, title, material_type, note_text, is_required) values (
  'c0000000-0000-4000-8000-000000000007', 'b0000000-0000-4000-8000-000000000004', 'a0000000-0000-4000-8000-000000000004', 'Cell — Core Revision Notes', 'note', 'Core revision notes — Cell
• Cell theory: Schleiden & Schwann; Virchow added omnis cellula e cellula.
• Prokaryotic: no membrane-bound nucleus, nucleoid, 70S ribosomes, peptidoglycan wall.
• Eukaryotic: true nucleus, 80S ribosomes, membrane-bound organelles.
• Mitochondria = ATP production (aerobic respiration); ribosomes = protein synthesis; Golgi = sorting/packaging.
• Semi-autonomous organelles: mitochondria and chloroplasts contain their own DNA.
• Passive transport: diffusion & osmosis (no ATP). Active transport: pumps (uses ATP).
• Plant cells: cellulose cell wall, large central vacuole, chloroplasts. Animal cells lack these.', true
)
on conflict (id) do update set
  lesson_id = excluded.lesson_id, subject_id = excluded.subject_id, title = excluded.title,
  material_type = excluded.material_type, note_text = excluded.note_text, is_required = excluded.is_required;

insert into public.study_materials (id, lesson_id, subject_id, title, material_type, note_text, is_required) values (
  'c0000000-0000-4000-8000-000000000008', 'b0000000-0000-4000-8000-000000000004', 'a0000000-0000-4000-8000-000000000004', 'Cell — Quick Practice Tip', 'note', 'Optional practice: after revising Cell, attempt the Biology Knowledge Check in Lumora and review the explanation for every wrong answer.', false
)
on conflict (id) do update set
  lesson_id = excluded.lesson_id, subject_id = excluded.subject_id, title = excluded.title,
  material_type = excluded.material_type, note_text = excluded.note_text, is_required = excluded.is_required;

-- ---------------------------------------------------------------- questions ---
-- 109 NEB-style questions: 33 Physics, 33 Mathematics, 33 Chemistry, 10 Biology.

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Projectile & Kinematics', 'Mechanics · Projectile & Kinematics · Step-by-Step Process', 'A ball is launched horizontally from a 45 m cliff at 20 m/s (g = 10 m/s²). How long is it airborne and what is its horizontal range?', 't = √(2h/g) = √(90/10) = 3.0 s  |  R = vₓ · t = 20 × 3.0 = 60 m', 'Vertical fall time sets how long horizontal velocity vₓ = 20 m/s acts.',
  '[{"title": "1. Vertical Fall", "detail": "Initial vertical velocity v₀y = 0, so h = ½gt² → t = √(2×45/10) = 3.0 s."}, {"title": "2. Horizontal Motion", "detail": "Horizontal speed stays constant at vₓ = 20 m/s (ignoring air drag)."}, {"title": "3. Range", "detail": "R = 20 × 3.0 = 60 m."}]'::jsonb, '[{"label": "3.0 s airborne; 60 m range", "correct": true, "rationale": "Correct. t = √(2h/g) = 3.0 s and R = vₓt = 20 × 3.0 = 60 m."}, {"label": "4.5 s airborne; 90 m range", "correct": false, "rationale": "Incorrect. Uses h/g instead of √(2h/g) when finding time of flight."}, {"label": "3.0 s airborne; 45 m range", "correct": false, "rationale": "Incorrect. Confuses vertical drop height (45 m) with horizontal range (60 m)."}, {"label": "2.25 s airborne; 45 m range", "correct": false, "rationale": "Incorrect. Uses g/2 instead of g in the vertical fall equation."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000002', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Circular Motion & Banking', 'Mechanics · Circular Motion & Banking · Step-by-Step Process', 'A curve of radius r = 80 m is banked at angle θ such that tan θ = v²/(rg). If speed v increases by 1.5× on the same curve, what happens to the required tan θ for zero lateral friction?', 'tan θ₂ / tan θ₁ = (v₂ / v₁)² = (1.5)² = 2.25', 'Velocity v is squared in tan θ = v²/(rg).',
  '[{"title": "1. Banked Curve Law", "detail": "Ideal frictionless banking satisfies tan θ = v²/(rg)."}, {"title": "2. Scale Speed", "detail": "Replacing v by 1.5v squares the numerator v²."}, {"title": "3. Ratio", "detail": "tan θ scales by 1.5² = 2.25×."}]'::jsonb, '[{"label": "Increases by 2.25×", "correct": true, "rationale": "Correct. Since tan θ ∝ v², a 1.5× speed increase scales tan θ by 1.5² = 2.25."}, {"label": "Increases by 1.5×", "correct": false, "rationale": "Incorrect. Forgets that speed v appears as v² in centripetal acceleration v²/r."}, {"label": "Decreases by 1/2.25×", "correct": false, "rationale": "Incorrect. Higher speed requires a steeper bank angle, not a shallower one."}, {"label": "Remains unchanged", "correct": false, "rationale": "Incorrect. Speed directly changes the required centripetal force v²/r."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000003', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Rotational Moment of Inertia', 'Mechanics · Rotational Moment of Inertia · Step-by-Step Process', 'A solid sphere (I = 2/5 MR²) and a thin hoop (I = MR²) of equal mass M and outer radius R are released from rest at the top of the same incline without slipping. Which reaches the bottom first?', 'a = g sin φ / (1 + I/(MR²))  →  smaller I/(MR²) gives larger acceleration a', 'Compare how much mass is concentrated near the rim versus closer to the center.',
  '[{"title": "1. Rotational Inertia Ratio", "detail": "Solid sphere: I/(MR²) = 0.40; thin hoop: I/(MR²) = 1.00."}, {"title": "2. Acceleration Down Plane", "detail": "Linear acceleration is a = (g sin φ) / (1 + I/(MR²))."}, {"title": "3. Winner", "detail": "Smaller rotational share (0.40) leaves more acceleration for translation."}]'::jsonb, '[{"label": "Solid sphere", "correct": true, "rationale": "Correct. Its smaller I/(MR²) = 0.40 gives greater linear acceleration down the incline."}, {"label": "Thin hoop", "correct": false, "rationale": "Incorrect. All mass at radius R maximizes rotational inertia and slows translational acceleration."}, {"label": "Both tie regardless of radius", "correct": false, "rationale": "Incorrect. Mass distribution (I/(MR²)) affects rolling acceleration even when M and R match."}, {"label": "Neither rolls without slipping", "correct": false, "rationale": "Incorrect. Static friction provides torque for rolling without slipping on a rough incline."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000004', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Gravitation & Escape Speed', 'Mechanics · Gravitation & Escape Speed · Step-by-Step Process', 'Planet X has twice Earth''s radius (Rₓ = 2R) and 8 times Earth''s mass (Mₓ = 8M). How does its escape speed v_esc,X compare to Earth''s escape speed v_esc?', 'v_esc = √(2GM/R)  ⇒  v_esc,X / v_esc = √(8 / 2) = √4 = 2', 'Take the square root of the mass-to-radius ratio M/R.',
  '[{"title": "1. Escape Formula", "detail": "v_esc = √(2GM/R)."}, {"title": "2. Ratio of M and R", "detail": "M/R becomes (8M)/(2R) = 4(M/R)."}, {"title": "3. Square Root", "detail": "√4 = 2 times Earth''s escape speed."}]'::jsonb, '[{"label": "2× Earth''s escape speed", "correct": true, "rationale": "Correct. √((8M)/(2R)) = √4 = 2."}, {"label": "4× Earth''s escape speed", "correct": false, "rationale": "Incorrect. Takes 8/2 = 4 without applying the square root in √(2GM/R)."}, {"label": "√2× Earth''s escape speed", "correct": false, "rationale": "Incorrect. Divides mass by radius in the wrong order or miscalculates 8/2."}, {"label": "Equal to Earth''s escape speed", "correct": false, "rationale": "Incorrect. Higher M/R increases gravitational potential well depth."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000005', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Elasticity & Young''s Modulus', 'Mechanics · Elasticity & Young''s Modulus · Step-by-Step Process', 'A steel wire of length L and cross-sectional area A stretches by ΔL under tensile load F. If a second wire of the same material has length 2L and area A/2 under the same load F, what is its extension?', 'ΔL = (F · L) / (Y · A)  ⇒  ΔL₂ = (F · 2L) / (Y · A/2) = 4 ΔL', 'Longer length stretches more; thinner area stretches more for the same force.',
  '[{"title": "1. Hooke''s Law Form", "detail": "ΔL = FL/(YA) with Young''s modulus Y constant for steel."}, {"title": "2. Length & Area Changes", "detail": "Doubling L multiplies ΔL by 2; halving A multiplies ΔL by 2."}, {"title": "3. Combined Factor", "detail": "2 × 2 = 4 ΔL."}]'::jsonb, '[{"label": "4 ΔL", "correct": true, "rationale": "Correct. Both L → 2L and A → A/2 double extension, giving 2 × 2 = 4 ΔL."}, {"label": "2 ΔL", "correct": false, "rationale": "Incorrect. Accounts for length doubling but forgets area was halved."}, {"label": "ΔL", "correct": false, "rationale": "Incorrect. The two changes reinforce rather than cancel out."}, {"label": "0.25 ΔL", "correct": false, "rationale": "Incorrect. Inverts the length and area scaling."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000006', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Fluid Dynamics & Bernoulli', 'Mechanics · Fluid Dynamics & Bernoulli · Step-by-Step Process', 'In steady horizontal streamline flow of an incompressible ideal fluid, the pipe narrows so cross-sectional area drops from A₁ to A₁/4. How does flow speed change?', 'A₁v₁ = A₂v₂  ⇒  v₂ = (A₁ / (A₁/4)) v₁ = 4v₁', 'Use continuity A₁v₁ = A₂v₂ for steady incompressible flow.',
  '[{"title": "1. Continuity Equation", "detail": "Volume flow rate Av is constant along a non-branching tube."}, {"title": "2. Area Reduction", "detail": "Area shrinks by factor 1/4."}, {"title": "3. Speed Increase", "detail": "Speed rises by factor 4 to maintain constant flux."}]'::jsonb, '[{"label": "Increases to 4v₁", "correct": true, "rationale": "Correct. A₁v₁ = (A₁/4)v₂ gives v₂ = 4v₁."}, {"label": "Decreases to v₁/4", "correct": false, "rationale": "Incorrect. Narrowing a channel speeds up flow rather than slowing it down."}, {"label": "Increases to 2v₁", "correct": false, "rationale": "Incorrect. Uses √4 instead of 4 for area contraction by 1/4."}, {"label": "Stays at v₁", "correct": false, "rationale": "Incorrect. Speed must change when cross-sectional area changes."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000007', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Impulse & Momentum Conservation', 'Mechanics · Impulse & Momentum Conservation · Step-by-Step Process', 'A 0.50 kg cart moving right at 4.0 m/s collides head-on with a stationary 1.5 kg cart and sticks to it. What is their post-collision speed?', 'p_initial = 0.50 × 4.0 + 1.5 × 0 = 2.0 kg·m/s  ⇒  v_f = 2.0 / (0.50 + 1.5) = 1.0 m/s', 'Divide total momentum before impact by total combined mass after impact.',
  '[{"title": "1. Initial Momentum", "detail": "Only the 0.50 kg cart moves initially: p_i = 2.0 N·s."}, {"title": "2. Combined Mass", "detail": "Inelastic stick gives m_total = 0.50 + 1.5 = 2.0 kg."}, {"title": "3. Final Speed", "detail": "v_f = 2.0 / 2.0 = 1.0 m/s."}]'::jsonb, '[{"label": "1.0 m/s", "correct": true, "rationale": "Correct. Total momentum 2.0 kg·m/s divided by total mass 2.0 kg equals 1.0 m/s."}, {"label": "2.0 m/s", "correct": false, "rationale": "Incorrect. Divides by 1.0 kg instead of the full combined mass 2.0 kg."}, {"label": "4.0 m/s", "correct": false, "rationale": "Incorrect. Ignores the extra inertia of the 1.5 kg stationary cart."}, {"label": "0.5 m/s", "correct": false, "rationale": "Incorrect. Halves the momentum incorrectly."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000008', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Work-Energy & Friction', 'Mechanics · Work-Energy & Friction · Step-by-Step Process', 'A 10 kg block slides across a horizontal floor with coefficient of kinetic friction μ_k = 0.25 over distance d = 6.0 m (g = 10 m/s²). How much mechanical energy is dissipated as thermal energy?', 'f_k = μ_k N = 0.25 × 100 = 25 N  ⇒  E_diss = f_k · d = 25 × 6.0 = 150 J', 'Multiply kinetic friction force μ_k mg by sliding distance d.',
  '[{"title": "1. Normal Force", "detail": "On a flat floor, N = mg = 10 × 10 = 100 N."}, {"title": "2. Kinetic Friction", "detail": "f_k = μ_k N = 0.25 × 100 = 25 N."}, {"title": "3. Energy Lost", "detail": "Work against friction = 25 × 6.0 = 150 J."}]'::jsonb, '[{"label": "150 J", "correct": true, "rationale": "Correct. f_k = 25 N over 6.0 m dissipates 150 J."}, {"label": "600 J", "correct": false, "rationale": "Incorrect. Multiplies mgd (600 J) without multiplying by μ_k = 0.25."}, {"label": "25 J", "correct": false, "rationale": "Incorrect. Gives friction force (25 N) rather than work/energy (150 J)."}, {"label": "60 J", "correct": false, "rationale": "Incorrect. Uses μ_k = 0.10 instead of 0.25."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000009', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Simple Pendulum & SHM', 'Mechanics · Simple Pendulum & SHM · Step-by-Step Process', 'A simple pendulum has period T = 2.0 s on Earth. If its string length is quadrupled (L → 4L) at the same location, what is the new period?', 'T = 2π √(L/g)  ⇒  T_new = 2π √(4L/g) = 2T = 4.0 s', 'Length L is under a square root in T = 2π√(L/g).',
  '[{"title": "1. Pendulum Formula", "detail": "Period depends on √(L/g) for small angles."}, {"title": "2. Quadruple Length", "detail": "4L inside the square root gives a factor of √4 = 2."}, {"title": "3. New Period", "detail": "2 × 2.0 s = 4.0 s."}]'::jsonb, '[{"label": "4.0 s", "correct": true, "rationale": "Correct. √4 = 2 doubles the 2.0 s period to 4.0 s."}, {"label": "8.0 s", "correct": false, "rationale": "Incorrect. Multiplies by 4 instead of √4 = 2."}, {"label": "1.0 s", "correct": false, "rationale": "Incorrect. Shorter length—not longer length—reduces the period."}, {"label": "2.0 s", "correct": false, "rationale": "Incorrect. Period changes with length even when mass and amplitude are small."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000000a', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Static Equilibrium & Torque', 'Mechanics · Static Equilibrium & Torque · Step-by-Step Process', 'A uniform 10 m beam weighing 200 N is pivoted at its midpoint (5.0 m mark). A 300 N weight hangs at 2.0 m from the left end. Where on the right of the pivot must a 150 N weight hang for rotational balance?', 'τ_ccw = 300 × (5.0 − 2.0) = 900 N·m  ⇒  150 × x = 900  ⇒  x = 6.0 m right of pivot', 'Set counter-clockwise and clockwise torques about the pivot equal; the uniform beam''s weight acts right at the pivot.',
  '[{"title": "1. Beam Weight Torque", "detail": "Beam weight acts at the pivot (lever arm = 0), giving zero torque."}, {"title": "2. Left Load Torque", "detail": "300 N at 3.0 m left of pivot creates 900 N·m of torque."}, {"title": "3. Balance Distance", "detail": "150 N × x = 900 → x = 6.0 m to the right of the pivot."}]'::jsonb, '[{"label": "6.0 m right of the pivot", "correct": true, "rationale": "Correct. 300 N × 3.0 m = 150 N × 6.0 m = 900 N·m."}, {"label": "3.0 m right of the pivot", "correct": false, "rationale": "Incorrect. 150 N at 3.0 m only gives 450 N·m, half of 900 N·m."}, {"label": "2.0 m right of the pivot", "correct": false, "rationale": "Incorrect. Gives only 300 N·m of balancing torque."}, {"label": "10.0 m right of the pivot", "correct": false, "rationale": "Incorrect. Over-balances the beam with 1,500 N·m."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000000b', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Mechanics · Impulse-Momentum in Rebound', 'Mechanics · Impulse-Momentum in Rebound · Step-by-Step Process', 'A 0.20 kg ball strikes a rigid wall horizontally at 5.0 m/s and rebounds elastically at 5.0 m/s in the opposite direction. What is the magnitude of impulse delivered to the ball?', '|J| = |m(v_f − v_i)| = 0.20 × |(-5.0) − (+5.0)| = 0.20 × 10.0 = 2.0 N·s', 'Reversing direction means Δv is the sum of magnitudes (5.0 + 5.0 = 10.0 m/s), not zero.',
  '[{"title": "1. Assign Signs", "detail": "Take incoming speed as +5.0 m/s and rebound speed as −5.0 m/s."}, {"title": "2. Velocity Change", "detail": "Δv = −5.0 − 5.0 = −10.0 m/s."}, {"title": "3. Impulse Magnitude", "detail": "|J| = 0.20 × 10.0 = 2.0 N·s."}]'::jsonb, '[{"label": "2.0 N·s", "correct": true, "rationale": "Correct. Δv = 10.0 m/s and m = 0.20 kg gives |J| = 2.0 N·s."}, {"label": "0 N·s", "correct": false, "rationale": "Incorrect. Treats speeds as scalars without sign reversal; momentum changes from +1.0 to −1.0 N·s."}, {"label": "1.0 N·s", "correct": false, "rationale": "Incorrect. Uses Δv = 5.0 m/s instead of full reversal 10.0 m/s."}, {"label": "10.0 N·s", "correct": false, "rationale": "Incorrect. Forgets to multiply Δv = 10.0 m/s by mass m = 0.20 kg."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000000c', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Standing Waves on Strings', 'Waves & Optics · Standing Waves on Strings · Step-by-Step Process', 'A string of length 1.2 m fixed at both ends vibrates in its 3rd harmonic (three antinodes). What is the wavelength λ of this standing wave?', 'L = n(λ/2)  ⇒  1.2 = 3(λ/2)  ⇒  λ = 0.80 m', 'Three half-wavelength segments fit into 1.2 m.',
  '[{"title": "1. Harmonic Count", "detail": "3rd harmonic has n = 3 half-wavelength loops along length L."}, {"title": "2. Boundary Condition", "detail": "1.2 m = 3 × (λ / 2)."}, {"title": "3. Solve for λ", "detail": "λ = (2 × 1.2) / 3 = 0.80 m."}]'::jsonb, '[{"label": "0.80 m", "correct": true, "rationale": "Correct. 3(λ/2) = 1.2 m gives λ = 0.80 m."}, {"label": "1.20 m", "correct": false, "rationale": "Incorrect. 1.20 m is the string length, not the wavelength of the 3rd harmonic."}, {"label": "0.40 m", "correct": false, "rationale": "Incorrect. 0.40 m is one half-wavelength (λ/2), not full λ."}, {"label": "3.60 m", "correct": false, "rationale": "Incorrect. Multiplies 1.2 m by 3 instead of solving 3(λ/2) = 1.2 m."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000000d', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Doppler Effect in Sound', 'Waves & Optics · Doppler Effect in Sound · Step-by-Step Process', 'A stationary observer hears a siren from an ambulance approaching at speed v_s. How does the perceived frequency f'' compare to the emitted frequency f₀?', 'f'' = f₀ · (v / (v − v_s))  >  f₀  (for v_s < v)', 'As a sound source approaches you, successive wavefronts arrive closer together in time.',
  '[{"title": "1. Approaching Source", "detail": "Wave crests bunch closer together ahead of the moving source."}, {"title": "2. Shorter Wavelength", "detail": "Perceived wavelength λ'' = λ₀(1 − v_s/v) is smaller than λ₀."}, {"title": "3. Higher Pitch", "detail": "Since f'' = v/λ'', frequency increases above f₀."}]'::jsonb, '[{"label": "Higher than f₀ (f'' > f₀)", "correct": true, "rationale": "Correct. Approach compresses wavefronts, increasing observed frequency."}, {"label": "Lower than f₀ (f'' < f₀)", "correct": false, "rationale": "Incorrect. Lower frequency occurs when the source recedes, not approaches."}, {"label": "Equal to f₀", "correct": false, "rationale": "Incorrect. Relative motion between source and observer shifts frequency."}, {"label": "Zero", "correct": false, "rationale": "Incorrect. Sound waves still reach the observer at speed v."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000000e', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Refraction & Snell''s Law', 'Waves & Optics · Refraction & Snell''s Law · Step-by-Step Process', 'Light travels from air (n₁ = 1.0) into glass (n₂ = 1.5). What happens to its speed v, wavelength λ, and frequency f inside the glass?', 'v = c/n,  λ = λ₀/n  decrease by 1.5×;  frequency f stays constant', 'Refraction changes wave speed and wavelength, while frequency stays tied to the source.',
  '[{"title": "1. Source Sets Frequency", "detail": "Frequency f is fixed by the light source and does not jump across the boundary."}, {"title": "2. Speed Drops", "detail": "v = c/1.5 = (2/3)c inside glass."}, {"title": "3. Wavelength Shrinks", "detail": "Since v = fλ and f is unchanged, λ = λ₀/1.5."}]'::jsonb, '[{"label": "Speed and wavelength decrease; frequency stays constant", "correct": true, "rationale": "Correct. Entering higher-n glass lowers v and λ while preserving frequency f."}, {"label": "Frequency and wavelength decrease; speed stays constant", "correct": false, "rationale": "Incorrect. Speed drops in glass and frequency remains unchanged."}, {"label": "Speed increases while frequency decreases", "correct": false, "rationale": "Incorrect. Higher refractive index means slower propagation speed (c/n)."}, {"label": "All three quantities increase", "correct": false, "rationale": "Incorrect. Speed and wavelength decrease in an optically denser medium."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000000f', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Thin Lens Magnification', 'Waves & Optics · Thin Lens Magnification · Step-by-Step Process', 'A converging lens of focal length f = +20 cm forms a real image at distance v = +60 cm on the opposite side. What is the linear magnification m?', 'm = −(v / u)  with  1/f = 1/v + 1/u  ⇒  1/u = 1/20 − 1/60 = 1/30  ⇒  u = +30 cm  ⇒  m = −60/30 = −2.0', 'First find object distance u from 1/f = 1/v + 1/u, then use m = −v/u.',
  '[{"title": "1. Lens Formula", "detail": "1/20 = 1/60 + 1/u gives 1/u = 2/60 = 1/30, so object distance u = 30 cm."}, {"title": "2. Magnification Sign", "detail": "A real image formed by a single thin lens is inverted (m < 0)."}, {"title": "3. Value", "detail": "m = −60/30 = −2.0 (twice as tall, inverted)."}]'::jsonb, '[{"label": "−2.0 (inverted, twice height)", "correct": true, "rationale": "Correct. u = 30 cm and v = 60 cm give m = −60/30 = −2.0."}, {"label": "+2.0 (upright, twice height)", "correct": false, "rationale": "Incorrect. Real images from a single thin lens are inverted, so m is negative."}, {"label": "−0.5 (inverted, half height)", "correct": false, "rationale": "Incorrect. Swaps v and u in the magnification ratio."}, {"label": "+3.0 (upright, triple height)", "correct": false, "rationale": "Incorrect. Divides 60 by 20 instead of using u = 30 cm."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000010', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Young''s Double-Slit Interference', 'Waves & Optics · Young''s Double-Slit Interference · Step-by-Step Process', 'In Young''s double-slit experiment, fringe spacing is β = (λD)/d. If slit separation d is doubled while λ and D remain fixed, what happens to fringe spacing β?', 'β_new = (λD) / (2d) = β / 2', 'Slit separation d is in the denominator of β = λD/d.',
  '[{"title": "1. Fringe Width Formula", "detail": "β = λD/d is inversely proportional to slit spacing d."}, {"title": "2. Double d", "detail": "Replacing d by 2d halves β."}, {"title": "3. Result", "detail": "Fringes pack closer together at half the spacing."}]'::jsonb, '[{"label": "Halved (β / 2)", "correct": true, "rationale": "Correct. Since β ∝ 1/d, doubling d halves fringe width."}, {"label": "Doubled (2β)", "correct": false, "rationale": "Incorrect. Wider slit spacing narrows fringes rather than widening them."}, {"label": "Unchanged", "correct": false, "rationale": "Incorrect. Fringe spacing depends directly on d."}, {"label": "Quartered (β / 4)", "correct": false, "rationale": "Incorrect. d enters to the first power, not squared."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000011', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Total Internal Reflection', 'Waves & Optics · Total Internal Reflection · Step-by-Step Process', 'For light traveling from water (n = 4/3) into air (n = 1.0), what is sin(i_c) at the critical angle i_c?', 'sin(i_c) = n₂ / n₁ = 1.0 / (4/3) = 3/4 = 0.75', 'Divide the lower refractive index (air) by the higher one (water).',
  '[{"title": "1. Critical Angle Condition", "detail": "At incidence angle i_c, refracted angle in air reaches 90° (sin 90° = 1)."}, {"title": "2. Apply Snell''s Law", "detail": "n₁ sin(i_c) = n₂ sin 90° → sin(i_c) = n₂/n₁."}, {"title": "3. Substitute Indices", "detail": "sin(i_c) = 1 / (4/3) = 0.75."}]'::jsonb, '[{"label": "0.75 (3/4)", "correct": true, "rationale": "Correct. sin(i_c) = 1 / (4/3) = 3/4 = 0.75."}, {"label": "4/3 (≈ 1.33)", "correct": false, "rationale": "Incorrect. Sine cannot exceed 1; inverts n₂/n₁."}, {"label": "0.50 (1/2)", "correct": false, "rationale": "Incorrect. Uses 1/2 instead of 3/4."}, {"label": "1.00", "correct": false, "rationale": "Incorrect. sin(i_c) = 1 would require i_c = 90°, which is impossible for TIR."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000012', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Single-Slit Diffraction', 'Waves & Optics · Single-Slit Diffraction · Step-by-Step Process', 'In single-slit diffraction, the first dark fringe occurs at sin θ = λ/a. If monochromatic light of shorter wavelength replaces longer wavelength light through the same slit, what happens to the central bright band width?', 'θ₁ ≈ λ/a  ⇒  smaller λ narrows central maximum width', 'Compare λ/a when λ decreases at constant slit width a.',
  '[{"title": "1. First Minimum Angle", "detail": "sin θ₁ = λ/a sets the angular edge of the central maximum."}, {"title": "2. Shorter Wavelength", "detail": "Smaller λ reduces θ₁ for fixed slit width a."}, {"title": "3. Central Band", "detail": "The central maximum becomes narrower."}]'::jsonb, '[{"label": "Becomes narrower", "correct": true, "rationale": "Correct. Smaller λ decreases sin θ₁ = λ/a, narrowing the central maximum."}, {"label": "Becomes wider", "correct": false, "rationale": "Incorrect. Larger wavelength—not shorter—widens the central diffraction band."}, {"label": "Stays identical", "correct": false, "rationale": "Incorrect. Diffraction angle depends on λ/a."}, {"label": "Disappears completely", "correct": false, "rationale": "Incorrect. Shorter wavelength still diffracts through a finite slit."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000013', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Polarization by Reflection (Brewster)', 'Waves & Optics · Polarization by Reflection (Brewster) · Step-by-Step Process', 'Unpolarized light strikes a transparent medium at Brewster''s angle θ_p such that tan(θ_p) = n. What is the angle between the reflected ray and the refracted ray at Brewster''s angle?', 'θ_p + r = 90°  ⇒  angle between reflected and refracted rays = 90°', 'At Brewster''s angle, the reflected and refracted rays meet at a right angle.',
  '[{"title": "1. Brewster Condition", "detail": "At θ_p, tan(θ_p) = n means sin(θ_p)/cos(θ_p) = sin(θ_p)/sin(r)."}, {"title": "2. Complementary Angles", "detail": "cos(θ_p) = sin(r) implies θ_p + r = 90°."}, {"title": "3. Ray Separation", "detail": "Reflected and refracted rays are perpendicular (90° apart)."}]'::jsonb, '[{"label": "90° (perpendicular)", "correct": true, "rationale": "Correct. At Brewster''s angle, the reflected and refracted rays are 90° apart."}, {"label": "0° (parallel)", "correct": false, "rationale": "Incorrect. Parallel rays do not yield Brewster polarization."}, {"label": "45°", "correct": false, "rationale": "Incorrect. The sum θ_p + r equals 90°, making the angle between the two rays 90°."}, {"label": "180°", "correct": false, "rationale": "Incorrect. Reflected and refracted rays travel in distinct directions."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000014', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Beats & Superposition', 'Waves & Optics · Beats & Superposition · Step-by-Step Process', 'Two tuning forks of frequencies 256 Hz and 260 Hz sound together. How many beats per second are heard?', 'f_beat = |f₁ − f₂| = |260 − 256| = 4 beats/s', 'Subtract the two frequencies and take the absolute value.',
  '[{"title": "1. Beat Frequency Rule", "detail": "Beat frequency equals the absolute difference between two close frequencies."}, {"title": "2. Subtract Frequencies", "detail": "|260 − 256| = 4."}, {"title": "3. Rate", "detail": "4 loudness cycles (beats) per second."}]'::jsonb, '[{"label": "4 beats/s", "correct": true, "rationale": "Correct. |260 − 256| = 4 beats per second."}, {"label": "516 beats/s", "correct": false, "rationale": "Incorrect. Adds frequencies instead of taking their difference."}, {"label": "258 beats/s", "correct": false, "rationale": "Incorrect. 258 Hz is the average carrier pitch, not the beat frequency."}, {"label": "2 beats/s", "correct": false, "rationale": "Incorrect. Miscalculates 260 − 256."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000015', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Wave Speed on a Stretched String', 'Waves & Optics · Wave Speed on a Stretched String · Step-by-Step Process', 'Transverse wave speed on a string is v = √(T / μ). If tension T is quadrupled (4T) while linear mass density μ is unchanged, what is the new wave speed?', 'v_new = √((4T) / μ) = 2v', 'Tension T is under a square root in v = √(T/μ).',
  '[{"title": "1. String Wave Speed", "detail": "v = √(T/μ)."}, {"title": "2. Quadruple Tension", "detail": "√4 = 2 multiplies v by 2."}, {"title": "3. Result", "detail": "Wave speed doubles to 2v."}]'::jsonb, '[{"label": "2v", "correct": true, "rationale": "Correct. Increasing tension 4× increases wave speed by √4 = 2×."}, {"label": "4v", "correct": false, "rationale": "Incorrect. Forgets the square root in √(T/μ)."}, {"label": "v / 2", "correct": false, "rationale": "Incorrect. Higher tension increases wave speed rather than decreasing it."}, {"label": "v", "correct": false, "rationale": "Incorrect. Wave speed depends on string tension."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000016', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Waves & Optics · Optical Path & Phase Difference', 'Waves & Optics · Optical Path & Phase Difference · Step-by-Step Process', 'Two coherent light waves of wavelength λ reach a point with path difference Δx = λ/2. What is their phase difference Δφ in radians?', 'Δφ = (2π / λ) · Δx = (2π / λ) · (λ / 2) = π radians', 'A full wavelength λ corresponds to 2π radians of phase.',
  '[{"title": "1. Phase-Path Relation", "detail": "Δφ = (2π/λ) Δx."}, {"title": "2. Substitute Δx = λ/2", "detail": "Δφ = (2π/λ)(λ/2) = π rad."}, {"title": "3. Interference Type", "detail": "Phase difference π rad corresponds to destructive interference."}]'::jsonb, '[{"label": "π radians", "correct": true, "rationale": "Correct. Half a wavelength corresponds to a π-radian phase shift."}, {"label": "2π radians", "correct": false, "rationale": "Incorrect. 2π radians corresponds to a full wavelength λ."}, {"label": "π/2 radians", "correct": false, "rationale": "Incorrect. π/2 radians corresponds to a quarter wavelength λ/4."}, {"label": "0 radians", "correct": false, "rationale": "Incorrect. Zero phase difference means in-phase waves with Δx = nλ."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000017', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Electromagnetism · Ohm''s Law & Series/Parallel', 'Electromagnetism · Ohm''s Law & Series/Parallel · Step-by-Step Process', 'Two identical resistors of resistance R are connected in parallel across a 12 V battery. What is the equivalent resistance R_eq?', '1/R_eq = 1/R + 1/R = 2/R  ⇒  R_eq = R / 2', 'Identical resistors in parallel share current across two paths, lowering total resistance.',
  '[{"title": "1. Parallel Rule", "detail": "Reciprocal resistances add: 1/R_eq = 1/R + 1/R."}, {"title": "2. Invert Sum", "detail": "R_eq = R/2."}, {"title": "3. Current Effect", "detail": "Equivalent resistance drops below either branch."}]'::jsonb, '[{"label": "R / 2", "correct": true, "rationale": "Correct. Two equal resistors R in parallel have equivalent resistance R/2."}, {"label": "2R", "correct": false, "rationale": "Incorrect. 2R is the equivalent resistance for two resistors in series, not parallel."}, {"label": "R", "correct": false, "rationale": "Incorrect. Adding a parallel path reduces equivalent resistance below R."}, {"label": "R / 4", "correct": false, "rationale": "Incorrect. R/4 would apply to four identical parallel branches, not two."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000018', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Electromagnetism · Electric Field & Coulomb Force', 'Electromagnetism · Electric Field & Coulomb Force · Step-by-Step Process', 'Two point charges separated by distance r exert electrostatic force F on each other. If distance r is tripled (3r) while charges stay fixed, what is the new force magnitude?', 'F_new = k q₁ q₂ / (3r)² = F / 9', 'Separation r is squared in the denominator of Coulomb''s law.',
  '[{"title": "1. Inverse-Square Law", "detail": "Coulomb''s law scales inversely with the square of separation r."}, {"title": "2. Triple r", "detail": "(3r)² = 9r² in the denominator."}, {"title": "3. New Force", "detail": "Force becomes F/9."}]'::jsonb, '[{"label": "F / 9", "correct": true, "rationale": "Correct. Tripling distance reduces inverse-square force by 1/3² = 1/9."}, {"label": "F / 3", "correct": false, "rationale": "Incorrect. Forgets to square the distance factor 3."}, {"label": "9F", "correct": false, "rationale": "Incorrect. Greater separation weakens electrostatic force rather than strengthening it."}, {"label": "F / 6", "correct": false, "rationale": "Incorrect. Uses 2 × 3 instead of 3²."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000019', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Electromagnetism · Magnetic Force on Moving Charge', 'Electromagnetism · Magnetic Force on Moving Charge · Step-by-Step Process', 'An electron (charge −e) moves perpendicular to a uniform magnetic field B with speed v. Which statement describes the magnetic force F_B = q(v × B)?', '|F_B| = e v B (for v ⊥ B)  and  F_B ⊥ v  ⇒  no work done by F_B', 'A force always perpendicular to velocity changes direction without doing work.',
  '[{"title": "1. Perpendicular Cross Product", "detail": "Since v is perpendicular to B, |F_B| = evB."}, {"title": "2. Direction Always ⊥ v", "detail": "Magnetic force is always perpendicular to velocity v."}, {"title": "3. Kinetic Energy", "detail": "Because F_B · v = 0, speed v and kinetic energy stay constant."}]'::jsonb, '[{"label": "Magnitude evB, always perpendicular to v, doing zero work", "correct": true, "rationale": "Correct. Magnetic force is perpendicular to velocity and does no work on the charge."}, {"label": "Parallel to B, accelerating the electron along field lines", "correct": false, "rationale": "Incorrect. v × B is perpendicular to both v and B."}, {"label": "Zero whenever v is perpendicular to B", "correct": false, "rationale": "Incorrect. Force is maximum (evB) when v is perpendicular to B, and zero when parallel."}, {"label": "Increases the electron''s kinetic energy every half-turn", "correct": false, "rationale": "Incorrect. A perpendicular force alters direction (circular path) rather than speed."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000001a', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Electromagnetism · Faraday''s Law & Lenz''s Law', 'Electromagnetism · Faraday''s Law & Lenz''s Law · Step-by-Step Process', 'According to Faraday''s and Lenz''s laws, what determines the magnitude and direction of induced EMF in a closed loop?', 'ε = −N (dΦ_B / dt)', 'Look for rate of change of magnetic flux and opposition to that change.',
  '[{"title": "1. Rate of Flux Change", "detail": "Induced EMF magnitude is proportional to |dΦ_B/dt|, not static Φ_B alone."}, {"title": "2. Minus Sign (Lenz)", "detail": "Induced current opposes the change in magnetic flux that produces it."}, {"title": "3. Static Field Check", "detail": "Constant flux in a stationary loop gives zero induced EMF."}]'::jsonb, '[{"label": "Proportional to rate of flux change; opposes the change in flux", "correct": true, "rationale": "Correct. ε = −N(dΦ_B/dt) gives magnitude from flux change rate and direction by Lenz''s law."}, {"label": "Proportional to total static flux Φ_B; aids flux change", "correct": false, "rationale": "Incorrect. Static flux alone induces no EMF, and Lenz''s law opposes change."}, {"label": "Independent of number of turns N and time", "correct": false, "rationale": "Incorrect. EMF scales with turns N and rate dΦ_B/dt."}, {"label": "Always constant regardless of magnet speed", "correct": false, "rationale": "Incorrect. Faster magnet motion increases |dΦ_B/dt| and induced EMF."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000001b', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Electromagnetism · Capacitance & Energy Stored', 'Electromagnetism · Capacitance & Energy Stored · Step-by-Step Process', 'A parallel-plate capacitor holds charge Q at potential difference V, storing energy U = ½CV². If voltage V is doubled while capacitance C stays fixed, how does stored energy change?', 'U_new = ½ C (2V)² = 4 · (½CV²) = 4U', 'Voltage V is squared in U = ½CV².',
  '[{"title": "1. Energy Formula", "detail": "U = ½CV²."}, {"title": "2. Double Voltage", "detail": "(2V)² = 4V²."}, {"title": "3. Energy Factor", "detail": "Stored energy increases by 4×."}]'::jsonb, '[{"label": "Increases by 4× (4U)", "correct": true, "rationale": "Correct. Since U ∝ V² at fixed C, doubling V quadruples stored energy."}, {"label": "Increases by 2× (2U)", "correct": false, "rationale": "Incorrect. Forgets to square voltage V in ½CV²."}, {"label": "Decreases to U / 4", "correct": false, "rationale": "Incorrect. Higher potential difference at fixed C stores more energy."}, {"label": "Stays at U", "correct": false, "rationale": "Incorrect. Stored electrical energy depends on V²."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000001c', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Modern Physics · Photoelectric Effect Threshold', 'Modern Physics · Photoelectric Effect Threshold · Step-by-Step Process', 'In the photoelectric effect, light below a metal''s threshold frequency f₀ ejects no electrons even if light intensity is made very high. Why?', 'K_max = h f − φ₀  (with φ₀ = h f₀)', 'Compare single-photon energy hf with the metal''s work function φ₀.',
  '[{"title": "1. Photon Energy", "detail": "Each photon carries energy E = hf."}, {"title": "2. Work Function Barrier", "detail": "Ejecting an electron requires at least work function φ₀ = hf₀."}, {"title": "3. Intensity vs. Frequency", "detail": "Higher intensity increases photon count, not per-photon energy hf."}]'::jsonb, '[{"label": "Each photon has energy hf < φ₀, so single photons lack energy to free an electron", "correct": true, "rationale": "Correct. Below threshold frequency, individual photons do not supply enough energy to overcome the work function."}, {"label": "High intensity cools the metal surface below emission temperature", "correct": false, "rationale": "Incorrect. The photoelectric threshold is a quantum energy effect, not thermal cooling."}, {"label": "Electrons require two photons simultaneously at low frequency", "correct": false, "rationale": "Incorrect. Standard photoelectric emission is a single-photon interaction when hf ≥ φ₀."}, {"label": "Planck''s constant h drops to zero below f₀", "correct": false, "rationale": "Incorrect. Planck''s constant h is universal."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000001d', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Modern Physics · Radioactive Decay Half-Life', 'Modern Physics · Radioactive Decay Half-Life · Step-by-Step Process', 'A radioactive sample has half-life T₁/₂ = 10 days. What fraction of the original undecayed nuclei remains after 30 days?', 'n = 30 / 10 = 3 half-lives  ⇒  N / N₀ = (1/2)³ = 1/8', 'Divide 30 days by the 10-day half-life to get the number of halving intervals.',
  '[{"title": "1. Count Half-Lives", "detail": "30 days / 10 days = 3 half-life intervals."}, {"title": "2. Apply Halving Rule", "detail": "After 3 steps: 1 → 1/2 → 1/4 → 1/8."}, {"title": "3. Remaining Fraction", "detail": "1/8 of original nuclei remain undecayed."}]'::jsonb, '[{"label": "1/8", "correct": true, "rationale": "Correct. Three half-lives give (1/2)³ = 1/8 remaining."}, {"label": "1/3", "correct": false, "rationale": "Incorrect. Divides 1 by 3 instead of raising 1/2 to the 3rd power."}, {"label": "1/4", "correct": false, "rationale": "Incorrect. 1/4 corresponds to two half-lives (20 days), not three."}, {"label": "3/8", "correct": false, "rationale": "Incorrect. 3/8 is the fraction decayed (1 − 1/8), not remaining."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000001e', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Electromagnetism · Transformer Turns Ratio', 'Electromagnetism · Transformer Turns Ratio · Step-by-Step Process', 'An ideal step-up transformer has 200 primary turns and 1,000 secondary turns. If primary voltage is 220 V AC, what is the secondary voltage?', 'V_s / V_p = N_s / N_p  ⇒  V_s = 220 × (1000 / 200) = 1,100 V', 'Multiply primary voltage by the ratio of secondary turns to primary turns.',
  '[{"title": "1. Turns Ratio", "detail": "N_s / N_p = 1000 / 200 = 5 (step-up by 5×)."}, {"title": "2. Voltage Scaling", "detail": "V_s = 5 × 220 V = 1,100 V."}, {"title": "3. Ideal Power Check", "detail": "Current drops by 5× so ideal power V_p I_p = V_s I_s holds."}]'::jsonb, '[{"label": "1,100 V", "correct": true, "rationale": "Correct. 220 V × (1000/200) = 1,100 V."}, {"label": "44 V", "correct": false, "rationale": "Incorrect. Inverts N_s/N_p (divides by 5 instead of multiplying by 5)."}, {"label": "220 V", "correct": false, "rationale": "Incorrect. Voltage steps up when N_s > N_p."}, {"label": "2,200 V", "correct": false, "rationale": "Incorrect. Multiplies by 10 instead of 5."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000001f', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Electromagnetism · Kirchhoff''s Current Law (KCL)', 'Electromagnetism · Kirchhoff''s Current Law (KCL) · Step-by-Step Process', 'At a circuit junction, currents of 4.0 A and 2.5 A enter, while 3.0 A leaves along one branch. What is the current in the remaining outgoing branch?', '∑ I_in = ∑ I_out  ⇒  4.0 + 2.5 = 3.0 + I_out,2  ⇒  I_out,2 = 3.5 A', 'Total current entering a junction equals total current leaving it.',
  '[{"title": "1. Total Inflowing Current", "detail": "4.0 A + 2.5 A = 6.5 A enters the junction."}, {"title": "2. Charge Conservation", "detail": "Total current leaving must also equal 6.5 A."}, {"title": "3. Remaining Branch", "detail": "6.5 A − 3.0 A = 3.5 A leaves."}]'::jsonb, '[{"label": "3.5 A leaving", "correct": true, "rationale": "Correct. (4.0 + 2.5) − 3.0 = 3.5 A."}, {"label": "9.5 A leaving", "correct": false, "rationale": "Incorrect. Adds the 3.0 A branch instead of subtracting it from 6.5 A."}, {"label": "1.5 A leaving", "correct": false, "rationale": "Incorrect. Subtracts 2.5 from 4.0 instead of balancing total inflow and outflow."}, {"label": "6.5 A leaving", "correct": false, "rationale": "Incorrect. Forgets that 3.0 A already leaves via another branch."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000020', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Modern Physics · de Broglie Wavelength', 'Modern Physics · de Broglie Wavelength · Step-by-Step Process', 'According to de Broglie''s hypothesis (λ = h / p), if a particle''s momentum p is doubled while Planck''s constant h is unchanged, what happens to its de Broglie wavelength?', 'λ_new = h / (2p) = λ / 2', 'Momentum p is in the denominator of λ = h/p.',
  '[{"title": "1. de Broglie Relation", "detail": "λ = h/p is inversely proportional to momentum p."}, {"title": "2. Double Momentum", "detail": "Replacing p by 2p halves λ."}, {"title": "3. Result", "detail": "Wavelength becomes λ/2."}]'::jsonb, '[{"label": "Halved (λ / 2)", "correct": true, "rationale": "Correct. Since λ = h/p, doubling p halves the wavelength."}, {"label": "Doubled (2λ)", "correct": false, "rationale": "Incorrect. Higher momentum means shorter de Broglie wavelength, not longer."}, {"label": "Unchanged", "correct": false, "rationale": "Incorrect. Wavelength depends inversely on momentum."}, {"label": "Quartered (λ / 4)", "correct": false, "rationale": "Incorrect. Momentum enters to the first power, not squared."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000021', 'a0000000-0000-4000-8000-000000000001', null, 'Physics · NEB Grade 11–12 · Electromagnetism · AC RMS vs Peak Voltage', 'Electromagnetism · AC RMS vs Peak Voltage · Step-by-Step Process', 'A sinusoidal AC voltage has peak value V₀ = 311 V. What is its root-mean-square (RMS) value V_rms?', 'V_rms = V₀ / √2 ≈ 311 / 1.414 ≈ 220 V', 'Divide peak voltage by √2 (≈ 1.414).',
  '[{"title": "1. Sinusoidal RMS Formula", "detail": "For a sine wave, V_rms = V₀ / √2."}, {"title": "2. Divide by √2", "detail": "311 V / 1.414 ≈ 220 V."}, {"title": "3. Heating Equivalence", "detail": "220 V AC delivers the same average heating power in a resistor as 220 V DC."}]'::jsonb, '[{"label": "≈ 220 V", "correct": true, "rationale": "Correct. V_rms = V₀ / √2 ≈ 311 / 1.414 = 220 V."}, {"label": "≈ 440 V", "correct": false, "rationale": "Incorrect. Multiplies by √2 instead of dividing by √2."}, {"label": "311 V", "correct": false, "rationale": "Incorrect. 311 V is the peak amplitude V₀, not the RMS value."}, {"label": "0 V", "correct": false, "rationale": "Incorrect. Average voltage is zero over a full cycle, but RMS uses squared voltage so it is positive."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000022', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Limits & Indeterminate Forms', 'Calculus · Limits & Indeterminate Forms · Step-by-Step Process', 'Evaluate lim_{x→2} (x² − 4) / (x − 2).', '(x² − 4)/(x − 2) = ((x − 2)(x + 2))/(x − 2) = x + 2  →  4', 'Factor the difference of squares x² − 4 before substituting x = 2.',
  '[{"title": "1. Direct Substitution Check", "detail": "At x = 2, both numerator and denominator equal 0 (0/0 form)."}, {"title": "2. Factor & Cancel", "detail": "Factor x² − 4 = (x − 2)(x + 2) and cancel (x − 2) for x ≠ 2."}, {"title": "3. Evaluate Limit", "detail": "lim_{x→2} (x + 2) = 4."}]'::jsonb, '[{"label": "4", "correct": true, "rationale": "Correct. Canceling (x − 2) leaves x + 2, which approaches 4 as x → 2."}, {"label": "0", "correct": false, "rationale": "Incorrect. 0/0 is indeterminate, not equal to 0."}, {"label": "Undefined / ∞", "correct": false, "rationale": "Incorrect. The removable hole at x = 2 resolves to limit 4."}, {"label": "2", "correct": false, "rationale": "Incorrect. Forgets to add 2 after canceling (x − 2)."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000023', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Derivatives & Tangent Slope', 'Calculus · Derivatives & Tangent Slope · Step-by-Step Process', 'Find the derivative f''(x) of f(x) = 3x⁴ − 5x² + 7.', 'f''(x) = 12x³ − 10x', 'Bring down each exponent and subtract 1 from the power; constant terms differentiate to 0.',
  '[{"title": "1. Power Rule on 3x⁴", "detail": "d/dx(3x⁴) = 3 · 4x³ = 12x³."}, {"title": "2. Power Rule on −5x²", "detail": "d/dx(−5x²) = −5 · 2x¹ = −10x."}, {"title": "3. Constant Term", "detail": "Derivative of constant 7 is 0."}]'::jsonb, '[{"label": "12x³ − 10x", "correct": true, "rationale": "Correct. Applying power rule term by term gives 12x³ − 10x."}, {"label": "12x³ − 10x + 7", "correct": false, "rationale": "Incorrect. Derivative of constant 7 is 0, not 7."}, {"label": "3x³ − 5x", "correct": false, "rationale": "Incorrect. Forgets to multiply by the original exponents 4 and 2."}, {"label": "12x⁴ − 10x²", "correct": false, "rationale": "Incorrect. Does not decrease exponents by 1."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000024', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Definite Integrals & Area', 'Calculus · Definite Integrals & Area · Step-by-Step Process', 'Evaluate the definite integral ∫₀² 3x² dx.', '[x³]₀² = 2³ − 0³ = 8', 'Find an antiderivative of 3x², then compute F(2) − F(0).',
  '[{"title": "1. Antiderivative", "detail": "∫ 3x² dx = x³."}, {"title": "2. Upper Limit (x = 2)", "detail": "2³ = 8."}, {"title": "3. Lower Limit (x = 0)", "detail": "8 − 0³ = 8."}]'::jsonb, '[{"label": "8", "correct": true, "rationale": "Correct. [x³]₀² = 8 − 0 = 8."}, {"label": "12", "correct": false, "rationale": "Incorrect. Evaluates 3(2²) = 12 instead of integrating to x³."}, {"label": "4", "correct": false, "rationale": "Incorrect. Uses x² instead of x³ as the antiderivative of 3x²."}, {"label": "6", "correct": false, "rationale": "Incorrect. Multiplies 3 × 2 without cubing."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000025', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Chain Rule Differentiation', 'Calculus · Chain Rule Differentiation · Step-by-Step Process', 'Differentiate y = sin(5x) with respect to x.', 'dy/dx = 5 cos(5x)', 'Multiply derivative of outer sin(5x) by derivative of inner 5x.',
  '[{"title": "1. Outer Function", "detail": "Derivative of sin(u) is cos(u) with u = 5x."}, {"title": "2. Inner Derivative", "detail": "d/dx(5x) = 5."}, {"title": "3. Multiply", "detail": "dy/dx = cos(5x) · 5 = 5 cos(5x)."}]'::jsonb, '[{"label": "5 cos(5x)", "correct": true, "rationale": "Correct. Chain rule gives cos(5x) · 5 = 5 cos(5x)."}, {"label": "cos(5x)", "correct": false, "rationale": "Incorrect. Omits the inner derivative factor 5."}, {"label": "−5 cos(5x)", "correct": false, "rationale": "Incorrect. Derivative of +sin(u) is +cos(u), not −cos(u)."}, {"label": "5 sin(5x)", "correct": false, "rationale": "Incorrect. Differentiates sin to cos, not back to sin."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000026', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Local Extrema & Critical Points', 'Calculus · Local Extrema & Critical Points · Step-by-Step Process', 'For f(x) = x² − 6x + 11, at what x-value does f attain its minimum?', 'f''(x) = 2x − 6 = 0  ⇒  x = 3  (f''''(3) = 2 > 0)', 'Set the first derivative f''(x) equal to zero and solve for x.',
  '[{"title": "1. First Derivative", "detail": "f''(x) = 2x − 6."}, {"title": "2. Critical Point", "detail": "Set 2x − 6 = 0 → x = 3."}, {"title": "3. Second Derivative Test", "detail": "f''''(x) = 2 > 0 confirms a local/global minimum at x = 3."}]'::jsonb, '[{"label": "x = 3", "correct": true, "rationale": "Correct. f''(3) = 2(3) − 6 = 0 and f''''(3) = 2 > 0."}, {"label": "x = −3", "correct": false, "rationale": "Incorrect. Gives f''(−3) = −12 ≠ 0."}, {"label": "x = 6", "correct": false, "rationale": "Incorrect. Gives f''(6) = 6 ≠ 0."}, {"label": "x = 11", "correct": false, "rationale": "Incorrect. 11 is the y-intercept f(0), not the minimizing x."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000027', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Product Rule Differentiation', 'Calculus · Product Rule Differentiation · Step-by-Step Process', 'Find d/dx [ x · e^{2x} ].', 'd/dx(x)·e^{2x} + x·d/dx(e^{2x}) = e^{2x} + 2x e^{2x} = (1 + 2x)e^{2x}', 'Use (uv)'' = u''v + uv'' with u = x and v = e^{2x}.',
  '[{"title": "1. Identify u and v", "detail": "Let u = x and v = e^{2x}."}, {"title": "2. Apply Product Rule", "detail": "(uv)'' = u''v + uv'' = 1·e^{2x} + x·(2e^{2x})."}, {"title": "3. Factor Common e^{2x}", "detail": "(1 + 2x)e^{2x}."}]'::jsonb, '[{"label": "(1 + 2x)e^{2x}", "correct": true, "rationale": "Correct. e^{2x} + 2xe^{2x} = (1 + 2x)e^{2x}."}, {"label": "2e^{2x}", "correct": false, "rationale": "Incorrect. Drops the x factor from the second term."}, {"label": "2x e^{2x}", "correct": false, "rationale": "Incorrect. Forgets the derivative of x (which is 1·e^{2x})."}, {"label": "(1 + x)e^{2x}", "correct": false, "rationale": "Incorrect. Derivative of e^{2x} is 2e^{2x}, not e^{2x}."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000028', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Integration by Substitution', 'Calculus · Integration by Substitution · Step-by-Step Process', 'Evaluate ∫ 2x (x² + 1)³ dx.', 'Let u = x² + 1, du = 2x dx  ⇒  ∫ u³ du = u⁴/4 + C = (x² + 1)⁴ / 4 + C', 'Notice 2x dx is the exact derivative of x² + 1.',
  '[{"title": "1. Choose Inner u", "detail": "Set u = x² + 1, so du = 2x dx."}, {"title": "2. Rewrite Integral", "detail": "∫ u³ du = u⁴/4 + C."}, {"title": "3. Back-Substitute", "detail": "(x² + 1)⁴/4 + C."}]'::jsonb, '[{"label": "(x² + 1)⁴ / 4 + C", "correct": true, "rationale": "Correct. Differentiating (x² + 1)⁴/4 + C gives 2x(x² + 1)³."}, {"label": "(x² + 1)⁴ + C", "correct": false, "rationale": "Incorrect. Divides by 1 instead of new exponent 4."}, {"label": "2x(x² + 1)⁴ / 4 + C", "correct": false, "rationale": "Incorrect. 2x dx is absorbed into du, not left as a multiplier after integrating."}, {"label": "3(x² + 1)² + C", "correct": false, "rationale": "Incorrect. Differentiates rather than integrates."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000029', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Differential Equations (Separable)', 'Calculus · Differential Equations (Separable) · Step-by-Step Process', 'Solve dy/dx = 3x² with y(0) = 2.', 'y = ∫ 3x² dx = x³ + C;  y(0) = 2 ⇒ C = 2  ⇒  y = x³ + 2', 'Integrate 3x² first, then plug in x = 0, y = 2 to find C.',
  '[{"title": "1. Integrate Both Sides", "detail": "y = x³ + C."}, {"title": "2. Apply Initial Condition", "detail": "2 = 0³ + C → C = 2."}, {"title": "3. Particular Solution", "detail": "y = x³ + 2."}]'::jsonb, '[{"label": "y = x³ + 2", "correct": true, "rationale": "Correct. y = x³ + C with y(0) = 2 gives C = 2."}, {"label": "y = 6x + 2", "correct": false, "rationale": "Incorrect. Differentiates 3x² instead of integrating it."}, {"label": "y = x³", "correct": false, "rationale": "Incorrect. Misses the initial condition y(0) = 2."}, {"label": "y = 3x³ + 2", "correct": false, "rationale": "Incorrect. Integrates 3x² to 3x³ instead of x³."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000002a', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Continuity & Differentiability', 'Calculus · Continuity & Differentiability · Step-by-Step Process', 'Where is f(x) = |x − 4| continuous but NOT differentiable?', 'Sharp corner at x = 4 (left derivative −1 ≠ right derivative +1)', 'Look for a sharp V-corner where left and right slopes do not match.',
  '[{"title": "1. Continuity Check", "detail": "|x − 4| has no breaks or jumps anywhere on ℝ."}, {"title": "2. Left & Right Slopes", "detail": "For x < 4, slope is −1; for x > 4, slope is +1."}, {"title": "3. Corner Point", "detail": "Mismatch at x = 4 means no single tangent slope exists there."}]'::jsonb, '[{"label": "At x = 4", "correct": true, "rationale": "Correct. At x = 4, |x − 4| has a sharp corner with left slope −1 and right slope +1."}, {"label": "Nowhere on ℝ", "correct": false, "rationale": "Incorrect. A sharp V-vertex lacks a derivative."}, {"label": "At x = 0", "correct": false, "rationale": "Incorrect. The vertex of |x − 4| is at x = 4, not x = 0."}, {"label": "At every x ∈ ℝ", "correct": false, "rationale": "Incorrect. Smooth away from x = 4, the derivative exists."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000002b', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Exponential & Logarithmic Derivatives', 'Calculus · Exponential & Logarithmic Derivatives · Step-by-Step Process', 'Find d/dx [ ln(4x) ] for x > 0.', 'd/dx [ ln(4x) ] = (1 / (4x)) · 4 = 1 / x', 'Using ln(4x) = ln 4 + ln x makes differentiating immediate.',
  '[{"title": "1. Chain Rule or Log Rule", "detail": "ln(4x) = ln 4 + ln x."}, {"title": "2. Differentiate Terms", "detail": "d/dx(ln 4) = 0 and d/dx(ln x) = 1/x."}, {"title": "3. Simplified Result", "detail": "1/x."}]'::jsonb, '[{"label": "1 / x", "correct": true, "rationale": "Correct. ln(4x) = ln 4 + ln x differentiates to 0 + 1/x = 1/x."}, {"label": "4 / x", "correct": false, "rationale": "Incorrect. Multiplies by 4 in the numerator after canceling 4."}, {"label": "1 / (4x)", "correct": false, "rationale": "Incorrect. Forgets to multiply by the inner derivative d/dx(4x) = 4."}, {"label": "ln x", "correct": false, "rationale": "Incorrect. Derivative of ln x is 1/x, not ln x."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000002c', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Calculus · Concavity & Inflection', 'Calculus · Concavity & Inflection · Step-by-Step Process', 'On which interval is f(x) = x³ concave up (f''''(x) > 0)?', 'f''(x) = 3x²,  f''''(x) = 6x > 0  ⇒  x > 0  i.e. (0, ∞)', 'Find f''''(x) and determine where it is positive.',
  '[{"title": "1. First & Second Derivatives", "detail": "f''(x) = 3x² and f''''(x) = 6x."}, {"title": "2. Sign of f''''(x)", "detail": "6x > 0 holds whenever x > 0."}, {"title": "3. Interval", "detail": "(0, ∞)."}]'::jsonb, '[{"label": "(0, ∞)", "correct": true, "rationale": "Correct. f''''(x) = 6x > 0 for x > 0."}, {"label": "(−∞, 0)", "correct": false, "rationale": "Incorrect. For x < 0, f''''(x) = 6x < 0 (concave down)."}, {"label": "(−∞, ∞)", "correct": false, "rationale": "Incorrect. Concavity switches sign at the inflection point x = 0."}, {"label": "(1, ∞)", "correct": false, "rationale": "Incorrect. Concave-up behavior begins at x = 0, not x = 1."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000002d', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · Dot Product & Orthogonality', 'Vectors & Matrices · Dot Product & Orthogonality · Step-by-Step Process', 'Find the dot product u · v for u = (2, −3, 4) and v = (3, 2, 1).', 'u · v = 2(3) + (−3)(2) + 4(1) = 6 − 6 + 4 = 4', 'Sum the products of matching coordinates: x₁x₂ + y₁y₂ + z₁z₂.',
  '[{"title": "1. Multiply Corresponding Components", "detail": "2×3 = 6, (−3)×2 = −6, 4×1 = 4."}, {"title": "2. Sum Products", "detail": "6 − 6 + 4 = 4."}, {"title": "3. Scalar Output", "detail": "Dot product is scalar 4."}]'::jsonb, '[{"label": "4", "correct": true, "rationale": "Correct. 6 − 6 + 4 = 4."}, {"label": "(6, −6, 4)", "correct": false, "rationale": "Incorrect. Dot product is a scalar sum, not a vector."}, {"label": "16", "correct": false, "rationale": "Incorrect. Adds 6 instead of subtracting 6 for (−3)(2)."}, {"label": "0", "correct": false, "rationale": "Incorrect. 6 − 6 + 4 equals 4, not 0."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000002e', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · Vector Magnitude', 'Vectors & Matrices · Vector Magnitude · Step-by-Step Process', 'What is the magnitude |w| of vector w = 6i − 8j?', '|w| = √(6² + (−8)²) = √(36 + 64) = √100 = 10', 'Apply the 3D/2D Euclidean norm √(x² + y²).',
  '[{"title": "1. Square Components", "detail": "6² = 36 and (−8)² = 64."}, {"title": "2. Sum Squares", "detail": "36 + 64 = 100."}, {"title": "3. Square Root", "detail": "√100 = 10."}]'::jsonb, '[{"label": "10", "correct": true, "rationale": "Correct. √(36 + 64) = 10 (a scaled 3-4-5 right triangle)."}, {"label": "14", "correct": false, "rationale": "Incorrect. Adds |6| + |−8| = 14 instead of taking √(6² + 8²)."}, {"label": "2", "correct": false, "rationale": "Incorrect. Subtracts 8 − 6 instead of using Euclidean norm."}, {"label": "100", "correct": false, "rationale": "Incorrect. Forgets the square root after adding 36 + 64."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000002f', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · 2×2 Determinant', 'Vectors & Matrices · 2×2 Determinant · Step-by-Step Process', 'Compute the determinant of matrix A = [[5, 2], [3, 4]].', 'det(A) = (5)(4) − (2)(3) = 20 − 6 = 14', 'For [[a, b], [c, d]], determinant is ad − bc.',
  '[{"title": "1. Main Diagonal Product", "detail": "5 × 4 = 20."}, {"title": "2. Off-Diagonal Product", "detail": "2 × 3 = 6."}, {"title": "3. Subtract (ad − bc)", "detail": "20 − 6 = 14."}]'::jsonb, '[{"label": "14", "correct": true, "rationale": "Correct. 5×4 − 2×3 = 20 − 6 = 14."}, {"label": "26", "correct": false, "rationale": "Incorrect. Adds 20 + 6 instead of computing ad − bc."}, {"label": "−14", "correct": false, "rationale": "Incorrect. Reverses subtraction order (bc − ad)."}, {"label": "11", "correct": false, "rationale": "Incorrect. Multiplies 5×3 − 2×4."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000030', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · Cross Product Magnitude', 'Vectors & Matrices · Cross Product Magnitude · Step-by-Step Process', 'Two vectors of magnitudes |a| = 4 and |b| = 5 form an angle of 30°. What is |a × b|?', '|a × b| = |a||b| sin 30° = 4 × 5 × (1/2) = 10', 'Cross product magnitude uses sin θ, whereas dot product uses cos θ.',
  '[{"title": "1. Cross Magnitude Formula", "detail": "|a × b| = |a||b| sin θ."}, {"title": "2. Sine at 30°", "detail": "sin 30° = 0.5."}, {"title": "3. Multiply", "detail": "4 × 5 × 0.5 = 10."}]'::jsonb, '[{"label": "10", "correct": true, "rationale": "Correct. 4 × 5 × sin(30°) = 20 × 0.5 = 10."}, {"label": "10√3", "correct": false, "rationale": "Incorrect. Uses cos(30°) = √3/2 instead of sin(30°) = 1/2."}, {"label": "20", "correct": false, "rationale": "Incorrect. Omits sin(30°) = 1/2."}, {"label": "0", "correct": false, "rationale": "Incorrect. sin(30°) is 0.5, not 0."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000031', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · Matrix Transpose Dimensions', 'Vectors & Matrices · Matrix Transpose Dimensions · Step-by-Step Process', 'If matrix M has 3 rows and 4 columns (size 3 × 4), what is the size of its transpose Mᵀ?', '(3 × 4)ᵀ  ⇒  4 × 3', 'Flip the two dimensions when transposing a matrix.',
  '[{"title": "1. Swap Row and Column Counts", "detail": "Transpose turns rows into columns and columns into rows."}, {"title": "2. Apply to 3 × 4", "detail": "3 rows become 3 columns; 4 columns become 4 rows."}, {"title": "3. New Size", "detail": "4 × 3."}]'::jsonb, '[{"label": "4 × 3", "correct": true, "rationale": "Correct. Transposing a 3 × 4 matrix produces a 4 × 3 matrix."}, {"label": "3 × 4", "correct": false, "rationale": "Incorrect. Size only stays unchanged for square matrices."}, {"label": "12 × 1", "correct": false, "rationale": "Incorrect. Transposing preserves entry count (12) as rows × columns, not a single column."}, {"label": "1 × 12", "correct": false, "rationale": "Incorrect. Misinterprets matrix transposition."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000032', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · Unit Vector Normalization', 'Vectors & Matrices · Unit Vector Normalization · Step-by-Step Process', 'Find the unit vector in the direction of v = (3, 4).', '|v| = √(9 + 16) = 5  ⇒  û = v / |v| = (3/5, 4/5)', 'Divide each component of v by its magnitude √(3² + 4²).',
  '[{"title": "1. Compute Norm", "detail": "|v| = √(3² + 4²) = 5."}, {"title": "2. Divide by Norm", "detail": "û = (3/5, 4/5)."}, {"title": "3. Check Unit Length", "detail": "√((3/5)² + (4/5)²) = 1."}]'::jsonb, '[{"label": "(3/5, 4/5)", "correct": true, "rationale": "Correct. Dividing (3, 4) by magnitude 5 gives (3/5, 4/5)."}, {"label": "(15, 20)", "correct": false, "rationale": "Incorrect. Multiplies by 5 instead of dividing by 5."}, {"label": "(3/7, 4/7)", "correct": false, "rationale": "Incorrect. Divides by 3 + 4 = 7 instead of √(9 + 16) = 5."}, {"label": "(1, 1)", "correct": false, "rationale": "Incorrect. (1, 1) has length √2 ≠ 1 and does not point along (3, 4)."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000033', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · Singular Matrix Condition', 'Vectors & Matrices · Singular Matrix Condition · Step-by-Step Process', 'For what value of k is the matrix [[k, 6], [2, 3]] singular (determinant = 0)?', 'det = 3k − 12 = 0  ⇒  k = 4', 'A singular matrix has determinant equal to zero: ad − bc = 0.',
  '[{"title": "1. Determinant Expression", "detail": "det = k(3) − (6)(2) = 3k − 12."}, {"title": "2. Set Equal to Zero", "detail": "3k − 12 = 0 (singular matrix has zero determinant)."}, {"title": "3. Solve for k", "detail": "k = 4."}]'::jsonb, '[{"label": "k = 4", "correct": true, "rationale": "Correct. 3(4) − 12 = 0."}, {"label": "k = −4", "correct": false, "rationale": "Incorrect. Gives 3(−4) − 12 = −24 ≠ 0."}, {"label": "k = 12", "correct": false, "rationale": "Incorrect. Gives 36 − 12 = 24 ≠ 0."}, {"label": "k = 0", "correct": false, "rationale": "Incorrect. Gives 0 − 12 = −12 ≠ 0."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000034', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · Scalar Projection', 'Vectors & Matrices · Scalar Projection · Step-by-Step Process', 'Find the scalar projection of a = (4, 0) onto b = (3, 4).', 'comp_b(a) = (a · b) / |b| = (12 + 0) / 5 = 12/5 = 2.4', 'Divide dot product a · b by the magnitude |b| of the target vector.',
  '[{"title": "1. Dot Product a · b", "detail": "4×3 + 0×4 = 12."}, {"title": "2. Magnitude |b|", "detail": "√(3² + 4²) = 5."}, {"title": "3. Divide", "detail": "12 / 5 = 2.4."}]'::jsonb, '[{"label": "12/5 (2.4)", "correct": true, "rationale": "Correct. (4·3 + 0·4)/5 = 12/5."}, {"label": "12", "correct": false, "rationale": "Incorrect. 12 is a · b, not yet divided by |b| = 5."}, {"label": "4", "correct": false, "rationale": "Incorrect. 4 is |a|, not the projection along b."}, {"label": "5/12", "correct": false, "rationale": "Incorrect. Inverts (a · b)/|b|."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000035', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · Trace of a Matrix', 'Vectors & Matrices · Trace of a Matrix · Step-by-Step Process', 'What is the trace (sum of main diagonal entries) of [[7, −2, 9], [1, 4, −5], [8, 0, −3]]?', 'tr(A) = 7 + 4 + (−3) = 8', 'Add only the top-left to bottom-right diagonal elements.',
  '[{"title": "1. Locate Main Diagonal", "detail": "Entries at (1,1), (2,2), and (3,3) are 7, 4, and −3."}, {"title": "2. Sum Diagonal Entries", "detail": "7 + 4 − 3 = 8."}, {"title": "3. Result", "detail": "Trace is 8."}]'::jsonb, '[{"label": "8", "correct": true, "rationale": "Correct. 7 + 4 + (−3) = 8."}, {"label": "11", "correct": false, "rationale": "Incorrect. Adds 3 instead of −3."}, {"label": "14", "correct": false, "rationale": "Incorrect. Adds off-diagonal entries."}, {"label": "−84", "correct": false, "rationale": "Incorrect. Multiplies diagonal elements rather than summing them."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000036', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · Position Vector Between Points', 'Vectors & Matrices · Position Vector Between Points · Step-by-Step Process', 'Given points P(1, 5) and Q(4, −1), find vector PQ⃗.', 'PQ⃗ = Q − P = (4 − 1, −1 − 5) = (3, −6)', 'Compute final minus initial coordinates: Q − P.',
  '[{"title": "1. Head Minus Tail", "detail": "Subtract coordinates of P (tail) from Q (head)."}, {"title": "2. x-Component", "detail": "4 − 1 = 3."}, {"title": "3. y-Component", "detail": "−1 − 5 = −6."}]'::jsonb, '[{"label": "(3, −6)", "correct": true, "rationale": "Correct. Q − P = (4 − 1, −1 − 5) = (3, −6)."}, {"label": "(−3, 6)", "correct": false, "rationale": "Incorrect. Computes P − Q instead of Q − P."}, {"label": "(5, 4)", "correct": false, "rationale": "Incorrect. Adds coordinates instead of subtracting."}, {"label": "(3, 4)", "correct": false, "rationale": "Incorrect. Computes −1 + 5 instead of −1 − 5."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000037', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Vectors & Matrices · Matrix Multiplication Size', 'Vectors & Matrices · Matrix Multiplication Size · Step-by-Step Process', 'If matrix A is 2 × 3 and matrix B is 3 × 5, what are the dimensions of product AB?', '(2 × 3) · (3 × 5)  ⇒  2 × 5', 'Inner numbers (3 and 3) must match; outer numbers (2 and 5) give the product size.',
  '[{"title": "1. Check Inner Dimensions", "detail": "Inner dimensions match (3 = 3), so AB is defined."}, {"title": "2. Outer Dimensions", "detail": "Product has rows of A (2) and columns of B (5)."}, {"title": "3. Product Size", "detail": "2 × 5."}]'::jsonb, '[{"label": "2 × 5", "correct": true, "rationale": "Correct. A (2×3) times B (3×5) yields a 2×5 matrix."}, {"label": "3 × 3", "correct": false, "rationale": "Incorrect. Uses the inner matching dimension instead of outer dimensions."}, {"label": "5 × 2", "correct": false, "rationale": "Incorrect. Swaps row and column counts."}, {"label": "Undefined", "correct": false, "rationale": "Incorrect. Inner dimensions 3 and 3 match, so AB exists."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000038', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Trigonometry · Pythagorean & Double-Angle', 'Trigonometry · Pythagorean & Double-Angle · Step-by-Step Process', 'If sin θ = 3/5 and θ is acute (first quadrant), what is sin(2θ)?', 'cos θ = √(1 − 9/25) = 4/5  ⇒  sin(2θ) = 2 sin θ cos θ = 2(3/5)(4/5) = 24/25', 'First find cos θ = 4/5, then use sin(2θ) = 2 sin θ cos θ.',
  '[{"title": "1. Find cos θ", "detail": "In quadrant I, cos θ = √(1 − sin²θ) = 4/5."}, {"title": "2. Double-Angle Sine", "detail": "sin(2θ) = 2 sin θ cos θ."}, {"title": "3. Evaluate", "detail": "2 × (3/5) × (4/5) = 24/25."}]'::jsonb, '[{"label": "24/25", "correct": true, "rationale": "Correct. 2 × (3/5) × (4/5) = 24/25."}, {"label": "6/5", "correct": false, "rationale": "Incorrect. Computes 2 sin θ instead of 2 sin θ cos θ."}, {"label": "7/25", "correct": false, "rationale": "Incorrect. 7/25 is cos(2θ) = cos²θ − sin²θ, not sin(2θ)."}, {"label": "12/25", "correct": false, "rationale": "Incorrect. Forgets the factor of 2 in 2 sin θ cos θ."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000039', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Coordinate Geometry · Line Slope & Perpendicularity', 'Coordinate Geometry · Line Slope & Perpendicularity · Step-by-Step Process', 'A line has slope m₁ = 3/4. What is the slope m₂ of any line perpendicular to it?', 'm₁ · m₂ = −1  ⇒  m₂ = −4/3', 'Flip the fraction and change its sign so m₁m₂ = −1.',
  '[{"title": "1. Perpendicular Slope Rule", "detail": "Perpendicular non-vertical lines have negative reciprocal slopes."}, {"title": "2. Flip and Negate", "detail": "Reciprocal of 3/4 is 4/3; negate to get −4/3."}, {"title": "3. Check Product", "detail": "(3/4)(−4/3) = −1."}]'::jsonb, '[{"label": "−4/3", "correct": true, "rationale": "Correct. (3/4) × (−4/3) = −1."}, {"label": "4/3", "correct": false, "rationale": "Incorrect. Flips the fraction but misses the negative sign."}, {"label": "−3/4", "correct": false, "rationale": "Incorrect. Negates slope without taking the reciprocal (parallel, not perpendicular)."}, {"label": "3/4", "correct": false, "rationale": "Incorrect. 3/4 gives a parallel line."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000003a', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Probability · Independent Events', 'Probability · Independent Events · Step-by-Step Process', 'A fair coin is flipped and a fair 6-sided die is rolled. What is the probability of getting Tails AND an even number?', 'P(Tails) = 1/2,  P(even) = 3/6 = 1/2  ⇒  P(Tails ∩ even) = (1/2)(1/2) = 1/4', 'Multiply probabilities of independent events for an ''AND'' intersection.',
  '[{"title": "1. Coin Probability", "detail": "P(Tails) = 1/2."}, {"title": "2. Die Even Probability", "detail": "Even faces {2, 4, 6} give 3/6 = 1/2."}, {"title": "3. Multiply Independent Events", "detail": "(1/2) × (1/2) = 1/4."}]'::jsonb, '[{"label": "1/4", "correct": true, "rationale": "Correct. (1/2) × (1/2) = 1/4."}, {"label": "1/2", "correct": false, "rationale": "Incorrect. Adds probabilities or keeps only one event''s probability."}, {"label": "3/4", "correct": false, "rationale": "Incorrect. Uses union/addition logic instead of intersection multiplication."}, {"label": "1/6", "correct": false, "rationale": "Incorrect. Miscounts even outcomes on a 6-sided die."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000003b', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Coordinate Geometry · Circle Equation Radius', 'Coordinate Geometry · Circle Equation Radius · Step-by-Step Process', 'What is the radius r of the circle x² + y² = 49?', 'x² + y² = r²  ⇒  r² = 49  ⇒  r = 7', 'Take the positive square root of the right-hand side 49.',
  '[{"title": "1. Standard Form", "detail": "Centered at origin with equation x² + y² = r²."}, {"title": "2. Match r²", "detail": "r² = 49."}, {"title": "3. Positive Radius", "detail": "r = √49 = 7."}]'::jsonb, '[{"label": "7", "correct": true, "rationale": "Correct. r² = 49 implies radius r = 7."}, {"label": "49", "correct": false, "rationale": "Incorrect. 49 is r², not radius r."}, {"label": "24.5", "correct": false, "rationale": "Incorrect. Divides 49 by 2 instead of taking the square root."}, {"label": "−7", "correct": false, "rationale": "Incorrect. Radius is a non-negative length."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000003c', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Trigonometry · Radian to Degree Conversion', 'Trigonometry · Radian to Degree Conversion · Step-by-Step Process', 'Convert 2π/3 radians into degrees.', '(2π/3) × (180° / π) = 2 × 60° = 120°', 'Replace π radians with 180°.',
  '[{"title": "1. Conversion Factor", "detail": "Multiply radians by 180°/π."}, {"title": "2. Cancel π", "detail": "(2/3) × 180°."}, {"title": "3. Compute", "detail": "360° / 3 = 120°."}]'::jsonb, '[{"label": "120°", "correct": true, "rationale": "Correct. (2/3) × 180° = 120°."}, {"label": "60°", "correct": false, "rationale": "Incorrect. 60° is π/3, missing the factor of 2."}, {"label": "240°", "correct": false, "rationale": "Incorrect. Multiplies by 4/3 instead of 2/3."}, {"label": "300°", "correct": false, "rationale": "Incorrect. 300° is 5π/3."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000003d', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Coordinate Geometry · Distance Between Two Points', 'Coordinate Geometry · Distance Between Two Points · Step-by-Step Process', 'Find the distance between A(1, 2) and B(4, 6).', 'd = √((4 − 1)² + (6 − 2)²) = √(3² + 4²) = √25 = 5', 'Use √((x₂ − x₁)² + (y₂ − y₁)²).',
  '[{"title": "1. Differences in x and y", "detail": "Δx = 4 − 1 = 3 and Δy = 6 − 2 = 4."}, {"title": "2. Sum of Squares", "detail": "3² + 4² = 9 + 16 = 25."}, {"title": "3. Square Root", "detail": "√25 = 5."}]'::jsonb, '[{"label": "5", "correct": true, "rationale": "Correct. √(3² + 4²) = 5."}, {"label": "7", "correct": false, "rationale": "Incorrect. Adds 3 + 4 = 7 instead of √(3² + 4²)."}, {"label": "25", "correct": false, "rationale": "Incorrect. Forgets the square root after summing 9 + 16."}, {"label": "√5", "correct": false, "rationale": "Incorrect. Miscomputes 9 + 16."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000003e', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Probability · Combinations (nCr)', 'Probability · Combinations (nCr) · Step-by-Step Process', 'In how many ways can a committee of 2 students be chosen from 5 students (order does not matter)?', 'C(5, 2) = 5! / (2! 3!) = (5 × 4) / (2 × 1) = 10', 'Divide permutations P(5, 2) = 20 by 2! since AB and BA are the same pair.',
  '[{"title": "1. Order-Insensitive Selection", "detail": "Choosing a subset uses combinations C(n, r), not permutations P(n, r)."}, {"title": "2. Compute Numerator & Denominator", "detail": "(5 × 4) / (2 × 1) = 20 / 2."}, {"title": "3. Result", "detail": "10 ways."}]'::jsonb, '[{"label": "10", "correct": true, "rationale": "Correct. C(5, 2) = 10."}, {"label": "20", "correct": false, "rationale": "Incorrect. 20 is P(5, 2), which counts ordered pairs as distinct."}, {"label": "25", "correct": false, "rationale": "Incorrect. Computes 5² instead of combinations."}, {"label": "6", "correct": false, "rationale": "Incorrect. Misapplies factorial formula."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000003f', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Trigonometry · Special Angle Values', 'Trigonometry · Special Angle Values · Step-by-Step Process', 'What is the exact value of cos(60°) + sin(30°)?', 'cos(60°) = 1/2  and  sin(30°) = 1/2  ⇒  1/2 + 1/2 = 1', 'Both cos(60°) and sin(30°) equal 1/2.',
  '[{"title": "1. Evaluate cos(60°)", "detail": "cos(60°) = 0.5."}, {"title": "2. Evaluate sin(30°)", "detail": "sin(30°) = 0.5."}, {"title": "3. Add Values", "detail": "0.5 + 0.5 = 1."}]'::jsonb, '[{"label": "1", "correct": true, "rationale": "Correct. 1/2 + 1/2 = 1."}, {"label": "√3", "correct": false, "rationale": "Incorrect. √3/2 is sin(60°) or cos(30°), not their sum."}, {"label": "1/2", "correct": false, "rationale": "Incorrect. Gives one half instead of summing two halves."}, {"label": "0", "correct": false, "rationale": "Incorrect. Both values are positive (+0.5)."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000040', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Coordinate Geometry · Midpoint Formula', 'Coordinate Geometry · Midpoint Formula · Step-by-Step Process', 'Find the midpoint of the segment joining (−2, 8) and (6, −4).', 'M = ((−2 + 6)/2, (8 − 4)/2) = (4/2, 4/2) = (2, 2)', 'Average the x-coordinates and average the y-coordinates separately.',
  '[{"title": "1. Average x-Coordinates", "detail": "(−2 + 6) / 2 = 2."}, {"title": "2. Average y-Coordinates", "detail": "(8 + (−4)) / 2 = 2."}, {"title": "3. Midpoint", "detail": "(2, 2)."}]'::jsonb, '[{"label": "(2, 2)", "correct": true, "rationale": "Correct. ((−2+6)/2, (8−4)/2) = (2, 2)."}, {"label": "(4, 4)", "correct": false, "rationale": "Incorrect. Sums coordinates without dividing by 2."}, {"label": "(−4, 6)", "correct": false, "rationale": "Incorrect. Subtracts endpoints instead of averaging them."}, {"label": "(2, 6)", "correct": false, "rationale": "Incorrect. Computes (8 + 4)/2 instead of (8 − 4)/2."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000041', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Probability · Complementary Event Rule', 'Probability · Complementary Event Rule · Step-by-Step Process', 'If the probability of rain tomorrow is P(R) = 0.35, what is the probability that it does NOT rain tomorrow?', 'P(R'') = 1 − P(R) = 1 − 0.35 = 0.65', 'Subtract the event''s probability from 1.',
  '[{"title": "1. Total Sample Space", "detail": "Probabilities of complementary events sum to 1."}, {"title": "2. Subtract P(R)", "detail": "1 − 0.35 = 0.65."}, {"title": "3. Result", "detail": "0.65."}]'::jsonb, '[{"label": "0.65", "correct": true, "rationale": "Correct. 1 − 0.35 = 0.65."}, {"label": "0.35", "correct": false, "rationale": "Incorrect. Gives probability of rain rather than no rain."}, {"label": "1.35", "correct": false, "rationale": "Incorrect. Probability cannot exceed 1."}, {"label": "0.75", "correct": false, "rationale": "Incorrect. Miscalculates 1 − 0.35."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000042', 'a0000000-0000-4000-8000-000000000002', null, 'Maths · NEB Grade 11–12 · Trigonometry · Fundamental Identity', 'Trigonometry · Fundamental Identity · Step-by-Step Process', 'Simplify sin²θ + cos²θ + tan²θ − sec²θ for any angle θ where tan θ and sec θ are defined.', '(sin²θ + cos²θ) − (sec²θ − tan²θ) = 1 − 1 = 0', 'Use sin²θ + cos²θ = 1 and sec²θ − tan²θ = 1.',
  '[{"title": "1. First Pythagorean Identity", "detail": "sin²θ + cos²θ = 1."}, {"title": "2. Second Pythagorean Identity", "detail": "sec²θ − tan²θ = 1."}, {"title": "3. Subtract", "detail": "1 − 1 = 0."}]'::jsonb, '[{"label": "0", "correct": true, "rationale": "Correct. 1 − 1 = 0."}, {"label": "2", "correct": false, "rationale": "Incorrect. Adds 1 + 1 instead of using sec²θ − tan²θ = 1."}, {"label": "1", "correct": false, "rationale": "Incorrect. Leaves an extra 1 after canceling."}, {"label": "2 tan²θ", "correct": false, "rationale": "Incorrect. Simplifies identities improperly."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000043', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · Le Chatelier''s Principle', 'Physical Chemistry · Le Chatelier''s Principle · Step-by-Step Process', 'For exothermic Haber synthesis N₂(g) + 3H₂(g) ⇌ 2NH₃(g) (ΔH < 0), increasing temperature at equilibrium shifts position in which direction?', 'ΔH < 0  ⇒  heat acts as a product; raising T shifts left toward reactants', 'Treat heat as a product when ΔH is negative.',
  '[{"title": "1. Exothermic Sign", "detail": "ΔH < 0 means heat is released on the product side."}, {"title": "2. Apply Heating Stress", "detail": "Raising temperature adds thermal energy to the system."}, {"title": "3. Shift Away from Heat", "detail": "Equilibrium shifts left (endothermic reverse direction) to absorb excess heat."}]'::jsonb, '[{"label": "Shifts left (toward N₂ and H₂)", "correct": true, "rationale": "Correct. Increasing temperature favors the endothermic reverse direction for ΔH < 0."}, {"label": "Shifts right (toward NH₃)", "correct": false, "rationale": "Incorrect. Shifting right releases more heat, worsening an upward temperature shift."}, {"label": "No shift occurs", "correct": false, "rationale": "Incorrect. Temperature changes equilibrium composition and K_c for reactions with ΔH ≠ 0."}, {"label": "Consumes all N₂ instantaneously", "correct": false, "rationale": "Incorrect. Reaches a new dynamic equilibrium rather than instant depletion."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000044', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · Mole & Limiting Reagent', 'Physical Chemistry · Mole & Limiting Reagent · Step-by-Step Process', 'In 2H₂(g) + O₂(g) → 2H₂O(l), if 4.0 mol H₂ and 1.0 mol O₂ are mixed, which reactant is limiting?', '1.0 mol O₂ needs 2.0 mol H₂; 4.0 mol H₂ is available  ⇒  O₂ is limiting', 'Check how much H₂ is required to react completely with 1.0 mol O₂.',
  '[{"title": "1. Stoichiometric Ratio", "detail": "1 mol O₂ reacts completely with 2 mol H₂."}, {"title": "2. Compare Available Amounts", "detail": "4.0 mol H₂ exceeds the 2.0 mol needed for all 1.0 mol O₂."}, {"title": "3. Limiting Species", "detail": "O₂ runs out first and limits product yield."}]'::jsonb, '[{"label": "O₂", "correct": true, "rationale": "Correct. 1.0 mol O₂ needs only 2.0 mol H₂, leaving 2.0 mol H₂ in excess."}, {"label": "H₂", "correct": false, "rationale": "Incorrect. 4.0 mol H₂ is in excess, not limiting."}, {"label": "Neither (exact stoichiometric match)", "correct": false, "rationale": "Incorrect. 4.0 mol H₂ with 1.0 mol O₂ is not a 2:1 ratio."}, {"label": "H₂O", "correct": false, "rationale": "Incorrect. H₂O is the product, not a starting reactant."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000045', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · pH & Strong Acids', 'Physical Chemistry · pH & Strong Acids · Step-by-Step Process', 'Assuming complete dissociation of strong monoprotic acid HCl at 0.010 M (1.0 × 10⁻² M), what is the pH?', '[H⁺] = 1.0 × 10⁻² M  ⇒  pH = −log₁₀(1.0 × 10⁻²) = 2.0', 'Take −log₁₀(0.010).',
  '[{"title": "1. Proton Concentration", "detail": "Strong HCl dissociates 100%, so [H⁺] = 10⁻² mol/L."}, {"title": "2. Apply pH Definition", "detail": "pH = −log₁₀[H⁺]."}, {"title": "3. Compute pH", "detail": "−log₁₀(10⁻²) = 2.0."}]'::jsonb, '[{"label": "2.0", "correct": true, "rationale": "Correct. −log₁₀(10⁻²) = 2.0."}, {"label": "12.0", "correct": false, "rationale": "Incorrect. 12.0 is pOH (or pH of a 0.01 M strong base), not pH of 0.01 M HCl."}, {"label": "0.01", "correct": false, "rationale": "Incorrect. Molarity is 0.01 M, whereas pH is the negative base-10 logarithm."}, {"label": "7.0", "correct": false, "rationale": "Incorrect. 7.0 is neutral water, whereas 0.01 M HCl is acidic."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000046', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · Gas Laws (Ideal Gas)', 'Physical Chemistry · Gas Laws (Ideal Gas) · Step-by-Step Process', 'A fixed amount of ideal gas at constant temperature T has its volume compressed from 6.0 L to 2.0 L. How does pressure change?', 'P₁V₁ = P₂V₂  ⇒  P₂ = P₁ × (6.0 / 2.0) = 3P₁', 'At constant temperature, pressure and volume are inversely related (Boyle''s law).',
  '[{"title": "1. Boyle''s Law", "detail": "At constant T and moles n, PV = constant."}, {"title": "2. Volume Ratio", "detail": "Volume decreases by factor 2.0/6.0 = 1/3."}, {"title": "3. Pressure Response", "detail": "Pressure increases 3-fold to 3P₁."}]'::jsonb, '[{"label": "Triples (3P₁)", "correct": true, "rationale": "Correct. Compressing volume to 1/3 at constant T triples pressure."}, {"label": "Drops to P₁ / 3", "correct": false, "rationale": "Incorrect. Compressing into a smaller space raises pressure, not lowers it."}, {"label": "Doubles (2P₁)", "correct": false, "rationale": "Incorrect. 6.0 / 2.0 = 3, not 2."}, {"label": "Unchanged", "correct": false, "rationale": "Incorrect. Pressure changes when volume changes at constant T."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000047', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · Chemical Kinetics & Catalysts', 'Physical Chemistry · Chemical Kinetics & Catalysts · Step-by-Step Process', 'How does a positive catalyst speed up a reversible chemical reaction without changing equilibrium constant K_c?', 'Lowers activation energy E_a for both forward and reverse paths equally', 'A catalyst speeds up reaching equilibrium by lowering activation energy, not by altering ΔG° or K_c.',
  '[{"title": "1. Activation Energy Barrier", "detail": "A catalyst provides an alternative pathway with lower E_a."}, {"title": "2. Equal Rate Boost", "detail": "Both forward and reverse rate constants increase by the same factor."}, {"title": "3. Equilibrium Unchanged", "detail": "Because k_f/k_r = K_c is unchanged, equilibrium position stays the same."}]'::jsonb, '[{"label": "Lowers activation energy E_a; speeds both forward and reverse rates equally", "correct": true, "rationale": "Correct. Lowering E_a accelerates reaching equilibrium without shifting K_c."}, {"label": "Increases equilibrium constant K_c permanently", "correct": false, "rationale": "Incorrect. Catalysts do not alter thermodynamic equilibrium constants."}, {"label": "Makes an endothermic reaction exothermic", "correct": false, "rationale": "Incorrect. Enthalpy change ΔH depends on initial and final states, not the catalyst."}, {"label": "Consumes itself permanently in the first step", "correct": false, "rationale": "Incorrect. A true catalyst is regenerated by the end of the reaction."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000048', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · Oxidation States', 'Physical Chemistry · Oxidation States · Step-by-Step Process', 'What is the oxidation number of manganese (Mn) in permanganate ion, MnO₄⁻?', 'x + 4(−2) = −1  ⇒  x − 8 = −1  ⇒  x = +7', 'Set Mn + 4(−2) equal to the overall ion charge −1.',
  '[{"title": "1. Assign Oxygen State", "detail": "Each O has oxidation state −2 (4 × −2 = −8)."}, {"title": "2. Ion Charge Sum", "detail": "Sum of oxidation numbers equals net charge −1."}, {"title": "3. Solve for Mn", "detail": "x − 8 = −1 → x = +7."}]'::jsonb, '[{"label": "+7", "correct": true, "rationale": "Correct. +7 + 4(−2) = −1."}, {"label": "+4", "correct": false, "rationale": "Incorrect. +4 is Mn oxidation state in MnO₂, not MnO₄⁻."}, {"label": "+2", "correct": false, "rationale": "Incorrect. +2 is Mn²⁺, not permanganate."}, {"label": "−1", "correct": false, "rationale": "Incorrect. −1 is the charge of the whole MnO₄⁻ ion."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000049', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · Electrochemistry & Cells', 'Physical Chemistry · Electrochemistry & Cells · Step-by-Step Process', 'In any electrochemical cell (galvanic or electrolytic), which process occurs at the anode?', 'Anode = site of oxidation (loss of electrons)', 'Remember ''An Ox, Red Cat''—oxidation at the anode, reduction at the cathode.',
  '[{"title": "1. Universal Anode Rule", "detail": "Oxidation always takes place at the anode."}, {"title": "2. Cathode Contrast", "detail": "Reduction always takes place at the cathode."}, {"title": "3. Electron Flow", "detail": "Electrons leave the anode through the external circuit toward the cathode."}]'::jsonb, '[{"label": "Oxidation (loss of electrons)", "correct": true, "rationale": "Correct. Oxidation always occurs at the anode."}, {"label": "Reduction (gain of electrons)", "correct": false, "rationale": "Incorrect. Reduction occurs at the cathode."}, {"label": "Neutralization without electron transfer", "correct": false, "rationale": "Incorrect. Electrode reactions involve electron transfer."}, {"label": "Condensation of water vapor only", "correct": false, "rationale": "Incorrect. Misidentifies electrochemical half-reactions."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000004a', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · Colligative Properties', 'Physical Chemistry · Colligative Properties · Step-by-Step Process', 'Adding a non-volatile solute to a pure solvent raises its boiling point (ΔT_b = K_b m). Why does boiling point increase?', 'Lower solvent vapor pressure requires higher T to reach P_ext', 'Connect boiling point elevation to how solute affects vapor pressure.',
  '[{"title": "1. Surface & Vapor Effect", "detail": "Non-volatile solute lowers solvent vapor pressure at a given T."}, {"title": "2. Boiling Condition", "detail": "Boiling begins when vapor pressure equals ambient external pressure."}, {"title": "3. Higher Temperature Needed", "detail": "A higher temperature is needed to restore that vapor pressure."}]'::jsonb, '[{"label": "Solute lowers vapor pressure, so higher T is needed to match external pressure", "correct": true, "rationale": "Correct. Lower vapor pressure raises the temperature required for boiling."}, {"label": "Solute increases vapor pressure at low temperature", "correct": false, "rationale": "Incorrect. Non-volatile solutes lower, not raise, solvent vapor pressure."}, {"label": "Solute raises atmospheric pressure in the room", "correct": false, "rationale": "Incorrect. Room pressure is external and unaffected by a small beaker."}, {"label": "Solute lowers heat capacity to zero", "correct": false, "rationale": "Incorrect. Solution heat capacity is positive."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000004b', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · Molarity & Dilution', 'Physical Chemistry · Molarity & Dilution · Step-by-Step Process', 'How many moles of NaCl are present in 250 mL (0.250 L) of a 0.40 M NaCl solution?', 'n = M × V(L) = 0.40 mol/L × 0.250 L = 0.10 mol', 'Convert 250 mL to 0.250 L and multiply by 0.40 M.',
  '[{"title": "1. Convert Volume to Liters", "detail": "250 mL = 0.250 L."}, {"title": "2. Multiply by Molarity", "detail": "n = 0.40 × 0.250 = 0.10 mol."}, {"title": "3. Result", "detail": "0.10 mol NaCl."}]'::jsonb, '[{"label": "0.10 mol", "correct": true, "rationale": "Correct. 0.40 mol/L × 0.250 L = 0.10 mol."}, {"label": "100 mol", "correct": false, "rationale": "Incorrect. Multiplies 0.40 × 250 without converting mL to L."}, {"label": "1.60 mol", "correct": false, "rationale": "Incorrect. Divides 0.40 by 0.250 instead of multiplying."}, {"label": "0.40 mol", "correct": false, "rationale": "Incorrect. 0.40 mol would be in 1.0 L, not 0.25 L."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000004c', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · Enthalpy & Hess''s Law', 'Physical Chemistry · Enthalpy & Hess''s Law · Step-by-Step Process', 'If a reaction has ΔH° = −120 kJ when written forward, what is ΔH° when the equation is reversed?', 'ΔH°_reverse = −ΔH°_forward = +120 kJ', 'Reversing a reaction equation changes the sign of ΔH°.',
  '[{"title": "1. Hess''s Law Reversal Rule", "detail": "Reversing a chemical equation flips the sign of ΔH°."}, {"title": "2. Flip Sign", "detail": "−(−120 kJ) = +120 kJ."}, {"title": "3. Energy Conservation", "detail": "Energy absorbed in reverse equals energy released forward."}]'::jsonb, '[{"label": "+120 kJ", "correct": true, "rationale": "Correct. Reversing the reaction changes ΔH° from −120 kJ to +120 kJ."}, {"label": "−120 kJ", "correct": false, "rationale": "Incorrect. Sign must flip when reversing the reaction direction."}, {"label": "+60 kJ", "correct": false, "rationale": "Incorrect. Halves magnitude without reversing sign."}, {"label": "0 kJ", "correct": false, "rationale": "Incorrect. Net enthalpy change is non-zero."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000004d', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Physical Chemistry · Buffer & Conjugate Pairs', 'Physical Chemistry · Buffer & Conjugate Pairs · Step-by-Step Process', 'Which pair forms a weak-acid buffer system in aqueous solution?', 'Weak acid + its conjugate base (e.g., CH₃COOH + CH₃COONa)', 'Look for a weak acid paired with its salt/conjugate base.',
  '[{"title": "1. Buffer Criterion", "detail": "A buffer resists pH changes using a weak acid and its conjugate base."}, {"title": "2. Neutralize Added Base/Acid", "detail": "Conjugate base neutralizes added H⁺; weak acid neutralizes added OH⁻."}, {"title": "3. Strong Electrolyte Check", "detail": "Strong acids/bases stay nearly completely dissociated and do not buffer."}]'::jsonb, '[{"label": "CH₃COOH (acetic acid) and CH₃COONa", "correct": true, "rationale": "Correct. Weak acid CH₃COOH plus conjugate base CH₃COO⁻ buffers pH."}, {"label": "HCl and NaCl", "correct": false, "rationale": "Incorrect. HCl is a strong acid, not a weak acid."}, {"label": "NaOH and KCl", "correct": false, "rationale": "Incorrect. NaOH is a strong base, not a weak acid/conjugate pair."}, {"label": "HNO₃ and KNO₃", "correct": false, "rationale": "Incorrect. HNO₃ is a strong acid."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000004e', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · Periodic Trends (Ionization)', 'Inorganic Chemistry · Periodic Trends (Ionization) · Step-by-Step Process', 'Across Period 2 from left to right (Li to Ne), first ionization energy generally increases mainly because:', 'Effective nuclear charge Z_eff increases across a period while valence shell n stays 2', 'Consider how nuclear charge changes across a period within the same valence shell.',
  '[{"title": "1. Same Principal Shell", "detail": "Valence electrons occupy the n = 2 shell across Period 2."}, {"title": "2. Rising Nuclear Charge", "detail": "Adding protons increases Z_eff pulling valence electrons inward."}, {"title": "3. More Energy Needed", "detail": "Stronger attraction requires more energy to remove an electron."}]'::jsonb, '[{"label": "Effective nuclear charge increases within the same valence shell", "correct": true, "rationale": "Correct. Higher Z_eff pulls valence electrons more tightly across Period 2."}, {"label": "Atomic radius increases sharply from Li to Ne", "correct": false, "rationale": "Incorrect. Atomic radius generally decreases across a period."}, {"label": "Number of inner electron shells doubles", "correct": false, "rationale": "Incorrect. Period 2 elements share the same inner 1s² core."}, {"label": "Electrons move farther from the nucleus", "correct": false, "rationale": "Incorrect. Stronger attraction pulls electron density closer."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000004f', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · VSEPR Molecular Geometry', 'Inorganic Chemistry · VSEPR Molecular Geometry · Step-by-Step Process', 'Using VSEPR theory, what is the molecular geometry of BF₃ (boron trifluoride, three bonding pairs, zero lone pairs on B)?', '3 bonding pairs + 0 lone pairs on central B  ⇒  trigonal planar (120°)', 'Three bonding pairs and zero lone pairs around a central atom give 120° planar symmetry.',
  '[{"title": "1. Count Electron Domains on B", "detail": "Three B−F single bonds and no lone pairs give 3 regions of electron density."}, {"title": "2. Minimize Repulsion", "detail": "Three domains spread 120° apart in one plane."}, {"title": "3. Geometry Name", "detail": "Trigonal planar."}]'::jsonb, '[{"label": "Trigonal planar", "correct": true, "rationale": "Correct. Three bonding domains and zero lone pairs around B yield trigonal planar geometry."}, {"label": "Tetrahedral", "correct": false, "rationale": "Incorrect. Tetrahedral requires four electron domains (like CH₄)."}, {"label": "Linear", "correct": false, "rationale": "Incorrect. Linear applies to two domains or two-atom species."}, {"label": "Trigonal pyramidal", "correct": false, "rationale": "Incorrect. Trigonal pyramidal has three bonds plus one lone pair (like NH₃)."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000050', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · Chemical Bonding & Electronegativity', 'Inorganic Chemistry · Chemical Bonding & Electronegativity · Step-by-Step Process', 'Which bond is most polar covalent among H−F, H−Cl, H−Br, and H−I?', 'Δχ is largest for H−F because fluorine is the most electronegative element', 'Pick the halogen with the highest electronegativity.',
  '[{"title": "1. Compare Electronegativity χ", "detail": "Fluorine has the highest electronegativity on the Pauling scale."}, {"title": "2. Bond Polarity Criterion", "detail": "Larger electronegativity difference Δχ between bonded atoms means greater polarity."}, {"title": "3. Most Polar", "detail": "H−F."}]'::jsonb, '[{"label": "H−F", "correct": true, "rationale": "Correct. Fluorine''s high electronegativity gives H−F the largest bond polarity."}, {"label": "H−I", "correct": false, "rationale": "Incorrect. Iodine has the lowest electronegativity among the four halogens."}, {"label": "H−Br", "correct": false, "rationale": "Incorrect. Bromine is less electronegative than chlorine and fluorine."}, {"label": "All are non-polar", "correct": false, "rationale": "Incorrect. Halogens pull electron density toward themselves, creating dipole moments."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000051', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · Group 1 & Group 2 Reactivity', 'Inorganic Chemistry · Group 1 & Group 2 Reactivity · Step-by-Step Process', 'Down Group 1 (alkali metals from Li to Cs), why does reactivity with water increase?', 'Larger atomic radius & lower ionization energy make losing the ns¹ electron easier', 'Relate ease of losing the outermost electron to ionization energy down a group.',
  '[{"title": "1. Outer s¹ Electron", "detail": "Alkali metals react by losing their single valence s electron."}, {"title": "2. Trend Down Group", "detail": "Atomic size grows and ionization energy decreases from Li to Cs."}, {"title": "3. Easier Electron Loss", "detail": "Lower ionization energy increases reducing reactivity."}]'::jsonb, '[{"label": "Ionization energy decreases down the group, making valence electron loss easier", "correct": true, "rationale": "Correct. Lower ionization energy down Group 1 increases reactivity."}, {"label": "Ionization energy increases sharply down the group", "correct": false, "rationale": "Incorrect. Ionization energy decreases, not increases, down a group."}, {"label": "Valence shell gains electrons instead of losing them", "correct": false, "rationale": "Incorrect. Alkali metals form +1 cations by losing an electron."}, {"label": "Atomic radius shrinks down the group", "correct": false, "rationale": "Incorrect. Adding electron shells increases atomic radius down the group."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000052', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · Intermolecular Forces', 'Inorganic Chemistry · Intermolecular Forces · Step-by-Step Process', 'Why does H₂O have a much higher boiling point than H₂S despite H₂S having a larger molar mass?', 'Strong intermolecular hydrogen bonding in H₂O vs. weaker dipole-dipole/dispersion in H₂S', 'Compare intermolecular attraction strength (hydrogen bonding vs. van der Waals/dipole).',
  '[{"title": "1. Hydrogen Bonding Requirement", "detail": "O is small and highly electronegative, enabling strong O−H···O hydrogen bonds."}, {"title": "2. Sulfur Comparison", "detail": "S is larger and less electronegative, so H₂S lacks strong hydrogen bonding."}, {"title": "3. Boiling Point Impact", "detail": "More energy is required to separate H₂O molecules into gas."}]'::jsonb, '[{"label": "Strong intermolecular hydrogen bonding in H₂O", "correct": true, "rationale": "Correct. Hydrogen bonding in H₂O requires extra energy to vaporize."}, {"label": "H₂O has stronger covalent bonds broken during boiling", "correct": false, "rationale": "Incorrect. Boiling overcomes intermolecular forces, not covalent O−H bonds."}, {"label": "H₂S is an ionic solid at room temperature", "correct": false, "rationale": "Incorrect. H₂S is a molecular gas at room temperature."}, {"label": "Molar mass alone always makes boiling point lower", "correct": false, "rationale": "Incorrect. Intermolecular attraction strength dominates here."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000053', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · Acids, Bases & Amphoteric Oxides', 'Inorganic Chemistry · Acids, Bases & Amphoteric Oxides · Step-by-Step Process', 'Which oxide is amphoteric (reacts with both strong acids and strong bases)?', 'Al₂O₃ reacts with both HCl (acid) and NaOH (base)', 'Look for a metal oxide that reacts with both acids and bases.',
  '[{"title": "1. Definition of Amphoteric", "detail": "An amphoteric substance reacts with both acids and bases."}, {"title": "2. Check Candidates", "detail": "Al₂O₃ is a classic amphoteric oxide studied in NEB chemistry."}, {"title": "3. Contrast", "detail": "Na₂O is basic; CO₂ and SO₃ are acidic."}]'::jsonb, '[{"label": "Al₂O₃", "correct": true, "rationale": "Correct. Al₂O₃ reacts with both acids and bases."}, {"label": "SO₃", "correct": false, "rationale": "Incorrect. SO₃ is an acidic non-metal oxide."}, {"label": "Na₂O", "correct": false, "rationale": "Incorrect. Na₂O is primarily a basic oxide."}, {"label": "CO₂", "correct": false, "rationale": "Incorrect. CO₂ is an acidic oxide."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000054', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · Hybridization', 'Inorganic Chemistry · Hybridization · Step-by-Step Process', 'What is the hybridization of the central carbon atom in methane (CH₄)?', '4 equivalent C−H σ bonds  ⇒  sp³ hybridization (109.5°)', 'Count four single bonds around carbon with no lone pairs.',
  '[{"title": "1. Count Sigma Bonds & Lone Pairs", "detail": "Carbon in CH₄ forms 4 single bonds and 0 lone pairs."}, {"title": "2. Combine Orbitals", "detail": "One 2s + three 2p orbitals mix to form four sp³ hybrid orbitals."}, {"title": "3. Shape", "detail": "Tetrahedral with 109.5° bond angles."}]'::jsonb, '[{"label": "sp³", "correct": true, "rationale": "Correct. Four bonding domains around C correspond to sp³ hybridization."}, {"label": "sp²", "correct": false, "rationale": "Incorrect. sp² corresponds to three electron domains (like ethene or BF₃)."}, {"label": "sp", "correct": false, "rationale": "Incorrect. sp corresponds to two electron domains (like ethyne)."}, {"label": "unhybridized p only", "correct": false, "rationale": "Incorrect. Four equivalent tetrahedral bonds involve sp³ hybrids."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000055', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · Halogens & Oxidizing Power', 'Inorganic Chemistry · Halogens & Oxidizing Power · Step-by-Step Process', 'Among F₂, Cl₂, Br₂, and I₂, which halogen is the strongest oxidizing agent?', 'F₂ has the highest reduction potential / tendency to gain electrons', 'Oxidizing power of halogens decreases going down Group 17.',
  '[{"title": "1. Oxidizing Agent Meaning", "detail": "A strong oxidizing agent readily gains electrons (is itself reduced)."}, {"title": "2. Halogen Trend", "detail": "Oxidizing strength decreases down Group 17 from F₂ to I₂."}, {"title": "3. Strongest", "detail": "F₂."}]'::jsonb, '[{"label": "F₂", "correct": true, "rationale": "Correct. F₂ is the strongest oxidizing agent among the halogens."}, {"label": "I₂", "correct": false, "rationale": "Incorrect. I₂ is the weakest oxidizing agent of the four."}, {"label": "Br₂", "correct": false, "rationale": "Incorrect. Br₂ is weaker than F₂ and Cl₂."}, {"label": "All have equal oxidizing power", "correct": false, "rationale": "Incorrect. Oxidizing strength varies markedly down Group 17."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000056', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · Solubility & Precipitation', 'Inorganic Chemistry · Solubility & Precipitation · Step-by-Step Process', 'Mixing aqueous AgNO₃ with aqueous NaCl produces a white precipitate of which compound?', 'Ag⁺(aq) + Cl⁻(aq)  →  AgCl(s)↓', 'Silver halides like AgCl precipitate from aqueous solution.',
  '[{"title": "1. Identify Ions Present", "detail": "AgNO₃ gives Ag⁺ and NO₃⁻; NaCl gives Na⁺ and Cl⁻."}, {"title": "2. Check Solubility", "detail": "AgCl is sparingly soluble / insoluble in water, forming a white precipitate."}, {"title": "3. Spectator Ions", "detail": "Na⁺ and NO₃⁻ remain dissolved."}]'::jsonb, '[{"label": "AgCl", "correct": true, "rationale": "Correct. Ag⁺ and Cl⁻ combine to form white precipitate AgCl."}, {"label": "NaNO₃", "correct": false, "rationale": "Incorrect. Alkali metal nitrates are soluble in water."}, {"label": "AgNa", "correct": false, "rationale": "Incorrect. Metals do not form a simple ionic precipitate this way in water."}, {"label": "Cl₂ gas", "correct": false, "rationale": "Incorrect. Simple metathesis gives AgCl precipitate, not Cl₂ gas."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000057', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · Transition Elements & Colors', 'Inorganic Chemistry · Transition Elements & Colors · Step-by-Step Process', 'Why do many transition metal compounds appear colored in aqueous solution?', 'Partially filled d orbitals allow d–d electronic transitions absorbing visible light', 'Connect transition metal color to d-orbital energy transitions.',
  '[{"title": "1. Crystal Field Splitting", "detail": "Ligands split d orbitals into different energy levels."}, {"title": "2. Light Absorption", "detail": "Electrons absorb visible photons of energy ΔE to jump between d levels."}, {"title": "3. Complementary Color", "detail": "Transmitted/reflected light shows the complementary color."}]'::jsonb, '[{"label": "Electronic transitions between split d orbitals absorb visible light", "correct": true, "rationale": "Correct. d–d transitions in partially filled d subshells absorb visible wavelengths."}, {"label": "Nuclear decay inside every metal ion", "correct": false, "rationale": "Incorrect. Color arises from valence/d-electron transitions, not nuclear decay."}, {"label": "Complete absence of electrons in d orbitals", "correct": false, "rationale": "Incorrect. d⁰ ions like Sc³⁺ are typically colorless."}, {"label": "Reflection of ultraviolet rays only", "correct": false, "rationale": "Incorrect. Visible light absorption produces visible colors."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000058', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Inorganic Chemistry · Ammonia & Lewis Bases', 'Inorganic Chemistry · Ammonia & Lewis Bases · Step-by-Step Process', 'In the reaction BF₃ + :NH₃ → F₃B←NH₃, NH₃ acts as a Lewis base because it:', 'Lewis base = electron-pair donor; Lewis acid = electron-pair acceptor', 'Recall Lewis acid (electron-pair acceptor) vs. Lewis base (electron-pair donor).',
  '[{"title": "1. Lone Pair on Nitrogen", "detail": "NH₃ has an unshared electron pair on N."}, {"title": "2. Coordinate Bond Formation", "detail": "NH₃ donates that electron pair into BF₃''s vacant orbital."}, {"title": "3. Lewis Definition", "detail": "Donating an electron pair defines a Lewis base."}]'::jsonb, '[{"label": "Donates an electron pair to form a coordinate covalent bond", "correct": true, "rationale": "Correct. A Lewis base donates an electron pair."}, {"label": "Accepts an electron pair from BF₃", "correct": false, "rationale": "Incorrect. BF₃ accepts the electron pair (Lewis acid)."}, {"label": "Increases proton count in the nucleus", "correct": false, "rationale": "Incorrect. Chemical reactions do not change nuclear proton numbers."}, {"label": "Acts as an inert noble gas", "correct": false, "rationale": "Incorrect. NH₃ forms a coordinate adduct with BF₃."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000059', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · Alkanes & Free-Radical Halogenation', 'Organic Chemistry · Alkanes & Free-Radical Halogenation · Step-by-Step Process', 'Free-radical chlorination of methane (CH₄ + Cl₂ under UV light) proceeds through three main stages: initiation, propagation, and:', 'Initiation → Propagation (chain) → Termination (radical coupling)', 'Name the third stage of a radical chain reaction after initiation and propagation.',
  '[{"title": "1. Initiation", "detail": "UV light homolyzes Cl₂ into two Cl· radicals."}, {"title": "2. Propagation", "detail": "Radicals abstract H and Cl to sustain the chain."}, {"title": "3. Termination", "detail": "Radicals pair up to end chain propagation."}]'::jsonb, '[{"label": "Termination", "correct": true, "rationale": "Correct. Radical chain mechanisms consist of initiation, propagation, and termination."}, {"label": "Saponification", "correct": false, "rationale": "Incorrect. Saponification is ester hydrolysis with base to make soap."}, {"label": "Polymerization cross-linking only", "correct": false, "rationale": "Incorrect. Radical coupling/scavenging terminates the chain."}, {"label": "Sublimation", "correct": false, "rationale": "Incorrect. Sublimation is a physical solid-to-gas phase change."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000005a', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · Markovnikov''s Rule in Alkenes', 'Organic Chemistry · Markovnikov''s Rule in Alkenes · Step-by-Step Process', 'When propene (CH₃CH=CH₂) undergoes electrophilic addition of HBr, which major product forms according to Markovnikov''s rule?', 'H adds to CH₂ (more H''s) and Br adds to CH (more substituted carbon)  ⇒  2-bromopropane', 'In unsymmetrical alkene + HX addition, H attaches to the carbon already holding more hydrogens.',
  '[{"title": "1. Protonation Step", "detail": "H⁺ adds to terminal C1 to form the more stable secondary carbocation at C2."}, {"title": "2. Nucleophilic Attack", "detail": "Br⁻ attacks the secondary carbocation center."}, {"title": "3. Major Product", "detail": "2-bromopropane (CH₃CHBrCH₃)."}]'::jsonb, '[{"label": "2-bromopropane", "correct": true, "rationale": "Correct. Secondary carbocation formation yields 2-bromopropane as major product."}, {"label": "1-bromopropane (under standard ionic HX)", "correct": false, "rationale": "Incorrect. 2-bromopropane predominates via the more stable secondary carbocation."}, {"label": "Propane", "correct": false, "rationale": "Incorrect. Addition of HBr introduces bromine, not just H₂."}, {"label": "Propyne", "correct": false, "rationale": "Incorrect. Addition saturates the double bond rather than forming a triple bond."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000005b', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · Structural Isomerism', 'Organic Chemistry · Structural Isomerism · Step-by-Step Process', 'How many structural (constitutional) alkane isomers have the molecular formula C₅H₁₂ (pentane)?', 'n-pentane, isopentane (2-methylbutane), and neopentane (2,2-dimethylpropane)  ⇒  3 isomers', 'Count distinct branching patterns for five carbons and twelve hydrogens.',
  '[{"title": "1. Straight Chain", "detail": "5-carbon unbranched chain: pentane."}, {"title": "2. One-Methyl Branch", "detail": "4-carbon chain with a methyl group: 2-methylbutane."}, {"title": "3. Two-Methyl Branch", "detail": "3-carbon chain with two methyls on C2: 2,2-dimethylpropane (3 total)."}]'::jsonb, '[{"label": "3", "correct": true, "rationale": "Correct. C₅H₁₂ has 3 constitutional isomers: pentane, 2-methylbutane, and 2,2-dimethylpropane."}, {"label": "2", "correct": false, "rationale": "Incorrect. Misses one of the three branched/unbranched arrangements."}, {"label": "5", "correct": false, "rationale": "Incorrect. Five is the carbon count, not the isomer count."}, {"label": "1", "correct": false, "rationale": "Incorrect. C₄H₁₀ is the first alkane with multiple constitutional isomers."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000005c', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · Aldehydes vs Ketones (Tollens)', 'Organic Chemistry · Aldehydes vs Ketones (Tollens) · Step-by-Step Process', 'Which functional group test distinguishes a typical aldehyde from a ketone using ammoniacal silver nitrate [Ag(NH₃)₂]⁺?', 'Aldehydes reduce [Ag(NH₃)₂]⁺ to metallic Ag (silver mirror); most ketones do not', 'Aldehydes are easily oxidized to carboxylic acids; ketones resist mild oxidation.',
  '[{"title": "1. Mild Oxidizing Agent", "detail": "Tollens'' reagent is a mild oxidant that oxidizes aldehydes to carboxylates."}, {"title": "2. Silver Reduction", "detail": "Ag⁺ is reduced to elemental Ag, depositing a silver mirror."}, {"title": "3. Ketone Contrast", "detail": "Ketones resist oxidation by Tollens'' reagent."}]'::jsonb, '[{"label": "Tollens'' test (forms a silver mirror with aldehydes)", "correct": true, "rationale": "Correct. Aldehydes reduce Tollens'' reagent to metallic silver."}, {"label": "Lucas test for tertiary vs primary alcohols", "correct": false, "rationale": "Incorrect. Lucas test distinguishes alcohol classes, not aldehydes vs ketones."}, {"label": "Bromine water decolorization for alkanes", "correct": false, "rationale": "Incorrect. Alkanes do not rapidly decolorize Br₂ in the dark."}, {"label": "Sodium bicarbonate effervescence for alkanes", "correct": false, "rationale": "Incorrect. Alkanes do not react with NaHCO₃."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000005d', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · Carboxylic Acids & Esterification', 'Organic Chemistry · Carboxylic Acids & Esterification · Step-by-Step Process', 'Heating a carboxylic acid with an alcohol in the presence of a trace strong acid catalyst (Fischer esterification) produces:', 'R−COOH + R''−OH  ⇌  R−COOR'' + H₂O', 'Acid + alcohol condensation yields an ester plus water.',
  '[{"title": "1. Functional Groups", "detail": "Carboxylic acid (−COOH) reacts with alcohol (−OH)."}, {"title": "2. Condensation", "detail": "Forms an ester linkage (−COO−) and eliminates water."}, {"title": "3. Reversible Equilibrium", "detail": "Acid-catalyzed esterification is reversible."}]'::jsonb, '[{"label": "An ester and water", "correct": true, "rationale": "Correct. Esterification forms an ester and H₂O."}, {"label": "An alkane and CO₂ only", "correct": false, "rationale": "Incorrect. That describes decarboxylation, not esterification."}, {"label": "An amine and H₂", "correct": false, "rationale": "Incorrect. Carboxylic acid + alcohol forms an ester, not an amine."}, {"label": "A salt with no organic product", "correct": false, "rationale": "Incorrect. An organic ester is the main product."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000005e', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · Aromaticity & Benzene', 'Organic Chemistry · Aromaticity & Benzene · Step-by-Step Process', 'Why does benzene (C₆H₆) undergo electrophilic substitution rather than addition under mild conditions?', 'Delocalized π ring stabilization (aromaticity) is preserved by substitution', 'Think about preserving the stabilized π-electron ring of benzene.',
  '[{"title": "1. Aromatic Stabilization", "detail": "Cyclic delocalized π electrons give benzene extra stability."}, {"title": "2. Addition Penalty", "detail": "Addition breaks aromatic π delocalization."}, {"title": "3. Substitution Advantage", "detail": "Electrophilic substitution replaces H while restoring the aromatic ring."}]'::jsonb, '[{"label": "Substitution preserves the stable aromatic π ring", "correct": true, "rationale": "Correct. Aromaticity is restored after electrophilic substitution."}, {"label": "Benzene has no π electrons", "correct": false, "rationale": "Incorrect. Benzene has six delocalized π electrons."}, {"label": "Addition increases aromatic resonance energy", "correct": false, "rationale": "Incorrect. Addition destroys aromaticity."}, {"label": "Benzene is an alkane with only single bonds", "correct": false, "rationale": "Incorrect. Benzene has delocalized π bonding across its six-membered ring."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000005f', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · IUPAC Nomenclature', 'Organic Chemistry · IUPAC Nomenclature · Step-by-Step Process', 'What is the IUPAC name of CH₃−CH₂−CH₂−OH?', '3-carbon chain with −OH on carbon 1  ⇒  propan-1-ol', 'Count three carbons and give the −OH group the lowest possible number (1).',
  '[{"title": "1. Longest Chain with −OH", "detail": "Three carbons in a row = propane root."}, {"title": "2. Numbering Priority", "detail": "Number from the end nearest −OH so −OH gets locant 1."}, {"title": "3. Name", "detail": "Propan-1-ol."}]'::jsonb, '[{"label": "Propan-1-ol", "correct": true, "rationale": "Correct. Three-carbon alcohol with −OH at C1 is propan-1-ol."}, {"label": "Propan-2-ol", "correct": false, "rationale": "Incorrect. −OH is at the end carbon (C1), not the middle carbon (C2)."}, {"label": "Butan-1-ol", "correct": false, "rationale": "Incorrect. There are 3 carbons, not 4."}, {"label": "Ethanol", "correct": false, "rationale": "Incorrect. Ethanol has 2 carbons."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000060', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · Alkene Hydrogenation', 'Organic Chemistry · Alkene Hydrogenation · Step-by-Step Process', 'Catalytic hydrogenation of ethene (CH₂=CH₂ + H₂ over Ni/Pd/Pt) converts the double bond into:', 'CH₂=CH₂ + H₂  ──[Ni/Pt/Pd]──▶  CH₃−CH₃ (ethane)', 'Adding H₂ across C=C saturates the double bond into a single bond.',
  '[{"title": "1. Addition of H₂", "detail": "Two hydrogen atoms add across the C=C π bond."}, {"title": "2. Saturation", "detail": "C=C becomes a C−C single bond."}, {"title": "3. Product", "detail": "Ethane (saturated alkane)."}]'::jsonb, '[{"label": "Ethane (CH₃CH₃)", "correct": true, "rationale": "Correct. Hydrogenation of ethene produces ethane."}, {"label": "Ethyne (C₂H₂)", "correct": false, "rationale": "Incorrect. Ethyne has a triple bond with fewer hydrogens."}, {"label": "Ethanoic acid", "correct": false, "rationale": "Incorrect. Hydrogenation adds H₂; it does not form a carboxylic acid."}, {"label": "Methane", "correct": false, "rationale": "Incorrect. Carbon chain length remains two carbons."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000061', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · Amines & Basicity', 'Organic Chemistry · Amines & Basicity · Step-by-Step Process', 'Why do amines (R−NH₂) act as Brønsted-Lowry bases in water?', 'R−NH₂ + H₂O  ⇌  R−NH₃⁺ + OH⁻  (lone pair on N accepts H⁺)', 'A Brønsted-Lowry base accepts a proton (H⁺).',
  '[{"title": "1. Nitrogen Lone Pair", "detail": "The nitrogen atom in an amine carries a lone pair of electrons."}, {"title": "2. Proton Acceptance", "detail": "It accepts H⁺ from water to form an alkylammonium ion."}, {"title": "3. Hydroxide Generation", "detail": "Generates OH⁻, making the solution basic."}]'::jsonb, '[{"label": "Nitrogen''s lone pair accepts a proton (H⁺) from water", "correct": true, "rationale": "Correct. Proton acceptance via the N lone pair is basic behavior."}, {"label": "Amines donate H⁺ to make strong mineral acids", "correct": false, "rationale": "Incorrect. Amines accept H⁺ rather than acting as strong acids."}, {"label": "Amines contain no nitrogen atoms", "correct": false, "rationale": "Incorrect. Amines are organic nitrogen derivatives."}, {"label": "They precipitate as noble gases", "correct": false, "rationale": "Incorrect. Protonation forms ammonium ions in solution."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000062', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · Oxidation of Primary Alcohols', 'Organic Chemistry · Oxidation of Primary Alcohols · Step-by-Step Process', 'Controlled oxidation of a primary alcohol (R−CH₂OH) first yields which functional group?', 'R−CH₂OH  ──[oxidation]──▶  R−CHO (aldehyde)  ──▶  R−COOH (carboxylic acid)', 'Primary alcohols oxidize to aldehydes first, whereas secondary alcohols oxidize to ketones.',
  '[{"title": "1. Primary Alcohol Structure", "detail": "The −OH carbon is attached to at least two hydrogens and one R group."}, {"title": "2. First Oxidation Stage", "detail": "Forms an aldehyde (−CHO)."}, {"title": "3. Further Oxidation", "detail": "Can oxidize further to a carboxylic acid (−COOH)."}]'::jsonb, '[{"label": "Aldehyde (−CHO)", "correct": true, "rationale": "Correct. Primary alcohols oxidize first to aldehydes."}, {"label": "Ketone as first step", "correct": false, "rationale": "Incorrect. Ketones come from oxidizing secondary alcohols, not primary."}, {"label": "Saturated alkane", "correct": false, "rationale": "Incorrect. Oxidation increases oxygen/oxidation state rather than reducing to an alkane."}, {"label": "Noble gas salt", "correct": false, "rationale": "Incorrect. Not an organic oxidation product."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000063', 'a0000000-0000-4000-8000-000000000003', null, 'Chemistry · NEB Grade 11–12 · Organic Chemistry · Polymerization Types', 'Organic Chemistry · Polymerization Types · Step-by-Step Process', 'Polyethene formed from ethene monomers (n CH₂=CH₂ → −[CH₂−CH₂]ₙ−) is an example of:', 'Addition polymerization of unsaturated alkene monomers without small-molecule loss', 'Alkene monomers linking via π-bond opening without losing small molecules form addition polymers.',
  '[{"title": "1. Unsaturated Monomer", "detail": "Ethene contains a C=C double bond."}, {"title": "2. Chain Addition", "detail": "Monomers join by opening π bonds into single C−C bonds."}, {"title": "3. Polymer Class", "detail": "Addition polymer."}]'::jsonb, '[{"label": "Addition polymerization", "correct": true, "rationale": "Correct. Ethene polymerizes by addition across its double bond."}, {"label": "Ionic ionic-lattice crystallization", "correct": false, "rationale": "Incorrect. Polyethene is a covalent macromolecular polymer."}, {"label": "Radioactive fission", "correct": false, "rationale": "Incorrect. Polymerization is chemical chain growth, not nuclear fission."}, {"label": "Neutralization titration", "correct": false, "rationale": "Incorrect. No acid-base neutralization is occurring."}]'::jsonb, 'intermediate', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000064', 'a0000000-0000-4000-8000-000000000004', null, 'Biology · NEB Grade 11–12 · Cell · Cell Structure & Function', 'Cell · Step-by-Step Process', 'Which organelle is known as the powerhouse of the cell?', '', 'Think about the main role of each cell structure.',
  '[{"title": "Key Idea", "detail": "Mitochondria carry out cellular respiration, producing ATP that powers cell activities."}, {"title": "Recall", "detail": "Mitochondrion is the correct choice."}]'::jsonb, '[{"label": "Mitochondrion", "correct": true, "rationale": "Correct. Mitochondria carry out cellular respiration, producing ATP that powers cell activities."}, {"label": "Nucleus", "correct": false, "rationale": "Incorrect. Mitochondria carry out cellular respiration, producing ATP that powers cell activities."}, {"label": "Ribosome", "correct": false, "rationale": "Incorrect. Mitochondria carry out cellular respiration, producing ATP that powers cell activities."}, {"label": "Golgi apparatus", "correct": false, "rationale": "Incorrect. Mitochondria carry out cellular respiration, producing ATP that powers cell activities."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000065', 'a0000000-0000-4000-8000-000000000004', null, 'Biology · NEB Grade 11–12 · Cell · Cell Structure & Function', 'Cell · Step-by-Step Process', 'What is the main function of the cell membrane?', '', 'Think about the main role of each cell structure.',
  '[{"title": "Key Idea", "detail": "The phospholipid bilayer is selectively permeable, regulating transport in and out of the cell."}, {"title": "Recall", "detail": "Selective permeability controlling what enters and exits the cell is the correct choice."}]'::jsonb, '[{"label": "Selective permeability controlling what enters and exits the cell", "correct": true, "rationale": "Correct. The phospholipid bilayer is selectively permeable, regulating transport in and out of the cell."}, {"label": "Producing proteins for the cell", "correct": false, "rationale": "Incorrect. The phospholipid bilayer is selectively permeable, regulating transport in and out of the cell."}, {"label": "Storing genetic material", "correct": false, "rationale": "Incorrect. The phospholipid bilayer is selectively permeable, regulating transport in and out of the cell."}, {"label": "Generating ATP through respiration", "correct": false, "rationale": "Incorrect. The phospholipid bilayer is selectively permeable, regulating transport in and out of the cell."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000066', 'a0000000-0000-4000-8000-000000000004', null, 'Biology · NEB Grade 11–12 · Cell · Cell Structure & Function', 'Cell · Step-by-Step Process', 'Which part of the cell contains genetic material (DNA) in eukaryotic cells?', '', 'Think about the main role of each cell structure.',
  '[{"title": "Key Idea", "detail": "The nucleus houses DNA and directs cell activities such as growth and division."}, {"title": "Recall", "detail": "Nucleus is the correct choice."}]'::jsonb, '[{"label": "Nucleus", "correct": true, "rationale": "Correct. The nucleus houses DNA and directs cell activities such as growth and division."}, {"label": "Mitochondrion", "correct": false, "rationale": "Incorrect. The nucleus houses DNA and directs cell activities such as growth and division."}, {"label": "Ribosome", "correct": false, "rationale": "Incorrect. The nucleus houses DNA and directs cell activities such as growth and division."}, {"label": "Lysosome", "correct": false, "rationale": "Incorrect. The nucleus houses DNA and directs cell activities such as growth and division."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000067', 'a0000000-0000-4000-8000-000000000004', null, 'Biology · NEB Grade 11–12 · Cell · Cell Structure & Function', 'Cell · Step-by-Step Process', 'Which cell structure is present in plant cells but absent in animal cells?', '', 'Think about the main role of each cell structure.',
  '[{"title": "Key Idea", "detail": "Plant cells have a rigid cellulose cell wall for support and protection; animal cells do not."}, {"title": "Recall", "detail": "Cell wall is the correct choice."}]'::jsonb, '[{"label": "Cell wall", "correct": true, "rationale": "Correct. Plant cells have a rigid cellulose cell wall for support and protection; animal cells do not."}, {"label": "Cell membrane", "correct": false, "rationale": "Incorrect. Plant cells have a rigid cellulose cell wall for support and protection; animal cells do not."}, {"label": "Mitochondrion", "correct": false, "rationale": "Incorrect. Plant cells have a rigid cellulose cell wall for support and protection; animal cells do not."}, {"label": "Ribosome", "correct": false, "rationale": "Incorrect. Plant cells have a rigid cellulose cell wall for support and protection; animal cells do not."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000068', 'a0000000-0000-4000-8000-000000000004', null, 'Biology · NEB Grade 11–12 · Cell · Cell Structure & Function', 'Cell · Step-by-Step Process', 'What is the process by which cells divide to produce two identical daughter cells?', '', 'Think about the main role of each cell structure.',
  '[{"title": "Key Idea", "detail": "Mitosis produces two genetically identical diploid cells for growth and repair."}, {"title": "Recall", "detail": "Mitosis is the correct choice."}]'::jsonb, '[{"label": "Mitosis", "correct": true, "rationale": "Correct. Mitosis produces two genetically identical diploid cells for growth and repair."}, {"label": "Meiosis", "correct": false, "rationale": "Incorrect. Mitosis produces two genetically identical diploid cells for growth and repair."}, {"label": "Osmosis", "correct": false, "rationale": "Incorrect. Mitosis produces two genetically identical diploid cells for growth and repair."}, {"label": "Diffusion", "correct": false, "rationale": "Incorrect. Mitosis produces two genetically identical diploid cells for growth and repair."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-000000000069', 'a0000000-0000-4000-8000-000000000004', null, 'Biology · NEB Grade 11–12 · Cell · Cell Structure & Function', 'Cell · Step-by-Step Process', 'Ribosomes are responsible for which cellular process?', '', 'Think about the main role of each cell structure.',
  '[{"title": "Key Idea", "detail": "Ribosomes translate mRNA into proteins by assembling amino acids."}, {"title": "Recall", "detail": "Protein synthesis is the correct choice."}]'::jsonb, '[{"label": "Protein synthesis", "correct": true, "rationale": "Correct. Ribosomes translate mRNA into proteins by assembling amino acids."}, {"label": "Lipid storage", "correct": false, "rationale": "Incorrect. Ribosomes translate mRNA into proteins by assembling amino acids."}, {"label": "Photosynthesis", "correct": false, "rationale": "Incorrect. Ribosomes translate mRNA into proteins by assembling amino acids."}, {"label": "Waste digestion", "correct": false, "rationale": "Incorrect. Ribosomes translate mRNA into proteins by assembling amino acids."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000006a', 'a0000000-0000-4000-8000-000000000004', null, 'Biology · NEB Grade 11–12 · Cell · Cell Structure & Function', 'Cell · Step-by-Step Process', 'What is the movement of water across a selectively permeable membrane called?', '', 'Think about the main role of each cell structure.',
  '[{"title": "Key Idea", "detail": "Osmosis is the diffusion of water from low to high solute concentration across a membrane."}, {"title": "Recall", "detail": "Osmosis is the correct choice."}]'::jsonb, '[{"label": "Osmosis", "correct": true, "rationale": "Correct. Osmosis is the diffusion of water from low to high solute concentration across a membrane."}, {"label": "Active transport", "correct": false, "rationale": "Incorrect. Osmosis is the diffusion of water from low to high solute concentration across a membrane."}, {"label": "Phagocytosis", "correct": false, "rationale": "Incorrect. Osmosis is the diffusion of water from low to high solute concentration across a membrane."}, {"label": "Endocytosis", "correct": false, "rationale": "Incorrect. Osmosis is the diffusion of water from low to high solute concentration across a membrane."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000006b', 'a0000000-0000-4000-8000-000000000004', null, 'Biology · NEB Grade 11–12 · Cell · Cell Structure & Function', 'Cell · Step-by-Step Process', 'Which organelle packages and modifies proteins for secretion?', '', 'Think about the main role of each cell structure.',
  '[{"title": "Key Idea", "detail": "The Golgi apparatus modifies, sorts, and packages proteins and lipids for transport."}, {"title": "Recall", "detail": "Golgi apparatus is the correct choice."}]'::jsonb, '[{"label": "Golgi apparatus", "correct": true, "rationale": "Correct. The Golgi apparatus modifies, sorts, and packages proteins and lipids for transport."}, {"label": "Nucleolus", "correct": false, "rationale": "Incorrect. The Golgi apparatus modifies, sorts, and packages proteins and lipids for transport."}, {"label": "Centriole", "correct": false, "rationale": "Incorrect. The Golgi apparatus modifies, sorts, and packages proteins and lipids for transport."}, {"label": "Peroxisome", "correct": false, "rationale": "Incorrect. The Golgi apparatus modifies, sorts, and packages proteins and lipids for transport."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000006c', 'a0000000-0000-4000-8000-000000000004', null, 'Biology · NEB Grade 11–12 · Cell · Cell Structure & Function', 'Cell · Step-by-Step Process', 'Which statement is part of the cell theory?', '', 'Think about the main role of each cell structure.',
  '[{"title": "Key Idea", "detail": "Cell theory states all living things are made of cells, the cell is the basic unit of life, and cells come from pre-existing cells."}, {"title": "Recall", "detail": "All living organisms are composed of one or more cells is the correct choice."}]'::jsonb, '[{"label": "All living organisms are composed of one or more cells", "correct": true, "rationale": "Correct. Cell theory states all living things are made of cells, the cell is the basic unit of life, and cells come from pre-existing cells."}, {"label": "Cells arise spontaneously from non-living matter", "correct": false, "rationale": "Incorrect. Cell theory states all living things are made of cells, the cell is the basic unit of life, and cells come from pre-existing cells."}, {"label": "Only animals are made of cells", "correct": false, "rationale": "Incorrect. Cell theory states all living things are made of cells, the cell is the basic unit of life, and cells come from pre-existing cells."}, {"label": "Cells have no nucleus", "correct": false, "rationale": "Incorrect. Cell theory states all living things are made of cells, the cell is the basic unit of life, and cells come from pre-existing cells."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

insert into public.questions (id, subject_id, lesson_id, badge, mode, prompt, formula, hint, steps, options, difficulty, is_active) values (
  'd0000000-0000-4000-8000-00000000006d', 'a0000000-0000-4000-8000-000000000004', null, 'Biology · NEB Grade 11–12 · Cell · Cell Structure & Function', 'Cell · Step-by-Step Process', 'Which type of cell lacks a membrane-bound nucleus?', '', 'Think about the main role of each cell structure.',
  '[{"title": "Key Idea", "detail": "Prokaryotes (bacteria) lack a membrane-bound nucleus; their DNA lies in the nucleoid region."}, {"title": "Recall", "detail": "Prokaryotic cell is the correct choice."}]'::jsonb, '[{"label": "Prokaryotic cell", "correct": true, "rationale": "Correct. Prokaryotes (bacteria) lack a membrane-bound nucleus; their DNA lies in the nucleoid region."}, {"label": "Eukaryotic cell", "correct": false, "rationale": "Incorrect. Prokaryotes (bacteria) lack a membrane-bound nucleus; their DNA lies in the nucleoid region."}, {"label": "Plant cell", "correct": false, "rationale": "Incorrect. Prokaryotes (bacteria) lack a membrane-bound nucleus; their DNA lies in the nucleoid region."}, {"label": "Fungal cell", "correct": false, "rationale": "Incorrect. Prokaryotes (bacteria) lack a membrane-bound nucleus; their DNA lies in the nucleoid region."}]'::jsonb, 'beginner', true
)
on conflict (id) do update set
  subject_id = excluded.subject_id, badge = excluded.badge, mode = excluded.mode, prompt = excluded.prompt,
  formula = excluded.formula, hint = excluded.hint, steps = excluded.steps, options = excluded.options,
  difficulty = excluded.difficulty, is_active = true;

-- --------------------------------------------------------------- announcements ---
insert into public.announcements (id, subject_id, author_id, title, body) values
  ('f0000000-0000-4000-8000-000000000001', null, null, 'Welcome to Lumora',
   'Welcome to Lumora! Open a subject, read the lesson and required study materials, then unlock the Knowledge Check. Questions and options are shuffled every round.')
on conflict (id) do nothing;

-- ------------------------------------------------------------------- verify ---
-- select s.name, count(distinct l.id) as lessons, count(distinct q.id) as questions
-- from public.subjects s left join public.lessons l on l.subject_id = s.id
-- left join public.questions q on q.subject_id = s.id group by s.name order by s.name;
