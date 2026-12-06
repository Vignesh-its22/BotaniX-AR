export const MARKER_GRIDS = {
    "MK-SUN-01": [[1,1,0,0],[1,1,1,0],[0,1,0,1],[0,0,1,0]],
    "MK-ROS-02": [[1,0,1,0],[0,1,0,1],[1,1,0,0],[0,1,1,0]],
    "MK-HIB-03": [[1,1,1,0],[0,0,0,1],[0,0,0,1],[0,1,1,0]],
    "MK-TUL-04": [[1,0,0,0],[1,0,1,1],[0,1,1,1],[0,1,0,0]],
    "MK-MAN-05": [[1,1,0,0],[0,1,1,0],[0,0,1,1],[0,1,1,0]],
    "MK-NEE-06": [[1,0,1,0],[1,1,0,0],[0,0,0,1],[0,0,1,0]]
};

export const DEFAULT_PLANTS = [
    {
        id: 1, commonName: "Sunflower", scientificName: "Helianthus annuus",
        category: "Flowering Herbs", markerCode: "MK-SUN-01", modelRef: "MODEL_SUNFLOWER",
        markerImg: "./markers/MK-SUN-01_Sunflower.png",
        description: "Tall annual herb known for heliotropism and large composite capitulum heads packed with spiral seeds.",
        habitat: "Sunny open plains and agricultural fields.",
        uses: "Edible oilseed, pollinator forage, and ornamental gardens."
    },
    {
        id: 2, commonName: "Rose", scientificName: "Rosa chinensis",
        category: "Ornamental Shrubs", markerCode: "MK-ROS-02", modelRef: "MODEL_ROSE",
        markerImg: "./markers/MK-ROS-02_Rose.png",
        description: "Woody perennial shrub featuring thorny canes, compound leaves, layered fragrant petals, and rosehips.",
        habitat: "Temperate gardens and well-drained loamy soils.",
        uses: "Floriculture, essential oil, rose water, and vitamin-C-rich hips."
    },
    {
        id: 3, commonName: "Hibiscus", scientificName: "Hibiscus rosa-sinensis",
        category: "Ornamental Shrubs", markerCode: "MK-HIB-03", modelRef: "MODEL_HIBISCUS",
        markerImg: "./markers/MK-HIB-03_Hibiscus.png",
        description: "Evergreen tropical shrub famous for five-petaled trumpet corollas and an elongated monadelphous staminal column.",
        habitat: "Tropical and subtropical gardens and coastal plains.",
        uses: "Herbal tea infusions, natural hair care, landscaping, and pH indicator pigments."
    },
    {
        id: 4, commonName: "Tulsi", scientificName: "Ocimum tenuiflorum",
        category: "Medicinal Plants", markerCode: "MK-TUL-04", modelRef: "MODEL_TULSI",
        markerImg: "./markers/MK-TUL-04_Tulsi.png",
        description: "Aromatic sacred herb in Lamiaceae with square purple-tinted stems, opposite leaves, and whorled violet flower spikes.",
        habitat: "Warm tropical courtyards and sunlit garden beds.",
        uses: "Traditional herbal infusions, adaptogenic remedies, and essential oils."
    },
    {
        id: 5, commonName: "Mango", scientificName: "Mangifera indica",
        category: "Fruit Trees", markerCode: "MK-MAN-05", modelRef: "MODEL_MANGO",
        markerImg: "./markers/MK-MAN-05_Mango.png",
        description: "Large evergreen fruit tree producing dense lanceolate foliage, golden panicle blossoms, and fleshy drupes.",
        habitat: "Tropical lowlands and monsoon orchards.",
        uses: "Fresh fruit, culinary preserves, timber, and shade canopies."
    },
    {
        id: 6, commonName: "Neem", scientificName: "Azadirachta indica",
        category: "Medicinal Trees", markerCode: "MK-NEE-06", modelRef: "MODEL_NEEM",
        markerImg: "./markers/MK-NEE-06_Neem.png",
        description: "Fast-growing evergreen tree with compound pinnate leaves, fragrant star-like flower panicles, and olive-like drupes.",
        habitat: "Semi-arid and tropical regions.",
        uses: "Natural pest management (azadirachtin), medicinal extracts, and shade."
    }
];

