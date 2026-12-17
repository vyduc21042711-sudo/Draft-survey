package com.example.domain

enum class LoadLineMarkCode(
  val code: String,
  val maxLoadZoneName: String,
  val labelVi: String,
  val labelEn: String,
  val summaryVi: String,
  val summaryEn: String
) {
  TF(
    code = "TF",
    maxLoadZoneName = "TROPICAL FRESH",
    labelVi = "Nhiệt đới nước ngọt (TF)",
    labelEn = "Tropical Fresh (TF)",
    summaryVi = "Mớn nước tối đa ở cảng nước ngọt thuộc vùng Nhiệt đới (T + FWA).",
    summaryEn = "Max draft in fresh water inside a Tropical zone (T + FWA)."
  ),
  F(
    code = "F",
    maxLoadZoneName = "FRESH",
    labelVi = "Nước ngọt (F)",
    labelEn = "Fresh Water (F)",
    summaryVi = "Mớn nước tối đa ở cảng nước ngọt thuộc vùng Mùa hè (S + FWA).",
    summaryEn = "Max draft in fresh water inside a Summer zone (S + FWA)."
  ),
  T(
    code = "T",
    maxLoadZoneName = "TROPICAL",
    labelVi = "Nhiệt đới (T)",
    labelEn = "Tropical (T)",
    summaryVi = "Mớn nước vùng Nhiệt đới (cao hơn mớn Hè S khoảng 1/48 mớn hè).",
    summaryEn = "Tropical load line (higher than Summer draft by 1/48 of Summer draft)."
  ),
  S(
    code = "S",
    maxLoadZoneName = "SUMMER",
    labelVi = "Mùa hè (S)",
    labelEn = "Summer (S)",
    summaryVi = "Mớn nước chuẩn (đi ngang tâm vòng tròn Plimsoll).",
    summaryEn = "Basic Summer load line (aligned with the center of the Plimsoll ring)."
  ),
  W(
    code = "W",
    maxLoadZoneName = "WINTER",
    labelVi = "Mùa đông (W)",
    labelEn = "Winter (W)",
    summaryVi = "Mớn nước vùng Mùa đông (thấp hơn mớn Hè S khoảng 1/48 mớn hè).",
    summaryEn = "Winter load line (lower than Summer draft by 1/48 of Summer draft)."
  ),
  WNA(
    code = "WNA",
    maxLoadZoneName = "WINTER NORTH ATLANTIC",
    labelVi = "Mùa đông Bắc ĐTD (WNA)",
    labelEn = "Winter North Atlantic (WNA)",
    summaryVi = "Áp dụng cho tàu chiều dài ≤ 100 m tại Bắc Đại Tây Dương mùa đông (thấp hơn W 50 mm).",
    summaryEn = "Applies to ships ≤ 100 m in North Atlantic winter zones (50 mm below W)."
  )
}

enum class LoadLineZoneCategory(
  val titleVi: String,
  val titleEn: String
) {
  PERMANENT_TROPICAL("Nhiệt đới quanh năm", "Tropical Zone"),
  SEASONAL_TROPICAL("Nhiệt đới theo mùa", "Seasonal Tropical Area"),
  PERMANENT_SUMMER("Mùa hè quanh năm", "Summer Zone"),
  WINTER_SEASONAL("Mùa đông theo mùa", "Winter Seasonal Zone/Area")
}

data class MonthDayRange(
  val startMonth: Int,
  val startDay: Int,
  val endMonth: Int,
  val endDay: Int
) {
  fun contains(month: Int, day: Int): Boolean {
    val value = month * 100 + day
    val start = startMonth * 100 + startDay
    val end = endMonth * 100 + endDay
    return if (start <= end) {
      value in start..end
    } else {
      value >= start || value <= end
    }
  }
}

data class LoadLineZoneSpec(
  val id: String,
  val titleVi: String,
  val titleEn: String,
  val regionVi: String,
  val regionEn: String,
  val category: LoadLineZoneCategory,
  val coordinatesSummary: String,
  val scheduleOver100mVi: String,
  val scheduleOver100mEn: String,
  val scheduleUnderOrEqual100mVi: String,
  val scheduleUnderOrEqual100mEn: String,
  val primaryMarkOver100m: LoadLineMarkCode,
  val fallbackMarkOver100m: LoadLineMarkCode,
  val primaryRangesOver100m: List<MonthDayRange>,
  val primaryMarkUnder100m: LoadLineMarkCode = primaryMarkOver100m,
  val fallbackMarkUnder100m: LoadLineMarkCode = fallbackMarkOver100m,
  val primaryRangesUnder100m: List<MonthDayRange> = primaryRangesOver100m,
  val searchKeywords: String
) {
  fun resolveMark(month: Int, day: Int, isShipOver100m: Boolean): LoadLineMarkCode {
    val ranges = if (isShipOver100m) primaryRangesOver100m else primaryRangesUnder100m
    val primary = if (isShipOver100m) primaryMarkOver100m else primaryMarkUnder100m
    val fallback = if (isShipOver100m) fallbackMarkOver100m else fallbackMarkUnder100m
    return if (ranges.isEmpty() || ranges.any { it.contains(month, day) }) {
      primary
    } else {
      fallback
    }
  }
}

