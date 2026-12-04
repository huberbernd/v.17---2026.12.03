package de.waehrungsrechner.data

data class CurrencyInfo(val code: String, val name: String) {
    val flag: String get() = Currencies.flagFor(code)
}

object Currencies {

    private val popular = listOf(
        "EUR", "USD", "BYN", "RUB", "PLN", "GBP", "CHF", "UAH", "CNY", "TRY", "KZT", "JPY"
    )

    private val names = linkedMapOf(
        "AED" to "VAE-Dirham",
        "AFN" to "Afghani",
        "ALL" to "Albanischer Lek",
        "AMD" to "Armenischer Dram",
        "ANG" to "Antillen-Gulden",
        "AOA" to "Angolanischer Kwanza",
        "ARS" to "Argentinischer Peso",
        "AUD" to "Australischer Dollar",
        "AWG" to "Aruba-Florin",
        "AZN" to "Aserbaidschan-Manat",
        "BAM" to "Bosnische Mark",
        "BBD" to "Barbados-Dollar",
        "BDT" to "Bangladesch-Taka",
        "BGN" to "Bulgarischer Lew",
        "BHD" to "Bahrain-Dinar",
        "BIF" to "Burundi-Franc",
        "BMD" to "Bermuda-Dollar",
        "BND" to "Brunei-Dollar",
        "BOB" to "Boliviano",
        "BRL" to "Brasilianischer Real",
        "BSD" to "Bahama-Dollar",
        "BTN" to "Bhutan-Ngultrum",
        "BWP" to "Botswana-Pula",
        "BYN" to "Belarussischer Rubel",
        "BZD" to "Belize-Dollar",
        "CAD" to "Kanadischer Dollar",
        "CDF" to "Kongo-Franc",
        "CHF" to "Schweizer Franken",
        "CLP" to "Chilenischer Peso",
        "CNY" to "Chinesischer Yuan",
        "COP" to "Kolumbianischer Peso",
        "CRC" to "Costa-Rica-Colón",
        "CUP" to "Kubanischer Peso",
        "CVE" to "Kap-Verde-Escudo",
        "CZK" to "Tschechische Krone",
        "DJF" to "Dschibuti-Franc",
        "DKK" to "Dänische Krone",
        "DOP" to "Dominikanischer Peso",
        "DZD" to "Algerischer Dinar",
        "EGP" to "Ägyptisches Pfund",
        "ERN" to "Eritreischer Nakfa",
        "ETB" to "Äthiopischer Birr",
        "EUR" to "Euro",
        "FJD" to "Fidschi-Dollar",
        "FKP" to "Falkland-Pfund",
        "GBP" to "Britisches Pfund",
        "GEL" to "Georgischer Lari",
        "GHS" to "Ghanaischer Cedi",
        "GIP" to "Gibraltar-Pfund",
        "GMD" to "Gambia-Dalasi",
        "GNF" to "Guinea-Franc",
        "GTQ" to "Guatemaltekischer Quetzal",
        "GYD" to "Guyana-Dollar",
        "HKD" to "Hongkong-Dollar",
        "HNL" to "Honduras-Lempira",
        "HTG" to "Haitianische Gourde",
        "HUF" to "Ungarischer Forint",
        "IDR" to "Indonesische Rupiah",
        "ILS" to "Israelischer Schekel",
        "INR" to "Indische Rupie",
        "IQD" to "Irakischer Dinar",
        "IRR" to "Iranischer Rial",
        "ISK" to "Isländische Krone",
        "JMD" to "Jamaika-Dollar",
        "JOD" to "Jordanischer Dinar",
        "JPY" to "Japanischer Yen",
        "KES" to "Kenia-Schilling",
        "KGS" to "Kirgisischer Som",
        "KHR" to "Kambodschanischer Riel",
        "KMF" to "Komoren-Franc",
        "KPW" to "Nordkoreanischer Won",
        "KRW" to "Südkoreanischer Won",
        "KWD" to "Kuwait-Dinar",
        "KYD" to "Kaiman-Dollar",
        "KZT" to "Kasachischer Tenge",
        "LAK" to "Laotischer Kip",
        "LBP" to "Libanesisches Pfund",
        "LKR" to "Sri-Lanka-Rupie",
        "LRD" to "Liberianischer Dollar",
        "LSL" to "Lesotho-Loti",
        "LYD" to "Libyscher Dinar",
        "MAD" to "Marokkanischer Dirham",
        "MDL" to "Moldauischer Leu",
        "MGA" to "Madagaskar-Ariary",
        "MKD" to "Mazedonischer Denar",
        "MMK" to "Myanmar-Kyat",
        "MNT" to "Mongolischer Tögrög",
        "MOP" to "Macao-Pataca",
        "MRU" to "Mauretanischer Ouguiya",
        "MUR" to "Mauritius-Rupie",
        "MVR" to "Malediven-Rufiyaa",
        "MWK" to "Malawi-Kwacha",
        "MXN" to "Mexikanischer Peso",
        "MYR" to "Malaysischer Ringgit",
        "MZN" to "Mosambik-Metical",
        "NAD" to "Namibia-Dollar",
        "NGN" to "Nigerianischer Naira",
        "NIO" to "Nicaragua-Córdoba",
        "NOK" to "Norwegische Krone",
        "NPR" to "Nepalesische Rupie",
        "NZD" to "Neuseeland-Dollar",
        "OMR" to "Omanischer Rial",
        "PAB" to "Panamaischer Balboa",
        "PEN" to "Peruanischer Sol",
        "PGK" to "Papua-Neuguinea-Kina",
        "PHP" to "Philippinischer Peso",
        "PKR" to "Pakistanische Rupie",
        "PLN" to "Polnischer Złoty",
        "PYG" to "Paraguayischer Guaraní",
        "QAR" to "Katar-Riyal",
        "RON" to "Rumänischer Leu",
        "RSD" to "Serbischer Dinar",
        "RUB" to "Russischer Rubel",
        "RWF" to "Ruanda-Franc",
        "SAR" to "Saudi-Riyal",
        "SBD" to "Salomonen-Dollar",
        "SCR" to "Seychellen-Rupie",
        "SDG" to "Sudanesisches Pfund",
        "SEK" to "Schwedische Krone",
        "SGD" to "Singapur-Dollar",
        "SLE" to "Sierra-Leone-Leone",
        "SOS" to "Somalia-Schilling",
        "SRD" to "Suriname-Dollar",
        "SSP" to "Südsudanesisches Pfund",
        "STN" to "São-Tomé-Dobra",
        "SYP" to "Syrisches Pfund",
        "SZL" to "Swasiland-Lilangeni",
        "THB" to "Thailändischer Baht",
        "TJS" to "Tadschikischer Somoni",
        "TMT" to "Turkmenistan-Manat",
        "TND" to "Tunesischer Dinar",
        "TOP" to "Tonga-Paʻanga",
        "TRY" to "Türkische Lira",
        "TTD" to "Trinidad-und-Tobago-Dollar",
        "TWD" to "Neuer Taiwan-Dollar",
        "TZS" to "Tansania-Schilling",
        "UAH" to "Ukrainische Hrywnja",
        "UGX" to "Uganda-Schilling",
        "USD" to "US-Dollar",
        "UYU" to "Uruguayischer Peso",
        "UZS" to "Usbekischer Sum",
        "VES" to "Venezolanischer Bolívar",
        "VND" to "Vietnamesischer Dong",
        "VUV" to "Vanuatu-Vatu",
        "WST" to "Samoanischer Tala",
        "XAF" to "CFA-Franc BEAC",
        "XCD" to "Ostkaribischer Dollar",
        "XOF" to "CFA-Franc BCEAO",
        "XPF" to "CFP-Franc",
        "YER" to "Jemen-Rial",
        "ZAR" to "Südafrikanischer Rand",
        "ZMW" to "Sambischer Kwacha",
    )

