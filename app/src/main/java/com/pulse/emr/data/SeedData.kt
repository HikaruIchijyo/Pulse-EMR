package com.pulse.emr.data

/**
 * Bundled starter libraries. They are only inserted the first time the app runs
 * (or after a restore into an empty database), so edits and deletions stick.
 *
 * Medicines use common Pakistani brand names with the generic/formula in [MedicineTemplate.generic],
 * so the same entry is usable outside Pakistan too.
 */
object SeedData {

    private fun med(
        form: String,
        name: String,
        generic: String,
        strength: String = "",
        dose: String = "",
        freq: String = "",
        dur: String = "",
        instr: String = "",
        route: String = "oral"
    ) = MedicineTemplate(
        dosageForm = form,
        name = name,
        generic = generic,
        strength = strength,
        defaultDose = dose,
        defaultRoute = route,
        defaultFrequency = freq,
        defaultDuration = dur,
        defaultInstruction = instr
    )

    private fun sym(name: String, category: String) = SymptomTemplate(name = name, category = category, builtIn = true)

    val medicines: List<MedicineTemplate> = listOf(
        // ---- Analgesics / antipyretics ----
        med("Tab", "Panadol", "Paracetamol", "500 mg", "1 tab", "TID", "3 days", "After food"),
        med("Tab", "Panadol Extra", "Paracetamol + Caffeine", "500 mg + 65 mg", "1 tab", "TID", "3 days", "After food"),
        med("Syp", "Calpol", "Paracetamol", "120 mg/5 ml", "5 ml", "TID", "3 days"),
        med("Tab", "Disprin", "Aspirin", "300 mg", "1 tab", "TID", "3 days", "After food"),
        med("Tab", "Ponstan", "Mefenamic acid", "500 mg", "1 tab", "TID", "3 days", "After food"),
        med("Tab", "Brufen", "Ibuprofen", "400 mg", "1 tab", "TID", "3 days", "After food"),
        med("Tab", "Voltral", "Diclofenac sodium", "50 mg", "1 tab", "BD", "5 days", "After food"),
        med("Tab", "Cataflam", "Diclofenac potassium", "50 mg", "1 tab", "BD", "3 days", "After food"),
        med("Inj", "Toradol", "Ketorolac", "30 mg/ml", "1 amp", "BD", "2 days", "Deep IM", "IM"),
        med("Cap", "Tramal", "Tramadol", "50 mg", "1 cap", "BD", "3 days"),
        med("Tab", "Arinac Forte", "Ibuprofen + Pseudoephedrine", "400 mg + 60 mg", "1 tab", "TID", "3 days"),

        // ---- Antibiotics ----
        med("Cap", "Azomax", "Azithromycin", "500 mg", "1 cap", "OD", "3 days"),
        med("Tab", "Zithromax", "Azithromycin", "500 mg", "1 tab", "OD", "3 days"),
        med("Tab", "Augmentin", "Amoxicillin + Clavulanic acid", "625 mg", "1 tab", "TID", "7 days", "After food"),
        med("Cap", "Amoxil", "Amoxicillin", "500 mg", "1 cap", "TID", "7 days"),
        med("Tab", "Flagyl", "Metronidazole", "400 mg", "1 tab", "TID", "7 days", "After food"),
        med("Tab", "Ciproxin", "Ciprofloxacin", "500 mg", "1 tab", "BD", "7 days"),
        med("Inj", "Rocephin", "Ceftriaxone", "1 g", "1 vial", "OD", "5 days", "IV", "IV"),
        med("Inj", "Taxim", "Cefotaxime", "1 g", "1 vial", "TID", "5 days", "IV", "IV"),
        med("Inj", "Fortum", "Ceftazidime", "1 g", "1 vial", "TID", "5 days", "IV", "IV"),
        med("Tab", "Zinacef", "Cefuroxime axetil", "500 mg", "1 tab", "BD", "7 days", "After food"),
        med("Cap", "Velosef", "Cephradine", "500 mg", "1 cap", "QID", "7 days"),
        med("Tab", "Cefspan", "Cefixime", "400 mg", "1 tab", "OD", "7 days"),
        med("Cap", "Vibramycin", "Doxycycline", "100 mg", "1 cap", "BD", "7 days", "After food"),
        med("Tab", "Klaricid", "Clarithromycin", "500 mg", "1 tab", "BD", "7 days"),
        med("Tab", "Erythrocin", "Erythromycin", "500 mg", "1 tab", "QID", "7 days"),
        med("Tab", "Levoxin", "Levofloxacin", "500 mg", "1 tab", "OD", "7 days"),
        med("Tab", "Avelox", "Moxifloxacin", "400 mg", "1 tab", "OD", "7 days"),
        med("Tab", "Zyvox", "Linezolid", "600 mg", "1 tab", "BD", "10 days"),
        med("Inj", "Vancocin", "Vancomycin", "500 mg", "1 vial", "BD", "7 days", "IV", "IV"),
        med("Inj", "Meronem", "Meropenem", "1 g", "1 vial", "TID", "7 days", "IV", "IV"),
        med("Inj", "Tienam", "Imipenem + Cilastatin", "500 mg", "1 vial", "QID", "7 days", "IV", "IV"),
        med("Inj", "Gentamicin", "Gentamicin", "80 mg/2 ml", "1 amp", "BD", "5 days", "IM", "IM"),
        med("Inj", "Amikacin", "Amikacin", "500 mg/2 ml", "1 amp", "OD", "5 days", "IM", "IM"),

        // ---- Antimalarials ----
        med("Tab", "Fansidar", "Sulfadoxine + Pyrimethamine", "500 mg + 25 mg", "3 tabs", "Single dose", "1 day"),
        med("Tab", "Coartem", "Artemether + Lumefantrine", "20 mg + 120 mg", "4 tabs", "BD", "3 days", "After food"),
        med("Inj", "Artesun", "Artesunate", "60 mg", "1 vial", "OD", "3 days", "IV", "IV"),

        // ---- Gastrointestinal ----
        med("Cap", "Risek", "Omeprazole", "20 mg", "1 cap", "OD", "14 days", "Before breakfast"),
        med("Tab", "Nexum", "Esomeprazole", "40 mg", "1 tab", "OD", "14 days", "Before breakfast"),
        med("Tab", "Proton", "Pantoprazole", "40 mg", "1 tab", "OD", "14 days", "Before breakfast"),
        med("Tab", "Pepcid", "Famotidine", "40 mg", "1 tab", "OD", "14 days"),
        med("Tab", "Motilium", "Domperidone", "10 mg", "1 tab", "TID", "5 days", "Before food"),
        med("Tab", "Gravinate", "Dimenhydrinate", "50 mg", "1 tab", "TID", "3 days"),
        med("Inj", "Maxolon", "Metoclopramide", "10 mg/2 ml", "1 amp", "TID", "1 day", "IM", "IM"),
        med("Tab", "Buscopan", "Hyoscine butylbromide", "10 mg", "1 tab", "TID", "3 days"),
        med("Cap", "Imodium", "Loperamide", "2 mg", "1 cap", "BD", "2 days"),
        med("Tab", "Entamizole", "Diloxanide furoate + Metronidazole", "500 mg + 400 mg", "1 tab", "TID", "10 days"),
        med("Tab", "Sucral", "Sucralfate", "1 g", "1 tab", "QID", "14 days", "Before food"),
        med("Syp", "Duphalac", "Lactulose", "10 g/15 ml", "15 ml", "OD", "7 days"),
        med("Syp", "Cremaffin", "Liquid paraffin + Milk of magnesia", "", "10 ml", "OD", "7 days", "At bedtime"),

        // ---- Cardiovascular ----
        med("Tab", "Concor", "Bisoprolol", "5 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Tenormin", "Atenolol", "50 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Inderal", "Propranolol", "40 mg", "1 tab", "BD", "30 days"),
        med("Tab", "Lopressor", "Metoprolol", "50 mg", "1 tab", "BD", "30 days"),
        med("Tab", "Norvasc", "Amlodipine", "5 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Capoten", "Captopril", "25 mg", "1 tab", "BD", "30 days"),
        med("Tab", "Zestril", "Lisinopril", "10 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Cozaar", "Losartan", "50 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Diovan", "Valsartan", "80 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Lasix", "Furosemide", "40 mg", "1 tab", "OD", "30 days", "In the morning"),
        med("Tab", "Aldactone", "Spironolactone", "25 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Lipitor", "Atorvastatin", "10 mg", "1 tab", "OD", "30 days", "At night"),
        med("Tab", "Crestor", "Rosuvastatin", "10 mg", "1 tab", "OD", "30 days", "At night"),
        med("Tab", "Loprin", "Aspirin", "75 mg", "1 tab", "OD", "30 days", "After food"),
        med("Tab", "Plavix", "Clopidogrel", "75 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Lanoxin", "Digoxin", "0.25 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Cordarone", "Amiodarone", "200 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Angised", "Glyceryl trinitrate", "0.5 mg", "1 tab", "SOS", "", "Sublingual", "sublingual"),
        med("Tab", "Imdur", "Isosorbide mononitrate", "30 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Apresoline", "Hydralazine", "25 mg", "1 tab", "BD", "30 days"),
        med("Tab", "Aldomet", "Methyldopa", "250 mg", "1 tab", "TID", "30 days"),

        // ---- Diabetes ----
        med("Tab", "Glucophage", "Metformin", "500 mg", "1 tab", "BD", "30 days", "After food"),
        med("Tab", "Diamicron", "Gliclazide", "80 mg", "1 tab", "OD", "30 days", "Before breakfast"),
        med("Tab", "Daonil", "Glibenclamide", "5 mg", "1 tab", "OD", "30 days", "Before breakfast"),
        med("Tab", "Amaryl", "Glimepiride", "2 mg", "1 tab", "OD", "30 days", "Before breakfast"),
        med("Tab", "Januvia", "Sitagliptin", "100 mg", "1 tab", "OD", "30 days"),
        med("Inj", "NovoRapid", "Insulin aspart", "100 IU/ml", "As advised", "TDS", "30 days", "Before meals", "SC"),
        med("Inj", "Lantus", "Insulin glargine", "100 IU/ml", "As advised", "OD", "30 days", "At bedtime", "SC"),
        med("Inj", "Mixtard", "Insulin human premix", "100 IU/ml", "As advised", "BD", "30 days", "Before meals", "SC"),

        // ---- Respiratory ----
        med("Inh", "Ventolin", "Salbutamol", "100 mcg", "2 puffs", "SOS", "", "Use spacer if available", "inhalation"),
        med("Inh", "Seretide", "Fluticasone + Salmeterol", "250/25 mcg", "1 puff", "BD", "30 days", "Rinse mouth after use", "inhalation"),
        med("Inh", "Symbicort", "Budesonide + Formoterol", "160/4.5 mcg", "1 puff", "BD", "30 days", "Rinse mouth after use", "inhalation"),
        med("Inh", "Pulmicort", "Budesonide", "200 mcg", "1 puff", "BD", "30 days", "Rinse mouth after use", "inhalation"),
        med("Inh", "Atrovent", "Ipratropium", "20 mcg", "2 puffs", "TID", "30 days", "", "inhalation"),
        med("Inh", "Spiriva", "Tiotropium", "18 mcg", "1 puff", "OD", "30 days", "", "inhalation"),
        med("Tab", "Singulair", "Montelukast", "10 mg", "1 tab", "OD", "30 days", "At night"),
        med("Tab", "Prednisolone", "Prednisolone", "5 mg", "2 tabs", "OD", "5 days", "After breakfast"),
        med("Inj", "Decadron", "Dexamethasone", "4 mg/ml", "1 amp", "OD", "2 days", "IM/IV", "IM"),
        med("Inj", "Solu-Cortef", "Hydrocortisone", "100 mg", "1 vial", "BD", "3 days", "IV", "IV"),
        med("Inj", "Aminophylline", "Aminophylline", "250 mg", "1 amp", "BD", "2 days", "Slow IV", "IV"),

        // ---- Antihistamines ----
        med("Tab", "Zyrtec", "Cetirizine", "10 mg", "1 tab", "OD", "5 days", "At night"),
        med("Tab", "Claritin", "Loratadine", "10 mg", "1 tab", "OD", "5 days"),
        med("Tab", "Allegra", "Fexofenadine", "120 mg", "1 tab", "OD", "5 days"),
        med("Inj", "Avil", "Pheniramine", "22.75 mg/ml", "1 amp", "OD", "1 day", "IM", "IM"),
        med("Tab", "Phenergan", "Promethazine", "25 mg", "1 tab", "OD", "3 days", "At night"),
        med("Tab", "Xyzal", "Levocetirizine", "5 mg", "1 tab", "OD", "5 days", "At night"),

        // ---- Neurology / psychiatry ----
        med("Tab", "Tegretol", "Carbamazepine", "200 mg", "1 tab", "BD", "30 days", "After food"),
        med("Tab", "Epilim", "Sodium valproate", "200 mg", "1 tab", "BD", "30 days", "After food"),
        med("Tab", "Keppra", "Levetiracetam", "500 mg", "1 tab", "BD", "30 days"),
        med("Tab", "Dilantin", "Phenytoin", "100 mg", "1 tab", "TID", "30 days"),
        med("Tab", "Xanax", "Alprazolam", "0.5 mg", "1 tab", "OD", "14 days", "At night"),
        med("Tab", "Lexotanil", "Bromazepam", "3 mg", "1 tab", "OD", "14 days", "At night"),
        med("Tab", "Valium", "Diazepam", "5 mg", "1 tab", "OD", "7 days", "At night"),
        med("Tab", "Lustral", "Sertraline", "50 mg", "1 tab", "OD", "30 days", "In the morning"),
        med("Cap", "Prozac", "Fluoxetine", "20 mg", "1 cap", "OD", "30 days", "In the morning"),
        med("Tab", "Tryptizol", "Amitriptyline", "25 mg", "1 tab", "OD", "30 days", "At night"),
        med("Cap", "Neurontin", "Gabapentin", "300 mg", "1 cap", "TID", "30 days"),
        med("Cap", "Lyrica", "Pregabalin", "75 mg", "1 cap", "BD", "30 days"),

        // ---- Antifungal / antiviral ----
        med("Cap", "Diflucan", "Fluconazole", "150 mg", "1 cap", "Single dose", "1 day"),
        med("Cap", "Sporanox", "Itraconazole", "100 mg", "1 cap", "OD", "14 days", "After food"),
        med("Tab", "Lamisil", "Terbinafine", "250 mg", "1 tab", "OD", "14 days"),
        med("Tab", "Zovirax", "Acyclovir", "400 mg", "1 tab", "TID", "7 days"),
        med("Cap", "Tamiflu", "Oseltamivir", "75 mg", "1 cap", "BD", "5 days"),

        // ---- Vitamins / supplements ----
        med("Tab", "Fefol", "Ferrous sulphate + Folic acid", "", "1 tab", "OD", "30 days", "After food"),
        med("Tab", "Folic Acid", "Folic acid", "5 mg", "1 tab", "OD", "30 days"),
        med("Tab", "Neurobion", "Vitamin B complex", "", "1 tab", "OD", "30 days"),
        med("Tab", "Calcirol", "Cholecalciferol", "200,000 IU", "1 tab", "Weekly", "8 weeks", "After food"),
        med("Tab", "Sandoz Calcium", "Calcium carbonate + Vitamin D3", "", "1 tab", "BD", "30 days", "After food"),
        med("Syp", "Sangobion", "Iron + vitamins", "", "5 ml", "OD", "30 days"),

        // ---- Others ----
        med("Tab", "Zofran", "Ondansetron", "4 mg", "1 tab", "TID", "3 days"),
        med("Tab", "Zentel", "Albendazole", "400 mg", "1 tab", "Single dose", "1 day", "After food"),
        med("Tab", "Vermox", "Mebendazole", "100 mg", "1 tab", "BD", "3 days"),
        med("Tab", "Ursodil", "Ursodeoxycholic acid", "300 mg", "1 tab", "BD", "30 days"),
        med("Sachet", "ORS", "Oral rehydration salts", "", "1 sachet", "SOS", "3 days", "Dissolve in 1 litre water"),
        med("Syp", "Zincat", "Zinc sulphate", "20 mg/5 ml", "5 ml", "OD", "14 days")
    )

