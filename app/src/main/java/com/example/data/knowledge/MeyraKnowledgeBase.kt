package com.example.data.knowledge

data class EthiopianCropInfo(
    val name: String,
    val localNames: String, // Amharic & Afaan Oromo
    val keyDiseases: List<String>,
    val ipmStrategy: String,
    val postHarvestTip: String,
    val valueAddition: String
)

data class OutbreakAlert(
    val id: String,
    val title: String,
    val titleOromo: String,
    val titleAmharic: String,
    val cropAffected: String,
    val regionsAffected: String,
    val riskLevel: String, // Critical, High, Moderate
    val description: String,
    val actionRequired: String,
    val datePosted: String
)

data class BiosciencePathogen(
    val category: String, // Fungal, Bacterial, Viral, Nematode, Abiotic
    val commonName: String,
    val scientificName: String,
    val primaryHosts: String,
    val cellularMechanism: String,
    val fieldSymptoms: String,
    val bioscienceControl: String
)

data class BioControlAgent(
    val name: String,
    val organismType: String, // Beneficial Fungus, Bacteria, Predator, Bio-Inoculant
    val scientificName: String,
    val targetThreats: String,
    val modeOfAction: String,
    val applicationMethod: String,
    val localFieldTips: String
)

data class BotanicalBiopesticide(
    val plantName: String,
    val localName: String,
    val activeBiomolecule: String,
    val targetPests: String,
    val biologicalMechanism: String,
    val preparationRecipe: String,
    val safetyAndTiming: String
)

data class PlantNutrientBioscience(
    val nutrient: String,
    val symbol: String,
    val mobility: String, // Mobile or Immobile
    val physiologicalRole: String,
    val deficiencySymptoms: String,
    val biologicalCorrection: String
)

data class BioCompatibilityEntry(
    val agentA: String,
    val agentB: String,
    val isCompatible: Boolean,
    val ratingBadge: String, // "Safe / Synergistic", "Lethal Incompatibility", "Apply Separately"
    val scientificReason: String
)

object MeyraKnowledgeBase {

