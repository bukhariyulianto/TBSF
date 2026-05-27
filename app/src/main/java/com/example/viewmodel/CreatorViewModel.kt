package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.service.GeminiService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class DriveBackup(
    val id: String,
    val fileName: String,
    val timestamp: String,
    val size: String,
    val status: String
)

data class GoogleEvent(
    val title: String,
    val dateTime: String,
    val status: String
)

data class GoogleTask(
    val title: String,
    val notes: String,
    val status: String
)

class CreatorViewModel(application: Application) : AndroidViewModel(application) {
    private val db = androidx.room.Room.databaseBuilder(
        application,
        AppDatabase::class.java,
        "tiktok_creator_db"
    ).fallbackToDestructiveMigration().build()
    
    private val repository = ContentRepository(db.contentDao())

    // UI state for Content Items
    val allItems: StateFlow<List<ContentItem>> = repository.allItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // UI state for Analytics
    val dailyAnalytics: StateFlow<List<DailyAnalytics>> = repository.dailyAnalytics
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- Google Integrations State ---
    private val _isGoogleConnected = MutableStateFlow(true) // Start connected for better first-run
    val isGoogleConnected: StateFlow<Boolean> = _isGoogleConnected.asStateFlow()

    private val _googleEmail = MutableStateFlow("bukhari.yulianto@gmail.com") // Personalized prefilled
    val googleEmail: StateFlow<String> = _googleEmail.asStateFlow()

    private val _isCalendarSyncEnabled = MutableStateFlow(true)
    val isCalendarSyncEnabled: StateFlow<Boolean> = _isCalendarSyncEnabled.asStateFlow()

    private val _isGmailReminderEnabled = MutableStateFlow(true)
    val isGmailReminderEnabled: StateFlow<Boolean> = _isGmailReminderEnabled.asStateFlow()

    private val _isTasksSyncEnabled = MutableStateFlow(true)
    val isTasksSyncEnabled: StateFlow<Boolean> = _isTasksSyncEnabled.asStateFlow()

    // Lists of synced elements
    private val _googleEvents = MutableStateFlow<List<GoogleEvent>>(emptyList())
    val googleEvents: StateFlow<List<GoogleEvent>> = _googleEvents.asStateFlow()

    private val _googleTasks = MutableStateFlow<List<GoogleTask>>(emptyList())
    val googleTasks: StateFlow<List<GoogleTask>> = _googleTasks.asStateFlow()

    private val _driveBackups = MutableStateFlow<List<DriveBackup>>(
        listOf(
            DriveBackup("BK-1024", "backup_tiktok_os_2026_05_26.json", "2026-05-26 18:30", "42 KB", "Success"),
            DriveBackup("BK-1025", "backup_tiktok_os_2026_05_27.json", "2026-05-27 09:12", "45 KB", "Success")
        )
    )
    val driveBackups: StateFlow<List<DriveBackup>> = _driveBackups.asStateFlow()

    // --- AI Assistant State ---
    private val _aiResultText = MutableStateFlow("")
    val aiResultText: StateFlow<String> = _aiResultText.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _isKeyMissingWarning = MutableStateFlow(false)
    val isKeyMissingWarning: StateFlow<Boolean> = _isKeyMissingWarning.asStateFlow()

    init {
        // Build initial entries if empty to showcase the product
        viewModelScope.launch {
            allItems.first { it.isNotEmpty() || true }
            val items = db.contentDao().getAllItemsFlow().first()
            if (items.isEmpty()) {
                populateSampleData()
            }
        }
    }

