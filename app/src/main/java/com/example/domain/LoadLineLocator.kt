package com.example.domain

import java.text.Normalizer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.tan

data class WorldPortSpec(
  val id: String,
  val name: String,
  val countryCode: String,
  val lat: Double,
  val lon: Double,
  val zoneId: String,
  val isFreshOrRiverPort: Boolean = false,
  val aliases: String = ""
)

data class LoadLineLookupResult(
  val lat: Double,
  val lon: Double,
  val matchedPort: WorldPortSpec?,
  val zone: LoadLineZoneSpec,
  val activeMark: LoadLineMarkCode,
  val boundaryNoteVi: String,
  val boundaryNoteEn: String
)

object LoadLineLocator {

  val worldPorts: List<WorldPortSpec> = listOf(
    // Vietnam & South China Sea
    WorldPortSpec("vn_hph", "Hải Phòng (Hai Phong)", "VN", 20.86, 106.68, "china_sea_seasonal_tropical", true, "haiphong hai phong dinh vu nam hai"),
    WorldPortSpec("vn_cln", "Cái Lân / Hòn Gai", "VN", 20.97, 107.06, "china_sea_seasonal_tropical", false, "cai lan hon gai ha long quang ninh"),
    WorldPortSpec("vn_cph", "Cẩm Phả (Cam Pha)", "VN", 21.01, 107.38, "china_sea_seasonal_tropical", false, "cam pha con ong quang ninh"),
    WorldPortSpec("vn_ngh", "Nghi Sơn (Nghi Son)", "VN", 19.33, 105.80, "china_sea_seasonal_tropical", false, "nghi son thanh hoa"),
    WorldPortSpec("vn_clo", "Cửa Lò / Vũng Áng", "VN", 18.42, 106.10, "china_sea_seasonal_tropical", false, "cua lo vung ang son duong ha tinh nghe an"),
    WorldPortSpec("vn_dad", "Đà Nẵng / Chân Mây", "VN", 16.09, 108.22, "china_sea_seasonal_tropical", false, "da nang tien sa chan may hue"),
    WorldPortSpec("vn_dqt", "Dung Quất", "VN", 15.40, 108.77, "china_sea_seasonal_tropical", false, "dung quat quang ngai"),
    WorldPortSpec("vn_qnh", "Quy Nhơn", "VN", 13.78, 109.25, "china_sea_seasonal_tropical", false, "quy nhon binh dinh"),
    WorldPortSpec("vn_vph", "Vân Phong / Nha Trang", "VN", 12.56, 109.23, "china_sea_seasonal_tropical", false, "van phong nha trang cam ranh"),
    WorldPortSpec("vn_vut", "Vũng Tàu / Cái Mép", "VN", 10.50, 107.03, "china_sea_seasonal_tropical", true, "vung tau cai mep thi vai phu my ba ria"),
    WorldPortSpec("vn_sgn", "TP. Hồ Chí Minh / Sài Gòn", "VN", 10.76, 106.73, "china_sea_seasonal_tropical", true, "sai gon saigon ho chi minh hcm cat lai hiep phuoc"),
    WorldPortSpec("vn_cth", "Cần Thơ / Mỹ Thới", "VN", 10.05, 105.78, "china_sea_seasonal_tropical", true, "can tho cai cui my thoi hau giang"),
    WorldPortSpec("th_lch", "Laem Chabang / Bangkok", "TH", 13.08, 100.88, "china_sea_seasonal_tropical", false, "bangkok sriracha koh sichang thailand"),
    WorldPortSpec("kh_kos", "Sihanoukville", "KH", 10.63, 103.50, "china_sea_seasonal_tropical", false, "kompong som cambodia"),
    WorldPortSpec("hk_hkg", "Hong Kong", "HK", 22.32, 114.15, "china_sea_seasonal_tropical", false, "hongkong kowloon lamma"),
    WorldPortSpec("ph_mnl", "Manila / Subic Bay", "PH", 14.59, 120.95, "china_sea_seasonal_tropical", false, "manila subic bataan philippines"),
    WorldPortSpec("tw_khh", "Kaohsiung (Cao Hùng)", "TW", 22.61, 120.28, "china_sea_seasonal_tropical", false, "kaohsiung taiwan cao hung"),

    // Equatorial / Permanent Tropical (SEA, Indonesia, Sri Lanka, East/West Africa, N. Brazil, Panama)
    WorldPortSpec("sg_sin", "Singapore", "SG", 1.26, 103.82, "permanent_tropical_global", false, "jurong pasir panjang pulau bukom"),
    WorldPortSpec("my_pkg", "Port Klang", "MY", 3.00, 101.39, "permanent_tropical_global", false, "klang kuala lumpur malaysia"),
    WorldPortSpec("my_tpp", "Tanjung Pelepas / Pasir Gudang", "MY", 1.36, 103.55, "permanent_tropical_global", false, "johor pasir gudang pelepas"),
    WorldPortSpec("my_btu", "Bintulu / Kuantan", "MY", 3.26, 113.07, "permanent_tropical_global", false, "bintulu sarawak sabah"),
    WorldPortSpec("id_jkt", "Jakarta (Tanjung Priok)", "ID", -6.10, 106.88, "permanent_tropical_global", false, "jakarta priok cigading merak"),
    WorldPortSpec("id_sub", "Surabaya (Tanjung Perak)", "ID", -7.20, 112.73, "permanent_tropical_global", false, "surabaya gresik"),
    WorldPortSpec("id_sri", "Samarinda / Muara Berau", "ID", -0.25, 117.60, "permanent_tropical_global", true, "samarinda kalimantan muara berau bunati taboneo"),
    WorldPortSpec("id_bpn", "Balikpapan / Adang Bay", "ID", -1.27, 116.81, "permanent_tropical_global", false, "balikpapan kalimantan tarakan"),
    WorldPortSpec("lk_cmb", "Colombo", "LK", 6.94, 79.84, "permanent_tropical_global", false, "sri lanka"),
    WorldPortSpec("pa_pty", "Panama Canal (Balboa / Cristobal)", "PA", 8.95, -79.57, "permanent_tropical_global", true, "balboa cristobal panama gatun"),
    WorldPortSpec("br_bel", "Belem / Itaqui (São Luís)", "BR", -1.45, -48.50, "permanent_tropical_global", true, "itaqui ponta da madeira vila do conde"),
    WorldPortSpec("ng_los", "Lagos (Apapa / Tin Can)", "NG", 6.44, 3.38, "permanent_tropical_global", false, "apapa nigeria"),
    WorldPortSpec("ke_mba", "Mombasa", "KE", -4.05, 39.67, "permanent_tropical_global", false, "kenya"),
    WorldPortSpec("tz_dar", "Dar es Salaam", "TZ", -6.82, 39.29, "permanent_tropical_global", false, "tanzania"),

    // Bay of Bengal Seasonal Tropical
    WorldPortSpec("mm_rgn", "Yangon (Thilawa)", "MM", 16.68, 96.26, "bay_of_bengal_seasonal_tropical", true, "rangoon thilawa myanmar"),
    WorldPortSpec("bd_cgp", "Chittagong (Chattogram)", "BD", 22.33, 91.80, "bay_of_bengal_seasonal_tropical", true, "chattogram kutubdia bangladesh"),
    WorldPortSpec("in_hal", "Haldia / Kolkata", "IN", 22.02, 88.06, "bay_of_bengal_seasonal_tropical", true, "kolkata calcutta sandheads"),
    WorldPortSpec("in_prt", "Paradip / Dhamra", "IN", 20.27, 86.67, "bay_of_bengal_seasonal_tropical", false, "paradip dhamra odisha"),
    WorldPortSpec("in_vtz", "Visakhapatnam / Gangavaram", "IN", 17.69, 83.28, "bay_of_bengal_seasonal_tropical", false, "vizag kakinada krishnapatnam"),
    WorldPortSpec("in_maa", "Chennai (Madras)", "IN", 13.10, 80.30, "bay_of_bengal_seasonal_tropical", false, "ennore karaikal"),

    // Arabian Sea, Persian Gulf & Red Sea Seasonal Tropical
    WorldPortSpec("in_bom", "Mumbai / JNPT (Nhava Sheva)", "IN", 18.95, 72.95, "arabian_sea_seasonal_tropical", false, "jnpt bombay mormugao"),
    WorldPortSpec("in_mun", "Mundra / Kandla", "IN", 22.74, 69.71, "arabian_sea_seasonal_tropical", false, "kandla deendayal pipavav hazira"),
    WorldPortSpec("pk_khi", "Karachi / Port Qasim", "PK", 24.84, 66.98, "arabian_sea_seasonal_tropical", false, "qasim pakistan"),
    WorldPortSpec("ae_jbl", "Jebel Ali / Fujairah", "AE", 25.01, 55.06, "arabian_sea_seasonal_tropical", false, "dubai fujairah abu dhabi khor fakkan"),
    WorldPortSpec("sa_dmm", "Dammam / Jubail", "SA", 26.50, 50.20, "arabian_sea_seasonal_tropical", false, "jubail ras tanura yanbu jeddah"),
    WorldPortSpec("om_soh", "Sohar / Salalah", "OM", 24.50, 56.63, "arabian_sea_seasonal_tropical", false, "oman muscat duqm"),
    WorldPortSpec("sa_jed", "Jeddah (Red Sea)", "SA", 21.48, 39.17, "arabian_sea_seasonal_tropical", false, "yanbu king abdullah red sea"),

    // South Indian Seasonal Tropical (West & East)
    WorldPortSpec("mg_tmm", "Toamasina", "MG", -18.15, 49.42, "south_indian_west_seasonal_tropical", false, "tamatave madagascar"),
    WorldPortSpec("mz_mpm", "Beira / Nacala", "MZ", -19.83, 34.83, "south_indian_west_seasonal_tropical", false, "mozambique"),
    WorldPortSpec("mu_plu", "Port Louis", "MU", -20.16, 57.50, "south_indian_east_seasonal_tropical", false, "mauritius"),
    WorldPortSpec("au_phe", "Port Hedland", "AU", -20.31, 118.58, "south_indian_east_seasonal_tropical", false, "hedland pilbara"),
    WorldPortSpec("au_dam", "Dampier / Cape Lambert", "AU", -20.66, 116.71, "south_indian_east_seasonal_tropical", false, "walcott broome"),

    // South Pacific & North Pacific Seasonal Tropical
    WorldPortSpec("au_tsv", "Townsville / Hay Point / Gladstone", "AU", -21.28, 149.30, "south_pacific_seasonal_tropical", false, "mackay cairns abbott point"),
    WorldPortSpec("fj_suv", "Suva / Noumea", "FJ", -18.13, 178.42, "south_pacific_seasonal_tropical", false, "fiji new caledonia"),
    WorldPortSpec("us_hnl", "Honolulu / Guam", "US", 21.30, -157.86, "north_pacific_west_seasonal_tropical", false, "hawaii guam saipan"),
    WorldPortSpec("mx_zlo", "Manzanillo / Lázaro Cárdenas", "MX", 19.05, -104.31, "north_pacific_east_seasonal_tropical", false, "mexico west coast"),

    // North Atlantic Seasonal Tropical (Gulf of Mexico & Caribbean)
    WorldPortSpec("us_hou", "Houston / Galveston", "US", 29.73, -95.26, "north_atlantic_seasonal_tropical", false, "texas corpus christi"),
    WorldPortSpec("us_msy", "New Orleans / Baton Rouge", "US", 29.92, -90.06, "north_atlantic_seasonal_tropical", true, "mississippi louisiana mobile"),
    WorldPortSpec("us_tpa", "Tampa", "US", 27.93, -82.44, "north_atlantic_seasonal_tropical", false, "florida"),
    WorldPortSpec("cu_hav", "Havana / Kingston", "CU", 23.14, -82.34, "north_atlantic_seasonal_tropical", false, "cuba caribbean santo domingo"),

    // Permanent Summer Zone (China, S. Japan, E. Australia, South Africa, S. Brazil, Argentina, US West)
    WorldPortSpec("cn_can", "Guangzhou / Nansha / Fangcheng", "CN", 22.75, 113.65, "permanent_summer_zone", true, "shekou yantian dongguan fangcheng qinzhou zhanjiang"),
    WorldPortSpec("cn_xmn", "Xiamen (Hạ Môn) / Fuzhou", "CN", 24.48, 118.08, "permanent_summer_zone", false, "fujian quanzhou"),
    WorldPortSpec("cn_ngb", "Ningbo / Zhoushan", "CN", 29.93, 121.85, "permanent_summer_zone", false, "beilun majishan"),
    WorldPortSpec("cn_sha", "Shanghai / Yangtze River", "CN", 31.35, 121.62, "permanent_summer_zone", true, "baoshan taicang zhangjiagang jiangyin"),
    WorldPortSpec("cn_tao", "Qingdao / Rizhao", "CN", 36.07, 120.38, "permanent_summer_zone", false, "dongjiakou lanshan"),
    WorldPortSpec("cn_tsn", "Tianjin / Caofeidian", "CN", 38.98, 117.75, "permanent_summer_zone", false, "xingang jingtang huanghua"),
    WorldPortSpec("cn_dlc", "Dalian / Bayuquan", "CN", 38.93, 121.65, "permanent_summer_zone", false, "jinzhou"),
    WorldPortSpec("tw_txg", "Taichung / Keelung", "TW", 24.28, 120.51, "permanent_summer_zone", false, "taipei taiwan"),
    WorldPortSpec("jp_tyo", "Tokyo / Yokohama / Chiba", "JP", 35.45, 139.65, "permanent_summer_zone", false, "kashima kawasaki kisarazu"),
    WorldPortSpec("jp_osa", "Osaka / Kobe / Nagoya", "JP", 34.67, 135.25, "permanent_summer_zone", false, "mizushima fukuyama toba"),
    WorldPortSpec("au_bne", "Brisbane", "AU", -27.38, 153.17, "permanent_summer_zone", false, "queensland"),
    WorldPortSpec("au_ntl", "Newcastle / Sydney / Port Kembla", "AU", -32.92, 151.78, "permanent_summer_zone", false, "botany kembla nsw"),
    WorldPortSpec("au_fre", "Fremantle / Kwinana / Geraldton", "AU", -32.05, 115.74, "permanent_summer_zone", false, "bunbury kwinana perth"),
    WorldPortSpec("za_dur", "Durban / Richards Bay", "ZA", -29.87, 31.03, "permanent_summer_zone", false, "south africa richards bay"),
    WorldPortSpec("br_ssz", "Santos / Paranaguá", "BR", -23.95, -46.30, "permanent_summer_zone", false, "tubarao vitoria rio itaguai sepitiba"),
    WorldPortSpec("ar_bue", "Buenos Aires / San Lorenzo", "AR", -34.60, -58.37, "permanent_summer_zone", true, "rosario upriver parana montevideo"),
    WorldPortSpec("cl_vap", "Valparaíso / San Antonio", "CL", -33.03, -71.63, "permanent_summer_zone", false, "chile mejillones"),
    WorldPortSpec("us_lax", "Los Angeles / Long Beach", "US", 33.74, -118.27, "permanent_summer_zone", false, "oakland san francisco"),
    WorldPortSpec("us_sea", "Seattle / Tacoma / Portland", "US", 47.60, -122.34, "permanent_summer_zone", false, "kalama longview puget sound columbia river"),
    WorldPortSpec("eg_suz", "Suez / Port Said", "EG", 29.96, 32.56, "permanent_summer_zone", false, "ain sokhna"),

    // Sea of Japan (Winter Seasonal Area <=100m, Summer >100m)
    WorldPortSpec("kr_pus", "Busan / Ulsan / Pohang", "KR", 35.10, 129.04, "sea_of_japan_winter_area", false, "korea gwangyang yeosu"),
    WorldPortSpec("kr_kpo", "Donghae / Samcheok", "KR", 37.50, 129.13, "sea_of_japan_winter_area", false, "korea east coast"),
    WorldPortSpec("jp_kij", "Niigata / Akita", "JP", 37.94, 139.06, "sea_of_japan_winter_area", false, "toyama west japan"),
    WorldPortSpec("ru_vvo", "Vladivostok / Nakhodka", "RU", 43.11, 131.88, "sea_of_japan_winter_area", false, "vostochny posyet"),

    // North Pacific Winter Seasonal Zone
    WorldPortSpec("jp_mur", "Muroran / Tomakomai (Hokkaido)", "JP", 42.32, 140.98, "north_pacific_winter_seasonal", false, "hokkaido kushiro"),
    WorldPortSpec("ru_van", "Vanino / Sakhalin (Prigorodnoye)", "RU", 49.09, 140.27, "north_pacific_winter_seasonal", false, "de kastri sakhalin"),
    WorldPortSpec("ca_yvr", "Vancouver / Prince Rupert", "CA", 49.29, -123.11, "north_pacific_winter_seasonal", false, "new westminster canada"),

    // Mediterranean & Black Sea
    WorldPortSpec("es_bcn", "Barcelona / Valencia / Algeciras", "ES", 41.35, 2.17, "mediterranean_black_sea", false, "tarragona gibraltar"),
    WorldPortSpec("it_goa", "Genoa / Ravenna / Trieste", "IT", 44.41, 8.91, "mediterranean_black_sea", false, "livorno italy"),
    WorldPortSpec("gr_pir", "Piraeus (Athens)", "GR", 37.94, 23.64, "mediterranean_black_sea", false, "thessaloniki greece"),
    WorldPortSpec("tr_ist", "Istanbul / Izmir / Iskenderun", "TR", 41.01, 28.98, "mediterranean_black_sea", false, "tudla marmara turkey"),
    WorldPortSpec("eg_aly", "Alexandria / Damietta", "EG", 31.20, 29.88, "mediterranean_black_sea", false, "dekheila egypt"),
    WorldPortSpec("ro_cnd", "Constanța (Constanta) / Varna", "RO", 44.16, 28.65, "mediterranean_black_sea", false, "burgas romania bulgaria"),
    WorldPortSpec("ua_ods", "Odessa / Chornomorsk", "UA", 46.49, 30.75, "mediterranean_black_sea", false, "pivdennyi ukraine"),
    WorldPortSpec("ru_nvs", "Novorossiysk / Taman / Tuapse", "RU", 44.72, 37.78, "mediterranean_black_sea", false, "kavkaz black sea"),

    // Baltic & North Sea
    WorldPortSpec("nl_rtm", "Rotterdam / Amsterdam", "NL", 51.92, 4.48, "baltic_north_sea", false, "europoort ijmuiden"),
    WorldPortSpec("be_anr", "Antwerp / Zeebrugge", "BE", 51.24, 4.40, "baltic_north_sea", true, "ghent belgium"),
    WorldPortSpec("de_ham", "Hamburg / Bremen / Bremerhaven", "DE", 53.54, 9.97, "baltic_north_sea", true, "wilhelmshaven elbe"),
    WorldPortSpec("gb_imm", "Immingham / London / Teesport", "GB", 53.63, -0.19, "baltic_north_sea", false, "tilbury hull"),
    WorldPortSpec("pl_gdn", "Gdańsk / Gdynia / Szczecin", "PL", 54.40, 18.67, "baltic_north_sea", false, "poland"),
    WorldPortSpec("lv_rix", "Riga / Klaipėda / Tallinn", "LV", 56.96, 24.09, "baltic_north_sea", false, "muuga baltic states"),
    WorldPortSpec("ru_led", "St. Petersburg / Ust-Luga", "RU", 59.89, 30.22, "baltic_north_sea", false, "primorsk vysotsk"),
    WorldPortSpec("se_sto", "Stockholm / Gothenburg", "SE", 59.33, 18.08, "baltic_north_sea", false, "lulea sweden"),

    // North Atlantic Winter I / II / US East Coast
    WorldPortSpec("no_bgo", "Bergen / Narvik", "NO", 68.43, 17.42, "north_atlantic_winter_i", false, "norway murmansk reykjavik"),
    WorldPortSpec("is_rey", "Reykjavík", "IS", 64.15, -21.94, "north_atlantic_winter_i", false, "iceland"),
    WorldPortSpec("ca_yyt", "St. John's", "CA", 47.56, -52.71, "north_atlantic_winter_i", false, "newfoundland"),
    WorldPortSpec("gb_liv", "Liverpool / Dublin / Le Havre", "GB", 53.43, -3.00, "north_atlantic_winter_ii", false, "milford haven france"),
    WorldPortSpec("es_bio", "Bilbao / Gijón", "ES", 43.34, -3.04, "north_atlantic_winter_ii", false, "spain biscay"),
    WorldPortSpec("ca_hal", "Halifax", "CA", 44.65, -63.57, "north_atlantic_winter_ii", false, "nova scotia"),
    WorldPortSpec("us_nyc", "New York / Philadelphia", "US", 40.67, -74.04, "north_atlantic_nw_area", false, "newark delaware"),
    WorldPortSpec("us_orf", "Norfolk / Baltimore", "US", 36.85, -76.30, "north_atlantic_nw_area", false, "newport news virginia"),

    // Southern Winter Seasonal Zone
    WorldPortSpec("au_mel", "Melbourne / Geelong", "AU", -37.83, 144.92, "southern_winter_seasonal", false, "portland victoria"),
    WorldPortSpec("au_adl", "Adelaide / Port Pirie", "AU", -34.81, 138.49, "southern_winter_seasonal", false, "port lincoln whyalla"),
    WorldPortSpec("au_alb", "Albany / Esperance", "AU", -35.03, 117.89, "southern_winter_seasonal", false, "wa south"),
    WorldPortSpec("nz_akl", "Auckland / Tauranga / Lyttelton", "NZ", -36.84, 174.77, "southern_winter_seasonal", false, "new zealand bluff napier"),
    WorldPortSpec("za_cpt", "Cape Town / Saldanha Bay", "ZA", -33.91, 18.43, "southern_winter_seasonal", false, "saldanha south africa"),
    WorldPortSpec("ar_bhi", "Bahía Blanca / Necochea", "AR", -38.79, -62.27, "southern_winter_seasonal", false, "quequen argentina"),
    WorldPortSpec("cl_cnl", "Coronel / Talcahuano", "CL", -37.03, -73.15, "southern_winter_seasonal", false, "lirquen san vicente chile")
  )

