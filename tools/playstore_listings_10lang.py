#!/usr/bin/env python3
"""초간단운동달력 Play Store 등록 문구 10개 언어 생성·검증 (JSON + MD)."""
import json
import os

OUT_DIR = "/workspace/downloads/workout-calendar-store-v1.0.1"
PRIVACY = "https://jootaanim.github.io/my-workout/privacy-policy.html"
LIMITS = {"title": 30, "short_description": 80, "full_description": 4000, "release_notes": 500}

L = []


def add(locale, language, title, short, full, notes):
    L.append({
        "locale": locale, "language": language,
        "title": title.strip(), "short_description": short.strip(),
        "full_description": full.strip(), "release_notes": notes.strip(),
    })


add("ko-KR", "ko", "초간단운동달력",
    "날짜를 눌러 운동을 기록하고 그래프·인증샷 카드로 확인하세요. 기기 내부 저장.",
    """날짜를 누르고 운동을 기록하는 가장 간단한 방법, 초간단운동달력입니다.

달력에서 날짜를 누르면 그날 한 운동을 이모지로 붙이고 한 줄 메모와 몸무게·체지방률·근력량을 함께 남길 수 있어요. 기록은 그래프로 변화를 확인하고, 인증샷 카드로 예쁘게 만들어 SNS에 공유해 보세요.

■ 달력 탭
• 날짜를 눌러 운동 종목을 여러 개 고르고 한 줄 메모를 남겨요
• 철봉·필라테스·러닝·걷기·웨이트·수영·사이클·등산·테니스 9종 기본 제공
• 월간 운동 기록 요약: 완료한 날 수와 종목별 횟수를 카드로 확인
• 오늘·이전 달·다음 달로 빠르게 이동

■ 그래프 탭
• 몸무게 · 체지방률 · 근력량 변화를 깔끔한 꺾은선 그래프로 확인
• 1개월 / 3개월 / 6개월 / 전체 기간 필터
• 시작 대비 변화량과 최저·최고·평균
• 선택 기간의 운동 종목별 횟수 막대 요약

■ 인증샷 탭
• 운동 사진을 골라 4:5 피드 또는 9:16 스토리 비율로 인증샷 카드 제작 (사진 없이도 가능)
• 글래스 오버레이 · 폴라로이드 프레임 · 미니멀 뱃지 3종 템플릿
• 날짜·운동 종목·메모·이번 달 운동일·연속 스트릭 표시 선택 (체성분은 기본 숨김)
• 갤러리에 저장하거나 인스타그램 등 SNS로 바로 공유

■ 설정 탭
• 운동 알람: 원하는 요일과 시간에 알림, 알림 제목·문구 변경
• 나만의 운동 종목 추가(이모지·색상 선택), 기본 종목 정리
• kg / lb 단위 선택
• JSON 백업 내보내기·가져오기, 전체 기록 초기화

■ 개인정보와 저장 방식
• 모든 기록은 내 기기 안에만 저장되며 외부 서버로 전송하지 않습니다.
• 회원가입·로그인·계정이 없습니다.
• 하단에는 Google AdMob 배너 광고가 표시되며, 광고 게재를 위해 인터넷 권한과 광고 ID를 사용합니다.
• 개인정보처리방침: """ + PRIVACY + """

■ 10개 언어 지원
• 한국어, 영어, 일본어, 중국어 번체, 스페인어, 포르투갈어(브라질), 독일어, 프랑스어, 인도네시아어, 베트남어
• 그 외 언어 기기에서는 영어로 표시됩니다.""",
    "v1.0.1 — 하단 Google AdMob 배너 광고 추가, 인증샷 미리보기 장식 잘림 수정, 달력 안내 문구 정리")

