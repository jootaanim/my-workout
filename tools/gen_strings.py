#!/usr/bin/env python3
"""초간단운동달력 10개 언어 strings.xml 생성기.

키마다 10개 언어(en, ko, ja, zh-TW, es, pt-BR, de, fr, id, vi)를 한곳에 모아 두고
Android 리소스 XML 로 내보낸다. en 이 values/ 기본(폴백), 나머지는 values-<qual>.
"""
import os
import sys

ROOT = "/workspace/work/my-workout/app/src/main/res"
LANGS = ["en", "ko", "ja", "zh-rTW", "es", "pt-rBR", "de", "fr", "in", "vi"]
DIRS = {
    "en": "values", "ko": "values-ko", "ja": "values-ja", "zh-rTW": "values-zh-rTW",
    "es": "values-es", "pt-rBR": "values-pt-rBR", "de": "values-de", "fr": "values-fr",
    "in": "values-in", "vi": "values-vi",
}

S = {}

# Google AdMob 배너 광고 단위 (초간단운동달력 · banner_main, pub-4656291081553950)
ADMOB_BANNER_UNIT_ID = "ca-app-pub-4656291081553950/5656956551"


def k(key, en, ko, ja, zh, es, pt, de, fr, id_, vi):
    S[key] = {
        "en": en, "ko": ko, "ja": ja, "zh-rTW": zh, "es": es, "pt-rBR": pt,
        "de": de, "fr": fr, "in": id_, "vi": vi,
    }


# ───────────── 앱·탭 ─────────────
k("app_name", "Simple Workout Calendar", "초간단운동달력", "シンプル運動カレンダー", "簡單運動日曆",
  "Calendario de Ejercicio Simple", "Calendário de Treino Simples", "Einfacher Trainingskalender",
  "Calendrier de Sport Simple", "Kalender Olahraga Sederhana", "Lịch Tập Luyện Đơn Giản")
k("tab_calendar", "Calendar", "달력", "カレンダー", "日曆", "Calendario", "Calendário", "Kalender", "Calendrier", "Kalender", "Lịch")
k("tab_graph", "Graph", "그래프", "グラフ", "圖表", "Gráfica", "Gráfico", "Diagramm", "Graphique", "Grafik", "Biểu đồ")
k("tab_share", "Share Card", "인증샷", "共有カード", "分享卡", "Tarjeta", "Cartão", "Teilen", "Partage", "Kartu", "Thẻ chia sẻ")
k("tab_settings", "Settings", "설정", "設定", "設定", "Ajustes", "Configurações", "Einstellungen", "Réglages", "Pengaturan", "Cài đặt")
k("today", "Today", "오늘", "今日", "今天", "Hoy", "Hoje", "Heute", "Aujourd'hui", "Hari ini", "Hôm nay")
k("prev_month", "Previous month", "이전 달", "前の月", "上個月", "Mes anterior", "Mês anterior", "Vorheriger Monat", "Mois précédent", "Bulan sebelumnya", "Tháng trước")
k("next_month", "Next month", "다음 달", "次の月", "下個月", "Mes siguiente", "Próximo mês", "Nächster Monat", "Mois suivant", "Bulan berikutnya", "Tháng sau")

# ───────────── 기본 운동 종목 9종 ─────────────
k("type_pullup", "Pull-up bar", "철봉", "鉄棒", "單槓", "Barra fija", "Barra fixa", "Klimmzugstange", "Barre fixe", "Tiang tarik", "Xà đơn")
k("type_pilates", "Pilates", "필라테스", "ピラティス", "皮拉提斯", "Pilates", "Pilates", "Pilates", "Pilates", "Pilates", "Pilates")
k("type_running", "Running", "러닝", "ランニング", "跑步", "Correr", "Corrida", "Laufen", "Course à pied", "Lari", "Chạy bộ")
k("type_walking", "Walking", "걷기", "ウォーキング", "健走", "Caminar", "Caminhada", "Gehen", "Marche", "Jalan kaki", "Đi bộ")
k("type_weights", "Weights", "웨이트", "ウェイト", "重訓", "Pesas", "Musculação", "Krafttraining", "Musculation", "Angkat beban", "Tạ")
k("type_swimming", "Swimming", "수영", "水泳", "游泳", "Natación", "Natação", "Schwimmen", "Natation", "Renang", "Bơi")
k("type_cycling", "Cycling", "사이클", "サイクリング", "騎自行車", "Ciclismo", "Ciclismo", "Radfahren", "Vélo", "Bersepeda", "Đạp xe")
k("type_hiking", "Hiking", "등산", "登山", "登山", "Senderismo", "Trilha", "Wandern", "Randonnée", "Mendaki", "Leo núi")
k("type_tennis", "Tennis", "테니스", "テニス", "網球", "Tenis", "Tênis", "Tennis", "Tennis", "Tenis", "Quần vợt")

# ───────────── 달력 탭 ─────────────
k("calendar_subtitle", "Workout calendar", "운동 달력", "運動カレンダー", "運動日曆", "Calendario de ejercicio", "Calendário de treinos", "Trainingskalender", "Calendrier de sport", "Kalender olahraga", "Lịch tập luyện")
k("month_record_title", "%1$s workouts", "%1$s 운동 기록", "%1$sの運動記録", "%1$s 運動紀錄", "Entrenamientos de %1$s", "Treinos de %1$s", "Training im %1$s", "Séances de %1$s", "Latihan %1$s", "Bài tập %1$s")
k("days_completed", "%1$d days done", "%1$d일 완료", "%1$d日 完了", "%1$d天完成", "%1$d días hechos", "%1$d dias concluídos", "%1$d Tage geschafft", "%1$d jours faits", "%1$d hari selesai", "%1$d ngày hoàn thành")
k("calendar_hint", "Tap a date to add a workout sticker and memo", "날짜를 눌러 운동 스티커와 메모를 남겨 보세요", "日付を押して運動ステッカーとメモを残しましょう", "點選日期，貼上運動貼紙與一行備忘", "Toca una fecha para añadir un sticker y una nota", "Toque uma data para adicionar figurinha e nota", "Tippe auf ein Datum für Trainingssticker und Notiz", "Appuyez sur une date : autocollant de sport et note", "Ketuk tanggal untuk menambah stiker dan catatan", "Chạm vào ngày để thêm nhãn tập luyện và ghi chú")
k("count_times", "%1$d times", "%1$d회", "%1$d回", "%1$d次", "%1$d veces", "%1$d vezes", "%1$d-mal", "%1$d fois", "%1$d kali", "%1$d lần")
k("no_records_month", "No workouts yet this month", "이번 달에 기록한 운동이 없어요", "今月の運動記録はまだありません", "本月還沒有運動紀錄", "Aún no hay entrenamientos este mes", "Ainda não há treinos neste mês", "Noch kein Training in diesem Monat", "Aucune séance ce mois-ci", "Belum ada latihan bulan ini", "Chưa có bài tập nào trong tháng này")
k("more_badge", "+%1$d", "+%1$d", "+%1$d", "+%1$d", "+%1$d", "+%1$d", "+%1$d", "+%1$d", "+%1$d", "+%1$d")
k("day_cell_desc", "Open %1$s", "%1$s 열기", "%1$sを開く", "開啟 %1$s", "Abrir %1$s", "Abrir %1$s", "%1$s öffnen", "Ouvrir %1$s", "Buka %1$s", "Mở %1$s")