    val ethiopianCrops = listOf(
        EthiopianCropInfo(
            name = "Teff (ጤፍ / allaa)",
            localNames = "Amharic: ጤፍ (Teff) | Afaan Oromo: allaa / Taffii",
            keyDiseases = listOf("Teff Rust (Uromyces eragrostidis)", "Damping off", "Head Blight"),
            ipmStrategy = "Crop rotation with chickpea or faba bean. Sowing early with proper seeding density. Removing infected wild grass species around field borders.",
            postHarvestTip = "Thresh cleanly when grain moisture is below 12%. Store in clean, airtight PICS bags or traditional clay containers lined with ash.",
            valueAddition = "High-protein gluten-free teff flour packaging, Injera bakery aggregation, teff snack production for export."
        ),
        EthiopianCropInfo(
            name = "Coffee (ቡና / Bunna)",
            localNames = "Amharic: ቡና (Bunna) | Afaan Oromo: Bunna",
            keyDiseases = listOf("Coffee Berry Disease (CBD - Colletotrichum)", "Coffee Leaf Rust (Hemileia vastatrix)", "Coffee Wilt Disease (Tracheomycosis)"),
            ipmStrategy = "Pruning old coffee branches to improve ventilation. Mulching with organic crop residues. Planting shade trees (like Acacia, Cordia africana). Removing CBD mummified berries before flowering.",
            postHarvestTip = "Harvest only bright red ripe cherries. Use clean stream water for wet processing or sun-dry on raised African beds for 12-15 days until 11% moisture.",
            valueAddition = "Specialty grade sorting, micro-lot traceability branding, local roasting & eco-pulp composting."
        ),
        EthiopianCropInfo(
            name = "Maize (በቆሎ / Boqollo)",
            localNames = "Amharic: በቆሎ (Bequolo) | Afaan Oromo: Boqolloo",
            keyDiseases = listOf("Fall Armyworm (Spodoptera frugiperda)", "Gray Leaf Spot", "Maize Lethal Necrosis Disease (MLND)"),
            ipmStrategy = "Push-pull technology with Desmodium and Napier grass. Hand-picking egg masses and caterpillars. Applying neem extract or wood ash in maize whorls.",
            postHarvestTip = "Dry cobs thoroughly on clean tarpaulins. Shell gently without cracking kernels. Store in hermetic PICS bags to prevent Prostephanus grain borer.",
            valueAddition = "Balanced animal feed milling, cornstarch small enterprise, roasted maize packaging."
        ),
        EthiopianCropInfo(
            name = "Avocado (አቮካዶ / Avokaadoo)",
            localNames = "Amharic: አቮካዶ (Avocado) | Afaan Oromo: Avokaadoo",
            keyDiseases = listOf("Root Rot (Phytophthora cinnamomi)", "Anthracnose", "Canker"),
            ipmStrategy = "Ensure soil drainage on gentle slopes. Avoid waterlogging around root crown. Apply compost with Trichoderma bio-fungicide.",
            postHarvestTip = "Harvest with stems attached using clip pruners. Use padded plastic crates instead of sacks to eliminate internal bruising.",
            valueAddition = "Cold-pressed virgin avocado oil extraction, avocado butter cosmetic line, pulp freezing for local agro-processors."
        ),
        EthiopianCropInfo(
            name = "Wheat (ስንዴ / Kamadii)",
            localNames = "Amharic: ስንዴ (Sinde) | Afaan Oromo: Kamadii",
            keyDiseases = listOf("Stem Rust (Ug99 strain)", "Yellow / Stripe Rust", "Fusarium Head Blight"),
            ipmStrategy = "Plant rust-resistant certified varieties (e.g., Kingbird, Ogolcho). Rotate with legumes. Early field scouting during high humidity.",
            postHarvestTip = "Dry to 12.5% moisture. Remove chaff and weed seeds using mechanical sieves before storage.",
            valueAddition = "Whole wheat flour, pasta & bread cooperative bakeries, straw briquettes."
        ),
        EthiopianCropInfo(
            name = "Sorghum (ማሽላ / Masingaa)",
            localNames = "Amharic: ማሽላ (Mashilla) | Afaan Oromo: Masingaa",
            keyDiseases = listOf("Sorghum Anthracnose", "Striga Weed Infestation", "Grain Mold"),
            ipmStrategy = "Intercropping with Striga-suppressive legumes. Applying organic manure to enrich soil nitrogen. Using clean certified seeds.",
            postHarvestTip = "Store in dry ventilated stores. Treat with natural botanicals like neem leaf powder or ash.",
            valueAddition = "Sorghum-based malt beverages, traditional Areki/Tella base grain, high-fiber flour blends."
        )
    )

    val activeOutbreaks = listOf(
        OutbreakAlert(
            id = "ALERT_001",
            title = "Fall Armyworm High Risk Warning",
            titleOromo = "Akeekkachiisa Waraana Waraabaa Boqolloo",
            titleAmharic = "የመኸር ሰራዊት ትል ከፍተኛ ማስጠንቀቂያ",
            cropAffected = "Maize, Sorghum",
            regionsAffected = "Oromia (Jimma, West Shoa), Amhara (East Gojjam), SNNPR",
            riskLevel = "Critical",
            description = "Favorable humid conditions have triggered rapid egg hatching of Fall Armyworm in young maize fields.",
            actionRequired = "Inspect young whorls twice weekly. Apply neem leaf extract or targeted biorational treatment early morning.",
            datePosted = "August 2026"
        ),
        OutbreakAlert(
            id = "ALERT_002",
            title = "Coffee Leaf Rust Wet Season Alert",
            titleOromo = "Akeekkachiisa Waawwaatama Balleessaa Bunnaa",
            titleAmharic = "የቡና ቅጠል ዝገት የዝናብ ወቅት ማስጠንቀቂያ",
            cropAffected = "Coffee",
            regionsAffected = "Sidama, Oromia (Guji, Keffa), SNNPR",
            riskLevel = "High",
            description = "High rainfall in southern coffee belts has increased fungal spore dispersal of Coffee Leaf Rust.",
            actionRequired = "Prune excess shade branches to increase sunlight penetration. Apply copper-based organic protectant if symptoms appear.",
            datePosted = "August 2026"
        ),
        OutbreakAlert(
            id = "ALERT_003",
            title = "Desert Locust Surveillance Update",
            titleOromo = "Odoo Guutuufi Hawaasaa Hawwaannisaa",
            titleAmharic = "የበረሀ አንበጣ ክትትል መረጃ",
            cropAffected = "Teff, Sorghum, Pasture",
            regionsAffected = "Afar, Somali, Lowland Hararghe",
            riskLevel = "Moderate",
            description = "Swarm movements reported across eastern lowlands. Local scouting teams deployed.",
            actionRequired = "Report unusual hopper band sightings immediately to Woreda Agriculture Office.",
            datePosted = "August 2026"
        )
    )