  fun searchPorts(query: String, limit: Int = 12): List<WorldPortSpec> {
    val clean = normalizeSearchText(query)
    if (clean.isBlank()) return worldPorts.take(limit)
    val tokens = clean.split(" ").filter { it.isNotBlank() }
    return worldPorts
      .mapNotNull { port ->
        val haystack = normalizeSearchText("${port.name} ${port.countryCode} ${port.aliases}")
        val matchedAll = tokens.all { token -> haystack.contains(token) }
        if (!matchedAll) {
          null
        } else {
          val score = when {
            normalizeSearchText(port.name).startsWith(clean) -> 0
            normalizeSearchText(port.name).contains(clean) -> 1
            else -> 2
          }
          score to port
        }
      }
      .sortedWith(compareBy<Pair<Int, WorldPortSpec>> { it.first }.thenBy { it.second.name })
      .take(limit)
      .map { it.second }
  }

  /**
   * Parses a single latitude or longitude value:
   * - Decimal degrees: "20.86", "-33.86", "20.86N", "106.68 E"
   * - Degrees + Decimal minutes: "20°51.6'", "20 51.6", "20d51.6m"
   * - Degrees + Minutes + Seconds: "20°51'36\""
   * Returns (unsignedOrSignedValue, detectedHemisphereChar)
   */
  fun parseCoordinateComponent(
    raw: String,
    isLatitude: Boolean
  ): Double? {
    val trimmed = raw.trim().uppercase()
    if (trimmed.isEmpty()) return null

    val explicitSign = when {
      trimmed.contains('S') || trimmed.contains('W') || trimmed.startsWith("-") -> -1
      trimmed.contains('N') || trimmed.contains('E') || trimmed.startsWith("+") -> 1
      else -> 0
    }

    val cleanedNums = Regex("""\d+(?:[.,]\d+)?""")
      .findAll(trimmed)
      .mapNotNull { it.value.replace(',', '.').toDoubleOrNull() }
      .toList()

    if (cleanedNums.isEmpty() || cleanedNums.size > 3) return null

    val magnitude = when (cleanedNums.size) {
      1 -> cleanedNums[0]
      2 -> {
        if (cleanedNums[1] >= 60.0) return null
        cleanedNums[0] + cleanedNums[1] / 60.0
      }
      else -> {
        if (cleanedNums[1] >= 60.0 || cleanedNums[2] >= 60.0) return null
        cleanedNums[0] + cleanedNums[1] / 60.0 + cleanedNums[2] / 3600.0
      }
    }

    val limit = if (isLatitude) 90.0 else 180.0
    if (magnitude > limit) return null

    return if (explicitSign < 0) -magnitude else magnitude
  }