k("weekday_sun", "Sun", "일", "日", "日", "Dom", "Dom", "So", "Dim", "Min", "CN")
k("weekday_mon", "Mon", "월", "月", "一", "Lun", "Seg", "Mo", "Lun", "Sen", "T2")
k("weekday_tue", "Tue", "화", "火", "二", "Mar", "Ter", "Di", "Mar", "Sel", "T3")
k("weekday_wed", "Wed", "수", "水", "三", "Mié", "Qua", "Mi", "Mer", "Rab", "T4")
k("weekday_thu", "Thu", "목", "木", "四", "Jue", "Qui", "Do", "Jeu", "Kam", "T5")
k("weekday_fri", "Fri", "금", "金", "五", "Vie", "Sex", "Fr", "Ven", "Jum", "T6")
k("weekday_sat", "Sat", "토", "土", "六", "Sáb", "Sáb", "Sa", "Sam", "Sab", "T7")

# ───────────── 날짜 형식 ─────────────
k("date_full_format", "MMM d (EEE)", "M월 d일 (E)", "M月d日 (E)", "M月d日 (E)", "d MMM (EEE)", "d MMM (EEE)", "d. MMM (EEE)", "d MMM (EEE)", "d MMM (EEE)", "d MMM (EEE)")
k("month_year_format", "yyyy · MMMM", "yyyy · M월", "yyyy · M月", "yyyy · M月", "yyyy · MMMM", "yyyy · MMMM", "yyyy · MMMM", "yyyy · MMMM", "yyyy · MMMM", "yyyy · MMMM")
k("month_day_short_format", "MMM d", "M.d", "M/d", "M/d", "d MMM", "d MMM", "d. MMM", "d MMM", "d MMM", "d MMM")

# ───────────── 날짜 시트 ─────────────
k("sheet_workout_types", "Workout type", "운동 종목", "運動種目", "運動項目", "Tipo de ejercicio", "Tipo de treino", "Trainingsart", "Type de sport", "Jenis olahraga", "Môn tập")
k("sheet_memo", "One-line memo", "한 줄 메모", "ひとことメモ", "一行備忘", "Nota breve", "Nota curta", "Kurze Notiz", "Note en une ligne", "Catatan singkat", "Ghi chú ngắn")
k("sheet_memo_hint", "How was your workout?", "오늘 운동은 어땠나요?", "今日の運動はどうでしたか？", "今天的運動如何？", "¿Cómo fue tu entrenamiento?", "Como foi seu treino?", "Wie war dein Training?", "Comment s'est passé votre sport ?", "Bagaimana latihanmu?", "Buổi tập hôm nay thế nào?")
k("sheet_body_section", "Body data (optional)", "체성분 기록 (선택)", "体組成の記録（任意）", "體組成紀錄（選填）", "Composición corporal (opcional)", "Composição corporal (opcional)", "Körperwerte (optional)", "Composition corporelle (facultatif)", "Data tubuh (opsional)", "Chỉ số cơ thể (tùy chọn)")
k("field_weight", "Weight", "몸무게", "体重", "體重", "Peso", "Peso", "Gewicht", "Poids", "Berat", "Cân nặng")
k("field_body_fat", "Body fat", "체지방률", "体脂肪率", "體脂率", "Grasa corporal", "Gordura corporal", "Körperfett", "Masse grasse", "Lemak tubuh", "Tỷ lệ mỡ")
k("field_muscle", "Muscle mass", "근력량", "筋肉量", "肌肉量", "Masa muscular", "Massa muscular", "Muskelmasse", "Masse musculaire", "Massa otot", "Khối lượng cơ")
k("btn_save", "Save", "저장", "保存", "儲存", "Guardar", "Salvar", "Speichern", "Enregistrer", "Simpan", "Lưu")
k("btn_delete", "Delete", "삭제", "削除", "刪除", "Eliminar", "Excluir", "Löschen", "Supprimer", "Hapus", "Xóa")
k("btn_share_from_sheet", "Make a share card", "이 날 인증샷 만들기", "この日の共有カードを作る", "製作這天的分享卡", "Crear tarjeta de este día", "Criar cartão deste dia", "Teilen-Karte erstellen", "Créer une carte pour ce jour", "Buat kartu hari ini", "Tạo thẻ chia sẻ ngày này")
k("close", "Close", "닫기", "閉じる", "關閉", "Cerrar", "Fechar", "Schließen", "Fermer", "Tutup", "Đóng")

# ───────────── 그래프 탭 ─────────────
k("graph_title", "Body trends", "체성분 변화", "体組成の変化", "體組成變化", "Evolución corporal", "Evolução corporal", "Körperverlauf", "Évolution corporelle", "Perkembangan tubuh", "Xu hướng cơ thể")
k("period_1m", "1M", "1개월", "1か月", "1個月", "1 mes", "1 mês", "1 Monat", "1 mois", "1 bln", "1 tháng")
k("period_3m", "3M", "3개월", "3か月", "3個月", "3 meses", "3 meses", "3 Monate", "3 mois", "3 bln", "3 tháng")
k("period_6m", "6M", "6개월", "6か月", "6個月", "6 meses", "6 meses", "6 Monate", "6 mois", "6 bln", "6 tháng")
k("period_all", "All", "전체", "すべて", "全部", "Todo", "Tudo", "Alle", "Tout", "Semua", "Tất cả")
k("graph_change", "Change", "변화", "変化", "變化", "Cambio", "Variação", "Veränderung", "Variation", "Perubahan", "Thay đổi")
k("graph_min", "Low", "최저", "最小", "最低", "Mín.", "Mín.", "Min.", "Min.", "Min", "Thấp nhất")
k("graph_max", "High", "최고", "最大", "最高", "Máx.", "Máx.", "Max.", "Max.", "Maks", "Cao nhất")
k("graph_avg", "Avg", "평균", "平均", "平均", "Media", "Média", "Ø", "Moy.", "Rata-rata", "Trung bình")
k("graph_empty_title", "No %1$s records yet", "아직 기록된 %1$s 데이터가 없어요", "%1$sの記録はまだありません", "還沒有%1$s紀錄", "Aún no hay datos de %1$s", "Ainda não há dados de %1$s", "Noch keine %1$s-Daten", "Aucune donnée de %1$s", "Belum ada data %1$s", "Chưa có dữ liệu %1$s")
k("graph_empty_body", "Tap a date in the calendar and add your body data", "달력에서 날짜를 눌러 체성분을 기록해 보세요", "カレンダーで日付を押し、体組成を記録してみましょう", "在日曆點選日期並記錄體組成", "Toca una fecha en el calendario y añade tus datos", "Toque uma data no calendário e adicione seus dados", "Tippe im Kalender auf ein Datum und trage deine Werte ein", "Appuyez sur une date du calendrier et ajoutez vos données", "Ketuk tanggal di kalender dan tambahkan data tubuhmu", "Chạm vào ngày trên lịch và thêm chỉ số cơ thể")
k("graph_go_record", "Go to calendar", "기록하러 가기", "記録しに行く", "前往記錄", "Ir al calendario", "Ir para o calendário", "Zum Kalender", "Aller au calendrier", "Ke kalender", "Đi đến lịch")
k("graph_type_counts", "Workouts by type", "운동 종목별 횟수", "種目別の回数", "各運動項目次數", "Veces por tipo", "Vezes por tipo", "Einheiten nach Art", "Séances par type", "Jumlah per jenis", "Số lần theo môn")
k("graph_counts_empty", "No workouts in this period", "이 기간에 기록한 운동이 없어요", "この期間の運動記録はありません", "這段期間沒有運動紀錄", "Sin entrenamientos en este periodo", "Sem treinos neste período", "Kein Training in diesem Zeitraum", "Aucune séance sur cette période", "Tidak ada latihan di periode ini", "Không có bài tập nào trong khoảng này")
k("graph_chart_desc", "Line chart of %1$s", "%1$s 변화 그래프", "%1$sの変化グラフ", "%1$s變化圖表", "Gráfica de %1$s", "Gráfico de %1$s", "Diagramm: %1$s", "Graphique de %1$s", "Grafik %1$s", "Biểu đồ %1$s")

