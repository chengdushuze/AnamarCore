package com.anamar.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import java.util.Locale

data class AppStrings(
    val tabGames: String,
    val tabTweaks: String,
    val tabSpecs: String,
    val tabProfile: String,
    val gamesTitle: String,
    val continuePlaying: String,
    val play: String,
    val slideToPlay: String,
    val yourGames: String,
    val tapGameToTweak: String,
    val unlockSystemTweaks: String,
    val tweaksTitle: String,
    val activateTweaks: String,
    val activate: String,
    val overlaySection: String,
    val touchSection: String,
    val systemTweaksSection: String,
    val fpsMonitor: String,
    val crosshair: String,
    val inGamePanel: String,
    val screenRecorder: String,
    val touchSensitivity: String,
    val touchMapping: String,
    val animationSpeed: String,
    val networkFocus: String,
    val stopBgScan: String,
    val refreshRate: String,
    val smallestWidth: String,
    val turnOffVibration: String,
    val footstepBoost: String,
    val compile: String,
    val resetGraphics: String,
    val specsTitle: String,
    val profileTitle: String,
    val connection: String,
    val appSection: String,
    val permissions: String,
    val language: String,
    val tutorial: String,
    val about: String,
    val version: String,
    val telegramChannel: String,
    val telegramSubtitle: String,
    val powerOff: String,
    val skip: String,
    val back: String,
    val next: String,
    val getStarted: String,
    val notActive: String,
    val active: String,
    val granted: String
)

private val EN = AppStrings(
    tabGames = "Games", tabTweaks = "Tweaks", tabSpecs = "Specs", tabProfile = "Profile",
    gamesTitle = "Games", continuePlaying = "Continue playing", play = "Play", slideToPlay = "Slide to play",
    yourGames = "Your games", tapGameToTweak = "Tap a game to tweak", unlockSystemTweaks = "Unlock system tweaks",
    tweaksTitle = "Tweaks", activateTweaks = "Activate tweaks", activate = "Activate",
    overlaySection = "Overlay", touchSection = "Touch", systemTweaksSection = "System tweaks",
    fpsMonitor = "FPS monitor", crosshair = "Crosshair", inGamePanel = "In-game panel",
    screenRecorder = "Screen recorder", touchSensitivity = "Touch sensitivity", touchMapping = "TouchMapping",
    animationSpeed = "Animation speed", networkFocus = "Network focus", stopBgScan = "Stop background scan",
    refreshRate = "Refresh rate", smallestWidth = "Smallest width", turnOffVibration = "Turn off vibration",
    footstepBoost = "Footstep boost", compile = "Compile", resetGraphics = "Reset graphics",
    specsTitle = "Device Specs", profileTitle = "Profile", connection = "Connection", appSection = "App",
    permissions = "Permissions", language = "Language", tutorial = "Tutorial", about = "About",
    version = "Version", telegramChannel = "Telegram channel", telegramSubtitle = "Anamar Core help & updates",
    powerOff = "Power Off Anamar Core", skip = "Skip", back = "Back", next = "Next",
    getStarted = "Get Started", notActive = "Not active", active = "Active", granted = "granted"
)

private val ID = EN.copy(
    tabGames = "Game", tabTweaks = "Tweak", tabSpecs = "Spek", tabProfile = "Profil",
    gamesTitle = "Game", continuePlaying = "Lanjut main", play = "Main", slideToPlay = "Geser untuk main",
    yourGames = "Game kamu", tapGameToTweak = "Ketuk game untuk atur", unlockSystemTweaks = "Aktifkan tweak sistem",
    tweaksTitle = "Tweak", activateTweaks = "Aktifkan tweak", activate = "Aktifkan",
    overlaySection = "Overlay", touchSection = "Sentuhan", systemTweaksSection = "Tweak sistem",
    fpsMonitor = "Monitor FPS", inGamePanel = "Panel dalam game", screenRecorder = "Perekam layar",
    touchSensitivity = "Sensitivitas sentuh", animationSpeed = "Kecepatan animasi",
    networkFocus = "Fokus jaringan", stopBgScan = "Hentikan pindai latar", refreshRate = "Refresh rate",
    smallestWidth = "Lebar terkecil (DPI)", turnOffVibration = "Matikan getaran", footstepBoost = "Boost langkah",
    compile = "Kompilasi", resetGraphics = "Reset grafis", specsTitle = "Spesifikasi Perangkat",
    profileTitle = "Profil", connection = "Koneksi", appSection = "Aplikasi", permissions = "Izin",
    language = "Bahasa", tutorial = "Tutorial", about = "Tentang", version = "Versi",
    telegramChannel = "Channel Telegram", telegramSubtitle = "Bantuan & update Anamar Core",
    powerOff = "Matikan Anamar Core", skip = "Lewati", back = "Kembali", next = "Lanjut",
    getStarted = "Mulai", notActive = "Tidak aktif", active = "Aktif", granted = "diizinkan"
)