    // ==========================================
    // BIOSCIENCE SKILL KNOWLEDGE REPOSITORY
    // ==========================================

    val biosciencePathogens = listOf(
        BiosciencePathogen(
            category = "Fungal",
            commonName = "Coffee Leaf Rust",
            scientificName = "Hemileia vastatrix",
            primaryHosts = "Arabica Coffee (ቡና / Bunna)",
            cellularMechanism = "Dikaryotic urediniospores germinate in free water films (>6 hrs), forming appressoria over stomata on lower leaf surfaces and sending intercellular haustoria into palisade parenchyma to drain photosynthates.",
            fieldSymptoms = "Powdery orange-yellow spore pustules on the lower leaf surface, corresponding chlorotic pale spots above, premature leaf shedding.",
            bioscienceControl = "Prune excess shade to reduce leaf wetness duration; spray 5% Neem extract or beneficial mycoparasite Verticillium/Trichoderma; protect with copper protectant."
        ),
        BiosciencePathogen(
            category = "Fungal",
            commonName = "Coffee Berry Disease (CBD)",
            scientificName = "Colletotrichum kahawae",
            primaryHosts = "Arabica Coffee",
            cellularMechanism = "Melanized appressoria adhere tightly to the cuticle of green pinhead berries, secreting cutinases and pectinases to penetrate fruit tissue, causing localized enzymatic collapse and anthracnose mummification.",
            fieldSymptoms = "Dark sunken anthracnose lesions on expanding green berries; infected berries turn dry, black, and mummified.",
            bioscienceControl = "Sanitation: Strip mummified berries before flowering; open canopy for air movement; apply preventative bio-copper spray before main rains."
        ),
        BiosciencePathogen(
            category = "Bacterial",
            commonName = "Enset & Banana Bacterial Wilt",
            scientificName = "Xanthomonas vasicola pv. musacearum (Xvm)",
            primaryHosts = "Enset (እንሰት / Qoccoo), Banana",
            cellularMechanism = "Rod-shaped motile bacteria enter through contaminated farm tools (machetes) or insect vectors at male flowers, rapidly multiplying inside xylem tracheary elements. Bacterial Extracellular Polysaccharide (EPS) creates a dense slime matrix that occludes sap flow.",
            fieldSymptoms = "Sudden yellowing and wilting of central heart leaves, premature ripening of fruit bunches, bacterial yellow/creamy ooze upon cutting pseudostem.",
            bioscienceControl = "Strict tool hygiene: Flamed or bleach-dipped machetes between plants; debudding male flower buds with wooden forked sticks; prompt uprooting and burying of infected enset plants."
        ),
        BiosciencePathogen(
            category = "Oomycete",
            commonName = "Potato & Tomato Late Blight",
            scientificName = "Phytophthora infestans",
            primaryHosts = "Potato (ድንች / Dinnicha), Tomato (ቲማቲም)",
            cellularMechanism = "Biflagellate zoospores swim in saturated leaf surface water films, encyst, and produce germ tubes penetrating epidermal cells. Hyphae spread intercellularly, producing branched sporangiophores emerging through stomata.",
            fieldSymptoms = "Rapidly expanding water-soaked irregular brown lesions with delicate white sporulating mold on the lower leaf margin during cool, foggy mornings.",
            bioscienceControl = "Use certified clean seed tubers; space rows for rapid canopy drying; apply Trichoderma harzianum soil-drench; remove infected volunteer solanaceous plants."
        ),
        BiosciencePathogen(
            category = "Viral",
            commonName = "Maize Lethal Necrosis Disease (MLND)",
            scientificName = "MCMV + Potyvirus Complex",
            primaryHosts = "Maize (በቆሎ / Boqollo)",
            cellularMechanism = "Synergistic co-infection of Maize Chlorotic Mottle Virus (MCMV) with Sugarcane Mosaic Virus (SCMV). Replicating viral RNA capsids suppress host cell silencing machinery, disrupting chloroplast thylakoids and stopping photosynthesis.",
            fieldSymptoms = "Severe chlorotic mottling, 'dead heart' necrosis of young whorl, premature plant drying, sterile cobs with little to no grain fill.",
            bioscienceControl = "Strict vector management: control corn thrips and aphids using neem or pyrethrum; enforce a strict maize-free fallow season; never recycle seed from infected fields."
        ),
        BiosciencePathogen(
            category = "Nematode",
            commonName = "Root-Knot Nematode",
            scientificName = "Meloidogyne incognita",
            primaryHosts = "Tomato, Pepper, Coffee seedlings, Enset",
            cellularMechanism = "Infective second-stage juveniles (J2) migrate into root vascular cylinders, injecting esophageal gland secretions into pericycle cells, transforming normal cells into hypertrophied multinucleate 'giant nurse cells'.",
            fieldSymptoms = "Stunted chlorotic aboveground growth that wilts during midday heat; thick swollen root galls upon excavation.",
            bioscienceControl = "Crop rotation with non-host African marigolds (Tagetes patula, which secrete nematicidal alpha-terthienyl); heavy organic matter compost to promote nematophagous fungi like Paecilomyces."
        )
    )