# ───────────── 인증샷 탭 ─────────────
k("share_title", "Share card", "인증샷", "共有カード", "分享卡", "Tarjeta para compartir", "Cartão para compartilhar", "Teilen-Karte", "Carte à partager", "Kartu berbagi", "Thẻ chia sẻ")
k("share_photo_pick", "Choose photo", "사진 선택", "写真を選ぶ", "選擇照片", "Elegir foto", "Escolher foto", "Foto wählen", "Choisir une photo", "Pilih foto", "Chọn ảnh")
k("share_photo_change", "Change photo", "사진 변경", "写真を変更", "更換照片", "Cambiar foto", "Trocar foto", "Foto ändern", "Changer la photo", "Ganti foto", "Đổi ảnh")
k("share_photo_remove", "Remove photo", "사진 빼기", "写真を外す", "移除照片", "Quitar foto", "Remover foto", "Foto entfernen", "Retirer la photo", "Hapus foto", "Bỏ ảnh")
k("share_photo_hint", "You can make a clean workout card even without a photo", "사진을 고르지 않아도 깔끔한 카드로 예쁘게 만들 수 있어요", "写真を選ばなくても、すっきりしたカードで可愛く作れます", "不選照片也能用簡潔的卡片做出好看的分享卡", "Aunque no elijas foto, puedes crear una tarjeta limpia y bonita", "Mesmo sem foto, dá para criar um cartão limpo e bonito", "Auch ohne Foto kannst du eine schöne, aufgeräumte Karte erstellen", "Même sans photo, vous pouvez créer une carte épurée et jolie", "Tanpa memilih foto pun, kartu rapi tetap bisa dibuat cantik", "Không cần chọn ảnh, bạn vẫn tạo được thẻ gọn gàng và đẹp mắt")
k("share_ratio", "Ratio", "비율", "比率", "比例", "Proporción", "Proporção", "Format", "Format", "Rasio", "Tỷ lệ")
k("ratio_feed", "Feed 4:5", "피드 4:5", "フィード 4:5", "貼文 4:5", "Feed 4:5", "Feed 4:5", "Feed 4:5", "Feed 4:5", "Feed 4:5", "Feed 4:5")
k("ratio_story", "Story 9:16", "스토리 9:16", "ストーリー 9:16", "限時動態 9:16", "Historia 9:16", "Story 9:16", "Story 9:16", "Story 9:16", "Story 9:16", "Story 9:16")
k("share_template", "Template", "템플릿", "テンプレート", "範本", "Plantilla", "Modelo", "Vorlage", "Modèle", "Templat", "Mẫu")
k("template_glass", "Glass overlay", "글래스 오버레이", "グラスオーバーレイ", "玻璃浮層", "Cristal", "Vidro", "Glas", "Verre", "Kaca", "Kính mờ")
k("template_polaroid", "Polaroid frame", "폴라로이드 프레임", "ポラロイドフレーム", "拍立得邊框", "Marco polaroid", "Moldura polaroid", "Polaroid-Rahmen", "Cadre polaroid", "Bingkai polaroid", "Khung polaroid")
k("template_badge", "Minimal badge", "미니멀 뱃지", "ミニマルバッジ", "極簡徽章", "Insignia minimal", "Selo minimal", "Minimales Badge", "Badge minimal", "Lencana minimal", "Huy hiệu tối giản")
k("share_show", "Show on card", "표시할 정보", "表示する情報", "顯示資訊", "Mostrar en la tarjeta", "Mostrar no cartão", "Auf der Karte zeigen", "Afficher sur la carte", "Tampilkan di kartu", "Hiển thị trên thẻ")
k("toggle_date", "Date", "날짜", "日付", "日期", "Fecha", "Data", "Datum", "Date", "Tanggal", "Ngày")
k("toggle_types", "Workout", "운동 종목", "運動種目", "運動項目", "Ejercicio", "Treino", "Training", "Sport", "Olahraga", "Bài tập")
k("toggle_memo", "Memo", "메모", "メモ", "備忘", "Nota", "Nota", "Notiz", "Note", "Catatan", "Ghi chú")
k("toggle_stats", "Monthly days · streak", "이번 달 운동일·연속", "今月の運動日・連続", "本月運動日·連續", "Días del mes · racha", "Dias do mês · sequência", "Monatstage · Serie", "Jours du mois · série", "Hari bulan ini · beruntun", "Ngày trong tháng · chuỗi")
k("toggle_body", "Body data", "체성분", "体組成", "體組成", "Composición", "Composição", "Körperwerte", "Composition", "Data tubuh", "Chỉ số cơ thể")
k("share_save", "Save to gallery", "갤러리에 저장", "ギャラリーに保存", "儲存到相簿", "Guardar en galería", "Salvar na galeria", "In Galerie speichern", "Enregistrer dans la galerie", "Simpan ke galeri", "Lưu vào thư viện")
k("share_share", "Share", "공유하기", "共有", "分享", "Compartir", "Compartilhar", "Teilen", "Partager", "Bagikan", "Chia sẻ")
k("share_saved", "Saved to gallery", "갤러리에 저장했어요", "ギャラリーに保存しました", "已儲存到相簿", "Guardado en la galería", "Salvo na galeria", "In der Galerie gespeichert", "Enregistré dans la galerie", "Tersimpan di galeri", "Đã lưu vào thư viện")
k("share_save_failed", "Could not save", "저장하지 못했어요", "保存できませんでした", "儲存失敗", "No se pudo guardar", "Não foi possível salvar", "Speichern fehlgeschlagen", "Enregistrement impossible", "Gagal menyimpan", "Không thể lưu")
k("share_no_app", "No app found to share with", "공유할 앱을 찾지 못했어요", "共有できるアプリが見つかりません", "找不到可分享的應用程式", "No hay apps para compartir", "Nenhum app para compartilhar", "Keine App zum Teilen gefunden", "Aucune application pour partager", "Tidak ada aplikasi untuk berbagi", "Không tìm thấy ứng dụng để chia sẻ")
k("share_stats_format", "%1$d days this month · %2$d-day streak", "이번 달 %1$d일 운동 · 연속 %2$d일", "今月%1$d日運動・%2$d日連続", "本月運動%1$d天·連續%2$d天", "%1$d días este mes · racha de %2$d", "%1$d dias neste mês · sequência de %2$d", "%1$d Tage diesen Monat · %2$d Tage Serie", "%1$d jours ce mois · série de %2$d", "%1$d hari bulan ini · beruntun %2$d hari", "%1$d ngày tháng này · chuỗi %2$d ngày")
k("share_empty_day", "No record for this day yet. Add a workout in the calendar first.", "이 날은 기록이 없어요. 달력에서 운동을 먼저 기록해 보세요.", "この日の記録はまだありません。カレンダーで運動を記録しましょう。", "這天還沒有紀錄，先在日曆記錄運動吧。", "Aún no hay registro este día. Añade un ejercicio en el calendario.", "Ainda não há registro neste dia. Adicione um treino no calendário.", "Für diesen Tag gibt es noch keinen Eintrag. Trage zuerst ein Training im Kalender ein.", "Aucun enregistrement ce jour. Ajoutez d'abord un sport au calendrier.", "Belum ada catatan di hari ini. Tambahkan olahraga di kalender dulu.", "Ngày này chưa có ghi chép. Hãy thêm bài tập trong lịch trước.")
k("share_prev_day", "Previous day", "이전 날", "前の日", "前一天", "Día anterior", "Dia anterior", "Vorheriger Tag", "Jour précédent", "Hari sebelumnya", "Ngày trước")
k("share_next_day", "Next day", "다음 날", "次の日", "後一天", "Día siguiente", "Próximo dia", "Nächster Tag", "Jour suivant", "Hari berikutnya", "Ngày sau")