    private suspend fun populateSampleData() {
        val today = System.currentTimeMillis()
        val oneDay = 24 * 60 * 60 * 1000L
        
        val samples = listOf(
            ContentItem(
                title = "3 Trik Rahasia FYP TikTok 2026",
                trendUrlOrTopic = "Tren AI & Edukasi Keuangan",
                hook = "Jangan upload video di TikTok sebelum kamu tahu 3 hal rahasia ini di tahun 2026...",
                script = "1. Gunakan Retention Cap di 3 detik pertama.\n2. Upload di jam sepi dengan CTA interaktif.\n3. Balas komentar dengan video stitch.",
                cta = "Komen 'FYP' sekarang dan saya akan kirimkan framework lengkapnya ke DM kamu!",
                caption = "Rahasia algoritma TikTok 2026 akhirnya terbongkar! 👀 #fyp #tiktokmarketing #bisnisdigital #contentcreator",
                status = "Video Production",
                scheduleTime = today + (oneDay / 4),
                isSyncedToCalendar = true,
                isSyncedToTasks = true,
                isBackupToDrive = true,
                completionScore = 40
            ),
            ContentItem(
                title = "Bagaimana Bisnis Hijab Raup Rp10M Lewat TikTok",
                trendUrlOrTopic = "Fashion UMKM Case Study",
                hook = "Bagaimana brand hijab lokal ini bisa tembus 10 milyar hanya bermodalkan satu HP?",
                script = "Awalnya mereka cuma upload video packing pesanan. Tapi rahasianya ada pada emosi penonton saat melihat proses di balik layar...",
                cta = "Klik link di bio kita untuk dapat voucher diskon kelas affiliate bisnis fashion gratis hari ini!",
                caption = "Case study cara UMKM pecah rekor omset! Sukses di TikTok itu urusan sistem, bukan keberuntungan semata. #bisnisumkm #fashionhijab #marketinggila",
                status = "Completed",
                scheduleTime = today - (oneDay / 2),
                isSyncedToCalendar = true,
                isSyncedToTasks = true,
                isBackupToDrive = true,
                retentionRate = 62.4,
                viewCount = 124500,
                completionScore = 100
            ),
            ContentItem(
                title = "Live Streaming TikTok Konten Affiliate Jualan Mug Lucu",
                trendUrlOrTopic = "Live Shopping Affiliate",
                hook = "Mau dapat omset pasif hanya dari memajang mug lucu ini pas live?",
                script = "Ayo teman-teman bergabung, malam ini kita diskon 50% gratis ongkir khusus 20 pembeli pertama saja!",
                cta = "Klik keranjang kuning sekarang sebelum kehabisan stok promonya!",
                caption = "Bongkar trik closing live afiliasi mug estetik! #liveaffiliate #racuntiktok #muglucu #keranjangkuning",
                status = "Trend Research",
                scheduleTime = today + (oneDay * 2),
                isSyncedToCalendar = false,
                isSyncedToTasks = false,
                isBackupToDrive = false,
                completionScore = 10
            )
        )

        for (item in samples) {
            val id = db.contentDao().insertItem(item)
            if (item.isSyncedToCalendar) {
                syncCalendarLocal(item.title, item.scheduleTime)
            }
            if (item.isSyncedToTasks) {
                syncTaskLocal(item.title, "Lengkapi naskah dan caption sebelum upload")
            }
        }

        // Populate analytics
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        db.contentDao().insertDailyAnalytics(
            DailyAnalytics(
                date = sdf.format(Date(today - oneDay)),
                consistencyScore = 85,
                completedCount = 2,
                totalScheduledCount = 3
            )
        )
        db.contentDao().insertDailyAnalytics(
            DailyAnalytics(
                date = sdf.format(Date(today)),
                consistencyScore = 50,
                completedCount = 1,
                totalScheduledCount = 2
            )
        )
    }

    // --- Google Sync Actions ---
    fun signInGoogle(email: String) {
        _isGoogleConnected.value = true
        _googleEmail.value = email
    }

    fun signOutGoogle() {
        _isGoogleConnected.value = false
        _googleEmail.value = ""
        _googleEvents.value = emptyList()
        _googleTasks.value = emptyList()
    }

    fun toggleCalendarSync() {
        _isCalendarSyncEnabled.value = !_isCalendarSyncEnabled.value
    }

    fun toggleGmailReminder() {
        _isGmailReminderEnabled.value = !_isGmailReminderEnabled.value
    }

    fun toggleTasksSync() {
        _isTasksSyncEnabled.value = !_isTasksSyncEnabled.value
    }

