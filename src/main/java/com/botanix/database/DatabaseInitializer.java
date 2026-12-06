package com.botanix.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Automatically creates all 8 required SQLite tables and seeds initial botanical records,
 * anatomy parts, learning modules, and 32 quiz questions on first launch.
 */
public class DatabaseInitializer {

    private final DatabaseManager databaseManager;

    public DatabaseInitializer(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public void initialize() {
        try (Connection conn = databaseManager.openConnection()) {
            createTables(conn);
            seedCategories(conn);
            seedPlants(conn);
            seedPlantParts(conn);
            seedLearningModules(conn);
            seedQuizQuestions(conn);
            seedInitialActivity(conn);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to initialize BotaniX AR database", e);
        }
    }

    private void createTables(Connection conn) throws SQLException {
        String[] statements = {
            "CREATE TABLE IF NOT EXISTS plant_categories (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL UNIQUE, " +
                "description TEXT NOT NULL, " +
                "icon_name TEXT DEFAULT 'leaf')",

            "CREATE TABLE IF NOT EXISTS plants (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "common_name TEXT NOT NULL, " +
                "scientific_name TEXT NOT NULL, " +
                "category_id INTEGER NOT NULL, " +
                "description TEXT NOT NULL, " +
                "habitat TEXT NOT NULL, " +
                "uses TEXT NOT NULL, " +
                "image_path TEXT NOT NULL, " +
                "marker_code TEXT NOT NULL UNIQUE, " +
                "model_reference TEXT NOT NULL, " +
                "created_at TEXT NOT NULL DEFAULT (datetime('now')), " +
                "FOREIGN KEY (category_id) REFERENCES plant_categories(id) ON DELETE RESTRICT)",

            "CREATE TABLE IF NOT EXISTS plant_parts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "plant_id INTEGER, " +
                "part_type TEXT NOT NULL, " +
                "title TEXT NOT NULL, " +
                "function_summary TEXT NOT NULL, " +
                "detailed_description TEXT NOT NULL, " +
                "illustration_path TEXT, " +
                "FOREIGN KEY (plant_id) REFERENCES plants(id) ON DELETE CASCADE)",

            "CREATE TABLE IF NOT EXISTS learning_modules (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "order_index INTEGER NOT NULL UNIQUE, " +
                "title TEXT NOT NULL, " +
                "topic_key TEXT NOT NULL UNIQUE, " +
                "summary TEXT NOT NULL, " +
                "objectives TEXT NOT NULL DEFAULT '', " +
                "content_body TEXT NOT NULL, " +
                "key_points TEXT NOT NULL, " +
                "related_part_type TEXT NOT NULL, " +
                "related_model_ref TEXT NOT NULL, " +
                "completed INTEGER NOT NULL DEFAULT 0)",

            "CREATE TABLE IF NOT EXISTS quiz_questions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "question_text TEXT NOT NULL, " +
                "category TEXT NOT NULL, " +
                "difficulty TEXT NOT NULL, " +
                "explanation TEXT NOT NULL)",

            "CREATE TABLE IF NOT EXISTS quiz_options (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "question_id INTEGER NOT NULL, " +
                "option_index INTEGER NOT NULL, " +
                "option_text TEXT NOT NULL, " +
                "is_correct INTEGER NOT NULL DEFAULT 0, " +
                "FOREIGN KEY (question_id) REFERENCES quiz_questions(id) ON DELETE CASCADE)",

            "CREATE TABLE IF NOT EXISTS quiz_results (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "student_name TEXT NOT NULL, " +
                "topic_filter TEXT NOT NULL, " +
                "total_questions INTEGER NOT NULL, " +
                "correct_answers INTEGER NOT NULL, " +
                "score_percentage REAL NOT NULL, " +
                "taken_at TEXT NOT NULL DEFAULT (datetime('now')))",

            "CREATE TABLE IF NOT EXISTS activity_history (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "activity_type TEXT NOT NULL, " +
                "description TEXT NOT NULL, " +
                "related_entity TEXT, " +
                "timestamp TEXT NOT NULL DEFAULT (datetime('now')))"
        };

        try (Statement stmt = conn.createStatement()) {
            for (String sql : statements) {
                stmt.execute(sql);
            }
        }
    }

    private int countRows(Connection conn, String table) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private void seedCategories(Connection conn) throws SQLException {
        if (countRows(conn, "plant_categories") > 0) {
            return;
        }
        String sql = "INSERT INTO plant_categories (name, description, icon_name) VALUES (?, ?, ?)";
        Object[][] categories = {
            {"Flowering Herbs", "Non-woody herbaceous plants known for prominent blossoms and heliotropic or seasonal growth.", "sun"},
            {"Ornamental Shrubs", "Woody perennial shrubs cultivated for colorful multi-petaled flowers and garden landscapes.", "flower"},
            {"Medicinal Herbs", "Aromatic and therapeutic plants rich in essential oils, phytochemicals, and traditional remedies.", "herb"},
            {"Fruit & Timber Trees", "Large perennial woody trees producing edible fruits, dense canopies, and ecological benefits.", "tree"}
        };
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] cat : categories) {
                ps.setString(1, (String) cat[0]);
                ps.setString(2, (String) cat[1]);
                ps.setString(3, (String) cat[2]);
                ps.executeUpdate();
            }
        }
    }

    private int findCategoryId(Connection conn, String name) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM plant_categories WHERE name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 1;
    }

    private void seedPlants(Connection conn) throws SQLException {
        if (countRows(conn, "plants") > 0) {
            return;
        }
        int herbsId = findCategoryId(conn, "Flowering Herbs");
        int shrubsId = findCategoryId(conn, "Ornamental Shrubs");
        int medicinalId = findCategoryId(conn, "Medicinal Herbs");
        int treesId = findCategoryId(conn, "Fruit & Timber Trees");

        String sql = "INSERT INTO plants (common_name, scientific_name, category_id, description, habitat, uses, image_path, marker_code, model_reference) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Object[][] plants = {
            {
                "Sunflower", "Helianthus annuus", herbsId,
                "A tall annual dicot plant of the family Asteraceae characterized by a large composite flower head (capitulum) composed of bright yellow ray florets surrounding hundreds of spiral-arranged disc florets.",
                "Sunny temperate and subtropical plains, fertile well-drained agricultural fields, and open meadows.",
                "Edible sunflower oil extraction, roasted nutritious seeds, bird feed, ornamental gardening, and phytoremediation of soil.",
                "/images/sunflower.png", "MK-SUN-01", "MODEL_SUNFLOWER"
            },
            {
                "Rose", "Rosa indica", shrubsId,
                "A woody perennial flowering shrub of the Rosaceae family featuring thorny stems with prickles, pinnately compound serrated leaves, and fragrant layered spiral petals.",
                "Temperate gardens, subtropical hill slopes, well-drained loamy soils with moderate sunlight.",
                "Perfumery and rose water distillation, ornamental horticulture, culinary syrups, and vitamin-C-rich rosehip extracts.",
                "/images/rose.png", "MK-ROS-02", "MODEL_ROSE"
            },
            {
                "Hibiscus", "Hibiscus rosa-sinensis", shrubsId,
                "An evergreen tropical flowering shrub in the Malvaceae family famous for its large five-petaled trumpet-shaped corolla and elongated central monadelphous staminal column.",
                "Tropical and subtropical regions, humid coastal plains, home gardens, and warm greenhouse environments.",
                "Herbal tea infusions, natural hair conditioning oils, landscape hedging, natural pH indicator pigments, and pollination ecology.",
                "/images/hibiscus.png", "MK-HIB-03", "MODEL_HIBISCUS"
            },
            {
                "Tulsi", "Ocimum tenuiflorum", medicinalId,
                "Sacred aromatic perennial herb of the Lamiaceae (mint) family with square purple-tinted stems, opposite decussate leaves, and vertical raceme spikes of tiny whorl blossoms.",
                "Indian subcontinent tropical and warm temperate courtyards, fertile moist loamy soils, and sunlit herb beds.",
                "Ayurvedic respiratory remedies, herbal immunity teas, eugenol essential oil extraction, and natural antimicrobial preparations.",
                "/images/tulsi.png", "MK-TUL-04", "MODEL_TULSI"
            },
            {
                "Mango", "Mangifera indica", treesId,
                "A large evergreen tropical fruit tree of the Anacardiaceae family with a deep taproot, dense spreading canopy of lanceolate leaves, terminal panicle blossoms, and fleshy drupe fruits.",
                "Tropical lowlands and monsoon climates across South Asia, deep alluvial soils with distinct dry flowering seasons.",
                "Fresh culinary fruit rich in vitamins A and C, timber carpentry, pickles and preserves, and shade agroforestry.",
                "/images/mango.png", "MK-MAN-05", "MODEL_MANGO"
            },
            {
                "Neem", "Azadirachta indica", treesId,
                "A fast-growing drought-tolerant evergreen tree of the Meliaceae family known for its deeply fissured bark, feathery pinnately compound leaves, fragrant white star flowers, and azadirachtin-rich seeds.",
                "Arid, semi-arid, and tropical deciduous regions with deep sandy or rocky soils.",
                "Natural biopesticides (azadirachtin), traditional dental twigs, medicinal skin oils, soil enrichment cake, and urban shade.",
                "/images/neem.png", "MK-NEE-06", "MODEL_NEEM"
            }
        };

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] p : plants) {
                ps.setString(1, (String) p[0]);
                ps.setString(2, (String) p[1]);
                ps.setInt(3, (Integer) p[2]);
                ps.setString(4, (String) p[3]);
                ps.setString(5, (String) p[4]);
                ps.setString(6, (String) p[5]);
                ps.setString(7, (String) p[6]);
                ps.setString(8, (String) p[7]);
                ps.setString(9, (String) p[8]);
                ps.executeUpdate();
            }
        }
    }

    private void seedPlantParts(Connection conn) throws SQLException {
        if (countRows(conn, "plant_parts") > 0) {
            return;
        }
        String sql = "INSERT INTO plant_parts (plant_id, part_type, title, function_summary, detailed_description, illustration_path) VALUES (?, ?, ?, ?, ?, ?)";
        Object[][] parts = {
            {
                null, "ROOT", "Root System",
                "Anchors the plant firmly in soil and absorbs water plus dissolved mineral nutrients.",
                "The root is typically the underground, positively geotropic axis of vascular plants. Major regions include the protective root cap, apical meristem (zone of cell division), zone of elongation, and zone of maturation bearing microscopic root hairs that dramatically expand absorptive surface area. Taproot systems (common in dicots like Mango, Neem, and Sunflower) feature a dominant primary root, while fibrous root systems (common in grasses and herbs like Tulsi) form dense branching networks near the surface.",
                "diagram:ROOT"
            },
            {
                null, "STEM", "Stem & Vascular Axis",
                "Supports leaves, flowers, and fruits while conducting water (xylem) and sugars (phloem).",
                "The stem forms the ascending structural axis of the shoot system, divided into nodes (where leaves and axillary buds arise) and internodes. Internally, vascular bundles contain xylem vessels that transport water and minerals upward via transpiration pull, and phloem sieve tubes that translocate photosynthetic sugars from source leaves to growing tissues and storage organs. Woody stems develop secondary xylem (wood) and protective bark.",
                "diagram:STEM"
            },
            {
                null, "LEAF", "Leaf Blade & Venation",
                "Primary site of photosynthesis, gas exchange through stomata, and transpiration.",
                "Leaves are flattened lateral appendages optimized for capturing solar radiation. A typical dicot leaf consists of a petiole (stalk) and lamina (blade) traversed by a midrib and reticulate veins. Internally, chlorophyll-packed palisade and spongy mesophyll cells perform photosynthesis (6CO2 + 6H2O -> C6H12O6 + 6O2), while microscopic epidermal pores called stomata—flanked by guard cells—regulate CO2 uptake and water vapor release.",
                "diagram:LEAF"
            },
            {
                null, "FLOWER", "Flower (Reproductive Organ)",
                "Facilitates sexual reproduction through pollination, fertilization, and ovule formation.",
                "The flower is a modified determinate shoot specialized for angiosperm reproduction. Arranged in four concentric whorls on the receptacle: (1) Calyx (sepals protecting the bud), (2) Corolla (colorful petals attracting pollinators), (3) Androecium (stamens with pollen-producing anthers and filaments), and (4) Gynoecium (pistil/carpel comprising stigma, style, and ovary containing ovules).",
                "diagram:FLOWER"
            },
            {
                null, "FRUIT", "Fruit (Mature Ovary)",
                "Protects developing seeds and aids in seed dispersal via wind, water, or animals.",
                "Following double fertilization in flowering plants, the ovary wall matures into the pericarp—often differentiated into outer exocarp, fleshy mesocarp, and inner endocarp—forming the fruit. Fleshy fruits such as Mango drupes attract animal dispersers, whereas dry fruits such as Sunflower achenes or Hibiscus capsules split or travel by wind to colonize new habitats.",
                "diagram:FRUIT"
            },
            {
                null, "SEED", "Seed (Embryo & Food Reserve)",
                "Houses the dormant plant embryo and stored endosperm/cotyledons until germination.",
                "A seed develops from a fertilized ovule and contains three core structures: a tough protective seed coat (testa), the embryonic plant (radicle for root, plumule for shoot, and hypocotyl), and nutrient reserves stored in cotyledons or endosperm. Under favorable moisture, oxygen, and temperature, dormancy breaks and germination begins with radicle emergence.",
                "diagram:SEED"
            }
        };

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] part : parts) {
                ps.setNull(1, java.sql.Types.INTEGER);
                ps.setString(2, (String) part[1]);
                ps.setString(3, (String) part[2]);
                ps.setString(4, (String) part[3]);
                ps.setString(5, (String) part[4]);
                ps.setString(6, (String) part[5]);
                ps.executeUpdate();
            }
        }
    }

    private boolean hasColumn(Connection conn, String table, String column) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private void seedLearningModules(Connection conn) throws SQLException {
        boolean migratedSchema = false;
        if (!hasColumn(conn, "learning_modules", "objectives")) {
            try (Statement st = conn.createStatement()) {
                st.execute("ALTER TABLE learning_modules ADD COLUMN objectives TEXT NOT NULL DEFAULT ''");
            }
            migratedSchema = true;
        }

        if (countRows(conn, "learning_modules") > 0 && !migratedSchema) {
            return;
        }

        // Preserve any previously completed lesson topic_keys when migrating an existing user database
        java.util.Set<String> completedKeys = new java.util.HashSet<>();
        if (migratedSchema) {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT topic_key FROM learning_modules WHERE completed = 1")) {
                while (rs.next()) {
                    completedKeys.add(rs.getString("topic_key"));
                }
            }
            try (Statement st = conn.createStatement()) {
                st.execute("DELETE FROM learning_modules");
            }
        }

        String sql = "INSERT INTO learning_modules (order_index, title, topic_key, summary, objectives, content_body, key_points, related_part_type, related_model_ref, completed) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Object[][] modules = {
            {
                1, "1. Introduction to Botany and Plant Life", "INTRO_BOTANY",
                "Discover how vascular plants convert sunlight into chemical energy and organize into root and shoot systems.",
                "• Understand the scope of botany and autotrophic plant nutrition.\n• Distinguish between the underground Root System and above-ground Shoot System.\n• Identify major plant groups (herbs, shrubs, and trees) using binomial nomenclature.",
                "Botany is the scientific study of plants—from delicate medicinal herbs like Tulsi to towering evergreen trees like Mango and Neem. Terrestrial vascular plants (tracheophytes) are organized into two complementary systems: the underground Root System for anchorage and absorption, and the above-ground Shoot System (stems, leaves, flowers, and fruits) for light capture and reproduction.\n\nThrough photosynthesis inside chloroplasts, plants convert sunlight, carbon dioxide, and water into glucose and oxygen, forming the energetic foundation of terrestrial ecosystems. Scientists classify plants using binomial nomenclature (Genus + species, e.g., Helianthus annuus for Sunflower).",
                "• Plants are autotrophic producers driving terrestrial food webs.\n• Root System absorbs water/minerals; Shoot System performs photosynthesis and reproduction.\n• Vascular bundles (xylem & phloem) transport sap throughout the plant body.\n• Binomial names pair Genus (capitalized) + species (lowercase).",
                "LEAF", "MODEL_SUNFLOWER", 0
            },
            {
                2, "2. Root System and Its Functions", "ROOT_STRUCTURE",
                "Examine taproots, fibrous roots, root caps, and microscopic root hairs responsible for soil anchorage and nutrient uptake.",
                "• Compare taproot systems (Mango, Neem, Sunflower) with fibrous root systems (Tulsi).\n• Identify developmental root zones: root cap, meristem, elongation, and maturation.\n• Explain how root hairs and the Casparian strip regulate water and mineral absorption.",
                "The root is the positively geotropic organ anchoring the plant firmly in soil while absorbing water and essential mineral ions. Moving upward from the growing tip, a root exhibits four zones: the protective Root Cap secreting lubricating mucilage, the Apical Meristem generating new cells, the Zone of Elongation pushing the tip deeper, and the Zone of Maturation covered in slender Root Hairs.\n\nIn dicot species such as Mango, Neem, and Sunflower, a single thick primary taproot grows deep into soil with lateral branches. In contrast, herbs such as Tulsi form dense branching networks near the soil surface. Inside the root, the endodermal Casparian strip ensures selective ion transport into central xylem vessels.",
                "• Primary functions: Anchorage, water absorption, mineral uptake, and food storage.\n• Taproots penetrate deeply; fibrous roots stabilize topsoil efficiently.\n• Root hairs dramatically multiply absorptive surface area.\n• Root cap shields delicate dividing meristem cells.",
                "ROOT", "MODEL_NEEM", 0
            },
            {
                3, "3. Stem Structure and Functions", "STEM_STRUCTURE",
                "Explore nodes, internodes, vascular bundles (xylem & phloem), and structural stem adaptations.",
                "• Identify stem nodes, internodes, and axillary buds.\n• Differentiate upward water transport in xylem from bidirectional sugar transport in phloem.\n• Recognize stem adaptations such as thorny Rose stems, square Tulsi stems, and woody tree trunks.",
                "The stem forms the ascending structural axis of the shoot system, elevating leaves toward sunlight and displaying flowers to pollinators. Stems are divided into nodes (attachment points for leaves and buds) and intervening internodes.\n\nInside the stem, vascular bundles house two specialized tissues: Xylem vessels carry water and dissolved minerals upward from roots via transpiration pull, while Phloem sieve tubes translocate photosynthetic sucrose from leaves to growing shoots, roots, and developing fruits. Woody perennials like Mango and Neem expand radially via vascular cambium to form durable wood and protective bark, while Tulsi exhibits four-angled square aromatic stems and Rose develops defensive prickles.",
                "• Xylem conducts water/minerals upward (unidirectional).\n• Phloem distributes sugars from source leaves to sinks (bidirectional).\n• Nodes bear leaves and axillary buds; internodes control plant height.\n• Vascular cambium produces annual secondary growth in woody shrubs and trees.",
                "STEM", "MODEL_ROSE", 0
            },
            {
                4, "4. Leaf Structure and Photosynthesis", "LEAF_STRUCTURE",
                "Study petiole, lamina, reticulate venation, mesophyll chloroplasts, and stomatal gas exchange.",
                "• Name external leaf parts: petiole, lamina (blade), midrib, and veins.\n• Relate palisade mesophyll and chlorophyll to light-dependent photosynthesis.\n• Explain how guard cells regulate stomatal opening for CO2 uptake and transpiration.",
                "Leaves are flattened solar-harvesting organs specialized for photosynthesis (6CO2 + 6H2O -> C6H12O6 + 6O2). A typical leaf attaches to a stem node via a petiole (stalk) that extends into the leaf blade (lamina) along a central midrib and branching veins.\n\nInternally, a waxy cuticle limits uncontrolled evaporation over the upper epidermis. Directly beneath lies the Palisade Mesophyll—columnar cells packed with chlorophyll-rich chloroplasts—above airy Spongy Mesophyll that facilitates CO2 diffusion. Microscopic stomata on the leaf underside, flanked by turgor-controlled guard cells, balance CO2 entry against water vapor loss (transpiration). Leaf shapes vary widely across species: broad heart-shaped leaves in Sunflower, glossy ovate leaves in Hibiscus, lanceolate leaves in Mango, and pinnately compound leaflets in Neem.",
                "• Chloroplasts in mesophyll cells convert solar energy into glucose.\n• Guard cells open/close stomata to regulate CO2 intake and transpiration.\n• Reticulate venation provides mechanical support and redundant sap channels.\n• Simple leaves have one blade (Mango); compound leaves have multiple leaflets (Rose, Neem).",
                "LEAF", "MODEL_MANGO", 0
            },
            {
                5, "5. Flower Structure and Reproduction", "FLOWER_STRUCTURE",
                "Analyze the four floral whorls—calyx, corolla, stamens, and pistil—across simple and composite blooms.",
                "• Identify the four floral whorls: sepals, petals, stamens, and carpels/pistil.\n• Trace pollination from pollen-producing anthers to the receptive stigma and ovules.\n• Contrast solitary flowers (Hibiscus), layered blooms (Rose), and composite capitula (Sunflower).",
                "The flower is the specialized sexual reproductive shoot of angiosperms. Its four concentric whorls sit on the receptacle: (1) Calyx (green sepals protecting the bud), (2) Corolla (colorful petals attracting pollinators), (3) Androecium (male stamens consisting of filament and pollen-bearing anther), and (4) Gynoecium (female pistil consisting of sticky stigma, slender style, and ovule-housing ovary).\n\nBotanix AR showcases diverse floral designs: Hibiscus features five broad red petals and a prominent fused staminal column; Rose arranges crimson petals in concentric spirals; Tulsi clusters tiny purple whorls along vertical spikes; and Sunflower forms a composite capitulum where outer yellow ray florets attract bees to hundreds of central fertile disc florets.",
                "• Sepals protect buds; petals attract insect or bird pollinators.\n• Anthers produce pollen grains; ovary encloses ovules.\n• Pollination transfers pollen to stigma, leading to fertilization inside the ovary.\n• Sunflower heads pack hundreds of florets in Fibonacci spirals.",
                "FLOWER", "MODEL_HIBISCUS", 0
            },
            {
                6, "6. Fruit Structure and Seed Development", "FRUIT_SEED_STRUCTURE",
                "Follow post-fertilization ovary maturation into fleshy or dry fruits and examine seed anatomy and germination.",
                "• Distinguish fruit layers (exocarp, mesocarp, endocarp) derived from the ovary wall.\n• Compare fleshy drupes (Mango, Neem) with dry achenes (Sunflower) and capsules (Hibiscus).\n• Identify seed parts (testa, cotyledons, radicle, plumule) and germination triggers.",
                "After double fertilization, hormonal signals transform the flower's ovary wall into the fruit (pericarp) while each fertilized ovule matures into a seed. Fruits shield developing seeds and facilitate dispersal by animals, wind, or mechanical splitting.\n\nIn a Mango drupe, the pericarp differentiates into a smooth outer skin (exocarp), sweet juicy pulp (mesocarp), and a woody protective stone (endocarp) surrounding a large seed. By contrast, Sunflower produces dry single-seeded achenes, Rose forms vitamin-rich rosehips, and Hibiscus develops 5-valved capsules. Inside every seed, a protective coat (testa) encloses nutrient-rich cotyledons and the miniature embryo—whose radicle emerges first as the primary root when water, oxygen, and warmth trigger germination.",
                "• Fruit = mature ovary protecting and dispersing seeds; Seed = mature fertilized ovule.\n• Mango & Neem produce fleshy drupes; Sunflower produces dry achenes.\n• Seed structure: Testa (coat), Cotyledons (food), Radicle (root), Plumule (shoot).\n• Germination requires moisture, oxygen, and suitable temperature.",
                "FRUIT", "MODEL_MANGO", 0
            }
        };

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] m : modules) {
                String topicKey = (String) m[2];
                int completed = completedKeys.contains(topicKey) ? 1 : (Integer) m[9];
                ps.setInt(1, (Integer) m[0]);
                ps.setString(2, (String) m[1]);
                ps.setString(3, topicKey);
                ps.setString(4, (String) m[3]);
                ps.setString(5, (String) m[4]);
                ps.setString(6, (String) m[5]);
                ps.setString(7, (String) m[6]);
                ps.setString(8, (String) m[7]);
                ps.setString(9, (String) m[8]);
                ps.setInt(10, completed);
                ps.executeUpdate();
            }
        }
    }

    private void seedQuizQuestions(Connection conn) throws SQLException {
        if (countRows(conn, "quiz_questions") > 0) {
            return;
        }
        String insertQ = "INSERT INTO quiz_questions (question_text, category, difficulty, explanation) VALUES (?, ?, ?, ?)";
        String insertOpt = "INSERT INTO quiz_options (question_id, option_index, option_text, is_correct) VALUES (?, ?, ?, ?)";

        Object[][] questions = {
            // Roots (5)
            {"Which microscopic root structure greatly increases the surface area for water and mineral absorption?", "Root Anatomy", "Easy",
             "Root hairs are tubular extensions of epidermal cells in the maturation zone that dramatically expand soil contact.",
             new String[]{"Root cap", "Root hairs", "Lenticels", "Stomata"}, 2},
            {"What protects the delicate apical meristem as a root pushes downward through abrasive soil?", "Root Anatomy", "Easy",
             "The root cap shields the dividing meristematic cells and secretes lubricating mucilage.",
             new String[]{"Root cap", "Casparian strip", "Cortex", "Petiole"}, 1},
            {"Which type of root system consists of one dominant primary root with smaller lateral branches?", "Root Anatomy", "Easy",
             "Dicot trees and plants such as Mango, Neem, and Sunflower typically develop a deep taproot system.",
             new String[]{"Fibrous root system", "Taproot system", "Adventitious prop root", "Aerial haustorium"}, 2},
            {"Which waterproof band in the root endodermis regulates selective movement of water and ions into the vascular cylinder?", "Root Anatomy", "Medium",
             "The Casparian strip blocks apoplastic flow, forcing water and dissolved minerals across selective cell membranes.",
             new String[]{"Cuticle", "Casparian strip", "Mesophyll", "Guard ring"}, 2},
            {"Positive geotropism (gravitropism) causes plant roots to grow primarily in which direction?", "Root Anatomy", "Easy",
             "Roots exhibit positive gravitropism, growing downward in the direction of gravity to anchor the plant and find moisture.",
             new String[]{"Toward sunlight", "Downward into soil", "Horizontally along bark", "Toward wind"}, 2},

            // Stems (5)
            {"Which vascular tissue transports water and dissolved minerals upward from roots to leaves?", "Stem & Transport", "Easy",
             "Xylem vessels conduct water and mineral ions upward driven by root pressure and transpiration pull.",
             new String[]{"Phloem", "Xylem", "Cambium", "Epidermis"}, 2},
            {"What is the primary role of phloem tissue inside a plant stem?", "Stem & Transport", "Easy",
             "Phloem sieve tubes translocate photosynthetic sugars (sucrose) from source leaves to growing shoots, fruits, and roots.",
             new String[]{"Water absorption from air", "Transporting sugars and organic nutrients", "Protecting buds from frost", "Producing pollen"}, 2},
            {"On a stem, what is the specific region where leaves and axillary buds attach?", "Stem & Transport", "Easy",
             "Leaves and buds originate at nodes, while the stem segments between successive nodes are called internodes.",
             new String[]{"Internode", "Node", "Receptacle", "Radicle"}, 2},
            {"Which featured BotaniX AR plant is characteristically recognized by square-cross-section aromatic stems?", "Plant Species", "Medium",
             "Tulsi (Ocimum tenuiflorum) belongs to the Lamiaceae mint family, famous for four-angled square stems and opposite leaves.",
             new String[]{"Sunflower", "Mango", "Tulsi", "Neem"}, 3},
            {"In woody dicot trees like Mango and Neem, which meristematic layer produces secondary xylem (wood) and secondary phloem?", "Stem & Transport", "Hard",
             "The vascular cambium divides laterally to add rings of secondary xylem inward and secondary phloem outward.",
             new String[]{"Vascular cambium", "Root cap", "Palisade parenchyma", "Stigma"}, 1},

            // Leaves (6)
            {"Which cellular organelle inside leaf mesophyll cells carries out photosynthesis?", "Leaf Anatomy", "Easy",
             "Chloroplasts contain chlorophyll pigments that capture light energy to convert CO2 and water into glucose.",
             new String[]{"Mitochondrion", "Chloroplast", "Vacuole", "Ribosome"}, 2},
            {"What specialized epidermal cells flank each stomatal pore to control gas exchange and transpiration?", "Leaf Anatomy", "Easy",
             "Pairs of guard cells change turgor pressure to open or close the stoma in response to light and hydration.",
             new String[]{"Guard cells", "Companion cells", "Root hair cells", "Sclereids"}, 1},
            {"Which internal leaf tissue layer is densely packed with columnar cells directly below the upper epidermis for maximum light capture?", "Leaf Anatomy", "Medium",
             "Palisade mesophyll cells stand upright like columns packed with chloroplasts to absorb incoming sunlight.",
             new String[]{"Spongy mesophyll", "Palisade mesophyll", "Endodermis", "Pericarp"}, 2},
            {"What pattern of leaf veins is characteristic of dicot plants such as Hibiscus and Mango?", "Leaf Anatomy", "Easy",
             "Dicot leaves feature reticulate (net-like) venation, whereas monocots typically show parallel venation.",
             new String[]{"Parallel venation", "Reticulate (netted) venation", "Spiral venation", "Unveined lamina"}, 2},
            {"Which plant among the initial BotaniX AR species has pinnately compound leaves composed of many narrow serrated leaflets?", "Plant Species", "Medium",
             "Neem (Azadirachta indica) features feathery pinnately compound leaves with numerous asymmetrical serrated leaflets.",
             new String[]{"Hibiscus", "Mango", "Neem", "Sunflower"}, 3},
            {"What is the stalk that attaches a leaf blade to the stem node called?", "Leaf Anatomy", "Easy",
             "The petiole supports the leaf lamina and conducts xylem and phloem sap between the stem and leaf veins.",
             new String[]{"Petiole", "Pedicel", "Filament", "Hypocotyl"}, 1},

            // Flowers (6)
            {"Which floral whorl consists of colorful petals designed to attract pollinators?", "Flower Anatomy", "Easy",
             "The corolla is formed by petals, sitting just inside the green protective sepals of the calyx.",
             new String[]{"Calyx", "Corolla", "Androecium", "Gynoecium"}, 2},
            {"In a flower, which two structures together make up a stamen (male reproductive unit)?", "Flower Anatomy", "Medium",
             "A stamen consists of a pollen-producing anther supported by a slender stalk called the filament.",
             new String[]{"Stigma and style", "Anther and filament", "Sepal and petal", "Ovary and ovule"}, 2},
            {"Which part of the pistil receives pollen grains during pollination?", "Flower Anatomy", "Easy",
             "The stigma at the tip of the carpel is sticky or feathery to trap pollen grains.",
             new String[]{"Stigma", "Filament", "Sepal", "Receptacle"}, 1},
            {"A Sunflower head (Helianthus annuus) is botanically what type of floral structure?", "Plant Species", "Medium",
             "Sunflower has a composite inflorescence called a capitulum made of outer ray florets and central disc florets.",
             new String[]{"Single solitary flower", "Composite capitulum inflorescence", "Conifer cone", "Fleshy drupe"}, 2},
            {"Which plant features a prominent elongated monadelphous staminal column protruding from the center of five large petals?", "Plant Species", "Medium",
             "Hibiscus rosa-sinensis is easily identified by its fused staminal tube bearing numerous golden anthers.",
             new String[]{"Hibiscus", "Tulsi", "Neem", "Rose"}, 1},
            {"Which outermost whorl of green leaf-like structures protects an unopened flower bud?", "Flower Anatomy", "Easy",
             "Sepals form the calyx, enclosing and shielding the delicate inner petals and reproductive organs in the bud stage.",
             new String[]{"Stamens", "Sepals (Calyx)", "Carpels", "Cotyledons"}, 2},

            // Fruits & Seeds (5)
            {"After fertilization in angiosperms, which floral structure matures into the fruit?", "Fruit & Seed", "Easy",
             "The ovary wall develops into the pericarp of the fruit while fertilized ovules inside become seeds.",
             new String[]{"Anther", "Ovary", "Petal", "Sepal"}, 2},
            {"Botanically, what type of fleshy single-seeded fruit with a stony inner pit is a Mango?", "Fruit & Seed", "Medium",
             "Mango is a drupe (stone fruit), having a thin exocarp, fleshy mesocarp, and hard woody endocarp around the seed.",
             new String[]{"Berry", "Drupe", "Capsule", "Legume"}, 2},
            {"Inside a seed, which embryonic organ emerges first during germination to form the primary root?", "Fruit & Seed", "Medium",
             "The radicle grows downward first to anchor the seedling and absorb water before the plumule shoots upward.",
             new String[]{"Plumule", "Radicle", "Testa", "Micropyle"}, 2},
            {"What is the tough protective outer covering of a seed called?", "Fruit & Seed", "Easy",
             "The testa (seed coat) shields the dormant embryo from mechanical damage, drying, and pathogens.",
             new String[]{"Testa", "Endocarp", "Stigma", "Petiole"}, 1},
            {"Which three environmental factors are universally required to initiate germination in most viable non-dormant seeds?", "Fruit & Seed", "Easy",
             "Seeds need water for imbibition, oxygen for cellular respiration, and suitable temperature for enzyme activity.",
             new String[]{"Water, oxygen, and suitable temperature", "Darkness, frost, and nitrogen gas", "Only fertilizer and wind", "High salt, smoke, and vacuum"}, 1},

            // Classification & Species Knowledge (5)
            {"What is the correct scientific binomial name for the sacred Tulsi (Holy Basil) plant?", "Plant Classification", "Medium",
             "Tulsi is classified as Ocimum tenuiflorum (syn. Ocimum sanctum) in the family Lamiaceae.",
             new String[]{"Azadirachta indica", "Ocimum tenuiflorum", "Rosa indica", "Hibiscus rosa-sinensis"}, 2},
            {"Which natural compound extracted from Neem seeds is widely used as an eco-friendly biopesticide?", "Plant Species", "Hard",
             "Azadirachtin is the potent insect-growth-disrupting limonoid concentrated in Azadirachta indica seeds.",
             new String[]{"Eugenol", "Azadirachtin", "Lycopene", "Caffeine"}, 2},
            {"In binomial nomenclature, what does the first word of a scientific name (e.g., Mangifera in Mangifera indica) represent?", "Plant Classification", "Easy",
             "The first capitalized word denotes the Genus, and the second lowercase word denotes the species epithet.",
             new String[]{"Family", "Genus", "Order", "Kingdom"}, 2},
            {"Which featured plant belongs to the family Rosaceae and bears sharp epidermal outgrowths called prickles on its stem?", "Plant Species", "Easy",
             "Rose (Rosa indica) stems carry sharp epidermal prickles alongside pinnately compound serrated leaves.",
             new String[]{"Rose", "Sunflower", "Mango", "Tulsi"}, 1},
            {"How is water vapor mainly lost from plant leaves to drive upward xylem sap flow?", "Leaf Anatomy", "Medium",
             "Transpiration through open stomata generates negative tension that pulls water continuously up through xylem vessels.",
             new String[]{"Guttation through petals", "Transpiration through stomata", "Osmosis through bark", "Fermentation in fruits"}, 2}
        };

        try (PreparedStatement psQ = conn.prepareStatement(insertQ, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement psO = conn.prepareStatement(insertOpt)) {
            for (Object[] q : questions) {
                psQ.setString(1, (String) q[0]);
                psQ.setString(2, (String) q[1]);
                psQ.setString(3, (String) q[2]);
                psQ.setString(4, (String) q[3]);
                psQ.executeUpdate();

                int qId;
                try (ResultSet keys = psQ.getGeneratedKeys()) {
                    keys.next();
                    qId = keys.getInt(1);
                }

                String[] opts = (String[]) q[4];
                int correctIdx = (Integer) q[5];
                for (int i = 0; i < opts.length; i++) {
                    psO.setInt(1, qId);
                    psO.setInt(2, i + 1);
                    psO.setString(3, opts[i]);
                    psO.setInt(4, (i + 1 == correctIdx) ? 1 : 0);
                    psO.executeUpdate();
                }
            }
        }
    }

    private void seedInitialActivity(Connection conn) throws SQLException {
        if (countRows(conn, "activity_history") > 0) {
            return;
        }
        String sql = "INSERT INTO activity_history (activity_type, description, related_entity) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "SYSTEM");
            ps.setString(2, "BotaniX AR database initialized with 6 botanical species and 32 quiz questions.");
            ps.setString(3, "System Setup");
            ps.executeUpdate();
        }
    }
}