private val PT_BR = EN.copy(
    tabGames = "Jogos", tabTweaks = "Ajustes", tabSpecs = "Specs", tabProfile = "Perfil",
    gamesTitle = "Jogos", continuePlaying = "Continuar jogando", play = "Jogar", slideToPlay = "Deslize para jogar",
    yourGames = "Seus jogos", tapGameToTweak = "Toque para ajustar", unlockSystemTweaks = "Desbloquear ajustes",
    tweaksTitle = "Ajustes", activateTweaks = "Ativar ajustes", activate = "Ativar",
    overlaySection = "Sobreposição", touchSection = "Toque", systemTweaksSection = "Ajustes do sistema",
    fpsMonitor = "Monitor FPS", crosshair = "Mira", inGamePanel = "Painel no jogo",
    screenRecorder = "Gravador de tela", touchSensitivity = "Sensibilidade", animationSpeed = "Animações",
    networkFocus = "Foco de rede", stopBgScan = "Parar varredura", refreshRate = "Taxa de atualização",
    smallestWidth = "Menor largura (DPI)", turnOffVibration = "Desativar vibração", footstepBoost = "Reforço de passos",
    compile = "Compilar", resetGraphics = "Resetar gráficos", specsTitle = "Especificações",
    profileTitle = "Perfil", connection = "Conexão", appSection = "App", permissions = "Permissões",
    language = "Idioma", tutorial = "Tutorial", about = "Sobre", version = "Versão",
    telegramChannel = "Canal Telegram", telegramSubtitle = "Suporte e atualizações",
    powerOff = "Desligar Anamar Core", skip = "Pular", back = "Voltar", next = "Próximo",
    getStarted = "Começar", notActive = "Inativo", active = "Ativo", granted = "concedidas"
)

private val ES = EN.copy(
    tabGames = "Juegos", tabTweaks = "Ajustes", tabSpecs = "Specs", tabProfile = "Perfil",
    gamesTitle = "Juegos", continuePlaying = "Seguir jugando", play = "Jugar", slideToPlay = "Desliza para jugar",
    yourGames = "Tus juegos", tapGameToTweak = "Toca para configurar", unlockSystemTweaks = "Activar ajustes",
    tweaksTitle = "Ajustes", activateTweaks = "Activar ajustes", activate = "Activar",
    overlaySection = "Superposición", touchSection = "Táctil", systemTweaksSection = "Ajustes del sistema",
    fpsMonitor = "Monitor FPS", crosshair = "Mira", inGamePanel = "Panel en juego",
    screenRecorder = "Grabador", touchSensitivity = "Sensibilidad", animationSpeed = "Animaciones",
    networkFocus = "Enfoque de red", stopBgScan = "Detener escaneo", refreshRate = "Frecuencia",
    smallestWidth = "Ancho mínimo (DPI)", turnOffVibration = "Quitar vibración", footstepBoost = "Realce de pasos",
    compile = "Compilar", resetGraphics = "Restablecer gráficos", specsTitle = "Especificaciones",
    profileTitle = "Perfil", connection = "Conexión", appSection = "App", permissions = "Permisos",
    language = "Idioma", tutorial = "Tutorial", about = "Acerca de", version = "Versión",
    telegramChannel = "Canal de Telegram", telegramSubtitle = "Ayuda y novedades",
    powerOff = "Apagar Anamar Core", skip = "Saltar", back = "Atrás", next = "Siguiente",
    getStarted = "Empezar", notActive = "Inactivo", active = "Activo", granted = "concedidos"
)