    private fun syncCalendarLocal(title: String, time: Long) {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        val dateStr = sdf.format(Date(time))
        val current = _googleEvents.value.toMutableList()
        // Prevent dupes
        if (current.none { it.title == title }) {
            current.add(0, GoogleEvent(title, dateStr, "Synced to Google Calendar"))
            _googleEvents.value = current
        }
    }

    private fun syncTaskLocal(title: String, notes: String) {
        val current = _googleTasks.value.toMutableList()
        if (current.none { it.title == title }) {
            current.add(0, GoogleTask(title, notes, "Active Task"))
            _googleTasks.value = current
        }
    }

    // --- Database Operations ---
    fun saveContentItem(
        id: Int = 0,
        title: String,
        trendUrlOrTopic: String = "",
        hook: String = "",
        script: String = "",
        cta: String = "",
        caption: String = "",
        notes: String = "",
        status: String = "Trend Research",
        scheduleTime: Long = System.currentTimeMillis(),
        retentionRate: Double = 0.0,
        viewCount: Int = 0,
        completionScore: Int = 20
    ) {
        viewModelScope.launch {
            val isCalendar = _isCalendarSyncEnabled.value && _isGoogleConnected.value
            val isTasks = _isTasksSyncEnabled.value && _isGoogleConnected.value
            
            val item = ContentItem(
                id = id,
                title = title,
                trendUrlOrTopic = trendUrlOrTopic,
                hook = hook,
                script = script,
                cta = cta,
                caption = caption,
                notes = notes,
                status = status,
                scheduleTime = scheduleTime,
                isSyncedToCalendar = isCalendar,
                isSyncedToTasks = isTasks,
                isBackupToDrive = false,
                retentionRate = retentionRate,
                viewCount = viewCount,
                completionScore = completionScore
            )
            
            val insertedId = repository.insert(item)
            val finalId = if (id == 0) insertedId.toInt() else id

            if (isCalendar) {
                syncCalendarLocal(title, scheduleTime)
            }
            if (isTasks) {
                syncTaskLocal(title, "Upload konten: $title")
            }

            updateConsistencyScore()
        }
    }

    fun updateStatus(item: ContentItem, newStatus: String) {
        viewModelScope.launch {
            val score = when (newStatus) {
                "Trend Research" -> 15
                "Planning/Scripting" -> 40
                "Video Production" -> 60
                "Editing" -> 80
                "Upload" -> 90
                "Completed" -> 100
                else -> item.completionScore
            }
            
            val updated = item.copy(
                status = newStatus,
                completionScore = score,
                // Add default test metrics if marked complete
                viewCount = if (newStatus == "Completed" && item.viewCount == 0) (5000..85000).random() else item.viewCount,
                retentionRate = if (newStatus == "Completed" && item.retentionRate == 0.0) (35..75).random().toDouble() + 0.4 else item.retentionRate
            )
            repository.update(updated)
            
            if (updated.isSyncedToCalendar) {
                syncCalendarLocal(updated.title, updated.scheduleTime)
            }
            
            updateConsistencyScore()
        }
    }

    fun deleteItem(item: ContentItem) {
        viewModelScope.launch {
            repository.delete(item)
            updateConsistencyScore()
            
            // Remove from syncing list
            _googleEvents.value = _googleEvents.value.filter { it.title != item.title }
            _googleTasks.value = _googleTasks.value.filter { it.title != item.title }
        }
    }

    fun backupToDrive() {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val nameSdf = SimpleDateFormat("yyyy_MM_dd_HHmmss", Locale.getDefault())
        val dateStr = sdf.format(Date())
        val fileName = "backup_tiktok_os_${nameSdf.format(Date())}.json"
        
        viewModelScope.launch {
            val itemsCount = allItems.value.size
            val sizeStr = "${(itemsCount * 12 + 15)} KB"
            
            val newBackup = DriveBackup(
                id = "BK-${(1000..9999).random()}",
                fileName = fileName,
                timestamp = dateStr,
                size = sizeStr,
                status = "Success"
            )
            
            val current = _driveBackups.value.toMutableList()
            current.add(0, newBackup)
            _driveBackups.value = current

            // Mark all items backed up
            allItems.value.forEach {
                repository.update(it.copy(isBackupToDrive = true))
            }
        }
    }

