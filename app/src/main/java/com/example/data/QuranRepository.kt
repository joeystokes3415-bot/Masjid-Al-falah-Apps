package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class QuranRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private var cachedSurahList: List<QuranSurahSummary>? = null
    private val cachedDetails = mutableMapOf<Int, QuranSurahDetail>()

    suspend fun getSurahList(): Result<List<QuranSurahSummary>> = withContext(Dispatchers.IO) {
        cachedSurahList?.let { return@withContext Result.success(it) }
        try {
            val req = Request.Builder()
                .url("https://api.alquran.cloud/v1/surah")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.success(fallbackSurahList())
                }
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val data = json.getJSONArray("data")
                val list = buildList(data.length()) {
                    for (i in 0 until data.length()) {
                        val obj = data.getJSONObject(i)
                        val number = obj.getInt("number")
                        val rev = obj.optString("revelationType", "Meccan")
                        add(
                            QuranSurahSummary(
                                number = number,
                                nameArabic = obj.optString("name", ""),
                                englishName = obj.optString("englishName", "Surah $number"),
                                indonesianMeaning = SURAH_INDONESIAN_MEANINGS[number]
                                    ?: obj.optString("englishNameTranslation", ""),
                                numberOfAyahs = obj.optInt("numberOfAyahs", 0),
                                revelationType = if (rev.equals("Meccan", true)) "Makkiyah" else "Madaniyah"
                            )
                        )
                    }
                }
                cachedSurahList = list
                Result.success(list)
            }
        } catch (_: Exception) {
            Result.success(fallbackSurahList())
        }
    }

    suspend fun getSurahDetail(number: Int): Result<QuranSurahDetail> = withContext(Dispatchers.IO) {
        cachedDetails[number]?.let { return@withContext Result.success(it) }
        try {
            val url = "https://api.alquran.cloud/v1/surah/$number/editions/quran-uthmani,id.indonesian,ar.alafasy"
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val fb = fallbackDetail(number)
                    return@withContext if (fb != null) Result.success(fb)
                    else Result.failure(IllegalStateException("Gagal memuat Surah $number (${resp.code})."))
                }
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val editions = json.getJSONArray("data")
                if (editions.length() < 2) {
                    val fb = fallbackDetail(number)
                    return@withContext if (fb != null) Result.success(fb)
                    else Result.failure(IllegalStateException("Data surah tidak lengkap."))
                }

                val arabicEd = editions.getJSONObject(0)
                val transEd = editions.getJSONObject(1)
                val audioEd = if (editions.length() >= 3) editions.getJSONObject(2) else null

                val arabicAyahs = arabicEd.getJSONArray("ayahs")
                val transAyahs = transEd.getJSONArray("ayahs")
                val audioAyahs = audioEd?.optJSONArray("ayahs")

                val rev = arabicEd.optString("revelationType", "Meccan")
                val summary = QuranSurahSummary(
                    number = arabicEd.getInt("number"),
                    nameArabic = arabicEd.optString("name", ""),
                    englishName = arabicEd.optString("englishName", "Surah $number"),
                    indonesianMeaning = SURAH_INDONESIAN_MEANINGS[number]
                        ?: arabicEd.optString("englishNameTranslation", ""),
                    numberOfAyahs = arabicEd.optInt("numberOfAyahs", arabicAyahs.length()),
                    revelationType = if (rev.equals("Meccan", true)) "Makkiyah" else "Madaniyah"
                )

                val ayahs = buildList(arabicAyahs.length()) {
                    for (i in 0 until arabicAyahs.length()) {
                        val aObj = arabicAyahs.getJSONObject(i)
                        val tObj = if (i < transAyahs.length()) transAyahs.getJSONObject(i) else null
                        val auObj = if (audioAyahs != null && i < audioAyahs.length()) audioAyahs.getJSONObject(i) else null
                        val globalNo = aObj.optInt("number", 1)
                        val numInSurah = aObj.optInt("numberInSurah", i + 1)
                        val audioUrl = auObj?.optString("audio").orEmpty().ifBlank {
                            "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalNo.mp3"
                        }
                        add(
                            QuranAyah(
                                numberInSurah = numInSurah,
                                globalNumber = globalNo,
                                arabicText = aObj.optString("text", ""),
                                translationId = tObj?.optString("text", "") ?: "",
                                audioUrl = audioUrl
                            )
                        )
                    }
                }

                val detail = QuranSurahDetail(summary = summary, ayahs = ayahs, isOfflineFallback = false)
                cachedDetails[number] = detail
                Result.success(detail)
            }
        } catch (e: Exception) {
            val fb = fallbackDetail(number)
            if (fb != null) Result.success(fb)
            else Result.failure(e)
        }
    }

    fun fallbackSurahList(): List<QuranSurahSummary> = listOf(
        QuranSurahSummary(1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Fatihah", "Pembukaan", 7, "Makkiyah"),
        QuranSurahSummary(112, "سُورَةُ الإِخْلَاصِ", "Al-Ikhlas", "Ikhlas", 4, "Makkiyah"),
        QuranSurahSummary(113, "سُورَةُ الفَلَقِ", "Al-Falaq", "Waktu Subuh", 5, "Makkiyah"),
        QuranSurahSummary(114, "سُورَةُ النَّاسِ", "An-Nas", "Manusia", 6, "Makkiyah")
    )

    fun fallbackDetail(number: Int): QuranSurahDetail? = when (number) {
        1 -> QuranSurahDetail(
            summary = QuranSurahSummary(1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Fatihah", "Pembukaan", 7, "Makkiyah"),
            isOfflineFallback = true,
            ayahs = listOf(
                QuranAyah(1, 1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "Dengan menyebut nama Allah Yang Maha Pemurah lagi Maha Penyayang.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3"),
                QuranAyah(2, 2, "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", "Segala puji bagi Allah, Tuhan semesta alam.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/2.mp3"),
                QuranAyah(3, 3, "ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "Maha Pemurah lagi Maha Penyayang.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/3.mp3"),
                QuranAyah(4, 4, "مَٰلِكِ يَوْمِ ٱلدِّينِ", "Yang menguasai di Hari Pembalasan.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/4.mp3"),
                QuranAyah(5, 5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "Hanya Engkaulah yang kami sembah, dan hanya kepada Engkaulah kami meminta pertolongan.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/5.mp3"),
                QuranAyah(6, 6, "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ", "Tunjukilah kami jalan yang lurus,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6.mp3"),
                QuranAyah(7, 7, "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ ٱلْمَغْضُوبِ عَلَيْهِمْ وَلَا ٱلضَّآلِّينَ", "(yaitu) jalan orang-orang yang telah Engkau beri nikmat kepada mereka; bukan (jalan) mereka yang dimurkai dan bukan (pula jalan) mereka yang sesat.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/7.mp3")
            )
        )
        112 -> QuranSurahDetail(
            summary = QuranSurahSummary(112, "سُورَةُ الإِخْلَاصِ", "Al-Ikhlas", "Ikhlas", 4, "Makkiyah"),
            isOfflineFallback = true,
            ayahs = listOf(
                QuranAyah(1, 6222, "قُلْ هُوَ ٱللَّهُ أَحَدٌ", "Katakanlah: \"Dialah Allah, Yang Maha Esa.\"", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6222.mp3"),
                QuranAyah(2, 6223, "ٱللَّهُ ٱلصَّمَدُ", "Allah adalah Tuhan yang bergantung kepada-Nya segala sesuatu.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6223.mp3"),
                QuranAyah(3, 6224, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "Dia tiada beranak dan tidak pula diperanakkan,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6224.mp3"),
                QuranAyah(4, 6225, "وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ", "dan tidak ada seorang pun yang setara dengan Dia.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6225.mp3")
            )
        )
        113 -> QuranSurahDetail(
            summary = QuranSurahSummary(113, "سُورَةُ الفَلَقِ", "Al-Falaq", "Waktu Subuh", 5, "Makkiyah"),
            isOfflineFallback = true,
            ayahs = listOf(
                QuranAyah(1, 6226, "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ", "Katakanlah: \"Aku berlindung kepada Tuhan Yang Menguasai subuh,\"", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6226.mp3"),
                QuranAyah(2, 6227, "مِن شَرِّ مَا خَلَقَ", "dari kejahatan makhluk-Nya,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6227.mp3"),
                QuranAyah(3, 6228, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "dan dari kejahatan malam apabila telah gelap gulita,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6228.mp3"),
                QuranAyah(4, 6229, "وَمِن شَرِّ ٱلنَّفَّٰثَٰتِ فِى ٱلْعُقَدِ", "dan dari kejahatan wanita-wanita tukang sihir yang menghembus pada buhul-buhul,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6229.mp3"),
                QuranAyah(5, 6230, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "dan dari kejahatan pendengki bila ia dengki.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6230.mp3")
            )
        )
        114 -> QuranSurahDetail(
            summary = QuranSurahSummary(114, "سُورَةُ النَّاسِ", "An-Nas", "Manusia", 6, "Makkiyah"),
            isOfflineFallback = true,
            ayahs = listOf(
                QuranAyah(1, 6231, "قُلْ أَعُوذُ بِرَبِّ ٱلنَّاسِ", "Katakanlah: \"Aku berlindung kepada Tuhan (yang memelihara dan menguasai) manusia.\"", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6231.mp3"),
                QuranAyah(2, 6232, "مَلِكِ ٱلنَّاسِ", "Raja manusia.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6232.mp3"),
                QuranAyah(3, 6233, "إِلَٰهِ ٱلنَّاسِ", "Sembahan manusia.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6233.mp3"),
                QuranAyah(4, 6234, "مِن شَرِّ ٱلْوَسْوَاسِ ٱلْخَنَّاسِ", "Dari kejahatan (bisikan) syaitan yang biasa bersembunyi,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6234.mp3"),
                QuranAyah(5, 6235, "ٱلَّذِى يُوَسْوِسُ فِى صُدُورِ ٱلنَّاسِ", "yang membisikkan (kejahatan) ke dalam dada manusia,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6235.mp3"),
                QuranAyah(6, 6236, "مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ", "dari (golongan) jin dan manusia.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6236.mp3")
            )
        )
        else -> null
    }

    companion object {
        private val SURAH_INDONESIAN_MEANINGS = mapOf(
            1 to "Pembukaan", 2 to "Sapi Betina", 3 to "Keluarga Imran", 4 to "Wanita",
            5 to "Hidangan", 6 to "Binatang Ternak", 7 to "Tempat Tertinggi", 8 to "Rampasan Perang",
            9 to "Pengampunan", 10 to "Yunus", 11 to "Hud", 12 to "Yusuf", 13 to "Guruh",
            14 to "Ibrahim", 15 to "Bukit Batu", 16 to "Lebah", 17 to "Perjalanan Malam",
            18 to "Gua", 19 to "Maryam", 20 to "Ta Ha", 21 to "Para Nabi", 22 to "Haji",
            23 to "Orang Mukmin", 24 to "Cahaya", 25 to "Pembeda", 26 to "Para Penyair",
            27 to "Semut", 28 to "Kisah", 29 to "Laba-Laba", 30 to "Romawi", 31 to "Luqman",
            32 to "Sajdah", 33 to "Golongan Bersekutu", 34 to "Saba'", 35 to "Pencipta",
            36 to "Ya Sin", 37 to "Barisan", 38 to "Shad", 39 to "Rombongan", 40 to "Maha Pengampun",
            41 to "Yang Dijelaskan", 42 to "Musyawarah", 43 to "Perhiasan", 44 to "Kabut",
            45 to "Yang Bertekuk Lutut", 46 to "Bukit Pasir", 47 to "Muhammad", 48 to "Kemenangan",
            49 to "Kamar-Kamar", 50 to "Qaf", 51 to "Angin Yang Menerbangkan", 52 to "Bukit",
            53 to "Bintang", 54 to "Bulan", 55 to "Yang Maha Pemurah", 56 to "Hari Kiamat",
            57 to "Besi", 58 to "Wanita Yang Mengajukan Gugatan", 59 to "Pengusiran", 60 to "Wanita Yang Diuji",
            61 to "Barisan", 62 to "Hari Jumat", 63 to "Orang Munafik", 64 to "Hari Dinampakkan Kesalahan",
            65 to "Talak", 66 to "Mengharamkan", 67 to "Kerajaan", 68 to "Pena", 69 to "Hari Kiamat",
            70 to "Tempat Naik", 71 to "Nuh", 72 to "Jin", 73 to "Orang Yang Berselimut",
            74 to "Orang Yang Berkemul", 75 to "Hari Kiamat", 76 to "Manusia", 77 to "Malaikat Yang Diutus",
            78 to "Berita Besar", 79 to "Malaikat Pencabut", 80 to "Ia Bermuka Masam", 81 to "Menggulung",
            82 to "Terbelah", 83 to "Orang Yang Curang", 84 to "Terbelah", 85 to "Gugusan Bintang",
            86 to "Yang Datang Di Malam Hari", 87 to "Yang Paling Tinggi", 88 to "Hari Pembalasan",
            89 to "Fajar", 90 to "Negeri", 91 to "Matahari", 92 to "Malam", 93 to "Waktu Dhuha",
            94 to "Melapangkan", 95 to "Buah Tin", 96 to "Segumpal Darah", 97 to "Kemuliaan",
            98 to "Bukti Nyata", 99 to "Kegoncangan", 100 to "Kuda Perang", 101 to "Hari Kiamat",
            102 to "Bermegah-Megahan", 103 to "Masa", 104 to "Pengumpat", 105 to "Gajah",
            106 to "Suku Quraisy", 107 to "Barang Berguna", 108 to "Nikmat Yang Banyak",
            109 to "Orang-Orang Kafir", 110 to "Pertolongan", 111 to "Gejolak Api",
            112 to "Ikhlas", 113 to "Waktu Subuh", 114 to "Manusia"
        )
    }
}