private val VI = EN.copy(
    tabGames = "Trò chơi", tabTweaks = "Tinh chỉnh", tabSpecs = "Cấu hình", tabProfile = "Hồ sơ",
    gamesTitle = "Trò chơi", continuePlaying = "Tiếp tục chơi", play = "Chơi", slideToPlay = "Trượt để chơi",
    yourGames = "Trò chơi của bạn", tapGameToTweak = "Chạm để tinh chỉnh", unlockSystemTweaks = "Mở khóa tinh chỉnh",
    tweaksTitle = "Tinh chỉnh", activateTweaks = "Kích hoạt", activate = "Bật",
    overlaySection = "Lớp phủ", touchSection = "Cảm ứng", systemTweaksSection = "Hệ thống",
    fpsMonitor = "Theo dõi FPS", crosshair = "Tâm ngắm", inGamePanel = "Bảng trong game",
    screenRecorder = "Quay màn hình", touchSensitivity = "Độ nhạy", animationSpeed = "Tốc độ hoạt ảnh",
    networkFocus = "Ưu tiên mạng", stopBgScan = "Dừng quét nền", refreshRate = "Tần số quét",
    smallestWidth = "DPI tối thiểu", turnOffVibration = "Tắt rung", footstepBoost = "Tăng bước chân",
    compile = "Biên dịch", resetGraphics = "Đặt lại đồ họa", specsTitle = "Cấu hình máy",
    profileTitle = "Hồ sơ", connection = "Kết nối", appSection = "Ứng dụng", permissions = "Quyền",
    language = "Ngôn ngữ", tutorial = "Hướng dẫn", about = "Giới thiệu", version = "Phiên bản",
    telegramChannel = "Kênh Telegram", telegramSubtitle = "Hỗ trợ & cập nhật",
    powerOff = "Tắt Anamar Core", skip = "Bỏ qua", back = "Quay lại", next = "Tiếp",
    getStarted = "Bắt đầu", notActive = "Chưa bật", active = "Đang bật", granted = "đã cấp"
)

private val TH = EN.copy(
    tabGames = "เกม", tabTweaks = "ปรับแต่ง", tabSpecs = "สเปก", tabProfile = "โปรไฟล์",
    gamesTitle = "เกม", continuePlaying = "เล่นต่อ", play = "เล่น", slideToPlay = "เลื่อนเพื่อเล่น",
    yourGames = "เกมของคุณ", tapGameToTweak = "แตะเกมเพื่อตั้งค่า", unlockSystemTweaks = "ปลดล็อกการปรับแต่ง",
    tweaksTitle = "ปรับแต่ง", activateTweaks = "เปิดใช้งาน", activate = "เปิดใช้",
    fpsMonitor = "มอนิเตอร์ FPS", crosshair = "เป้าเล็ง", inGamePanel = "แผงในเกม",
    screenRecorder = "บันทึกหน้าจอ", refreshRate = "รีเฟรชเรต", permissions = "สิทธิ์",
    language = "ภาษา", tutorial = "วิธีใช้", about = "เกี่ยวกับ", version = "เวอร์ชัน",
    telegramChannel = "ช่อง Telegram", telegramSubtitle = "ช่วยเหลือและอัปเดต",
    powerOff = "ปิด Anamar Core", skip = "ข้าม", back = "กลับ", next = "ถัดไป",
    getStarted = "เริ่มต้น", notActive = "ไม่ทำงาน", active = "ทำงานอยู่", granted = "อนุญาตแล้ว"
)

