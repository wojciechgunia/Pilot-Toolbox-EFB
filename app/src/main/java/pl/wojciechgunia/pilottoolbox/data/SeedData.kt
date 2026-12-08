package pl.wojciechgunia.pilottoolbox.data

/**
 * Dane startowe (seed) bazy Room: lotniska, charty i checklisty.
 *
 * UWAGA: pasy startowe i częstotliwości mają charakter ORIENTACYJNY —
 * przed użyciem operacyjnym zweryfikuj je w aktualnym AIP (dla Polski:
 * https://docs.pansa.pl / eAIP PANSA).
 */
object SeedData {

    // ------------------------------------------------------------------
    // LOTNISKA
    // ------------------------------------------------------------------
    val airports: List<AirportEntity> = listOf(
        AirportEntity("EPPO", "Poznań-Ławica", "Poland", "Poznań", "10/28:2504m", "135.900", "119.980", "121.805", "121.805", "309 ft", "28,ILS II,110.30"),
        AirportEntity("EPWA", "Warsaw Chopin", "Poland", "Warszawa", "15/33:3690m, 11/29:2800m", "128.805", "118.305", "121.905", "121.605", "362 ft", "33,ILS II/III,110.30;15,ILS I,108.90;29,ILS I,109.90;11,ILS I,111.55"),
        AirportEntity("EPKK", "Kraków-Balice", "Poland", "Kraków", "07/25:2550m", "121.080", "123.255", "121.980", "121.980", "792 ft", "25,ILS II,111.75;07,ILS I,108.90"),
        AirportEntity("EPGD", "Gdańsk Lech Wałęsa", "Poland", "Gdańsk", "11/29:2800m", "127.280", "118.105", "121.905", "121.905", "489 ft", "29,ILS II,108.30;11,ILS I,110.50"),
        AirportEntity("EPKT", "Katowice-Pyrzowice", "Poland", "Katowice", "09/27:3200m", "121.080", "129.255", "121.980", "121.980", "995 ft", "27,ILS II,111.15;09,ILS I,109.30"),
        AirportEntity("EPWR", "Wrocław-Strachowice", "Poland", "Wrocław", "11/29:2500m", "126.305", "120.255", "121.905", "121.905", "399 ft", "29,ILS II,110.75;11,ILS I,109.70"),
        AirportEntity("EPMO", "Warsaw Modlin", "Poland", "Nowy Dwór Mazowiecki", "08/26:2500m", "125.055", "123.930", "119.680", "119.680", "341 ft", "26,ILS I,111.35;08,ILS I,108.50"),
        AirportEntity("EPLL", "Łódź", "Poland", "Łódź", "07/25:2300m", "125.055", "124.230", "120.005", "120.005", "605 ft", "25,ILS I,108.70;07,ILS I,110.10"),
        AirportEntity("EPSC", "Szczecin-Goleniów", "Poland", "Szczecin", "09/27:2500m", "119.055", "121.255", "121.905", "121.905", "154 ft", "27,ILS I,110.95;09,ILS I,109.50"),
        AirportEntity("EPZG", "Zielona Góra-Babimost", "Poland", "Zielona Góra", "06/24:2600m", "128.925", "118.825", "121.905", "121.905", "194 ft", "24,ILS I,109.10"),
        AirportEntity("EPLY", "Lublin", "Poland", "Lublin", "07/25:2520m", "126.305", "136.430", "121.805", "121.805", "663 ft", "25,ILS I,110.15;07,ILS I,109.15"),
        AirportEntity("EPRZ", "Rzeszów-Jasionka", "Poland", "Rzeszów", "09/27:3200m", "133.030", "126.805", "121.805", "121.805", "797 ft", "27,ILS II,110.30;09,ILS I,111.95"),
        AirportEntity("EPBY", "Bydgoszcz-Szwederowo", "Poland", "Bydgoszcz", "09/27:2650m", "125.055", "131.005", "131.005", "131.005", "235 ft", "26,ILS I,109.75"),
        AirportEntity("EPBC", "Warszawa-Babice", "Poland", "Warszawa", "10/28:1000m", "125.055", "119.180", "119.180", "119.180", "350 ft", ""),

        // Niemcy
        AirportEntity("EDDF", "Frankfurt am Main", "Germany", "Frankfurt", "07R/25L:4000m, 07C/25C:4000m, 18:4000m", "120.805", "118.780", "121.805", "121.905", "364 ft", "25L,ILS III,111.55;07R,ILS III,110.90;25C,ILS III,110.70;07C,ILS III,109.50;18,ILS III,111.15"),
        AirportEntity("EDDB", "Berlin Brandenburg", "Germany", "Berlin", "07L/25R:3600m, 07R/25L:4000m", "119.625", "118.805", "121.705", "121.905", "157 ft", "25L,ILS III,110.50;07R,ILS III,111.75;25R,ILS III,108.30;07L,ILS III,111.35"),
        AirportEntity("EDDH", "Hamburg", "Germany", "Hamburg", "05/23:3250m, 15/33:3666m", "119.505", "126.855", "121.805", "121.705", "53 ft", "23,ILS III,111.50;05,ILS III,109.10;33,ILS III,110.75;15,ILS I,109.70"),
        AirportEntity("EDDM", "Munich", "Germany", "München", "08L/26R:4000m, 08R/26L:4000m", "120.700", "119.900", "121.975", "121.725", "1487 ft", "26R,ILS III,108.50;08L,ILS III,110.95;26L,ILS III,108.90;08R,ILS III,111.30"),
        AirportEntity("EDDL", "Düsseldorf", "Germany", "Düsseldorf", "05L/23R:3000m, 05R/23L:2560m", "127.725", "118.800", "121.800", "121.600", "147 ft", "23R,ILS III,111.95;05L,ILS III,109.90;23L,ILS III,110.35;05R,ILS I,108.55"),
        AirportEntity("EDDS", "Stuttgart", "Germany", "Stuttgart", "07/25:3345m", "125.050", "118.800", "121.725", "119.200", "1276 ft", "25,ILS III,110.10;07,ILS III,109.30"),

        // Czechy / Słowacja / Austria
        AirportEntity("LKPR", "Václav Havel Prague", "Czechia", "Praga", "06/24:3715m, 12/30:3250m", "127.580", "118.105", "121.905", "121.905", "1247 ft", "24,ILS III,110.30;06,ILS II,109.90;30,ILS I,111.15"),
        AirportEntity("LZTT", "Poprad-Tatry", "Slovakia", "Poprad", "09/27:2600m", "119.055", "121.355", "121.355", "121.355", "2357 ft", "27,ILS I,110.90;09,ILS I,108.50"),
        AirportEntity("LZBR", "Bratislava Milan Rastislav Štefánik", "Slovakia", "Bratislava", "13/31:3190m, 04/22:2900m", "120.905", "118.305", "120.905", "120.905", "436 ft", "31,ILS II,110.10;13,ILS I,109.70;22,ILS I,111.90"),
        AirportEntity("LOWW", "Vienna", "Austria", "Wiedeń", "16/34:3600m, 11/29:2960m", "119.150", "119.400", "121.600", "121.700", "600 ft", "16,ILS III,110.30;34,ILS III,108.70;29,ILS III,111.50;11,ILS I,111.10"),

        // Wielka Brytania
        AirportEntity("EGLL", "London Heathrow", "United Kingdom", "Londyn", "09L/27R:3902m, 09R/27L:3902m", "119.725", "118.700", "121.750", "121.600", "83 ft", "27L,ILS III,110.30;09R,ILS III,110.95;27R,ILS III,109.50;09L,ILS III,111.50"),
        AirportEntity("EGKK", "London Gatwick", "United Kingdom", "Londyn", "08/26:3316m", "126.825", "118.400", "121.650", "121.800", "203 ft", "26R,ILS III,110.90;08L,ILS III,111.15"),

        // Francja
        AirportEntity("LFPG", "Paris Charles de Gaulle", "France", "Paryż", "08L/26R:4215m, 08R/26L:2960m, 09L/27R:4215m, 09R/27L:2720m", "119.250", "118.150", "121.800", "121.975", "392 ft", "26L,ILS III,111.55;08R,ILS III,109.50;27L,ILS III,108.55;09R,ILS III,110.75"),
        AirportEntity("LFBO", "Toulouse-Blagnac", "France", "Tuluza", "13/31:3500m", "121.950", "118.100", "121.700", "121.600", "499 ft", "32L,ILS III,110.50;14R,ILS III,108.90"),

        // Pozostała Europa
        AirportEntity("EHAM", "Amsterdam Schiphol", "Netherlands", "Amsterdam", "18R/36L:3800m, 18C/36C:3500m, 06/24:3500m", "119.055", "118.405", "121.700", "121.800", "-11 ft", "18R,ILS III,110.10;36L,ILS III,108.75;18C,ILS III,111.95;06,ILS III,109.50"),
        AirportEntity("LEMD", "Madrid-Barajas", "Spain", "Madryt", "14L/32R:4350m, 14R/32L:4100m, 18R/36L:3988m", "118.150", "118.500", "121.900", "121.800", "1998 ft", "32L,ILS III,109.50;14R,ILS III,110.30;32R,ILS III,111.75;18R,ILS III,111.10"),
        AirportEntity("LIRF", "Rome Fiumicino", "Italy", "Rzym", "16L/34R:3900m, 16C/34C:3300m, 16R/34L:3900m", "119.450", "118.500", "121.800", "121.700", "13 ft", "16L,ILS III,110.30;34R,ILS III,109.70;16R,ILS III,108.50;25,ILS III,111.30"),
        AirportEntity("LSZH", "Zürich", "Switzerland", "Zurych", "14/32:3700m, 16/34:3300m, 10/28:2500m", "127.400", "118.100", "121.600", "121.900", "1416 ft", "14,ILS III,110.90;28,ILS III,108.30;16,ILS I,111.75"),
        AirportEntity("EKCH", "Copenhagen Kastrup", "Denmark", "Kopenhaga", "04L/22R:3600m, 04R/22L:3300m, 12/30:2800m", "119.550", "118.100", "121.900", "119.800", "17 ft", "22L,ILS III,110.90;04R,ILS III,109.10;22R,ILS III,111.55;12,ILS I,111.30"),
        AirportEntity("ESSA", "Stockholm Arlanda", "Sweden", "Sztokholm", "01/19:3301m, 08/26:2500m, 01L/19R:3300m", "119.550", "118.500", "121.600", "121.700", "137 ft", "01L,ILS III,110.10;19R,ILS III,109.90;01R,ILS III,110.75;26,ILS I,111.55"),
        AirportEntity("EFHK", "Helsinki-Vantaa", "Finland", "Helsinki", "04L/22R:3440m, 04R/22L:3000m, 15/33:2860m", "121.500", "118.900", "121.700", "121.800", "179 ft", "22L,ILS III,110.30;04R,ILS III,111.35;15,ILS III,108.90;04L,ILS I,109.50"),

        // Dalekie trasy
        AirportEntity("KJFK", "New York John F. Kennedy", "USA", "Nowy Jork", "04L/22R:3682m, 13L/31R:4423m, 04R/22L:2560m, 13R/31L:3048m", "123.900", "119.100", "121.650", "135.900", "13 ft", "04L,ILS III,110.90;22R,ILS III,111.50;04R,ILS III,109.50;31L,ILS I,108.30"),
        AirportEntity("KLAX", "Los Angeles", "USA", "Los Angeles", "06L/24R:3382m, 06R/24L:3685m, 07L/25R:3382m, 07R/25L:3265m", "124.550", "120.950", "121.650", "124.300", "128 ft", "24R,ILS III,109.90;25L,ILS III,111.70;06L,ILS I,110.70;07R,ILS I,111.10"),
        AirportEntity("OMDB", "Dubai", "UAE", "Dubaj", "12L/30R:4000m, 12R/30L:4000m", "124.900", "118.500", "121.600", "118.750", "62 ft", "30R,ILS III,111.75;12L,ILS III,109.30;30L,ILS III,110.30;12R,ILS III,111.35"),
        AirportEntity("WSSS", "Singapore Changi", "Singapore", "Singapur", "02L/20R:4000m, 02C/20C:4000m, 02R/20L:2750m", "125.500", "118.600", "121.700", "128.800", "22 ft", "02L,ILS III,110.90;20R,ILS III,109.70;02C,ILS III,111.50;20C,ILS III,108.90")
    )

