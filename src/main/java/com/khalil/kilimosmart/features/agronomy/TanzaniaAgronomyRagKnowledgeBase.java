package com.khalil.kilimosmart.features.agronomy;

import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Component
public class TanzaniaAgronomyRagKnowledgeBase {

    public record AgronomyGuide(
            String id,
            String crop,
            String category,
            String titleSw,
            String titleEn,
            List<String> keywords,
            String severity,
            boolean quarantineAlert,
            String symptomsSw,
            String symptomsEn,
            String organicControlSw,
            String organicControlEn,
            String tpriChemicalSw,
            String tpriChemicalEn,
            String bombaDosageAndPhi,
            String antiScamWarningSw,
            String antiScamWarningEn,
            String sourceCitation
    ) {}

    private final List<AgronomyGuide> guides = List.of(
            new AgronomyGuide(
                    "TZ-MAIZE-FAW", "Mahindi (Maize)", "INSECT_PEST",
                    "Kiwavijeshi Vamizi (Fall Armyworm)", "Fall Armyworm (Spodoptera frugiperda)",
                    List.of("viwavijeshi", "kiwavijeshi", "armyworm", "matundu", "whorl", "funza", "unga", "frass", "mahindi", "maize", "caterpillar", "holes"),
                    "CRITICAL", true,
                    "Matundu kwenye majani machanga ya katikati (whorl) yenye kinyesi kama unga wa mbao (sawdust frass); funza ana alama ya Y kichwani.",
                    "Ragged holes and window-pane feeding in inner maize whorls with sawdust-like frass; larva has inverted Y mark on head.",
                    "Minyunyizie majivu au mchanga uliochanganywa na pilipili/mwarobaini (Neem) moja kwa moja katikati ya mmea (whorl), au panda Desmodium (Push-Pull).",
                    "Apply wood ash, fine soil, or Neem seed extract directly into central leaf whorls early morning, or use Push-Pull Desmodium intercropping.",
                    "Kiambato hai (TPRI): Emamectin benzoate 5% WG au Chlorantraniliprole / Indoxacarb. Puliza ndani ya katikati ya mmea asubuhi au jioni.",
                    "TPRI-registered active ingredients: Emamectin benzoate 5% WG or Chlorantraniliprole. Direct nozzle into central whorl early morning or evening.",
                    "Bomba la Lita 20: Gramu 10 za Emamectin benzoate 5% WG | PHI (Kusubiri kabla ya kuvuna): Siku 14",
                    "ONYO LA PEMBEJEO: Usinunue dawa ya ukungu (fungicide) kwa ajili ya viwavijeshi! Hakikisha namba ya usajili wa TPRI iko kwenye chupa.",
                    "INPUT WARNING: Never let an agro-shop sell you a fungicide for Fall Armyworm! Verify TPRI registration number on the bottle.",
                    "TARI & CABI Plantwise Tanzania — Mwongozo wa Kudhibiti Viwavijeshi"
            ),
            new AgronomyGuide(
                    "TZ-MAIZE-MLN", "Mahindi (Maize)", "VIRAL",
                    "Ugonjwa wa Mnyauko Kichaa wa Mahindi (MLN - Virusi)", "Maize Lethal Necrosis (MLN - Viral Disease)",
                    List.of("mln", "kunjamana", "manjano", "kukauka", "necrosis", "virusi", "viral", "kufa", "kingo"),
                    "CRITICAL", true,
                    "Majani yanageuka manjano na kukauka kuanzia pembeni kuelekea katikati, mmea unadumaa na mhindi hauzai punje.",
                    "Leaves turn chlorotic yellow and dry from margins inward (dead-heart), severe stunting, and barren cobs.",
                    "NG'OA NA CHOMA MOTO mimea iliyoathirika mara moja! Badilisha zao msimu ujao (panda maharage au viazi, sio mahindi/mtama).",
                    "ROGUE AND BURN infected plants immediately! Rotate with legumes (beans/cowpeas) next season to break viral cycle.",
                    "HAKUNA DAWA YA KUTIBU VIRUSI! Dhibiti wadudu wanaoeneza virusi (Thrips/Aphids) kwa Imidacloprid/Lambda-cyhalothrin tu kama wadudu wanaonekana.",
                    "NO CHEMICAL CURES VIRUSES! Only spray vector insects (thrips/aphids) if present; never waste money on fungicides.",
                    "Tiba ni kung'oa mimea migonjwa + Mbegu safi zilizothibitishwa na TOSCI",
                    "TAHADHARI KUBWA YA PESA: Muuzaji akikwambia dawa ya ukungu (kama Mancozeb) inatibu MLN, anakudanganya—MLN ni virusi, utapoteza pesa bure!",
                    "MONEY-SAVER ALERT: Do NOT buy fungicides (like Mancozeb) for MLN—viruses cannot be cured by foliar fungicides!",
                    "TARI Uyole / Selian & TOSCI Quarantine Advisory"
            ),
            new AgronomyGuide(
                    "TZ-TOMATO-TUTA", "Nyanya (Tomatoes)", "INSECT_PEST",
                    "Kantangaze wa Nyanya (Tuta absoluta)", "Tomato Leafminer (Tuta absoluta)",
                    List.of("kantangaze", "tuta", "nyanya", "tomato", "michirizi", "matunda", "toboa", "funza", "mabaka", "leafminer"),
                    "CRITICAL", true,
                    "Mabaka meupe yenye ngozi nyembamba kwenye majani (mines) na matundu madogo meusi kwenye matunda ya nyanya yanayosababisha kuoza.",
                    "Silvery blotch mines inside leaves with dark frass and pinhole tunnels boring into green and ripe tomato fruits.",
                    "Weka mitego ya feromoni na maji yenye sabuni (mitego 8-10 kwa ekari), ondoa na teketeza matunda na majani yaliyotobolewa.",
                    "Deploy pheromone water/sticky traps (8-10/acre) and destroy infested leaves and punctured fruits away from the field.",
                    "Kiambato hai (TPRI): Chlorantraniliprole, Spinosad, au Abamectin + Emamectin benzoate (badilisha makundi kuzuia usugu!).",
                    "TPRI-registered active ingredients: Chlorantraniliprole, Spinosad, or Abamectin (rotate modes of action to prevent resistance!).",
                    "Bomba la Lita 20: Mililita 10-15 za Chlorantraniliprole / Spinosad | PHI: Siku 3-7 kabla ya kuchuma nyanya!",
                    "ONYO LA AFYA & PESA: Usitumie Pyrethroids za bei rahisi (kama Karate/Cypermethrin pekee)—Kantangaze ana usugu mkubwa kwa dawa hizo!",
                    "INPUT SCAM WARNING: Cheap pyrethroids alone fail against Tuta absoluta due to widespread resistance—save your cash for targeted larvicides.",
                    "TARI Tengeru (Arusha) & TPRI Horticulture Pest Guide"
            ),
            new AgronomyGuide(
                    "TZ-TOMATO-BLIGHT", "Nyanya / Viazi (Tomatoes & Potatoes)", "FUNGAL",
                    "Bakajani Chelewa (Ukungu / Late Blight)", "Late Blight (Phytophthora infestans)",
                    List.of("bakajani", "ukungu", "blight", "nyeusi", "kahawia", "unyevu", "mvua", "nyanya", "viazi", "potato", "spots", "madoa"),
                    "CRITICAL", false,
                    "Mabaka makubwa ya kahawia-nyeusi yenye majimaji kwenye majani na shina, pamoja na ukungu mweupe chini ya jani wakati wa baridi/unyevu.",
                    "Dark water-soaked brown/black lesions on leaves and stems with white fungal growth underneath during humid/cool weather.",
                    "Weka miti ya kusimamisha nyanya (staking), punguza majani ya chini yanayogusa udongo ili hewa ipite, na usimwagilie juu ya majani jioni.",
                    "Stake plants off wet soil, prune lower leaves for airflow, and avoid overhead evening irrigation.",
                    "Kiambato hai (TPRI): Metalaxyl + Mancozeb (tiba wakati wa maambukizi) au Copper Oxychloride / Mancozeb (kinga).",
                    "TPRI-registered fungicide: Metalaxyl + Mancozeb (curative/systemic) or Mancozeb 80% WP (preventive).",
                    "Bomba la Lita 20: Gramu 50 za Metalaxyl+Mancozeb | PHI: Siku 7 kabla ya kuchuma",
                    "KAGUA HALI YA HEWA: Usipulize Mancozeb kama mvua itanyesha ndani ya saa 4-6—itaoshwa yote na kupoteza TZS 35,000+!",
                    "WEATHER CHECK: Never spray contact fungicides within 6 hours of rain—wash-off wastes 100% of the spray cost!",
                    "TARI Tengeru & Uyole Potato/Tomato Disease Manual"
            ),
            new AgronomyGuide(
                    "TZ-NUTRIENT-NP", "Mazao Yote (Maize/Tomatoes/Beans)", "NUTRIENT_DEFICIENCY",
                    "Upungufu wa Naitrojeni au Fosforasi / Tindikali ya Udongo", "Nitrogen or Phosphorus Deficiency / Acidic Soil Lock-up",
                    List.of("manjano", "yellow", "zambarau", "purple", "mbolea", "dap", "urea", "can", "kudumaa", "acid", "tindikali", "deficiency"),
                    "MODERATE", false,
                    "Manjano kuanzia ncha ya majani ya chini kwa umbo la 'V' (ukosefu wa Naitrojeni), au majani machanga kuwa ya zambarau (ukosefu wa Fosforasi / udongo wenye asidi pH < 5.5).",
                    "V-shaped yellowing starting from tips of older lower leaves (Nitrogen deficiency) or purplish leaves on stunted seedlings (Phosphorus lock-up / acidic pH < 5.5).",
                    "Ongeza samadi/mboji iliyooza vizuri, panda mseto na mikunde (maharage/kunde), na weka Chokaa ya Kilimo kwenye udongo wenye asidi (Mbeya/Iringa/Njombe).",
                    "Incorporate well-rotted manure/compost, intercrop legumes, and apply agricultural lime on acidic highland soils.",
                    "Kwa manjano ya Naitrojeni: Weka CAN (kwenye udongo wenye asidi) au Urea wakati udongo una unyevu. Kwa zambarau: Tumia Minjingu Mazao / NPK.",
                    "For Nitrogen V-yellowing: Top-dress with CAN (preferred on acidic soils) or Urea in moist soil. For purple leaves: Phosphorus + soil pH correction.",
                    "Ekari 1: Mfuko 1 (50 kg) wa CAN/Urea sm 5-10 pembeni ya shina na kufukia | HAKUNA DAWA YA KUPULIZA INAYOTIBU HILI!",
                    "USIDANGANYIKE DUKANI: Hii SIYO ugonjwa wa ukungu wala wadudu—usinunue kiuatilifu (pesticide)! Pesa yako inahitaji mbolea sahihi au chokaa.",
                    "DO NOT BUY PESTICIDES: Nutrient deficiency cannot be fixed by insecticides/fungicides—invest in proper top-dressing & soil pH!",
                    "TFRA (Tanzania Fertilizer Regulatory Authority) & TARI Soil Health Guide"
            ),
            new AgronomyGuide(
                    "TZ-CASSAVA-CMD", "Muhogo (Cassava)", "VIRAL",
                    "Batobato na Michirizi ya Kahawia ya Muhogo (CMD & CBSD)", "Cassava Mosaic & Brown Streak Disease",
                    List.of("muhogo", "cassava", "batobato", "mosaic", "michirizi", "kuoza", "nzi weupe", "whitefly", "kujikunja"),
                    "CRITICAL", true,
                    "Majani yanakuwa na mabaka ya manjano-kijani na kujikunja (Batobato), au mizizi ya muhogo inakuwa na michirizi mikavu ya kahawia ndani.",
                    "Mottled yellow-green distorted leaves (Mosaic) or corky brown necrotic rot inside harvested cassava roots (Brown Streak).",
                    "Ng'oa miche migonjwa mapema na tumia vipando (mbegu) safi vilivyothibitishwa na TARI/TOSCI kama Kiroba, Mkombozi, au Taricass 4.",
                    "Rogue diseased plants early and source clean certified cuttings (Kiroba, Mkombozi, Taricass 4) from TARI/TOSCI multipliers.",
                    "HAKUNA DAWA YA KUTIBU VIRUSI VYA MUHOGO. Kinga pekee ni mbegu safi (clean cuttings) na usafi wa shamba.",
                    "NO CHEMICAL CURE. Only certified virus-free cuttings prevent CMD and CBSD losses.",
                    "Tumia vipando safi kutoka TARI / wazalishaji walioidhinishwa na TOSCI",
                    "ONYO: Usichukue vipando vya kupanda kutoka shamba la jirani lenye batobato—utapoteza hadi 80% ya mavuno!",
                    "WARNING: Never replant uncertified cuttings from infected neighbor fields—yield loss reaches 80%!",
                    "TARI Kibaha / Naliendele & TOSCI Cassava Seed Standards"
            ),
            new AgronomyGuide(
                    "TZ-PEMBEJEO-VERIFY", "Pembejeo (Mbegu, Mbolea & Viuatilifu)", "AUTHENTIC_INPUT",
                    "Mwongozo wa Uhakiki wa Mbegu (TOSCI), Viuatilifu (TPRI) na Mbolea (TFRA)", "TOSCI Seed, TPRI Pesticide & TFRA Fertilizer Authenticity Check",
                    List.of("tosci", "tpri", "tfra", "pembejeo", "feki", "fake", "mbegu", "seed", "lebo", "label", "chupa", "expired", "mudawake", "batch", "ruksa"),
                    "MODERATE", false,
                    "Kukagua uhalali wa mfuko wa mbegu, chupa ya dawa, au mfuko wa mbolea kabla ya kulipa pesa dukani.",
                    "Verifying seed packet certification tags, agrochemical bottle registration, and fertilizer integrity before paying cash.",
                    "Nunua tu kwenye Duka la Pembejeo lililosajiliwa rasmi na dai risiti yenye jina la mbegu/dawa na namba ya kundi (Lot/Batch Number).",
                    "Purchase only from licensed agro-dealers and keep a written receipt stating product name and Lot/Batch number.",
                    "1) Mbegu: Lazima iwe na Lebo rasmi ya TOSCI (kwangua namba ya siri na tuma SMS kuhakiki). Epuka mbegu za kupima kwenye kopo!\n2) Dawa: Angalia Namba ya Usajili ya TPRI, Kiambato Hai (Active Ingredient), na Tarehe ya Kuisha Muda (EXP).",
                    "1) Seeds: Must carry an intact TOSCI certification label (scratch PIN to verify via SMS; never buy loose scooped dyed grain!).\n2) Pesticides: Check TPRI registration code, Active Ingredient %, and Expiry Date.",
                    "Angalia picha za rangi chini ya chupa ya TPRI: Nyekundu = Sumu Kali Sana | Njano = Sumu Kiasi | Bluu/Kijani = Tahadhari ya Kawaida",
                    "DALILI ZA PEMBEJEO FEKI: Mfuko ulioshonwa upya kwa mkono, rangi ya mbegu inayotoka mikononi kama rangi ya kawaida, kukosa lebo ya TOSCI/TPRI, au tarehe iliyofutwa.",
                    "COUNTERFEIT RED FLAGS: Re-stitched sacks, dye rubbing off loose seeds, missing TOSCI/TPRI registration code, or smudged expiry dates.",
                    "TOSCI (Seed Act), TPRI (Pesticides Control) & TFRA Tanzania"
            )
    );