add("en-US", "en", "Simple Workout Calendar",
    "Log workouts by tapping a date. Body trends on a graph, share cards.",
    """The simplest way to log your workouts — tap a date and go.

Tap any date to stick workout emojis on it and add a one-line memo along with your weight, body fat, and muscle mass. Watch your body trends on a clean graph, then turn your day into a share-ready card for social media.

■ Calendar tab
• Tap a date, pick one or more workout types, and leave a one-line memo
• 9 built-in types: pull-up bar, pilates, running, walking, weights, swimming, cycling, hiking, tennis
• Monthly summary: days completed and counts per workout type
• Jump quickly with Today, previous month, and next month

■ Graph tab
• Clean line chart for weight, body fat, and muscle mass
• Period filter: 1M / 3M / 6M / All
• Change since start plus low, high, and average
• Bar summary of workouts by type for the selected period

■ Share card tab
• Pick a workout photo and make a card in 4:5 feed or 9:16 story ratio — no photo needed
• 3 templates: glass overlay, polaroid frame, minimal badge
• Choose what to show: date, workout types, memo, monthly days and streak (body data is off by default)
• Save to gallery or share straight to Instagram and other apps

■ Settings tab
• Workout alarm: choose days and time, edit the notification title and message
• Add your own workout types (emoji and color) and tidy up the built-in list
• kg / lb units
• Export and import a JSON backup, reset all records

■ Privacy and storage
• Everything stays on your device and is never sent to a server.
• No sign-up, no login, no account.
• A Google AdMob banner is shown at the bottom; internet permission and the ad ID are used for ads.
• Privacy policy: """ + PRIVACY + """

■ 10 languages
• Korean, English, Japanese, Traditional Chinese, Spanish, Portuguese (Brazil), German, French, Indonesian, Vietnamese
• Other languages fall back to English.""",
    "v1.0.1 — bottom Google AdMob banner, share card preview clip fix, calendar hint polish")

add("ja-JP", "ja", "シンプル運動カレンダー",
    "日付を押して運動を記録。グラフで変化を確認し、共有カードも作れる運動カレンダー。",
    """日付を押して運動を記録する、いちばんシンプルな方法。

カレンダーの日付を押すと、その日の運動を絵文字で貼り付け、ひとことメモや体重・体脂肪率・筋肉量も一緒に残せます。記録はグラフで変化を確認し、共有カードにして SNS へ投稿しましょう。

■ カレンダータブ
• 日付を押して運動種目をいくつか選び、ひとことメモを残す
• 鉄棒・ピラティス・ランニング・ウォーキング・ウェイト・水泳・サイクリング・登山・テニスの基本 9 種目
• 月間サマリー：運動した日数と種目別の回数をカードで確認
• 今日・前の月・次の月へすばやく移動

■ グラフタブ
• 体重・体脂肪率・筋肉量の変化をきれいな折れ線グラフで確認
• 1か月 / 3か月 / 6か月 / すべて の期間フィルター
• 最初からの変化量と最小・最大・平均
• 選んだ期間の種目別回数バー

■ 共有カードタブ
• 運動写真を選んで 4:5 フィードまたは 9:16 ストーリー比率のカードを作成（写真なしも可能）
• グラスオーバーレイ・ポラロイドフレーム・ミニマルバッジの 3 テンプレート
• 日付・運動種目・メモ・今月の運動日数・連続記録の表示を選択（体組成は初期設定で非表示）
• ギャラリーに保存、または Instagram など SNS へそのまま共有

■ 設定タブ
• 運動アラーム：曜日と時刻を選び、通知タイトル・メッセージを変更
• オリジナル種目の追加（絵文字・色）、基本種目の整理
• kg / lb 単位の切り替え
• JSON バックアップの書き出し・読み込み、全記録の初期化

■ プライバシーと保存
• すべての記録は端末内にのみ保存され、外部サーバーには送信されません。
• 会員登録・ログイン・アカウントなし。
• 画面下部に Google AdMob のバナー広告を表示し、広告配信のためにインターネット権限と広告 ID を使用します。
• プライバシーポリシー: """ + PRIVACY + """

■ 10 言語対応
• 韓国語、英語、日本語、繁体字中国語、スペイン語、ポルトガル語（ブラジル）、ドイツ語、フランス語、インドネシア語、ベトナム語
• その他の言語は英語で表示されます。""",
    "v1.0.1 — 下部に Google AdMob バナー広告を追加、共有カードの装飾はみ出し修正、案内文の調整")