    /** Beliebte Währungen zuerst, danach alphabetisch. */
    val all: List<CurrencyInfo> = run {
        val pop = popular.filter { it in names }.map { CurrencyInfo(it, names.getValue(it)) }
        val rest = names.keys.filter { it !in popular }.sorted().map { CurrencyInfo(it, names.getValue(it)) }
        pop + rest
    }

    val codes: Set<String> = names.keys

    fun name(code: String): String = names[code] ?: code

    /** Währungsname in der App-Sprache (Android/ICU), Fallback deutsch */
    fun displayName(code: String, locale: java.util.Locale): String {
        if (locale.language == "de") return name(code)
        return try {
            val n = java.util.Currency.getInstance(code).getDisplayName(locale)
            if (n.isBlank() || n == code) name(code) else n.replaceFirstChar { it.titlecase(locale) }
        } catch (e: Exception) {
            name(code)
        }
    }

    private val flagOverride = mapOf(
        "ANG" to "CW", "XAF" to "CM", "XOF" to "SN", "XCD" to "AG", "XPF" to "PF"
    )

    fun flagFor(code: String): String {
        val cc = flagOverride[code] ?: code.take(2)
        if (cc.length != 2 || !cc.all { it in 'A'..'Z' }) return "🏳"
        val sb = StringBuilder()
        for (ch in cc) sb.appendCodePoint(0x1F1E6 + (ch - 'A'))
        return sb.toString()
    }
}