# ───────────── 설정 탭 ─────────────
k("settings_title", "Settings", "설정", "設定", "設定", "Ajustes", "Configurações", "Einstellungen", "Réglages", "Pengaturan", "Cài đặt")
k("alarm_title", "Workout alarm", "운동 알람", "運動アラーム", "運動鬧鐘", "Alarma de ejercicio", "Alarme de treino", "Trainingsalarm", "Alarme de sport", "Alarm olahraga", "Báo thức tập luyện")
k("alarm_desc", "Get a gentle reminder on the days and time you choose", "정한 요일과 시간에 운동 알림을 보내 드려요", "選んだ曜日と時間に運動のお知らせを送ります", "在選定的星期與時間發送運動提醒", "Recibe un aviso en los días y la hora que elijas", "Receba um lembrete nos dias e horários escolhidos", "Erinnere dich an den gewählten Tagen und Zeiten", "Recevez un rappel aux jours et heures choisis", "Dapatkan pengingat di hari dan jam pilihanmu", "Nhận nhắc nhở vào ngày và giờ bạn chọn")
k("alarm_time", "Time", "알림 시간", "通知時刻", "提醒時間", "Hora", "Horário", "Uhrzeit", "Heure", "Waktu", "Giờ")
k("alarm_days", "Repeat days", "반복 요일", "繰り返し曜日", "重複星期", "Días", "Dias", "Wochentage", "Jours", "Hari", "Ngày lặp")
k("alarm_notif_title", "Notification title", "알림 제목", "通知タイトル", "通知標題", "Título", "Título", "Titel", "Titre", "Judul", "Tiêu đề")
k("alarm_notif_body", "Notification message", "알림 문구", "通知メッセージ", "通知訊息", "Mensaje", "Mensagem", "Nachricht", "Message", "Pesan", "Nội dung")
k("alarm_title_default", "Time to work out", "운동할 시간이에요", "運動の時間です", "該運動了", "Hora de entrenar", "Hora de treinar", "Zeit fürs Training", "C'est l'heure de bouger", "Waktunya olahraga", "Đến giờ tập rồi")
k("alarm_body_default", "Log today's workout in your calendar", "오늘의 운동을 달력에 기록해 보세요", "今日の運動をカレンダーに記録しましょう", "把今天的運動記到日曆吧", "Registra el entrenamiento de hoy en tu calendario", "Registre o treino de hoje no calendário", "Trage das heutige Training im Kalender ein", "Notez le sport du jour dans votre calendrier", "Catat olahraga hari ini di kalender", "Ghi lại bài tập hôm nay vào lịch")
k("alarm_no_days", "Choose at least one day", "요일을 하나 이상 선택하세요", "曜日を1つ以上選んでください", "請至少選擇一天", "Elige al menos un día", "Escolha pelo menos um dia", "Wähle mindestens einen Tag", "Choisissez au moins un jour", "Pilih minimal satu hari", "Chọn ít nhất một ngày")
k("alarm_hour", "Hour", "시", "時", "時", "Hora", "Hora", "Stunde", "Heure", "Jam", "Giờ")
k("alarm_minute", "Minute", "분", "分", "分", "Minuto", "Minuto", "Minute", "Minute", "Menit", "Phút")
k("types_manage_title", "Workout types", "운동 종목 관리", "運動種目の管理", "運動項目管理", "Tipos de ejercicio", "Tipos de treino", "Trainingsarten", "Types de sport", "Jenis olahraga", "Quản lý môn tập")
k("types_manage_desc", "Remove built-in types or add your own", "기본 종목을 지우거나 나만의 종목을 추가할 수 있어요", "基本種目を消したり、自分だけの種目を追加できます", "可以移除預設項目或新增自己的項目", "Quita tipos básicos o añade los tuyos", "Remova tipos padrão ou adicione os seus", "Standardarten entfernen oder eigene hinzufügen", "Supprimez les types par défaut ou ajoutez les vôtres", "Hapus jenis bawaan atau tambah jenismu sendiri", "Xóa môn mặc định hoặc thêm môn của riêng bạn")
k("btn_add_type", "Add type", "종목 추가", "種目を追加", "新增項目", "Añadir tipo", "Adicionar tipo", "Art hinzufügen", "Ajouter un type", "Tambah jenis", "Thêm môn")
k("add_type_title", "New workout type", "새 운동 종목", "新しい運動種目", "新運動項目", "Nuevo ejercicio", "Novo treino", "Neue Trainingsart", "Nouveau sport", "Jenis olahraga baru", "Môn tập mới")
k("add_type_name", "Name", "종목 이름", "種目名", "項目名稱", "Nombre", "Nome", "Name", "Nom", "Nama", "Tên")
k("add_type_name_hint", "e.g. Climbing", "예: 클라이밍", "例：クライミング", "例：攀岩", "Ej. Escalada", "Ex.: Escalada", "z. B. Klettern", "Ex. Escalade", "Mis. Panjat tebing", "VD: Leo núi nhân tạo")
k("add_type_emoji", "Emoji", "이모지", "絵文字", "表情符號", "Emoji", "Emoji", "Emoji", "Émoji", "Emoji", "Emoji")
k("add_type_emoji_hint", "Type your own", "직접 입력", "直接入力", "自行輸入", "Escribe el tuyo", "Digite o seu", "Eigenes eingeben", "Saisissez le vôtre", "Ketik sendiri", "Tự nhập")
k("add_type_color", "Color", "색상", "色", "顏色", "Color", "Cor", "Farbe", "Couleur", "Warna", "Màu")
k("btn_add", "Add", "추가", "追加", "新增", "Añadir", "Adicionar", "Hinzufügen", "Ajouter", "Tambah", "Thêm")
k("btn_cancel", "Cancel", "취소", "キャンセル", "取消", "Cancelar", "Cancelar", "Abbrechen", "Annuler", "Batal", "Hủy")
k("type_name_required", "Enter a name", "종목 이름을 입력하세요", "種目名を入力してください", "請輸入名稱", "Escribe un nombre", "Digite um nome", "Gib einen Namen ein", "Saisissez un nom", "Masukkan nama", "Nhập tên")
k("unit_title", "Units", "단위", "単位", "單位", "Unidades", "Unidades", "Einheiten", "Unités", "Satuan", "Đơn vị")
k("unit_desc", "Display unit for weight and muscle mass", "몸무게·근력량 표시 단위", "体重・筋肉量の表示単位", "體重·肌肉量顯示單位", "Unidad para peso y masa muscular", "Unidade para peso e massa muscular", "Anzeigeeinheit für Gewicht und Muskelmasse", "Unité pour le poids et la masse musculaire", "Satuan untuk berat dan massa otot", "Đơn vị hiển thị cho cân nặng và khối lượng cơ")
k("data_title", "Data", "데이터", "データ", "資料", "Datos", "Dados", "Daten", "Données", "Data", "Dữ liệu")
k("btn_export", "Export backup", "백업 내보내기", "バックアップ書き出し", "匯出備份", "Exportar copia", "Exportar backup", "Backup exportieren", "Exporter une sauvegarde", "Ekspor cadangan", "Xuất bản sao lưu")
k("btn_import", "Import backup", "백업 가져오기", "バックアップ読み込み", "匯入備份", "Importar copia", "Importar backup", "Backup importieren", "Importer une sauvegarde", "Impor cadangan", "Nhập bản sao lưu")
k("btn_reset", "Reset all records", "전체 기록 초기화", "すべての記録を初期化", "重設所有紀錄", "Borrar todos los registros", "Apagar todos os registros", "Alle Einträge zurücksetzen", "Effacer tous les enregistrements", "Hapus semua catatan", "Xóa toàn bộ dữ liệu")
k("reset_confirm_title", "Reset everything?", "정말 초기화할까요?", "本当に初期化しますか？", "確定要重設嗎？", "¿Borrar todo?", "Apagar tudo?", "Wirklich zurücksetzen?", "Tout effacer ?", "Hapus semua?", "Xóa tất cả?")
k("reset_confirm_body", "All workout records and settings will be deleted. This cannot be undone.", "모든 운동 기록과 설정이 삭제됩니다. 되돌릴 수 없어요.", "すべての運動記録と設定が削除されます。元に戻せません。", "所有運動紀錄與設定都會被刪除，無法復原。", "Se borrarán todos los registros y ajustes. No se puede deshacer.", "Todos os registros e configurações serão apagados. Não dá para desfazer.", "Alle Einträge und Einstellungen werden gelöscht. Das lässt sich nicht rückgängig machen.", "Tous les enregistrements et réglages seront supprimés. Action irréversible.", "Semua catatan dan pengaturan akan dihapus. Tidak bisa dikembalikan.", "Toàn bộ dữ liệu và cài đặt sẽ bị xóa, không thể hoàn tác.")
k("reset_confirm_yes", "Reset", "초기화", "初期化", "重設", "Borrar", "Apagar", "Zurücksetzen", "Effacer", "Hapus", "Xóa")
k("backup_done", "Backup saved", "백업 파일을 저장했어요", "バックアップを保存しました", "已儲存備份檔", "Copia guardada", "Backup salvo", "Backup gespeichert", "Sauvegarde enregistrée", "Cadangan tersimpan", "Đã lưu bản sao lưu")
k("backup_failed", "Could not save the backup", "백업하지 못했어요", "バックアップできませんでした", "備份失敗", "No se pudo guardar la copia", "Não foi possível salvar o backup", "Backup fehlgeschlagen", "Sauvegarde impossible", "Gagal membuat cadangan", "Không thể lưu bản sao lưu")
k("restore_done", "Backup imported", "백업을 가져왔어요", "バックアップを読み込みました", "已匯入備份", "Copia importada", "Backup importado", "Backup importiert", "Sauvegarde importée", "Cadangan diimpor", "Đã nhập bản sao lưu")
k("restore_failed", "Could not read the backup file", "백업 파일을 읽지 못했어요", "バックアップを読み込めませんでした", "無法讀取備份檔", "No se pudo leer la copia", "Não foi possível ler o backup", "Backup konnte nicht gelesen werden", "Impossible de lire la sauvegarde", "Gagal membaca file cadangan", "Không thể đọc bản sao lưu")
k("backup_invalid", "This is not a Simple Workout Calendar backup file", "초간단운동달력 백업 파일이 아니에요", "このアプリのバックアップファイルではありません", "這不是本應用程式的備份檔", "No es una copia de Simple Workout Calendar", "Este não é um backup do Simple Workout Calendar", "Das ist keine Backup-Datei von Einfacher Trainingskalender", "Ce n'est pas une sauvegarde de Calendrier de Sport Simple", "Ini bukan file cadangan Kalender Olahraga Sederhana", "Đây không phải bản sao lưu của Lịch Tập Luyện Đơn Giản")
k("about_title", "About", "정보", "情報", "關於", "Acerca de", "Sobre", "Info", "À propos", "Tentang", "Thông tin")
k("privacy_policy", "Privacy policy", "개인정보처리방침", "プライバシーポリシー", "隱私權政策", "Política de privacidad", "Política de privacidade", "Datenschutz", "Politique de confidentialité", "Kebijakan privasi", "Chính sách bảo mật")
k("app_version", "Version", "버전", "バージョン", "版本", "Versión", "Versão", "Version", "Version", "Versi", "Phiên bản")
k("local_only_notice", "Everything stays on this device and is never sent to a server", "모든 기록은 기기 내부에만 저장되며 외부 서버로 전송하지 않아요", "すべての記録は端末内にのみ保存され、外部サーバーには送信されません", "所有紀錄只儲存在裝置內，不會傳送到伺服器", "Todo se queda en este dispositivo y nunca se envía a un servidor", "Tudo fica neste aparelho e nunca é enviado a um servidor", "Alles bleibt auf diesem Gerät und wird nie an einen Server gesendet", "Tout reste sur cet appareil et rien n'est envoyé à un serveur", "Semua tetap di perangkat ini dan tidak pernah dikirim ke server", "Mọi thứ chỉ lưu trên thiết bị này và không bao giờ gửi lên máy chủ")
k("app_version_label", "v1.0.4", "v1.0.4", "v1.0.4", "v1.0.4", "v1.0.4", "v1.0.4", "v1.0.4", "v1.0.4", "v1.0.4", "v1.0.4")
k("admob_notice", "Ads at the bottom are served by Google AdMob, and your advertising ID may be used for ad personalization.", "하단 광고는 Google AdMob이 게재하며, 광고 맞춤설정에 광고 ID가 사용될 수 있습니다.", "画面下部の広告はGoogle AdMobが配信し、広告のパーソナライズに広告IDが使用される場合があります。", "底部廣告由 Google AdMob 刊登，廣告個人化可能會使用廣告 ID。", "Los anuncios de la parte inferior los muestra Google AdMob y tu ID de publicidad puede usarse para personalizarlos.", "Os anúncios na parte inferior são exibidos pelo Google AdMob e seu ID de publicidade pode ser usado para personalização.", "Die Anzeigen unten werden von Google AdMob geschaltet; deine Werbe-ID kann für die Personalisierung verwendet werden.", "Les publicités en bas sont diffusées par Google AdMob et votre identifiant publicitaire peut servir à la personnalisation.", "Iklan di bagian bawah ditayangkan oleh Google AdMob dan ID iklan Anda dapat digunakan untuk personalisasi iklan.", "Quảng cáo ở cuối do Google AdMob hiển thị và ID quảng cáo của bạn có thể được dùng để cá nhân hóa quảng cáo.")
k("alarm_notif_channel_name", "Workout reminders", "운동 리마인더", "運動リマインダー", "運動提醒", "Recordatorios de ejercicio", "Lembretes de treino", "Trainingserinnerungen", "Rappels de sport", "Pengingat olahraga", "Nhắc nhở tập luyện")
k("alarm_notif_channel_desc", "Reminders to log your workout", "운동 기록을 알려 드리는 알림", "運動記録をお知らせする通知", "提醒記錄運動的通知", "Avisos para registrar tu entrenamiento", "Avisos para registrar seu treino", "Erinnerungen zum Eintragen des Trainings", "Rappels pour noter votre sport", "Pengingat untuk mencatat olahraga", "Nhắc nhở ghi lại bài tập")