private val UR = EN.copy(
    tabGames = "گیمز", tabTweaks = "ٹویئکس", tabSpecs = "اسپیکس", tabProfile = "پروفائل",
    gamesTitle = "گیمز", continuePlaying = "کھیل جاری رکھیں", play = "کھیلیں", slideToPlay = "کھیلنے کے لیے سلائیڈ کریں",
    yourGames = "آپ کے گیمز", tapGameToTweak = "سیٹنگ کے لیے گیم پر ٹیپ کریں", unlockSystemTweaks = "سسٹم ٹویئکس فعال کریں",
    tweaksTitle = "ٹویئکس", activateTweaks = "ٹویئکس فعال کریں", activate = "فعال کریں",
    overlaySection = "اوورلے", touchSection = "ٹچ", systemTweaksSection = "سسٹم ٹویئکس",
    fpsMonitor = "FPS مانیٹر", crosshair = "کراس ہیئر", inGamePanel = "ان گیم پینل",
    screenRecorder = "اسکرین ریکارڈر", touchSensitivity = "ٹچ سینسٹیوٹی", animationSpeed = "اینیمیشن اسپیڈ",
    networkFocus = "نیٹ ورک فوکس", stopBgScan = "بیک گراؤنڈ اسکین بند کریں", refreshRate = "ریفریش ریٹ",
    smallestWidth = "DPI چوڑائی", turnOffVibration = "وائبریشن بند کریں", footstepBoost = "فٹ اسٹیپ بوسٹ",
    compile = "کمپائل", resetGraphics = "گرافکس ری سیٹ", specsTitle = "ڈیوائس اسپیکس",
    profileTitle = "پروفائل", connection = "کنکشن", appSection = "ایپ", permissions = "اجازتیں",
    language = "زبان", tutorial = "ٹیوٹوریل", about = "بارے میں", version = "ورژن",
    telegramChannel = "ٹیلیگرام چینل", telegramSubtitle = "مدد اور اپڈیٹس",
    powerOff = "Anamar Core بند کریں", skip = "اسکپ", back = "واپس", next = "اگلا",
    getStarted = "شروع کریں", notActive = "غیر فعال", active = "فعال", granted = "منظور"
)

private val HI = EN.copy(
    tabGames = "गेम्स", tabTweaks = "ट्वीक्स", tabSpecs = "स्पेक्स", tabProfile = "प्रोफ़ाइल",
    gamesTitle = "गेम्स", continuePlaying = "खेलना जारी रखें", play = "खेलें", slideToPlay = "खेलने के लिए स्लाइड करें",
    yourGames = "आपके गेम्स", tapGameToTweak = "सेटिंग के लिए गेम पर टैप करें", unlockSystemTweaks = "सिस्टम ट्वीक्स अनलॉक करें",
    tweaksTitle = "ट्वीक्स", activateTweaks = "ट्वीक्स सक्रिय करें", activate = "सक्रिय करें",
    overlaySection = "ओवरले", touchSection = "टच", systemTweaksSection = "सिस्टम ट्वीक्स",
    fpsMonitor = "FPS मॉनिटर", crosshair = "क्रॉसहेयर", inGamePanel = "इन-गेम पैनल",
    screenRecorder = "स्क्रीन रिकॉर्डर", touchSensitivity = "टच सेंसिटिविटी", animationSpeed = "एनिमेशन स्पीड",
    networkFocus = "नेटवर्क फोकस", stopBgScan = "बैकग्राउंड स्कैन बंद", refreshRate = "रिफ्रेश रेट",
    smallestWidth = "DPI चौड़ाई", turnOffVibration = "वाइब्रेशन बंद", footstepBoost = "फुटस्टेप बूस्ट",
    compile = "कंपाइल", resetGraphics = "ग्राफिक्स रीसेट", specsTitle = "डिवाइस स्पेक्स",
    profileTitle = "प्रोफ़ाइल", connection = "कनेक्शन", appSection = "ऐप", permissions = "अनुमतियाँ",
    language = "भाषा", tutorial = "ट्यूटोरियल", about = "परिचय", version = "वर्ज़न",
    telegramChannel = "टेलीग्राम चैनल", telegramSubtitle = "सहायता और अपडेट्स",
    powerOff = "Anamar Core बंद करें", skip = "छोड़ें", back = "पीछे", next = "आगे",
    getStarted = "शुरू करें", notActive = "निष्क्रिय", active = "सक्रिय", granted = "अनुमत"
)

fun stringsForLanguage(code: String): AppStrings {
    val resolved = if (code == "system") Locale.getDefault().language else code
    return when (resolved) {
        "in", "id" -> ID
        "pt-BR", "pt" -> PT_BR
        "es" -> ES
        "vi" -> VI
        "th" -> TH
        "ur" -> UR
        "hi" -> HI
        else -> EN
    }
}

val LocalAppStrings = compositionLocalOf { EN }

@Composable
fun appStrings(): AppStrings = LocalAppStrings.current