  /**
   * Attempts to parse a full coordinate pair string such as:
   * "20°51.6'N 106°40.8'E", "10.76, 106.73", "-33.86 151.20"
   */
  fun parseCoordinatePair(raw: String): Pair<Double, Double>? {
    val clean = raw.trim()
    if (clean.isEmpty()) return null

    // Try explicit comma or semicolon split first
    val byDelim = clean.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }
    if (byDelim.size == 2) {
      val lat = parseCoordinateComponent(byDelim[0], isLatitude = true)
      val lon = parseCoordinateComponent(byDelim[1], isLatitude = false)
      if (lat != null && lon != null) return lat to lon
    }

    // Try splitting by N/S hemisphere marker in the middle
    val nsMatch = Regex("""^(.+?[NSns°'"\d])\s+(.+)$""").find(clean)
    val nsExplicit = Regex("""^(.+?[NSns])[\s,;]+(.+[EWew])$""").find(clean)
    if (nsExplicit != null) {
      val lat = parseCoordinateComponent(nsExplicit.groupValues[1], isLatitude = true)
      val lon = parseCoordinateComponent(nsExplicit.groupValues[2], isLatitude = false)
      if (lat != null && lon != null) return lat to lon
    }

    // Fallback whitespace split (for simple "10.76 106.73")
    val bySpace = clean.split(Regex("""\s+""")).filter { it.isNotEmpty() }
    if (bySpace.size == 2) {
      val lat = parseCoordinateComponent(bySpace[0], isLatitude = true)
      val lon = parseCoordinateComponent(bySpace[1], isLatitude = false)
      if (lat != null && lon != null) return lat to lon
    } else if (nsMatch != null && bySpace.size >= 4) {
      // Half tokens heuristic
      val half = bySpace.size / 2
      val firstHalf = bySpace.take(half).joinToString(" ")
      val secondHalf = bySpace.drop(half).joinToString(" ")
      val lat = parseCoordinateComponent(firstHalf, isLatitude = true)
      val lon = parseCoordinateComponent(secondHalf, isLatitude = false)
      if (lat != null && lon != null) return lat to lon
    }
    return null
  }

  fun resolveByPort(
    port: WorldPortSpec,
    month: Int,
    day: Int,
    isShipOver100m: Boolean
  ): LoadLineLookupResult {
    val zone = findZoneById(port.zoneId)
    val activeMark = zone.resolveMark(month, day, isShipOver100m)
    val noteVi = buildPortNoteVi(port, zone, activeMark, month, day, isShipOver100m)
    val noteEn = buildPortNoteEn(port, zone, activeMark, month, day, isShipOver100m)
    return LoadLineLookupResult(
      lat = port.lat,
      lon = port.lon,
      matchedPort = port,
      zone = zone,
      activeMark = activeMark,
      boundaryNoteVi = noteVi,
      boundaryNoteEn = noteEn
    )
  }

  fun resolveByCoordinates(
    lat: Double,
    lon: Double,
    month: Int,
    day: Int,
    isShipOver100m: Boolean
  ): LoadLineLookupResult {
    val clampedLat = lat.coerceIn(-90.0, 90.0)
    val normLon = normalizeLongitude(lon)
    val (zoneId, reasonVi, reasonEn) = classifyCoordinatesIcLL(clampedLat, normLon)
    val zone = findZoneById(zoneId)
    val activeMark = zone.resolveMark(month, day, isShipOver100m)
    val scheduleTextVi = formatScheduleNoteVi(zone, activeMark, month, day, isShipOver100m)
    val scheduleTextEn = formatScheduleNoteEn(zone, activeMark, month, day, isShipOver100m)

    return LoadLineLookupResult(
      lat = clampedLat,
      lon = normLon,
      matchedPort = null,
      zone = zone,
      activeMark = activeMark,
      boundaryNoteVi = "$reasonVi • $scheduleTextVi",
      boundaryNoteEn = "$reasonEn • $scheduleTextEn"
    )
  }

  /**
   * Projects (lat, lon) onto normalized [0..1] x [0..1] coordinates matching
   * `img_world_loadline_chart.png` (Pacific-centered Mercator wrapping at ~154.7°E).
   */
  fun latLonToChartNormalized(lat: Double, lon: Double): Pair<Float, Float> {
    val normLon = normalizeLongitude(lon)
    // Chart left border is ~154.7°E, spanning 360° eastward back to 154.7°E.
    // Plot area inside the white paper margin: X in [0.038, 0.962]
    val shiftedLon = ((normLon - 154.7) % 360.0 + 360.0) % 360.0
    val xFrac = 0.038 + (shiftedLon / 360.0) * (0.962 - 0.038)

    // Mercator Y centered at Equator (~0.459 from top), clamped inside [74°S .. 76°N]
    val clampedLat = lat.coerceIn(-70.0, 75.0)
    val latRad = clampedLat * PI / 180.0
    val mercY = ln(tan(PI / 4.0 + latRad / 2.0))
    val yFrac = (0.459 - mercY * 0.206).coerceIn(0.075, 0.830)

    return Pair(xFrac.toFloat(), yFrac.toFloat())
  }

  fun formatCoordPair(lat: Double, lon: Double): String {
    val latDir = if (lat >= 0.0) "N" else "S"
    val lonDir = if (lon >= 0.0) "E" else "W"
    return "%.2f°%s, %.2f°%s".format(abs(lat), latDir, abs(lon), lonDir)
  }

  /**
   * Classifies any (lat, lon) according to ICLL 1966 / 1988 Annex II boundaries.
   */
  private fun classifyCoordinatesIcLL(lat: Double, lon: Double): Triple<String, String, String> {
    // 1. Baltic Sea & North Sea (Regulation 50)
    if ((lat in 53.5..66.0 && lon in 9.5..30.5) ||
      (lat in 51.0..61.0 && lon in -4.0..9.5)
    ) {
      return Triple(
        "baltic_north_sea",
        "Nằm trong vùng Biển Baltic / Biển Bắc",
        "Located in Baltic / North Sea Winter Seasonal Area"
      )
    }

    // 2. Mediterranean Sea & Black Sea (Regulation 51)
    if ((lat in 40.2..47.5 && lon in 27.0..42.0) || // Black Sea & Marmara
      (lat in 35.0..44.5 && lon in -5.35..12.0) || // West Med
      (lat in 30.2..45.8 && lon in 12.0..36.5)     // Central/East Med
    ) {
      return Triple(
        "mediterranean_black_sea",
        "Nằm trong vùng Địa Trung Hải / Biển Đen",
        "Located in Mediterranean / Black Sea Seasonal Area"
      )
    }

    // 3. Sea of Japan (35°N–50°N between Korea and Japan west coast, Reg. 52)
    if (lat in 34.4..46.0 && lon in 127.0..140.4) {
      val isEastOfHonshuPacific = lat < 40.5 && lon > 136.5 + (lat - 35.0) * 0.75
      if (!isEastOfHonshuPacific) {
        return Triple(
          "sea_of_japan_winter_area",
          "Nằm trong vùng Biển Nhật Bản / Bán đảo Triều Tiên",
          "Located in Sea of Japan Winter Seasonal Area"
        )
      }
    }

    // 4. North Atlantic Winter Zones (Reg. 46 & Reg. 52)
    if (lon in -78.0..45.0 && lat > 35.9) {
      // US East Coast Winter Seasonal Area (35°55'N - 45°N, west of 68°W)
      if (lat in 35.9..45.0 && lon in -78.0..-68.0) {
        return Triple(
          "north_atlantic_nw_area",
          "Nằm trong vùng Đông Bắc Mỹ (Tây Bắc ĐTD)",
          "Located in North Atlantic Winter Seasonal Area (US East Coast)"
        )
      }
      // Zone I boundary: ~45°N in mid-North Atlantic, rising to 51°N near UK & ~60°N Norway
      val zoneISouthBound = when {
        lon < -15.0 -> 45.0
        lon < 0.0 -> 45.0 + (lon + 15.0) / 15.0 * 9.0
        else -> 61.0 // North of 61°N Norwegian Sea / Barents Sea
      }
      if (lat >= zoneISouthBound) {
        return Triple(
          "north_atlantic_winter_i",
          "Nằm phía Bắc ranh giới Bắc Đại Tây Dương Zone I",
          "North of North Atlantic Winter Seasonal Zone I boundary"
        )
      }
      if (lat >= 36.0 && lon in -75.0..-1.0) {
        return Triple(
          "north_atlantic_winter_ii",
          "Nằm trong vùng Bắc Đại Tây Dương Zone II (36°N – Zone I)",
          "Located in North Atlantic Winter Seasonal Zone II"
        )
      }
    }

    // 5. North Pacific Winter Seasonal Zone (Reg. 46(2))
    if ((lon in 135.0..180.0 || lon in -180.0..-115.0) && lat >= 35.0) {
      val effectiveBound = if (lon in -150.0..-115.0) {
        35.0 + ((lon + 150.0) / 25.0).coerceIn(0.0, 1.0) * 13.5
      } else {
        35.0
      }
      if (lat >= effectiveBound) {
        return Triple(
          "north_pacific_winter_seasonal",
          "Nằm trong vùng Bắc Thái Bình Dương Mùa Đông",
          "Located in North Pacific Winter Seasonal Zone"
        )
      }
    }

    // 6. North Atlantic Seasonal Tropical Area (Gulf of Mexico & Caribbean, Reg. 49(1))
    if ((lon in -98.0..-80.0 && lat in 18.0..31.0) ||
      (lon in -89.0..-35.0 && lat in 12.0..25.5) ||
      (lon in -35.0..-15.0 && lat in 12.0..20.0)
    ) {
      return Triple(
        "north_atlantic_seasonal_tropical",
        "Nằm trong vùng Nhiệt đới theo mùa Bắc ĐTD / Vịnh Mexico",
        "Located in North Atlantic / Gulf of Mexico Seasonal Tropical Area"
      )
    }

    // 7. China Sea Seasonal Tropical Area (Reg. 49(4))
    if (lon in 99.0..123.5 && lat in 10.0..25.2) {
      val northLimit = when {
        lon < 109.0 -> 22.0 // Vietnam / Gulf of Tonkin
        lon < 115.0 -> 22.7 // Hong Kong / Pearl River delta entrance
        else -> 25.2 // Taiwan Strait / N. Luzon
      }
      if (lat <= northLimit) {
        return Triple(
          "china_sea_seasonal_tropical",
          "Nằm trong vùng Biển Đông & Biển Hoa Nam (China Sea Seasonal Tropical)",
          "Located in China Sea Seasonal Tropical Area"
        )
      }
    }

    // 8. Bay of Bengal Seasonal Tropical Area (Reg. 49(3))
    if (lon in 78.0..99.0 && lat <= 23.5) {
      val southLine = 8.0 + ((lon - 82.0) / 16.0).coerceIn(0.0, 1.0) * 2.0
      if (lat >= southLine) {
        return Triple(
          "bay_of_bengal_seasonal_tropical",
          "Nằm trong vùng Vịnh Bengal (Bay of Bengal Seasonal Tropical)",
          "Located in Bay of Bengal Seasonal Tropical Area"
        )
      }
    }

    // 9. Arabian Sea, Red Sea & Persian Gulf Seasonal Tropical Area (Reg. 49(2))
    if (lon in 32.0..78.0 && lat <= 31.0) {
      val southLine = when {
        lon < 45.0 -> 10.5 // Red Sea / Gulf of Aden entrance
        else -> 10.5 - ((lon - 45.0) / 32.0).coerceIn(0.0, 1.0) * 2.5
      }
      if (lat >= southLine) {
        return Triple(
          "arabian_sea_seasonal_tropical",
          "Nằm trong vùng Biển Ả Rập / Vịnh Ba Tư / Biển Đỏ",
          "Located in Arabian Sea / Persian Gulf / Red Sea Seasonal Tropical Area"
        )
      }
    }

    // 10. North Pacific Seasonal Tropical Areas (West & East, Reg. 49(5))
    if ((lon in 140.0..180.0 || lon in -180.0..-130.0) && lat in 13.0..25.0) {
      return Triple(
        "north_pacific_west_seasonal_tropical",
        "Nằm trong vùng Bắc Thái Bình Dương Tây (13°N–25°N)",
        "Located in North Pacific Seasonal Tropical Area (West)"
      )
    }
    if (lon in -130.0..-84.0 && lat in 10.0..23.5) {
      return Triple(
        "north_pacific_east_seasonal_tropical",
        "Nằm trong vùng Bắc Thái Bình Dương Đông (130°W – Tây Châu Mỹ)",
        "Located in North Pacific Seasonal Tropical Area (East)"
      )
    }

    // 11. South Indian Ocean Seasonal Tropical Areas (West & East, Reg. 49(6))
    if (lon in 32.0..51.5 && lat in -20.0..-10.0) {
      return Triple(
        "south_indian_west_seasonal_tropical",
        "Nằm trong vùng Nam Ấn Độ Dương Tây (10°S–20°S)",
        "Located in South Indian Ocean Seasonal Tropical Area (West)"
      )
    }
    if (lon in 51.5..124.0 && lat in -21.5..-10.0) {
      return Triple(
        "south_indian_east_seasonal_tropical",
        "Nằm trong vùng Nam Ấn Độ Dương Đông (51°30'E – Tây Úc)",
        "Located in South Indian Ocean Seasonal Tropical Area (East)"
      )
    }

    // 12. South Pacific Seasonal Tropical Area (Reg. 49(7))
    if ((lon in 141.0..180.0 || lon in -180.0..-120.0) && lat in -24.0..-10.5) {
      return Triple(
        "south_pacific_seasonal_tropical",
        "Nằm trong vùng Nam Thái Bình Dương (Đông Bắc Úc – Quần đảo Pacific)",
        "Located in South Pacific Seasonal Tropical Area"
      )
    }

    // 13. Permanent Tropical Belt (Equatorial belt across all oceans, Reg. 48)
    val tropicalNorth = when {
      lon in 38.0..99.0 -> 8.5
      lon in 99.0..140.0 -> 10.0
      lon in 140.0..180.0 || lon in -180.0..-130.0 -> 13.0
      lon in -130.0..-77.0 -> 10.0
      else -> 12.0 // Atlantic
    }
    val tropicalSouth = when {
      lon in -60.0..15.0 -> -23.0 // South Atlantic Tropic of Capricorn (Rio ~22.9°S)
      lon in -82.0..-60.0 -> -10.5 // Peru / Ecuador
      lon in 15.0..141.0 -> -10.5  // Africa / Indonesia / Arafura
      else -> -11.0                // Pacific
    }
    if (lat in tropicalSouth..tropicalNorth) {
      return Triple(
        "permanent_tropical_global",
        "Nằm trong vành đai Nhiệt Đới Quanh Năm (Tropical Zone)",
        "Located inside the Permanent Tropical Zone"
      )
    }

    // 14. Southern Winter Seasonal Zone (Reg. 47)
    val southernWinterNorthBound = when {
      lon in 15.0..40.0 -> -33.8    // Cape Town / Cape Agulhas
      lon in 40.0..118.0 -> -34.0   // Southern Indian Ocean
      lon in 118.0..149.0 -> -34.5  // South Australia (Adelaide -34.8°S, Melbourne -37.8°S)
      lon in 149.0..180.0 || lon in -180.0..-160.0 -> -35.5 // South of Sydney (-33.8°S), covers NZ (-36.8°S)
      lon in -76.0..-66.0 -> -33.5  // Chile south of Valparaiso
      else -> -36.0                 // South Atlantic & Pacific (~34°S-36°S; Buenos Aires -34.6°S stays Summer)
    }
    if (lat <= southernWinterNorthBound) {
      return Triple(
        "southern_winter_seasonal",
        "Nằm phía Nam ranh giới Mùa Đông Phương Nam (Southern Winter)",
        "South of the Southern Winter Seasonal Zone boundary"
      )
    }

    // 15. Permanent Summer Zone (all remaining mid-latitude waters, Reg. 46/48)
    return Triple(
      "permanent_summer_zone",
      "Nằm trong Vùng Mùa Hè Quanh Năm (Summer Zone)",
      "Located in the Permanent Summer Zone"
    )
  }

  private fun findZoneById(zoneId: String): LoadLineZoneSpec {
    return LoadLineCatalog.allZones.firstOrNull { it.id == zoneId }
      ?: LoadLineCatalog.allZones.first { it.id == "permanent_summer_zone" }
  }

  private fun normalizeLongitude(lon: Double): Double {
    var v = lon % 360.0
    if (v > 180.0) v -= 360.0
    if (v < -180.0) v += 360.0
    return v
  }

  private fun normalizeSearchText(raw: String): String {
    val decomposed = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
    return decomposed
      .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
      .replace('đ', 'd')
      .replace(Regex("[^a-z0-9\\s]"), " ")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  private fun formatScheduleNoteVi(
    zone: LoadLineZoneSpec,
    mark: LoadLineMarkCode,
    month: Int,
    day: Int,
    isShipOver100m: Boolean
  ): String {
    val loa = if (isShipOver100m) "tàu > 100 m" else "tàu ≤ 100 m"
    return "Ngày %02d/%02d ($loa): áp dụng ${mark.maxLoadZoneName} (${mark.code})".format(day, month)
  }

  private fun formatScheduleNoteEn(
    zone: LoadLineZoneSpec,
    mark: LoadLineMarkCode,
    month: Int,
    day: Int,
    isShipOver100m: Boolean
  ): String {
    val loa = if (isShipOver100m) "LOA > 100 m" else "LOA ≤ 100 m"
    return "Date %02d/%02d ($loa): active mark ${mark.maxLoadZoneName} (${mark.code})".format(day, month)
  }

  private fun buildPortNoteVi(
    port: WorldPortSpec,
    zone: LoadLineZoneSpec,
    mark: LoadLineMarkCode,
    month: Int,
    day: Int,
    isShipOver100m: Boolean
  ): String {
    val base = "${port.name} [${port.countryCode}] • ${formatCoordPair(port.lat, port.lon)} • ${formatScheduleNoteVi(zone, mark, month, day, isShipOver100m)}"
    return if (port.isFreshOrRiverPort) {
      val freshHint = if (mark == LoadLineMarkCode.T) "TF" else "F"
      "$base • Cảng sông/nước lợ (có thể xét vạch $freshHint theo tỷ trọng thực tế)"
    } else {
      base
    }
  }

  private fun buildPortNoteEn(
    port: WorldPortSpec,
    zone: LoadLineZoneSpec,
    mark: LoadLineMarkCode,
    month: Int,
    day: Int,
    isShipOver100m: Boolean
  ): String {
    val base = "${port.name} [${port.countryCode}] • ${formatCoordPair(port.lat, port.lon)} • ${formatScheduleNoteEn(zone, mark, month, day, isShipOver100m)}"
    return if (port.isFreshOrRiverPort) {
      val freshHint = if (mark == LoadLineMarkCode.T) "TF" else "F"
      "$base • River/brackish port ($freshHint allowance applies in fresh water)"
    } else {
      base
    }
  }
}