# ───────────── 타임랩스 (v1.0.2) ─────────────
k("share_subtab_card", "Share card", "인증샷 카드", "共有カード", "分享卡", "Tarjeta", "Cartão", "Karte", "Carte", "Kartu", "Thẻ")
k("share_subtab_timelapse", "Timelapse", "타임랩스", "タイムラプス", "縮時攝影", "Timelapse", "Timelapse", "Zeitraffer", "Timelapse", "Timelapse", "Timelapse")
k("timelapse_photo_section", "Photos by date", "날짜별 사진", "日付ごとの写真", "依日期照片", "Fotos por fecha", "Fotos por data", "Fotos nach Datum", "Photos par date", "Foto per tanggal", "Ảnh theo ngày")
k("timelapse_photo_count", "%1$d photos", "%1$d장", "%1$d枚", "%1$d張", "%1$d fotos", "%1$d fotos", "%1$d Fotos", "%1$d photos", "%1$d foto", "%1$d ảnh")
k("timelapse_date_empty", "No photos on this date yet", "이 날짜에는 아직 사진이 없어요", "この日の写真はまだありません", "這天還沒有照片", "Aún no hay fotos este día", "Ainda não há fotos neste dia", "Für dieses Datum gibt es noch keine Fotos", "Aucune photo pour ce jour", "Belum ada foto di tanggal ini", "Ngày này chưa có ảnh")
k("timelapse_photo_add", "Add photo", "사진 추가", "写真を追加", "新增照片", "Añadir foto", "Adicionar foto", "Foto hinzufügen", "Ajouter une photo", "Tambah foto", "Thêm ảnh")
k("timelapse_take_photo", "Take photo", "지금 찍기", "今撮る", "現在拍攝", "Tomar foto", "Tirar foto", "Foto aufnehmen", "Prendre une photo", "Ambil foto", "Chụp ảnh")
k("timelapse_photo_replace", "Replace photo", "이 사진 교체", "この写真を差し替え", "更換這張", "Cambiar esta", "Trocar esta", "Foto ersetzen", "Remplacer la photo", "Ganti foto ini", "Thay ảnh này")
k("timelapse_photo_delete", "Delete photo", "이 사진 삭제", "この写真を削除", "刪除這張", "Eliminar esta", "Excluir esta", "Foto löschen", "Supprimer la photo", "Hapus foto ini", "Xóa ảnh này")
k("timelapse_photo_failed", "Could not add the photo", "사진을 추가하지 못했어요", "写真を追加できませんでした", "無法新增照片", "No se pudo añadir la foto", "Não foi possível adicionar a foto", "Foto konnte nicht hinzugefügt werden", "Impossible d'ajouter la photo", "Gagal menambahkan foto", "Không thể thêm ảnh")
k("timelapse_preview", "Preview", "미리보기", "プレビュー", "預覽", "Vista previa", "Prévia", "Vorschau", "Aperçu", "Pratinjau", "Xem trước")
k("timelapse_summary", "%1$d photos · %2$d days", "사진 %1$d장 · %2$d일", "写真%1$d枚・%2$d日", "照片%1$d張·%2$d天", "%1$d fotos · %2$d días", "%1$d fotos · %2$d dias", "%1$d Fotos · %2$d Tage", "%1$d photos · %2$d jours", "%1$d foto · %2$d hari", "%1$d ảnh · %2$d ngày")
k("timelapse_empty_title", "Add at least 2 photos to make a timelapse", "사진이 2장 이상 있어야 타임랩스를 만들 수 있어요", "タイムラプスには写真が2枚以上必要です", "至少需要2張照片才能製作縮時攝影", "Necesitas al menos 2 fotos para crear un timelapse", "Você precisa de pelo menos 2 fotos para criar um timelapse", "Für einen Zeitraffer brauchst du mindestens 2 Fotos", "Il faut au moins 2 photos pour créer un timelapse", "Butuh minimal 2 foto untuk membuat timelapse", "Cần ít nhất 2 ảnh để tạo timelapse")
k("timelapse_empty_body", "Add workout photos by date and the timelapse builds itself", "날짜별로 운동 사진을 추가하면 자동으로 성장 타임랩스가 만들어져요", "日付ごとに運動写真を追加すると、自動で成長タイムラプスが作られます", "依日期新增運動照片，就會自動製作成長縮時攝影", "Añade fotos de entrenamiento por fecha y el timelapse se crea solo", "Adicione fotos de treino por data e o timelapse é criado sozinho", "Füge Trainingsfotos nach Datum hinzu – der Zeitraffer entsteht automatisch", "Ajoutez vos photos de sport par date et le timelapse se crée tout seul", "Tambahkan foto olahraga per tanggal, timelapse dibuat otomatis", "Thêm ảnh tập luyện theo ngày, timelapse sẽ tự động được tạo")
k("timelapse_day_format", "DAY %1$d", "DAY %1$d", "DAY %1$d", "DAY %1$d", "DAY %1$d", "DAY %1$d", "DAY %1$d", "DAY %1$d", "DAY %1$d", "DAY %1$d")
k("timelapse_frame_counter", "%1$d / %2$d", "%1$d / %2$d", "%1$d / %2$d", "%1$d / %2$d", "%1$d / %2$d", "%1$d / %2$d", "%1$d / %2$d", "%1$d / %2$d", "%1$d / %2$d", "%1$d / %2$d")
k("timelapse_play", "Play", "재생", "再生", "播放", "Reproducir", "Reproduzir", "Abspielen", "Lire", "Putar", "Phát")
k("timelapse_pause", "Pause", "일시정지", "一時停止", "暫停", "Pausa", "Pausar", "Pause", "Pause", "Jeda", "Tạm dừng")
k("timelapse_range", "Period", "기간", "期間", "期間", "Periodo", "Período", "Zeitraum", "Période", "Periode", "Khoảng thời gian")
k("timelapse_range_all", "All", "전체", "すべて", "全部", "Todo", "Tudo", "Alle", "Tout", "Semua", "Tất cả")
k("timelapse_range_30", "Last 30 days", "최근 30일", "直近30日", "最近30天", "Últimos 30 días", "Últimos 30 dias", "Letzte 30 Tage", "30 derniers jours", "30 hari terakhir", "30 ngày qua")
k("timelapse_range_90", "Last 90 days", "최근 90일", "直近90日", "最近90天", "Últimos 90 días", "Últimos 90 dias", "Letzte 90 Tage", "90 derniers jours", "90 hari terakhir", "90 ngày qua")
k("timelapse_range_custom", "Custom", "직접 선택", "期間を選択", "自選期間", "Personalizado", "Personalizado", "Benutzerdefiniert", "Personnalisé", "Pilih sendiri", "Tùy chọn")
k("timelapse_start_date", "Start date", "시작일", "開始日", "開始日", "Fecha de inicio", "Data de início", "Startdatum", "Date de début", "Tanggal mulai", "Ngày bắt đầu")
k("timelapse_end_date", "End date", "종료일", "終了日", "結束日", "Fecha de fin", "Data de fim", "Enddatum", "Date de fin", "Tanggal selesai", "Ngày kết thúc")
k("timelapse_speed", "Speed", "전환 속도", "切り替え速度", "切換速度", "Velocidad", "Velocidade", "Geschwindigkeit", "Vitesse", "Kecepatan", "Tốc độ")
k("timelapse_speed_slow", "Slow 1s", "느리게 1초", "ゆっくり1秒", "慢 1秒", "Lento 1 s", "Lento 1 s", "Langsam 1 s", "Lent 1 s", "Lambat 1 dtk", "Chậm 1 giây")
k("timelapse_speed_normal", "Normal 0.5s", "보통 0.5초", "普通0.5秒", "普通 0.5秒", "Normal 0,5 s", "Normal 0,5 s", "Normal 0,5 s", "Normal 0,5 s", "Normal 0,5 dtk", "Bình thường 0,5 giây")
k("timelapse_speed_fast", "Fast 0.25s", "빠르게 0.25초", "速い0.25秒", "快 0.25秒", "Rápido 0,25 s", "Rápido 0,25 s", "Schnell 0,25 s", "Rapide 0,25 s", "Cepat 0,25 dtk", "Nhanh 0,25 giây")
k("timelapse_ratio", "Ratio", "비율", "比率", "比例", "Proporción", "Proporção", "Format", "Format", "Rasio", "Tỷ lệ")
k("timelapse_ratio_square", "1:1 Feed", "1:1 피드", "1:1 フィード", "1:1 貼文", "1:1 Feed", "1:1 Feed", "1:1 Feed", "1:1 Feed", "1:1 Feed", "1:1 Feed")
k("timelapse_ratio_portrait", "9:16 Story", "9:16 스토리", "9:16 ストーリー", "9:16 限時動態", "9:16 Historia", "9:16 Story", "9:16 Story", "9:16 Story", "9:16 Story", "9:16 Story")
k("timelapse_overlay", "Overlay", "오버레이", "オーバーレイ", "疊加資訊", "Superposición", "Sobreposição", "Overlay", "Superposition", "Overlay", "Lớp phủ")
k("timelapse_overlay_date", "Date", "날짜", "日付", "日期", "Fecha", "Data", "Datum", "Date", "Tanggal", "Ngày")
k("timelapse_overlay_day", "D-day", "D-day", "D-day", "D-day", "D-day", "D-day", "D-day", "D-day", "D-day", "D-day")
k("timelapse_overlay_body", "Body & workout", "체성분·운동", "体組成・運動", "體組成·運動", "Cuerpo y ejercicio", "Corpo e treino", "Körperwerte & Training", "Corps et sport", "Tubuh & olahraga", "Cơ thể & bài tập")
k("timelapse_date_list_title", "Photo timeline", "날짜별 사진 목록", "日付ごとの写真一覧", "依日期照片列表", "Línea de fotos", "Linha do tempo de fotos", "Foto-Zeitleiste", "Chronologie des photos", "Daftar foto per tanggal", "Danh sách ảnh theo ngày")
k("timelapse_list_empty", "No photos yet. Add workout photos by date to get started.", "아직 추가한 사진이 없어요. 날짜별로 운동 사진을 추가해 보세요.", "まだ写真がありません。日付ごとに運動写真を追加してみましょう。", "還沒有新增照片，依日期新增運動照片吧。", "Aún no hay fotos. Añade fotos de entrenamiento por fecha.", "Ainda não há fotos. Adicione fotos de treino por data.", "Noch keine Fotos. Füge Trainingsfotos nach Datum hinzu.", "Aucune photo pour l'instant. Ajoutez des photos de sport par date.", "Belum ada foto. Tambahkan foto olahraga per tanggal.", "Chưa có ảnh nào. Hãy thêm ảnh tập luyện theo ngày.")
k("timelapse_export_hint", "Saved as a silent MP4 in Movies/MyWorkout", "무음 MP4로 갤러리 Movies/MyWorkout에 저장돼요", "無音のMP4としてMovies/MyWorkoutに保存されます", "以無聲MP4儲存到Movies/MyWorkout", "Se guarda como MP4 sin sonido en Movies/MyWorkout", "Salvo como MP4 sem som em Movies/MyWorkout", "Wird als stummer MP4 in Movies/MyWorkout gespeichert", "Enregistré en MP4 sans son dans Movies/MyWorkout", "Disimpan sebagai MP4 tanpa suara di Movies/MyWorkout", "Lưu dưới dạng MP4 không tiếng vào Movies/MyWorkout")
k("timelapse_encoding", "Making video… %1$d / %2$d", "영상 만드는 중… %1$d / %2$d", "動画を作成中… %1$d / %2$d", "正在製作影片… %1$d / %2$d", "Creando vídeo… %1$d / %2$d", "Criando vídeo… %1$d / %2$d", "Video wird erstellt… %1$d / %2$d", "Création de la vidéo… %1$d / %2$d", "Membuat video… %1$d / %2$d", "Đang tạo video… %1$d / %2$d")
k("timelapse_encode_failed", "Could not make the video", "영상을 만들지 못했어요", "動画を作成できませんでした", "無法製作影片", "No se pudo crear el vídeo", "Não foi possível criar o vídeo", "Video konnte nicht erstellt werden", "Impossible de créer la vidéo", "Gagal membuat video", "Không thể tạo video")