add("zh-TW", "zh", "簡單運動日曆",
    "點選日期記錄運動，用圖表看變化，還能製作分享卡。資料只存在裝置內。",
    """點一下日期就能記錄運動，最簡單的運動日記。

在日曆上點選日期，貼上當天運動項目的表情符號，再寫一行備忘與體重、體脂率、肌肉量。用圖表確認變化，把一天的紀錄做成好看的分享卡，發到社群媒體。

■ 日曆分頁
• 點選日期，勾選多個運動項目並留下一行備忘
• 內建 9 種項目：單槓、皮拉提斯、跑步、健走、重訓、游泳、騎自行車、登山、網球
• 每月運動紀錄摘要：完成天數與各項目次數
• 快速切換今天、上個月、下個月

■ 圖表分頁
• 用折線圖查看體重、體脂率、肌肉量的變化
• 1 個月 / 3 個月 / 6 個月 / 全部 期間篩選
• 與起始相比的變化量，以及最低、最高、平均
• 所選期間各運動項目次數的長條摘要

■ 分享卡分頁
• 選擇運動照片，製作 4:5 貼文或 9:16 限時動態比例的卡片（不選照片也可以）
• 玻璃浮層、拍立得邊框、極簡徽章 3 種範本
• 可選擇顯示日期、運動項目、備忘、本月運動天數與連續紀錄（體組成預設為隱藏）
• 儲存到相簿，或直接分享到 Instagram 等應用程式

■ 設定分頁
• 運動鬧鐘：選擇星期與時間，修改通知標題與訊息
• 新增自己的運動項目（表情符號、顏色），整理預設項目
• kg / lb 單位切換
• 匯出、匯入 JSON 備份，重設所有紀錄

■ 隱私與儲存
• 所有紀錄只儲存在您的裝置內，不會傳送到伺服器。
• 不需註冊、登入或帳號。
• 底部會顯示 Google AdMob 橫幅廣告，並使用網際網路權限與廣告 ID 來刊登廣告。
• 隱私權政策: """ + PRIVACY + """

■ 支援 10 種語言
• 韓文、英文、日文、繁體中文、西班牙文、葡萄牙文（巴西）、德文、法文、印尼文、越南文
• 其他語言將以英文顯示。""",
    "v1.0.1 — 新增底部 Google AdMob 橫幅廣告、修正分享卡裝飾溢出、調整日曆提示文字")

add("es-ES", "es", "Calendario de Ejercicio Simple",
    "Toca una fecha, anota tu ejercicio, mira gráficas y crea tarjetas.",
    """La forma más sencilla de anotar tu ejercicio: toca una fecha y listo.

Toca cualquier fecha del calendario para pegar los emojis del ejercicio de ese día y añadir una nota breve junto con tu peso, grasa corporal y masa muscular. Observa tu evolución en una gráfica limpia y convierte el día en una tarjeta lista para compartir en redes sociales.

■ Calendario
• Toca una fecha, elige uno o varios ejercicios y deja una nota breve
• 9 ejercicios incluidos: barra fija, pilates, correr, caminar, pesas, natación, ciclismo, senderismo, tenis
• Resumen del mes: días completados y veces por tipo de ejercicio
• Muévete rápido con Hoy, mes anterior y mes siguiente

■ Gráfica
• Gráfica de líneas para peso, grasa corporal y masa muscular
• Filtro de periodo: 1 mes / 3 meses / 6 meses / Todo
• Cambio desde el inicio y mínimo, máximo y media
• Resumen en barras de ejercicios por tipo en el periodo elegido

■ Tarjeta para compartir
• Elige una foto de tu entrenamiento y crea una tarjeta en 4:5 (feed) o 9:16 (historia), también sin foto
• 3 plantillas: cristal, marco polaroid e insignia minimal
• Elige qué mostrar: fecha, ejercicios, nota, días del mes y racha (los datos corporales están ocultos por defecto)
• Guarda en la galería o comparte directamente en Instagram y otras apps

■ Ajustes
• Alarma de ejercicio: elige días y hora, edita el título y el mensaje de la notificación
• Añade tus propios ejercicios (emoji y color) y ordena la lista básica
• Unidades kg / lb
• Exporta e importa una copia JSON y borra todos los registros

■ Privacidad y almacenamiento
• Todo se queda en tu dispositivo y nunca se envía a un servidor.
• Sin registro, sin inicio de sesión, sin cuenta.
• Abajo se muestra un banner de Google AdMob; se usan permiso de internet e ID de publicidad.
• Política de privacidad: """ + PRIVACY + """

■ 10 idiomas
• Coreano, inglés, japonés, chino tradicional, español, portugués (Brasil), alemán, francés, indonesio, vietnamita
• Otros idiomas se muestran en inglés.""",
    "v1.0.1 — banner de Google AdMob inferior, corrección del recorte de la vista previa y del texto de ayuda")