    // ------------------------------------------------------------------
    // CHARTY (linki do dokumentów PANSA — zależne od cyklu AIRAC)
    // ------------------------------------------------------------------
    val charts: List<ChartEntity> = listOf(
        ChartEntity(1, "EPPO", "AERODROME CHART", "GND", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/02/AD_2_EPPO_2-1.pdf"),
        ChartEntity(2, "EPPO", "RNAV RWY 10", "SID", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/08/AD_2_EPPO_08-1.pdf"),
        ChartEntity(3, "EPPO", "RNAV RWY 28", "SID", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/08/AD_2_EPPO_08-5.pdf"),
        ChartEntity(4, "EPPO", "RNAV RWY 10", "STAR", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/10/AD_2_EPPO_10-3.pdf"),
        ChartEntity(5, "EPPO", "RNAV RWY 28", "STAR", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/10/AD_2_EPPO_10-7.pdf"),
        ChartEntity(6, "EPPO", "(RNP) RWY 10 (CAT A,B,C,D)", "APP", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/12/AD_2_EPPO_12-9.pdf"),
        ChartEntity(7, "EPPO", "(VOR) RWY 10 (CAT A,B,C,D)", "APP", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/12/AD_2_EPPO_12-5.pdf"),
        ChartEntity(8, "EPPO", "(ILS y CAT II or LOC y) RWY 28 (CAT A,B,C,D)", "APP", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/12/AD_2_EPPO_12-3.pdf"),
        ChartEntity(9, "EPPO", "(RNP) RWY 28 (CAT A,B,C,D)", "APP", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/12/AD_2_EPPO_12-13.pdf"),
        ChartEntity(10, "EPPO", "(VOR) RWY 28 (CAT A,B,C,D)", "APP", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/12/AD_2_EPPO_12-7.pdf")
    )

    // ------------------------------------------------------------------
    // CHECKLISTY
    // ------------------------------------------------------------------

    private data class Phase(val name: String, val items: List<Pair<String, String>>)

    private fun phase(name: String, vararg items: Pair<String, String>) = Phase(name, items.toList())

    private fun String.jsonEscaped(): String =
        replace("\\", "\\\\").replace("\"", "\\\"")

    /** Buduje JSON w schemacie: {"phases":[{"name":...,"items":[{"task":...,"action":...,"state":false}]}]} */
    private fun checklistJson(vararg phases: Phase): String {
        val sb = StringBuilder("{\"phases\":[")
        phases.forEachIndexed { pi, ph ->
            if (pi > 0) sb.append(',')
            sb.append("{\"name\":\"${ph.name.jsonEscaped()}\",\"items\":[")
            ph.items.forEachIndexed { ii, item ->
                if (ii > 0) sb.append(',')
                sb.append("{\"task\":\"${item.first.jsonEscaped()}\",\"action\":\"${item.second.jsonEscaped()}\",\"state\":false}")
            }
            sb.append("]}")
        }
        sb.append("]}")
        return sb.toString()
    }

    private val b738Json = """
                {
                  "phases": [
                    {
                      "name": "PRE-FLIGHT",
                      "items": [
                        {"task": "Oxygen", "action": "TESTED 100%", "state": false},
                        {"task": "Flight Instruments", "action": "HDG & ALTIMETER SET", "state": false},
                        {"task": "Parking Brake", "action": "SET", "state": false},
                        {"task": "Flight Deck Door", "action": "CLOSED & LOCKED", "state": false}
                      ]
                    },
                    {
                      "name": "BEFORE START",
                      "items": [
                        {"task": "Fuel", "action": "PUMPS ON", "state": false},
                        {"task": "Passenger Signs", "action": "ON", "state": false},
                        {"task": "Windows", "action": "LOCKED", "state": false},
                        {"task": "MCP", "action": "V2, HDG, ALT SET", "state": false},
                        {"task": "Takeoff Speeds", "action": "V1, VR, V2 SET", "state": false},
                        {"task": "CDU Preflight", "action": "COMPLETED", "state": false},
                        {"task": "Taxi and Takeoff Briefing", "action": "COMPLETED", "state": false},
                        {"task": "Anti-Collision Light", "action": "ON", "state": false}
                      ]
                    },
                    {
                      "name": "BEFORE TAXI",
                      "items": [
                        {"task": "Generators", "action": "ON", "state": false},
                        {"task": "Pitot Heat", "action": "ON", "state": false},
                        {"task": "Anti-Ice", "action": "AS REQ", "state": false},
                        {"task": "Isolation Valve", "action": "AUTO", "state": false},
                        {"task": "Engine Start Switches", "action": "CONT", "state": false},
                        {"task": "Recall", "action": "CHECKED", "state": false},
                        {"task": "Autobrake", "action": "RTO", "state": false},
                        {"task": "Engine Start Levers", "action": "IDLE DETENT", "state": false},
                        {"task": "Flight Controls", "action": "CHECKED", "state": false},
                        {"task": "Ground Equipment", "action": "CLEARED", "state": false}
                      ]
                    },
                    {
                      "name": "BEFORE TAKEOFF",
                      "items": [
                        {"task": "Flaps", "action": "SET, GREEN LIGHT", "state": false},
                        {"task": "Stabilizer Trim", "action": "SET FOR TAKEOFF", "state": false}
                      ]
                    },
                    {
                      "name": "DESCENT",
                      "items": [
                        {"task": "Pressurization", "action": "LANDING ALT SET", "state": false},
                        {"task": "Recall", "action": "CHECKED", "state": false},
                        {"task": "Autobrake", "action": "SET", "state": false},
                        {"task": "Landing Data", "action": "VREF, MINIMA SET", "state": false},
                        {"task": "Approach Briefing", "action": "COMPLETED", "state": false}
                      ]
                    },
                    {
                      "name": "APPROACH",
                      "items": [
                        {"task": "Altimeters", "action": "SET", "state": false}
                      ]
                    },
                    {
                      "name": "LANDING",
                      "items": [
                        {"task": "Engine Start Switches", "action": "CONT", "state": false},
                        {"task": "Speedbrake", "action": "ARMED", "state": false},
                        {"task": "Landing Gear", "action": "DOWN", "state": false},
                        {"task": "Flaps", "action": "SET, GREEN LIGHT", "state": false}
                      ]
                    },
                    {
                      "name": "SHUTDOWN",
                      "items": [
                        {"task": "Fuel Pumps", "action": "OFF", "state": false},
                        {"task": "Probe Heat", "action": "OFF", "state": false},
                        {"task": "Hydraulic Panel", "action": "SET", "state": false},
                        {"task": "Flaps", "action": "UP", "state": false},
                        {"task": "Parking Brake", "action": "SET", "state": false},
                        {"task": "Engine Start Levers", "action": "CUTOFF", "state": false},
                        {"task": "Weather Radar", "action": "OFF", "state": false}
                      ]
                    }
                  ]
                }
                """.trimIndent()

    val checklists: List<ChecklistEntity> = listOf(
        ChecklistEntity("B738", "Boeing 737-800", b738Json),

        ChecklistEntity("B737", "Boeing 737-700", checklistJson(
            phase("PRE-FLIGHT",
                "IRS" to "ALIGNED",
                "Oxygen" to "TESTED 100%",
                "Flight Instruments" to "HDG & ALTIMETER SET",
                "Parking Brake" to "SET",
                "Documents (EFB)" to "ON BOARD & UPDATED"
            ),
            phase("BEFORE START",
                "Fuel Pumps" to "ON",
                "Passenger Signs" to "ON",
                "MCP" to "HDG, ALT, V2 SET",
                "Takeoff Speeds" to "V1, VR, V2 SET",
                "CDU Preflight" to "COMPLETED",
                "Taxi & Takeoff Briefing" to "COMPLETED",
                "Anti-Collision Light" to "ON"
            ),
            phase("BEFORE TAXI",
                "Generators" to "ON",
                "Pitot Heat" to "ON",
                "Anti-Ice" to "AS REQ",
                "Autobrake" to "RTO",
                "Flight Controls" to "CHECKED",
                "Ground Equipment" to "CLEARED"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "SET, GREEN LIGHT",
                "Stabilizer Trim" to "SET FOR TAKEOFF"
            ),
            phase("DESCENT",
                "Pressurization" to "LANDING ALT SET",
                "Autobrake" to "SET",
                "Landing Data" to "VREF, MINIMA SET",
                "Approach Briefing" to "COMPLETED"
            ),
            phase("LANDING",
                "Speedbrake" to "ARMED",
                "Landing Gear" to "DOWN, 3 GREEN",
                "Flaps" to "FULL, GREEN LIGHT"
            ),
            phase("SHUTDOWN",
                "Fuel Pumps" to "OFF",
                "Flaps" to "UP",
                "Parking Brake" to "SET",
                "Engine Start Levers" to "CUTOFF",
                "Weather Radar" to "OFF"
            )
        )),

        ChecklistEntity("B788", "Boeing 787-8 Dreamliner", checklistJson(
            phase("PRE-FLIGHT",
                "EFB" to "ON BOARD & UPDATED",
                "Oxygen" to "TESTED",
                "IRS/ADIRU" to "ALIGNED",
                "Flight Instruments" to "SET",
                "Parking Brake" to "SET"
            ),
            phase("BEFORE START",
                "Fuel Pumps" to "ON",
                "Packs" to "AUTO",
                "Passenger Signs" to "ON",
                "CDU Preflight" to "COMPLETED",
                "Takeoff Speeds" to "V1, VR, V2 SET",
                "Taxi & Takeoff Briefing" to "COMPLETED",
                "Anti-Collision Light" to "ON"
            ),
            phase("BEFORE TAXI",
                "APU Generators" to "ON",
                "Pitot Heat" to "ON",
                "Anti-Ice" to "AS REQ",
                "Autobrake" to "RTO",
                "Flight Controls" to "CHECKED",
                "Ground Equipment" to "CLEARED"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "SET, INDICATION GREEN",
                "Stabilizer Trim" to "SET FOR TAKEOFF"
            ),
            phase("AFTER TAKEOFF",
                "Landing Gear" to "UP, NO LIGHTS",
                "Autopilot" to "ENGAGED AS REQ"
            ),
            phase("DESCENT",
                "Pressurization" to "LANDING ALT SET",
                "Autobrake" to "SET",
                "Landing Data" to "VREF, MINIMA SET",
                "Approach Briefing" to "COMPLETED"
            ),
            phase("LANDING",
                "Speedbrake" to "ARMED",
                "Landing Gear" to "DOWN, 3 GREEN",
                "Flaps" to "SET, INDICATION GREEN"
            ),
            phase("SHUTDOWN",
                "Fuel Pumps" to "OFF",
                "Flaps" to "UP",
                "Parking Brake" to "SET",
                "Engines" to "CUTOFF",
                "APU" to "START THEN OFF"
            )
        )),

        ChecklistEntity("B77W", "Boeing 777-300ER", checklistJson(
            phase("PRE-FLIGHT",
                "EFB" to "ON BOARD & UPDATED",
                "Oxygen" to "TESTED",
                "Flight Instruments" to "HDG & ALTIMETER SET",
                "Parking Brake" to "SET",
                "EICAS Messages" to "REVIEWED"
            ),
            phase("BEFORE START",
                "Fuel Pumps" to "ON",
                "Passenger Signs" to "ON",
                "CDU Preflight" to "COMPLETED",
                "Takeoff Speeds" to "V1, VR, V2 SET",
                "Taxi & Takeoff Briefing" to "COMPLETED",
                "Anti-Collision Light" to "ON"
            ),
            phase("BEFORE TAXI",
                "Generators" to "ON",
                "Pitot Heat" to "ON",
                "Anti-Ice" to "AS REQ",
                "Autobrake" to "RTO",
                "Flight Controls" to "CHECKED",
                "Ground Equipment" to "CLEARED"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "SET, SLAT/FLAP SYNC",
                "Stabilizer Trim" to "SET FOR TAKEOFF"
            ),
            phase("DESCENT",
                "Pressurization" to "LANDING ALT SET",
                "Autobrake" to "SET",
                "Landing Data" to "VREF, MINIMA SET",
                "Approach Briefing" to "COMPLETED"
            ),
            phase("LANDING",
                "Speedbrake" to "ARMED",
                "Landing Gear" to "DOWN, 3 GREEN",
                "Flaps" to "SET"
            ),
            phase("SHUTDOWN",
                "Fuel Pumps" to "OFF",
                "Flaps" to "UP",
                "Parking Brake" to "SET",
                "Engines" to "CUTOFF",
                "EICAS Messages" to "REVIEWED"
            )
        )),

        ChecklistEntity("A20N", "Airbus A320neo", checklistJson(
            phase("PRE-FLIGHT",
                "Exterior Walkaround" to "COMPLETED",
                "Oxygen" to "TESTED",
                "ADIRS" to "NAV",
                "PFD / ND" to "SET",
                "Parking Brake" to "ON",
                "Documents (EFB)" to "ON BOARD"
            ),
            phase("BEFORE START",
                "Fuel Pumps" to "ON",
                "Beacon" to "ON",
                "Passenger Signs" to "ON",
                "FCU" to "HDG, ALT, SPEED SET",
                "MCDU Takeoff Data" to "V1, VR, V2 SET",
                "ECAM Status" to "CHECKED",
                "Taxi & Takeoff Briefing" to "COMPLETED"
            ),
            phase("BEFORE TAXI",
                "APU Bleed" to "ON",
                "Anti-Ice" to "AS REQ",
                "TCAS" to "AUTO",
                "Autobrake" to "MAX or MED",
                "Flight Controls" to "CHECKED",
                "Ground Equipment" to "CLEARED"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "SET, CONFIG INDICATION",
                "Spoilers" to "ARMED",
                "Trim" to "SET FOR TAKEOFF"
            ),
            phase("AFTER TAKEOFF",
                "Landing Gear" to "UP",
                "Autopilot" to "ENGAGED AS REQ"
            ),
            phase("DESCENT",
                "Pressurization" to "LANDING ALT SET",
                "Landing Data" to "VAPP, MINIMA SET",
                "Approach Briefing" to "COMPLETED",
                "Autobrake" to "SET"
            ),
            phase("LANDING",
                "Landing Gear" to "DOWN, 3 GREEN",
                "Spoilers" to "ARMED",
                "Flaps" to "FULL"
            ),
            phase("SHUTDOWN",
                "Fuel Pumps" to "OFF",
                "Flaps" to "UP / RETRACTED",
                "Parking Brake" to "ON",
                "Engines" to "OFF",
                "APU" to "START THEN OFF"
            )
        )),

        ChecklistEntity("A21N", "Airbus A321neo", checklistJson(
            phase("PRE-FLIGHT",
                "Exterior Walkaround" to "COMPLETED",
                "ADIRS" to "NAV",
                "Parking Brake" to "ON"
            ),
            phase("BEFORE START",
                "Fuel Pumps" to "ON",
                "Beacon" to "ON",
                "MCDU Takeoff Data" to "V1, VR, V2 SET",
                "ECAM Status" to "CHECKED",
                "Briefing" to "COMPLETED"
            ),
            phase("BEFORE TAXI",
                "APU Bleed" to "ON",
                "TCAS" to "AUTO",
                "Autobrake" to "SET",
                "Flight Controls" to "CHECKED"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "SET",
                "Spoilers" to "ARMED",
                "Trim" to "SET FOR TAKEOFF"
            ),
            phase("DESCENT",
                "Landing Data" to "VAPP, MINIMA SET",
                "Approach Briefing" to "COMPLETED"
            ),
            phase("LANDING",
                "Landing Gear" to "DOWN, 3 GREEN",
                "Flaps" to "FULL"
            ),
            phase("SHUTDOWN",
                "Fuel Pumps" to "OFF",
                "Parking Brake" to "ON",
                "Engines" to "OFF"
            )
        )),

        ChecklistEntity("A359", "Airbus A350-900", checklistJson(
            phase("PRE-FLIGHT",
                "EFB" to "ON BOARD & UPDATED",
                "Exterior Walkaround" to "COMPLETED",
                "Oxygen" to "TESTED",
                "ADIRS" to "NAV",
                "Parking Brake" to "ON"
            ),
            phase("BEFORE START",
                "Fuel Pumps" to "ON",
                "Beacon" to "ON",
                "FMS Takeoff Data" to "V1, VR, V2 SET",
                "ECAM Status" to "CHECKED",
                "Briefing" to "COMPLETED"
            ),
            phase("BEFORE TAXI",
                "APU Bleed" to "ON",
                "Anti-Ice" to "AS REQ",
                "TCAS" to "AUTO",
                "Autobrake" to "SET",
                "Flight Controls" to "CHECKED"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "SET, CONFIG CHECK",
                "Spoilers" to "ARMED",
                "Trim" to "SET FOR TAKEOFF"
            ),
            phase("DESCENT",
                "Pressurization" to "LANDING ALT SET",
                "Landing Data" to "VAPP, MINIMA SET",
                "Approach Briefing" to "COMPLETED"
            ),
            phase("LANDING",
                "Landing Gear" to "DOWN, 3 GREEN",
                "Spoilers" to "ARMED",
                "Flaps" to "FULL"
            ),
            phase("SHUTDOWN",
                "Fuel Pumps" to "OFF",
                "Flaps" to "RETRACTED",
                "Parking Brake" to "ON",
                "Engines" to "OFF"
            )
        )),

        ChecklistEntity("E195", "Embraer E-Jet 195", checklistJson(
            phase("PRE-FLIGHT",
                "Exterior Walkaround" to "COMPLETED",
                "Hydraulic Pumps" to "AUTO",
                "Parking Brake" to "SET",
                "Documents" to "ON BOARD"
            ),
            phase("BEFORE START",
                "Fuel Pumps" to "ON",
                "Beacon" to "ON",
                "Takeoff Data" to "SET (V1, VR, V2)",
                "Briefing" to "COMPLETED"
            ),
            phase("BEFORE TAXI",
                "Flight Controls" to "CHECKED",
                "Anti-Ice" to "AS REQ",
                "Autobrake" to "SET"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "SET",
                "Trim" to "SET FOR TAKEOFF"
            ),
            phase("DESCENT",
                "Landing Data" to "VREF, MINIMA SET",
                "Approach Briefing" to "COMPLETED"
            ),
            phase("LANDING",
                "Landing Gear" to "DOWN, 3 GREEN",
                "Spoilers" to "ARMED"
            ),
            phase("SHUTDOWN",
                "Fuel Pumps" to "OFF",
                "Parking Brake" to "SET",
                "Engines" to "OFF"
            )
        )),

        ChecklistEntity("AT76", "ATR 72-600", checklistJson(
            phase("PRE-FLIGHT",
                "Exterior Walkaround" to "COMPLETED",
                "Fuel Quantity" to "CHECKED",
                "Parking Brake" to "SET",
                "Documents" to "ON BOARD"
            ),
            phase("BEFORE START",
                "Fuel Pumps" to "ON",
                "Beacon" to "ON",
                "Avionics" to "ON & SET",
                "Briefing" to "COMPLETED"
            ),
            phase("ENGINE START",
                "Condition Levers" to "AUTO",
                "Engines" to "STARTED, PARAMETERS NORMAL"
            ),
            phase("BEFORE TAXI",
                "Flight Controls" to "CHECKED",
                "Anti-Ice" to "AS REQ",
                "Brakes" to "CHECKED"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "SET (15 DEG)",
                "Trim" to "SET FOR TAKEOFF",
                "Autofeather" to "ARMED"
            ),
            phase("DESCENT",
                "Landing Data" to "VREF, MINIMA SET",
                "Approach Briefing" to "COMPLETED"
            ),
            phase("LANDING",
                "Landing Gear" to "DOWN, 3 GREEN",
                "Flaps" to "FULL"
            ),
            phase("SHUTDOWN",
                "Condition Levers" to "FUEL SO",
                "Avionics" to "OFF",
                "Parking Brake" to "SET"
            )
        )),

        ChecklistEntity("C172", "Cessna 172 Skyhawk", checklistJson(
            phase("PRE-FLIGHT",
                "Documents (AROW)" to "ON BOARD",
                "Fuel Quantity" to "CHECKED & SUMPED",
                "Oil" to "LEVEL CHECKED",
                "Exterior Walkaround" to "COMPLETED",
                "Seats & Belts" to "SECURED",
                "Parking Brake" to "SET"
            ),
            phase("BEFORE START",
                "Primer" to "IN & LOCKED",
                "Throttle" to "CRACKED OPEN",
                "Mixture" to "RICH",
                "Master Switch" to "ON",
                "Magnetos" to "BOTH",
                "Engine" to "STARTED"
            ),
            phase("RUN-UP",
                "Magnetos" to "CHECKED (L/R/BOTH)",
                "Mixture" to "SET FOR CONDITIONS",
                "Flight Instruments" to "SET & CHECKED",
                "Radios / Nav" to "SET",
                "Parking Brake" to "RELEASED"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "SET (10 DEG)",
                "Trim" to "SET FOR TAKEOFF",
                "Doors" to "CLOSED & LATCHED",
                "Briefing" to "COMPLETED"
            ),
            phase("CLIMB",
                "Mixture" to "RICH / LEAN AS REQ",
                "Engine Instruments" to "IN GREEN"
            ),
            phase("DESCENT",
                "Mixture" to "RICH",
                "Landing Data" to "VREF, AIRFIELD SET",
                "Approach Briefing" to "COMPLETED"
            ),
            phase("LANDING",
                "Flaps" to "AS REQUIRED",
                "Landing Gear" to "FIXED (VISUAL CHECK)"
            ),
            phase("SHUTDOWN",
                "Mixture" to "IDLE CUT-OFF",
                "Magnetos" to "OFF",
                "Master Switch" to "OFF",
                "Parking Brake" to "SET",
                "Fuel Selector" to "OFF"
            )
        )),

        ChecklistEntity("SR22", "Cirrus SR22", checklistJson(
            phase("PRE-FLIGHT",
                "CAPS Pin" to "REMOVED / SAFETY CHECKED",
                "Documents" to "ON BOARD",
                "Fuel Quantity" to "CHECKED & SUMPED",
                "Exterior Walkaround" to "COMPLETED",
                "Seats & Belts" to "SECURED",
                "Parking Brake" to "SET"
            ),
            phase("BEFORE START",
                "Avionics Master" to "ON",
                "Fuel Pump" to "BOOST",
                "Mixture" to "FULL FORWARD",
                "Throttle" to "CRACKED OPEN",
                "Engine" to "STARTED"
            ),
            phase("RUN-UP",
                "Magnetos" to "CHECKED",
                "Avionics / Radios" to "SET",
                "Engine Instruments" to "IN GREEN"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "50%",
                "Trim" to "SET FOR TAKEOFF",
                "CAPS" to "ARMED AS REQ",
                "Briefing" to "COMPLETED"
            ),
            phase("DESCENT",
                "Fuel Pump" to "ON",
                "Landing Data" to "VREF, AIRFIELD SET",
                "Approach Briefing" to "COMPLETED"
            ),
            phase("LANDING",
                "Flaps" to "100%",
                "Landing Gear" to "FIXED (VISUAL CHECK)"
            ),
            phase("SHUTDOWN",
                "Mixture" to "IDLE CUT-OFF",
                "Avionics Master" to "OFF",
                "Fuel Pump" to "OFF",
                "Parking Brake" to "SET"
            )
        )),

        ChecklistEntity("SF50", "Cirrus Vision SF50", checklistJson(
            phase("PRE-FLIGHT",
                "BRS / CAPS" to "SAFETY CHECKED",
                "Documents" to "ON BOARD",
                "Fuel Quantity" to "CHECKED",
                "Exterior Walkaround" to "COMPLETED",
                "Seats & Belts" to "SECURED",
                "Parking Brake" to "SET"
            ),
            phase("BEFORE START",
                "Avionics (G3000)" to "ON & CONFIGURED",
                "Fuel Pumps" to "ON",
                "Engine" to "STARTED",
                "Briefing" to "COMPLETED"
            ),
            phase("BEFORE TAXI",
                "Flight Controls" to "CHECKED",
                "Anti-Ice" to "AS REQ",
                "Autopilot / Yaw Damper" to "CHECKED"
            ),
            phase("BEFORE TAKEOFF",
                "Flaps" to "50%",
                "Trim" to "SET FOR TAKEOFF",
                "Takeoff Data" to "SET"
            ),
            phase("DESCENT",
                "Pressurization" to "LANDING ALT SET",
                "Landing Data" to "VREF, MINIMA SET",
                "Approach Briefing" to "COMPLETED"
            ),
            phase("LANDING",
                "Landing Gear" to "DOWN, 3 GREEN",
                "Flaps" to "FULL"
            ),
            phase("SHUTDOWN",
                "Fuel Pumps" to "OFF",
                "Engine" to "OFF",
                "Avionics" to "OFF",
                "Parking Brake" to "SET"
            )
        ))
    )
}