object LoadLineCatalog {

  val allZones: List<LoadLineZoneSpec> = listOf(
    LoadLineZoneSpec(
      id = "china_sea_seasonal_tropical",
      titleVi = "Biển Đông & Biển Hoa Nam (China Sea Seasonal Tropical Area)",
      titleEn = "China Sea Seasonal Tropical Area",
      regionVi = "Việt Nam, Hồng Kông, Philippines, Vịnh Thái Lan",
      regionEn = "Vietnam, Hong Kong, Philippines, Gulf of Thailand",
      category = LoadLineZoneCategory.SEASONAL_TROPICAL,
      coordinatesSummary = "Bắc vĩ tuyến 10°N đến bờ biển Việt Nam / Đài Loan / Luzon (~22°N–25°N, 120°E)",
      scheduleOver100mVi = "Tropical (T): 21/01 – 30/04  •  Summer (S): 01/05 – 20/01",
      scheduleOver100mEn = "Tropical (T): 21 Jan – 30 Apr  •  Summer (S): 1 May – 20 Jan",
      scheduleUnderOrEqual100mVi = "Tropical (T): 21/01 – 30/04  •  Summer (S): 01/05 – 20/01",
      scheduleUnderOrEqual100mEn = "Tropical (T): 21 Jan – 30 Apr  •  Summer (S): 1 May – 20 Jan",
      primaryMarkOver100m = LoadLineMarkCode.T,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(1, 21, 4, 30)),
      searchKeywords = "vietnam viet nam hai phong haiphong cam pha hon gai cai lan nghi son cua lo vung tau dung quat quy nhon saigon ho chi minh phan thiet bangkok laem chabang sihanoukville hong kong hongkong manila subic taiwan kaohsiung china sea east sea bien dong south china sea"
    ),
    LoadLineZoneSpec(
      id = "permanent_tropical_global",
      titleVi = "Vùng Nhiệt Đới Quanh Năm (Tropical Zone)",
      titleEn = "Permanent Tropical Zone",
      regionVi = "Singapore, Malaysia, Indonesia, Xích đạo Ấn Độ/Thái Bình/Đại Tây Dương",
      regionEn = "Singapore, Malaysia, Indonesia, Equatorial Indian / Pacific / Atlantic",
      category = LoadLineZoneCategory.PERMANENT_TROPICAL,
      coordinatesSummary = "Khoảng 10°N–13°N đến 10°S–20°S tùy đại dương (Singapore, Sumatra, Borneo, Brazil Bắc, Tây Phi)",
      scheduleOver100mVi = "Tropical (T): Quanh năm (01/01 – 31/12)",
      scheduleOver100mEn = "Tropical (T): All year (1 Jan – 31 Dec)",
      scheduleUnderOrEqual100mVi = "Tropical (T): Quanh năm (01/01 – 31/12)",
      scheduleUnderOrEqual100mEn = "Tropical (T): All year (1 Jan – 31 Dec)",
      primaryMarkOver100m = LoadLineMarkCode.T,
      fallbackMarkOver100m = LoadLineMarkCode.T,
      primaryRangesOver100m = emptyList(),
      searchKeywords = "singapore port klang pasirs gudang penang indonesia jakarta surabaya samarinda balikpapan kalimantan papua brunei colombo sri lanka mombasa dar es salaam lagos belem santarem panama canal tropical"
    ),
    LoadLineZoneSpec(
      id = "bay_of_bengal_seasonal_tropical",
      titleVi = "Vịnh Bengal (Bay of Bengal Seasonal Tropical Area)",
      titleEn = "Bay of Bengal Seasonal Tropical Area",
      regionVi = "Bờ Đông Ấn Độ, Bangladesh, Myanmar",
      regionEn = "East Coast of India, Bangladesh, Myanmar",
      category = LoadLineZoneCategory.SEASONAL_TROPICAL,
      coordinatesSummary = "Phía Bắc vĩ tuyến nối 8°N bờ Đông Ấn Độ tới 10°N bán đảo Mã Lai",
      scheduleOver100mVi = "Tropical (T): 01/12 – 30/04  •  Summer (S): 01/05 – 30/11",
      scheduleOver100mEn = "Tropical (T): 1 Dec – 30 Apr  •  Summer (S): 1 May – 30 Nov",
      scheduleUnderOrEqual100mVi = "Tropical (T): 01/12 – 30/04  •  Summer (S): 01/05 – 30/11",
      scheduleUnderOrEqual100mEn = "Tropical (T): 1 Dec – 30 Apr  •  Summer (S): 1 May – 30 Nov",
      primaryMarkOver100m = LoadLineMarkCode.T,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(12, 1, 4, 30)),
      searchKeywords = "bay of bengal india chennai paradip vishakhapatnam haldia kolkata bangladesh chittagong mongla myanmar yangon"
    ),
    LoadLineZoneSpec(
      id = "arabian_sea_seasonal_tropical",
      titleVi = "Biển Ả Rập (Arabian Sea Seasonal Tropical Area)",
      titleEn = "Arabian Sea Seasonal Tropical Area",
      regionVi = "Bờ Tây Ấn Độ, Pakistan, Vịnh Ba Tư, Biển Đỏ, Oman",
      regionEn = "West Coast India, Pakistan, Persian Gulf, Red Sea, Oman",
      category = LoadLineZoneCategory.SEASONAL_TROPICAL,
      coordinatesSummary = "Bắc vĩ tuyến 10°N–15°N từ bờ Somaliland tới 11°30'N Ấn Độ (bao gồm Red Sea & Persian Gulf)",
      scheduleOver100mVi = "Tropical (T): 01/09 – 31/05  •  Summer (S): 01/06 – 31/08",
      scheduleOver100mEn = "Tropical (T): 1 Sep – 31 May  •  Summer (S): 1 Jun – 31 Aug",
      scheduleUnderOrEqual100mVi = "Tropical (T): 01/09 – 31/05  •  Summer (S): 01/06 – 31/08",
      scheduleUnderOrEqual100mEn = "Tropical (T): 1 Sep – 31 May  •  Summer (S): 1 Jun – 31 Aug",
      primaryMarkOver100m = LoadLineMarkCode.T,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(9, 1, 5, 31)),
      searchKeywords = "arabian sea mumbai kandla mundra karachi dubai jebel ali fujairah dammam jubail qatar kuwait oman salalah sohar aden jeddah red sea persian gulf"
    ),
    LoadLineZoneSpec(
      id = "south_indian_west_seasonal_tropical",
      titleVi = "Nam Ấn Độ Dương Tây (Châu Phi – 51°30'E)",
      titleEn = "South Indian Ocean Seasonal Tropical (West)",
      regionVi = "Madagascar, Mozambique, Tanzania Nam",
      regionEn = "Madagascar, Mozambique, Southern Tanzania",
      category = LoadLineZoneCategory.SEASONAL_TROPICAL,
      coordinatesSummary = "10°S–20°S, từ bờ Đông Châu Phi tới 51°30'E",
      scheduleOver100mVi = "Tropical (T): 01/04 – 30/11  •  Summer (S): 01/12 – 31/03",
      scheduleOver100mEn = "Tropical (T): 1 Apr – 30 Nov  •  Summer (S): 1 Dec – 31 Mar",
      scheduleUnderOrEqual100mVi = "Tropical (T): 01/04 – 30/11  •  Summer (S): 01/12 – 31/03",
      scheduleUnderOrEqual100mEn = "Tropical (T): 1 Apr – 30 Nov  •  Summer (S): 1 Dec – 31 Mar",
      primaryMarkOver100m = LoadLineMarkCode.T,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(4, 1, 11, 30)),
      searchKeywords = "south indian ocean madagascar toamasina mozambique nacala beira maputo"
    ),
    LoadLineZoneSpec(
      id = "south_indian_east_seasonal_tropical",
      titleVi = "Nam Ấn Độ Dương Đông (51°30'E – Tây Úc)",
      titleEn = "South Indian Ocean Seasonal Tropical (East)",
      regionVi = "Mauritius, Tây Bắc Úc (Dampier, Port Hedland)",
      regionEn = "Mauritius, NW Australia (Dampier, Port Hedland)",
      category = LoadLineZoneCategory.SEASONAL_TROPICAL,
      coordinatesSummary = "10°S–15°S/20°S, từ 51°30'E tới 114°E / Tây Bắc Úc",
      scheduleOver100mVi = "Tropical (T): 01/05 – 30/11  •  Summer (S): 01/12 – 30/04",
      scheduleOver100mEn = "Tropical (T): 1 May – 30 Nov  •  Summer (S): 1 Dec – 30 Apr",
      scheduleUnderOrEqual100mVi = "Tropical (T): 01/05 – 30/11  •  Summer (S): 01/12 – 30/04",
      scheduleUnderOrEqual100mEn = "Tropical (T): 1 May – 30 Nov  •  Summer (S): 1 Dec – 30 Apr",
      primaryMarkOver100m = LoadLineMarkCode.T,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(5, 1, 11, 30)),
      searchKeywords = "mauritius port louis port hedland dampier broome nw australia northwest australia"
    ),
    LoadLineZoneSpec(
      id = "south_pacific_seasonal_tropical",
      titleVi = "Nam Thái Bình Dương (South Pacific Seasonal Tropical)",
      titleEn = "South Pacific Seasonal Tropical Area",
      regionVi = "Đông Bắc Úc (Gladstone, Hay Point, Townsville), Fiji, Tahiti",
      regionEn = "NE Australia (Townsville, Hay Point, Gladstone), Fiji, Polynesia",
      category = LoadLineZoneCategory.SEASONAL_TROPICAL,
      coordinatesSummary = "11°S–24°S, từ Đông Úc tới 120°W",
      scheduleOver100mVi = "Tropical (T): 01/04 – 30/11  •  Summer (S): 01/12 – 31/03",
      scheduleOver100mEn = "Tropical (T): 1 Apr – 30 Nov  •  Summer (S): 1 Dec – 31 Mar",
      scheduleUnderOrEqual100mVi = "Tropical (T): 01/04 – 30/11  •  Summer (S): 01/12 – 31/03",
      scheduleUnderOrEqual100mEn = "Tropical (T): 1 Apr – 30 Nov  •  Summer (S): 1 Dec – 31 Mar",
      primaryMarkOver100m = LoadLineMarkCode.T,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(4, 1, 11, 30)),
      searchKeywords = "south pacific townsville hay point mackay gladstone cairns fiji suva new caledonia noumea"
    ),
    LoadLineZoneSpec(
      id = "north_pacific_west_seasonal_tropical",
      titleVi = "Bắc Thái Bình Dương Tây (160°E – 130°W)",
      titleEn = "North Pacific Seasonal Tropical Area (West)",
      regionVi = "Quần đảo Marianas, Guam, Wake, Hawaii",
      regionEn = "Marianas, Guam, Hawaii (13°N–25°N, 130°W–160°E)",
      category = LoadLineZoneCategory.SEASONAL_TROPICAL,
      coordinatesSummary = "13°N–25°N, giữa 160°E và 130°W",
      scheduleOver100mVi = "Tropical (T): 01/04 – 31/10  •  Summer (S): 01/11 – 31/03",
      scheduleOver100mEn = "Tropical (T): 1 Apr – 31 Oct  •  Summer (S): 1 Nov – 31 Mar",
      scheduleUnderOrEqual100mVi = "Tropical (T): 01/04 – 31/10  •  Summer (S): 01/11 – 31/03",
      scheduleUnderOrEqual100mEn = "Tropical (T): 1 Apr – 31 Oct  •  Summer (S): 1 Nov – 31 Mar",
      primaryMarkOver100m = LoadLineMarkCode.T,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(4, 1, 10, 31)),
      searchKeywords = "north pacific guam saipan hawaii honolulu marshall islands"
    ),
    LoadLineZoneSpec(
      id = "north_pacific_east_seasonal_tropical",
      titleVi = "Bắc Thái Bình Dương Đông (130°W – Bờ Tây Châu Mỹ)",
      titleEn = "North Pacific Seasonal Tropical Area (East)",
      regionVi = "Bờ Tây Mexico, Trung Mỹ (Manzanillo, Lazaro Cardenas)",
      regionEn = "West Coast Mexico & Central America",
      category = LoadLineZoneCategory.SEASONAL_TROPICAL,
      coordinatesSummary = "11°N–20°N, giữa 130°W và bờ Tây Châu Mỹ",
      scheduleOver100mVi = "Tropical (T): 01/03–30/06 & 01/11–30/11  •  Summer (S): các tháng còn lại",
      scheduleOver100mEn = "Tropical (T): 1 Mar–30 Jun & 1 Nov–30 Nov  •  Summer (S): other dates",
      scheduleUnderOrEqual100mVi = "Tropical (T): 01/03–30/06 & 01/11–30/11  •  Summer (S): các tháng còn lại",
      scheduleUnderOrEqual100mEn = "Tropical (T): 1 Mar–30 Jun & 1 Nov–30 Nov  •  Summer (S): other dates",
      primaryMarkOver100m = LoadLineMarkCode.T,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(3, 1, 6, 30), MonthDayRange(11, 1, 11, 30)),
      searchKeywords = "mexico manzanillo lazaro cardenas guaymas acapulco central america west coast"
    ),
    LoadLineZoneSpec(
      id = "north_atlantic_seasonal_tropical",
      titleVi = "Bắc Đại Tây Dương (Vịnh Mexico & Biển Caribe)",
      titleEn = "North Atlantic Seasonal Tropical Area",
      regionVi = "Vịnh Mexico, Caribe, Cuba, Florida, Bahama",
      regionEn = "Gulf of Mexico, Caribbean, Cuba, Bahamas, Florida South",
      category = LoadLineZoneCategory.SEASONAL_TROPICAL,
      coordinatesSummary = "Vịnh Mexico & Bắc Đại Tây Dương phía Nam 25°N–20°N (Tây 35°W)",
      scheduleOver100mVi = "Tropical (T): 01/11 – 15/07  •  Summer (S): 16/07 – 31/10",
      scheduleOver100mEn = "Tropical (T): 1 Nov – 15 Jul  •  Summer (S): 16 Jul – 31 Oct",
      scheduleUnderOrEqual100mVi = "Tropical (T): 01/11 – 15/07  •  Summer (S): 16/07 – 31/10",
      scheduleUnderOrEqual100mEn = "Tropical (T): 1 Nov – 15 Jul  •  Summer (S): 16 Jul – 31 Oct",
      primaryMarkOver100m = LoadLineMarkCode.T,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(11, 1, 7, 15)),
      searchKeywords = "gulf of mexico houston new orleans tampa corpus christi veracruz caribbean havana kingston santo domingo"
    ),
    LoadLineZoneSpec(
      id = "permanent_summer_zone",
      titleVi = "Vùng Mùa Hè Quanh Năm (Summer Zone)",
      titleEn = "Permanent Summer Zone",
      regionVi = "Nam Trung Quốc, Nam Nhật/Đài Loan, Đông Úc (Newcastle/Sydney), Nam Mỹ (Santos), Nam Phi (Durban)",
      regionEn = "East China, South Japan, Australia (Newcastle/Brisbane), Brazil (Santos), South Africa",
      category = LoadLineZoneCategory.PERMANENT_SUMMER,
      coordinatesSummary = "Khoảng 22°N–35°N (Bắc) và 15°S/20°S–35°S/40°S (Nam)",
      scheduleOver100mVi = "Summer (S): Quanh năm (01/01 – 31/12)",
      scheduleOver100mEn = "Summer (S): All year (1 Jan – 31 Dec)",
      scheduleUnderOrEqual100mVi = "Summer (S): Quanh năm (01/01 – 31/12)",
      scheduleUnderOrEqual100mEn = "Summer (S): All year (1 Jan – 31 Dec)",
      primaryMarkOver100m = LoadLineMarkCode.S,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = emptyList(),
      searchKeywords = "china shanghai ningbo qingdao tianjin xiamen fangcheng guangzhou japan tokyo yokohama osaka kobe nagoya toba taiwan taichung newcastle sydney brisbane kembla durban richards bay brazil santos paranagua rio grande argentina buenos aires san lorenzo chile valparaiso usa los angeles long beach san francisco savannah"
    ),
    LoadLineZoneSpec(
      id = "north_pacific_winter_seasonal",
      titleVi = "Bắc Thái Bình Dương Mùa Đông (Winter Seasonal Zone)",
      titleEn = "North Pacific Winter Seasonal Zone",
      regionVi = "Bắc Nhật Bản, Nga Viễn Đông, Alaska, Vancouver / Seattle",
      regionEn = "Northern Japan, Far East Russia, Alaska, Vancouver / Seattle",
      category = LoadLineZoneCategory.WINTER_SEASONAL,
      coordinatesSummary = "Phía Bắc đường 35°N–50°N (Hokkaido, Biển Okhotsk, Bering, Vịnh Alaska)",
      scheduleOver100mVi = "Winter (W): 16/10 – 15/04  •  Summer (S): 16/04 – 15/10",
      scheduleOver100mEn = "Winter (W): 16 Oct – 15 Apr  •  Summer (S): 16 Apr – 15 Oct",
      scheduleUnderOrEqual100mVi = "Winter (W): 16/10 – 15/04  •  Summer (S): 16/04 – 15/10",
      scheduleUnderOrEqual100mEn = "Winter (W): 16 Oct – 15 Apr  •  Summer (S): 16 Apr – 15 Oct",
      primaryMarkOver100m = LoadLineMarkCode.W,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(10, 16, 4, 15)),
      searchKeywords = "north pacific vancouver prince rupert seattle tacoma portland alaska hokkaido muroran tomakomai vladivostok nakhodka vanino"
    ),
    LoadLineZoneSpec(
      id = "sea_of_japan_winter_area",
      titleVi = "Biển Nhật Bản & Triều Tiên (Sea of Japan)",
      titleEn = "Sea of Japan (35°N – 50°N)",
      regionVi = "Hàn Quốc (Busan, Pohang, Ulsan), Tây Nhật Bản (Niigata)",
      regionEn = "Korea (Busan, Pohang, Donghae), West Japan (Niigata)",
      category = LoadLineZoneCategory.WINTER_SEASONAL,
      coordinatesSummary = "Biển Nhật Bản giữa 35°N và 50°N (Quần đảo Nhật – Bán đảo Triều Tiên)",
      scheduleOver100mVi = "Summer (S): Quanh năm (cho tàu > 100 m)",
      scheduleOver100mEn = "Summer (S): All year (for ships > 100 m)",
      scheduleUnderOrEqual100mVi = "Winter (W): 01/12 – 28/02  •  Summer (S): 01/03 – 30/11 (tàu ≤ 100 m)",
      scheduleUnderOrEqual100mEn = "Winter (W): 1 Dec – 28/29 Feb  •  Summer (S): 1 Mar – 30 Nov (ships ≤ 100 m)",
      primaryMarkOver100m = LoadLineMarkCode.S,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = emptyList(),
      primaryMarkUnder100m = LoadLineMarkCode.W,
      fallbackMarkUnder100m = LoadLineMarkCode.S,
      primaryRangesUnder100m = listOf(MonthDayRange(12, 1, 2, 29)),
      searchKeywords = "sea of japan korea busan ulsan pohang incheon donghae pyeongtaek niigata akita sakata"
    ),
    LoadLineZoneSpec(
      id = "mediterranean_black_sea",
      titleVi = "Địa Trung Hải & Biển Đen (Mediterranean & Black Sea)",
      titleEn = "Mediterranean & Black Sea",
      regionVi = "Ý, Hy Lạp, Thổ Nhĩ Kỳ, Ai Cập (Alexandria), Ukraine, Nga (Novorossiysk)",
      regionEn = "Italy, Greece, Turkey, Egypt, Romania (Constanta), Novorossiysk",
      category = LoadLineZoneCategory.WINTER_SEASONAL,
      coordinatesSummary = "Toàn bộ Địa Trung Hải (Đông eo Gibraltar) & Biển Đen",
      scheduleOver100mVi = "Summer (S): Quanh năm (cho tàu > 100 m)",
      scheduleOver100mEn = "Summer (S): All year (for ships > 100 m)",
      scheduleUnderOrEqual100mVi = "Winter (W): 16/12 – 15/03  •  Summer (S): 16/03 – 15/12 (tàu ≤ 100 m)",
      scheduleUnderOrEqual100mEn = "Winter (W): 16 Dec – 15 Mar  •  Summer (S): 16 Mar – 15 Dec (ships ≤ 100 m)",
      primaryMarkOver100m = LoadLineMarkCode.S,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = emptyList(),
      primaryMarkUnder100m = LoadLineMarkCode.W,
      fallbackMarkUnder100m = LoadLineMarkCode.S,
      primaryRangesUnder100m = listOf(MonthDayRange(12, 16, 3, 15)),
      searchKeywords = "mediterranean black sea constanta varna burgas odessa novorossiysk tuapse istanbul izmir piraeus alexandria damietta genoa ravenna barcelona valencia gibraltar suez"
    ),
    LoadLineZoneSpec(
      id = "baltic_north_sea",
      titleVi = "Biển Baltic & Biển Bắc (Baltic & North Sea)",
      titleEn = "Baltic & North Sea",
      regionVi = "Rotterdam, Antwerp, Hamburg, Gdansk, St. Petersburg, Stockholm",
      regionEn = "Rotterdam, Antwerp, Hamburg, Gdansk, Baltic States, UK East Coast",
      category = LoadLineZoneCategory.WINTER_SEASONAL,
      coordinatesSummary = "Biển Baltic (Đông Đan Mạch) & Biển Bắc (Nam 61°N, Bắc eo biển Dover)",
      scheduleOver100mVi = "Summer (S): Quanh năm (cho tàu > 100 m)",
      scheduleOver100mEn = "Summer (S): All year (for ships > 100 m)",
      scheduleUnderOrEqual100mVi = "Winter (W): 01/11 – 31/03  •  Summer (S): 01/04 – 31/10 (tàu ≤ 100 m)",
      scheduleUnderOrEqual100mEn = "Winter (W): 1 Nov – 31 Mar  •  Summer (S): 1 Apr – 31 Oct (ships ≤ 100 m)",
      primaryMarkOver100m = LoadLineMarkCode.S,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = emptyList(),
      primaryMarkUnder100m = LoadLineMarkCode.W,
      fallbackMarkUnder100m = LoadLineMarkCode.S,
      primaryRangesUnder100m = listOf(MonthDayRange(11, 1, 3, 31)),
      searchKeywords = "baltic north sea rotterdam antwerp amsterdam hamburg bremen gdansk gdynia klaipeda riga tallinn st petersburg ust luga stockholm gothenburg immingham"
    ),
    LoadLineZoneSpec(
      id = "north_atlantic_winter_i",
      titleVi = "Bắc Đại Tây Dương Mùa Đông I (North Atlantic Winter Zone I)",
      titleEn = "North Atlantic Winter Seasonal Zone I",
      regionVi = "Iceland, Bắc Anh/Na Uy, Greenland Nam, Vùng biển Bắc 45°N–50°N",
      regionEn = "Iceland, North UK/Norway, Greenland, Labrador Sea",
      category = LoadLineZoneCategory.WINTER_SEASONAL,
      coordinatesSummary = "Khu vực cực Bắc Đại Tây Dương (Na Uy, Scotland, Iceland, Canada Đông Bắc)",
      scheduleOver100mVi = "Winter (W): 16/10 – 15/04  •  Summer (S): 16/04 – 15/10",
      scheduleOver100mEn = "Winter (W): 16 Oct – 15 Apr  •  Summer (S): 16 Apr – 15 Oct",
      scheduleUnderOrEqual100mVi = "WNA: 16/10 – 15/04 (≤ 100 m)  •  Summer (S): 16/04 – 15/10",
      scheduleUnderOrEqual100mEn = "WNA: 16 Oct – 15 Apr (≤ 100 m)  •  Summer (S): 16 Apr – 15 Oct",
      primaryMarkOver100m = LoadLineMarkCode.W,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(10, 16, 4, 15)),
      primaryMarkUnder100m = LoadLineMarkCode.WNA,
      fallbackMarkUnder100m = LoadLineMarkCode.S,
      searchKeywords = "north atlantic winter i iceland reykjavik narvik murmansk bergen aberdeen st johns wna"
    ),
    LoadLineZoneSpec(
      id = "north_atlantic_winter_ii",
      titleVi = "Bắc Đại Tây Dương Mùa Đông II (Vùng ôn đới Châu Âu – Mỹ)",
      titleEn = "North Atlantic Winter Seasonal Zone II",
      regionVi = "Tây Pháp, Tây Ban Nha Bắc, Bồ Đào Nha Bắc, Hành lang Bắc ĐTD (36°N–45°N)",
      regionEn = "Biscay, Ireland, N. Spain/Portugal, Mid-North Atlantic",
      category = LoadLineZoneCategory.WINTER_SEASONAL,
      coordinatesSummary = "Giữa Zone I và vĩ tuyến 36°N (Vịnh Biscay, Liverpool, Dublin, Halifax, New York Đông)",
      scheduleOver100mVi = "Winter (W): 01/11 – 31/03  •  Summer (S): 01/04 – 31/10",
      scheduleOver100mEn = "Winter (W): 1 Nov – 31 Mar  •  Summer (S): 1 Apr – 31 Oct",
      scheduleUnderOrEqual100mVi = "WNA (theo tuyến): 01/11 – 31/03  •  Summer (S): 01/04 – 31/10",
      scheduleUnderOrEqual100mEn = "WNA (where applicable): 1 Nov – 31 Mar  •  Summer (S): 1 Apr – 31 Oct",
      primaryMarkOver100m = LoadLineMarkCode.W,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(11, 1, 3, 31)),
      primaryMarkUnder100m = LoadLineMarkCode.WNA,
      fallbackMarkUnder100m = LoadLineMarkCode.S,
      searchKeywords = "north atlantic winter ii liverpool dublin biscay bilbao le havre boston new york norfolk halifax wna"
    ),
    LoadLineZoneSpec(
      id = "north_atlantic_nw_area",
      titleVi = "Tây Bắc Đại Tây Dương (Bờ Đông Mỹ – New York / Norfolk)",
      titleEn = "North Atlantic Winter Seasonal Area (US East Coast)",
      regionVi = "Bờ Đông Hoa Kỳ từ Cape Hatteras / Norfolk tới Long Island",
      regionEn = "US East Coast (Baltimore, Norfolk, Philadelphia, New York)",
      category = LoadLineZoneCategory.WINTER_SEASONAL,
      coordinatesSummary = "Vùng ven bờ Tây Bắc ĐTD (35°55'N – 42°N)",
      scheduleOver100mVi = "Winter (W): 16/12 – 15/02  •  Summer (S): 16/02 – 15/12 (> 100 m)",
      scheduleOver100mEn = "Winter (W): 16 Dec – 15 Feb  •  Summer (S): 16 Feb – 15 Dec (> 100 m)",
      scheduleUnderOrEqual100mVi = "Winter (W): 01/11 – 31/03  •  Summer (S): 01/04 – 31/10 (≤ 100 m)",
      scheduleUnderOrEqual100mEn = "Winter (W): 1 Nov – 31 Mar  •  Summer (S): 1 Apr – 31 Oct (≤ 100 m)",
      primaryMarkOver100m = LoadLineMarkCode.W,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(12, 16, 2, 15)),
      primaryMarkUnder100m = LoadLineMarkCode.W,
      fallbackMarkUnder100m = LoadLineMarkCode.S,
      primaryRangesUnder100m = listOf(MonthDayRange(11, 1, 3, 31)),
      searchKeywords = "norfolk baltimore philadelphia new york charleston us east coast cape hatteras"
    ),
    LoadLineZoneSpec(
      id = "southern_winter_seasonal",
      titleVi = "Vùng Mùa Đông Phương Nam (Southern Winter Seasonal Zone)",
      titleEn = "Southern Winter Seasonal Zone",
      regionVi = "Nam Úc (Melbourne, Adelaide), New Zealand, Mũi Hảo Vọng, Mũi Sừng (Bahia Blanca)",
      regionEn = "South Australia, New Zealand, Cape of Good Hope, Cape Horn, Bahia Blanca",
      category = LoadLineZoneCategory.WINTER_SEASONAL,
      coordinatesSummary = "Phía Nam đường ranh giới ~34°S–40°S (Mũi Agulhas – Nam Úc – New Zealand – Nam Mỹ)",
      scheduleOver100mVi = "Winter (W): 16/04 – 15/10  •  Summer (S): 16/10 – 15/04",
      scheduleOver100mEn = "Winter (W): 16 Apr – 15 Oct  •  Summer (S): 16 Oct – 15 Apr",
      scheduleUnderOrEqual100mVi = "Winter (W): 16/04 – 15/10  •  Summer (S): 16/10 – 15/04",
      scheduleUnderOrEqual100mEn = "Winter (W): 16 Apr – 15 Oct  •  Summer (S): 16 Oct – 15 Apr",
      primaryMarkOver100m = LoadLineMarkCode.W,
      fallbackMarkOver100m = LoadLineMarkCode.S,
      primaryRangesOver100m = listOf(MonthDayRange(4, 16, 10, 15)),
      searchKeywords = "southern winter melbourne adelaide portland esperance albany fremantle new zealand tauranga auckland lyttelton bluff cape town saldanha bahia blanca necochea coronel chile"
    )
  )

  fun filterZones(
    query: String,
    categoryFilter: LoadLineZoneCategory? = null
  ): List<LoadLineZoneSpec> {
    val cleanQuery = query.trim().lowercase()
    return allZones.filter { zone ->
      val catMatch = categoryFilter == null || zone.category == categoryFilter
      val textMatch = cleanQuery.isBlank() ||
        zone.titleVi.lowercase().contains(cleanQuery) ||
        zone.titleEn.lowercase().contains(cleanQuery) ||
        zone.regionVi.lowercase().contains(cleanQuery) ||
        zone.regionEn.lowercase().contains(cleanQuery) ||
        zone.searchKeywords.contains(cleanQuery) ||
        zone.coordinatesSummary.lowercase().contains(cleanQuery)
      catMatch && textMatch
    }
  }
}