add("pt-BR", "pt", "Calendário de Treino Simples",
    "Toque a data, registre treinos, veja gráficos e crie cartões.",
    """O jeito mais simples de registrar seus treinos: toque numa data e pronto.

Toque em qualquer data do calendário para colar os emojis do treino do dia e adicionar uma nota curta com peso, gordura corporal e massa muscular. Acompanhe a evolução num gráfico limpo e transforme o dia num cartão pronto para compartilhar nas redes.

■ Aba Calendário
• Toque numa data, escolha um ou mais treinos e deixe uma nota curta
• 9 treinos inclusos: barra fixa, pilates, corrida, caminhada, musculação, natação, ciclismo, trilha, tênis
• Resumo do mês: dias concluídos e contagem por tipo de treino
• Navegue rápido com Hoje, mês anterior e próximo mês

■ Aba Gráfico
• Gráfico de linhas para peso, gordura corporal e massa muscular
• Filtro de período: 1 mês / 3 meses / 6 meses / Tudo
• Variação desde o início e mínimo, máximo e média
• Resumo em barras dos treinos por tipo no período escolhido

■ Aba Cartão para compartilhar
• Escolha uma foto do treino e crie um cartão em 4:5 (feed) ou 9:16 (story) — também funciona sem foto
• 3 modelos: vidro, moldura polaroid e selo minimal
• Escolha o que mostrar: data, treinos, nota, dias do mês e sequência (dados corporais ficam ocultos por padrão)
• Salve na galeria ou compartilhe direto no Instagram e em outros apps

■ Aba Configurações
• Alarme de treino: escolha dias e horário, edite título e mensagem da notificação
• Adicione seus próprios treinos (emoji e cor) e organize a lista padrão
• Unidades kg / lb
• Exporte e importe um backup JSON e apague todos os registros

■ Privacidade e armazenamento
• Tudo fica no seu aparelho e nunca é enviado a um servidor.
• Sem cadastro, sem login, sem conta.
• Um banner do Google AdMob aparece na parte inferior; permissão de internet e ID de publicidade são usados.
• Política de privacidade: """ + PRIVACY + """

■ 10 idiomas
• Coreano, inglês, japonês, chinês tradicional, espanhol, português (Brasil), alemão, francês, indonésio, vietnamita
• Outros idiomas aparecem em inglês.""",
    "v1.0.1 — banner do Google AdMob na parte inferior, ajuste do recorte da prévia e do texto de ajuda")

add("de-DE", "de", "Einfacher Trainingskalender",
    "Training eintragen per Datum-Tipp, Körperkurven, Teilen-Karten.",
    """Der einfachste Weg, dein Training festzuhalten: Datum antippen und los.

Tippe im Kalender auf ein Datum, klebe die Emojis deines Trainings hinein und ergänze eine kurze Notiz mit Gewicht, Körperfett und Muskelmasse. Sieh dir deine Entwicklung in einem klaren Diagramm an und mache daraus eine Karte für soziale Netzwerke.

■ Kalender
• Datum antippen, eine oder mehrere Trainingsarten wählen und eine kurze Notiz schreiben
• 9 feste Arten: Klimmzugstange, Pilates, Laufen, Gehen, Krafttraining, Schwimmen, Radfahren, Wandern, Tennis
• Monatsübersicht: geschaffte Tage und Einheiten pro Trainingsart
• Schnell springen mit Heute, vorheriger und nächster Monat

■ Diagramm
• Liniendiagramm für Gewicht, Körperfett und Muskelmasse
• Zeitraumfilter: 1 / 3 / 6 Monate / Alle
• Veränderung seit Beginn sowie Minimum, Maximum und Durchschnitt
• Balkenübersicht der Trainingsarten im gewählten Zeitraum

■ Teilen-Karte
• Trainingsfoto wählen und eine Karte im 4:5-Feed- oder 9:16-Story-Format erstellen – auch ohne Foto
• 3 Vorlagen: Glas, Polaroid-Rahmen, Minimales Badge
• Zeige, was du willst: Datum, Trainingsarten, Notiz, Monatstage und Serie (Körperwerte sind standardmäßig ausgeblendet)
• In der Galerie speichern oder direkt in Instagram und anderen Apps teilen

■ Einstellungen
• Trainingsalarm: Tage und Uhrzeit wählen, Titel und Nachricht der Benachrichtigung ändern
• Eigene Trainingsarten hinzufügen (Emoji und Farbe) und die Standardliste aufräumen
• Einheiten kg / lb
• JSON-Backup exportieren und importieren, alle Einträge zurücksetzen

■ Datenschutz und Speicherung
• Alles bleibt auf deinem Gerät und wird nie an einen Server gesendet.
• Keine Anmeldung und kein Konto.
• Unten wird ein Google AdMob Banner gezeigt; dafür werden Internetberechtigung und Werbe-ID verwendet.
• Datenschutzerklärung: """ + PRIVACY + """

■ 10 Sprachen
• Koreanisch, Englisch, Japanisch, Traditionelles Chinesisch, Spanisch, Portugiesisch (Brasilien), Deutsch, Französisch, Indonesisch, Vietnamesisch
• Andere Sprachen werden auf Englisch angezeigt.""",
    "v1.0.1 — Google AdMob Banner unten, Zuschnitt der Vorschau und Hinweistext korrigiert")