    val bioControlAgents = listOf(
        BioControlAgent(
            name = "Trichoderma harzianum",
            organismType = "Beneficial Antagonistic Fungus",
            scientificName = "Trichoderma harzianum Rifai",
            targetThreats = "Fusarium wilt, Rhizoctonia root rot, Pythium damping-off, Phytophthora",
            modeOfAction = "Mycoparasitism and Antibiosis: Trichoderma hyphae coil around pathogenic fungi, secreting chitinases and beta-1,3-glucanases that lyse the pathogen's cell walls. It also colonizes the root rhizosphere, competing for space and triggering plant Systemic Acquired Resistance (SAR).",
            applicationMethod = "Seed coating (10g formulation / 1kg seed) or soil drench mixed into well-decomposed organic compost.",
            localFieldTips = "Never apply alongside synthetic copper fungicides or synthetic systemic fungicides; apply in moist soil during early morning or evening hours."
        ),
        BioControlAgent(
            name = "Bacillus thuringiensis (Bt)",
            organismType = "Entomopathogenic Bacterium",
            scientificName = "Bacillus thuringiensis kurstaki",
            targetThreats = "Fall Armyworm (FAW), Maize stem borers, Diamondback moth, Caterpillar pests",
            modeOfAction = "Cry Delta-Endotoxin: The bacterium produces protein crystals during sporulation. When ingested by caterpillars, the alkaline gut pH (pH > 9.0) dissolves the crystal, releasing endotoxins that bind to midgut receptors, puncturing cellular pores and paralyzing the gut within hours.",
            applicationMethod = "Foliar spray targeted into the young crop whorl where caterpillars feed, early morning before UV rays degrade the bacterial protein.",
            localFieldTips = "Target young instars (1st to 2nd caterpillar stage) for 95%+ efficacy; adults and large mature worms are less susceptible."
        ),
        BioControlAgent(
            name = "Rhizobium Bio-Inoculant",
            organismType = "Symbiotic Nitrogen-Fixing Bacteria",
            scientificName = "Rhizobium leguminosarum / R. etli",
            targetThreats = "Soil Nitrogen Deficiency, High Synthetic Fertilizer Cost",
            modeOfAction = "Biological Nitrogen Fixation (BNF): Invades root hairs of legumes (faba bean, field pea, chickpea, haricot bean), triggering nodule organogenesis. Bacteroids produce the nitrogenase enzyme complex, converting inert atmospheric N2 gas into ammonium (NH4+) for the plant.",
            applicationMethod = "Slurry inoculation on dampened legume seed with sugar/gum arabic sticker before sowing in the furrow.",
            localFieldTips = "Active healthy nodules show a distinct pink or red interior when sliced open, confirming active leghemoglobin oxygen regulation."
        ),
        BioControlAgent(
            name = "Beauveria bassiana",
            organismType = "Entomopathogenic Fungus",
            scientificName = "Beauveria bassiana (Bals.-Criv.) Vuill.",
            targetThreats = "Coffee Berry Borer, Whiteflies, Thrips, Aphids, Grasshoppers",
            modeOfAction = "Direct Cuticular Penetration: Microscopic fungal conidiospores attach to the insect's chitinous exoskeleton, germinating and releasing Pr1 endoproteases that drill through the cuticle into the hemolymph. Fungal hyphae consume internal nutrients and emerge as a white fluffy sporulating coat.",
            applicationMethod = "Liquid conidial suspension foliar spray in high relative humidity (>70%) environments.",
            localFieldTips = "Ideal in shade-grown agroforestry coffee systems in Sidama, Keffa, and Guji where microclimate humidity remains elevated."
        ),
        BioControlAgent(
            name = "Predatory Ladybird Beetles",
            organismType = "Beneficial Predatory Insect",
            scientificName = "Coccinellidae (Hippodamia & Cheilomenes spp.)",
            targetThreats = "Aphid colonies, Soft scales, Mealybugs, Spider mites",
            modeOfAction = "Active Biological Predation: Both the alligator-like predatory larvae and adult beetles consume between 50 and 80 aphids per day by chewing and mastication, swiftly suppressing outbreak hotspots without chemicals.",
            applicationMethod = "Conservation biological control: Maintain flowering field borders (coriander, fennel, wild grasses) to provide nectar and alternative pollen.",
            localFieldTips = "Avoid broad-spectrum synthetic organophosphate or pyrethroid sprays which wipe out ladybirds 10x faster than pest aphids."
        ),
        BioControlAgent(
            name = "Trichogramma Parasitoid Wasps",
            organismType = "Micro-Parasitoid Wasp",
            scientificName = "Trichogramma chilonis / T. evanescens",
            targetThreats = "Egg stage of Fall Armyworm, African bollworm, Cabbage looper",
            modeOfAction = "Egg Endoparasitism: Adult female microscopic wasps (0.5 mm) seek out moth egg masses and insert their ovipositor, laying their own egg inside the pest egg. The wasp larva consumes the pest embryo from the inside, turning the egg dark black and hatching as an adult wasp instead of a caterpillar.",
            applicationMethod = "Field release of parasitized egg cards pegged under crop canopy leaves at first moth sighting.",
            localFieldTips = "Acts preventatively before any feeding crop damage occurs; 100% bio-safe to humans, livestock, and bees."
        )
    )

