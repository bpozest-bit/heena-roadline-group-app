/* Heena Roadline Group — Core Data, Localization, Persistence & Security */
(function (global) {
  'use strict';

  const DB_NAME = 'heena_roadline_pwa_db';
  const DB_VERSION = 1;
  const STORE_NAME = 'app_kv';
  const STATE_KEY = 'hr_app_state_v1';
  const BACKUP_LS_KEY = 'hr_app_state_backup_v1';
  const DEFAULT_PIN = '2135';
  const PIN_SALT = 'HeenaRoadlineGroup_2025_PinSalt';

  const COMPANY_IDS = ['HEENA_ROADWAYS', 'MAMTA_PATIDAR', 'AMAR_TRAVEL'];

  const COMPANY_DEFAULTS = {
    HEENA_ROADWAYS: {
      companyId: 'HEENA_ROADWAYS',
      displayName: 'Heena Roadways',
      shortLabel: 'Heena Roadline',
      billTitle: 'HEENA ROADWAYS',
      subtitle: 'DAILY MARKET LOCAL MATERIAL TRANSPORT',
      topBannerText: '|| Shree Ganeshay Namah ||',
      defaultInvoiceLabel: 'INVOICE',
      address: 'Shop No. 12, Maskati Market, Kalupur, Ahmedabad - 380002',
      phone: '9825012345',
      gstNumber: '',
      bankName: 'State Bank of India',
      accountHolderName: 'HEENA ROADWAYS',
      accountNumber: '',
      ifscCode: '',
      upiId: '',
      upiQrDataUrl: '',
      signatureLine: 'For, HEENA ROADWAYS',
      nextInvoiceNo: 101
    },
    MAMTA_PATIDAR: {
      companyId: 'MAMTA_PATIDAR',
      displayName: 'Mamta Patidar',
      shortLabel: 'Mamta Patidar',
      billTitle: 'MAMTA PATIDAR',
      subtitle: 'DAILY MARKET LOCAL MATERIAL TRANSPORT',
      topBannerText: '|| Shree Ganeshay Namah ||',
      defaultInvoiceLabel: 'INVOICE',
      address: '18, New Cloth Market, Raipur, Ahmedabad - 380002',
      phone: '9825054321',
      gstNumber: '',
      bankName: 'Bank of Baroda',
      accountHolderName: 'MAMTA PATIDAR',
      accountNumber: '',
      ifscCode: '',
      upiId: '',
      upiQrDataUrl: '',
      signatureLine: 'For, MAMTA PATIDAR',
      nextInvoiceNo: 101
    },
    AMAR_TRAVEL: {
      companyId: 'AMAR_TRAVEL',
      displayName: 'Amar Travel & Tour Services',
      shortLabel: 'Amar Travel',
      billTitle: 'AMAR TRAVEL & TOUR SERVICES',
      subtitle: 'LOCAL & NATIONAL TAXI / CAB BOOKING SERVICES',
      topBannerText: '|| Shree Ganeshay Namah ||',
      defaultInvoiceLabel: 'INVOICE',
      address: 'Opp. Gita Mandir ST Stand, Ahmedabad - 380022',
      phone: '9825099887',
      gstNumber: '',
      bankName: 'HDFC Bank',
      accountHolderName: 'AMAR TRAVEL & TOUR SERVICES',
      accountNumber: '',
      ifscCode: '',
      upiId: '',
      upiQrDataUrl: '',
      signatureLine: 'For, AMAR TRAVEL & TOUR SERVICES',
      nextInvoiceNo: 101
    }
  };

  const DEFAULT_CATEGORIES = [
    '3-Wheeler',
    '4-Wheeler (Tempo / Pickup)',
    'Big Eicher 6-Wheeler',
    'Big Eicher 8-Wheeler',
    'Taxi / Car (Amar Travel)'
  ];

  const STRINGS = {
    EN: {
      appTitle: 'Heena Roadline Group',
      ownerSubtitle: 'Mahendra Patel • Ahmedabad',
      installApp: 'Install App',
      saved: 'Saved',
      syncing: 'Syncing...',
      offlineQueue: 'Offline • Saved locally',
      allCompanies: 'All',
      navHome: 'Home',
      navBookings: 'Bookings',
      navParties: 'Parties',
      navBilling: 'Billing',
      navFleet: 'Fleet',
      navMore: 'More',
      adminMode: 'Admin Login',
      driverMode: 'Driver Login',
      enterAdminPin: 'Admin PIN (4 digits)',
      defaultPinHint: 'Default Admin PIN: 2135 (no OTP required)',
      unlockAdmin: 'Unlock Admin Dashboard',
      driverPhoneOrEmail: 'Driver Mobile Number or Email',
      driverNameOpt: 'Driver Name (optional)',
      signInDriver: 'Open Driver Trips',
      invalidPin: 'Incorrect PIN. Please try again.',
      pinLocked: 'Too many wrong attempts. Wait 30 seconds.',
      todayTrips: "Today's Trips",
      todayRevenue: "Today's Revenue",
      pendingTotal: 'Pending Balances',
      activeVehicles: 'Vehicles',
      quickActions: 'Quick Actions',
      newBooking: 'New Booking',
      createBill: 'Create Bill',
      addParty: 'Add Party',
      recordPayment: 'Record Payment',
      recentBookings: 'Recent Bookings',
      noBookingsYet: 'No bookings recorded yet. Tap + New Booking to add one.',
      noPartiesYet: 'No parties yet. Add your first market party or auto-create from bookings.',
      noInvoicesYet: 'No invoices yet. Create a bill from unbilled party trips or custom rows.',
      noVehiclesYet: 'No vehicles added yet. Add tempos, Eicher trucks, or cabs in Fleet.',
      noDriversYet: 'No drivers added yet. Add your drivers to assign trips and track attendance.',
      pending: 'Pending',
      started: 'Started',
      completed: 'Completed',
      withLabour: 'With Labour',
      withoutLabour: 'Without Labour',
      shareDriverWa: 'WhatsApp Driver',
      callParty: 'Call Party',
      startTrip: 'Start Trip',
      completeTrip: 'Complete Trip',
      podCompleteTrip: 'POD + Complete Trip',
      attachPhoto: 'Attach POD / Expense Photo',
      sendReminder: 'Send Balance / Reminder',
      billBookPreview: 'Bill Book Preview',
      printPdf: 'Print / Save PDF',
      shareWa: 'Share on WhatsApp',
      pullUnbilled: 'Pull Unbilled Trips',
      signOut: 'Sign Out',
      driverViewTitle: 'Driver Duty Screen',
      driverViewSub: 'Assigned trips only • Financial data hidden'
    },
    HI: {
      appTitle: 'हीना रोडलाइन ग्रुप',
      ownerSubtitle: 'महेंद्र पटेल • अहमदाबाद',
      installApp: 'ऐप इंस्टॉल करें',
      saved: 'सेव हो गया',
      syncing: 'सेव हो रहा है...',
      offlineQueue: 'ऑफ़लाइन • लोकल सेव',
      allCompanies: 'सभी',
      navHome: 'होम',
      navBookings: 'बुकिंग',
      navParties: 'पार्टी',
      navBilling: 'बिलिंग',
      navFleet: 'गाड़ियाँ',
      navMore: 'और',
      adminMode: 'एडमिन लॉगिन',
      driverMode: 'ड्राइवर लॉगिन',
      enterAdminPin: 'एडमिन पिन (4 अंक)',
      defaultPinHint: 'डिफ़ॉल्ट एडमिन पिन: 2135 (बिना OTP)',
      unlockAdmin: 'एडमिन डैशबोर्ड खोलें',
      driverPhoneOrEmail: 'ड्राइवर मोबाइल नंबर या ईमेल',
      driverNameOpt: 'ड्राइवर का नाम (वैकल्पिक)',
      signInDriver: 'ड्राइवर ट्रिप खोलें',
      invalidPin: 'गलत पिन। कृपया पुनः प्रयास करें।',
      pinLocked: 'बहुत अधिक गलत प्रयास। 30 सेकंड प्रतीक्षा करें।',
      todayTrips: 'आज की ट्रिप',
      todayRevenue: 'आज की कमाई',
      pendingTotal: 'बकाया राशि',
      activeVehicles: 'गाड़ियाँ',
      quickActions: 'त्वरित कार्य',
      newBooking: 'नई बुकिंग',
      createBill: 'बिल बनाएं',
      addParty: 'पार्टी जोड़ें',
      recordPayment: 'पेमेंट दर्ज करें',
      recentBookings: 'हाल की बुकिंग',
      noBookingsYet: 'अभी कोई बुकिंग नहीं है। नई बुकिंग जोड़ने के लिए + दबाएं।',
      noPartiesYet: 'अभी कोई पार्टी नहीं है। पहली मार्केट पार्टी जोड़ें।',
      noInvoicesYet: 'अभी कोई बिल नहीं बना है। पार्टी की ट्रिप से नया बिल बनाएं।',
      noVehiclesYet: 'कोई गाड़ी नहीं जुड़ी है। टेम्पो, आयशर या टैक्सी जोड़ें।',
      noDriversYet: 'कोई ड्राइवर नहीं जुड़ा है। ट्रिप और हाजिरी के लिए ड्राइवर जोड़ें।',
      pending: 'बाकी',
      started: 'शुरू',
      completed: 'पूर्ण',
      withLabour: 'लेबर सहित',
      withoutLabour: 'बिना लेबर',
      shareDriverWa: 'ड्राइवर को व्हाट्सऐप',
      callParty: 'पार्टी को कॉल',
      startTrip: 'ट्रिप शुरू करें',
      completeTrip: 'ट्रिप पूर्ण करें',
      podCompleteTrip: 'POD + ट्रिप पूर्ण करें',
      attachPhoto: 'POD / खर्च फोटो जोड़ें',
      sendReminder: 'बकाया रिमाइंडर भेजें',
      billBookPreview: 'बिल बुक प्रिव्यू',
      printPdf: 'प्रिंट / PDF सेव',
      shareWa: 'व्हाट्सऐप पर भेजें',
      pullUnbilled: 'बिना बिल की ट्रिप लाएं',
      signOut: 'लॉग आउट',
      driverViewTitle: 'ड्राइवर ड्यूटी स्क्रीन',
      driverViewSub: 'केवल आपकी ट्रिप • बिल की राशि छुपी है'
    },
    GU: {
      appTitle: 'હીના રોડલાઇન ગ્રુપ',
      ownerSubtitle: 'મહેન્દ્ર પટેલ • અમદાવાદ',
      installApp: 'એપ ઇન્સ્ટોલ કરો',
      saved: 'સેવ થયું',
      syncing: 'સેવ થાય છે...',
      offlineQueue: 'ઓફલાઇન • લોકલ સેવ',
      allCompanies: 'બધા',
      navHome: 'હોમ',
      navBookings: 'બુકિંગ',
      navParties: 'પાર્ટી',
      navBilling: 'બિલિંગ',
      navFleet: 'ગાડીઓ',
      navMore: 'વધુ',
      adminMode: 'એડમિન લોગિન',
      driverMode: 'ડ્રાઇવર લોગિન',
      enterAdminPin: 'એડમિન પિન (4 અંક)',
      defaultPinHint: 'ડિફોલ્ટ એડમિન પિન: 2135 (OTP વગર)',
      unlockAdmin: 'એડમિન ડેશબોર્ડ ખોલો',
      driverPhoneOrEmail: 'ડ્રાઇવર મોબાઇલ નંબર અથવા ઈમેલ',
      driverNameOpt: 'ડ્રાઇવરનું નામ (વૈકલ્પિક)',
      signInDriver: 'ડ્રાઇવર ટ્રીપ ખોલો',
      invalidPin: 'ખોટો પિન. ફરી પ્રયાસ કરો.',
      pinLocked: 'ઘણા ખોટા પ્રયાસો. 30 સેકન્ડ રાહ જુઓ.',
      todayTrips: 'આજની ટ્રીપ',
      todayRevenue: 'આજની આવક',
      pendingTotal: 'બાકી રકમ',
      activeVehicles: 'ગાડીઓ',
      quickActions: 'ઝડપી કામ',
      newBooking: 'નવું બુકિંગ',
      createBill: 'બિલ બનાવો',
      addParty: 'પાર્ટી ઉમેરો',
      recordPayment: 'પેમેન્ટ ઉમેરો',
      recentBookings: 'તાજેતરના બુકિંગ',
      noBookingsYet: 'હજી કોઈ બુકિંગ નથી. નવું બુકિંગ ઉમેરવા + દબાવો.',
      noPartiesYet: 'હજી કોઈ પાર્ટી નથી. તમારી પ્રથમ માર્કેટ પાર્ટી ઉમેરો.',
      noInvoicesYet: 'હજી કોઈ બિલ બન્યું નથી. પાર્ટીની ટ્રીપમાંથી બિલ બનાવો.',
      noVehiclesYet: 'કોઈ ગાડી ઉમેરેલી નથી. ટેમ્પો, આઇશર અથવા ટેક્સી ઉમેરો.',
      noDriversYet: 'કોઈ ડ્રાઇવર ઉમેરેલા નથી. ટ્રીપ અને હાજરી માટે ડ્રાઇવર ઉમેરો.',
      pending: 'બાકી',
      started: 'ચાલુ',
      completed: 'પૂર્ણ',
      withLabour: 'મજૂર સાથે',
      withoutLabour: 'મજૂર વગર',
      shareDriverWa: 'ડ્રાઇવરને વોટ્સએપ',
      callParty: 'પાર્ટીને કોલ',
      startTrip: 'ટ્રીપ શરૂ કરો',
      completeTrip: 'ટ્રીપ પૂર્ણ કરો',
      podCompleteTrip: 'POD + ટ્રીપ પૂર્ણ કરો',
      attachPhoto: 'POD / ખર્ચ ફોટો ઉમેરો',
      sendReminder: 'બાકી રિમાઇન્ડર મોકલો',
      billBookPreview: 'બિલ બુક પ્રિવ્યુ',
      printPdf: 'પ્રિન્ટ / PDF સેવ',
      shareWa: 'વોટ્સએપ પર મોકલો',
      pullUnbilled: 'બિલ વગરની ટ્રીપ લાવો',
      signOut: 'લોગ આઉટ',
      driverViewTitle: 'ડ્રાઇવર ડ્યુટી સ્ક્રીન',
      driverViewSub: 'માત્ર તમારી ટ્રીપ • હિસાબ છુપાયેલ છે'
    }
  };

  function t(lang, key) {
    return (STRINGS[lang] && STRINGS[lang][key]) || STRINGS.EN[key] || key;
  }

  function escapeHtml(v) {
    return String(v == null ? '' : v)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function uid(prefix) {
    const r = Math.random().toString(36).slice(2, 7);
    return `${prefix || 'id'}_${Date.now().toString(36)}_${r}`;
  }

  function todayIsoDate() {
    const d = new Date();
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  function nowTime() {
    const d = new Date();
    let h = d.getHours();
    const m = String(d.getMinutes()).padStart(2, '0');
    const ampm = h >= 12 ? 'PM' : 'AM';
    h = h % 12 || 12;
    return `${String(h).padStart(2, '0')}:${m} ${ampm}`;
  }

  function displayDate(iso) {
    if (!iso || typeof iso !== 'string') return '';
    const p = iso.split('-');
    if (p.length !== 3) return iso;
    return `${p[2]}-${p[1]}-${p[0]}`;
  }

  function dateDaysAgo(days) {
    const d = new Date();
    d.setDate(d.getDate() - days);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  function formatIndianDigits(n) {
    const s = String(Math.abs(Math.trunc(n)));
    if (s.length <= 3) return s;
    const last3 = s.slice(-3);
    let rest = s.slice(0, -3);
    const parts = [];
    while (rest.length > 2) {
      parts.unshift(rest.slice(-2));
      rest = rest.slice(0, -2);
    }
    if (rest) parts.unshift(rest);
    return parts.join(',') + ',' + last3;
  }

  function formatRupees(paise, includeDecimal = true) {
    const val = Number(paise || 0);
    const sign = val < 0 ? '-' : '';
    const abs = Math.abs(Math.round(val));
    const rs = Math.floor(abs / 100);
    const ps = abs % 100;
    const rsStr = formatIndianDigits(rs);
    if (!includeDecimal && ps === 0) return `${sign}₹${rsStr}`;
    return `${sign}₹${rsStr}.${String(ps).padStart(2, '0')}`;
  }

  function paiseFromRsPs(rsInput, psInput) {
    const rs = Math.max(0, parseInt(String(rsInput || '0').replace(/[^\d]/g, ''), 10) || 0);
    const ps = Math.min(99, Math.max(0, parseInt(String(psInput || '0').replace(/[^\d]/g, ''), 10) || 0));
    return rs * 100 + ps;
  }

  function splitRsPs(paise) {
    const abs = Math.abs(Math.round(Number(paise || 0)));
    return {
      rs: Math.floor(abs / 100),
      ps: abs % 100
    };
  }

  const ONES = [
    '', 'One', 'Two', 'Three', 'Four', 'Five', 'Six', 'Seven', 'Eight', 'Nine',
    'Ten', 'Eleven', 'Twelve', 'Thirteen', 'Fourteen', 'Fifteen', 'Sixteen', 'Seventeen', 'Eighteen', 'Nineteen'
  ];
  const TENS = ['', '', 'Twenty', 'Thirty', 'Forty', 'Fifty', 'Sixty', 'Seventy', 'Eighty', 'Ninety'];

  function twoDigitsToWords(n) {
    if (n < 20) return ONES[n];
    const tPart = TENS[Math.floor(n / 10)];
    const oPart = ONES[n % 10];
    return oPart ? `${tPart} ${oPart}` : tPart;
  }

  function threeDigitsToWords(n) {
    const h = Math.floor(n / 100);
    const rem = n % 100;
    const parts = [];
    if (h > 0) parts.push(`${ONES[h]} Hundred`);
    if (rem > 0) parts.push(twoDigitsToWords(rem));
    return parts.join(' ');
  }

  function integerToIndianWords(num) {
    if (num <= 0) return 'Zero';
    let n = Math.trunc(num);
    const parts = [];
    const crore = Math.floor(n / 10000000); n %= 10000000;
    const lakh = Math.floor(n / 100000); n %= 100000;
    const thousand = Math.floor(n / 1000); n %= 1000;
    if (crore > 0) parts.push(`${twoDigitsToWords(crore)} Crore`);
    if (lakh > 0) parts.push(`${twoDigitsToWords(lakh)} Lakh`);
    if (thousand > 0) parts.push(`${twoDigitsToWords(thousand)} Thousand`);
    if (n > 0) parts.push(threeDigitsToWords(n));
    return parts.join(' ').trim();
  }

  function amountToWords(paise) {
    const abs = Math.abs(Math.round(Number(paise || 0)));
    const rs = Math.floor(abs / 100);
    const ps = abs % 100;
    const rsWords = integerToIndianWords(rs);
    if (ps === 0) return `Rupees ${rsWords} Only`;
    return `Rupees ${rsWords} and ${twoDigitsToWords(ps)} Paise Only`;
  }

  // SHA-256 with pure-JS fallback for file:// / non-secure origins
  function sha256Fallback(str) {
    const utf8 = unescape(encodeURIComponent(str));
    const K = [
      0x428a2f98,0x71374491,0xb5c0fbcf,0xe9b5dba5,0x3956c25b,0x59f111f1,0x923f82a4,0xab1c5ed5,
      0xd807aa98,0x12835b01,0x243185be,0x550c7dc3,0x72be5d74,0x80deb1fe,0x9bdc06a7,0xc19bf174,
      0xe49b69c1,0xefbe4786,0x0fc19dc6,0x240ca1cc,0x2de92c6f,0x4a7484aa,0x5cb0a9dc,0x76f988da,
      0x983e5152,0xa831c66d,0xb00327c8,0xbf597fc7,0xc6e00bf3,0xd5a79147,0x06ca6351,0x14292967,
      0x27b70a85,0x2e1b2138,0x4d2c6dfc,0x53380d13,0x650a7354,0x766a0abb,0x81c2c92e,0x92722c85,
      0xa2bfe8a1,0xa81a664b,0xc24b8b70,0xc76c51a3,0xd192e819,0xd6990624,0xf40e3585,0x106aa070,
      0x19a4c116,0x1e376c08,0x2748774c,0x34b0bcb5,0x391c0cb3,0x4ed8aa4a,0x5b9cca4f,0x682e6ff3,
      0x748f82ee,0x78a5636f,0x84c87814,0x8cc70208,0x90befffa,0xa4506ceb,0xbef9a3f7,0xc67178f2
    ];
    let H = [0x6a09e667,0xbb67ae85,0x3c6ef372,0xa54ff53a,0x510e527f,0x9b05688c,0x1f83d9ab,0x5be0cd19];
    const bytes = [];
    for (let i = 0; i < utf8.length; i++) bytes.push(utf8.charCodeAt(i));
    const bitLen = bytes.length * 8;
    bytes.push(0x80);
    while ((bytes.length % 64) !== 56) bytes.push(0);
    for (let i = 7; i >= 0; i--) bytes.push((i < 4) ? ((bitLen >>> (i * 8)) & 0xff) : 0);
    const rr = (x, n) => (x >>> n) | (x << (32 - n));
    for (let i = 0; i < bytes.length; i += 64) {
      const w = new Array(64);
      for (let t = 0; t < 16; t++) {
        w[t] = (bytes[i + t * 4] << 24) | (bytes[i + t * 4 + 1] << 16) | (bytes[i + t * 4 + 2] << 8) | bytes[i + t * 4 + 3];
      }
      for (let t = 16; t < 64; t++) {
        const s0 = rr(w[t - 15], 7) ^ rr(w[t - 15], 18) ^ (w[t - 15] >>> 3);
        const s1 = rr(w[t - 2], 17) ^ rr(w[t - 2], 19) ^ (w[t - 2] >>> 10);
        w[t] = (w[t - 16] + s0 + w[t - 7] + s1) | 0;
      }
      let [a, b, c, d, e, f, g, h] = H;
      for (let t = 0; t < 64; t++) {
        const S1 = rr(e, 6) ^ rr(e, 11) ^ rr(e, 25);
        const ch = (e & f) ^ ((~e) & g);
        const temp1 = (h + S1 + ch + K[t] + w[t]) | 0;
        const S0 = rr(a, 2) ^ rr(a, 13) ^ rr(a, 22);
        const maj = (a & b) ^ (a & c) ^ (b & c);
        const temp2 = (S0 + maj) | 0;
        h = g; g = f; f = e; e = (d + temp1) | 0; d = c; c = b; b = a; a = (temp1 + temp2) | 0;
      }
      H = [(H[0] + a) | 0, (H[1] + b) | 0, (H[2] + c) | 0, (H[3] + d) | 0, (H[4] + e) | 0, (H[5] + f) | 0, (H[6] + g) | 0, (H[7] + h) | 0];
    }
    return H.map(v => (v >>> 0).toString(16).padStart(8, '0')).join('');
  }

  async function hashPin(pin) {
    const input = `${PIN_SALT}:${String(pin || '').trim()}`;
    if (global.crypto && global.crypto.subtle && global.isSecureContext) {
      const enc = new TextEncoder().encode(input);
      const buf = await global.crypto.subtle.digest('SHA-256', enc);
      return Array.from(new Uint8Array(buf)).map(b => b.toString(16).padStart(2, '0')).join('');
    }
    return sha256Fallback(input);
  }

  function createEmptyState() {
    const companyConfigs = {};
    COMPANY_IDS.forEach(id => {
      companyConfigs[id] = { ...COMPANY_DEFAULTS[id] };
    });
    return {
      version: 1,
      language: 'EN',
      darkMode: false,
      adminPinHash: '',
      pinFailedAttempts: 0,
      pinLockedUntil: 0,
      auth: {
        role: null, // 'ADMIN' | 'DRIVER' | null
        driverPhone: '',
        driverEmail: '',
        driverName: '',
        previewDriverId: ''
      },
      companyConfigs,
      categories: DEFAULT_CATEGORIES.map((name, i) => ({
        id: `cat_${i + 1}`,
        name,
        isTaxiCategory: name.toLowerCase().includes('taxi'),
        isDefault: true
      })),
      vehicles: [],
      drivers: [],
      parties: [],
      bookings: [],
      invoices: [],
      payments: [],
      attendance: {}, // key: `${driverId}_${YYYY-MM-DD}` -> 'PRESENT' | 'HALF_DAY' | 'LEAVE' | 'ON_TRIP'
      drafts: {
        booking: null,
        party: null,
        payment: null,
        invoice: null
      }
    };
  }

  function mergeLoadedState(raw) {
    const base = createEmptyState();
    if (!raw || typeof raw !== 'object') return base;
    const merged = {
      ...base,
      ...raw,
      auth: { ...base.auth, ...(raw.auth || {}) },
      drafts: { ...base.drafts, ...(raw.drafts || {}) },
      companyConfigs: { ...base.companyConfigs },
      attendance: { ...(raw.attendance || {}) }
    };
    COMPANY_IDS.forEach(id => {
      merged.companyConfigs[id] = {
        ...COMPANY_DEFAULTS[id],
        ...((raw.companyConfigs && raw.companyConfigs[id]) || {})
      };
    });
    if (!Array.isArray(merged.categories) || merged.categories.length === 0) {
      merged.categories = base.categories;
    }
    ['vehicles', 'drivers', 'parties', 'bookings', 'invoices', 'payments'].forEach(k => {
      if (!Array.isArray(merged[k])) merged[k] = [];
    });
    return merged;
  }

  function openDb() {
    return new Promise((resolve, reject) => {
      if (!global.indexedDB) {
        reject(new Error('IndexedDB unavailable'));
        return;
      }
      const req = global.indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains(STORE_NAME)) {
          db.createObjectStore(STORE_NAME);
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  async function idbGet(key) {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readonly');
      const req = tx.objectStore(STORE_NAME).get(key);
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  async function idbSet(key, val) {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readwrite');
      tx.objectStore(STORE_NAME).put(val, key);
      tx.oncomplete = () => resolve(true);
      tx.onerror = () => reject(tx.error);
    });
  }

  async function loadState() {
    let raw = null;
    try {
      raw = await idbGet(STATE_KEY);
    } catch (_) {
      raw = null;
    }
    if (!raw) {
      try {
        const s = global.localStorage.getItem(BACKUP_LS_KEY);
        if (s) raw = JSON.parse(s);
      } catch (_) {
        raw = null;
      }
    }
    const state = mergeLoadedState(raw);
    if (!state.adminPinHash) {
      state.adminPinHash = await hashPin(DEFAULT_PIN);
      await saveState(state);
    }
    return state;
  }

  let saveTimer = null;
  async function saveState(state) {
    try {
      global.localStorage.setItem(BACKUP_LS_KEY, JSON.stringify(state));
    } catch (_) {}
    try {
      await idbSet(STATE_KEY, state);
    } catch (_) {}
  }

  function scheduleSave(state, onStatus) {
    if (onStatus) onStatus('syncing');
    if (saveTimer) clearTimeout(saveTimer);
    saveTimer = setTimeout(async () => {
      await saveState(state);
      if (onStatus) onStatus(navigator.onLine ? 'saved' : 'offline');
    }, 180);
  }

  async function verifyAdminPin(state, pinInput) {
    const now = Date.now();
    if (state.pinLockedUntil && now < state.pinLockedUntil) {
      return { ok: false, locked: true, remainingSec: Math.ceil((state.pinLockedUntil - now) / 1000) };
    }
    const hashed = await hashPin(pinInput);
    if (hashed === state.adminPinHash) {
      state.pinFailedAttempts = 0;
      state.pinLockedUntil = 0;
      return { ok: true, locked: false };
    }
    state.pinFailedAttempts = (state.pinFailedAttempts || 0) + 1;
    if (state.pinFailedAttempts >= 5) {
      state.pinLockedUntil = now + 30000;
      state.pinFailedAttempts = 0;
      return { ok: false, locked: true, remainingSec: 30 };
    }
    return { ok: false, locked: false, attemptsLeft: 5 - state.pinFailedAttempts };
  }

  async function changeAdminPin(state, currentPin, newPin) {
    if (!/^\d{4,6}$/.test(String(newPin || '').trim())) {
      return { ok: false, reason: 'New PIN must be 4 to 6 digits.' };
    }
    const hashedCur = await hashPin(currentPin);
    if (hashedCur !== state.adminPinHash) {
      return { ok: false, reason: 'Current PIN is incorrect.' };
    }
    state.adminPinHash = await hashPin(newPin);
    return { ok: true };
  }

  function bookingTotalPaise(b) {
    const fare = Number(b.farePaise || 0);
    const labour = b.labourIncluded ? Number(b.labourChargePaise || 0) : 0;
    const toll = Number(b.tollPermitPaise || 0);
    const gstPct = Number(b.gstPercent || 0);
    const sub = fare + labour + toll;
    const gst = b.applyGst && gstPct > 0 ? Math.round((sub * gstPct) / 100) : 0;
    return sub + gst;
  }

  function computePartyLedgers(state) {
    const byId = {};
    state.parties.forEach(p => {
      byId[p.id] = {
        party: p,
        bookingsCount: 0,
        totalBookedPaise: 0,
        totalBilledPaise: 0,
        totalPaidPaise: 0,
        pendingPaise: 0
      };
    });
    state.bookings.forEach(b => {
      if (b.partyId && byId[b.partyId]) {
        byId[b.partyId].bookingsCount += 1;
        byId[b.partyId].totalBookedPaise += Number(b.totalAmountPaise || bookingTotalPaise(b));
      }
    });
    state.invoices.forEach(inv => {
      if (inv.partyId && byId[inv.partyId]) {
        byId[inv.partyId].totalBilledPaise += Number(inv.totalAmountPaise || 0);
      }
    });
    state.payments.forEach(pay => {
      if (pay.partyId && byId[pay.partyId]) {
        byId[pay.partyId].totalPaidPaise += Number(pay.amountPaise || 0);
      }
    });
    return Object.values(byId).map(item => {
      const effectiveBilled = item.totalBilledPaise > 0 ? item.totalBilledPaise : item.totalBookedPaise;
      const pending = Math.max(0, effectiveBilled - item.totalPaidPaise);
      return {
        ...item,
        effectiveBilledPaise: effectiveBilled,
        pendingPaise: pending
      };
    });
  }

  function computeDriverSummaries(state) {
    const today = todayIsoDate();
    const weekAgo = dateDaysAgo(6);
    const monthPrefix = today.slice(0, 7);

    return state.drivers.map(d => {
      const myTrips = state.bookings.filter(b => b.driverId === d.id);
      const completedTrips = myTrips.filter(b => b.status === 'COMPLETED');
      const dayCompleted = completedTrips.filter(b => b.date === today);
      const weekCompleted = completedTrips.filter(b => b.date >= weekAgo && b.date <= today);
      const monthCompleted = completedTrips.filter(b => String(b.date || '').startsWith(monthPrefix));
      const hasActiveToday = myTrips.some(b => b.date === today && b.status === 'STARTED');

      const todayKey = `${d.id}_${today}`;
      const explicitToday = state.attendance[todayKey];
      const todayStatus = explicitToday || (hasActiveToday ? 'ON_TRIP' : 'PRESENT');

      let presentDays = 0;
      let halfDays = 0;
      let leaveDays = 0;
      const prefix = `${d.id}_${monthPrefix}`;
      Object.keys(state.attendance).forEach(k => {
        if (k.startsWith(prefix)) {
          const val = state.attendance[k];
          if (val === 'PRESENT' || val === 'ON_TRIP') presentDays += 1;
          else if (val === 'HALF_DAY') halfDays += 1;
          else if (val === 'LEAVE') leaveDays += 1;
        }
      });
      if (!explicitToday && (todayStatus === 'PRESENT' || todayStatus === 'ON_TRIP')) {
        presentDays += 1;
      }

      const wage = Number(d.dailyWagePaise || 0);
      const comm = Number(d.perTripCommissionPaise || 0);
      const monthlySalaryPaise =
        presentDays * wage +
        halfDays * Math.floor(wage / 2) +
        monthCompleted.length * comm;

      const sumFera = list => list.reduce((acc, b) => acc + Math.max(1, Number(b.feraCount || 1)), 0);

      return {
        driver: d,
        todayStatus,
        dayTrips: dayCompleted.length,
        dayFeras: sumFera(dayCompleted),
        weekTrips: weekCompleted.length,
        weekFeras: sumFera(weekCompleted),
        monthTrips: monthCompleted.length,
        monthFeras: sumFera(monthCompleted),
        presentDays,
        halfDays,
        leaveDays,
        monthlySalaryPaise
      };
    });
  }

  function computeReport(state, period, companyFilter) {
    const today = todayIsoDate();
    const monthPrefix = today.slice(0, 7);
    const yearPrefix = today.slice(0, 4);

    const matchDate = iso => {
      if (!iso) return false;
      if (period === 'DAILY') return iso === today;
      if (period === 'MONTHLY') return iso.startsWith(monthPrefix);
      return iso.startsWith(yearPrefix);
    };

    const matchComp = cid => !companyFilter || companyFilter === 'ALL' || cid === companyFilter;

    const bookings = state.bookings.filter(b => matchDate(b.date) && matchComp(b.companyId));
    const invoices = state.invoices.filter(inv => matchDate(inv.billDate) && matchComp(inv.companyId));
    const payments = state.payments.filter(p => matchDate(p.date) && matchComp(p.companyId));

    const totalRevenuePaise = bookings.reduce((s, b) => s + Number(b.totalAmountPaise || 0), 0);
    const totalCollectedPaise = payments.reduce((s, p) => s + Number(p.amountPaise || 0), 0);
    const invoicePending = invoices.reduce((s, inv) => s + Math.max(0, Number(inv.totalAmountPaise || 0) - Number(inv.paidPaise || 0)), 0);
    const totalPendingPaise = invoices.length > 0 ? invoicePending : Math.max(0, totalRevenuePaise - totalCollectedPaise);

    const byCompany = {};
    COMPANY_IDS.forEach(cid => {
      const cb = bookings.filter(b => b.companyId === cid);
      const cp = payments.filter(p => p.companyId === cid);
      byCompany[cid] = {
        trips: cb.length,
        completed: cb.filter(b => b.status === 'COMPLETED').length,
        revenuePaise: cb.reduce((s, b) => s + Number(b.totalAmountPaise || 0), 0),
        collectedPaise: cp.reduce((s, p) => s + Number(p.amountPaise || 0), 0)
      };
    });

    return {
      totalTrips: bookings.length,
      completedTrips: bookings.filter(b => b.status === 'COMPLETED').length,
      totalRevenuePaise,
      totalCollectedPaise,
      totalPendingPaise,
      byCompany
    };
  }

  function buildDriverWhatsAppMessage(b, companyCfg) {
    const lines = [
      `*${companyCfg.billTitle} — Trip Duty*`,
      `Date: ${displayDate(b.date)} ${b.time || ''}`,
      `Party: ${b.partyName} (${b.partyPhone || 'N/A'})`,
      `Pickup: ${b.pickupLocation}`,
      `Drop: ${b.dropLocation}`,
      `Vehicle: ${b.vehicleNumber || '-'} (${b.vehicleCategory || '-'})`
    ];
    if (b.companyId === 'AMAR_TRAVEL') {
      lines.push(`Trip Type: ${b.cabTripType === 'OUTSTATION' ? 'Outstation' : 'Local Cab'}`);
    } else {
      lines.push(`Material: ${b.materialType || '-'}`);
      lines.push(`Labour: ${b.labourIncluded ? `With Labour (${b.labourCount || 1})` : 'Without Labour'}`);
      lines.push(`Fera: ${b.feraCount || 1}`);
    }
    if (b.challanNumber) lines.push(`Challan No: ${b.challanNumber}`);
    if (b.notes) lines.push(`Notes: ${b.notes}`);
    return lines.join('\n');
  }

  function buildInvoiceWhatsAppMessage(inv, cfg) {
    const bal = Math.max(0, Number(inv.totalAmountPaise || 0) - Number(inv.paidPaise || 0));
    const lines = [
      `*${cfg.billTitle}*`,
      `${cfg.defaultInvoiceLabel || 'INVOICE'} No: *${inv.invoiceNumber}*`,
      `Date: ${displayDate(inv.billDate)}`,
      `Party: ${inv.partyName}`,
      `Total Amount: *${formatRupees(inv.totalAmountPaise)}*`,
      `Paid: ${formatRupees(inv.paidPaise || 0)}`,
      `Balance Due: *${formatRupees(bal)}*`
    ];
    if (cfg.upiId) lines.push(`UPI ID: ${cfg.upiId}`);
    if (cfg.accountNumber) lines.push(`Bank: ${cfg.bankName} • A/C: ${cfg.accountNumber} • IFSC: ${cfg.ifscCode}`);
    return lines.join('\n');
  }

  function buildPartyPaymentReminderMessage(ledger, cfg, lang, includePaymentDetails) {
    const name = ledger.party.name;
    const due = formatRupees(ledger.pendingPaise);
    const lines = [];
    if (lang === 'HI') {
      lines.push(`नमस्ते *${name}* जी,`);
      lines.push(`${cfg.billTitle} की ओर से आपका बकाया हिसाब *${due}* है।`);
      lines.push(`कृपया शीघ्र भुगतान करें। धन्यवाद!`);
    } else if (lang === 'GU') {
      lines.push(`નમસ્તે *${name}*,`);
      lines.push(`${cfg.billTitle} તરફથી આપનો બાકી હિસાબ *${due}* છે.`);
      lines.push(`મહેરબાની કરીને વહેલી તકે પેમેન્ટ કરશો. આભાર!`);
    } else {
      lines.push(`Hello *${name}*,`);
      lines.push(`Payment reminder from *${cfg.billTitle}*.`);
      lines.push(`Pending Balance Due: *${due}*`);
      lines.push(`Total Billed: ${formatRupees(ledger.effectiveBilledPaise)} | Paid: ${formatRupees(ledger.totalPaidPaise)}`);
    }
    if (includePaymentDetails) {
      lines.push('');
      if (cfg.upiId) lines.push(`UPI ID: ${cfg.upiId}`);
      if (cfg.accountNumber) {
        lines.push(`Bank: ${cfg.bankName}`);
        lines.push(`A/C: ${cfg.accountNumber} | IFSC: ${cfg.ifscCode}`);
      }
    }
    return lines.join('\n');
  }

  function compressImageFile(file, maxDim = 960, quality = 0.72) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => {
        const img = new Image();
        img.onload = () => {
          let w = img.width;
          let h = img.height;
          if (w > maxDim || h > maxDim) {
            if (w > h) { h = Math.round((h * maxDim) / w); w = maxDim; }
            else { w = Math.round((w * maxDim) / h); h = maxDim; }
          }
          const canvas = document.createElement('canvas');
          canvas.width = w;
          canvas.height = h;
          const ctx = canvas.getContext('2d');
          ctx.drawImage(img, 0, 0, w, h);
          resolve(canvas.toDataURL('image/jpeg', quality));
        };
        img.onerror = () => reject(new Error('Invalid image'));
        img.src = reader.result;
      };
      reader.onerror = () => reject(reader.error);
      reader.readAsDataURL(file);
    });
  }

  function openWhatsApp(phone, message) {
    const digits = String(phone || '').replace(/[^\d]/g, '');
    const target = digits.length === 10 ? `91${digits}` : digits;
    const url = target
      ? `https://wa.me/${target}?text=${encodeURIComponent(message)}`
      : `https://wa.me/?text=${encodeURIComponent(message)}`;
    global.open(url, '_blank', 'noopener,noreferrer');
  }

  const ICONS = {
    home: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"/></svg>',
    bookings: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M20 8h-3V4H3c-1.1 0-2 .9-2 2v11h2c0 1.66 1.34 3 3 3s3-1.34 3-3h6c0 1.66 1.34 3 3 3s3-1.34 3-3h2v-5l-3-4zM6 18.5c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zm13.5-9 1.96 2.5H17V9.5h2.5zm-1.5 9c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5z"/></svg>',
    parties: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5s-3 1.34-3 3 1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z"/></svg>',
    billing: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M19.5 3.5 18 2l-1.5 1.5L15 2l-1.5 1.5L12 2l-1.5 1.5L9 2 7.5 3.5 6 2v14H3v3c0 1.66 1.34 3 3 3h12c1.66 0 3-1.34 3-3V2l-1.5 1.5zM15 20H6c-.55 0-1-.45-1-1v-1h10v2zm4-1c0 .55-.45 1-1 1s-1-.45-1-1v-3H8V5h11v14z"/><path d="M9 7h6v2H9zm0 4h6v2H9zm7-4h2v2h-2zm0 4h2v2h-2z"/></svg>',
    fleet: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M18.92 6.01C18.72 5.42 18.16 5 17.5 5h-11c-.66 0-1.21.42-1.42 1.01L3 12v8c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-1h12v1c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-8l-2.08-5.99zM6.85 7h10.29l1.08 3.11H5.77L6.85 7zM19 17H5v-5h14v5z"/><circle cx="7.5" cy="14.5" r="1.5"/><circle cx="16.5" cy="14.5" r="1.5"/></svg>',
    more: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M4 8h4V4H4v4zm6 12h4v-4h-4v4zm-6 0h4v-4H4v4zm0-6h4v-4H4v4zm6 0h4v-4h-4v4zm6-10v4h4V4h-4zm-6 4h4V4h-4v4zm6 6h4v-4h-4v4zm0 6h4v-4h-4v4z"/></svg>',
    plus: '<svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"/></svg>',
    install: '<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M5 20h14v-2H5v2zm7-18v12.17l3.59-3.58L17 12l-5 5-5-5 1.41-1.41L11 14.17V2h1z"/></svg>',
    phone: '<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M6.62 10.79a15.05 15.05 0 0 0 6.59 6.59l2.2-2.2a1 1 0 0 1 1.01-.24c1.12.37 2.33.57 3.58.57a1 1 0 0 1 1 1V20a1 1 0 0 1-1 1C10.61 21 3 13.39 3 4a1 1 0 0 1 1-1h3.5a1 1 0 0 1 1 1c0 1.25.2 2.46.57 3.58a1 1 0 0 1-.25 1.01l-2.2 2.2z"/></svg>',
    whatsapp: '<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M12.04 2C6.58 2 2.13 6.45 2.13 11.91c0 1.75.46 3.45 1.32 4.95L2 22l5.25-1.38c1.45.79 3.08 1.21 4.79 1.21 5.46 0 9.91-4.45 9.91-9.91C21.95 6.45 17.5 2 12.04 2zm5.77 14.07c-.24.68-1.4 1.3-1.95 1.38-.51.08-1.15.11-1.85-.11-.43-.14-.98-.32-1.69-.63-2.97-1.28-4.91-4.27-5.06-4.47-.15-.2-1.21-1.61-1.21-3.07 0-1.46.77-2.18 1.04-2.48.27-.3.6-.37.8-.37.2 0 .4.01.57.01.18.01.43-.07.67.51.24.59.82 2.02.89 2.17.07.15.12.32.02.52-.1.2-.15.32-.3.5-.15.18-.31.4-.45.54-.15.15-.3.31-.13.61.18.3.78 1.29 1.68 2.09 1.15 1.03 2.12 1.35 2.42 1.5.3.15.48.12.66-.07.18-.2.75-.87.95-1.17.2-.3.4-.25.67-.15.27.1 1.72.81 2.02.96.3.15.5.22.57.34.07.12.07.7-.17 1.38z"/></svg>',
    print: '<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M19 8H5c-1.66 0-3 1.34-3 3v6h4v4h12v-4h4v-6c0-1.66-1.34-3-3-3zm-3 11H8v-5h8v5zm3-7c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1zm-1-9H6v4h12V3z"/></svg>',
    camera: '<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M9 2 7.17 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2h-3.17L15 2H9zm3 15c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5z"/></svg>',
    trash: '<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z"/></svg>',
    edit: '<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z"/></svg>',
    close: '<svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M19 6.41 17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"/></svg>',
    sun: '<svg viewBox="0 0 24 24" width="19" height="19" fill="currentColor"><path d="M12 7c-2.76 0-5 2.24-5 5s2.24 5 5 5 5-2.24 5-5-2.24-5-5-5zM2 13h2c.55 0 1-.45 1-1s-.45-1-1-1H2c-.55 0-1 .45-1 1s.45 1 1 1zm18 0h2c.55 0 1-.45 1-1s-.45-1-1-1h-2c-.55 0-1 .45-1 1s.45 1 1 1zM11 2v2c0 .55.45 1 1 1s1-.45 1-1V2c0-.55-.45-1-1-1s-1 .45-1 1zm0 18v2c0 .55.45 1 1 1s1-.45 1-1v-2c0-.55-.45-1-1-1s-1 .45-1 1z"/></svg>',
    logout: '<svg viewBox="0 0 24 24" width="19" height="19" fill="currentColor"><path d="m17 7-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z"/></svg>'
  };

  function icon(name) {
    return ICONS[name] || '';
  }

  global.HRCore = {
    COMPANY_IDS,
    COMPANY_DEFAULTS,
    DEFAULT_CATEGORIES,
    t,
    escapeHtml,
    uid,
    todayIsoDate,
    nowTime,
    displayDate,
    formatIndianDigits,
    formatRupees,
    paiseFromRsPs,
    splitRsPs,
    amountToWords,
    loadState,
    saveState,
    scheduleSave,
    verifyAdminPin,
    changeAdminPin,
    bookingTotalPaise,
    computePartyLedgers,
    computeDriverSummaries,
    computeReport,
    buildDriverWhatsAppMessage,
    buildInvoiceWhatsAppMessage,
    buildPartyPaymentReminderMessage,
    compressImageFile,
    openWhatsApp,
    icon
  };
})(window);