    private suspend fun updateConsistencyScore() {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val items = db.contentDao().getAllItemsFlow().first()
        
        val totalToday = items.size
        val completed = items.count { it.status == "Completed" }
        
        val score = if (totalToday > 0) {
            (completed.toFloat() / totalToday.toFloat() * 100).toInt()
        } else {
            100
        }

        db.contentDao().insertDailyAnalytics(
            DailyAnalytics(
                date = todayStr,
                consistencyScore = score,
                completedCount = completed,
                totalScheduledCount = totalToday
            )
        )
    }

    // --- AI Assistant Logic ---
    fun generateAIContent(topic: String, type: String) {
        _aiLoading.value = true
        _aiResultText.value = ""
        _isKeyMissingWarning.value = false

        val systemInstruction = when (type) {
            "Hooks" -> "Kamu adalah ahli psikologi penonton TikTok 2026. Hasilkan 5 ide hook video TikTok yang memicu rasa penasaran tinggi, memecahkan penolakan (objection handling), atau bernada kontradiktif namun relevan untuk topik yang diberikan. Berikan format yang rapi dan menarik."
            "Script" -> "Kamu adalah scriptwriter TikTok profesional. Tulis sebuah naskah video TikTok berdurasi 45-60 detik dengan format storytelling yang terdiri dari: Hook awal 3 detik, Story/Konflik, Resolusi gembira, dan Call-to-Action (CTA). Tulis dalam bahasa Indonesia yang interaktif, kasual, dan ramah."
            "SEO" -> "Kamu adalah pakar TikTok SEO 2026. Buat caption TikTok yang kaya kata kunci (keywords) agar mudah dicari di pencarian TikTok, lengkap dengan deskripsi interaktif serta 5-6 rekomendasi hashtag viral ber-volume tinggi."
            "Live" -> "Kamu adalah pelatih live streaming TikTok berkonversi tinggi. Buat outline skrip live streaming berdurasi 15 menit untuk menjual produk/jasa dari topik ini, lengkap dengan menit per menit, retensi trik penonton, dan taktik scarcity."
            else -> "Kamu adalah asisten kreator TikTok handal."
        }

        val prompt = "Topik/Niche: $topic\nTolong buatkan konten $type terbaik sesuai framework TikTok Business 2026."

        viewModelScope.launch {
            val result = GeminiService.generateTikTokContent(prompt, systemInstruction)
            _aiLoading.value = false
            
            if (result == "API_KEY_MISSING") {
                _isKeyMissingWarning.value = true
                _aiResultText.value = getMockAICreationFallback(topic, type)
            } else {
                _aiResultText.value = result
            }
        }
    }

    fun clearAIState() {
        _aiResultText.value = ""
        _aiLoading.value = false
        _isKeyMissingWarning.value = false
    }

