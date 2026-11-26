(() => {
  "use strict";

  const PALETTE = [
    "#1a73e8", "#188038", "#e37400", "#9334e6", "#d93025",
    "#00897b", "#f4511e", "#3949ab", "#039be5", "#7cb342"
  ];

  const SCHEMATIC_PALETTE = [
    "#38bdf8", "#34d399", "#fbbf24", "#f472b6", "#a78bfa",
    "#fb7185", "#2dd4bf", "#f97316", "#60a5fa", "#a3e635"
  ];

  // Comprehensive OpenStreetMap coordinates: All 31 Karnataka districts, major towns, & interstate hubs
  const KNOWN_GEO_COORDS = {
    // 31 Karnataka Districts & District HQs (plus common aliases)
    Bagalkot: [16.1691, 75.6615],
    Ballari: [15.1394, 76.9214],
    Bellary: [15.1394, 76.9214],
    Belagavi: [15.8497, 74.4977],
    Belgaum: [15.8497, 74.4977],
    Bengaluru: [12.9716, 77.5946],
    Bangalore: [12.9716, 77.5946],
    "Bengaluru Urban": [12.9716, 77.5946],
    "Bengaluru Rural": [13.2465, 77.7131],
    Devanahalli: [13.2465, 77.7131],
    Bidar: [17.9104, 77.5199],
    Chamarajanagar: [11.9261, 76.9437],
    Chikkaballapur: [13.4355, 77.7315],
    Chikkamagaluru: [13.3161, 75.7720],
    Chikmagalur: [13.3161, 75.7720],
    Chitradurga: [14.2251, 76.3980],
    "Dakshina Kannada": [12.9141, 74.8560],
    Mangaluru: [12.9141, 74.8560],
    Mangalore: [12.9141, 74.8560],
    Davangere: [14.4644, 75.9218],
    Dharwad: [15.4589, 75.0078],
    Hubballi: [15.3647, 75.1240],
    Hubli: [15.3647, 75.1240],
    Gadag: [15.4315, 75.6355],
    Hassan: [13.0033, 76.1004],
    Haveri: [14.7951, 75.3991],
    Kalaburagi: [17.3297, 76.8343],
    Gulbarga: [17.3297, 76.8343],
    Kodagu: [12.4244, 75.7382],
    Coorg: [12.4244, 75.7382],
    Madikeri: [12.4244, 75.7382],
    Kolar: [13.1362, 78.1291],
    Koppal: [15.3505, 76.1548],
    Mandya: [12.5218, 76.8951],
    Mysuru: [12.2958, 76.6394],
    Mysore: [12.2958, 76.6394],
    Raichur: [16.2076, 77.3463],
    Ramanagara: [12.7209, 77.2799],
    Shivamogga: [13.9299, 75.5681],
    Shimoga: [13.9299, 75.5681],
    Tumakuru: [13.3392, 77.1140],
    Tumkur: [13.3392, 77.1140],
    Udupi: [13.3409, 74.7421],
    "Uttara Kannada": [14.8136, 74.1297],
    Karwar: [14.8136, 74.1297],
    Vijayapura: [16.8302, 75.7100],
    Bijapur: [16.8302, 75.7100],
    Vijayanagara: [15.2689, 76.3909],
    Hosapete: [15.2689, 76.3909],
    Hospet: [15.2689, 76.3909],
    Yadgir: [16.7702, 77.1376],

    // Additional Karnataka Towns, Taluks & Landmarks
    Sakleshpur: [12.9442, 75.7866],
    Kundapura: [13.6213, 74.6914],
    Karkala: [13.2145, 74.9963],
    Sringeri: [13.4198, 75.2567],
    Dharmasthala: [12.9522, 75.3831],
    "Kukke Subramanya": [12.6626, 75.6134],
    Nanjangud: [12.1194, 76.6806],
    Gundlupet: [11.8075, 76.6908],
    Hunsur: [12.3075, 76.2886],
    Kushalnagar: [12.4601, 75.9597],
    "BR Hills": [11.9950, 77.1417],
    "MM Hills": [12.0333, 77.5880],
    Gokarna: [14.5479, 74.3188],
    Murdeshwar: [14.0942, 74.4845],
    Sirsi: [14.6196, 74.8354],
    Kumta: [14.4267, 74.4177],
    Bhatkal: [13.9852, 74.5582],
    "Jog Falls": [14.2294, 74.8124],
    Hampi: [15.3350, 76.4600],
    Badami: [15.9189, 75.6768],
    Ilkal: [15.9614, 76.1244],
    Jamkhandi: [16.5048, 75.2913],
    Mudhol: [16.3315, 75.2869],
    Gokak: [16.1695, 74.8235],
    Athani: [16.7277, 75.0642],
    Chikkodi: [16.4293, 74.5812],
    Nippani: [16.3991, 74.3822],
    Ranebennur: [14.6203, 75.6231],
    Harihar: [14.5130, 75.8059],
    Tiptur: [13.2569, 76.4777],
    Sira: [13.7412, 76.9041],
    Hiriyur: [13.9438, 76.6161],
    Gangavathi: [15.4319, 76.5281],
    Sindhanur: [15.7746, 76.7574],
    Basavakalyan: [17.8736, 76.9477],
    Bhalki: [18.0468, 77.2116],
    Humnabad: [17.7717, 77.1369],
    Shahapur: [16.6975, 76.8439],
    Sedam: [17.1773, 77.2878],
    Channapatna: [12.6518, 77.2067],
    Maddur: [12.5844, 77.0439],
    Kanakapura: [12.5462, 77.4199],
    Doddaballapura: [13.2957, 77.5376],
    Nelamangala: [13.0998, 77.3937],
    Hosakote: [13.0707, 77.7981],
    "Nandi Hills": [13.3702, 77.6835],
    Bangarapet: [12.9901, 78.1806],
    KGF: [12.9585, 78.2710],

    // Neighboring States (Maharashtra, Goa, Telangana, Andhra Pradesh, Tamil Nadu, Kerala)
    Mumbai: [19.0760, 72.8777],
    Pune: [18.5204, 73.8567],
    Kolhapur: [16.7050, 74.2433],
    Solapur: [17.6599, 75.9064],
    Panaji: [15.4909, 73.8278],
    Goa: [15.4909, 73.8278],
    Madgaon: [15.2832, 73.9862],
    Hyderabad: [17.3850, 78.4867],
    Kurnool: [15.8281, 78.0373],
    Anantapur: [14.6819, 77.6006],
    Tirupati: [13.6288, 79.4192],
    Vijayawada: [16.5062, 80.6480],
    Chennai: [13.0827, 80.2707],
    Hosur: [12.7409, 77.8253],
    Coimbatore: [11.0168, 76.9558],
    Ooty: [11.4102, 76.6950],
    Kasaragod: [12.4996, 74.9869],
    Kannur: [11.8745, 75.3704],
    Kozhikode: [11.2588, 75.7804],
    Kochi: [9.9312, 76.2673],

    // Bengaluru Local & Neighborhood Stops
    Majestic: [12.9767, 77.5713],
    "City Railway Station": [12.9781, 77.5697],
    Shantinagar: [12.9570, 77.5960],
    "Wilson Garden": [12.9482, 77.5969],
    "Dairy Circle": [12.9395, 77.6015],
    Madiwala: [12.9226, 77.6174],
    "Silk Board": [12.9177, 77.6238],
    Bommanahalli: [12.9030, 77.6245],
    "HSR Layout": [12.9121, 77.6446],
    "BTM Layout": [12.9166, 77.6101],
    Jayadeva: [12.9165, 77.5999],
    Jayanagar: [12.9308, 77.5838],
    "JP Nagar": [12.9063, 77.5857],
    Banashankari: [12.9255, 77.5468],
    Basavanagudi: [12.9406, 77.5738],
    "DSCE Campus": [12.9092, 77.5666],
    "Kumaraswamy Layout": [12.9081, 77.5641],
    "Rajarajeshwari Nagar": [12.9149, 77.5206],
    Kengeri: [12.9077, 77.4820],
    Bidadi: [12.7966, 77.3863],
    "Electronic City": [12.8452, 77.6602],
    Bommasandra: [12.8165, 77.6845],
    Attibele: [12.7785, 77.7712],
    Koramangala: [12.9352, 77.6245],
    Bellandur: [12.9260, 77.6762],
    Marathahalli: [12.9591, 77.6974],
    Whitefield: [12.9698, 77.7500],
    "KR Puram": [13.0012, 77.6952],
    "Tin Factory": [12.9968, 77.6634],
    Indiranagar: [12.9784, 77.6408],
    Domlur: [12.9609, 77.6387],
    HAL: [12.9592, 77.6648],
    "MG Road": [12.9756, 77.6066],
    "Cubbon Park": [12.9764, 77.5929],
    "Ulsoor Lake": [12.9815, 77.6197],
    "KR Market": [12.9620, 77.5765],
    Vijayanagar: [12.9719, 77.5300],
    Magadi: [12.9564, 77.2248],
    Malleshwaram: [13.0055, 77.5692],
    Yeshwanthpur: [13.0250, 77.5480],
    Peenya: [13.0329, 77.5273],
    Jalahalli: [13.0494, 77.5495],
    "Mekhri Circle": [13.0124, 77.5818],
    Hebbal: [13.0354, 77.5910],
    Nagawara: [13.0441, 77.6184],
    "Manyata Tech Park": [13.0458, 77.6203],
    Yelahanka: [13.1007, 77.5963],
    Jakkur: [13.0764, 77.5991],
    Bagalur: [13.1280, 77.6580],
    "Kempegowda Airport": [13.1986, 77.7066],
    Bannerghatta: [12.8300, 77.5900],

    // Additional Karnataka Taluks & District Hubs
    Srirangapatna: [12.4237, 76.6829],
    "T Narasipura": [12.2121, 76.9035],
    Periyapatna: [12.3372, 76.0987],
    "KR Nagar": [12.4388, 76.3827],
    Malavalli: [12.3854, 77.0568],
    Nagamangala: [12.8211, 76.7549],
    Kunigal: [13.0235, 77.0259],
    Kollegal: [12.1536, 77.1079],
    Yelandur: [12.0558, 77.0324],
    Hanur: [12.0897, 77.2896],
    Somwarpet: [12.5969, 75.8473],
    Virajpet: [12.1950, 75.8047],
    Gonikoppal: [12.1856, 75.9324],
    Ponnampet: [12.1449, 75.9383],
    Bantwal: [12.8914, 75.0353],
    "BC Road": [12.8800, 75.0185],
    Puttur: [12.7598, 75.2016],
    Sullia: [12.5610, 75.3886],
    Moodabidri: [13.0686, 74.9964],
    Mulki: [13.0910, 74.7945],
    Brahmavar: [13.4342, 74.7453],
    Byndoor: [13.8644, 74.6331],
    Hebri: [13.4614, 74.9897],
    Koppa: [13.5356, 75.3574],
    Thirthahalli: [13.6889, 75.2450],
    Belur: [13.1623, 75.8648],
    Halebidu: [13.2130, 75.9942],
    Arsikere: [13.3137, 76.2564],
    Channarayapatna: [12.9056, 76.3887],
    Holenarasipura: [12.7875, 76.2451],
    Mudigere: [13.1333, 75.6413],
    Kalasa: [13.2256, 75.3675],
    Kadur: [13.5533, 76.0124],
    Birur: [13.5967, 75.9735],
    Tarikere: [13.7099, 75.8141],
    Bhadravati: [13.8485, 75.7050],
    Sagara: [14.1670, 75.0290],
    Ankola: [14.6612, 74.3033],
    Honnavar: [14.2798, 74.4439],
    Siddapur: [14.3422, 74.8891],
    Yellapur: [14.9628, 74.7124],
    Mundgod: [14.9718, 75.0355],
    Haliyal: [15.3292, 74.7634],
    Dandeli: [15.2667, 74.6167],
    Joida: [15.1619, 74.4810],
    Gubbi: [13.3122, 76.9423],
    Turuvekere: [13.1645, 76.6660],
    Chikkanayakanahalli: [13.4184, 76.6184],
    Koratagere: [13.5236, 77.2348],
    Madhugiri: [13.6617, 77.2094],
    Pavagada: [14.1003, 77.2799],
    Challakere: [14.3123, 76.6524],
    Molakalmuru: [14.7259, 76.7460],
    Holalkere: [14.0439, 76.1833],
    Hosadurga: [13.7977, 76.2869],
    Channagiri: [14.0229, 75.9255],
    Jagalur: [14.5205, 76.3389],
    Harapanahalli: [14.7881, 75.9822],
    Honnali: [14.2367, 75.6462],
    Nyamathi: [14.1489, 75.5761],
    Byadgi: [14.6778, 75.4892],
    Hirekerur: [14.4557, 75.3941],
    Savanur: [14.9693, 75.3446],
    Shiggaon: [14.9912, 75.2229],
    Hangal: [14.7667, 75.1243],
    Kalghatgi: [15.1841, 74.9679],
    Kundgol: [15.2584, 75.2464],
    Navalgund: [15.5608, 75.3578],
    Khanapur: [15.6352, 74.5094],
    Bailhongal: [15.8141, 74.8617],
    Saundatti: [15.7745, 75.1180],
    Ramdurg: [15.9469, 75.2974],
    Mudalagi: [16.3407, 74.9598],
    Hukkeri: [16.2286, 74.6012],
    Raibag: [16.4894, 74.7779],
    Kagwad: [16.6908, 74.7235],
    "Rabkavi Banhatti": [16.4730, 75.1112],
    Bilagi: [16.3484, 75.6224],
    Ron: [15.6997, 75.7347],
    Nargund: [15.7222, 75.3860],
    Shirahatti: [15.2314, 75.5819],
    Lakshmeshwar: [15.1260, 75.4720],
    Mundargi: [15.2071, 75.8842],
    Hunagund: [16.0642, 76.0488],
    Guledgudda: [16.0504, 75.7879],
    "Basavana Bagewadi": [16.5754, 75.9718],
    Indi: [17.1753, 75.9628],
    Sindagi: [16.9178, 76.2356],
    Muddebihal: [16.3372, 76.1325],
    Talikoti: [16.4765, 76.3106],
    Kudligi: [14.9041, 76.3860],
    Kotturu: [14.8195, 76.2211],
    "Hoovina Hadagali": [15.0209, 75.9370],
    "Hagari Bommanahalli": [15.0439, 76.2089],
    Sandur: [15.0870, 76.5446],
    Yelburga: [15.6213, 76.0127],
    Kushtagi: [15.7574, 76.1973],
    Maski: [15.9598, 76.6524],
    Lingasugur: [16.1567, 76.5204],
    Manvi: [15.9950, 77.0493],
    Siruguppa: [15.6352, 76.8962],
    Devadurga: [16.4184, 76.9355],
    Shorapur: [16.5204, 76.7571],
    Gurmitkal: [16.8669, 77.3924],
    Jevargi: [17.0191, 76.7689],
    Shahabad: [17.1292, 76.9356],
    Chittapur: [17.1180, 77.0819],
    Chincholi: [17.4660, 77.4193],
    Afzalpur: [17.2031, 76.3578],
    Aland: [17.5653, 76.5681],
    Aurad: [18.2528, 77.4209],
    Malur: [13.0038, 77.9383],
    Mulbagal: [13.1636, 78.3951],
    Srinivaspur: [13.3375, 78.2156],
    Sidlaghatta: [13.3900, 77.8644],
    Chintamani: [13.4017, 78.0551],
    Gauribidanur: [13.6107, 77.5171],
    Gudibanda: [13.6710, 77.7024],
    Bagepalli: [13.7819, 77.7931]
  };

  const COORD_STORAGE_KEY = "transit_custom_coords_v1";
  const ROAD_GEOM_STORAGE_KEY = "transit_road_geom_v1";

  function loadRoadGeomCache() {
    try {
      const raw = localStorage.getItem(ROAD_GEOM_STORAGE_KEY);
      if (!raw) return {};
      const parsed = JSON.parse(raw);
      return parsed && typeof parsed === "object" ? parsed : {};
    } catch {
      return {};
    }
  }

  function saveRoadGeomEntry(key, coords) {
    if (!key || !Array.isArray(coords) || coords.length < 2) return;
    state.roadGeomCache[key] = coords;
    if (coords.length > 900) return;
    try {
      const persistable = {};
      const keys = Object.keys(state.roadGeomCache).slice(-50);
      keys.forEach((k) => {
        if (Array.isArray(state.roadGeomCache[k]) && state.roadGeomCache[k].length <= 900) {
          persistable[k] = state.roadGeomCache[k];
        }
      });
      localStorage.setItem(ROAD_GEOM_STORAGE_KEY, JSON.stringify(persistable));
    } catch {
      // Ignore storage quota errors
    }
  }

  const state = {
    savedName: "",
    routes: [],
    stops: [],
    inactiveRoutes: new Set(),
    lastResult: null,
    selectedAltIndex: 0,
    isTruncatedPreview: false,
    queryAbortController: null,
    querySeq: 0,
    mapMode: "street", // "street" | "schematic"
    activeDrawer: "none",
    routeByName: new Map(),
    routeColors: new Map(),
    schematicColors: new Map(),
    nodePositions: new Map(),
    geoCoords: new Map(),
    geocodedCoords: {},
    geocodingInFlight: new Set(),
    customDraggedCoords: loadCustomDraggedCoords(),
    roadGeomCache: loadRoadGeomCache(),
    roadGeomInFlight: new Map(),
    roadQuerySeq: 0,
    live: {
      mode: "off", // "off" | "locate" | "gps" | "sim"
      watchId: null,
      simTimer: null,
      autoEndTimer: null,
      simFrames: [],
      simIndex: 0,
      simStopOrder: [],
      followCamera: true,
      hasZoomedGps: false,
      userLatLng: null,
      accuracyM: 25,
      nearestStop: null,
      nearestKm: 0,
      marker: null,
      accuracyCircle: null,
      arrived: false,
      errorMsg: ""
    },
    viewBox: { x: 0, y: 0, w: 920, h: 520 },
    drag: null,
    tileErrors: 0
  };

  const els = {
    streetMapDiv: document.getElementById("street-map"),
    schematicWrap: document.getElementById("schematic-wrap"),
    networkSvg: document.getElementById("network-svg"),
    layerEdges: document.getElementById("layer-edges"),
    layerHighlight: document.getElementById("layer-highlight"),
    layerNodes: document.getElementById("layer-nodes"),
    mapScaleBanner: document.getElementById("map-scale-banner"),
    tileFallbackBanner: document.getElementById("tile-fallback-banner"),
    btnModeStreet: document.getElementById("btn-mode-street"),
    btnModeSchematic: document.getElementById("btn-mode-schematic"),
    btnFitRoute: document.getElementById("btn-fit-route"),
    btnFitAll: document.getElementById("btn-fit-all"),
    btnZoomIn: document.getElementById("btn-zoom-in"),
    btnZoomOut: document.getElementById("btn-zoom-out"),
    btnZoomReset: document.getElementById("btn-zoom-reset"),
    stopPopover: document.getElementById("stop-popover"),
    popoverStopName: document.getElementById("popover-stop-name"),
    popoverRoutes: document.getElementById("popover-routes"),
    popoverSetSrc: document.getElementById("popover-set-src"),
    popoverSetDst: document.getElementById("popover-set-dst"),
    popoverClose: document.getElementById("popover-close"),
    statRoutes: document.getElementById("stat-routes"),
    statStops: document.getElementById("stat-stops"),
    statAppearances: document.getElementById("stat-appearances"),
    statBuildMs: document.getElementById("stat-build-ms"),
    chipRoutesCount: document.getElementById("chip-routes-count"),
    dbDot: document.getElementById("db-dot"),
    dbChipLabel: document.getElementById("db-chip-label"),
    dbTargetInfo: document.getElementById("db-target-info"),
    dbSaveForm: document.getElementById("db-save-form"),
    inputDbName: document.getElementById("input-db-name"),
    dbFeedback: document.getElementById("db-feedback"),
    dbNetworksList: document.getElementById("db-networks-list"),
    btnRefreshDb: document.getElementById("btn-refresh-db"),
    btnRefreshHistory: document.getElementById("btn-refresh-history"),
    historyList: document.getElementById("history-list"),
    directionsPanel: document.getElementById("directions-panel"),
    mapLegend: document.getElementById("map-legend"),
    btnCollapseDirections: document.getElementById("btn-collapse-directions"),
    btnExpandDirections: document.getElementById("btn-expand-directions"),
    drawerButtons: document.querySelectorAll("[data-drawer]"),
    closeDrawerButtons: document.querySelectorAll("[data-close-drawer]"),
    drawers: {
      routes: document.getElementById("drawer-routes"),
      network: document.getElementById("drawer-network"),
      mongo: document.getElementById("drawer-mongo"),
      deliverables: document.getElementById("drawer-deliverables")
    },
    queryForm: document.getElementById("query-form"),
    inputSource: document.getElementById("input-source"),
    inputDest: document.getElementById("input-dest"),
    stopsDatalist: document.getElementById("stops-datalist"),
    btnSwapStops: document.getElementById("btn-swap-stops"),
    btnSameStop: document.getElementById("btn-same-stop"),
    btnClearRoute: document.getElementById("btn-clear-route"),
    btnEnableAll: document.getElementById("btn-enable-all"),
    btnToggleAddRoute: document.getElementById("btn-toggle-add-route"),
    addRouteForm: document.getElementById("add-route-form"),
    addRouteName: document.getElementById("add-route-name"),
    addRouteStops: document.getElementById("add-route-stops"),
    btnCancelAdd: document.getElementById("btn-cancel-add"),
    routeList: document.getElementById("route-list"),
    presetChips: document.querySelectorAll(".chip-btn"),
    networkTextarea: document.getElementById("network-textarea"),
    btnApplyNetwork: document.getElementById("btn-apply-network"),
    networkError: document.getElementById("network-error"),
    resultError: document.getElementById("result-error"),
    resultBadge: document.getElementById("result-badge"),
    resultMeta: document.getElementById("result-meta"),
    alternativesBox: document.getElementById("alternatives-box"),
    alternativesList: document.getElementById("alternatives-list"),
    resultDetails: document.getElementById("result-details"),
    summaryRoutes: document.getElementById("summary-routes"),
    summaryTransfers: document.getElementById("summary-transfers"),
    itineraryList: document.getElementById("itinerary-list"),
    resultUnreachable: document.getElementById("result-unreachable"),
    comparisonBox: document.getElementById("comparison-box"),
    comparisonTitle: document.getElementById("comparison-title"),
    comparisonTag: document.getElementById("comparison-tag"),
    comparisonText: document.getElementById("comparison-text"),
    btnMyLocation: document.getElementById("btn-my-location"),
    liveControlsBar: document.getElementById("live-controls-bar"),
    chkUseGps: document.getElementById("chk-use-gps"),
    btnStartRoute: document.getElementById("btn-start-route"),
    liveStatusBar: document.getElementById("live-status-bar"),
    liveStatusTitle: document.getElementById("live-status-title"),
    liveStatusSub: document.getElementById("live-status-sub"),
    btnLiveRecenter: document.getElementById("btn-live-recenter"),
    btnLiveStop: document.getElementById("btn-live-stop"),
    arrivalBanner: document.getElementById("arrival-banner"),
    arrivalBannerText: document.getElementById("arrival-banner-text"),
    btnDismissArrival: document.getElementById("btn-dismiss-arrival"),
    btnRunTests: document.getElementById("btn-run-tests"),
    testSummaryBar: document.getElementById("test-summary-bar"),
    testTableBody: document.getElementById("test-table-body")
  };

  // ---- Leaflet Map Initialization ----
  let leafletMap = null;
  let leafletBgLayer = null;
  let leafletHighlightLayer = null;
  let leafletMarkerLayer = null;
  let leafletLocationLayer = null;

  function initLeafletMap() {
    if (typeof window.L === "undefined") {
      switchMapMode("schematic");
      return;
    }
    leafletMap = window.L.map("street-map", {
      zoomControl: false,
      attributionControl: true
    }).setView([14.95, 76.15], 7);

    window.L.control.zoom({ position: "bottomright" }).addTo(leafletMap);

    const tileLayer = window.L.tileLayer(
      "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
      {
        attribution: "&copy; OpenStreetMap contributors",
        maxZoom: 19
      }
    );
    tileLayer.on("tileerror", () => {
      state.tileErrors++;
      if (state.tileErrors >= 4 && state.mapMode === "street") {
        els.tileFallbackBanner.classList.remove("hidden");
      }
    });
    tileLayer.on("tileload", () => {
      els.tileFallbackBanner.classList.add("hidden");
    });
    tileLayer.addTo(leafletMap);

    leafletBgLayer = window.L.layerGroup().addTo(leafletMap);
    leafletHighlightLayer = window.L.layerGroup().addTo(leafletMap);
    leafletMarkerLayer = window.L.layerGroup().addTo(leafletMap);
    leafletLocationLayer = window.L.layerGroup().addTo(leafletMap);

    leafletMap.on("dragstart", () => {
      if (state.live.mode !== "off") {
        state.live.followCamera = false;
        renderLiveBar();
      }
    });

    let lastZoomDetailed = leafletMap.getZoom() >= 8;
    leafletMap.on("zoomend", () => {
      const nowDetailed = leafletMap.getZoom() >= 8;
      if (nowDetailed !== lastZoomDetailed) {
        lastZoomDetailed = nowDetailed;
        renderLeafletMap(false);
      }
    });
  }

  function loadCustomDraggedCoords() {
    try {
      const raw = localStorage.getItem(COORD_STORAGE_KEY);
      if (!raw) return {};
      const parsed = JSON.parse(raw);
      return parsed && typeof parsed === "object" ? parsed : {};
    } catch (_) {
      return {};
    }
  }

  function saveCustomDraggedCoord(stopName, lat, lng) {
    state.customDraggedCoords[stopName] = [lat, lng];
    try {
      localStorage.setItem(COORD_STORAGE_KEY, JSON.stringify(state.customDraggedCoords));
    } catch (_) {
      // Ignore storage quota errors
    }
  }

  async function apiJson(url, options = {}) {
    const resp = await fetch(url, {
      headers: { "Content-Type": "application/json" },
      ...options
    });
    const data = await resp.json();
    if (!resp.ok || data.ok === false) {
      throw new Error(data.error || `Request failed (${resp.status})`);
    }
    return data;
  }

  function applyNetworkState(data, suggestedQuery) {
    stopLiveTracking({ keepDot: false });
    state.savedName = data.savedName || "";
    state.routes = data.routes || [];
    state.stops = data.stops || [];
    state.inactiveRoutes = new Set(data.inactiveRoutes || []);
    state.lastResult = null;
    state.selectedAltIndex = 0;
    state.isTruncatedPreview = Boolean(
      data.rawText && data.rawText.startsWith("# Generated Max-Scope Stress Network")
    );
    state.routeByName.clear();
    state.routeColors.clear();
    state.schematicColors.clear();
    state.routes.forEach((r, idx) => {
      state.routeByName.set(r.name, r);
      state.routeColors.set(r.name, PALETTE[idx % PALETTE.length]);
      state.schematicColors.set(r.name, SCHEMATIC_PALETTE[idx % SCHEMATIC_PALETTE.length]);
    });

    if (data.dbStatus) {
      updateDbStatusUI(data.dbStatus);
    }
    if (state.savedName) {
      els.inputDbName.value = state.savedName;
    }

    els.statRoutes.textContent = String(data.routeCount);
    els.statStops.textContent = String(data.uniqueStopCount);
    els.statAppearances.textContent = String(data.totalStopAppearances);
    els.statBuildMs.textContent = `${Number(data.buildTimeMs).toFixed(2)} ms`;
    els.chipRoutesCount.textContent = String(data.routeCount);
    els.networkTextarea.value = data.rawText || "";
    hideError();

    els.stopsDatalist.innerHTML = "";
    const maxOptions = Math.min(state.stops.length, 400);
    for (let i = 0; i < maxOptions; i++) {
      const opt = document.createElement("option");
      opt.value = state.stops[i];
      els.stopsDatalist.appendChild(opt);
    }

    if (suggestedQuery) {
      els.inputSource.value = suggestedQuery.source || "";
      els.inputDest.value = suggestedQuery.destination || "";
    }

    hideStopPopover();
    computeLayouts();
    renderRouteManager();

    if (suggestedQuery && els.inputSource.value.trim() && els.inputDest.value.trim()) {
      runQuery(true);
    } else {
      resetResultCard();
      renderActiveMap(false);
    }
  }

  function setCompactDirectionsMode(compact) {
    els.directionsPanel.classList.toggle("is-compact", compact);
    if (els.mapLegend) {
      els.mapLegend.classList.toggle("hidden", compact);
    }
  }

  function showError(msg) {
    setCompactDirectionsMode(false);
    els.networkError.textContent = msg;
    els.networkError.classList.remove("hidden");
    els.resultError.textContent = msg;
    els.resultError.classList.remove("hidden");
  }

  function hideError() {
    els.networkError.textContent = "";
    els.networkError.classList.add("hidden");
    els.resultError.textContent = "";
    els.resultError.classList.add("hidden");
  }

  function getDisplayedJourney() {
    const res = state.lastResult;
    if (!res) return null;
    const alts = res.alternatives || [];
    if (alts.length > 0 && state.selectedAltIndex >= 0 && state.selectedAltIndex < alts.length) {
      return {
        ...res,
        busCount: alts[state.selectedAltIndex].busCount,
        routesUsed: alts[state.selectedAltIndex].routesUsed,
        transferStops: alts[state.selectedAltIndex].transferStops,
        legs: alts[state.selectedAltIndex].legs,
        isSelectedAlternative: state.selectedAltIndex > 0
      };
    }
    return { ...res, isSelectedAlternative: false };
  }

  // ---- Drawers & Panel Toggles ----
  function setActiveDrawer(drawerName) {
    const next = state.activeDrawer === drawerName ? "none" : drawerName;
    state.activeDrawer = next;

    Object.entries(els.drawers).forEach(([key, el]) => {
      el.classList.toggle("hidden", key !== next);
    });
    els.drawerButtons.forEach((btn) => {
      const target = btn.dataset.drawer;
      const active = target === "none" ? next === "none" : target === next;
      btn.classList.toggle("active", active);
    });

    if (next === "none") {
      els.directionsPanel.classList.remove("hidden");
      els.btnExpandDirections.classList.add("hidden");
    }
  }

  els.drawerButtons.forEach((btn) => {
    btn.addEventListener("click", () => {
      setActiveDrawer(btn.dataset.drawer);
    });
  });

  els.closeDrawerButtons.forEach((btn) => {
    btn.addEventListener("click", () => setActiveDrawer("none"));
  });

  els.btnCollapseDirections.addEventListener("click", () => {
    els.directionsPanel.classList.add("hidden");
    els.btnExpandDirections.classList.remove("hidden");
  });

  els.btnExpandDirections.addEventListener("click", () => {
    els.directionsPanel.classList.remove("hidden");
    els.btnExpandDirections.classList.add("hidden");
  });

  function switchMapMode(mode) {
    state.mapMode = mode;
    const isStreet = mode === "street" && leafletMap !== null;
    els.streetMapDiv.classList.toggle("hidden", !isStreet);
    els.schematicWrap.classList.toggle("hidden", isStreet);
    els.btnModeStreet.classList.toggle("active", isStreet);
    els.btnModeSchematic.classList.toggle("active", !isStreet);
    if (els.btnMyLocation) {
      els.btnMyLocation.classList.toggle("hidden", !isStreet);
    }
    if (isStreet) {
      els.tileFallbackBanner.classList.add("hidden");
      setTimeout(() => leafletMap.invalidateSize(), 40);
    }
    renderActiveMap(true);
  }

  els.btnModeStreet.addEventListener("click", () => switchMapMode("street"));
  els.btnModeSchematic.addEventListener("click", () => switchMapMode("schematic"));
  els.btnFitRoute.addEventListener("click", () => fitCurrentMapView());
  els.btnFitAll.addEventListener("click", () => fitAllStopsView());

  // ---- Route Manager ----
  function renderRouteManager() {
    els.routeList.innerHTML = "";
    const activeJourney = getDisplayedJourney();
    const selectedRoutes = new Set(activeJourney?.routesUsed || []);
    const displayLimit = 120;
    const routesToShow = state.routes.slice(0, displayLimit);

    routesToShow.forEach((route) => {
      const closed = state.inactiveRoutes.has(route.name);
      const selected = !closed && selectedRoutes.has(route.name);
      const item = document.createElement("div");
      item.className = `route-item${closed ? " is-closed" : ""}${selected ? " is-selected" : ""}`;

      const top = document.createElement("div");
      top.className = "route-item-top";

      const titleGroup = document.createElement("div");
      titleGroup.className = "route-title-group";

      const swatch = document.createElement("span");
      swatch.className = "route-swatch";
      swatch.style.background = state.routeColors.get(route.name) || "#64748b";

      const nameEl = document.createElement("span");
      nameEl.className = "route-name";
      nameEl.textContent = route.name;

      titleGroup.append(swatch, nameEl);

      const controls = document.createElement("div");
      controls.className = "route-controls";

      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "mini-btn";
      editBtn.textContent = "Edit";
      editBtn.addEventListener("click", () => toggleInlineEdit(item, route));

      const delBtn = document.createElement("button");
      delBtn.type = "button";
      delBtn.className = "mini-btn danger";
      delBtn.textContent = "Del";
      delBtn.addEventListener("click", () => deleteRoute(route.name));

      const switchLabel = document.createElement("label");
      switchLabel.className = "switch";
      switchLabel.title = closed ? "Enable route" : "Disable route (simulate closure)";

      const checkbox = document.createElement("input");
      checkbox.type = "checkbox";
      checkbox.checked = !closed;
      checkbox.addEventListener("change", () => {
        if (checkbox.checked) {
          state.inactiveRoutes.delete(route.name);
        } else {
          state.inactiveRoutes.add(route.name);
        }
        renderRouteManager();
        syncClosuresToDb();
        runQuery(true);
      });

      const slider = document.createElement("span");
      slider.className = "slider";
      switchLabel.append(checkbox, slider);

      controls.append(editBtn, delBtn, switchLabel);
      top.append(titleGroup, controls);

      const preview = document.createElement("div");
      preview.className = "route-stops-preview";
      preview.textContent = route.stops.length <= 12
        ? route.stops.join(" -> ")
        : `${route.stops.slice(0, 6).join(" -> ")} ... (${route.stops.length} stops)`;

      item.append(top, preview);
      els.routeList.appendChild(item);
    });

    if (state.routes.length > displayLimit) {
      const note = document.createElement("div");
      note.className = "hint-text";
      note.textContent = `Showing first ${displayLimit} of ${state.routes.length} routes.`;
      els.routeList.appendChild(note);
    }
  }

  function toggleInlineEdit(container, route) {
    const existing = container.querySelector(".inline-edit-box");
    if (existing) {
      existing.remove();
      return;
    }
    const box = document.createElement("div");
    box.className = "inline-editor-grid inline-edit-box";
    const input = document.createElement("input");
    input.type = "text";
    input.value = route.stops.join(", ");
    input.placeholder = "Stops separated by commas";

    const actions = document.createElement("div");
    actions.className = "inline-editor-actions";

    const saveBtn = document.createElement("button");
    saveBtn.type = "button";
    saveBtn.className = "btn-primary-sm";
    saveBtn.textContent = "Update Route";
    saveBtn.addEventListener("click", async () => {
      const updatedStops = parseStopInput(input.value);
      const updatedRoutes = state.routes.map((r) =>
        r.name === route.name ? { name: r.name, stops: updatedStops } : r
      );
      await saveStructuredRoutes(updatedRoutes);
    });

    const cancelBtn = document.createElement("button");
    cancelBtn.type = "button";
    cancelBtn.className = "btn-ghost-sm";
    cancelBtn.textContent = "Cancel";
    cancelBtn.addEventListener("click", () => box.remove());

    actions.append(saveBtn, cancelBtn);
    box.append(input, actions);
    container.appendChild(box);
  }

  async function deleteRoute(routeName) {
    if (state.routes.length <= 1) {
      showError("At least one route is required in the network.");
      return;
    }
    const remaining = state.routes.filter((r) => r.name !== routeName);
    await saveStructuredRoutes(remaining);
  }

  async function saveStructuredRoutes(routesArray) {
    try {
      const data = await apiJson("/api/network", {
        method: "POST",
        body: JSON.stringify({ routes: routesArray, savedName: state.savedName })
      });
      applyNetworkState(data, {
        source: els.inputSource.value.trim(),
        destination: els.inputDest.value.trim()
      });
      if (state.savedName) {
        await apiJson("/api/db/networks/save", {
          method: "POST",
          body: JSON.stringify({
            name: state.savedName,
            inactiveRoutes: Array.from(state.inactiveRoutes)
          })
        });
        showDbFeedback(`Updated "${state.savedName}" in MongoDB.`, false);
        refreshSavedNetworks();
      }
    } catch (err) {
      showError(err.message);
    }
  }

  function parseStopInput(raw) {
    const cleaned = raw.trim().replace(/^[\[(]|[\])]$/g, "").trim();
    if (!cleaned) return [];
    if (cleaned.includes(",")) {
      return cleaned.split(",").map((s) => s.trim()).filter(Boolean);
    }
    if (cleaned.includes("->")) {
      return cleaned.split("->").map((s) => s.trim()).filter(Boolean);
    }
    return cleaned.split(/\s+/).map((s) => s.trim()).filter(Boolean);
  }

  // ---- Query & Directions Rendering ----
  async function runQuery(shouldFit = false, options = {}) {
    const isLiveMove = Boolean(options && options.isLiveMove);
    const skipDbLog = Boolean(options && options.skipDbLog);
    const source = els.inputSource.value.trim();
    const destination = els.inputDest.value.trim();
    if (!source || !destination) {
      return;
    }
    if (state.queryAbortController) {
      state.queryAbortController.abort();
    }
    const controller = new AbortController();
    state.queryAbortController = controller;
    const mySeq = ++state.querySeq;

    try {
      const res = await apiJson("/api/query", {
        method: "POST",
        signal: controller.signal,
        body: JSON.stringify({
          source,
          destination,
          inactiveRoutes: Array.from(state.inactiveRoutes),
          includeStopComparison: true,
          logToDb: !skipDbLog
        })
      });
      if (mySeq !== state.querySeq) {
        return;
      }
      hideError();
      state.lastResult = res;
      state.selectedAltIndex = 0;
      renderResultCard(res);
      renderRouteManager();
      renderLiveBar();
      renderActiveMap(shouldFit);
      if (!isLiveMove) {
        refreshQueryHistory();
      }
    } catch (err) {
      if (err.name === "AbortError") {
        return;
      }
      showError(err.message);
    }
  }

  function resetResultCard() {
    setCompactDirectionsMode(true);
    els.resultBadge.className = "result-badge neutral";
    els.resultBadge.textContent = "Ready";
    els.resultMeta.textContent = "Select stops or click the map.";
    els.alternativesBox.classList.add("hidden");
    els.resultDetails.classList.add("hidden");
    els.resultUnreachable.classList.add("hidden");
    els.comparisonBox.classList.add("hidden");
    renderLiveBar();
  }

  function renderResultCard(res) {
    setCompactDirectionsMode(false);
    els.alternativesBox.classList.add("hidden");
    els.resultDetails.classList.add("hidden");
    els.resultUnreachable.classList.add("hidden");
    els.comparisonBox.classList.add("hidden");

    const closureInfo = res.inactiveRoutes.length > 0
      ? `${res.inactiveRoutes.length} route closed`
      : "All routes active";
    els.resultMeta.textContent =
      `${closureInfo} · ${Number(res.queryTimeMs).toFixed(3)} ms`;

    if (!res.reachable) {
      els.resultBadge.className = "result-badge danger";
      els.resultBadge.textContent = "No Route Found";
      els.resultUnreachable.textContent = res.statusNote || "No active route reaches the destination.";
      els.resultUnreachable.classList.remove("hidden");
      return;
    }

    if (res.busCount === 0) {
      els.resultBadge.className = "result-badge success";
      els.resultBadge.textContent = "0 Buses (Same Stop)";
      els.resultDetails.classList.remove("hidden");
      els.summaryRoutes.innerHTML = `<span class="hint-text">None</span>`;
      els.summaryTransfers.innerHTML = `<span class="hint-text">None</span>`;
      els.itineraryList.innerHTML = "";
      const li = document.createElement("li");
      li.textContent = `You are already at "${res.destination}" — no bus needed.`;
      els.itineraryList.appendChild(li);
      renderComparison(res);
      return;
    }

    const active = getDisplayedJourney();
    const alts = res.alternatives || [];
    if (alts.length > 1) {
      els.alternativesBox.classList.remove("hidden");
      els.alternativesList.innerHTML = "";
      alts.forEach((alt, idx) => {
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = `alt-option-btn${idx === state.selectedAltIndex ? " is-active" : ""}`;

        const head = document.createElement("div");
        head.className = "alt-option-head";
        const changeCount = Math.max(0, alt.busCount - 1);
        const busLabel = alt.busCount === 1
          ? "1 bus · Direct"
          : `${alt.busCount} buses · ${changeCount} ${changeCount === 1 ? "change" : "changes"}`;
        const tag = idx === 0 ? "Best Route (Fewest Buses)" : `Option ${idx + 1}`;
        const spanTitle = document.createElement("span");
        spanTitle.textContent = tag;
        const spanBus = document.createElement("span");
        spanBus.textContent = busLabel;
        head.append(spanTitle, spanBus);

        const sub = document.createElement("div");
        sub.className = "alt-option-sub";
        const transfers = (alt.transferStops || []).length > 0
          ? ` · Change at ${alt.transferStops.join(", ")}`
          : " · No bus change";
        sub.textContent = `${(alt.routesUsed || []).join(" \u2192 ")}${transfers}`;

        btn.append(head, sub);
        btn.addEventListener("click", () => {
          state.selectedAltIndex = idx;
          renderResultCard(state.lastResult);
          renderRouteManager();
          renderActiveMap(true);
        });
        els.alternativesList.appendChild(btn);
      });
    }

    const activeChanges = Math.max(0, active.busCount - 1);
    const activeBusText = active.busCount === 1
      ? "1 Bus (Direct)"
      : `${active.busCount} Buses (${activeChanges} ${activeChanges === 1 ? "Change" : "Changes"})`;
    els.resultBadge.className = "result-badge success";
    els.resultBadge.textContent = active.isSelectedAlternative
      ? `Option ${state.selectedAltIndex + 1} · ${activeBusText}`
      : activeBusText;
    els.resultDetails.classList.remove("hidden");

    els.summaryRoutes.innerHTML = "";
    active.routesUsed.forEach((routeName, idx) => {
      if (idx > 0) {
        const arrow = document.createElement("span");
        arrow.className = "chain-arrow";
        arrow.textContent = "\u2192";
        els.summaryRoutes.appendChild(arrow);
      }
      const pill = document.createElement("span");
      pill.className = "route-pill";
      pill.style.background = state.routeColors.get(routeName) || "#1a73e8";
      pill.textContent = routeName;
      els.summaryRoutes.appendChild(pill);
    });

    els.summaryTransfers.innerHTML = "";
    if (active.transferStops.length === 0) {
      const direct = document.createElement("span");
      direct.className = "hint-text";
      direct.textContent = "No changes (Direct)";
      els.summaryTransfers.appendChild(direct);
    } else {
      active.transferStops.forEach((stop, idx) => {
        if (idx > 0) {
          const arrow = document.createElement("span");
          arrow.className = "chain-arrow";
          arrow.textContent = "\u2192";
          els.summaryTransfers.appendChild(arrow);
        }
        const pill = document.createElement("span");
        pill.className = "transfer-pill";
        pill.textContent = stop;
        els.summaryTransfers.appendChild(pill);
      });
    }

    els.itineraryList.innerHTML = "";
    const legs = active.legs || [];
    const summarizeLongTimeline = legs.length > 40;
    const renderLegItem = (leg, idx) => {
      const li = document.createElement("li");
      const stopSlice = summarizeLongTimeline
        ? [leg.boardStop, leg.alightStop]
        : getLegStopSlice(leg.routeName, leg.boardStop, leg.alightStop);
      const stopCount = stopSlice.length - 1;

      const mainLine = document.createElement("div");
      mainLine.className = "leg-main";
      const busStrong = document.createElement("strong");
      busStrong.textContent = leg.routeName;
      mainLine.append("Take ", busStrong, ` from ${leg.boardStop}`);
      if (!summarizeLongTimeline && stopSlice.length >= 2) {
        const sp = document.createElement("span");
        sp.className = "hint-text";
        sp.textContent = ` · ${stopCount} ${stopCount === 1 ? "stop" : "stops"}`;
        mainLine.appendChild(sp);
      }

      const subLine = document.createElement("div");
      subLine.className = "leg-sub";
      if (idx < legs.length - 1) {
        subLine.textContent = `Get off at ${leg.alightStop} and switch to ${legs[idx + 1].routeName}`;
      } else {
        subLine.textContent = `Get off at ${leg.alightStop} (Your destination)`;
      }

      li.append(mainLine, subLine);
      els.itineraryList.appendChild(li);
    };

    if (!summarizeLongTimeline) {
      legs.forEach(renderLegItem);
    } else {
      for (let i = 0; i < 12; i++) {
        renderLegItem(legs[i], i);
      }
      const mid = document.createElement("li");
      mid.textContent = `... ${legs.length - 24} intermediate bus legs (${legs[12].boardStop} \u2192 ${legs[legs.length - 12].boardStop}) ...`;
      els.itineraryList.appendChild(mid);
      for (let i = legs.length - 12; i < legs.length; i++) {
        renderLegItem(legs[i], i);
      }
    }

    renderComparison(res);
  }

  function renderComparison(res) {
    const cmp = res.stopComparison;
    if (!cmp) return;
    els.comparisonBox.classList.remove("hidden");
    els.comparisonText.innerHTML = "";

    if (cmp.skippedForScale) {
      els.comparisonTitle.textContent = "Fewest Bus Changes";
      els.comparisonTag.textContent = "Large Network";
      els.comparisonText.textContent =
        "Selected the trip with the fewest bus changes across all active services.";
      return;
    }
    if (!cmp.reachable) {
      els.comparisonBox.classList.add("hidden");
      return;
    }
    if (res.busCount === 0) {
      els.comparisonTitle.textContent = "No Bus Needed";
      els.comparisonTag.textContent = "Same Stop";
      els.comparisonText.textContent =
        `Your start and destination are the same stop (${res.destination}), so you do not need to board a bus.`;
      return;
    }

    if (cmp.busesUsed > res.busCount) {
      const bestChanges = Math.max(0, res.busCount - 1);
      const shortChanges = Math.max(0, cmp.busesUsed - 1);
      els.comparisonTitle.textContent = "Why This Takes Fewer Buses";
      els.comparisonTag.textContent = `${res.busCount} ${res.busCount === 1 ? "bus" : "buses"} vs ${cmp.busesUsed}`;

      const cards = document.createElement("div");
      cards.className = "comparison-cards";

      const bestRow = document.createElement("div");
      bestRow.className = "cmp-row is-best";
      const bestTitle = document.createElement("span");
      bestTitle.className = "cmp-row-title";
      bestTitle.textContent =
        `Best Trip: ${res.busCount} ${res.busCount === 1 ? "bus" : "buses"} `
        + `(${bestChanges === 0 ? "Direct, no change" : `${bestChanges} ${bestChanges === 1 ? "change" : "changes"}`})`;
      const bestDesc = document.createElement("span");
      const transferPart = res.transferStops.length > 0
        ? ` and switch only at ${res.transferStops.join(", ")}`
        : " all the way without switching";
      bestDesc.textContent =
        `Stay on ${res.routesUsed.join(" \u2192 ")}${transferPart}, even though the bus passes extra stops on the way.`;
      bestRow.append(bestTitle, bestDesc);

      const shortRow = document.createElement("div");
      shortRow.className = "cmp-row is-shortcut";
      const shortTitle = document.createElement("span");
      shortTitle.className = "cmp-row-title";
      shortTitle.textContent =
        `Fewer-Stops Path: ${cmp.busesUsed} buses (${shortChanges} ${shortChanges === 1 ? "change" : "changes"})`;
      const shortDesc = document.createElement("span");
      shortDesc.textContent =
        `Stopping only at ${cmp.stopSequence.join(" \u2192 ")} skips some stops, `
        + `but forces you to change buses between ${cmp.routePerHop.join(" \u2192 ")}.`;
      shortRow.append(shortTitle, shortDesc);

      cards.append(bestRow, shortRow);

      const note = document.createElement("p");
      note.className = "cmp-note";
      note.textContent =
        "This planner counts how many buses you board (not how many stops you pass), saving you extra waiting and transfers.";

      els.comparisonText.append(cards, note);
    } else {
      els.comparisonTitle.textContent = "How This Route Was Picked";
      if (res.busCount === 1) {
        els.comparisonTag.textContent = "Direct · 1 bus";
        els.comparisonText.textContent =
          `You can stay on ${res.routesUsed[0]} all the way without changing buses, even if it makes stops along the way.`;
      } else {
        const ch = res.busCount - 1;
        els.comparisonTag.textContent = `${res.busCount} buses · ${ch} ${ch === 1 ? "change" : "changes"}`;
        els.comparisonText.textContent =
          `This uses the lowest number of buses (${res.busCount}). Staying on one bus longer avoids extra waiting and transfers.`;
      }
    }
  }

  // ---- Shared Geometry & Leg Slicing ----
  function getLegStopSlice(routeName, boardStop, alightStop) {
    const route = state.routeByName.get(routeName);
    if (!route || route.stops.length < 2) {
      return [boardStop, alightStop];
    }
    const boardIndices = [];
    const alightIndices = [];
    route.stops.forEach((s, idx) => {
      if (s === boardStop) boardIndices.push(idx);
      if (s === alightStop) alightIndices.push(idx);
    });
    if (boardIndices.length === 0 || alightIndices.length === 0) {
      return [boardStop, alightStop];
    }
    let bestLo = boardIndices[0];
    let bestHi = alightIndices[0];
    let bestSpan = Math.abs(bestHi - bestLo);
    for (const bi of boardIndices) {
      for (const ai of alightIndices) {
        const span = Math.abs(ai - bi);
        if (span < bestSpan) {
          bestSpan = span;
          bestLo = bi;
          bestHi = ai;
        }
      }
    }
    if (bestLo <= bestHi) {
      return route.stops.slice(bestLo, bestHi + 1);
    }
    return route.stops.slice(bestHi, bestLo + 1).reverse();
  }

  function computeHighlightedSegments(routes, activeJourney) {
    const highlighted = new Set();
    if (!activeJourney || !activeJourney.reachable || activeJourney.busCount <= 0) {
      return highlighted;
    }
    const routeByName = new Map(routes.map((r) => [r.name, r]));
    (activeJourney.legs || []).forEach((leg) => {
      const route = routeByName.get(leg.routeName);
      if (!route || route.stops.length < 2) return;
      const slice = getLegStopSlice(leg.routeName, leg.boardStop, leg.alightStop);
      for (let i = 0; i + 1 < slice.length; i++) {
        highlighted.add(`${leg.routeName}\u0000${slice[i]}\u0000${slice[i + 1]}`);
        highlighted.add(`${leg.routeName}\u0000${slice[i + 1]}\u0000${slice[i]}`);
      }
    });
    return highlighted;
  }

  function computeLayouts() {
    state.nodePositions.clear();
    state.geoCoords.clear();
    resetViewBox();

    if (state.stops.length > 120 || state.routes.length > 80) {
      return;
    }
    const pos = computeForceLayout(state.stops, state.routes, 920, 520);
    pos.forEach((p, name) => state.nodePositions.set(name, p));
    assignGeoCoords(state.stops, pos);
  }

  function computeGridLayout(stopNames, width, height) {
    const out = new Map();
    const count = stopNames.length;
    if (count === 0) return out;
    const cols = Math.min(20, Math.max(2, Math.ceil(Math.sqrt(count))));
    const rows = Math.ceil(count / cols);
    stopNames.forEach((s, idx) => {
      const row = Math.floor(idx / cols);
      const rawCol = idx % cols;
      const col = row % 2 === 0 ? rawCol : (cols - 1 - rawCol);
      const x = 80 + (cols === 1 ? (width - 160) / 2 : (col / (cols - 1)) * (width - 160));
      const y = 70 + (rows === 1 ? (height - 140) / 2 : (row / (rows - 1)) * (height - 140));
      out.set(s, { x, y });
    });
    return out;
  }

  function computeForceLayout(stopNames, routes, width, height) {
    if (stopNames.length > 60) {
      return computeGridLayout(stopNames, width, height);
    }
    const out = new Map();
    const n = stopNames.length;
    if (n === 0) return out;
    const cx = width / 2;
    const cy = height / 2;
    const radius = Math.min(width, height) * 0.36;

    const indexByName = new Map();
    const pos = stopNames.map((name, i) => {
      indexByName.set(name, i);
      const angle = (2 * Math.PI * i) / n - Math.PI / 2;
      return {
        name,
        x: cx + radius * Math.cos(angle),
        y: cy + radius * Math.sin(angle),
        vx: 0,
        vy: 0
      };
    });

    if (n === 1) {
      out.set(pos[0].name, { x: cx, y: cy });
      return out;
    }

    const edgePairs = [];
    const seenPairs = new Set();
    routes.forEach((route) => {
      for (let i = 0; i + 1 < route.stops.length; i++) {
        const u = indexByName.get(route.stops[i]);
        const v = indexByName.get(route.stops[i + 1]);
        if (u === undefined || v === undefined || u === v) continue;
        const key = u < v ? `${u}:${v}` : `${v}:${u}`;
        if (!seenPairs.has(key)) {
          seenPairs.add(key);
          edgePairs.push([u, v]);
        }
      }
    });

    const idealLen = Math.max(70, Math.min(145, 520 / Math.sqrt(n)));
    const iterations = n <= 30 ? 150 : 90;

    for (let iter = 0; iter < iterations; iter++) {
      const cooling = 1 - iter / iterations;
      for (let i = 0; i < n; i++) {
        for (let j = i + 1; j < n; j++) {
          const dx = pos[i].x - pos[j].x;
          const dy = pos[i].y - pos[j].y;
          const distSq = dx * dx + dy * dy + 0.01;
          const dist = Math.sqrt(distSq);
          const repulse = (idealLen * idealLen * 0.65) / distSq;
          const fx = (dx / dist) * repulse;
          const fy = (dy / dist) * repulse;
          pos[i].vx += fx;
          pos[i].vy += fy;
          pos[j].vx -= fx;
          pos[j].vy -= fy;
        }
      }

      for (const [u, v] of edgePairs) {
        const dx = pos[v].x - pos[u].x;
        const dy = pos[v].y - pos[u].y;
        const dist = Math.sqrt(dx * dx + dy * dy) + 0.01;
        const attract = (dist - idealLen) * 0.06;
        const fx = (dx / dist) * attract;
        const fy = (dy / dist) * attract;
        pos[u].vx += fx;
        pos[u].vy += fy;
        pos[v].vx -= fx;
        pos[v].vy -= fy;
      }

      for (let i = 0; i < n; i++) {
        pos[i].vx += (cx - pos[i].x) * 0.012;
        pos[i].vy += (cy - pos[i].y) * 0.012;
        pos[i].x = Math.max(60, Math.min(width - 60, pos[i].x + pos[i].vx * 0.25 * cooling));
        pos[i].y = Math.max(52, Math.min(height - 52, pos[i].y + pos[i].vy * 0.25 * cooling));
        pos[i].vx *= 0.5;
        pos[i].vy *= 0.5;
      }
    }

    pos.forEach((p) => out.set(p.name, { x: p.x, y: p.y }));
    return out;
  }

  function assignGeoCoords(stopNames, layoutPos) {
    const centerLat = 12.9716;
    const centerLng = 77.5946;
    stopNames.forEach((name) => {
      if (state.customDraggedCoords[name]) {
        state.geoCoords.set(name, state.customDraggedCoords[name]);
      } else if (state.geocodedCoords[name]) {
        state.geoCoords.set(name, state.geocodedCoords[name]);
      } else if (KNOWN_GEO_COORDS[name]) {
        state.geoCoords.set(name, KNOWN_GEO_COORDS[name]);
      } else {
        const p = layoutPos.get(name) || { x: 460, y: 260 };
        const lat = centerLat + ((260 - p.y) / 260) * 0.065;
        const lng = centerLng + ((p.x - 460) / 460) * 0.085;
        state.geoCoords.set(name, [lat, lng]);
      }
    });
  }

  async function geocodeUnknownStops(stopNames) {
    const unknown = stopNames.filter((name) =>
      name
      && !state.customDraggedCoords[name]
      && !state.geocodedCoords[name]
      && !KNOWN_GEO_COORDS[name]
      && !state.geocodingInFlight.has(name)
    );
    if (unknown.length === 0) return;

    let updatedAny = false;
    for (const name of unknown.slice(0, 6)) {
      state.geocodingInFlight.add(name);
      try {
        const q = encodeURIComponent(`${name}, Karnataka, India`);
        const resp = await fetch(
          `https://nominatim.openstreetmap.org/search?format=json&limit=1&q=${q}`,
          { headers: { Accept: "application/json" } }
        );
        if (resp.ok) {
          const hits = await resp.json();
          if (Array.isArray(hits) && hits.length > 0) {
            const lat = parseFloat(hits[0].lat);
            const lng = parseFloat(hits[0].lon);
            if (!Number.isNaN(lat) && !Number.isNaN(lng)) {
              state.geocodedCoords[name] = [lat, lng];
              state.geoCoords.set(name, [lat, lng]);
              updatedAny = true;
            }
          }
        }
      } catch (_) {
        // Offline or blocked nominatim falls back seamlessly to layout coords
      } finally {
        state.geocodingInFlight.delete(name);
      }
    }
    if (updatedAny) {
      renderActiveMap(true);
    }
  }

  // ---- Active Map Dispatcher ----
  function renderActiveMap(shouldFit) {
    els.mapScaleBanner.classList.add("hidden");
    if (state.mapMode === "street" && leafletMap) {
      renderLeafletMap(shouldFit);
    } else {
      renderSchematicSvg();
    }
  }

  function getSubgraphForLargeNetwork() {
    const res = getDisplayedJourney();
    if (!res || !res.reachable || res.busCount === 0) {
      return {
        stops: [],
        routes: [],
        banner: `Large network (${state.routes.length} routes, ${state.stops.length} unique stops). Run a query to visualize the active journey subgraph.`
      };
    }

    const subStops = [];
    const seenStops = new Set();
    res.legs.forEach((leg) => {
      const slice = res.busCount <= 8
        ? getLegStopSlice(leg.routeName, leg.boardStop, leg.alightStop)
        : [leg.boardStop, leg.alightStop];
      slice.forEach((s) => {
        if (!seenStops.has(s)) {
          seenStops.add(s);
          subStops.push(s);
        }
      });
    });

    const subRoutes = res.legs.map((leg) => ({
      name: leg.routeName,
      stops: res.busCount <= 8
        ? getLegStopSlice(leg.routeName, leg.boardStop, leg.alightStop)
        : [leg.boardStop, leg.alightStop]
    }));

    return {
      stops: subStops,
      routes: subRoutes,
      banner: `Large network (${state.routes.length} routes): displaying ${subStops.length} key stops along the ${res.busCount}-bus journey.`
    };
  }

  // ---- OSRM Real Road Geometry Helpers (Visual polyline snapping only) ----
  function buildRoadCacheKey(waypoints) {
    return waypoints.map((c) => `${Number(c[0]).toFixed(4)},${Number(c[1]).toFixed(4)}`).join(";");
  }

  async function fetchLegRoadCoordinates(waypoints, cacheKey) {
    if (!Array.isArray(waypoints) || waypoints.length < 2) return null;
    if (Array.isArray(state.roadGeomCache[cacheKey])) {
      return state.roadGeomCache[cacheKey];
    }
    if (state.roadGeomInFlight.has(cacheKey)) {
      return state.roadGeomInFlight.get(cacheKey);
    }

    const promise = (async () => {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 6500);
      try {
        const coordParam = waypoints.map((c) => `${c[1].toFixed(5)},${c[0].toFixed(5)}`).join(";");
        const url = `https://router.project-osrm.org/route/v1/driving/${coordParam}?overview=full&geometries=geojson`;
        const resp = await fetch(url, { signal: controller.signal });
        if (!resp.ok) return null;
        const data = await resp.json();
        const coords = data && data.code === "Ok" && data.routes && data.routes[0] && data.routes[0].geometry && data.routes[0].geometry.coordinates;
        if (!Array.isArray(coords) || coords.length < 2) return null;
        const latLngs = coords.map((pt) => [Number(pt[1].toFixed(5)), Number(pt[0].toFixed(5))]);
        saveRoadGeomEntry(cacheKey, latLngs);
        return latLngs;
      } catch {
        return null;
      } finally {
        clearTimeout(timer);
        state.roadGeomInFlight.delete(cacheKey);
      }
    })();

    state.roadGeomInFlight.set(cacheKey, promise);
    return promise;
  }

  // ---- Live Location Tracking & Moving Route Updates ----
  function haversineKm(a, b) {
    if (!a || !b) return Infinity;
    const toRad = (deg) => (deg * Math.PI) / 180;
    const dLat = toRad(b[0] - a[0]);
    const dLng = toRad(b[1] - a[1]);
    const lat1 = toRad(a[0]);
    const lat2 = toRad(b[0]);
    const h = Math.sin(dLat / 2) ** 2 + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLng / 2) ** 2;
    return 6371 * 2 * Math.asin(Math.min(1, Math.sqrt(h)));
  }

  function getBestStopCoord(name) {
    if (!name) return null;
    if (state.customDraggedCoords[name]) return state.customDraggedCoords[name];
    if (state.geocodedCoords[name]) return state.geocodedCoords[name];
    if (KNOWN_GEO_COORDS[name]) return KNOWN_GEO_COORDS[name];
    if (state.geoCoords.has(name)) return state.geoCoords.get(name);
    return null;
  }

  function findNearestStop(lat, lng, candidateList) {
    const pos = [lat, lng];
    const hasCustomList = Array.isArray(candidateList) && candidateList.length > 0;
    const stopsPool = hasCustomList
      ? candidateList
      : state.stops.filter((s) =>
        Boolean(state.customDraggedCoords[s] || state.geocodedCoords[s] || KNOWN_GEO_COORDS[s])
      );
    const effectivePool = stopsPool.length > 0 ? stopsPool : state.stops;

    let bestStop = null;
    let bestCoord = null;
    let bestKm = Infinity;
    effectivePool.forEach((name) => {
      const c = getBestStopCoord(name);
      if (!c) return;
      const d = haversineKm(pos, c);
      if (d < bestKm) {
        bestKm = d;
        bestStop = name;
        bestCoord = c;
      }
    });
    return bestStop ? { stop: bestStop, coord: bestCoord, km: bestKm } : null;
  }

  function formatDistLabel(km) {
    if (!Number.isFinite(km)) return "";
    return km < 1 ? `${Math.round(km * 1000)} m` : `${km.toFixed(1)} km`;
  }

  function renderLiveMarker(lat, lng, accuracyM) {
    if (!leafletMap || !leafletLocationLayer) return;
    const pos = [lat, lng];
    const clampedAcc = Math.max(20, Math.min(accuracyM || 30, 1500));

    if (state.live.accuracyCircle && leafletLocationLayer.hasLayer(state.live.accuracyCircle)) {
      state.live.accuracyCircle.setLatLng(pos).setRadius(clampedAcc);
    } else {
      state.live.accuracyCircle = window.L.circle(pos, {
        radius: clampedAcc,
        color: "#1a73e8",
        weight: 1,
        opacity: 0.45,
        fillColor: "#4285f4",
        fillOpacity: 0.14
      }).addTo(leafletLocationLayer);
    }

    if (state.live.marker && leafletLocationLayer.hasLayer(state.live.marker)) {
      state.live.marker.setLatLng(pos);
    } else {
      const icon = window.L.divIcon({
        className: "gm-leaflet-live-wrap",
        html: `<div class="live-user-pin"></div>`,
        iconSize: [16, 16],
        iconAnchor: [8, 8]
      });
      state.live.marker = window.L.marker(pos, {
        icon,
        zIndexOffset: 900,
        interactive: true
      }).addTo(leafletLocationLayer);
      state.live.marker.bindTooltip("Your live location", { direction: "top", offset: [0, -10] });
    }
  }

  function showArrivalBanner(msg) {
    if (!els.arrivalBanner || !els.arrivalBannerText) return;
    els.arrivalBannerText.textContent = msg;
    els.arrivalBanner.classList.remove("hidden");
  }

  function hideArrivalBanner() {
    if (!els.arrivalBanner) return;
    els.arrivalBanner.classList.add("hidden");
  }

  function endJourneyOnArrival(destName) {
    stopLiveTracking({ keepDot: false });
    els.inputSource.value = "";
    els.inputDest.value = "";
    clearDisplayedRoute({ keepArrivalBanner: true });
    showArrivalBanner(`Reached ${destName || "destination"} — Journey ended automatically.`);
  }

  function renderLiveBar() {
    const live = state.live;
    const isRunning = live.mode === "gps" || live.mode === "sim";
    const isLocateOrError = live.mode === "locate" || Boolean(live.errorMsg);
    const active = getDisplayedJourney();
    const canShowRouteControls = !isRunning
      && !live.arrived
      && Boolean(active && active.reachable && active.busCount > 0)
      && !state.isTruncatedPreview
      && (active.legs || []).length <= 12;

    if (els.btnMyLocation) {
      els.btnMyLocation.classList.toggle("is-active", live.mode === "locate" || live.mode === "gps");
    }
    if (els.liveControlsBar) {
      els.liveControlsBar.classList.toggle("hidden", !canShowRouteControls);
    }
    if (!els.liveStatusBar) return;

    if (!isRunning && !live.arrived && !isLocateOrError) {
      els.liveStatusBar.classList.add("hidden");
      els.liveStatusBar.classList.remove("is-arrived", "is-error");
      return;
    }

    els.liveStatusBar.classList.remove("hidden");
    els.liveStatusBar.classList.toggle("is-arrived", Boolean(live.arrived));
    els.liveStatusBar.classList.toggle("is-error", Boolean(live.errorMsg && !isRunning));
    if (els.btnLiveRecenter) {
      els.btnLiveRecenter.classList.toggle("hidden", !isRunning || live.followCamera || !live.userLatLng);
    }
    if (els.btnLiveStop) {
      els.btnLiveStop.textContent = live.arrived
        ? "Done"
        : ((isLocateOrError && !isRunning) ? "Clear" : "End Route");
    }
  }

  function stopLiveTracking(opts = {}) {
    const keepDot = Boolean(opts && opts.keepDot);
    if (state.live.watchId !== null && navigator.geolocation) {
      navigator.geolocation.clearWatch(state.live.watchId);
      state.live.watchId = null;
    }
    if (state.live.simTimer !== null) {
      clearInterval(state.live.simTimer);
      state.live.simTimer = null;
    }
    if (state.live.autoEndTimer !== null) {
      clearTimeout(state.live.autoEndTimer);
      state.live.autoEndTimer = null;
    }
    state.live.mode = "off";
    state.live.simFrames = [];
    state.live.simIndex = 0;
    state.live.simStopOrder = [];
    state.live.nearestStop = null;
    state.live.nearestKm = 0;
    state.live.arrived = false;
    state.live.hasZoomedGps = false;
    state.live.errorMsg = "";
    if (!keepDot) {
      state.live.userLatLng = null;
      state.live.marker = null;
      state.live.accuracyCircle = null;
      if (leafletLocationLayer) {
        leafletLocationLayer.clearLayers();
      }
    }
    renderLiveBar();
  }

  async function handleLivePosition(lat, lng, accuracyM, sourceMode, simFrame = null) {
    if (state.live.mode !== sourceMode) return;
    if (sourceMode !== "gps" && sourceMode !== "sim") return;
    state.live.errorMsg = "";
    state.live.userLatLng = [lat, lng];
    state.live.accuracyM = accuracyM || 25;
    renderLiveMarker(lat, lng, state.live.accuracyM);

    if (state.live.followCamera && leafletMap && state.mapMode === "street") {
      if (sourceMode === "gps" && !state.live.hasZoomedGps) {
        state.live.hasZoomedGps = true;
        leafletMap.setView([lat, lng], Math.max(leafletMap.getZoom(), 11), { animate: true });
      } else {
        leafletMap.panTo([lat, lng], { animate: true, duration: 0.25 });
      }
    }

    const dst = els.inputDest.value.trim();
    let candidateStops = null;
    if (sourceMode === "sim" && simFrame) {
      candidateStops = simFrame.pairStops || null;
    }
    const nearest = findNearestStop(lat, lng, candidateStops);
    if (!nearest) {
      renderLiveBar();
      return;
    }

    const isLastSimFrame = sourceMode === "sim" && state.live.simIndex >= state.live.simFrames.length - 1;
    const isNearDestGps = sourceMode === "gps" && dst && nearest.stop === dst && nearest.km <= 0.35;

    if (isLastSimFrame || isNearDestGps) {
      if (state.live.watchId !== null && navigator.geolocation) {
        navigator.geolocation.clearWatch(state.live.watchId);
        state.live.watchId = null;
      }
      if (state.live.simTimer !== null) {
        clearInterval(state.live.simTimer);
        state.live.simTimer = null;
      }
      const arrivedDest = dst || nearest.stop;
      state.live.mode = "off";
      state.live.arrived = true;
      state.live.nearestStop = arrivedDest;
      state.live.nearestKm = nearest.km;
      els.inputSource.value = arrivedDest;
      els.liveStatusTitle.textContent = `Arrived at ${arrivedDest}!`;
      els.liveStatusSub.textContent = "Destination reached — ending journey automatically...";
      renderLiveBar();

      state.live.autoEndTimer = setTimeout(() => {
        endJourneyOnArrival(arrivedDest);
      }, 1500);
      return;
    }

    const prevStop = state.live.nearestStop;
    state.live.nearestStop = nearest.stop;
    state.live.nearestKm = nearest.km;

    els.liveStatusTitle.textContent = sourceMode === "gps" ? "Journey Active (Live GPS)" : "Journey Started";
    const distStr = formatDistLabel(nearest.km);
    if (sourceMode === "sim" && simFrame) {
      els.liveStatusSub.textContent =
        `Near ${nearest.stop} (${distStr}) · Riding ${simFrame.routeName}${dst ? ` \u2192 ${dst}` : ""}`;
    } else {
      els.liveStatusSub.textContent =
        `Near ${nearest.stop} (${distStr})${dst ? ` · Navigating \u2192 ${dst}` : ""}`;
    }
    renderLiveBar();

    if (nearest.stop !== prevStop) {
      els.inputSource.value = nearest.stop;
      if (dst && (!state.lastResult || state.lastResult.source !== nearest.stop || state.lastResult.destination !== dst)) {
        await runQuery(false, { isLiveMove: true, skipDbLog: true });
      }
    }
  }

  function locateMyStopOnce() {
    if (state.live.mode === "gps" || state.live.mode === "sim") {
      return;
    }
    if (state.live.mode === "locate") {
      stopLiveTracking({ keepDot: false });
      return;
    }
    hideArrivalBanner();
    if (!navigator.geolocation) {
      state.live.errorMsg = "Browser GPS is unavailable on this device.";
      els.liveStatusTitle.textContent = "GPS Unavailable";
      els.liveStatusSub.textContent = state.live.errorMsg;
      renderLiveBar();
      return;
    }
    if (state.mapMode !== "street" && leafletMap) {
      switchMapMode("street");
    }
    state.live.mode = "locate";
    els.liveStatusTitle.textContent = "Finding your current stop...";
    els.liveStatusSub.textContent = "Checking your location once (click Start Route after choosing a destination).";
    renderLiveBar();

    navigator.geolocation.getCurrentPosition(
      (pos) => {
        if (state.live.mode !== "locate") return;
        const lat = pos.coords.latitude;
        const lng = pos.coords.longitude;
        state.live.userLatLng = [lat, lng];
        state.live.accuracyM = pos.coords.accuracy || 30;
        renderLiveMarker(lat, lng, state.live.accuracyM);
        if (leafletMap && state.mapMode === "street") {
          leafletMap.setView([lat, lng], Math.max(leafletMap.getZoom(), 12), { animate: true });
        }
        const nearest = findNearestStop(lat, lng, null);
        if (nearest) {
          state.live.nearestStop = nearest.stop;
          state.live.nearestKm = nearest.km;
          els.inputSource.value = nearest.stop;
          els.liveStatusTitle.textContent = `Current stop: ${nearest.stop}`;
          els.liveStatusSub.textContent =
            `${formatDistLabel(nearest.km)} away · Enter destination, click Find Route, then click Start Route.`;
        } else {
          els.liveStatusTitle.textContent = "Location pinned";
          els.liveStatusSub.textContent = "Enter destination, click Find Route, then click Start Route.";
        }
        renderLiveBar();
      },
      (err) => {
        if (state.live.mode !== "locate") return;
        stopLiveTracking({ keepDot: false });
        state.live.errorMsg = err && err.code === 1
          ? "Location access denied — type a starting stop and click Find Route."
          : "Could not read GPS location — type your stops and click Find Route.";
        els.liveStatusTitle.textContent = "Location Unavailable";
        els.liveStatusSub.textContent = state.live.errorMsg;
        renderLiveBar();
      },
      { enableHighAccuracy: true, maximumAge: 5000, timeout: 10000 }
    );
  }

  function startLiveGpsJourney() {
    if (!navigator.geolocation) {
      stopLiveTracking({ keepDot: false });
      state.live.errorMsg = "Browser GPS is unavailable — uncheck 'Live GPS' and click Start Route.";
      els.liveStatusTitle.textContent = "GPS Not Supported";
      els.liveStatusSub.textContent = state.live.errorMsg;
      renderLiveBar();
      return;
    }

    stopLiveTracking({ keepDot: false });
    if (state.mapMode !== "street" && leafletMap) {
      switchMapMode("street");
    }
    state.live.mode = "gps";
    state.live.followCamera = true;
    els.liveStatusTitle.textContent = "Starting Live GPS Journey...";
    els.liveStatusSub.textContent = "Waiting for device GPS movement along your route.";
    renderLiveBar();

    state.live.watchId = navigator.geolocation.watchPosition(
      (pos) => {
        if (state.live.mode !== "gps") return;
        handleLivePosition(
          pos.coords.latitude,
          pos.coords.longitude,
          pos.coords.accuracy || 30,
          "gps"
        );
      },
      (err) => {
        if (state.live.mode !== "gps") return;
        stopLiveTracking({ keepDot: false });
        state.live.errorMsg = err && err.code === 1
          ? "Location permission was denied — uncheck 'Live GPS' and click Start Route."
          : "GPS signal unavailable — uncheck 'Live GPS' and click Start Route.";
        els.liveStatusTitle.textContent = "GPS Unavailable";
        els.liveStatusSub.textContent = state.live.errorMsg;
        renderLiveBar();
      },
      { enableHighAccuracy: true, maximumAge: 3000, timeout: 10000 }
    );
  }

  function startRouteJourney() {
    const active = getDisplayedJourney();
    if (!active || !active.reachable || active.busCount <= 0) return;
    hideArrivalBanner();
    const useRealGps = Boolean(els.chkUseGps && els.chkUseGps.checked);
    if (useRealGps) {
      startLiveGpsJourney();
    } else {
      startSimulatedMove();
    }
  }

  function samplePolylineSegment(points, count) {
    if (!points || points.length === 0) return [];
    if (points.length === 1 || count <= 1) return [points[0]];
    const cum = [0];
    for (let i = 1; i < points.length; i++) {
      cum.push(cum[i - 1] + haversineKm(points[i - 1], points[i]));
    }
    const total = cum[cum.length - 1];
    if (total <= 0) {
      return Array.from({ length: count }, () => points[0]);
    }
    const out = [];
    for (let k = 0; k < count; k++) {
      const target = (k / (count - 1)) * total;
      let idx = 1;
      while (idx < cum.length - 1 && cum[idx] < target) idx++;
      const prevD = cum[idx - 1];
      const segD = Math.max(1e-9, cum[idx] - prevD);
      const t = Math.max(0, Math.min(1, (target - prevD) / segD));
      out.push([
        points[idx - 1][0] + (points[idx][0] - points[idx - 1][0]) * t,
        points[idx - 1][1] + (points[idx][1] - points[idx - 1][1]) * t
      ]);
    }
    return out;
  }

  async function buildSimulationFrames(res) {
    const legs = res && res.reachable && res.busCount > 0 ? (res.legs || []) : [];
    const frames = [];
    const stepsPerSegment = 6;

    for (const leg of legs) {
      const slice = getLegStopSlice(leg.routeName, leg.boardStop, leg.alightStop);
      const stopsWithCoords = [];
      slice.forEach((s) => {
        const c = getBestStopCoord(s);
        if (c) stopsWithCoords.push({ stop: s, coord: c });
      });
      if (stopsWithCoords.length < 2) continue;

      const wpCoords = stopsWithCoords.map((w) => w.coord);
      const cacheKey = wpCoords.length <= 16 ? buildRoadCacheKey(wpCoords) : null;
      let roadPts = cacheKey ? state.roadGeomCache[cacheKey] : null;
      if (!roadPts && cacheKey) {
        roadPts = await fetchLegRoadCoordinates(wpCoords, cacheKey);
      }
      const linePts = Array.isArray(roadPts) && roadPts.length >= 2 ? roadPts : wpCoords;

      let lineCursor = 0;
      for (let i = 0; i + 1 < stopsWithCoords.length; i++) {
        const a = stopsWithCoords[i];
        const b = stopsWithCoords[i + 1];
        let bestB = lineCursor;
        let bestBDist = Infinity;
        for (let j = lineCursor; j < linePts.length; j++) {
          const d = haversineKm(linePts[j], b.coord);
          if (d < bestBDist) {
            bestBDist = d;
            bestB = j;
          }
        }
        const subPts = [a.coord, ...linePts.slice(lineCursor, bestB + 1), b.coord];
        const sampled = samplePolylineSegment(subPts, stepsPerSegment);
        const startFrameIdx = frames.length === 0 ? 0 : 1;
        for (let sIdx = startFrameIdx; sIdx < sampled.length; sIdx++) {
          frames.push({
            lat: sampled[sIdx][0],
            lng: sampled[sIdx][1],
            routeName: leg.routeName,
            pairStops: [a.stop, b.stop]
          });
        }
        lineCursor = bestB;
      }
    }
    return frames;
  }

  async function startSimulatedMove() {
    const active = getDisplayedJourney();
    if (!active || !active.reachable || active.busCount <= 0) return;

    stopLiveTracking({ keepDot: false });
    if (state.mapMode !== "street" && leafletMap) {
      switchMapMode("street");
    }

    state.live.mode = "sim";
    state.live.followCamera = true;
    els.liveStatusTitle.textContent = "Starting Route...";
    els.liveStatusSub.textContent = "Preparing road geometry along this route...";
    renderLiveBar();

    const frames = await buildSimulationFrames(active);
    if (state.live.mode !== "sim" || frames.length < 2) {
      stopLiveTracking({ keepDot: false });
      return;
    }

    state.live.simFrames = frames;
    state.live.simIndex = 0;
    await handleLivePosition(frames[0].lat, frames[0].lng, 25, "sim", frames[0]);

    state.live.simTimer = setInterval(() => {
      if (state.live.mode !== "sim") {
        clearInterval(state.live.simTimer);
        state.live.simTimer = null;
        return;
      }
      state.live.simIndex += 1;
      if (state.live.simIndex >= state.live.simFrames.length) {
        state.live.simIndex = state.live.simFrames.length - 1;
      }
      const frame = state.live.simFrames[state.live.simIndex];
      handleLivePosition(frame.lat, frame.lng, 25, "sim", frame);
    }, 130);
  }

  // ---- Leaflet Geographic Map Rendering (Only shows active queried route!) ----
  function renderLeafletMap(shouldFit) {
    if (!leafletMap) return;
    state.roadQuerySeq += 1;
    const currentRoadSeq = state.roadQuerySeq;
    leafletBgLayer.clearLayers();
    leafletHighlightLayer.clearLayers();
    leafletMarkerLayer.clearLayers();

    const res = getDisplayedJourney();
    // Simple clean map with zero dots or routes until user enters a route
    if (!res) {
      return;
    }

    const activeLegs = res.reachable && res.busCount > 0 ? (res.legs || []) : [];
    const collapseIntermediate = activeLegs.length > 12;
    const stopsToDraw = [];
    const seenStops = new Set();

    if (res.reachable && res.busCount === 0) {
      seenStops.add(res.source);
      stopsToDraw.push(res.source);
    } else if (!res.reachable) {
      [res.source, res.destination].forEach((s) => {
        if (s && !seenStops.has(s) && (state.geoCoords.has(s) || KNOWN_GEO_COORDS[s])) {
          seenStops.add(s);
          stopsToDraw.push(s);
        }
      });
    } else {
      activeLegs.forEach((leg) => {
        const slice = collapseIntermediate
          ? [leg.boardStop, leg.alightStop]
          : getLegStopSlice(leg.routeName, leg.boardStop, leg.alightStop);
        slice.forEach((s) => {
          if (!seenStops.has(s)) {
            seenStops.add(s);
            stopsToDraw.push(s);
          }
        });
      });
    }

    if (stopsToDraw.length === 0) {
      return;
    }

    if (collapseIntermediate || state.routes.length > 80 || state.stops.length > 120) {
      els.mapScaleBanner.textContent =
        `Scale mode (${state.routes.length} routes, ${state.stops.length} stops): displaying ${stopsToDraw.length} stops along the ${res.busCount}-bus journey.`;
      els.mapScaleBanner.classList.remove("hidden");
    }

    if (stopsToDraw.length <= 25) {
      geocodeUnknownStops(stopsToDraw);
    }

    const coordsMap = new Map();
    const fallbackLayout = stopsToDraw.length > 60
      ? computeGridLayout(stopsToDraw, 920, 520)
      : computeForceLayout(stopsToDraw, [], 920, 520);
    stopsToDraw.forEach((name) => {
      if (state.customDraggedCoords[name]) {
        coordsMap.set(name, state.customDraggedCoords[name]);
      } else if (state.geocodedCoords[name]) {
        coordsMap.set(name, state.geocodedCoords[name]);
      } else if (KNOWN_GEO_COORDS[name]) {
        coordsMap.set(name, KNOWN_GEO_COORDS[name]);
      } else if (state.geoCoords.has(name)) {
        coordsMap.set(name, state.geoCoords.get(name));
      } else {
        const p = fallbackLayout.get(name) || { x: 460, y: 260 };
        coordsMap.set(name, [
          12.9716 + ((260 - p.y) / 260) * 0.065,
          77.5946 + ((p.x - 460) / 460) * 0.085
        ]);
      }
    });

    const transferSet = new Set(res.reachable ? res.transferStops : []);
    const srcStop = res.source;
    const dstStop = res.destination;
    const snapToRoads = !collapseIntermediate && activeLegs.length <= 6;
    const pendingRoadLegs = [];

    // 1. Draw ONLY the traveled route segments of the entered query (snapped to real OSRM roads)
    activeLegs.forEach((leg) => {
      const slice = collapseIntermediate
        ? [leg.boardStop, leg.alightStop]
        : getLegStopSlice(leg.routeName, leg.boardStop, leg.alightStop);
      const color = state.routeColors.get(leg.routeName) || "#1a73e8";

      const waypoints = [];
      slice.forEach((stopName) => {
        const pt = coordsMap.get(stopName);
        if (!pt) return;
        const prev = waypoints[waypoints.length - 1];
        if (!prev || prev[0] !== pt[0] || prev[1] !== pt[1]) {
          waypoints.push(pt);
        }
      });
      if (waypoints.length < 2) return;

      const cacheKey = snapToRoads && waypoints.length <= 16 ? buildRoadCacheKey(waypoints) : null;
      const cachedRoad = cacheKey ? state.roadGeomCache[cacheKey] : null;
      const initialPts = Array.isArray(cachedRoad) && cachedRoad.length >= 2 ? cachedRoad : waypoints;

      let bgPoly = null;
      if (!collapseIntermediate) {
        bgPoly = window.L.polyline(initialPts, {
          color: "#ffffff",
          weight: 9,
          opacity: 0.95,
          lineCap: "round",
          lineJoin: "round"
        }).addTo(leafletHighlightLayer);
      }

      const fgPoly = window.L.polyline(initialPts, {
        color,
        weight: collapseIntermediate ? 4 : 5.5,
        opacity: 0.98,
        lineCap: "round",
        lineJoin: "round"
      }).addTo(leafletHighlightLayer);
      fgPoly.bindTooltip(`${leg.routeName}: ${leg.boardStop} → ${leg.alightStop}`, { sticky: true });

      if (cacheKey && !cachedRoad) {
        pendingRoadLegs.push({ bgPoly, fgPoly, waypoints, cacheKey });
      }
    });

    if (pendingRoadLegs.length > 0) {
      pendingRoadLegs.forEach((entry) => {
        fetchLegRoadCoordinates(entry.waypoints, entry.cacheKey).then((roadPts) => {
          if (state.roadQuerySeq !== currentRoadSeq || state.mapMode !== "street" || !leafletMap || !roadPts) {
            return;
          }
          if (entry.bgPoly && leafletHighlightLayer.hasLayer(entry.bgPoly)) {
            entry.bgPoly.setLatLngs(roadPts);
          }
          if (entry.fgPoly && leafletHighlightLayer.hasLayer(entry.fgPoly)) {
            entry.fgPoly.setLatLngs(roadPts);
          }
        });
      });
    }

    // 2. Draw ONLY the stops belonging to the queried journey (or key caps on 400-bus scale paths)
    const maxPinsOnMap = 120;
    const step = stopsToDraw.length > maxPinsOnMap
      ? Math.ceil(stopsToDraw.length / maxPinsOnMap)
      : 1;
    stopsToDraw.forEach((name, idx) => {
      const isSrc = name === srcStop;
      const isDst = name === dstStop;
      const isTransfer = transferSet.has(name);
      if (step > 1 && !isSrc && !isDst && idx % step !== 0) {
        return;
      }
      const coord = coordsMap.get(name);
      if (!coord) return;

      const pinClass = isSrc
        ? "stop-pin is-src"
        : (isDst ? "stop-pin is-dst" : (isTransfer ? "stop-pin is-transfer" : "stop-pin"));

      const iconSize = (isSrc || isDst || isTransfer) ? 20 : 14;
      const divIcon = window.L.divIcon({
        className: "gm-leaflet-stop",
        html: `<div class="${pinClass}"></div>`,
        iconSize: [iconSize, iconSize],
        iconAnchor: [iconSize / 2, iconSize / 2]
      });

      const marker = window.L.marker(coord, {
        icon: divIcon,
        draggable: true,
        zIndexOffset: (isSrc || isDst || isTransfer) ? 500 : 100
      }).addTo(leafletMarkerLayer);

      const showPermanentLabel = isSrc || isDst || isTransfer
        || stopsToDraw.length <= 14
        || (leafletMap && leafletMap.getZoom() >= 9);
      marker.bindTooltip(name, {
        permanent: showPermanentLabel,
        direction: "top",
        offset: [0, -10],
        className: "gm-stop-label"
      });

      marker.on("click", () => {
        marker.bindPopup(buildLeafletPopupNode(name), { maxWidth: 270 }).openPopup();
      });

      marker.on("dragend", (e) => {
        const pos = e.target.getLatLng();
        state.geoCoords.set(name, [pos.lat, pos.lng]);
        saveCustomDraggedCoord(name, pos.lat, pos.lng);
        renderLeafletMap(false);
      });
    });

    if (shouldFit) {
      fitCurrentMapView(coordsMap, stopsToDraw, res);
    }
  }

  function buildLeafletPopupNode(stopName) {
    const wrap = document.createElement("div");
    wrap.className = "map-popup-card";

    const title = document.createElement("div");
    title.className = "map-popup-title";
    title.textContent = stopName;

    const routesWrap = document.createElement("div");
    routesWrap.className = "map-popup-routes";
    const serving = state.routes.filter((r) => r.stops.includes(stopName));
    serving.slice(0, 12).forEach((r) => {
      const isClosed = state.inactiveRoutes.has(r.name);
      const badge = document.createElement("button");
      badge.type = "button";
      badge.className = "route-pill popover-route-btn";
      badge.style.background = isClosed
        ? "#dc2626"
        : (state.routeColors.get(r.name) || "#1a73e8");
      badge.title = isClosed ? `Click to enable ${r.name}` : `Click to close ${r.name}`;
      badge.textContent = isClosed ? `${r.name} (closed)` : r.name;
      badge.addEventListener("click", () => {
        if (state.inactiveRoutes.has(r.name)) {
          state.inactiveRoutes.delete(r.name);
        } else {
          state.inactiveRoutes.add(r.name);
        }
        renderRouteManager();
        syncClosuresToDb();
        runQuery(false);
        leafletMap.closePopup();
      });
      routesWrap.appendChild(badge);
    });

    const actions = document.createElement("div");
    actions.className = "map-popup-actions";
    const srcBtn = document.createElement("button");
    srcBtn.type = "button";
    srcBtn.className = "btn-primary-sm";
    srcBtn.textContent = "Directions from here";
    srcBtn.addEventListener("click", () => {
      els.inputSource.value = stopName;
      leafletMap.closePopup();
      runQuery(true);
    });

    const dstBtn = document.createElement("button");
    dstBtn.type = "button";
    dstBtn.className = "btn-secondary-sm";
    dstBtn.textContent = "Directions to here";
    dstBtn.addEventListener("click", () => {
      els.inputDest.value = stopName;
      leafletMap.closePopup();
      runQuery(true);
    });

    actions.append(srcBtn, dstBtn);
    wrap.append(title, routesWrap, actions);
    return wrap;
  }

  function fitCurrentMapView(coordsMapArg, stopsArg, resArg) {
    if (state.mapMode !== "street" || !leafletMap) {
      resetViewBox();
      return;
    }
    const coordsMap = coordsMapArg || state.geoCoords;
    const res = resArg || getDisplayedJourney();
    let targetCoords = [];

    if (res && res.reachable && res.busCount > 0) {
      const legs = res.legs || [];
      if (legs.length > 12) {
        legs.forEach((leg) => {
          const c1 = coordsMap.get(leg.boardStop);
          const c2 = coordsMap.get(leg.alightStop);
          if (c1) targetCoords.push(c1);
          if (c2) targetCoords.push(c2);
        });
      } else {
        legs.forEach((leg) => {
          getLegStopSlice(leg.routeName, leg.boardStop, leg.alightStop).forEach((s) => {
            const c = coordsMap.get(s);
            if (c) targetCoords.push(c);
          });
        });
      }
    }
    if (targetCoords.length === 0) {
      const list = stopsArg || state.stops;
      list.forEach((s) => {
        const c = coordsMap.get(s);
        if (c) targetCoords.push(c);
      });
    }
    if (targetCoords.length === 0) return;

    const bounds = window.L.latLngBounds(targetCoords);
    const span = Math.max(
      Math.abs(bounds.getNorth() - bounds.getSouth()),
      Math.abs(bounds.getEast() - bounds.getWest())
    );
    const panelOpen = !els.directionsPanel.classList.contains("hidden");
    leafletMap.fitBounds(bounds, {
      paddingTopLeft: panelOpen && window.innerWidth > 860 ? [425, 95] : [50, 95],
      paddingBottomRight: [55, 65],
      maxZoom: span > 0.6 ? 9 : 14
    });
  }

  function fitAllStopsView(coordsMapArg, stopsArg) {
    if (state.mapMode !== "street" || !leafletMap) {
      resetViewBox();
      return;
    }
    const coordsMap = coordsMapArg || state.geoCoords;
    const list = stopsArg || state.stops;
    const targetCoords = [];
    list.forEach((s) => {
      const c = coordsMap.get(s);
      if (c) targetCoords.push(c);
    });
    if (targetCoords.length === 0) return;

    const bounds = window.L.latLngBounds(targetCoords);
    const panelOpen = !els.directionsPanel.classList.contains("hidden");
    leafletMap.fitBounds(bounds, {
      paddingTopLeft: panelOpen && window.innerWidth > 860 ? [425, 95] : [45, 95],
      paddingBottomRight: [55, 65],
      maxZoom: 13
    });
  }

  // ---- Schematic SVG Mode (Only shows active queried route!) ----
  function renderSchematicSvg() {
    els.layerEdges.innerHTML = "";
    els.layerHighlight.innerHTML = "";
    els.layerNodes.innerHTML = "";

    const res = getDisplayedJourney();
    if (!res) {
      return;
    }

    const sub = getSubgraphForLargeNetwork();
    if (sub.stops.length === 0) {
      if (res.reachable && res.busCount === 0) {
        drawSchematic([res.source], [], new Map([[res.source, { x: 460, y: 260 }]]));
      }
      return;
    }
    const subPos = computeForceLayout(sub.stops, sub.routes, 920, 520);
    drawSchematic(sub.stops, sub.routes, subPos);
  }

  function drawSchematic(stopNames, routes, positions) {
    const res = getDisplayedJourney();
    const highlightedSegs = computeHighlightedSegments(routes, res);
    const transferSet = new Set(res && res.reachable ? res.transferStops : []);
    const srcStop = res ? res.source : null;
    const dstStop = res ? res.destination : null;

    const pairBuckets = new Map();
    const segments = [];

    routes.forEach((route) => {
      for (let i = 0; i + 1 < route.stops.length; i++) {
        const a = route.stops[i];
        const b = route.stops[i + 1];
        if (!positions.has(a) || !positions.has(b) || a === b) continue;
        const key = a < b ? `${a}\u0000${b}` : `${b}\u0000${a}`;
        const bucket = pairBuckets.get(key) || [];
        const slot = bucket.length;
        const seg = { routeName: route.name, a, b, key, slot };
        bucket.push(seg);
        pairBuckets.set(key, bucket);
        segments.push(seg);
      }
    });

    segments.forEach((seg) => {
      const p1 = positions.get(seg.a);
      const p2 = positions.get(seg.b);
      const totalInPair = pairBuckets.get(seg.key).length;
      const offsetIndex = seg.slot - (totalInPair - 1) / 2;
      const offsetAmount = offsetIndex * 16;

      const dx = p2.x - p1.x;
      const dy = p2.y - p1.y;
      const len = Math.hypot(dx, dy) || 1;
      const flip = seg.a < seg.b ? 1 : -1;
      const nx = (-dy / len) * flip;
      const ny = (dx / len) * flip;
      const cx = (p1.x + p2.x) / 2 + nx * offsetAmount;
      const cy = (p1.y + p2.y) / 2 + ny * offsetAmount;

      const closed = state.inactiveRoutes.has(seg.routeName);
      const isSelected = !closed && highlightedSegs.has(`${seg.routeName}\u0000${seg.a}\u0000${seg.b}`);
      const hasJourney = Boolean(res && res.reachable && res.busCount > 0);
      const color = closed ? "#ef4444" : (state.schematicColors.get(seg.routeName) || "#38bdf8");

      const path = document.createElementNS("http://www.w3.org/2000/svg", "path");
      path.setAttribute("d", `M ${p1.x.toFixed(1)} ${p1.y.toFixed(1)} Q ${cx.toFixed(1)} ${cy.toFixed(1)} ${p2.x.toFixed(1)} ${p2.y.toFixed(1)}`);
      path.setAttribute("fill", "none");
      path.setAttribute("stroke", color);
      path.setAttribute("stroke-linecap", "round");

      if (closed) {
        path.setAttribute("stroke-width", "2.2");
        path.setAttribute("stroke-dasharray", "6 5");
        path.setAttribute("opacity", "0.75");
        els.layerEdges.appendChild(path);
      } else if (isSelected) {
        path.setAttribute("stroke-width", "4.5");
        path.setAttribute("opacity", "0.98");
        path.setAttribute("filter", "url(#glow)");
        els.layerHighlight.appendChild(path);
      } else {
        path.setAttribute("stroke-width", "2.5");
        path.setAttribute("opacity", hasJourney ? "0.24" : "0.72");
        els.layerEdges.appendChild(path);
      }
    });

    stopNames.forEach((name) => {
      const p = positions.get(name);
      if (!p) return;
      const isSrc = name === srcStop;
      const isDst = name === dstStop;
      const isTransfer = transferSet.has(name);

      const g = document.createElementNS("http://www.w3.org/2000/svg", "g");
      g.setAttribute("transform", `translate(${p.x.toFixed(1)}, ${p.y.toFixed(1)})`);
      g.style.cursor = "pointer";

      const hitArea = document.createElementNS("http://www.w3.org/2000/svg", "circle");
      hitArea.setAttribute("r", "18");
      hitArea.setAttribute("fill", "transparent");
      g.appendChild(hitArea);

      if (isTransfer || isSrc || isDst) {
        const halo = document.createElementNS("http://www.w3.org/2000/svg", "circle");
        halo.setAttribute("r", "14");
        halo.setAttribute("fill", "none");
        halo.setAttribute("stroke", isTransfer ? "#f59e0b" : (isSrc ? "#22c55e" : "#38bdf8"));
        halo.setAttribute("stroke-width", "2.2");
        halo.style.pointerEvents = "none";
        g.appendChild(halo);
      }

      const circle = document.createElementNS("http://www.w3.org/2000/svg", "circle");
      circle.setAttribute("r", (isSrc || isDst || isTransfer) ? "9" : "7");
      circle.setAttribute(
        "fill",
        isSrc ? "#22c55e" : (isDst ? "#38bdf8" : (isTransfer ? "#f59e0b" : "#e2e8f0"))
      );
      circle.setAttribute("stroke", "#0b1120");
      circle.setAttribute("stroke-width", "2");
      circle.style.pointerEvents = "none";
      g.appendChild(circle);

      const label = document.createElementNS("http://www.w3.org/2000/svg", "text");
      label.setAttribute("y", "-14");
      label.setAttribute("text-anchor", "middle");
      label.setAttribute("fill", (isSrc || isDst || isTransfer) ? "#f8fafc" : "#cbd5e1");
      label.setAttribute("font-size", "11.5");
      label.setAttribute("font-weight", (isSrc || isDst || isTransfer) ? "700" : "500");
      label.textContent = name;
      g.appendChild(label);

      if (isSrc || isDst || isTransfer) {
        const tag = document.createElementNS("http://www.w3.org/2000/svg", "text");
        tag.setAttribute("y", "22");
        tag.setAttribute("text-anchor", "middle");
        tag.setAttribute("fill", isTransfer ? "#fbbf24" : (isSrc ? "#4ade80" : "#38bdf8"));
        tag.setAttribute("font-size", "9.5");
        tag.setAttribute("font-weight", "700");
        const tags = [];
        if (isSrc) tags.push("SRC");
        if (isTransfer) tags.push("CHANGE");
        if (isDst) tags.push("DST");
        tag.textContent = tags.join("/");
        g.appendChild(tag);
      }

      g.addEventListener("click", (evt) => {
        evt.stopPropagation();
        showStopPopover(name);
      });
      els.layerNodes.appendChild(g);
    });
  }

  function showStopPopover(stopName) {
    els.popoverStopName.textContent = `Stop: ${stopName}`;
    els.popoverRoutes.innerHTML = "";
    const serving = state.routes.filter((r) => r.stops.includes(stopName));
    serving.slice(0, 14).forEach((r) => {
      const isClosed = state.inactiveRoutes.has(r.name);
      const badge = document.createElement("button");
      badge.type = "button";
      badge.className = "route-pill popover-route-btn";
      badge.style.background = isClosed
        ? "#dc2626"
        : (state.schematicColors.get(r.name) || "#38bdf8");
      badge.textContent = isClosed ? `${r.name} (closed)` : r.name;
      badge.addEventListener("click", () => {
        if (state.inactiveRoutes.has(r.name)) {
          state.inactiveRoutes.delete(r.name);
        } else {
          state.inactiveRoutes.add(r.name);
        }
        renderRouteManager();
        syncClosuresToDb();
        showStopPopover(stopName);
        runQuery(false);
      });
      els.popoverRoutes.appendChild(badge);
    });

    els.popoverSetSrc.onclick = () => {
      els.inputSource.value = stopName;
      hideStopPopover();
      runQuery(true);
    };
    els.popoverSetDst.onclick = () => {
      els.inputDest.value = stopName;
      hideStopPopover();
      runQuery(true);
    };
    els.stopPopover.classList.remove("hidden");
  }

  function hideStopPopover() {
    els.stopPopover.classList.add("hidden");
  }

  // ---- Schematic Zoom & Pan ----
  function updateViewBox() {
    const { x, y, w, h } = state.viewBox;
    els.networkSvg.setAttribute("viewBox", `${x.toFixed(1)} ${y.toFixed(1)} ${w.toFixed(1)} ${h.toFixed(1)}`);
  }

  function resetViewBox() {
    state.viewBox = { x: -120, y: 0, w: 920, h: 520 };
    updateViewBox();
  }

  function zoomBy(factor) {
    const vb = state.viewBox;
    const nw = Math.max(220, Math.min(2400, vb.w * factor));
    const nh = (nw * 520) / 920;
    vb.x += (vb.w - nw) / 2;
    vb.y += (vb.h - nh) / 2;
    vb.w = nw;
    vb.h = nh;
    updateViewBox();
  }

  els.networkSvg.addEventListener("wheel", (e) => {
    e.preventDefault();
    zoomBy(e.deltaY > 0 ? 1.12 : 0.89);
  }, { passive: false });

  els.networkSvg.addEventListener("pointerdown", (e) => {
    if (e.target.closest("g") === null || e.target === els.networkSvg) {
      hideStopPopover();
      state.drag = { clientX: e.clientX, clientY: e.clientY, startX: state.viewBox.x, startY: state.viewBox.y };
    }
  });

  window.addEventListener("pointermove", (e) => {
    if (!state.drag) return;
    const rect = els.networkSvg.getBoundingClientRect();
    const scaleX = state.viewBox.w / rect.width;
    const scaleY = state.viewBox.h / rect.height;
    state.viewBox.x = state.drag.startX - (e.clientX - state.drag.clientX) * scaleX;
    state.viewBox.y = state.drag.startY - (e.clientY - state.drag.clientY) * scaleY;
    updateViewBox();
  });

  window.addEventListener("pointerup", () => {
    state.drag = null;
  });

  // ---- Form & Button Wiring ----
  els.queryForm.addEventListener("submit", (e) => {
    e.preventDefault();
    hideArrivalBanner();
    if (state.live.mode === "sim" || state.live.mode === "gps" || state.live.arrived) {
      stopLiveTracking({ keepDot: false });
    }
    runQuery(true);
  });

  els.btnSwapStops.addEventListener("click", () => {
    hideArrivalBanner();
    if (state.live.mode === "sim" || state.live.mode === "gps" || state.live.arrived) {
      stopLiveTracking({ keepDot: false });
    }
    const tmp = els.inputSource.value;
    els.inputSource.value = els.inputDest.value;
    els.inputDest.value = tmp;
    runQuery(true);
  });

  els.btnSameStop.addEventListener("click", () => {
    hideArrivalBanner();
    if (state.live.mode === "sim" || state.live.mode === "gps" || state.live.arrived) {
      stopLiveTracking({ keepDot: false });
    }
    const src = els.inputSource.value.trim() || "Bengaluru";
    els.inputSource.value = src;
    els.inputDest.value = src;
    runQuery(true);
  });

  function clearDisplayedRoute(opts = {}) {
    if (!opts || !opts.keepArrivalBanner) {
      hideArrivalBanner();
    }
    stopLiveTracking({ keepDot: false });
    state.lastResult = null;
    state.selectedAltIndex = 0;
    hideError();
    hideStopPopover();
    if (leafletMap) leafletMap.closePopup();
    resetResultCard();
    renderRouteManager();
    renderActiveMap(false);
  }

  els.btnClearRoute.addEventListener("click", () => {
    els.inputSource.value = "";
    els.inputDest.value = "";
    clearDisplayedRoute();
  });

  if (els.btnMyLocation) {
    els.btnMyLocation.addEventListener("click", locateMyStopOnce);
  }
  if (els.btnStartRoute) {
    els.btnStartRoute.addEventListener("click", startRouteJourney);
  }
  if (els.btnDismissArrival) {
    els.btnDismissArrival.addEventListener("click", hideArrivalBanner);
  }
  if (els.btnLiveStop) {
    els.btnLiveStop.addEventListener("click", () => {
      if (state.live.arrived) {
        endJourneyOnArrival(els.inputDest.value.trim() || state.live.nearestStop);
      } else {
        stopLiveTracking({ keepDot: false });
      }
    });
  }
  if (els.btnLiveRecenter) {
    els.btnLiveRecenter.addEventListener("click", () => {
      state.live.followCamera = true;
      if (state.live.userLatLng && leafletMap) {
        leafletMap.panTo(state.live.userLatLng, { animate: true, duration: 0.35 });
      }
      renderLiveBar();
    });
  }

  [els.inputSource, els.inputDest].forEach((inputEl) => {
    inputEl.addEventListener("input", () => {
      hideArrivalBanner();
      if (!els.inputSource.value.trim() || !els.inputDest.value.trim()) {
        if (state.lastResult) {
          clearDisplayedRoute();
        }
      }
    });
  });

  els.btnEnableAll.addEventListener("click", () => {
    state.inactiveRoutes.clear();
    renderRouteManager();
    syncClosuresToDb();
    runQuery(true);
  });

  els.btnToggleAddRoute.addEventListener("click", () => {
    els.addRouteForm.classList.toggle("hidden");
  });

  els.btnCancelAdd.addEventListener("click", () => {
    els.addRouteForm.classList.add("hidden");
  });

  els.addRouteForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const name = els.addRouteName.value.trim();
    const stops = parseStopInput(els.addRouteStops.value);
    if (!name || stops.length === 0) {
      showError("Provide a route name and at least one stop.");
      return;
    }
    const updated = [...state.routes, { name, stops }];
    await saveStructuredRoutes(updated);
    els.addRouteName.value = "";
    els.addRouteStops.value = "";
    els.addRouteForm.classList.add("hidden");
  });

  els.presetChips.forEach((chip) => {
    chip.addEventListener("click", async () => {
      try {
        const presetName = chip.dataset.preset;
        const data = await apiJson("/api/network/preset", {
          method: "POST",
          body: JSON.stringify({ preset: presetName })
        });
        const keepClean = presetName === "karnataka" || presetName === "bengaluru";
        if (keepClean) {
          els.inputSource.value = "";
          els.inputDest.value = "";
        }
        applyNetworkState(data, keepClean ? null : data.suggestedQuery);
        setActiveDrawer("none");
      } catch (err) {
        showError(err.message);
      }
    });
  });

  els.btnApplyNetwork.addEventListener("click", async () => {
    try {
      const data = await apiJson("/api/network", {
        method: "POST",
        body: JSON.stringify({ raw: els.networkTextarea.value, savedName: "" })
      });
      applyNetworkState(data, {
        source: els.inputSource.value.trim(),
        destination: els.inputDest.value.trim()
      });
      setActiveDrawer("none");
    } catch (err) {
      showError(err.message);
    }
  });

  els.btnZoomIn.addEventListener("click", () => zoomBy(0.8));
  els.btnZoomOut.addEventListener("click", () => zoomBy(1.25));
  els.btnZoomReset.addEventListener("click", resetViewBox);
  els.popoverClose.addEventListener("click", hideStopPopover);

  els.btnRunTests.addEventListener("click", async () => {
    els.btnRunTests.disabled = true;
    els.btnRunTests.textContent = "Running Tests...";
    try {
      const report = await apiJson("/api/tests", { method: "POST", body: "{}" });
      els.testSummaryBar.className = `test-summary-bar ${report.failedCount === 0 ? "pass" : "fail"}`;
      els.testSummaryBar.textContent =
        `${report.passedCount} passed, ${report.failedCount} failed (total ${report.totalCount}) in ${Number(report.totalDurationMs).toFixed(2)} ms`;
      els.testSummaryBar.classList.remove("hidden");

      els.testTableBody.innerHTML = "";
      report.outcomes.forEach((o) => {
        const tr = document.createElement("tr");
        const tdName = document.createElement("td");
        tdName.innerHTML = `<code></code>`;
        tdName.firstChild.textContent = o.name;

        const tdCat = document.createElement("td");
        tdCat.textContent = o.category;

        const tdStatus = document.createElement("td");
        const pill = document.createElement("span");
        pill.className = `status-pill ${o.passed ? "pass" : "fail"}`;
        pill.textContent = o.passed ? "PASS" : "FAIL";
        tdStatus.appendChild(pill);

        const tdDur = document.createElement("td");
        tdDur.textContent = `${Number(o.durationMs).toFixed(2)} ms`;

        const tdErr = document.createElement("td");
        tdErr.textContent = o.passed ? "Verified" : o.error;

        tr.append(tdName, tdCat, tdStatus, tdDur, tdErr);
        els.testTableBody.appendChild(tr);
      });
    } catch (err) {
      els.testSummaryBar.className = "test-summary-bar fail";
      els.testSummaryBar.textContent = err.message;
      els.testSummaryBar.classList.remove("hidden");
    } finally {
      els.btnRunTests.disabled = false;
      els.btnRunTests.textContent = "Run All Java Tests";
    }
  });

  // ---- MongoDB Persistence & History ----
  function updateDbStatusUI(status) {
    if (!status) return;
    const isMongo = status.mode === "mongodb" && status.connected;
    els.dbDot.className = `gm-chip-dot ${isMongo ? "green" : "amber"}`;
    els.dbChipLabel.textContent = isMongo ? `MongoDB (${status.databaseName})` : "DB (Memory)";
    els.dbTargetInfo.textContent = isMongo
      ? `Connected to ${status.targetHost} (db: ${status.databaseName}).`
      : (status.message || "In-memory fallback active.");
  }

  function showDbFeedback(msg, isError) {
    els.dbFeedback.textContent = msg;
    els.dbFeedback.className = `db-feedback${isError ? " is-error" : ""}`;
    els.dbFeedback.classList.remove("hidden");
  }

  async function syncClosuresToDb() {
    if (!state.savedName) return;
    try {
      await apiJson("/api/db/closures", {
        method: "POST",
        body: JSON.stringify({
          name: state.savedName,
          inactiveRoutes: Array.from(state.inactiveRoutes)
        })
      });
      refreshSavedNetworks();
    } catch (err) {
      showDbFeedback(err.message, true);
    }
  }

  async function refreshSavedNetworks() {
    try {
      const res = await apiJson("/api/db/networks");
      const list = res.networks || [];
      els.dbNetworksList.innerHTML = "";
      if (list.length === 0) {
        const empty = document.createElement("p");
        empty.className = "hint-text";
        empty.textContent = "No networks saved yet. Enter a name above and click Save to DB.";
        els.dbNetworksList.appendChild(empty);
        return;
      }

      list.forEach((item) => {
        const row = document.createElement("div");
        row.className = `db-network-item${item.name === state.savedName ? " is-active" : ""}`;

        const meta = document.createElement("div");
        const title = document.createElement("div");
        title.className = "db-network-title";
        title.textContent = item.name;
        const sub = document.createElement("div");
        sub.className = "db-network-sub";
        const closedCount = (item.inactiveRoutes || []).length;
        sub.textContent = `${item.routeCount} routes, ${item.uniqueStopCount} stops`
          + (closedCount > 0 ? ` (${closedCount} closed)` : "");
        meta.append(title, sub);

        const actions = document.createElement("div");
        actions.className = "db-network-actions";

        const loadBtn = document.createElement("button");
        loadBtn.type = "button";
        loadBtn.className = "mini-btn";
        loadBtn.textContent = "Load";
        loadBtn.addEventListener("click", async () => {
          try {
            const loaded = await apiJson("/api/db/networks/load", {
              method: "POST",
              body: JSON.stringify({ name: item.name })
            });
            applyNetworkState(loaded, loaded.suggestedQuery);
            showDbFeedback(`Loaded "${item.name}" from MongoDB.`, false);
            refreshSavedNetworks();
            setActiveDrawer("none");
          } catch (err) {
            showDbFeedback(err.message, true);
          }
        });

        const delBtn = document.createElement("button");
        delBtn.type = "button";
        delBtn.className = "mini-btn danger";
        delBtn.textContent = "Del";
        delBtn.addEventListener("click", async () => {
          try {
            await apiJson("/api/db/networks/delete", {
              method: "POST",
              body: JSON.stringify({ name: item.name })
            });
            if (state.savedName === item.name) state.savedName = "";
            showDbFeedback(`Deleted "${item.name}".`, false);
            refreshSavedNetworks();
          } catch (err) {
            showDbFeedback(err.message, true);
          }
        });

        actions.append(loadBtn, delBtn);
        row.append(meta, actions);
        els.dbNetworksList.appendChild(row);
      });
    } catch (err) {
      showDbFeedback(err.message, true);
    }
  }

  async function refreshQueryHistory() {
    try {
      const res = await apiJson("/api/db/history");
      const items = res.history || [];
      els.historyList.innerHTML = "";
      if (items.length === 0) {
        const empty = document.createElement("p");
        empty.className = "hint-text";
        empty.textContent = "No queries logged yet.";
        els.historyList.appendChild(empty);
        return;
      }

      items.forEach((h) => {
        const row = document.createElement("div");
        row.className = "history-item";

        const meta = document.createElement("div");
        const title = document.createElement("div");
        title.className = "history-title";
        const outcome = h.reachable
          ? (h.busCount === 0 ? "0 buses" : `${h.busCount} ${h.busCount === 1 ? "bus" : "buses"} (${(h.routesUsed || []).join(" > ")})`)
          : "No journey";
        title.textContent = `${h.source} -> ${h.destination}  |  ${outcome}`;

        const sub = document.createElement("div");
        sub.className = "history-sub";
        const closed = (h.inactiveRoutes || []).length > 0
          ? `Closed: ${h.inactiveRoutes.join(", ")}`
          : "All routes active";
        sub.textContent = `${h.networkName || "(unsaved)"} · ${closed} · ${Number(h.queryTimeMs).toFixed(3)} ms`;
        meta.append(title, sub);

        const replayBtn = document.createElement("button");
        replayBtn.type = "button";
        replayBtn.className = "mini-btn";
        replayBtn.textContent = "Replay";
        replayBtn.addEventListener("click", () => {
          els.inputSource.value = h.source;
          els.inputDest.value = h.destination;
          state.inactiveRoutes = new Set(h.inactiveRoutes || []);
          renderRouteManager();
          runQuery(true);
          setActiveDrawer("none");
        });

        row.append(meta, replayBtn);
        els.historyList.appendChild(row);
      });
    } catch (_) {
      // Ignore history refresh failure
    }
  }

  els.dbSaveForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const name = els.inputDbName.value.trim();
    if (!name) return;
    try {
      const payload = {
        name,
        inactiveRoutes: Array.from(state.inactiveRoutes)
      };
      if (!state.isTruncatedPreview) {
        payload.raw = els.networkTextarea.value;
      }
      const saved = await apiJson("/api/db/networks/save", {
        method: "POST",
        body: JSON.stringify(payload)
      });
      applyNetworkState(saved, {
        source: els.inputSource.value.trim(),
        destination: els.inputDest.value.trim()
      });
      showDbFeedback(`Saved "${name}" to MongoDB.`, false);
      refreshSavedNetworks();
    } catch (err) {
      showDbFeedback(err.message, true);
    }
  });

  els.btnRefreshDb.addEventListener("click", refreshSavedNetworks);
  els.btnRefreshHistory.addEventListener("click", refreshQueryHistory);

  // ---- Boot (start with a clean simple map until user enters a route) ----
  (async function init() {
    initLeafletMap();
    try {
      const data = await apiJson("/api/state");
      applyNetworkState(data, null);
      refreshSavedNetworks();
      refreshQueryHistory();
    } catch (err) {
      showError("Failed to load initial state: " + err.message);
    }
  })();
})();