    val botanicalBiopesticides = listOf(
        BotanicalBiopesticide(
            plantName = "Neem Tree",
            localName = "Kinno / Neem (አዛዲራክታ)",
            activeBiomolecule = "Azadirachtin (tetranortriterpenoid) & Salannin",
            targetPests = "Fall Armyworm, Aphids, Whiteflies, Leafminers, Grasshoppers",
            biologicalMechanism = "Ecdysone Receptor Disruption: Azadirachtin structurally mimics the insect molting hormone ecdysone, disrupting metamorphosis and preventing caterpillars from shedding their skin. Simultaneously acts as a potent gustatory antifeedant, causing pests to cease feeding within 1 hour.",
            preparationRecipe = "500g clean dry neem seed kernels crushed into fine powder. Soak in 10 liters of clean water for 12 hours. Strain through fine cloth. Add 10ml mild bar soap as surfactant. Spray immediately.",
            safetyAndTiming = "UV-sensitive biomolecule: Spray only in late afternoon (after 4:30 PM). Zero mammalian toxicity. Harvest safety interval: 24 hours."
        ),
        BotanicalBiopesticide(
            plantName = "East African Melia",
            localName = "Melia volkensii (መልያ)",
            activeBiomolecule = "Volkensin & Meliatetraolen",
            targetPests = "Maize stem borers, locust nymphs, flea beetles",
            biologicalMechanism = "Protein Synthesis Inhibition: Volkensin ribosome-inactivating proteins suppress insect intestinal digestive enzyme production, rendering chewed foliage indigestible to caterpillars.",
            preparationRecipe = "Crush 1kg fresh green Melia leaves in 5 liters of water. Ferment for 24 hours in shaded bucket. Filter and dilute 1:3 with water.",
            safetyAndTiming = "Widely available across dryland Ethiopia. Safe for non-target pollinators when sprayed in evening."
        ),
        BotanicalBiopesticide(
            plantName = "Natural Pyrethrum",
            localName = "Tanacetum cinerariifolium (ፒሬትረም)",
            activeBiomolecule = "Pyrethrins I & II (monoterpene esters)",
            targetPests = "Aphids, Thrips, Flea beetles, Whiteflies, Coffee bug",
            biologicalMechanism = "Axonal Sodium Channel Lock: Pyrethrins physically bind to nerve membrane voltage-gated sodium channels, preventing closure. Continuous repetitive axonal firing produces rapid muscular excitation, exhaustion, and paralysis ('knockdown').",
            preparationRecipe = "Pick mature open flower heads. Dry in shade (not direct sunlight). Grind 100g dried flower powder into 5 liters water. Steep overnight, filter, add soap droplet.",
            safetyAndTiming = "Breaks down completely under solar UV rays within 24 hours, leaving zero toxic chemical residues. Highly lethal to aquatic life: never wash equipment near rivers."
        ),
        BotanicalBiopesticide(
            plantName = "Wood Ash & Lime Alkaline Wash",
            localName = "የእንጨት አመድ (Amed) / Daaraa Muka",
            activeBiomolecule = "Potassium Silicate, Calcium Oxide (pH 10.5 - 11.5)",
            targetPests = "Slugs, Cutworms, Powdery Mildew, Early Blight spores",
            biologicalMechanism = "Desiccation & Alkaline Osmotic Lysis: Fine ash particles physically scratch and absorb the protective epicuticular wax layer of soft-bodied insects and slugs, causing fatal dehydration. Soluble potassium silicates polymerize in leaf cells, creating an impenetrable mineral barrier against fungal penetration.",
            preparationRecipe = "Dust sieved dry wood ash directly around plant base stems in dry conditions, or mix 200g ash in 10L water, let settle for 4 hours, and use decanted liquid as foliar protectant.",
            safetyAndTiming = "Do not apply simultaneously with bio-fertilizers or Trichoderma as high alkalinity suppresses beneficial bacteria."
        ),
        BotanicalBiopesticide(
            plantName = "Garlic & Hot Pepper Emulsion",
            localName = "ነጭ ሽንኩርትና ቃሪያ / Qullubbii Adii fi Qara",
            activeBiomolecule = "Allicin (diallyl thiosulfinate) + Capsaicin",
            targetPests = "Spider mites, Thrips, Aphids, Root-boring beetles",
            biologicalMechanism = "Sensory Overdrive & Membrane Disruption: Allicin reacts with essential cysteine sulfhydryl groups in fungal and insect enzymes, halting cellular respiration. Capsaicin overstimulates transient sensory receptors, deterring insect feeding and oviposition.",
            preparationRecipe = "Blend 100g fresh peeled garlic cloves and 50g pungent hot peppers in 1 liter of warm water. Steep for 24 hours. Strain and dilute into 10 liters of water with 1 spoonful of vegetable oil.",
            safetyAndTiming = "Wear goggles and gloves when preparing and spraying to prevent eye and mucosal irritation."
        )
    )