export const PART_DETAILS = {
    ROOT: {
        title: "Root System",
        functionSummary: "Anchors the plant in soil and absorbs water and dissolved mineral nutrients.",
        detailedDescription: "Roots stabilize the plant body, absorb moisture and ions through microscopic root hairs, and store carbohydrates. Taproots (like Sunflower, Mango, and Neem) penetrate deeply, while branching fibrous systems spread laterally near the topsoil."
    },
    STEM: {
        title: "Stem & Vascular Axis",
        functionSummary: "Supports leaves/flowers and transports water (xylem) and sugars (phloem).",
        detailedDescription: "The stem elevates foliage and blossoms toward sunlight. Inside, xylem vessels carry water and minerals upward from roots, while phloem distributes photosynthetic sugars throughout the plant."
    },
    LEAF: {
        title: "Leaf (Lamina & Petiole)",
        functionSummary: "Primary site of photosynthesis, gas exchange, and transpiration.",
        detailedDescription: "Chlorophyll-rich leaf blades capture solar energy to convert CO₂ and water into glucose and oxygen. Stomata on the leaf surface regulate gas exchange and water vapor release."
    },
    FLOWER: {
        title: "Flower (Reproductive Organ)",
        functionSummary: "Produces pollen and ovules, attracts pollinators, and enables fertilization.",
        detailedDescription: "Petals (corolla) attract pollinators, sepals (calyx) protect the bud, stamens produce pollen on anthers, and the central pistil houses the ovary where fertilization leads to fruit and seed formation."
    },
    FRUIT: {
        title: "Fruit (Ripened Ovary)",
        functionSummary: "Protects developing seeds and aids in seed dispersal.",
        detailedDescription: "Following pollination and fertilization, the ovary wall develops into a fruit—ranging from dry capsules (Hibiscus) and achenes (Sunflower) to fleshy drupes (Mango, Neem) and rosehips."
    },
    SEED: {
        title: "Seed (Embryo & Reserve)",
        functionSummary: "Houses the dormant plant embryo and stored food until germination.",
        detailedDescription: "Protected by a seed coat (testa), each seed contains a plumule (future shoot), radicle (future root), and cotyledons/endosperm that nourish the seedling during germination."
    }
};