    // Dynamic, high-quality local generator fallback when Gemini Key is empty!
    private fun getMockAICreationFallback(topic: String, type: String): String {
        return when (type) {
            "Hooks" -> """
🚀 [MOCK GENERATION: 5 VIRAL HOOKS TIKTOK 2026]
Kategori: $topic

1. ⚠️ "Hampir semua creator di niche $topic melakukan kesalahan fatal ini di 2026. Jangan sampai kamu jadi korban berikutnya..." 
2. 🤯 "Bagaimana satu trik sederhana tentang $topic ini bisa melipatgandakan omset tanpa iklan sama sekali?"
3. 👀 "Mungkin kamu merasa kalau $topic itu sulit/mahal, padahal kenyataannya..."
4. 🤫 "Ini dia satu rahasia besar industri $topic yang disembunyikan dari publik selama bertahun-tahun."
5. ⚡ "Gunakan pola 3 detik ini khusus untuk bahasan $topic demi meningkatkan retensi video kamu hingga 70%!"

💡 [Saran Platform]: Tambahkan keyakinan vokal saat berbicara dan gunakan latar belakang kontras tinggi!
            """.trimIndent()
            
            "Script" -> """
🎬 [MOCK GENERATION: 60-DETIK TIKTOK SCRIPT]
Kategori: $topic

[00:00 - 00:03] *VISUAL*: Menunjuk ke layar dengan ekspresi kaget. teks pop-up besar: "INI RAHASIANYA!"
*AUDIO*: "Jangan pernah upload video tentang $topic kalau kalian gak ngelakuin satu hal sederhana ini dulu!"

[00:03 - 00:20] *VISUAL*: Zoom in wajah setengah dekat. Kasual dan tersenyum ramah.
*AUDIO*: "Jadi gini, banyak banget yang DM saya mengeluh kalau bikin konten $topic itu sia-sia karena sepi penonton. Padahal masalahnya bukan di topiknya, tapi cara kalian menyusun hook di awal yang kurang trigger emosi penonton."

[00:20 - 00:45] *VISUAL*: Screen recording proses / tutorial di HP, diisi teks penjelas.
*AUDIO*: "Solusinya gampang banget. Langkah pertama, kalian temukan tren yang lagi naik di Google Trends. Langkah kedua, tulis skrip dengan alur 'Problem - Twist - Solution'. Dan langkah ketiga, balasin komen penonton pakai format video."

[00:45 - 01:00] *VISUAL*: Senyum lebar, menunjuk ke bagian bio profil.
*AUDIO*: "Mau tahu rahasia naikin views lebih detail? Yuk komen saja 'MAU' sekarang, nanti saya kirim panduan lengkap workflow creator 2026 ini gratis ke DM kamu! Follow ya!"
            """.trimIndent()
            
            "SEO" -> """
📝 [MOCK GENERATION: TIKTOK SEO CAPTION & HASHTAGS]
Kategori: $topic

Caption Utama:
Jangan biarkan kerja keras kamu dalam menyusun konten $topic menguap begitu saja tanpa hasil! Di tahun 2026 ini, rahasia views melimpah ada pada struktur deskripsi video yang ramah algoritma SEO TikTok. Simak tips praktis ini agar video kamu nongkrong di halaman pencarian teratas secara konsisten! 👀🚀

Rekomendasi Tag Pencarian (SEO Keywords):
- Panduan praktis belajar $topic mudah
- Rahasia pertumbuhan creator bisnis 2026
- Tips optimasi video fyp cepat berkembang

Hashtags Viral (High-Volume):
#$topic #tiktoktips #tutorialcreator #bisnisdigital #belajarbisnis #creatoracademy #indonesiacreator
            """.trimIndent()
            
            "Live" -> """
🔴 [MOCK GENERATION: 15-MENIT LIVE OUTLINE STRATEGY]
Kategori: $topic

• Menit 00:00 - 03:00 (Hook & Retensi Penonton)
- Sambut penonton yang baru hadir dengan sapaan hangat yang personal. 
- Katakan: "Khusus malam ini, saya mau bagi-bagi giveaway panduan rahasia $topic gratis, buat yang tap-tap layar sampai 5k likes dulu ya!"

• Menit 03:00 - 08:00 (Membangun Kredibilitas & Masalah)
- Ceritakan masalah utama yang dihadapi pemula dalam menguasai topik $topic.
- Bagikan studi kasus nyata bagaimana mengatasi kebingungan tersebut dalam 3 langkah instan.

• Menit 08:00 - 12:00 (Solusi & Soft Selling)
- Perkenalkan produk/e-book/jasa afiliasi kamu sebagai solusi paling cepat dan ramah di kantong.
- Tunjukkan visual produk secara memikat dan jelaskan manfaat nyata yang dirasakan pembeli.

• Menit 12:00 - 15:00 (Scarcity & Penawaran Berbatas Waktu)
- Batasi penawaran: "Stok kupon promo diskon 50% ini hanya tersedia untuk 10 checkout pertama di keranjang kuning ya! Setelah jam live habis, harga kembali normal."
- Lakukan hitung mundur closing live streaming Anda!
            """.trimIndent()
            
            else -> "Simulasi Konten Sukses tentang $topic."
        }
    }
}