    public List<AgronomyGuide> getAllGuides() { return guides; }

    public List<AgronomyGuide> retrieveRelevantGuides(String query, String cropName, int topK) {
        String combined = ((query != null ? query : "") + " " + (cropName != null ? cropName : "")).toLowerCase(Locale.ROOT);
        return guides.stream()
                .sorted(Comparator.comparingInt((AgronomyGuide g) -> scoreGuide(g, combined)).reversed())
                .limit(Math.max(1, topK))
                .toList();
    }

    private int scoreGuide(AgronomyGuide g, String text) {
        int score = 0;
        if (text.contains(g.crop().toLowerCase(Locale.ROOT).split(" ")[0])) score += 4;
        for (String kw : g.keywords()) {
            if (text.contains(kw.toLowerCase(Locale.ROOT))) score += 5;
        }
        return score;
    }

    public String formatContextForPrompt(List<AgronomyGuide> selected) {
        StringBuilder sb = new StringBuilder();
        for (AgronomyGuide g : selected) {
            sb.append("- [").append(g.id()).append(" | ").append(g.sourceCitation()).append("] ")
              .append(g.titleSw()).append(" / ").append(g.titleEn()).append("\n")
              .append("  Dalili: ").append(g.symptomsSw()).append("\n")
              .append("  Asili/Organic: ").append(g.organicControlSw()).append("\n")
              .append("  Dawa (TPRI/TFRA): ").append(g.tpriChemicalSw()).append(" | Kipimo: ").append(g.bombaDosageAndPhi()).append("\n")
              .append("  Onyo la Feki/Pesa: ").append(g.antiScamWarningSw()).append("\n");
        }
        return sb.toString();
    }
}