add("fr-FR", "fr", "Calendrier de Sport Simple",
    "Notez vos séances sur une date, suivez vos courbes, créez des cartes.",
    """La façon la plus simple de noter vos séances : appuyez sur une date, c'est tout.

Appuyez sur une date du calendrier pour coller les emojis du sport du jour et ajouter une note courte avec poids, masse grasse et masse musculaire. Suivez votre évolution sur un graphique épuré, puis transformez la journée en carte prête à partager.

■ Onglet Calendrier
• Appuyez sur une date, choisissez un ou plusieurs sports et laissez une note courte
• 9 sports inclus : barre fixe, pilates, course à pied, marche, musculation, natation, vélo, randonnée, tennis
• Résumé du mois : jours réalisés et nombre de séances par sport
• Naviguez vite avec Aujourd'hui, mois précédent et mois suivant

■ Onglet Graphique
• Courbe pour le poids, la masse grasse et la masse musculaire
• Filtre de période : 1 mois / 3 mois / 6 mois / Tout
• Variation depuis le début, minimum, maximum et moyenne
• Résumé en barres des sports par type sur la période choisie

■ Onglet Carte à partager
• Choisissez une photo de séance et créez une carte au format 4:5 (feed) ou 9:16 (story), même sans photo
• 3 modèles : verre, cadre polaroid et badge minimal
• Choisissez d'afficher : date, sports, note, jours du mois et série (les données corporelles sont masquées par défaut)
• Enregistrez dans la galerie ou partagez directement sur Instagram et d'autres apps

■ Onglet Réglages
• Alarme de sport : choisissez les jours et l'heure, modifiez le titre et le message de la notification
• Ajoutez vos propres sports (emoji et couleur) et rangez la liste par défaut
• Unités kg / lb
• Exportez et importez une sauvegarde JSON, effacez tous les enregistrements

■ Confidentialité et stockage
• Tout reste sur votre appareil et n'est jamais envoyé à un serveur.
• Ni inscription, ni connexion, ni compte.
• Une bannière Google AdMob s'affiche en bas ; l'autorisation Internet et l'identifiant publicitaire sont utilisés.
• Politique de confidentialité : """ + PRIVACY + """

■ 10 langues
• Coréen, anglais, japonais, chinois traditionnel, espagnol, portugais (Brésil), allemand, français, indonésien, vietnamien
• Les autres langues s'affichent en anglais.""",
    "v1.0.1 — bannière Google AdMob en bas, correction du recadrage de l'aperçu et du texte d'aide")