# ───────────── 인앱 결제: 광고 제거 (remove_ads, 1회성 비소모성 · v1.0.4) ─────────────
k("remove_ads_title", "Remove ads", "광고 제거", "広告を削除", "移除廣告", "Quitar anuncios", "Remover anúncios", "Werbung entfernen", "Supprimer les publicités", "Hapus iklan", "Xóa quảng cáo")
k("remove_ads_sub", "One purchase removes ads permanently for this Google account. If you reinstall the app, use Restore purchase to bring it back.", "한 번 결제하면 이 Google 계정에서 광고가 영구히 사라져요. 앱을 다시 설치해도 구매 복원으로 되살릴 수 있어요.", "1回の購入で、この Google アカウントの広告が永久に表示されなくなります。アプリを再インストールしても「購入を復元」で戻せます。", "購買一次後，這個 Google 帳號將永久不再顯示廣告。重新安裝 App 後，也可以用「恢復購買」找回。", "Con una sola compra, los anuncios desaparecen para siempre en esta cuenta de Google. Si reinstalas la app, puedes recuperarla con Restaurar compra.", "Uma única compra remove os anúncios permanentemente nesta conta do Google. Se reinstalar o app, use Restaurar compra para recuperá-la.", "Ein einmaliger Kauf entfernt die Werbung für dieses Google-Konto dauerhaft. Nach einer Neuinstallation kannst du sie mit „Kauf wiederherstellen“ zurückholen.", "Un seul achat supprime définitivement les publicités pour ce compte Google. Si vous réinstallez l'application, utilisez « Restaurer l'achat » pour le récupérer.", "Sekali beli, iklan hilang permanen untuk akun Google ini. Jika memasang ulang aplikasi, gunakan Pulihkan pembelian untuk mengembalikannya.", "Chỉ cần mua một lần, quảng cáo sẽ biến mất vĩnh viễn trên tài khoản Google này. Nếu cài lại ứng dụng, hãy dùng Khôi phục giao dịch để lấy lại.")
k("remove_ads_button", "Remove ads · %1$s", "광고 제거 · %1$s", "広告を削除 · %1$s", "移除廣告 · %1$s", "Quitar anuncios · %1$s", "Remover anúncios · %1$s", "Werbung entfernen · %1$s", "Supprimer les publicités · %1$s", "Hapus iklan · %1$s", "Xóa quảng cáo · %1$s")
k("remove_ads_done_badge", "Ads removed ✓", "광고 제거 완료 ✓", "広告削除済み ✓", "已移除廣告 ✓", "Anuncios quitados ✓", "Anúncios removidos ✓", "Werbung entfernt ✓", "Publicités supprimées ✓", "Iklan dihapus ✓", "Đã xóa quảng cáo ✓")
k("remove_ads_done_sub", "Ads are no longer shown.", "광고가 더 이상 표시되지 않아요.", "広告は表示されなくなりました。", "不再顯示廣告。", "Los anuncios ya no se muestran.", "Os anúncios não são mais exibidos.", "Es wird keine Werbung mehr angezeigt.", "Les publicités ne sont plus affichées.", "Iklan tidak lagi ditampilkan.", "Quảng cáo không còn hiển thị nữa.")
k("remove_ads_restore", "Restore purchase", "구매 복원", "購入を復元", "恢復購買", "Restaurar compra", "Restaurar compra", "Kauf wiederherstellen", "Restaurer l'achat", "Pulihkan pembelian", "Khôi phục giao dịch")
k("remove_ads_play_note", "Payment is processed through Google Play.", "결제는 Google Play 스토어를 통해 진행돼요.", "お支払いは Google Play で処理されます。", "付款由 Google Play 處理。", "El pago se procesa a través de Google Play.", "O pagamento é processado pelo Google Play.", "Die Zahlung wird über Google Play abgewickelt.", "Le paiement est traité par Google Play.", "Pembayaran diproses melalui Google Play.", "Thanh toán được xử lý qua Google Play.")
k("remove_ads_status_connecting", "Connecting to Google Play…", "Google Play 스토어에 연결하는 중…", "Google Play に接続中…", "正在連線至 Google Play…", "Conectando con Google Play…", "Conectando ao Google Play…", "Verbindung zu Google Play wird hergestellt…", "Connexion à Google Play…", "Menghubungkan ke Google Play…", "Đang kết nối với Google Play…")
k("remove_ads_status_connected", "Connected to Google Play.", "Google Play 스토어에 연결됐어요.", "Google Play に接続しました。", "已連線至 Google Play。", "Conectado a Google Play.", "Conectado ao Google Play.", "Mit Google Play verbunden.", "Connecté à Google Play.", "Terhubung ke Google Play.", "Đã kết nối với Google Play.")
k("remove_ads_status_unavailable", "Google Play is not available right now. Please try again shortly.", "Google Play 스토어에 연결할 수 없어요. 잠시 후 다시 시도해 주세요.", "現在 Google Play に接続できません。しばらくしてからもう一度お試しください。", "目前無法連線至 Google Play，請稍後再試。", "Google Play no está disponible ahora mismo. Inténtalo de nuevo en unos instantes.", "O Google Play não está disponível no momento. Tente novamente em instantes.", "Google Play ist gerade nicht verfügbar. Bitte versuche es in Kürze erneut.", "Google Play n'est pas disponible pour le moment. Réessayez dans un instant.", "Google Play tidak tersedia saat ini. Coba lagi sebentar lagi.", "Google Play hiện không khả dụng. Vui lòng thử lại sau giây lát.")
k("remove_ads_status_product_unavailable", "The remove-ads item could not be loaded. Please try again shortly.", "지금은 광고 제거 상품을 불러올 수 없어요. 잠시 후 다시 시도해 주세요.", "現在、広告削除アイテムを読み込めません。しばらくしてからもう一度お試しください。", "目前無法載入移除廣告商品，請稍後再試。", "No se pudo cargar el artículo de quitar anuncios. Inténtalo de nuevo en unos instantes.", "Não foi possível carregar o item de remover anúncios. Tente novamente em instantes.", "Das Werbung-entfernen-Produkt konnte nicht geladen werden. Bitte versuche es in Kürze erneut.", "Impossible de charger l'article Supprimer les publicités. Réessayez dans un instant.", "Item hapus iklan tidak dapat dimuat. Coba lagi sebentar lagi.", "Không thể tải mục xóa quảng cáo. Vui lòng thử lại sau giây lát.")
k("remove_ads_status_purchasing", "Opening the payment screen…", "결제 화면을 여는 중…", "お支払い画面を開いています…", "正在開啟付款畫面…", "Abriendo la pantalla de pago…", "Abrindo a tela de pagamento…", "Zahlungsbildschirm wird geöffnet…", "Ouverture de l'écran de paiement…", "Membuka layar pembayaran…", "Đang mở màn hình thanh toán…")
k("remove_ads_status_pending", "Your payment is pending approval. Ads will disappear once approved.", "결제를 승인하고 있어요. 승인되면 광고가 자동으로 사라져요.", "購入を承認中です。承認されると広告が自動で消えます。", "正在等待付款核准，核准後廣告會自動消失。", "El pago está pendiente de aprobación. Los anuncios desaparecerán cuando se apruebe.", "O pagamento está aguardando aprovação. Os anúncios sumirão quando for aprovado.", "Deine Zahlung wartet auf die Freigabe. Sobald sie freigegeben ist, verschwindet die Werbung.", "Le paiement est en attente de validation. Les publicités disparaîtront une fois validé.", "Pembayaran menunggu persetujuan. Iklan akan hilang setelah disetujui.", "Giao dịch đang chờ phê duyệt. Quảng cáo sẽ biến mất khi được duyệt.")
k("remove_ads_status_purchased", "Ads removed.", "광고 제거가 완료됐어요.", "広告の削除が完了しました。", "已移除廣告。", "Anuncios quitados.", "Anúncios removidos.", "Werbung entfernt.", "Publicités supprimées.", "Iklan dihapus.", "Đã xóa quảng cáo.")
k("remove_ads_status_restored", "Purchase restored.", "기존 구매를 복원했어요.", "以前の購入を復元しました。", "已恢復先前的購買。", "Compra restaurada.", "Compra restaurada.", "Kauf wiederhergestellt.", "Achat restauré.", "Pembelian dipulihkan.", "Đã khôi phục giao dịch.")
k("remove_ads_status_restore_empty", "No purchase to restore was found.", "복원할 구매 내역이 없어요.", "復元できる購入履歴がありません。", "沒有可恢復的購買紀錄。", "No se encontró ninguna compra para restaurar.", "Nenhuma compra para restaurar foi encontrada.", "Kein Kauf zum Wiederherstellen gefunden.", "Aucun achat à restaurer n'a été trouvé.", "Tidak ada pembelian untuk dipulihkan.", "Không tìm thấy giao dịch nào để khôi phục.")
k("remove_ads_status_canceled", "Purchase canceled.", "결제가 취소됐어요.", "購入がキャンセルされました。", "已取消購買。", "Compra cancelada.", "Compra cancelada.", "Kauf abgebrochen.", "Achat annulé.", "Pembelian dibatalkan.", "Đã hủy giao dịch.")
k("remove_ads_status_failed", "The purchase could not be completed. Please try again shortly.", "결제를 완료하지 못했어요. 잠시 후 다시 시도해 주세요.", "購入を完了できませんでした。しばらくしてからもう一度お試しください。", "無法完成購買，請稍後再試。", "No se pudo completar la compra. Inténtalo de nuevo en unos instantes.", "Não foi possível concluir a compra. Tente novamente em instantes.", "Der Kauf konnte nicht abgeschlossen werden. Bitte versuche es in Kürze erneut.", "L'achat n'a pas pu être finalisé. Réessayez dans un instant.", "Pembelian tidak dapat diselesaikan. Coba lagi sebentar lagi.", "Không thể hoàn tất giao dịch. Vui lòng thử lại sau giây lát.")
k("remove_ads_status_already_owned", "You already own this item. Loading your purchase…", "이미 구매한 상품이에요. 구매 내역을 불러오는 중…", "すでに購入済みの商品です。購入履歴を読み込んでいます…", "您已經購買此商品，正在載入購買紀錄…", "Ya tienes este artículo. Cargando tu compra…", "Você já possui este item. Carregando sua compra…", "Du besitzt diesen Artikel bereits. Dein Kauf wird geladen…", "Vous possédez déjà cet article. Chargement de votre achat…", "Anda sudah memiliki item ini. Memuat pembelian…", "Bạn đã sở hữu mục này. Đang tải giao dịch…")


def esc(text):
    return (text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("'", "\\'").replace('"', '\\"'))


def main():
    errors = []
    for key, tr in S.items():
        for lang in LANGS:
            if lang not in tr or not str(tr[lang]).strip():
                errors.append(f"missing translation: {key} [{lang}]")
    if errors:
        print("\n".join(errors))
        sys.exit(1)

    for lang in LANGS:
        d = os.path.join(ROOT, DIRS[lang])
        os.makedirs(d, exist_ok=True)
        lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
        for key, tr in S.items():
            lines.append(f'    <string name="{key}">{esc(str(tr[lang]))}</string>')
        if lang == "en":
            # AdMob 배너 광고 단위 ID — 릴리스 빌드 전용(디버그는 app/src/debug/res/values/strings.xml 에서 테스트 ID로 덮어쓴다).
            lines.append(f'    <string name="admob_banner_unit_id" translatable="false">{ADMOB_BANNER_UNIT_ID}</string>')
        lines.append("</resources>")
        with open(os.path.join(d, "strings.xml"), "w", encoding="utf-8") as f:
            f.write("\n".join(lines) + "\n")
    print(f"wrote {len(S)} keys x {len(LANGS)} languages")


if __name__ == "__main__":
    main()
