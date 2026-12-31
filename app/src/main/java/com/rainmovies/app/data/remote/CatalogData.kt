package com.rainmovies.app.data.remote

data class WorldLang(
    val code: String,
    val label: String,
    val flag: String,
    val movies: List<String>,
    val series: List<String>,
)

object CatalogData {
    val GENRES = listOf(
        "All", "Action", "Adventure", "Animation", "Biography", "Comedy",
        "Crime", "Documentary", "Drama", "Family", "Fantasy", "Film-Noir",
        "Game-Show", "History", "Horror", "Music", "Musical", "Mystery",
        "News", "Reality-TV", "Romance", "Sci-Fi", "Short", "Sport",
        "Talk-Show", "Thriller", "War", "Western",
    )

    val COUNTRIES = listOf(
        "All", "United States", "United Kingdom", "Korea", "Japan",
        "Bangladesh", "China", "Egypt", "France", "Germany", "India",
        "Indonesia", "Iraq", "Italy", "Ivory Coast", "Kenya", "Lebanon",
        "Mexico", "Morocco", "Nigeria", "Pakistan", "Philippines",
        "Russia", "Saudi Arabia", "South Africa", "Spain", "Syria",
        "Thailand", "Malaysia", "Turkey",
    )

    val YEARS = listOf(
        "All", "2026", "2025", "2024", "2023", "2022", "2021", "2020",
        "2019", "2018", "2017", "2016", "2015", "2010s", "2000s", "1990s", "Classic",
    )

    val ALL_PROVIDERS = listOf(
        "yts", "eztv", "rarbg", "1337x", "thepiratebay", "kickasstorrents",
        "torrentgalaxy", "magnetdl", "horriblesubs", "nyaasi", "tokyotosho",
        "anidex", "rutor", "rutracker", "comando", "bludv", "micoleaodublado",
        "mejorTorrent", "wolfmax4k", "cinecalidad",
    )

    val WORLD_LANGUAGES = listOf(
        WorldLang("hi", "Hindi", "🇮🇳",
            listOf("tt15354916", "tt12844910", "tt13751694", "tt1187043", "tt0986264", "tt10295212", "tt23849204", "tt5074352", "tt8108198"),
            listOf("tt9544034", "tt6473300", "tt12004706", "tt11912196", "tt7908628")),
        WorldLang("ta", "Tamil", "🇮🇳",
            listOf("tt9179430", "tt11396520", "tt11580854", "tt15097216", "tt21121244", "tt12590266", "tt10189514", "tt15654328"),
            listOf("tt13883366", "tt21164810", "tt11716888")),
        WorldLang("te", "Telugu", "🇮🇳",
            listOf("tt8178634", "tt2631186", "tt4849438", "tt9389998", "tt12735488", "tt15327088", "tt10811166", "tt8291224"),
            listOf("tt13406094", "tt27620641")),
        WorldLang("ml", "Malayalam", "🇮🇳",
            listOf("tt12861850", "tt3417422", "tt10534500", "tt29780421", "tt27549844", "tt28226790", "tt2358592"),
            listOf("tt28076458", "tt31161802")),
        WorldLang("kn", "Kannada", "🇮🇳",
            listOf("tt7838252", "tt10698680", "tt15327088", "tt13664684", "tt14827656"),
            listOf("tt19724092")),
        WorldLang("pa", "Punjabi", "🇮🇳",
            listOf("tt3787676", "tt4520820", "tt8581198", "tt10370822", "tt14160856"),
            listOf("tt12624392")),
        WorldLang("bn", "Bengali", "🇧🇩",
            listOf("tt0048473", "tt0057913", "tt1143069", "tt5824826", "tt9223540"),
            listOf("tt13870068", "tt11214122")),
        WorldLang("ko", "Korean", "🇰🇷",
            listOf("tt6751668", "tt0364569", "tt5700672", "tt1588170", "tt5215952", "tt4016934", "tt1190539", "tt0353969"),
            listOf("tt10919420", "tt10850932", "tt11126994", "tt13821126", "tt15477488")),
        WorldLang("ja", "Japanese", "🇯🇵",
            listOf("tt0245429", "tt5311514", "tt23289160", "tt0047478", "tt0347149", "tt0119698", "tt8075192"),
            listOf("tt2560140", "tt0877057", "tt12343534", "tt0988824", "tt0388629", "tt9335498", "tt7441658")),
        WorldLang("zh", "Chinese", "🇨🇳",
            listOf("tt0118694", "tt0190332", "tt0299977", "tt0338564", "tt1220719", "tt0373074"),
            listOf("tt14069590", "tt9392170")),
        WorldLang("es", "Spanish", "🇪🇸",
            listOf("tt0457430", "tt1305806", "tt3011894", "tt0245712", "tt4857264"),
            listOf("tt6468322", "tt7134908", "tt2707408", "tt8714904")),
        WorldLang("fr", "French", "🇫🇷",
            listOf("tt1675434", "tt0211915", "tt0113247", "tt8613070", "tt17009710"),
            listOf("tt2531336", "tt4277922", "tt9253284")),
        WorldLang("de", "German", "🇩🇪",
            listOf("tt0405094", "tt0363163", "tt0130827", "tt0082096", "tt1016150"),
            listOf("tt5753856", "tt4378376")),
        WorldLang("it", "Italian", "🇮🇹",
            listOf("tt0118799", "tt0095765", "tt0060196", "tt2358891"),
            listOf("tt2049116", "tt7278862")),
        WorldLang("tr", "Turkish", "🇹🇷",
            listOf("tt10431500", "tt2758880", "tt1827487", "tt0476735", "tt6316138"),
            listOf("tt4468740", "tt7891512")),
        WorldLang("ar", "Arabic", "🇸🇦",
            listOf("tt8267604", "tt0825232", "tt2888046"),
            listOf("tt11426510", "tt11005128")),
        WorldLang("fa", "Persian", "🇮🇷",
            listOf("tt1832382", "tt5186714", "tt0118849"),
            listOf("tt5893106")),
        WorldLang("ru", "Russian", "🇷🇺",
            listOf("tt2802154", "tt0091251", "tt0079944", "tt6304162"),
            listOf("tt7366338", "tt10155688")),
        WorldLang("pt", "Portuguese", "🇧🇷",
            listOf("tt0317248", "tt0861739", "tt1555149"),
            listOf("tt4922804", "tt7221388")),
        WorldLang("th", "Thai", "🇹🇭",
            listOf("tt6788942", "tt0364151", "tt0427954"),
            listOf("tt8820590")),
        WorldLang("id", "Indonesian", "🇮🇩",
            listOf("tt1899353", "tt2265171", "tt7076834"),
            listOf("tt11127694")),
    )
}
