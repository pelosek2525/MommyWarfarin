# Můj Warfarin — Android aplikace pro maminku ❤️

Jednoduchá, přehledná česká Android aplikace navržená speciálně pro starší paní po operaci srdeční chlopně (s umělou chlopní), která užívá **Warfarin** a potřebuje udržovat **stabilní příjem vitamínu K**.

Aplikace se automaticky kompiluje v **GitHub Actions** — na svém počítači nemusíte nic instalovat ani kompilovat.

---

## Co aplikace umí

- **Vyfocení jídla s AI odhadem vitamínu K** (`Gemini Helium` / `Gemini 4 Hydrogen` / `Gemini 3.8 Flash` / `Gemini 3.5 Flash-Lite` zdarma přes Google AI Studio): rozpozná suroviny, odhadne gramáž, spočítá přibližný vitamín K (µg), upozorní na interakce s warfarinem (grapefruit, brusinky, třezalka, alkohol, zelený čaj...) a umí výsledek **přečíst nahlas česky**.
- **Hlasový a textový popis jídla**: když maminka nechce fotit, stačí stisknout mikrofon a říct česky, co jedla.
- **Denní zápis Warfarinu s pomocníkem na dělení tablet**: podporuje růžové **5 mg** i modré **3 mg** tablety (např. *„1½ růžové tablety“*), týdenní rozpis dávek Po–Ne a denní připomínku s notifikací.
- **Semafor stability vitamínu K**: nesnaží se o „nula vitamínu K“, ale o **pravidelnost a stabilitu** v cílovém pásmu (výchozí 60–120 µg/den, lze upravit).
- **Trendy a evidence INR**: přehled za **7 / 14 / 30 dní**, graf vitamínu K se zeleným cílovým pásmem, graf INR hodnot, připomínka příštího odběru krve a **export jednostránkového PDF pro kardiologa** (plus sdílení textem přes WhatsApp/SMS).
- **Český AI Kouč**: milý poradce, který zná dnešní jídla, týdenní průměr i poslední INR. Podporuje diktování hlasem i čtení odpovědi nahlas.
- **Offline přehled českých potravin**: 60+ běžných potravin, českých jídel, bylinek a nápojů funguje i bez internetu.
- **SOS zdravotní kartička**: výrazné upozornění *„UŽÍVÁM WARFARIN – umělá chlopeň“*, aktuální dávka, poslední INR a volání **155 / rodina / kardiolog** na jedno klepnutí.
- **Zápis příznaků**: modřiny, krvácení z dásní či nosu, motání hlavy s jasným upozorněním, kdy ihned volat 155.
- **Design pro seniory**: velké písmo (s přepínačem *Extra velké písmo*), vysoký kontrast, teplé barvy a velká tlačítka.

---

## Jak stáhnout APK do telefonu (bez kompilace na PC)

1. V tomto repozitáři na GitHubu klikněte nahoře na záložku **Actions**.
2. Otevřete poslední úspěšný běh **Build Android APK** (zelená fajfka ✅).
3. Dole v sekci **Artifacts** stáhněte balíček **`MujWarfarin-Android-APK`**.
4. Soubor ZIP rozbalte a uvnitř najdete instalační soubor **`app-debug.apk`**.
5. Pošlete si ho do mobilu (např. přes Google Drive, e-mail, WhatsApp nebo kabel), klepněte na něj a povolte instalaci z neznámých zdrojů.

---

## Jak zdarma nastavit Google AI (aistudio.google.com)

1. Otevřete v prohlížeči **[aistudio.google.com/apikey](https://aistudio.google.com/apikey)** a přihlaste se svým Google účtem.
2. Klikněte na **Create API key** a zkopírujte vygenerovaný klíč.
3. V aplikaci na maminky telefonu otevřete **Více → Nastavení**, vložte klíč do pole **API klíč** a klepněte na **Otestovat připojení k AI** → **ULOŽIT NASTAVENÍ**.

> **Bezpečnostní upozornění:** Tento repozitář je aktuálně **veřejný (PUBLIC)**. Nikdy prosím nevkládejte svůj API klíč přímo do kódu ani do veřejného repozitáře. Doporučené řešení je vložit klíč přímo v aplikaci v telefonu (`Více → Nastavení`), nebo pokud chcete klíč předvyplnit při kompilaci v GitHub Secrets (`GEMINI_API_KEY`), nejprve přepněte repozitář v nastavení GitHubu na **Private**.

### Jaký model je použit?

Výchozím modelem je **`gemini-helium`** — nejnovější model Google dostupný zdarma v Google AI Studio (prosinec 2026). Pokud bude dočasně vytížený nebo překročí bezplatný limit, aplikace se automaticky přepne na další bezplatné modely v pořadí:
1. `gemini-helium`
2. `gemini-4-hydrogen`
3. `gemini-3.8-flash`
4. `gemini-3.5-flash-lite`

---

## Poznámka k bezpečnosti a soukromí

- Veškerá data (jídla, dávky, INR, příznaky, konverzace) jsou uložena lokálně v telefonu (databáze Room).
- Pouze při použití AI funkcí (analýza fotky/popisu nebo dotaz AI kouči) se daný snímek/text odešle přímo do Gemini API přes váš klíč.
- Aplikace slouží jako praktický deník a informační pomocník — **nenahrazuje lékařské vyšetření ani testy INR**. Dávku warfarinu nikdy neměňte bez pokynu lékaře.