add("id", "in", "Kalender Olahraga Sederhana",
    "Ketuk tanggal untuk catat olahraga, lihat grafik tubuh, buat kartu.",
    """Cara paling sederhana mencatat olahraga: ketuk tanggal, selesai.

Ketuk tanggal mana pun di kalender untuk menempel emoji olahraga hari itu dan menulis catatan singkat beserta berat, lemak tubuh, dan massa otot. Pantau perubahanmu di grafik yang rapi, lalu jadikan hari itu kartu siap bagikan ke media sosial.

■ Tab Kalender
• Ketuk tanggal, pilih satu atau beberapa jenis olahraga, dan tulis catatan singkat
• 9 jenis bawaan: tiang tarik, pilates, lari, jalan kaki, angkat beban, renang, bersepeda, mendaki, tenis
• Ringkasan bulanan: jumlah hari selesai dan hitungan per jenis olahraga
• Pindah cepat dengan Hari ini, bulan sebelumnya, dan bulan berikutnya

■ Tab Grafik
• Grafik garis untuk berat, lemak tubuh, dan massa otot
• Filter periode: 1 bulan / 3 bulan / 6 bulan / Semua
• Perubahan sejak awal serta minimum, maksimum, dan rata-rata
• Ringkasan batang olahraga per jenis pada periode terpilih

■ Tab Kartu Berbagi
• Pilih foto olahragamu dan buat kartu rasio 4:5 (feed) atau 9:16 (story) — tanpa foto pun bisa
• 3 templat: kaca, bingkai polaroid, lencana minimal
• Pilih yang ditampilkan: tanggal, jenis olahraga, catatan, hari bulan ini dan beruntun (data tubuh mati secara bawaan)
• Simpan ke galeri atau bagikan langsung ke Instagram dan aplikasi lain

■ Tab Pengaturan
• Alarm olahraga: pilih hari dan jam, ubah judul dan pesan notifikasi
• Tambah jenis olahraga sendiri (emoji dan warna) dan rapikan daftar bawaan
• Satuan kg / lb
• Ekspor dan impor cadangan JSON, hapus semua catatan

■ Privasi dan penyimpanan
• Semua data tetap di perangkatmu dan tidak pernah dikirim ke server.
• Tanpa pendaftaran, tanpa login, tanpa akun.
• Banner Google AdMob tampil di bagian bawah; izin internet dan ID iklan digunakan untuk iklan.
• Kebijakan privasi: """ + PRIVACY + """

■ 10 bahasa
• Korea, Inggris, Jepang, Mandarin Tradisional, Spanyol, Portugis (Brasil), Jerman, Prancis, Indonesia, Vietnam
• Bahasa lain tampil dalam bahasa Inggris.""",
    "v1.0.1 — banner Google AdMob di bagian bawah, perbaikan potongan pratinjau dan teks petunjuk")

add("vi-VN", "vi", "Lịch Tập Luyện Đơn Giản",
    "Chạm ngày để ghi bài tập, xem biểu đồ cơ thể, tạo thẻ chia sẻ.",
    """Cách đơn giản nhất để ghi lại buổi tập: chạm vào một ngày là xong.

Chạm vào bất kỳ ngày nào trên lịch để dán emoji bài tập hôm đó và thêm một dòng ghi chú cùng cân nặng, tỷ lệ mỡ và khối lượng cơ. Theo dõi thay đổi bằng biểu đồ gọn gàng rồi biến ngày đó thành thẻ đẹp để chia sẻ lên mạng xã hội.

■ Thẻ Lịch
• Chạm vào ngày, chọn một hoặc nhiều môn tập và để lại một dòng ghi chú
• 9 môn mặc định: xà đơn, pilates, chạy bộ, đi bộ, tạ, bơi, đạp xe, leo núi, quần vợt
• Tóm tắt tháng: số ngày hoàn thành và số lần theo từng môn
• Chuyển nhanh với Hôm nay, tháng trước và tháng sau

■ Thẻ Biểu đồ
• Biểu đồ đường cho cân nặng, tỷ lệ mỡ và khối lượng cơ
• Lọc theo khoảng: 1 tháng / 3 tháng / 6 tháng / Tất cả
• Thay đổi so với ban đầu cùng thấp nhất, cao nhất, trung bình
• Tóm tắt cột số lần tập theo từng môn trong khoảng đã chọn

■ Thẻ Chia sẻ
• Chọn ảnh tập luyện và tạo thẻ tỷ lệ 4:5 (feed) hoặc 9:16 (story) — không cần ảnh cũng được
• 3 mẫu: kính mờ, khung polaroid, huy hiệu tối giản
• Chọn nội dung hiển thị: ngày, môn tập, ghi chú, số ngày trong tháng và chuỗi ngày (chỉ số cơ thể mặc định ẩn)
• Lưu vào thư viện hoặc chia sẻ trực tiếp lên Instagram và ứng dụng khác

■ Thẻ Cài đặt
• Báo thức tập luyện: chọn ngày và giờ, sửa tiêu đề và nội dung thông báo
• Thêm môn tập riêng (emoji và màu) và dọn danh sách mặc định
• Đơn vị kg / lb
• Xuất và nhập bản sao lưu JSON, xóa toàn bộ dữ liệu

■ Quyền riêng tư và lưu trữ
• Mọi thứ chỉ lưu trên thiết bị của bạn và không bao giờ gửi lên máy chủ.
• Không đăng ký, không đăng nhập, không tài khoản.
• Google AdMob hiển thị biểu ngữ quảng cáo ở cuối; ứng dụng dùng quyền internet và ID quảng cáo.
• Chính sách bảo mật: """ + PRIVACY + """

■ Hỗ trợ 10 ngôn ngữ
• Hàn, Anh, Nhật, Trung phồn thể, Tây Ban Nha, Bồ Đào Nha (Brazil), Đức, Pháp, Indonesia, Việt Nam
• Ngôn ngữ khác sẽ hiển thị bằng tiếng Anh.""",
    "v1.0.1 — thêm biểu ngữ Google AdMob ở cuối, sửa lỗi tràn trang trí thẻ chia sẻ và chỉnh lời nhắc")