    val plantNutrients = listOf(
        PlantNutrientBioscience(
            nutrient = "Nitrogen",
            symbol = "N",
            mobility = "Mobile (Moves to young leaves, symptoms show in older leaves first)",
            physiologicalRole = "Essential core constituent of chlorophyll molecule (tetrapyrrole ring), amino acids, structural proteins, and nucleic acids (DNA/RNA). Drives vegetative leaf growth and green leaf area.",
            deficiencySymptoms = "Uniform chlorosis (pale yellowing) starting from the tips of the oldest basal leaves, progressing along the midrib. Thin, stunted, fibrous stems and reduced tillering in teff and wheat.",
            biologicalCorrection = "Soil application of aged cattle compost; crop rotation with nitrogen-fixing faba bean or chickpea inoculated with Rhizobium; foliar spray of diluted biogas slurry."
        ),
        PlantNutrientBioscience(
            nutrient = "Phosphorus",
            symbol = "P",
            mobility = "Mobile (Translocates from older tissues to developing roots and seeds)",
            physiologicalRole = "Structural backbone of ATP/ADP energetic currency, cell phospholipids, and root meristematic cell division. Crucial for early root elongation and seed setting.",
            deficiencySymptoms = "Distinct purple or reddish-bronze anthocyanin pigment accumulation on older leaves and stems; dark dull-green foliage; stunted root development; delayed flowering and maturity.",
            biologicalCorrection = "Correct Ethiopian highland soil acidity with agricultural lime (CaCO3) to release fixed phosphorus; apply mycorrhizal fungal inoculants; blend rock phosphate with active organic compost."
        ),
        PlantNutrientBioscience(
            nutrient = "Potassium",
            symbol = "K",
            mobility = "Mobile (Highly mobile in both xylem and phloem)",
            physiologicalRole = "Osmotic regulation of stomatal guard cell turgor, enzyme catalyst for starch synthesis and ATP generation, physical vascular stalk strength, drought and cold tolerance.",
            deficiencySymptoms = "Marginal chlorosis followed by dry necrotic scorching ('firing') along the tips and margins of older lower leaves; weak stalks susceptible to lodging (falling over) in wind/rain.",
            biologicalCorrection = "Apply clean wood ash (contains 5-10% soluble potash K2O); mulch with chopped banana/enset residues; apply composted coffee pulp rich in potassium."
        ),
        PlantNutrientBioscience(
            nutrient = "Zinc",
            symbol = "Zn",
            mobility = "Immobile (Cannot move from old leaves, symptoms show in young shoots first)",
            physiologicalRole = "Enzyme activator for alcohol dehydrogenase, carbonic anhydrase, and biosynthesis of the vital growth hormone auxin (Indole-3-Acetic Acid - IAA).",
            deficiencySymptoms = "'Little leaf' syndrome, severe shortening of stem internodes ('rosetting'), broad bleached bands of yellow-white tissue on either side of the midrib on young maize leaves ('white bud').",
            biologicalCorrection = "Apply zinc-fortified NPSB blended fertilizer near the planting hole; spray foliar 0.5% zinc sulfate solution; enrich vermicompost with zinc chelate."
        ),
        PlantNutrientBioscience(
            nutrient = "Iron",
            symbol = "Fe",
            mobility = "Immobile (Symptoms restricted to youngest expanding leaves)",
            physiologicalRole = "Catalytic prosthetic group in ferredoxin and cytochromes for photosynthetic electron transport; precursor for chlorophyll biosynthesis pathway.",
            deficiencySymptoms = "Striking sharp interveinal chlorosis on the youngest upper leaves, where leaf veins remain intensely green while the interveinal lamina turns pale yellow to ivory white.",
            biologicalCorrection = "Lower soil pH locally around crop root zone using decomposed pine needles or sulfur; apply fermented stinging nettle bio-fertilizer; apply foliar chelated iron."
        ),
        PlantNutrientBioscience(
            nutrient = "Calcium",
            symbol = "Ca",
            mobility = "Immobile (Transported strictly through passive xylem transpirational pull)",
            physiologicalRole = "Structural cementing agent in the middle lamella as calcium pectate; second messenger in intracellular stress signaling cascades and root elongation.",
            deficiencySymptoms = "Deformed, cupped, or hooked youngest leaves with necrotic margins; blossom end rot (black sunken fruit bottoms) in tomatoes and peppers; death of growing root tips.",
            biologicalCorrection = "Foliar application of fermented eggshell calcium vinegar solution; apply gypsum (calcium sulfate) or agricultural lime; maintain consistent soil irrigation to prevent transpirational stalls."
        )
    )