export const LEARNING_LESSONS = [
    {
        id: 1, title: "1. Root System & Mineral Uptake", partType: "ROOT", modelRef: "MODEL_SUNFLOWER",
        summary: "Taproots vs. fibrous roots, root hairs, and water absorption.",
        objectives: "• Distinguish taproot and fibrous root architectures.\n• Explain how root hairs maximize surface area for osmosis.",
        body: "Roots anchor the plant and absorb water plus essential nitrates, phosphates, and potassium. The root cap shields the growing apical meristem as it pushes through soil particles.",
        keyPoints: "Taproot = deep central axis • Root hairs = single-cell absorptive extensions • Xylem = upward water transport."
    },
    {
        id: 2, title: "2. Stem Structure & Vascular Transport", partType: "STEM", modelRef: "MODEL_TULSI",
        summary: "Nodes, internodes, xylem, and phloem transport pathways.",
        objectives: "• Identify nodes and internodes.\n• Contrast xylem upward flow with phloem sugar translocation.",
        body: "Stems arrange leaves to prevent self-shading and house vascular bundles. Tulsi displays a characteristic square stem, while Mango and Neem develop woody secondary trunks.",
        keyPoints: "Xylem moves water up • Phloem moves sugars bi-directionally • Woody stems provide long-term structural support."
    },
    {
        id: 3, title: "3. Leaf Anatomy & Photosynthesis", partType: "LEAF", modelRef: "MODEL_NEEM",
        summary: "Chloroplasts, stomata, transpiration pull, and compound leaves.",
        objectives: "• Trace the photosynthesis equation.\n• Explain how guard cells open and close stomata.",
        body: "Leaves maximize light capture using broad laminas or pinnate leaflets. Transpiration through stomata creates negative pressure that pulls water up through xylem vessels.",
        keyPoints: "6CO₂ + 6H₂O + light -> C₆H₁₂O₆ + 6O₂ • Midrib & veins deliver water and export sucrose."
    },
    {
        id: 4, title: "4. Flower Anatomy & Pollination", partType: "FLOWER", modelRef: "MODEL_HIBISCUS",
        summary: "Petals, calyx, stamens, pistil, and pollinator attraction.",
        objectives: "• Locate sepals, petals, stamens, and pistil on Hibiscus.\n• Describe how pollen reaches the stigma.",
        body: "Hibiscus displays a bright pink/red five-petaled corolla and a prominent golden-yellow staminal column that deposits pollen onto visiting pollinators.",
        keyPoints: "Stamen = Anther + Filament • Pistil = Stigma + Style + Ovary • Bright petals signal pollinators."
    },
    {
        id: 5, title: "5. Fruit Development & Dispersal", partType: "FRUIT", modelRef: "MODEL_MANGO",
        summary: "Pericarp layers (exocarp, mesocarp, endocarp) and dispersal.",
        objectives: "• Identify the three pericarp layers in a drupe.\n• Compare dry capsules with fleshy fruits.",
        body: "After fertilization, the ovary matures into a fruit. Mango forms a juicy mesocarp and stony endocarp, while Hibiscus forms a dry five-valved capsule.",
        keyPoints: "Exocarp = skin • Mesocarp = fleshy pulp • Endocarp = protective inner stone."
    },
    {
        id: 6, title: "6. Seed Structure & Germination", partType: "SEED", modelRef: "MODEL_ROSE",
        summary: "Seed coat, cotyledons, radicle emergence, and dormancy.",
        objectives: "• List conditions required for germination.\n• Trace radicle and plumule growth.",
        body: "Seeds remain dormant until adequate water, oxygen, and warmth trigger enzyme activation. The radicle emerges first to anchor the seedling before the shoot unfurls.",
        keyPoints: "Testa protects embryo • Cotyledons supply initial energy • Water + O₂ + warmth break dormancy."
    }
];