def main():
    errors = []
    for item in L:
        for k, lim in LIMITS.items():
            n = len(item[k])
            if n == 0:
                errors.append(f"{item['locale']} {k} empty")
            if n > lim:
                errors.append(f"{item['locale']} {k} too long: {n} > {lim}")
    if errors:
        print("\n".join(errors))
        raise SystemExit(1)

    doc = {
        "app": "초간단운동달력 (Simple Workout Calendar)",
        "package": "com.jootaanim.myworkout",
        "version_name": "1.0.1",
        "version_code": 2,
        "generated_on": "2026-12-27",
        "primary_language": "ko-KR",
        "privacy_policy_url": PRIVACY,
        "contact_email": "psdus0331@gmail.com",
        "limits": LIMITS,
        "supported_locales": [x["locale"] for x in L],
        "listings": L,
        "char_counts": [
            {
                "locale": x["locale"],
                "title": len(x["title"]),
                "short_description": len(x["short_description"]),
                "full_description": len(x["full_description"]),
                "release_notes": len(x["release_notes"]),
            } for x in L
        ],
    }
    os.makedirs(OUT_DIR, exist_ok=True)
    with open(os.path.join(OUT_DIR, "playstore_listings_10lang.json"), "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)

    lines = [
        "# 초간단운동달력 (Simple Workout Calendar) — Play Store 등록 문구 10개 언어",
        "",
        f"- 패키지명: `com.jootaanim.myworkout` · 버전 `1.0.1` (versionCode 2)",
        f"- 개인정보처리방침: {PRIVACY}",
        f"- 문의 이메일: psdus0331@gmail.com",
        f"- 글자 수 제한: 제목 ≤ 30 / 간단한 설명 ≤ 80 / 자세한 설명 ≤ 4000 / 출시 노트 ≤ 500 (모두 통과)",
        "",
        "| 언어 | 로케일 | 제목 | 간단한 설명 | 자세한 설명 | 출시 노트 |",
        "| --- | --- | --- | --- | --- | --- |",
    ]
    for x in L:
        lines.append(
            f"| {x['locale']} | {x['language']} | {len(x['title'])}/30 | {len(x['short_description'])}/80 | "
            f"{len(x['full_description'])}/4000 | {len(x['release_notes'])}/500 |"
        )
    lines.append("")
    for x in L:
        lines += [
            f"---",
            "",
            f"## {x['locale']} ({x['language']})",
            "",
            f"**제목 (Title)** — {len(x['title'])}자",
            "",
            x["title"],
            "",
            f"**간단한 설명 (Short description)** — {len(x['short_description'])}자",
            "",
            x["short_description"],
            "",
            f"**자세한 설명 (Full description)** — {len(x['full_description'])}자",
            "",
            x["full_description"],
            "",
            f"**출시 노트 (Release notes)** — {len(x['release_notes'])}자",
            "",
            x["release_notes"],
            "",
        ]
    with open(os.path.join(OUT_DIR, "playstore_listings_10lang.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")

    print("OK: 10 listings written")
    for c in doc["char_counts"]:
        print(c)


if __name__ == "__main__":
    main()
