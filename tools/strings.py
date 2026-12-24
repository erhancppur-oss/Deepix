# -*- coding: utf-8 -*-
"""Generates app/src/main/res/values*/strings.xml for 14 languages.

Run:  python tools/strings.py
Each row: key | en | tr | de | es | fr | it | pt | ru | ar | hi | in | ja | ko | zh
"""
import os

ROOT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'res')
LANGS = ['en', 'tr', 'de', 'es', 'fr', 'it', 'pt', 'ru', 'ar', 'hi', 'in', 'ja', 'ko', 'zh']

DATA = r"""
wallpaper_description|Your photo in real 3D, moving as you tilt your phone|Fotoğrafın gerçek 3D'de, telefonu eğdikçe hareket eder|Dein Foto in echtem 3D – bewegt sich, wenn du das Handy neigst|Tu foto en 3D real, se mueve al inclinar el móvil|Ta photo en vraie 3D, qui bouge quand tu inclines ton téléphone|La tua foto in vero 3D, si muove quando inclini il telefono|Sua foto em 3D real, que se move quando você inclina o celular|Ваше фото в настоящем 3D, двигается при наклоне телефона|صورتك بتقنية ثلاثية الأبعاد حقيقية تتحرك عند إمالة الهاتف|आपकी फ़ोटो असली 3D में, फ़ोन झुकाने पर हिलती है|Fotomu dalam 3D nyata, bergerak saat ponsel dimiringkan|あなたの写真がリアルな3Dに。スマホを傾けると動きます|내 사진이 진짜 3D로, 폰을 기울이면 움직여요|你的照片变成真 3D，随手机倾斜而动
tagline|Your photos, alive in 3D|Fotoğrafların 3D'de canlanıyor|Deine Fotos, lebendig in 3D|Tus fotos, vivas en 3D|Tes photos, vivantes en 3D|Le tue foto, vive in 3D|Suas fotos, vivas em 3D|Ваши фото оживают в 3D|صورك تنبض بالحياة ثلاثيًا|आपकी फ़ोटो, 3D में जीवंत|Fotomu hidup dalam 3D|あなたの写真が3Dで動き出す|사진이 3D로 살아나요|让照片在 3D 中活起来
settings|Settings|Ayarlar|Einstellungen|Ajustes|Réglages|Impostazioni|Configurações|Настройки|الإعدادات|सेटिंग्स|Pengaturan|設定|설정|设置
tilt_hint|Tilt your phone|Telefonu eğ|Neige dein Handy|Inclina el móvil|Incline ton téléphone|Inclina il telefono|Incline o celular|Наклоните телефон|أمِل هاتفك|फ़ोन झुकाएँ|Miringkan ponselmu|スマホを傾けて|폰을 기울여 보세요|倾斜手机
create_from_photo|Create from photo|Fotoğraftan oluştur|Aus Foto erstellen|Crear desde foto|Créer depuis une photo|Crea da foto|Criar a partir de foto|Создать из фото|إنشاء من صورة|फ़ोटो से बनाएँ|Buat dari foto|写真から作成|사진으로 만들기|从照片创建
create_hint|Pick any photo – Deepix builds its depth right on your phone|Herhangi bir fotoğraf seç – Deepix derinliği doğrudan telefonunda oluşturur|Wähle ein Foto – Deepix berechnet die Tiefe direkt auf deinem Handy|Elige cualquier foto: Deepix crea su profundidad en tu móvil|Choisis une photo : Deepix calcule sa profondeur sur ton téléphone|Scegli una foto: Deepix ne calcola la profondità sul telefono|Escolha uma foto – o Deepix cria a profundidade no seu celular|Выберите фото – Deepix создаст глубину прямо на телефоне|اختر أي صورة – يبني Deepix عمقها على هاتفك مباشرة|कोई भी फ़ोटो चुनें – Deepix उसकी गहराई आपके फ़ोन पर ही बनाता है|Pilih foto apa saja – Deepix membuat kedalamannya langsung di ponselmu|好きな写真を選ぶだけ。Deepixがスマホ上で奥行きを作ります|아무 사진이나 고르세요. Deepix가 폰에서 바로 깊이를 만들어요|任选一张照片，Deepix 直接在手机上生成景深
my_wallpapers|My 3D wallpapers|3D duvar kâğıtlarım|Meine 3D-Hintergründe|Mis fondos 3D|Mes fonds 3D|I miei sfondi 3D|Meus papéis de parede 3D|Мои 3D-обои|خلفياتي ثلاثية الأبعاد|मेरे 3D वॉलपेपर|Wallpaper 3D saya|マイ3D壁紙|내 3D 배경화면|我的 3D 壁纸
new_short|New|Yeni|Neu|Nuevo|Nouveau|Nuovo|Novo|Новый|جديد|नया|Baru|新規|새로 만들기|新建
empty_mine|Your 3D photos will appear here|3D fotoğrafların burada görünecek|Deine 3D-Fotos erscheinen hier|Tus fotos 3D aparecerán aquí|Tes photos 3D apparaîtront ici|Le tue foto 3D appariranno qui|Suas fotos 3D aparecerão aqui|Здесь появятся ваши 3D-фото|ستظهر صورك ثلاثية الأبعاد هنا|आपकी 3D फ़ोटो यहाँ दिखेंगी|Foto 3D-mu akan muncul di sini|3D写真はここに表示されます|3D 사진이 여기에 표시돼요|你的 3D 照片会显示在这里
scenes|3D scenes|3D sahneler|3D-Szenen|Escenas 3D|Scènes 3D|Scene 3D|Cenas 3D|3D-сцены|مشاهد ثلاثية الأبعاد|3D दृश्य|Adegan 3D|3Dシーン|3D 장면|3D 场景
preparing_scenes|Painting 3D scenes…|3D sahneler çiziliyor…|3D-Szenen werden gemalt…|Pintando escenas 3D…|Peinture des scènes 3D…|Dipingo le scene 3D…|Pintando cenas 3D…|Рисуем 3D-сцены…|جارٍ رسم المشاهد…|3D दृश्य बन रहे हैं…|Melukis adegan 3D…|3Dシーンを描いています…|3D 장면을 그리는 중…|正在绘制 3D 场景…
made_by|Deepix by Maximasoft|Deepix · Maximasoft|Deepix von Maximasoft|Deepix por Maximasoft|Deepix par Maximasoft|Deepix di Maximasoft|Deepix por Maximasoft|Deepix от Maximasoft|Deepix من Maximasoft|Deepix · Maximasoft|Deepix oleh Maximasoft|Deepix by Maximasoft|Deepix by Maximasoft|Deepix · Maximasoft
scene_alpine|Alpine Dawn|Alp Şafağı|Alpenmorgen|Amanecer alpino|Aube alpine|Alba alpina|Amanhecer alpino|Альпийский рассвет|فجر جبال الألب|अल्पाइन भोर|Fajar Alpen|アルプスの夜明け|알프스의 새벽|阿尔卑斯黎明
scene_space|Deep Space|Derin Uzay|Tiefer Weltraum|Espacio profundo|Espace lointain|Spazio profondo|Espaço profundo|Глубокий космос|الفضاء السحيق|गहरा अंतरिक्ष|Luar Angkasa|深宇宙|깊은 우주|深空
scene_neon|Neon City|Neon Şehir|Neonstadt|Ciudad neón|Ville néon|Città al neon|Cidade neon|Неоновый город|مدينة النيون|नियॉन शहर|Kota Neon|ネオンシティ|네온 시티|霓虹之城
scene_forest|Misty Forest|Sisli Orman|Nebelwald|Bosque brumoso|Forêt brumeuse|Bosco nebbioso|Floresta enevoada|Туманный лес|غابة ضبابية|धुंधला जंगल|Hutan Berkabut|霧の森|안개 숲|迷雾森林
scene_ocean|Ocean Sunset|Okyanus Gün Batımı|Ozean-Sonnenuntergang|Atardecer oceánico|Coucher sur l'océan|Tramonto sull'oceano|Pôr do sol no oceano|Закат над океаном|غروب المحيط|समुद्री सूर्यास्त|Senja Samudra|海の夕焼け|바다의 노을|海上日落
scene_dunes|Golden Dunes|Altın Kum Tepeleri|Goldene Dünen|Dunas doradas|Dunes dorées|Dune dorate|Dunas douradas|Золотые дюны|الكثبان الذهبية|सुनहरे टीले|Bukit Pasir Emas|黄金の砂丘|황금 사구|金色沙丘
proc_title|Building your 3D photo|3D fotoğrafın hazırlanıyor|Dein 3D-Foto entsteht|Creando tu foto 3D|Création de ta photo 3D|Creo la tua foto 3D|Criando sua foto 3D|Создаём ваше 3D-фото|جارٍ بناء صورتك ثلاثية الأبعاد|आपकी 3D फ़ोटो बन रही है|Membuat foto 3D-mu|3D写真を作成中|3D 사진을 만드는 중|正在生成 3D 照片
stage_read|Reading the photo|Fotoğraf okunuyor|Foto wird gelesen|Leyendo la foto|Lecture de la photo|Leggo la foto|Lendo a foto|Читаем фото|قراءة الصورة|फ़ोटो पढ़ी जा रही है|Membaca foto|写真を読み込み中|사진 읽는 중|读取照片
stage_subjects|Finding people and objects|Kişiler ve nesneler bulunuyor|Personen und Objekte finden|Buscando personas y objetos|Recherche des personnes et objets|Cerco persone e oggetti|Encontrando pessoas e objetos|Ищем людей и объекты|العثور على الأشخاص والأشياء|लोग और वस्तुएँ ढूँढ रहे हैं|Mencari orang dan objek|人物や物体を検出中|사람과 사물 찾는 중|识别人物和物体
stage_sky|Finding the sky and horizon|Gökyüzü ve ufuk bulunuyor|Himmel und Horizont finden|Buscando el cielo y el horizonte|Recherche du ciel et de l'horizon|Cerco cielo e orizzonte|Encontrando céu e horizonte|Ищем небо и горизонт|العثور على السماء والأفق|आकाश और क्षितिज ढूँढ रहे हैं|Mencari langit dan cakrawala|空と地平線を検出中|하늘과 지평선 찾는 중|识别天空与地平线
stage_focus|Measuring focus and haze|Odak ve pus ölçülüyor|Schärfe und Dunst messen|Midiendo enfoque y bruma|Mesure de la netteté et de la brume|Misuro fuoco e foschia|Medindo foco e névoa|Измеряем фокус и дымку|قياس التركيز والضباب|फ़ोकस और धुंध माप रहे हैं|Mengukur fokus dan kabut|ピントともやを測定中|초점과 안개 측정 중|测量焦点与雾气
stage_sculpt|Sculpting depth|Derinlik şekillendiriliyor|Tiefe wird modelliert|Esculpiendo la profundidad|Sculpture de la profondeur|Scolpisco la profondità|Esculpindo a profundidade|Лепим глубину|نحت العمق|गहराई तराशी जा रही है|Memahat kedalaman|奥行きを造形中|깊이 조각하는 중|雕刻景深
stage_polish|Polishing edges|Kenarlar inceltiliyor|Kanten werden verfeinert|Puliendo bordes|Finition des contours|Rifinisco i bordi|Refinando bordas|Шлифуем края|صقل الحواف|किनारे निखारे जा रहे हैं|Merapikan tepi|輪郭を仕上げ中|가장자리 다듬는 중|打磨边缘
proc_private|Everything happens on your phone. Your photo never leaves it.|Her şey telefonunda olur. Fotoğrafın asla telefondan çıkmaz.|Alles passiert auf deinem Handy. Dein Foto verlässt es nie.|Todo ocurre en tu móvil. Tu foto nunca sale de él.|Tout se passe sur ton téléphone. Ta photo ne le quitte jamais.|Tutto avviene sul telefono. La tua foto non lo lascia mai.|Tudo acontece no seu celular. Sua foto nunca sai dele.|Всё происходит на телефоне. Фото никуда не отправляется.|كل شيء يتم على هاتفك. صورتك لا تغادره أبدًا.|सब कुछ आपके फ़ोन पर होता है। आपकी फ़ोटो कहीं नहीं जाती।|Semua terjadi di ponselmu. Fotomu tidak pernah keluar.|処理はすべてスマホ内で行われ、写真が外部に送られることはありません。|모든 처리는 폰에서 이루어지고 사진은 밖으로 나가지 않아요.|一切都在手机上完成，照片不会离开手机。
proc_failed|This photo couldn't be opened|Bu fotoğraf açılamadı|Dieses Foto konnte nicht geöffnet werden|No se pudo abrir esta foto|Impossible d'ouvrir cette photo|Impossibile aprire questa foto|Não foi possível abrir esta foto|Не удалось открыть фото|تعذّر فتح هذه الصورة|यह फ़ोटो नहीं खुल सकी|Foto ini tidak dapat dibuka|この写真を開けませんでした|이 사진을 열 수 없어요|无法打开这张照片
back|Back|Geri|Zurück|Atrás|Retour|Indietro|Voltar|Назад|رجوع|वापस|Kembali|戻る|뒤로|返回
tab_3d|3D|3D|3D|3D|3D|3D|3D|3D|3D|3D|3D|3D|3D|3D
tab_effects|Effects|Efektler|Effekte|Efectos|Effets|Effetti|Efeitos|Эффекты|تأثيرات|इफ़ेक्ट|Efek|エフェクト|효과|特效
tab_look|Look|Görünüm|Look|Estilo|Style|Stile|Visual|Стиль|المظهر|लुक|Tampilan|ルック|스타일|风格
tab_depth|Depth|Derinlik|Tiefe|Profundidad|Profondeur|Profondità|Profundidade|Глубина|العمق|गहराई|Kedalaman|奥行き|깊이|景深
depth_amount|3D strength|3D gücü|3D-Stärke|Intensidad 3D|Intensité 3D|Intensità 3D|Intensidade 3D|Сила 3D|قوة ثلاثية الأبعاد|3D तीव्रता|Kekuatan 3D|3Dの強さ|3D 강도|3D 强度
focus|Pivot depth|Sabit derinlik|Drehpunkt-Tiefe|Profundidad de pivote|Profondeur pivot|Profondità pivot|Profundidade pivô|Глубина опоры|عمق المحور|पिवट गहराई|Kedalaman poros|固定する奥行き|기준 깊이|支点深度
zoom|Zoom|Yakınlaştır|Zoom|Zoom|Zoom|Zoom|Zoom|Масштаб|تكبير|ज़ूम|Zoom|ズーム|확대|缩放
smoothness|Smoothness|Yumuşaklık|Weichheit|Suavidad|Fluidité|Morbidezza|Suavidade|Плавность|النعومة|स्मूदनेस|Kehalusan|なめらかさ|부드러움|平滑度
auto_motion|Gentle drift|Hafif süzülme|Sanftes Schweben|Deriva suave|Dérive douce|Deriva dolce|Deriva suave|Плавный дрейф|انجراف لطيف|हल्की हलचल|Gerakan lembut|ふんわり動く|부드러운 흔들림|轻柔漂移
frame_hint|Use two fingers to move and zoom the photo|Fotoğrafı kaydırmak ve büyütmek için iki parmak kullan|Mit zwei Fingern verschieben und zoomen|Usa dos dedos para mover y ampliar|Utilise deux doigts pour déplacer et zoomer|Usa due dita per spostare e ingrandire|Use dois dedos para mover e ampliar|Двумя пальцами — сдвиг и масштаб|استخدم إصبعين للتحريك والتكبير|फ़ोटो हिलाने और ज़ूम करने के लिए दो उँगलियाँ इस्तेमाल करें|Gunakan dua jari untuk geser dan zoom|2本指で移動・拡大できます|두 손가락으로 이동·확대하세요|双指移动和缩放照片
density|Amount|Miktar|Menge|Cantidad|Quantité|Quantità|Quantidade|Количество|الكمية|मात्रा|Jumlah|量|양|数量
effects_hint|Effects live inside the 3D space: snow falls behind people, stars only shine in the sky.|Efektler 3D alanın içinde yaşar: kar insanların arkasına yağar, yıldızlar yalnızca gökyüzünde parlar.|Effekte leben im 3D-Raum: Schnee fällt hinter Personen, Sterne leuchten nur am Himmel.|Los efectos viven en el espacio 3D: la nieve cae detrás de las personas y las estrellas solo brillan en el cielo.|Les effets vivent dans l'espace 3D : la neige tombe derrière les personnes, les étoiles ne brillent que dans le ciel.|Gli effetti vivono nello spazio 3D: la neve cade dietro le persone, le stelle brillano solo nel cielo.|Os efeitos vivem no espaço 3D: a neve cai atrás das pessoas e as estrelas só brilham no céu.|Эффекты живут в 3D: снег падает за людьми, звёзды светят только в небе.|التأثيرات تعيش داخل المساحة ثلاثية الأبعاد: الثلج يتساقط خلف الأشخاص والنجوم تلمع في السماء فقط.|इफ़ेक्ट 3D स्पेस के अंदर रहते हैं: बर्फ़ लोगों के पीछे गिरती है, तारे सिर्फ़ आसमान में चमकते हैं।|Efek hidup di ruang 3D: salju jatuh di belakang orang, bintang hanya bersinar di langit.|エフェクトは3D空間の中に。雪は人の後ろに降り、星は空だけで輝きます。|효과는 3D 공간 안에 있어요. 눈은 사람 뒤로 내리고 별은 하늘에서만 빛나요.|特效存在于 3D 空间中：雪落在人物身后，星星只在天空闪烁。
fx_none|None|Yok|Keine|Ninguno|Aucun|Nessuno|Nenhum|Нет|بلا|कोई नहीं|Tidak ada|なし|없음|无
fx_snow|Snow|Kar|Schnee|Nieve|Neige|Neve|Neve|Снег|ثلج|बर्फ़|Salju|雪|눈|雪
fx_dust|Golden dust|Altın toz|Goldstaub|Polvo dorado|Poussière d'or|Polvere d'oro|Poeira dourada|Золотая пыль|غبار ذهبي|सुनहरी धूल|Debu emas|金色の粒子|황금 먼지|金色微尘
fx_rain|Rain|Yağmur|Regen|Lluvia|Pluie|Pioggia|Chuva|Дождь|مطر|बारिश|Hujan|雨|비|雨
fx_fireflies|Fireflies|Ateşböcekleri|Glühwürmchen|Luciérnagas|Lucioles|Lucciole|Vaga-lumes|Светлячки|يراعات|जुगनू|Kunang-kunang|ホタル|반딧불이|萤火虫
fx_bokeh|Bokeh|Bokeh|Bokeh|Bokeh|Bokeh|Bokeh|Bokeh|Боке|بوكيه|बोकेह|Bokeh|ボケ|보케|散景
fx_petals|Petals|Yapraklar|Blüten|Pétalos|Pétales|Petali|Pétalas|Лепестки|بتلات|पंखुड़ियाँ|Kelopak|花びら|꽃잎|花瓣
fx_stars|Stars|Yıldızlar|Sterne|Estrellas|Étoiles|Stelle|Estrelas|Звёзды|نجوم|तारे|Bintang|星|별|星星
fx_embers|Embers|Kıvılcımlar|Glut|Brasas|Braises|Braci|Brasas|Искры|جمر|अंगारे|Bara api|火の粉|불씨|余烬
fx_bubbles|Bubbles|Baloncuklar|Blasen|Burbujas|Bulles|Bolle|Bolhas|Пузыри|فقاعات|बुलबुले|Gelembung|泡|거품|气泡
flt_none|Original|Orijinal|Original|Original|Original|Originale|Original|Оригинал|الأصلي|मूल|Asli|オリジナル|원본|原图
flt_vivid|Vivid|Canlı|Lebendig|Vivo|Éclatant|Vivido|Vívido|Яркий|حيوي|चटक|Cerah|ビビッド|선명|鲜艳
flt_warm|Warm|Sıcak|Warm|Cálido|Chaud|Caldo|Quente|Тёплый|دافئ|गर्म|Hangat|ウォーム|따뜻함|暖色
flt_cool|Cool|Soğuk|Kühl|Frío|Froid|Freddo|Frio|Холодный|بارد|ठंडा|Sejuk|クール|차가움|冷色
flt_cinema|Cinema|Sinema|Kino|Cine|Cinéma|Cinema|Cinema|Кино|سينما|सिनेमा|Sinema|シネマ|시네마|电影
flt_dream|Dream|Rüya|Traum|Sueño|Rêve|Sogno|Sonho|Мечта|حلم|ड्रीम|Mimpi|ドリーム|드림|梦幻
flt_noir|Noir|Noir|Noir|Noir|Noir|Noir|Noir|Нуар|نوار|नोयर|Noir|ノワール|느와르|黑白
dof|Background blur|Arka plan bulanıklığı|Hintergrundunschärfe|Desenfoque de fondo|Flou d'arrière-plan|Sfocatura sfondo|Desfoque de fundo|Размытие фона|ضبابية الخلفية|बैकग्राउंड ब्लर|Blur latar|背景ぼかし|배경 흐림|背景虚化
shimmer|Light shimmer|Işık parıltısı|Lichtschimmer|Brillo de luz|Reflet lumineux|Riflesso di luce|Brilho de luz|Блики света|لمعان الضوء|रोशनी की चमक|Kilau cahaya|光のきらめき|빛 반짝임|光泽
vignette|Vignette|Vinyet|Vignette|Viñeta|Vignette|Vignettatura|Vinheta|Виньетка|تظليل الحواف|विनेट|Vignet|周辺減光|비네트|暗角
depth_hint|Paint on the photo to bring parts closer or push them away|Parçaları yaklaştırmak ya da uzaklaştırmak için fotoğrafın üzerine boya|Male auf das Foto, um Teile näher zu holen oder wegzuschieben|Pinta sobre la foto para acercar o alejar partes|Peins sur la photo pour rapprocher ou éloigner des zones|Dipingi sulla foto per avvicinare o allontanare le parti|Pinte na foto para aproximar ou afastar partes|Рисуйте по фото, чтобы приблизить или отдалить части|ارسم على الصورة لتقريب الأجزاء أو إبعادها|हिस्सों को पास या दूर करने के लिए फ़ोटो पर पेंट करें|Lukis di foto untuk mendekatkan atau menjauhkan bagian|写真をなぞって手前・奥を調整します|사진 위를 칠해 가깝게 또는 멀게 만드세요|在照片上涂抹，让局部更近或更远
brush_near|Closer|Yakın|Näher|Más cerca|Plus près|Più vicino|Mais perto|Ближе|أقرب|पास|Lebih dekat|手前へ|가깝게|拉近
brush_far|Farther|Uzak|Weiter weg|Más lejos|Plus loin|Più lontano|Mais longe|Дальше|أبعد|दूर|Lebih jauh|奥へ|멀게|推远
brush_smooth|Smooth|Yumuşat|Glätten|Suavizar|Lisser|Ammorbidisci|Suavizar|Сгладить|تنعيم|स्मूद|Haluskan|なめらか|부드럽게|平滑
brush_size|Brush size|Fırça boyutu|Pinselgröße|Tamaño del pincel|Taille du pinceau|Dimensione pennello|Tamanho do pincel|Размер кисти|حجم الفرشاة|ब्रश का आकार|Ukuran kuas|ブラシサイズ|브러시 크기|画笔大小
undo|Undo|Geri al|Rückgängig|Deshacer|Annuler|Annulla|Desfazer|Отменить|تراجع|पूर्ववत करें|Urungkan|元に戻す|실행 취소|撤销
reset_depth|Reset depth|Derinliği sıfırla|Tiefe zurücksetzen|Restablecer profundidad|Réinitialiser la profondeur|Ripristina profondità|Redefinir profundidade|Сбросить глубину|إعادة ضبط العمق|गहराई रीसेट करें|Atur ulang kedalaman|奥行きをリセット|깊이 초기화|重置景深
show_depth|Show depth|Derinliği göster|Tiefe zeigen|Mostrar profundidad|Afficher la profondeur|Mostra profondità|Mostrar profundidade|Показать глубину|إظهار العمق|गहराई दिखाएँ|Tampilkan kedalaman|奥行きを表示|깊이 보기|显示景深
preview_hint|Tilt your phone or drag to preview|Önizlemek için telefonu eğ ya da sürükle|Neige das Handy oder ziehe für die Vorschau|Inclina el móvil o arrastra para previsualizar|Incline ton téléphone ou glisse pour prévisualiser|Inclina il telefono o trascina per l'anteprima|Incline o celular ou arraste para ver|Наклоните телефон или проведите пальцем|أمِل الهاتف أو اسحب للمعاينة|प्रीव्यू के लिए फ़ोन झुकाएँ या खींचें|Miringkan ponsel atau geser untuk pratinjau|スマホを傾けるかドラッグしてプレビュー|폰을 기울이거나 드래그해 미리 보세요|倾斜手机或拖动以预览
set_wallpaper|Set wallpaper|Duvar kâğıdı yap|Als Hintergrund festlegen|Poner como fondo|Définir comme fond d'écran|Imposta sfondo|Definir papel de parede|Установить обои|تعيين كخلفية|वॉलपेपर लगाएँ|Pasang wallpaper|壁紙に設定|배경화면 설정|设为壁纸
applied|Wallpaper updated ✨|Duvar kâğıdı güncellendi ✨|Hintergrund aktualisiert ✨|Fondo actualizado ✨|Fond d'écran mis à jour ✨|Sfondo aggiornato ✨|Papel de parede atualizado ✨|Обои обновлены ✨|تم تحديث الخلفية ✨|वॉलपेपर अपडेट हो गया ✨|Wallpaper diperbarui ✨|壁紙を更新しました ✨|배경화면이 바뀌었어요 ✨|壁纸已更新 ✨
finish_in_system|Tap “Set wallpaper” on the next screen to finish|Bitirmek için sonraki ekranda “Duvar kâğıdı olarak ayarla”ya dokun|Tippe auf dem nächsten Bildschirm auf „Hintergrund festlegen“|Toca «Establecer fondo» en la siguiente pantalla|Touche « Définir le fond d'écran » sur l'écran suivant|Tocca «Imposta sfondo» nella schermata successiva|Toque em “Definir plano de fundo” na próxima tela|Нажмите «Установить обои» на следующем экране|اضغط «تعيين الخلفية» في الشاشة التالية للإنهاء|पूरा करने के लिए अगली स्क्रीन पर “वॉलपेपर सेट करें” पर टैप करें|Ketuk “Setel wallpaper” di layar berikutnya|次の画面で「壁紙に設定」をタップしてください|다음 화면에서 ‘배경화면 설정’을 눌러 완료하세요|在下一屏点按“设置壁纸”即可完成
delete|Delete|Sil|Löschen|Eliminar|Supprimer|Elimina|Excluir|Удалить|حذف|हटाएँ|Hapus|削除|삭제|删除
delete_q|Delete this wallpaper?|Bu duvar kâğıdı silinsin mi?|Diesen Hintergrund löschen?|¿Eliminar este fondo?|Supprimer ce fond d'écran ?|Eliminare questo sfondo?|Excluir este papel de parede?|Удалить эти обои?|حذف هذه الخلفية؟|यह वॉलपेपर हटाएँ?|Hapus wallpaper ini?|この壁紙を削除しますか？|이 배경화면을 삭제할까요?|删除这张壁纸？
cancel|Cancel|İptal|Abbrechen|Cancelar|Annuler|Annulla|Cancelar|Отмена|إلغاء|रद्द करें|Batal|キャンセル|취소|取消
premium_preview|%1$s is a premium look – preview only|%1$s premium bir görünüm – sadece önizleme|%1$s ist Premium – nur Vorschau|%1$s es premium: solo vista previa|%1$s est premium – aperçu seulement|%1$s è premium: solo anteprima|%1$s é premium – só prévia|%1$s — премиум, только просмотр|%1$s مميز – معاينة فقط|%1$s प्रीमियम है – केवल प्रीव्यू|%1$s premium – hanya pratinjau|%1$sはプレミアム（プレビューのみ）|%1$s 프리미엄 – 미리보기만|%1$s 为高级效果，仅可预览
unlock|Unlock|Kilidi aç|Freischalten|Desbloquear|Débloquer|Sblocca|Desbloquear|Открыть|فتح|अनलॉक|Buka|解除|잠금 해제|解锁
locked_title|Unlock %1$s|%1$s kilidini aç|%1$s freischalten|Desbloquear %1$s|Débloquer %1$s|Sblocca %1$s|Desbloquear %1$s|Открыть «%1$s»|فتح %1$s|%1$s अनलॉक करें|Buka %1$s|%1$sを解除|%1$s 잠금 해제|解锁%1$s
locked_body|Watch one short video to keep it forever, or get Pro for everything.|Sonsuza dek kullanmak için kısa bir video izle ya da her şey için Pro'yu al.|Sieh dir ein kurzes Video an und behalte es für immer – oder hol dir Pro für alles.|Mira un vídeo corto para tenerlo para siempre o hazte Pro para todo.|Regarde une courte vidéo pour le garder pour toujours, ou passe Pro pour tout.|Guarda un breve video per tenerlo per sempre, oppure passa a Pro per tutto.|Assista a um vídeo curto para mantê-lo para sempre ou assine o Pro para tudo.|Посмотрите короткое видео — и оно ваше навсегда, или купите Pro для всего.|شاهد فيديو قصيرًا لتحتفظ به للأبد، أو احصل على Pro لكل شيء.|इसे हमेशा के लिए पाने को एक छोटा वीडियो देखें, या सब कुछ के लिए Pro लें।|Tonton satu video singkat untuk memilikinya selamanya, atau ambil Pro untuk semuanya.|短い動画を1本見ればずっと使えます。Proならすべて使い放題。|짧은 영상 하나로 영구 소장하거나, Pro로 모두 이용하세요.|观看一段短视频即可永久解锁，或升级 Pro 解锁全部。
watch_ad|Watch a video – unlock forever|Video izle – sonsuza dek aç|Video ansehen – für immer freischalten|Ver vídeo: desbloquear para siempre|Voir une vidéo – débloquer à vie|Guarda un video – sblocca per sempre|Ver vídeo – desbloquear para sempre|Смотреть видео — навсегда|شاهد فيديو – افتح للأبد|वीडियो देखें – हमेशा के लिए अनलॉक|Tonton video – buka selamanya|動画を見て永久解除|영상 보고 영구 해제|看视频永久解锁
ad_loading|Video is loading…|Video yükleniyor…|Video wird geladen…|Cargando vídeo…|Chargement de la vidéo…|Caricamento video…|Carregando vídeo…|Видео загружается…|جارٍ تحميل الفيديو…|वीडियो लोड हो रहा है…|Memuat video…|動画を読み込み中…|영상 불러오는 중…|视频加载中…
get_pro|Get Deepix Pro|Deepix Pro'yu al|Deepix Pro holen|Obtener Deepix Pro|Obtenir Deepix Pro|Ottieni Deepix Pro|Obter Deepix Pro|Получить Deepix Pro|احصل على Deepix Pro|Deepix Pro पाएँ|Dapatkan Deepix Pro|Deepix Proを入手|Deepix Pro 받기|获取 Deepix Pro
unlocked_toast|%1$s unlocked!|%1$s açıldı!|%1$s freigeschaltet!|¡%1$s desbloqueado!|%1$s débloqué !|%1$s sbloccato!|%1$s desbloqueado!|«%1$s» открыт!|تم فتح %1$s!|%1$s अनलॉक हो गया!|%1$s terbuka!|%1$sを解除しました！|%1$s 잠금 해제!|已解锁%1$s！
ad_unavailable|No video available right now. Try again soon.|Şu an video yok. Birazdan tekrar dene.|Gerade kein Video verfügbar. Versuche es gleich noch einmal.|No hay vídeo disponible. Inténtalo pronto.|Aucune vidéo disponible. Réessaie bientôt.|Nessun video disponibile. Riprova tra poco.|Nenhum vídeo disponível. Tente em breve.|Видео сейчас недоступно. Попробуйте позже.|لا يوجد فيديو حاليًا. حاول قريبًا.|अभी कोई वीडियो नहीं। जल्द फिर कोशिश करें।|Video belum tersedia. Coba lagi nanti.|現在動画はありません。少し後でお試しください。|지금은 영상이 없어요. 잠시 후 다시 시도하세요.|暂无视频，请稍后再试。
store_unavailable|Store is not available right now|Mağaza şu an kullanılamıyor|Store gerade nicht verfügbar|La tienda no está disponible|Boutique indisponible|Store non disponibile|Loja indisponível no momento|Магазин сейчас недоступен|المتجر غير متاح حاليًا|स्टोर अभी उपलब्ध नहीं|Toko tidak tersedia saat ini|ストアは現在利用できません|지금은 스토어를 사용할 수 없어요|商店暂时不可用
pro_f1|Turns off all ads|Tüm reklamları kapatır|Schaltet alle Werbung ab|Quita todos los anuncios|Supprime toutes les pubs|Rimuove tutte le pubblicità|Remove todos os anúncios|Отключает всю рекламу|يوقف كل الإعلانات|सभी विज्ञापन बंद|Mematikan semua iklan|すべての広告をオフ|모든 광고 제거|关闭所有广告
pro_f2|Every effect and filter|Tüm efektler ve filtreler|Alle Effekte und Filter|Todos los efectos y filtros|Tous les effets et filtres|Tutti gli effetti e i filtri|Todos os efeitos e filtros|Все эффекты и фильтры|كل التأثيرات والفلاتر|सभी इफ़ेक्ट और फ़िल्टर|Semua efek dan filter|すべてのエフェクトとフィルター|모든 효과와 필터|全部特效与滤镜
pro_f3|Auto-change playlist|Otomatik değişen liste|Automatischer Wechsel|Cambio automático|Changement automatique|Cambio automatico|Troca automática|Автосмена обоев|تغيير تلقائي|ऑटो-चेंज प्लेलिस्ट|Ganti otomatis|自動切り替え|자동 변경|自动轮换
pro_f4|Silky 60 fps wallpaper|Akıcı 60 fps duvar kâğıdı|Butterweiche 60 fps|Fondo fluido a 60 fps|Fond fluide à 60 i/s|Sfondo fluido a 60 fps|Papel de parede fluido a 60 fps|Плавные 60 к/с|خلفية سلسة 60 إطارًا|बेहद स्मूद 60 fps|Wallpaper mulus 60 fps|なめらか60fps|부드러운 60fps|丝滑 60 帧
pro_f5|Support an indie developer|Bağımsız bir geliştiriciyi destekle|Unterstütze einen Indie-Entwickler|Apoya a un desarrollador indie|Soutiens un développeur indépendant|Sostieni uno sviluppatore indipendente|Apoie um desenvolvedor independente|Поддержите инди-разработчика|ادعم مطورًا مستقلًا|एक इंडी डेवलपर का साथ दें|Dukung developer indie|個人開発者を応援|인디 개발자 응원|支持独立开发者
pro_buy|Buy once · %1$s|1 kerelik satın al · %1$s|Einmal kaufen · %1$s|Compra única · %1$s|Achat unique · %1$s|Acquisto unico · %1$s|Compra única · %1$s|Купить один раз · %1$s|شراء لمرة واحدة · %1$s|एक बार ख़रीदें · %1$s|Beli sekali · %1$s|買い切り · %1$s|한 번만 구매 · %1$s|一次购买 · %1$s
pro_buy_noprice|Buy once, no ads|1 kerelik satın al, reklamları kapat|Einmal kaufen, keine Werbung|Compra única, sin anuncios|Achat unique, sans pub|Acquisto unico, niente pubblicità|Compra única, sem anúncios|Купить один раз, без рекламы|شراء لمرة واحدة، بلا إعلانات|एक बार ख़रीदें, विज्ञापन नहीं|Beli sekali, tanpa iklan|買い切りで広告なし|한 번 구매로 광고 없음|一次购买，无广告
pro_lifetime|One payment · no subscription · yours forever|Tek ödeme · abonelik yok · sonsuza dek senin|Eine Zahlung · kein Abo · für immer deins|Un solo pago · sin suscripción · tuyo para siempre|Un seul paiement · sans abonnement · à toi pour toujours|Un solo pagamento · nessun abbonamento · tuo per sempre|Um só pagamento · sem assinatura · seu para sempre|Один платёж · без подписки · навсегда|دفعة واحدة · بلا اشتراك · لك للأبد|एक भुगतान · कोई सदस्यता नहीं · हमेशा आपका|Sekali bayar · tanpa langganan · milikmu selamanya|一度の支払い · 定期購入なし · ずっと使えます|한 번 결제 · 구독 없음 · 평생 이용|一次付款 · 无订阅 · 永久使用
pro_owned|You're Pro. Thank you! 💜|Artık Pro'sun. Teşekkürler! 💜|Du bist Pro. Danke! 💜|Eres Pro. ¡Gracias! 💜|Tu es Pro. Merci ! 💜|Sei Pro. Grazie! 💜|Você é Pro. Obrigado! 💜|Вы Pro. Спасибо! 💜|أنت Pro. شكرًا! 💜|आप Pro हैं। धन्यवाद! 💜|Kamu Pro. Terima kasih! 💜|Proになりました。ありがとう！💜|Pro 회원이에요. 고마워요! 💜|你已是 Pro，谢谢！💜
restore|Restore purchases|Satın alımları geri yükle|Käufe wiederherstellen|Restaurar compras|Restaurer les achats|Ripristina acquisti|Restaurar compras|Восстановить покупки|استعادة المشتريات|ख़रीदारी बहाल करें|Pulihkan pembelian|購入を復元|구매 복원|恢复购买
not_now|Not now|Şimdi değil|Nicht jetzt|Ahora no|Pas maintenant|Non ora|Agora não|Не сейчас|ليس الآن|अभी नहीं|Nanti saja|今はしない|나중에|以后再说
s_motion|Motion|Hareket|Bewegung|Movimiento|Mouvement|Movimento|Movimento|Движение|الحركة|मोशन|Gerakan|モーション|움직임|动态
s_sensitivity|Tilt sensitivity|Eğim hassasiyeti|Neigungsempfindlichkeit|Sensibilidad de inclinación|Sensibilité à l'inclinaison|Sensibilità inclinazione|Sensibilidade da inclinação|Чувствительность наклона|حساسية الإمالة|झुकाव संवेदनशीलता|Sensitivitas miring|傾きの感度|기울기 감도|倾斜灵敏度
s_invert_x|Invert left / right|Sol / sağı ters çevir|Links / rechts umkehren|Invertir izquierda / derecha|Inverser gauche / droite|Inverti sinistra / destra|Inverter esquerda / direita|Инвертировать влево / вправо|عكس اليسار / اليمين|बाएँ / दाएँ उलटें|Balik kiri / kanan|左右を反転|좌우 반전|左右反转
s_invert_y|Invert up / down|Yukarı / aşağıyı ters çevir|Oben / unten umkehren|Invertir arriba / abajo|Inverser haut / bas|Inverti su / giù|Inverter cima / baixo|Инвертировать вверх / вниз|عكس الأعلى / الأسفل|ऊपर / नीचे उलटें|Balik atas / bawah|上下を反転|상하 반전|上下反转
s_wallpaper|Wallpaper|Duvar kâğıdı|Hintergrund|Fondo|Fond d'écran|Sfondo|Papel de parede|Обои|الخلفية|वॉलपेपर|Wallpaper|壁紙|배경화면|壁纸
s_unlock|3D zoom when unlocking|Kilit açılınca 3D yakınlaşma|3D-Zoom beim Entsperren|Zoom 3D al desbloquear|Zoom 3D au déverrouillage|Zoom 3D allo sblocco|Zoom 3D ao desbloquear|3D-приближение при разблокировке|تكبير ثلاثي عند فتح القفل|अनलॉक पर 3D ज़ूम|Zoom 3D saat membuka kunci|ロック解除時に3Dズーム|잠금 해제 시 3D 줌|解锁时 3D 缩放
s_scroll|Move with home screens|Ana ekranlarla birlikte kay|Mit Startbildschirmen bewegen|Mover con las pantallas de inicio|Suivre les écrans d'accueil|Muovi con le schermate Home|Mover com as telas iniciais|Двигаться с рабочими столами|التحرك مع الشاشات الرئيسية|होम स्क्रीन के साथ हिलें|Bergerak dengan layar utama|ホーム画面と連動|홈 화면과 함께 이동|随主屏幕滑动
s_doubletap|Double-tap for next wallpaper|Sonraki için çift dokun|Doppeltippen für nächsten Hintergrund|Doble toque para el siguiente fondo|Double appui pour le fond suivant|Doppio tocco per lo sfondo successivo|Toque duplo para o próximo|Двойное касание — следующие обои|انقر مرتين للخلفية التالية|अगले वॉलपेपर के लिए डबल-टैप|Ketuk dua kali untuk berikutnya|ダブルタップで次の壁紙|두 번 탭하면 다음 배경|双击切换下一张
s_battery|Battery saver|Pil tasarrufu|Akkusparmodus|Ahorro de batería|Économie de batterie|Risparmio batteria|Economia de bateria|Экономия батареи|توفير البطارية|बैटरी सेवर|Hemat baterai|バッテリーセーバー|배터리 절약|省电
s_battery_d|Lower frame rate in power-saving mode|Güç tasarrufu modunda kare hızını düşürür|Niedrigere Bildrate im Energiesparmodus|Menos fotogramas en modo ahorro|Moins d'images/s en mode économie|Meno fotogrammi in risparmio energetico|Menos quadros no modo de economia|Меньше кадров в режиме энергосбережения|معدل إطارات أقل في وضع التوفير|पावर-सेविंग मोड में कम फ़्रेम रेट|Frame rate lebih rendah saat hemat daya|省電力モードでフレームレートを下げます|절전 모드에서 프레임 낮춤|省电模式下降低帧率
s_fps60|60 fps (Pro)|60 fps (Pro)|60 fps (Pro)|60 fps (Pro)|60 i/s (Pro)|60 fps (Pro)|60 fps (Pro)|60 к/с (Pro)|60 إطارًا (Pro)|60 fps (Pro)|60 fps (Pro)|60fps（Pro）|60fps (Pro)|60 帧（Pro）
s_playlist|Auto-change wallpaper (Pro)|Duvar kâğıdını otomatik değiştir (Pro)|Hintergrund automatisch wechseln (Pro)|Cambiar fondo automáticamente (Pro)|Changer de fond automatiquement (Pro)|Cambia sfondo automaticamente (Pro)|Trocar automaticamente (Pro)|Автосмена обоев (Pro)|تغيير الخلفية تلقائيًا (Pro)|वॉलपेपर अपने आप बदलें (Pro)|Ganti wallpaper otomatis (Pro)|壁紙を自動切り替え（Pro）|배경 자동 변경 (Pro)|自动更换壁纸（Pro）
pl_off|Off|Kapalı|Aus|No|Désactivé|Off|Desligado|Выкл.|إيقاف|बंद|Mati|オフ|끄기|关闭
pl_unlock|Every unlock|Her kilit açılışında|Bei jedem Entsperren|En cada desbloqueo|À chaque déverrouillage|A ogni sblocco|A cada desbloqueio|При каждой разблокировке|عند كل فتح|हर अनलॉक पर|Setiap buka kunci|ロック解除ごと|잠금 해제마다|每次解锁
pl_1h|Every hour|Her saat|Stündlich|Cada hora|Toutes les heures|Ogni ora|A cada hora|Каждый час|كل ساعة|हर घंटे|Setiap jam|1時間ごと|매시간|每小时
pl_6h|Every 6 hours|6 saatte bir|Alle 6 Stunden|Cada 6 horas|Toutes les 6 heures|Ogni 6 ore|A cada 6 horas|Каждые 6 часов|كل 6 ساعات|हर 6 घंटे|Setiap 6 jam|6時間ごと|6시간마다|每 6 小时
pl_24h|Every day|Her gün|Täglich|Cada día|Chaque jour|Ogni giorno|Todo dia|Каждый день|كل يوم|हर दिन|Setiap hari|毎日|매일|每天
s_language|Language|Dil|Sprache|Idioma|Langue|Lingua|Idioma|Язык|اللغة|भाषा|Bahasa|言語|언어|语言
lang_system|System default|Sistem varsayılanı|Systemstandard|Predeterminado del sistema|Langue du système|Predefinita di sistema|Padrão do sistema|Как в системе|افتراضي النظام|सिस्टम डिफ़ॉल्ट|Default sistem|システムの既定|시스템 기본값|跟随系统
s_about|About|Hakkında|Über|Acerca de|À propos|Info|Sobre|О приложении|حول|परिचय|Tentang|情報|정보|关于
s_privacy_options|Privacy options|Gizlilik seçenekleri|Datenschutzoptionen|Opciones de privacidad|Options de confidentialité|Opzioni privacy|Opções de privacidade|Параметры конфиденциальности|خيارات الخصوصية|गोपनीयता विकल्प|Opsi privasi|プライバシー設定|개인정보 옵션|隐私选项
s_privacy_policy|Privacy policy|Gizlilik politikası|Datenschutzerklärung|Política de privacidad|Politique de confidentialité|Informativa sulla privacy|Política de privacidade|Политика конфиденциальности|سياسة الخصوصية|गोपनीयता नीति|Kebijakan privasi|プライバシーポリシー|개인정보처리방침|隐私政策
s_rate|Rate Deepix|Deepix'i değerlendir|Deepix bewerten|Valorar Deepix|Noter Deepix|Valuta Deepix|Avaliar o Deepix|Оценить Deepix|قيّم Deepix|Deepix को रेट करें|Beri nilai Deepix|Deepixを評価|Deepix 평가하기|为 Deepix 评分
s_version|Version %1$s|Sürüm %1$s|Version %1$s|Versión %1$s|Version %1$s|Versione %1$s|Versão %1$s|Версия %1$s|الإصدار %1$s|संस्करण %1$s|Versi %1$s|バージョン %1$s|버전 %1$s|版本 %1$s
no_gyro|No motion sensor found – gentle drift keeps your wallpaper alive.|Hareket sensörü bulunamadı – hafif süzülme duvar kâğıdını canlı tutar.|Kein Bewegungssensor – sanftes Schweben hält den Hintergrund lebendig.|Sin sensor de movimiento: la deriva suave mantiene vivo el fondo.|Aucun capteur de mouvement – la dérive douce garde le fond vivant.|Nessun sensore di movimento: la deriva dolce mantiene vivo lo sfondo.|Sem sensor de movimento – a deriva suave mantém o papel de parede vivo.|Датчик движения не найден — плавный дрейф оживит обои.|لا يوجد مستشعر حركة – الانجراف اللطيف يبقي خلفيتك حية.|मोशन सेंसर नहीं मिला – हल्की हलचल वॉलपेपर को जीवंत रखेगी।|Sensor gerak tidak ada – gerakan lembut membuat wallpaper tetap hidup.|モーションセンサーがありません。ふんわり動きで壁紙が動きます。|모션 센서가 없어요. 부드러운 흔들림이 배경을 살려 줘요.|未检测到运动传感器，轻柔漂移会让壁纸保持动感。
"""