export const QUIZ_QUESTIONS = [
    { q: "Which vascular tissue transports water and minerals upward from roots to leaves?", opts: ["Phloem", "Xylem", "Cortex", "Pith"], ans: 1, exp: "Xylem vessels carry water and dissolved minerals upward from the root system." },
    { q: "What is the primary function of stomata on leaf surfaces?", opts: ["Anchor the stem", "Regulate gas exchange and transpiration", "Produce pollen", "Store starch"], ans: 1, exp: "Stomata allow CO₂ intake for photosynthesis and regulate water vapor release." },
    { q: "Which plant organ develops into a fruit after fertilization?", opts: ["Anther", "Sepal", "Ovary", "Petiole"], ans: 2, exp: "The ripened ovary of a flower forms the fruit surrounding the seeds." },
    { q: "Which of the following is characteristic of Hibiscus flowers?", opts: ["Square stem without petals", "Five-petaled corolla with central staminal column", "Needle leaves", "Underground tubers"], ans: 1, exp: "Hibiscus rosa-sinensis features five large petals and a prominent monadelphous staminal column." },
    { q: "What part of a germinating seed emerges first to anchor the seedling?", opts: ["Plumule", "Radicle", "Petal", "Endocarp"], ans: 1, exp: "The embryonic root (radicle) emerges first to absorb water and stabilize the plant." },
    { q: "Which pigment captures solar energy inside leaf chloroplasts?", opts: ["Melanin", "Chlorophyll", "Hemoglobin", "Keratin"], ans: 1, exp: "Chlorophyll absorbs red and blue light wavelengths to drive photosynthesis." },
    { q: "Tulsi (Ocimum tenuiflorum) belongs to the mint family (Lamiaceae), recognizable by its:", opts: ["Square stem and opposite leaves", "Woody conifer cones", "Floating lily pads", "Thorny climbing tendrils"], ans: 0, exp: "Members of Lamiaceae classically have square stems and decussate opposite leaves." },
    { q: "In a Mango drupe, the hard pit surrounding the seed is the:", opts: ["Exocarp", "Mesocarp", "Endocarp", "Calyx"], ans: 2, exp: "A drupe has a thin exocarp skin, fleshy mesocarp, and stony endocarp." },
    { q: "Which flower structure produces pollen grains?", opts: ["Anther", "Stigma", "Sepal", "Ovule"], ans: 0, exp: "Pollen grains develop inside the microsporangia of the anther." },
    { q: "Why do roots grow microscopic root hairs?", opts: ["To attract bees", "To greatly increase surface area for water absorption", "To perform photosynthesis", "To disperse seeds"], ans: 1, exp: "Root hairs dramatically expand contact area with soil moisture and ions." }
];

export const FLOWER_CATALOG = [
    { id: "hibiscus", name: "Hibiscus", sci: "Hibiscus rosa-sinensis", petalHex: "#E91E63", centerHex: "#FFC107", marker: "MK-HIB-03", desc: "Five-petaled crimson-pink trumpet bloom with golden staminal anthers." },
    { id: "rose", name: "Rose", sci: "Rosa chinensis", petalHex: "#D81B60", centerHex: "#FFB300", marker: "MK-ROS-02", desc: "Layered velvety crimson-pink rosette with thorny stem and compound leaves." },
    { id: "sunflower", name: "Sunflower", sci: "Helianthus annuus", petalHex: "#FFB300", centerHex: "#4E342E", marker: "MK-SUN-01", desc: "Radiant golden ray florets framing a dark textured seed disc." },
    { id: "lotus", name: "Lotus", sci: "Nelumbo nucifera", petalHex: "#F06292", centerHex: "#FDD835", marker: null, desc: "Sacred multi-tiered pink cupped bloom with golden seed pod and lily pad." },
    { id: "tulip", name: "Tulip", sci: "Tulipa gesneriana", petalHex: "#E53935", centerHex: "#FFB300", marker: null, desc: "Tall chalice-shaped coral-red goblet bloom framed by strap leaves." },
    { id: "jasmine", name: "Jasmine", sci: "Jasminum sambac", petalHex: "#F5F5F5", centerHex: "#FFC107", marker: null, desc: "Fragrant cluster of ivory star-shaped blooms with golden centers." },
    { id: "orchid", name: "Orchid", sci: "Phalaenopsis aphrodite", petalHex: "#9C27B0", centerHex: "#E91E63", marker: null, desc: "Symmetrical violet moth-orchid blossom with flared wings and ruffled lip." },
    { id: "marigold", name: "Marigold", sci: "Tagetes erecta", petalHex: "#FF6D00", centerHex: "#E65100", marker: null, desc: "Dense ruffled tangerine-gold pom-pom bloom with green foliage." },
    { id: "lily", name: "Lily", sci: "Lilium orientalis", petalHex: "#F48FB1", centerHex: "#6D4C41", marker: null, desc: "Six-pointed flared trumpet lily with curving stamens and dark anthers." },
    { id: "daisy", name: "Daisy", sci: "Leucanthemum vulgare", petalHex: "#F5F5F5", centerHex: "#FFD600", marker: null, desc: "Crisp white radiating ray petals surrounding a sunny golden dome." }
];
