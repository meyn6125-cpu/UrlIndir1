package com.example.urlindir.engine

/** yt-dlp hata metinlerini anlaşılır Türkçe mesajlara çevirir ve yeniden denenebilirliği belirler. */
object ErrorMapper {

    fun isRetryable(e: Throwable): Boolean {
        val m = (e.message ?: "").lowercase()
        return listOf("timed out", "timeout", "connection", "resolve host", "network",
            "unable to download", "http error 5", "reset by peer", "incomplete").any { it in m }
    }

    fun toTurkish(e: Throwable): String {
        val m = (e.message ?: "").lowercase()
        return when {
            "confirm your age" in m || "age-restricted" in m || "age restricted" in m ->
                "Bu içerik yaş sınırlı. Ayarlar'dan hesabınızın cookies.txt dosyasını ekleyip tekrar deneyin."
            "sign in" in m || "log in" in m || "login" in m || "cookies" in m ->
                "Bu içerik için giriş gerekiyor. Ayarlar'dan cookies.txt ekleyin."
            "private video" in m || "is private" in m -> "Video özel; indirilemez."
            "unsupported url" in m -> "Bu bağlantı desteklenmiyor."
            "429" in m || "too many requests" in m ->
                "Sunucu çok fazla istek algıladı. Biraz bekleyip tekrar deneyin."
            "geo" in m || "not available in your country" in m ->
                "Bu içerik bulunduğunuz bölgede kullanılamıyor."
            "unavailable" in m || "removed" in m || "404" in m || "does not exist" in m ->
                "Video artık mevcut değil veya kaldırılmış."
            "ffmpeg" in m -> "Birleştirme/dönüştürme sırasında hata oluştu (FFmpeg)."
            "no space" in m -> "Cihazda yeterli depolama alanı yok."
            isRetryable(e) -> "Bağlantı hatası. İnternetinizi kontrol edin."
            else -> "Beklenmeyen hata: ${(e.message ?: "bilinmiyor").take(140)}"
        }
    }
}