def esc(s):
    s = s.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    s = s.replace("'", "\\'").replace('"', '\\"')
    if s.startswith('@') or s.startswith('?'):
        s = '\\' + s
    return s


def main():
    rows = [l for l in DATA.strip().split('\n') if l.strip()]
    table = {lang: [] for lang in LANGS}
    for r in rows:
        parts = r.split('|')
        assert len(parts) == len(LANGS) + 1, (parts[0], len(parts))
        key = parts[0]
        for i, lang in enumerate(LANGS):
            table[lang].append((key, parts[i + 1]))
    for lang in LANGS:
        folder = 'values' if lang == 'en' else 'values-' + lang
        os.makedirs(os.path.join(ROOT, folder), exist_ok=True)
        out = ['<?xml version="1.0" encoding="utf-8"?>', '<resources>']
        if lang == 'en':
            out.append('    <string name="app_name" translatable="false">Deepix</string>')
        for key, val in table[lang]:
            out.append('    <string name="%s">%s</string>' % (key, esc(val)))
        out.append('</resources>')
        with open(os.path.join(ROOT, folder, 'strings.xml'), 'w', encoding='utf-8') as f:
            f.write('\n'.join(out) + '\n')
    print('wrote', len(rows), 'strings x', len(LANGS), 'languages')


if __name__ == '__main__':
    main()