    val symptoms: List<SymptomTemplate> = listOf(
        // General
        sym("Fever", "General"),
        sym("Fatigue", "General"),
        sym("Malaise", "General"),
        sym("Loss of appetite", "General"),
        sym("Weight loss", "General"),
        sym("Weight gain", "General"),
        sym("Night sweats", "General"),
        sym("Dehydration", "General"),
        sym("Lymphadenopathy", "General"),

        // ENT / respiratory
        sym("Cough", "Respiratory"),
        sym("Dry cough", "Respiratory"),
        sym("Productive cough", "Respiratory"),
        sym("Sore throat", "Respiratory"),
        sym("Runny nose", "Respiratory"),
        sym("Nasal congestion", "Respiratory"),
        sym("Sneezing", "Respiratory"),
        sym("Ear pain", "Respiratory"),
        sym("Hearing loss", "Respiratory"),
        sym("Shortness of breath", "Respiratory"),
        sym("Wheezing", "Respiratory"),
        sym("Chest tightness", "Respiratory"),
        sym("Haemoptysis", "Respiratory"),
        sym("Hoarseness of voice", "Respiratory"),
        sym("Snoring", "Respiratory"),

        // Cardiovascular
        sym("Chest pain", "Cardiovascular"),
        sym("Palpitations", "Cardiovascular"),
        sym("Orthopnoea", "Cardiovascular"),
        sym("Paroxysmal nocturnal dyspnoea", "Cardiovascular"),
        sym("Pedal oedema", "Cardiovascular"),
        sym("Syncope", "Cardiovascular"),
        sym("Intermittent claudication", "Cardiovascular"),

        // Gastrointestinal
        sym("Abdominal pain", "Gastrointestinal"),
        sym("Epigastric pain", "Gastrointestinal"),
        sym("Right hypochondrial pain", "Gastrointestinal"),
        sym("Nausea", "Gastrointestinal"),
        sym("Vomiting", "Gastrointestinal"),
        sym("Diarrhoea", "Gastrointestinal"),
        sym("Constipation", "Gastrointestinal"),
        sym("Heartburn", "Gastrointestinal"),
        sym("Water brash", "Gastrointestinal"),
        sym("Dysphagia", "Gastrointestinal"),
        sym("Jaundice", "Gastrointestinal"),
        sym("Melena", "Gastrointestinal"),
        sym("Haematemesis", "Gastrointestinal"),
        sym("Blood in stool", "Gastrointestinal"),
        sym("Bloating", "Gastrointestinal"),
        sym("Anal pain", "Gastrointestinal"),
        sym("Per rectal bleeding", "Gastrointestinal"),

        // Genitourinary
        sym("Dysuria", "Genitourinary"),
        sym("Urinary frequency", "Genitourinary"),
        sym("Urinary urgency", "Genitourinary"),
        sym("Haematuria", "Genitourinary"),
        sym("Flank pain", "Genitourinary"),
        sym("Oliguria", "Genitourinary"),
        sym("Nocturia", "Genitourinary"),
        sym("Urethral discharge", "Genitourinary"),
        sym("Testicular pain", "Genitourinary"),
        sym("Vaginal discharge", "Genitourinary"),
        sym("Menorrhagia", "Genitourinary"),
        sym("Dysmenorrhoea", "Genitourinary"),
        sym("Amenorrhoea", "Genitourinary"),

        // Neurological
        sym("Headache", "Neurological"),
        sym("Dizziness", "Neurological"),
        sym("Vertigo", "Neurological"),
        sym("Seizure", "Neurological"),
        sym("Focal weakness", "Neurological"),
        sym("Numbness", "Neurological"),
        sym("Tremor", "Neurological"),
        sym("Memory loss", "Neurological"),
        sym("Confusion", "Neurological"),
        sym("Speech difficulty", "Neurological"),
        sym("Visual disturbance", "Neurological"),

        // Musculoskeletal
        sym("Joint pain", "Musculoskeletal"),
        sym("Back pain", "Musculoskeletal"),
        sym("Neck pain", "Musculoskeletal"),
        sym("Muscle pain", "Musculoskeletal"),
        sym("Joint swelling", "Musculoskeletal"),
        sym("Joint stiffness", "Musculoskeletal"),
        sym("Limited mobility", "Musculoskeletal"),
        sym("Low back pain", "Musculoskeletal"),

        // Skin
        sym("Rash", "Skin"),
        sym("Itching", "Skin"),
        sym("Urticaria", "Skin"),
        sym("Skin ulcer", "Skin"),
        sym("Hair loss", "Skin"),
        sym("Nail changes", "Skin"),
        sym("Pigmentation change", "Skin"),
        sym("Wound", "Skin"),

        // Endocrine
        sym("Polyuria", "Endocrine"),
        sym("Polydipsia", "Endocrine"),
        sym("Polyphagia", "Endocrine"),
        sym("Heat intolerance", "Endocrine"),
        sym("Cold intolerance", "Endocrine"),
        sym("Goitre", "Endocrine"),
        sym("Tremor with palpitations", "Endocrine"),

        // Eyes
        sym("Blurred vision", "Eyes"),
        sym("Eye pain", "Eyes"),
        sym("Red eye", "Eyes"),
        sym("Visual loss", "Eyes"),
        sym("Double vision", "Eyes"),
        sym("Watery eyes", "Eyes"),

        // Psychological
        sym("Insomnia", "Psychological"),
        sym("Anxiety", "Psychological"),
        sym("Low mood", "Psychological"),
        sym("Loss of interest", "Psychological"),
        sym("Panic attacks", "Psychological"),
        sym("Suicidal ideation", "Psychological"),

        // Haematological / other
        sym("Easy bruising", "Haematological"),
        sym("Bleeding gums", "Haematological"),
        sym("Pallor", "Haematological"),
        sym("Bone pain", "Haematological")
    )
}
