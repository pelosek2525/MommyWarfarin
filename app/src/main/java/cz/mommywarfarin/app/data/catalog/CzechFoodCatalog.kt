package cz.mommywarfarin.app.data.catalog

data class FoodCatalogItem(
    val id: String,
    val name: String,
    val category: String,
    val servingDescription: String,
    val vitaminKMcg: Double,
    val riskLevel: String, // "LOW", "MEDIUM", "HIGH", "INTERACTION"
    val note: String
)

object CzechFoodCatalog {
    val categories = listOf(
        "Vše",
        "Pozor - Interakce",
        "Vysoký vitamín K",
        "Střední vitamín K",
        "Nízký vitamín K",
        "Nápoje a bylinky",
        "Česká jídla"
    )

    val items: List<FoodCatalogItem> = listOf(
        // Vysoký vitamín K (listová a brukvovitá zelenina)
        FoodCatalogItem("spenat_vareny", "Špenát (vařený/dušený)", "Vysoký vitamín K", "½ hrnku (90 g)", 440.0, "HIGH", "Velmi vysoký obsah vitamínu K. Jezte jen výjimečně a stejnou porci, nebo po domluvě s lékařem."),
        FoodCatalogItem("kapusta", "Kapusta hlávková (dušená)", "Vysoký vitamín K", "1 porce (100 g)", 390.0, "HIGH", "Velmi bohatá na vitamín K – může výrazně snížit účinek warfarinu."),
        FoodCatalogItem("kaderavek", "Kadeřávek (syrový)", "Vysoký vitamín K", "1 miska (65 g)", 470.0, "HIGH", "Jedna z potravin s nejvyšším obsahem vitamínu K vůbec."),
        FoodCatalogItem("petrzel_nat", "Petrželová nať (větší porce)", "Vysoký vitamín K", "1 hrst (15 g)", 246.0, "HIGH", "Pár lístečků na ozdobu nevadí, ale velká hrst do salátu/polévky má hodně vitamínu K."),
        FoodCatalogItem("brokolice", "Brokolice (vařená)", "Vysoký vitamín K", "1 miska (100 g)", 141.0, "HIGH", "Středně až vysoce bohatá – lepší je jíst pravidelně menší růžičky než nárazově velkou porci."),
        FoodCatalogItem("ruzickova_kapusta", "Růžičková kapusta (vařená)", "Vysoký vitamín K", "100 g", 140.0, "HIGH", "Vysoký obsah vitamínu K, hlídejte velikost porce."),
        FoodCatalogItem("kysane_zeli", "Kysané zelí", "Vysoký vitamín K", "1 miska (150 g)", 19.0, "LOW", "Přestože je zelí zelenina, vařené/kysané zelí mívá nižší až střední množství; ale syrové bílé zelí může mít víc. Hlídejte pravidelnost."),
        FoodCatalogItem("zeli_bile_syrove", "Bílé zelí (syrové, salát)", "Vysoký vitamín K", "1 miska (100 g)", 76.0, "MEDIUM", "Syrový zelný salát má vyšší obsah vitamínu K než dušené zelí."),
        FoodCatalogItem("rukola", "Rukola", "Vysoký vitamín K", "1 miska (40 g)", 44.0, "MEDIUM", "Menší hrst jako příloha je v pořádku, pokud jíte zeleninu pravidelně."),
        FoodCatalogItem("ledovy_salat", "Hlávkový salát", "Vysoký vitamín K", "1 miska (50 g)", 63.0, "MEDIUM", "Listový salát má vyšší vitamín K – důležité je nezačínat zničehonic velkou salátovou dietu."),
        FoodCatalogItem("pazitka", "Pažitka", "Vysoký vitamín K", "1 polévková lžíce (3 g)", 6.5, "LOW", "Troška na chleba nevadí, vyvarujte se ale velkého svazku."),
        FoodCatalogItem("chrest", "Chřest (vařený)", "Střední vitamín K", "5 stonků (90 g)", 46.0, "MEDIUM", "Sezónní potravina – dejte pozor na náhlé větší množství na jaře."),
        FoodCatalogItem("fazolky", "Zelené fazolky (vařené)", "Střední vitamín K", "1 miska (100 g)", 48.0, "MEDIUM", "Střední obsah vitamínu K."),
        FoodCatalogItem("hrasek", "Zelený hrášek (vařený)", "Střední vitamín K", "100 g", 26.0, "MEDIUM", "Běžná porce do polévky nebo přílohy je v pohodě."),
        FoodCatalogItem("kvetak", "Květák (vařený)", "Střední vitamín K", "100 g", 16.0, "LOW", "Květák je pro uživatele warfarinu bezpečnější než brokolice."),
        FoodCatalogItem("avokado", "Avokádo", "Střední vitamín K", "½ plodu (75 g)", 16.0, "LOW", "V malém množství bezpečné, ve velkém má středně vitamínu K."),
        FoodCatalogItem("kiwi", "Kiwi", "Střední vitamín K", "1 kus (75 g)", 30.0, "MEDIUM", "Obsahuje více vitamínu K než většina jiného ovoce."),
        FoodCatalogItem("boruvky", "Borůvky", "Střední vitamín K", "1 hrst (75 g)", 14.0, "LOW", "Malá hrst je bezpečná."),
        FoodCatalogItem("okurka_slupka", "Okurka se slupkou", "Střední vitamín K", "100 g", 16.0, "LOW", "Většina vitamínu K je v zelené slupce. Loupaná okurka má jen minimum."),
        FoodCatalogItem("jatra_veprova", "Vepřová / hovězí játra", "Vysoký vitamín K", "100 g", 100.0, "HIGH", "Játra obsahují hodně vitamínu K – nejezte je nárazově ve velkém množství."),
        FoodCatalogItem("porkovy_salat", "Pórek (vařený)", "Střední vitamín K", "100 g", 47.0, "MEDIUM", "Střední obsah vitamínu K, do polévky v malém množství bez problémů."),
        FoodCatalogItem("cibulka_jarni", "Jarní cibulka", "Vysoký vitamín K", "1 stonek (15 g)", 31.0, "MEDIUM", "Zelená nať má poměrně hodně vitamínu K – používejte spíše střídmě."),

        // Nízký vitamín K (bezpečné základy jídelníčku)
        FoodCatalogItem("brambory", "Brambory (vařené)", "Nízký vitamín K", "1 porce (150 g)", 3.0, "LOW", "Velmi nízký vitamín K, bezpečná příloha."),
        FoodCatalogItem("ryze", "Rýže (vařená)", "Nízký vitamín K", "1 porce (150 g)", 0.5, "LOW", "Téměř bez vitamínu K."),
        FoodCatalogItem("testoviny", "Těstoviny (vařené)", "Nízký vitamín K", "1 porce (150 g)", 1.0, "LOW", "Bezpečná příloha."),
        FoodCatalogItem("rohlik", "Rohlík / bílý chléb", "Nízký vitamín K", "1 kus (45 g)", 1.4, "LOW", "Velmi nízký vitamín K."),
        FoodCatalogItem("chleb_zitny", "Žitný chléb", "Nízký vitamín K", "1 krajíc (60 g)", 0.7, "LOW", "Bezpečné pečivo."),
        FoodCatalogItem("kureci_maso", "Kuřecí prsa (pečená/vařená)", "Nízký vitamín K", "120 g", 0.3, "LOW", "Téměř bez vitamínu K."),
        FoodCatalogItem("veprove_maso", "Vepřové maso (libové)", "Nízký vitamín K", "120 g", 0.4, "LOW", "Bezpečný zdroj bílkovin."),
        FoodCatalogItem("hovezi_maso", "Hovězí maso (zadní)", "Nízký vitamín K", "120 g", 2.0, "LOW", "Bezpečný zdroj bílkovin (na rozdíl od jater!)."),
        FoodCatalogItem("losos", "Losos / pstruh", "Nízký vitamín K", "120 g", 0.5, "LOW", "V normálním množství bezpečné; pozor jen na vysoké dávky rybího tuku v kapslích."),
        FoodCatalogItem("vejce", "Vejce (vařené/míchané)", "Nízký vitamín K", "1 kus (55 g)", 0.3, "LOW", "Bezpečná potravina."),
        FoodCatalogItem("tvaroh", "Tvaroh / jogurt bílý", "Nízký vitamín K", "1 kelímek (150 g)", 0.5, "LOW", "Bezpečná mléčná potravina."),
        FoodCatalogItem("mleko", "Mléko polotučné", "Nízký vitamín K", "1 sklenice (250 ml)", 0.8, "LOW", "Bezpečný nápoj."),
        FoodCatalogItem("syr_eidam", "Sýr Eidam / Gouda", "Nízký vitamín K", "2 plátky (40 g)", 1.5, "LOW", "Bezpečné v běžné porci (vyzrálejší sýry mají o něco víc K2, ale stabilně)."),
        FoodCatalogItem("sunka", "Šunka nejvyšší jakosti", "Nízký vitamín K", "3 plátky (50 g)", 0.1, "LOW", "Bezpečná uzenina s nízkým K."),
        FoodCatalogItem("maslo", "Máslo", "Nízký vitamín K", "1 porce (10 g)", 0.7, "LOW", "Velmi nízké množství vitamínu K."),
        FoodCatalogItem("olej_olivovy", "Olivový olej", "Nízký vitamín K", "1 lžíce (10 g)", 6.0, "LOW", "Nízké množství, vhodné v běžném vaření."),
        FoodCatalogItem("olej_repkovy", "Řepkový olej", "Nízký vitamín K", "1 lžíce (10 g)", 7.0, "LOW", "Dobrý olej, jen ho nestřídejte nárazově ve velkém množství."),
        FoodCatalogItem("rajce", "Rajče", "Nízký vitamín K", "1 střední (100 g)", 7.9, "LOW", "Bezpečná a zdravá zelenina s nízkým K."),
        FoodCatalogItem("paprika_cervena", "Červená paprika", "Nízký vitamín K", "100 g", 4.9, "LOW", "Bezpečná zelenina s nízkým K."),
        FoodCatalogItem("mrkev", "Mrkev (vařená/syrová)", "Nízký vitamín K", "100 g", 13.0, "LOW", "Bezpečná kořenová zelenina."),
        FoodCatalogItem("cuketa", "Cuketa", "Nízký vitamín K", "100 g", 4.3, "LOW", "Skvělá bezpečná zelenina."),
        FoodCatalogItem("cibule", "Cibule kuchyňská", "Nízký vitamín K", "1 malá (60 g)", 0.3, "LOW", "Bezpečná."),
        FoodCatalogItem("zampiony", "Žampiony / houby", "Nízký vitamín K", "100 g", 0.5, "LOW", "Bezpečné."),
        FoodCatalogItem("jablko", "Jablko", "Nízký vitamín K", "1 střední (150 g)", 3.3, "LOW", "Bezpečné ovoce."),
        FoodCatalogItem("banan", "Banán", "Nízký vitamín K", "1 kus (120 g)", 0.6, "LOW", "Bezpečné ovoce."),
        FoodCatalogItem("pomeranc", "Pomeranč / mandarinka", "Nízký vitamín K", "1 kus (130 g)", 0.1, "LOW", "Bezpečné citrusy (pozor ale na grapefruit!)."),
        FoodCatalogItem("jahody", "Jahody", "Nízký vitamín K", "100 g", 2.2, "LOW", "Bezpečné ovoce."),
        FoodCatalogItem("hrozno", "Hroznové víno", "Nízký vitamín K", "100 g", 14.0, "LOW", "Nízký až mírný vitamín K."),
        FoodCatalogItem("ovesna_kase", "Ovesná kaše", "Nízký vitamín K", "1 miska (200 g)", 1.0, "LOW", "Bezpečná snídaně."),
        FoodCatalogItem("dyne", "Dýně (pečená/polévka)", "Nízký vitamín K", "100 g", 1.1, "LOW", "Bezpečná podzimní zelenina."),
        FoodCatalogItem("repa", "Červená řepa (vařená)", "Nízký vitamín K", "100 g", 0.2, "LOW", "Velmi bezpečná zelenina."),

        // Česká jídla
        FoodCatalogItem("svickova", "Svíčková na smetaně s knedlíkem", "Česká jídla", "1 porce", 12.0, "LOW", "Nízký obsah vitamínu K; pozor jen na větší porci brusinkového kompotu."),
        FoodCatalogItem("vepro_knedlo_zelo", "Vepřo-knedlo-zelo (dušené zelí)", "Česká jídla", "1 porce", 28.0, "MEDIUM", "Záleží na porci a druhu zelí. Dejte si raději menší porci zelí."),
        FoodCatalogItem("rizek_brambor", "Kuřecí řízek s bramborovou kaší", "Česká jídla", "1 porce", 5.0, "LOW", "Bezpečné z pohledu vitamínu K."),
        FoodCatalogItem("gulas", "Hovězí guláš s chlebem", "Česká jídla", "1 porce", 6.0, "LOW", "Nízký obsah vitamínu K."),
        FoodCatalogItem("vyvar", "Kuřecí/hovězí vývar s nudlemi", "Česká jídla", "1 talíř (300 ml)", 8.0, "LOW", "Bezpečný; petrželku jen zlehka na ozdobu."),
        FoodCatalogItem("bramboracka", "Bramborová polévka", "Česká jídla", "1 talíř (300 ml)", 10.0, "LOW", "Bezpečná, bez velkého množství zelené natě."),
        FoodCatalogItem("spenat_vejce_brambor", "Dušený špenát s vejcem a bramborem", "Česká jídla", "1 porce", 350.0, "HIGH", "Velký náraz vitamínu K! Dejte si přednostně menší porci nebo jen pokud to lékař schválil."),
        FoodCatalogItem("rajska_omacka", "Rajská omáčka s hovězím", "Česká jídla", "1 porce", 9.0, "LOW", "Bezpečné české jídlo."),
        FoodCatalogItem("koprovka", "Koprová omáčka s vejcem", "Česká jídla", "1 porce", 22.0, "MEDIUM", "Kopr má vyšší obsah K, ale v klasické porci omáčky je množství většinou mírné až střední."),

        // Pozor - Interakce s warfarinem (i když nemají moc vitamínu K!)
        FoodCatalogItem("grapefruit", "Grapefruit / grapefruitový džus", "Pozor - Interakce", "1 kus / 200 ml", 0.0, "INTERACTION", "POZOR! Silně ovlivňuje odbourávání warfarinu v játrech a může zvýšit riziko krvácení. Raději se mu vyhněte."),
        FoodCatalogItem("brusinky", "Brusinkový džus / koncentrát", "Pozor - Interakce", "200 ml", 1.0, "INTERACTION", "POZOR! Brusinky ve větším množství mohou zvýšit INR a riziko krvácení. Troška ke svíčkové obvykle nevadí, džusu se vyhněte."),
        FoodCatalogItem("trezalka", "Třezalka tečkovaná (čaj/kapsle)", "Pozor - Interakce", "1 šálek", 0.0, "INTERACTION", "NEBEZPEČNÁ INTERAKCE! Třezalka výrazně snižuje účinek warfarinu a zvyšuje riziko sraženiny!"),
        FoodCatalogItem("alkohol", "Alkohol (víno, pivo, tvrdý)", "Pozor - Interakce", "1 sklenka / pivo", 0.0, "INTERACTION", "POZOR! Nárazový alkohol prudce zvyšuje riziko krvácení. Pijte jen výjimečně a po domluvě s lékařem."),
        FoodCatalogItem("zeleny_caj", "Zelený čaj (silný / ve velkém)", "Nápoje a bylinky", "1 šálek (250 ml)", 10.0, "INTERACTION", "Obsahuje vitamín K a ve větším množství může měnit INR. Pokud ho pijete, pijte každý den stejné slabší množství."),
        FoodCatalogItem("ginkgo", "Ginkgo biloba / česnekové kapsle", "Pozor - Interakce", "1 dávka doplňku", 0.0, "INTERACTION", "POZOR! Doplňky s ginkgem, ženšenem nebo koncentrovaným česnekem zvyšují riziko krvácení."),
        FoodCatalogItem("kurkuma_zazvor", "Zázvor / kurkuma (velké dávky, shoty)", "Pozor - Interakce", "1 shot / doplněk", 0.0, "INTERACTION", "Běžné koření v jídle nevadí, ale silné čaje, shoty nebo kapsle mohou ovlivnit srážlivost."),
        FoodCatalogItem("kava", "Káva (černá / s mlékem)", "Nápoje a bylinky", "1 šálek", 0.1, "LOW", "Bezpečné v běžném množství."),
        FoodCatalogItem("caj_ovocny", "Ovocný / černý čaj (slabší)", "Nápoje a bylinky", "1 šálek (250 ml)", 0.5, "LOW", "Bezpečný nápoj."),
        FoodCatalogItem("hermankovy_caj", "Heřmánkový čaj (silný / často)", "Nápoje a bylinky", "1 šálek", 0.0, "MEDIUM", "Občasný slabý šálek nevadí, ale silný heřmánkový čaj ve velkém může mírně ovlivnit INR."),
        FoodCatalogItem("voda", "Voda / minerálka", "Nápoje a bylinky", "1 sklenice (250 ml)", 0.0, "LOW", "Ideální pitný režim.")
    )

    fun search(query: String, category: String = "Vše"): List<FoodCatalogItem> {
        val q = query.trim().lowercase()
        return items.filter { item ->
            val matchesCategory = when (category) {
                "Vše" -> true
                "Pozor - Interakce" -> item.riskLevel == "INTERACTION"
                else -> item.category == category
            }
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.note.lowercase().contains(q) ||
                item.category.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }
}