    val bioCompatibilityRules = listOf(
        BioCompatibilityEntry(
            agentA = "Trichoderma harzianum (Bio-Fungus)",
            agentB = "Copper Oxychloride (Synthetic Fungicide)",
            isCompatible = false,
            ratingBadge = "Lethal Incompatibility",
            scientificReason = "Copper ions (Cu2+) penetrate fungal cell walls and disrupt cellular proteins, completely sterilizing and killing Trichoderma conidiospores. Allow a minimum of 14 days between copper spraying and Trichoderma soil application."
        ),
        BioCompatibilityEntry(
            agentA = "Neem Extract (Azadirachtin)",
            agentB = "Bacillus thuringiensis - Bt (Bio-Bacterium)",
            isCompatible = true,
            ratingBadge = "Safe & Synergistic",
            scientificReason = "Neem antifeedant action slows insect peristalsis and softens peritrophic membranes, facilitating deeper binding of Bt Cry endotoxins in the insect midgut. Highly recommended for Fall Armyworm outbreaks."
        ),
        BioCompatibilityEntry(
            agentA = "Rhizobium Bio-Inoculant",
            agentB = "Concentrated Synthetic DAP Fertilizer",
            isCompatible = false,
            ratingBadge = "Apply Separately",
            scientificReason = "Concentrated DAP releases free ammonia (NH3) and local acidity that kills delicate Rhizobium bacterial cells on the seed coat. Apply DAP into the furrow separated by at least 5cm of soil buffer from inoculated seeds."
        ),
        BioCompatibilityEntry(
            agentA = "Beauveria bassiana (Bio-Fungus)",
            agentB = "Sulfur Dusting (Fungicide / Acaricide)",
            isCompatible = false,
            ratingBadge = "Lethal Incompatibility",
            scientificReason = "Elemental sulfur possesses strong broad-spectrum antifungal properties that suppress germination of Beauveria conidia. Avoid sulfur applications for 21 days before or after Beauveria inoculation."
        ),
        BioCompatibilityEntry(
            agentA = "Wood Ash Leachate (High pH 11)",
            agentB = "Aerated Compost Tea (Beneficial Microbes)",
            isCompatible = false,
            ratingBadge = "Apply Separately",
            scientificReason = "Extreme alkaline pH (>10) of raw wood ash denatures microbial cell membranes in compost tea. Apply wood ash to the soil 2-3 weeks ahead of compost tea or beneficial inoculant application."
        ),
        BioCompatibilityEntry(
            agentA = "Predatory Ladybirds / Parasitoids",
            agentB = "Neem Foliar Spray (Late Afternoon)",
            isCompatible = true,
            ratingBadge = "Safe / Low Impact",
            scientificReason = "Neem primarily acts through ingestion by chewing and sucking pests. When applied in the late afternoon after beneficial predators have completed peak foraging, dry neem residues exert minimal direct toxicity on adult ladybirds and parasitoid wasps."
        )
    )
}

