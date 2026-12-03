import os
import json

base_dir = "/app/src/main/assets/library/allah_names"
os.makedirs(base_dir, exist_ok=True)

names_data = [
    ("ar_rahman", "الرَّحْمَٰنُ", "Ar-Rahman", "I Gjithëmëshirshmi", "R-H-M (ر ح م)", "Mëshira e pakufishme hyjnore që përfshin të gjitha krijesat në tokë e qiell."),
    ("ar_rahim", "الرَّحِيمُ", "Ar-Rahim", "Mëshirëbërësi", "R-H-M (ر ح م)", "Mëshira e veçantë dhe e përhershme e Allahut e rezervuar për besimtarët."),
    ("al_malik", "الْمَلِكُ", "Al-Malik", "Mbreti Absolute", "M-L-K (م ل ك)", "Sundimtari dhe Sovrani i Vërtetë i gjithësisë cilit i përket pushteti i plotë."),
    ("al_quddus", "الْقُدُّوسُ", "Al-Quddus", "I Shenjti", "Q-D-S (ق د س)", "I Pastri nga çdo e metë, mangësi apo përngjasim me krijesat."),
    ("as_salam", "السَّلَامُ", "As-Salam", "Burimi i Paqes", "S-L-M (س ل م)", "Dhënësi i paqes, shëndetit dhe sigurisë shpirtërore e fizike."),
    ("al_mumin", "الْمُؤْمِنُ", "Al-Mu'min", "Siguruesi i Besimit e Garantuesi", "A-M-N (أ م ن)", "Garantuesi i sigurisë dhe Besuesi që vërteton promesat e Tij."),
    ("al_muhaymin", "الْمُهَيْمِنُ", "Al-Muhaymin", "Mbikëqyrësi e Mbrojtësi", "H-Y-M (ه ي م)", "Ruajtësi dhe mbikëqyrësi i dëshmuar mbi çdo gjë që ndodh."),
    ("al_aziz", "الْعَزِيزُ", "Al-Aziz", "I Plotfuqishmi e I Mposhturi", "A-Z-Z (ع ز ز)", "I Gjithëfuqishmi, i pamposhturi që zotëron krenarinë absolute."),
    ("al_jabbar", "الْجَبَّارُ", "Al-Jabbar", "Detyruesi e Riparuesi", "J-B-R (ج ب ر)", "Ai që riparon zemrat e thyer dhe zbaton vullnetin e Tij të pashmangshëm."),
    ("al_mutakabbir", "الْمُتَكَبِّرُ", "Al-Mutakabbir", "I Madhërishmi Suprem", "K-B-R (ك ب ر)", "I Lartësuari që posedon madhështinë e vërtetë supra gjithçkaje."),
    ("al_khaliq", "الخَالِقُ", "Al-Khaliq", "Krijuesi nga Asgjëja", "KH-L-Q (خ ل ق)", "Krijuesi i të gjitha gjërave nga mosekzistenca sipas masës së caktuar."),
    ("al_bari", "الْبَارِئُ", "Al-Bari'", "Filluesi i Krijimit", "B-R-A (ب ر أ)", "Ai që i jep jetë e ekzistencë krijesave pa asnjë model paraprak."),
    ("al_musawwir", "الْمُصَوِّرُ", "Al-Musawwir", "Formëdhënësi", "S-W-R (ص و ر)", "Dizajnuesi që i jep secilës krijesë pamjen dhe trajtën e vet unike."),
    ("al_ghaffar", "الْغَفَّارُ", "Al-Ghaffar", "Mëkatfalësi i Madh", "GH-F-R (غ ف ر)", "Gjithëfalësi që mbulon dhe fal mëkatet e robërve përsëri e përsëri."),
    ("al_qahhar", "الْقَهَّارُ", "Al-Qahhar", "Nënshtruesi i Gjithçkaje", "Q-H-R (ق ه ر)", "Ai që nënshtron të gjithë tiranët e krijesat nën pushtetin e Tij absolute."),
    ("al_wahhab", "الْوَهَّابُ", "Al-Wahhab", "Dhuruesi i Pakufishëm", "W-H-B (و هـ ب)", "Dhuruesi bujar që jep dhunti të pafundme pa kërkuar asgjë në këmbim."),
    ("ar_razzaq", "الرَّزَّاقُ", "Ar-Razzaq", "Furnizuesi", "R-Z-Q (ر ز ق)", "Furnizuesi universale që garanton rizkun për çdo krijesë të gjallë."),
    ("al_fattah", "الْفَتَّاحُ", "Al-Fattah", "Zgjidhësi e Çelësi i Fitores", "F-T-H (ف ت ح)", "Ai që hap dyert e mëshirës, zgjidhës i nyjeve dhe gjykatës i drejtë."),
    ("al_alim", "الْعَلِيمُ", "Al-Alim", "I Gjithëdijshmi", "A-L-M (ع ل م)", "Ai që di çdo gjë të dukshme e të fshehtë, të shkuar, të tashme e të ardhme."),
    ("al_qabid", "الْقَابِضُ", "Al-Qabid", "Shtrënguesi", "Q-B-D (ق ب ض)", "Ai që shtrëngon e kufizon furnizimin apo shpirtrat sipas urtësisë së Tij."),
    ("al_basit", "الْبَاسِطُ", "Al-Basit", "Zgjeruesi", "B-S-T (ب س ط)", "Ai që zgjeron furnizimin, zemrat dhe mëshirën për kë të dojë."),
    ("al_khafidh", "الْخَافِضُ", "Al-Khafidh", "Përulësi i të Këqijve", "KH-F-DH (خ ف ض)", "Ai që ul e përul mendjemëdhenjtë, mendjelartët dhe jobesimtarët."),
    ("ar_rafi", "الرَّافِعُ", "Ar-Rafi'", "Lartësuesi i Besimtarëve", "R-F-A (ر ف ع)", "Ai që ngre e lartëson besimtarët në shkallë e nder në dynja e Ahiret."),
    ("al_muizz", "الْمُعِزُّ", "Al-Mu'izz", "Nderdhënësi", "A-Z-Z (ع ز ز)", "Ai që i jep nder, autoritet dhe dinjitet atyre që i bindën Atij."),
    ("al_mudhill", "الْمُذِلُّ", "Al-Mudhill", "Përulësi i Tiranëve", "DH-L-L (ذ ل ل)", "Ai që i mbulon me poshtërim e turp ata që rebelohen kundër të vërtetës."),
    ("as_sami", "السَّمِيعُ", "As-Sami'", "Dëgjuesi i Gjithçkaje", "S-M-A (س م ع)", "Dëgjuesi absolut që dëgjon çdo lutje, pëshpëritje e zë në univers."),
    ("al_basir", "الْبَصِيرُ", "Al-Basir", "Shikuesi Absolute", "B-S-R (ب ص ر)", "Shikuesi që sheh çdo gjë, sado e vogël apo e fshehtë qoftë."),
    ("al_hakam", "الْحَكَمُ", "Al-Hakam", "Gjykatësi Suprem", "H-K-M (ح ك م)", "Gjykatësi përfundimtar vendimi i të cilit është drejtësi e pastër."),
    ("al_adl", "الْعَدْلُ", "Al-Adl", "I Drejti Absolute", "A-D-L (ع د ل)", "Drejtësia absolute që nuk i bën padrejtësi askujt as sa një grimcë."),
    ("al_latif", "اللَّطِيفُ", "Al-Latif", "I Imti e I Buti", "L-T-F (ل ط ف)", "Ai që u bën mirë robërve me rrugë të padukshme e të imta pilines."),
    ("al_khabir", "الْخَبِيرُ", "Al-Khabir", "Njoftuesi i të Fshehtave", "KH-B-R (خ ب ر)", "Ai që njeh sekretet më të thella dhe brendësinë e çdo çështjeje."),
    ("al_halim", "الْحَلِيمُ", "Al-Halim", "Përmbajtësi i Butë", "H-L-M (ح ل م)", "I Buti që nuk nxiton në ndëshkim duke i dhënë kohë robërve të pendohen."),
    ("al_adhim", "الْعَظِيمُ", "Al-Adhim", "I Madhërishmi", "A-DH-M (ع ظ م)", "I Madhërishmi supra çdo përfytyrim që zotëron lartësi absolute."),
    ("al_ghafur", "الْغَفُورُ", "Al-Ghafur", "Gjithëfalësi", "GH-F-R (غ ف ر)", "Falësi që fal pa masë mëkatet e atyre që kërkojnë ndihmën e Tij."),
    ("ash_shakur", "الشَّكُورُ", "Ash-Shakur", "Mirënjohësi Shpërblyes", "SH-K-R (ش ك ر)", "Ai që shpërblen me shumë mirësi edhe veprën më të vogël të mirë."),
    ("al_aliyy", "الْعَلِيُّ", "Al-Aliyy", "I Larti Suprem", "A-L-W (ع ل و)", "I Larti në qenie, cilësi dhe pushtet mbi të gjitha krijesat."),
    ("al_kabir", "الْكَبِيرُ", "Al-Kabir", "I Madhi pa Kufi", "K-B-R (ك ب ر)", "I Madhi madhështia e të cilit tejkalon çdo përmasë e mendje."),
    ("al_hafidh", "الْحَفِيظُ", "Al-Hafidh", "Ruajtësi", "H-F-DH (ح ف ظ)", "Ruajtësi i qiejve, tokës, punëve të robërve dhe urdhrave të Tij."),
    ("al_muqit", "الْمُقِيتُ", "Al-Muqit", "Ushqyesi e Mbajtësi", "Q-W-T (ق و ت)", "Ai që krijon dhe shpërndan ushqimin e fuqinë për trupin e shpirtin."),
    ("al_hasib", "الْحَسِيبُ", "Al-Hasib", "Llogaritësi e Mjaftuesi", "H-S-B (ح س ب)", "Llogaritësi preciz dhe Mjaftuesi i vetëm për të gjitha nevojat."),
    ("al_jalil", "الْجَلِيلُ", "Al-Jalil", "Fisniku i Madhërishëm", "J-L-L (ج ل ل)", "I Madhërishmi që zotëron vetitë e përsosmërisë dhe nderit të lartë."),
    ("al_karim", "الْكَرِيمُ", "Al-Karim", "Bujari i Pakufishëm", "K-R-M (ك ر م)", "Bujari që jep pa kursim pa u pakësuar pasuria e Tij kurrë."),
    ("ar_raqib", "الرَّقِيبُ", "Ar-Raqib", "Vëzhguesi", "R-Q-B (ر ق ب)", "Vëzhguesi vigjilent që nuk i shpëton asnjë lëvizje apo mendim."),
    ("al_mujib", "الْمُجِيبُ", "Al-Mujib", "Lutjepranuesi", "J-W-B (ج و ب)", "Ai që i përgjigjet lutjeve të të nevojtarëve kur e thërrasin Atë."),
    ("al_wasi", "الْوَاسِعُ", "Al-Wasi'", "Gjithëpërfshirësi", "W-S-A (و س ع)", "Ai që ka dije, mëshirë, furnizim e falje që përfshin çdo gjë."),
    ("al_hakim", "الْحَكِيمُ", "Al-Hakim", "I Urti Absolute", "H-K-M (ح ك م)", "I Urti që çdo vepër, dekret e ligj e vendos në vendin e vet të duhur."),
    ("al_wadud", "الْوَدُودُ", "Al-Wadud", "Dashuruesi i Mirë", "W-D-D (و د د)", "Ai që i do robërit e Tij besimtarë dhe bën që ata ta duan Atë."),
    ("al_majid", "الْمَجِيدُ", "Al-Majid", "I Lavdishmi", "M-J-D (م ج د)", "I Lavdishmi me bujari, fisnikëri dhe lartësi absolute."),
    ("al_baith", "الْبَاعِثُ", "Al-Ba'ith", "Ringjallësi", "B-A-TH (ب ع ث)", "Ai që do të ringjallë të gjithë njerëzit nga varrezat në Ditën e Gjykimit."),
    ("ash_shahid", "الشَّهِيدُ", "Ash-Shahid", "Dëshmitari", "SH-H-D (ش هـ د)", "Dëshmitari i pranishëm që sheh e dëshmon çdo ngjarje në univers."),
    ("al_haqq", "الْحَقُّ", "Al-Haqq", "E Vërteta Absolute", "H-Q-Q (ح ق ق)", "E Vërteta e vetme e pashmangshme ekzistenca e të cilit është absolute."),
    ("al_wakil", "الْوَكِيلُ", "Al-Wakil", "Zotëruesi i Besuar", "W-K-L (و ك ل)", "Ai që u mjafton atyre që i mbështeten dhe ruan çdo çështje."),
    ("al_qawiyy", "الْقَوِيُّ", "Al-Qawiyy", "I Forti pa Kufi", "Q-W-Y (ق و ي)", "I Forti zotërimi i të cilit nuk dobësohet kurrë."),
    ("al_matin", "الْمَتِينُ", "Al-Matin", "I Qëndrueshmi", "M-T-N (م ت ن)", "I Qëndrueshmi që zotëron fuqi të palëkundur pa mundim."),
    ("al_waliyy", "الْوَلِيُّ", "Al-Waliyy", "Mbrojtësi e Ndihmësi", "W-L-Y (و ل ي)", "Mbrojtësi dhe ndihmësi i afërt i besimtarëve."),
    ("al_hamid", "الْحَمِيدُ", "Al-Hamid", "I Falënderuari", "H-M-D (ح م د)", "I Vetmi që meritton falënderimin dhe lavdërimin absolut."),
    ("al_muhsi", "الْمُحْصِي", "Al-Muhsi", "Numëruesi Preciz", "H-S-Y (ح ص ي)", "Ai që llogarit dhe di numrin e saktë të çdo gjëje në krijim."),
    ("al_mubdi", "الْمُبْدِئُ", "Al-Mubdi'", "Nisi i Krijimit", "B-D-A (ب د أ)", "Ai që filloi krijimin pa asnjë shembull të mëparshëm."),
    ("al_muid", "الْمُعِيدُ", "Al-Mu'id", "Rikthyesi", "A-W-D (ع و د)", "Ai që e rikthen krijimin në jetë pasi të jetë shkatërruar."),
    ("al_muhyi", "الْمُحْيِي", "Al-Muhyi", "Jetëdhënësi", "H-Y-Y (ح ي ي)", "Ai që i jep jetë trupave, shpirtrave dhe tokës së tharë."),
    ("al_mumit", "الْمُمِيتُ", "Al-Mumit", "Vdekjedhënësi", "M-W-T (م و ت)", "Ai që përcakton vdekjen për çdo krijesë me kohë të caktuar."),
    ("al_hayy", "الْحَيُّ", "Al-Hayy", "I Gjalli i Përjetshëm", "H-Y-Y (ح ي ي)", "I Gjalli që ka jetë të përjetshme pa fillim e pa mbarim."),
    ("al_qayyum", "الْقَيُّومُ", "Al-Qayyum", "Vetëpunuesi e Mbajtësi", "Q-W-M (ق و م)", "Ai që mbështet e mban në prapaskenë gjithë ekzistencën."),
    ("al_wajid", "الْوَاجِدُ", "Al-Wajid", "Gjetësi", "W-J-D (و ج د)", "Ai që gjen e zotëron çdo gjë që dëshiron pa i munguar asgjë."),
    ("al_majid_2", "الْمَاجِدُ", "Al-Majid", "Nderdhënësi Fisnik", "M-J-D (م ج د)", "Fisniku që zotëron bujari e madhështi të pashembullt."),
    ("al_wahid", "الْوَاحِدُ", "Al-Wahid", "I Vetmi", "W-H-D (و ح د)", "I Vetmi tek i cili nuk ka asnjë partner apo të ngjashëm."),
    ("al_ahad", "الْأَحَدُ", "Al-Ahad", "I Njëjti i Përsosur", "A-H-D (أ ح د)", "Teku i përsosur që është i papjesëtueshëm dhe unikal."),
    ("as_samad", "الصَّمَدُ", "As-Samad", "I Tarquari për Çdo Gjë", "S-M-D (ص م د)", "Strumbullari tek i cili drejtohet çdo krijesë për nevojat e veta."),
    ("al_qadir", "الْقَادِرُ", "Al-Qadir", "I Zoti e I Fuqishmi", "Q-D-R (ق د ر)", "Ai që ka fuqi të plotë për të bërë çfarë do të dëshirojë."),
    ("al_muqtadir", "الْمُقْتَدِرُ", "Al-Muqtadir", "I Plotfuqishmi Ekzekutues", "Q-D-R (ق د ر)", "I Fuqishmi ekzekutues vullneti i të cilit zbatohet pa pengesë."),
    ("al_muqaddim", "الْمُقَدِّمُ", "Al-Muqaddim", "Paraqitësi", "Q-D-M (ق د م)", "Ai që çon përpara kë të dojë sipas urtësisë së Tij."),
    ("al_muakhkhir", "الْمُؤَخِّرُ", "Al-Mu'akhkhir", "Prapambetësi", "A-KH-R (أ خ ر)", "Ai që lë prapa apo shtyn gjërat e njerëzit sipas caktimit."),
    ("al_awwal", "الْأَوَّلُ", "Al-Awwal", "I Pari pa Fillim", "A-W-L (أ و ل)", "I Pari para të cilit nuk kishte asgjë."),
    ("al_akhir", "الْآخِرُ", "Al-Akhir", "I Fundit pa Mbarim", "A-KH-R (أ خ ر)", "I Fundit pas të cilit nuk do të mbetet asgjë."),
    ("az_zahir", "الظَّاهِرُ", "Az-Zahir", "I Dukshmi me Shenja", "ZH-H-R (ظ هـ ر)", "I Dukshmi me provat e shenjat e manifestuara në gjithësi."),
    ("al_batin", "الْبَاطِنُ", "Al-Batin", "I Fshehti nga Sytë", "B-T-N (ب ط ن)", "I Fshehti që nuk mund të kapet me sytë e krijesave."),
    ("al_wali", "الْوَالِي", "Al-Wali", "Udhëheqësi Sovran", "W-L-Y (و ل ي)", "Zotëruesi dhe guvernatori i të gjitha çështjeve."),
    ("al_mutaali", "الْمُتَعَالِي", "Al-Muta'ali", "I Lartësuari Suprem", "A-L-W (ع ل و)", "I Lartësuari që tejkalon çdo cilësi apo të metë të krijesave."),
    ("al_barr", "الْبَرُّ", "Al-Barr", "Mirëbërësi i Butë", "B-R-R (ب ر ر)", "Mirëbërësi bujar që u bën mirë të gjithëve pa masë."),
    ("at_tawwab", "التَّوَّابُ", "At-Tawwab", "Pendimpranuesi", "T-W-B (ت و ب)", "Ai që pranon pendimin e robërve sa herë që ata kthehen te Ai."),
    ("al_muntaqim", "الْمُنْتَقِمُ", "Al-Muntaqim", "Ndëshkuesi i Drejtë", "N-Q-M (ن ق م)", "Ndëshkuesi i drejtë i krimit e tiransisë të papendueshme."),
    ("al_afuww", "الْعَفُوُّ", "Al-Afuww", "Fshirësi i Mëkateve", "A-F-W (ع ف و)", "Ai që i fshin mëkatet tërësisht sikur të mos kishin ekzistuar kurrë."),
    ("ar_rauf", "الرَّؤُوفُ", "Ar-Ra'uf", "I Dhembshuri i Butë", "R-A-F (ر أ ف)", "I Dhembshuri me mëshirë të imët e të thellë ndaj robërve."),
    ("malik_al_mulk", "مَالِكُ الْمُلْكِ", "Malik al-Mulk", "Zotëruesi i Sovranitetit", "M-L-K (م ل ك)", "Zotëruesi i të gjithë mbretërisë e pushtetit në univers."),
    ("dhul_jalali_wal_ikram", "ذُو الْجَلَالِ وَالْإِكْرَامِ", "Dhul-Jalali wal-Ikram", "Zotëruesi i Madhështisë e Nderit", "J-L-L / K-R-M", "Zotëruesi i gjithë madhështisë, nderit dhe bujarisë hyjnore."),
    ("al_muqsit", "الْمُقْسِطُ", "Al-Muqsit", "Drejtësibërësi Përsosur", "Q-S-T (ق س ط)", "Ai që vendos barazinë dhe nxjerr të drejtën e të dëmtuarit."),
    ("al_jami", "الْجَامِعُ", "Al-Jami'", "Grumbulluesi", "J-M-A (ج م ع)", "Ai që mbledh njerëzit në Ditën e Gjykimit dhe të gjitha vetitë e mira."),
    ("al_ghaniyy", "الْغَنِيُّ", "Al-Ghaniyy", "I Pasuri pa Nevojë", "GH-N-Y (غ ن ي)", "I Pasuri absolut që nuk ka nevojë për asnjë nga krijesat e Tij."),
    ("al_mughni", "الْمُغْنِي", "Al-Mughni", "Pasuruesi i Të Tjerëve", "GH-N-Y (غ ن ي)", "Ai që i pasuron robërit me furnizim material e shpirtëror."),
    ("al_mani", "الْمَانِعُ", "Al-Mani'", "Penguesi i Dëmit", "M-N-A (م ن ع)", "Ai që pengon të keqen e dëmin sipas urtësisë së Tij."),
    ("ad_darr", "الضَّارُّ", "Ad-Darr", "Dëmdhënësi sipas Urtësisë", "DH-R-R (ض ر ر)", "Ai në duart e të cilit është dëmi dhe sprova sipas urtësisë."),
    ("an_nafi", "النَّافِعُ", "An-Nafi'", "Dobi-dhënësi", "N-F-A (ن ف ع)", "Ai që lëshon dobinë dhe të mirën për kë të dojë."),
    ("an_nur", "النُّورُ", "An-Nur", "Drita e Gjithësisë", "N-W-R (ن و ر)", "Drita që ndriçon qiejt, tokën e zemrat e besimtarëve."),
    ("al_hadi", "الْهَادِي", "Al-Hadi", "Udhëzuesi në Të Vërtetën", "H-D-Y (هـ د ي)", "Udhëzuesi i vetëm që drejton zemrat drejt rrugës së drejtë."),
    ("al_badi", "الْبَدِيعُ", "Al-Badi'", "Krijuesi i Papërsëritshëm", "B-D-A (ب د ع)", "Krijuesi i mrekullueshëm pa asnjë model apo kopje të mëparshme."),
    ("al_baqi", "الْبَاقِي", "Al-Baqi", "I Përjetshmi", "B-Q-Y (ب ق ي)", "I Përjetshmi që mbetet kur çdo gjë tjetër të shkatërrohet."),
    ("al_warith", "الْوَارِثُ", "Al-Warith", "Trashëgimtari i Gjithçkaje", "W-R-TH (و ر ث)", "Trashëgimtari i vërtetë tek i cilit rikthehet e gjithë prona."),
    ("ar_rashid", "الرَّشِيدُ", "Ar-Rashid", "Drejtimdhënësi i Drejtë", "R-SH-D (ر ش د)", "Udhëzuesi i mençur udhëzimi i të cilit është përsosmëri."),
    ("as_sabur", "الصَّبُورُ", "As-Sabur", "I Durueshmi i Madh", "S-B-R (ص ب ر)", "I Durueshmi që nuk nxiton ndëshkimin duke manifestuar durim të lartë.")
]

for item in names_data:
    nid, arabic, translit, meaning, root_word, desc = item
    ndir = os.path.join(base_dir, nid)
    os.makedirs(ndir, exist_ok=True)
    
    metadata = {
        "id": nid,
        "title": f"{translit} ({meaning})",
        "category": "allah_names",
        "description": desc,
        "version": 1
    }
    with open(os.path.join(ndir, "metadata.json"), "w", encoding="utf-8") as f:
        json.dump(metadata, f, ensure_ascii=False, indent=2)
        
    article = {
        "id": nid,
        "arabic": arabic,
        "transliteration": translit,
        "title": f"{translit} ({meaning})",
        "meaning": meaning,
        "description": desc,
        "readingTime": 4,
        "rootWord": root_word,
        "benefits": [
            f"Njohja e emrit {translit} forcon besimin dhe afrimin te Allahu.",
            "Mbush shpirtin me qetësi, shpresë dhe durim në çdo sprovë.",
            "Nxit zbatimin e cilësive të mira njerëzore në jetën ditore."
        ],
        "reflection": [
            f"Besimtari duhet të meditojë mbi emrin {translit} dhe ta thërrasë Allahun me të në lutje.",
            "Tregoni mirësi, drejtësi dhe mëshirë ndaj familjes e shoqërisë si reflektim i besimit."
        ],
        "dailyDhikr": [
            f"Ya {translit.replace('Al-', '').replace('Ar-', '').replace('As-', '').replace('Ash-', '').replace('Az-', '').replace('At-', '').replace('Ad-', '').replace('An-', '')}, erhamna wa ahdina!",
            "Subhanallahi wa bihamdihi, Subhanallahil Adhim"
        ],
        "quran": [
            {
                "arabic": f"وَلِلَّهِ الْأَسْمَاءُ الْحُسْنَىٰ فَادْعُوهُ بِهَا",
                "translation": "Allahut i përkasin Emrat më të Bukur (Asma ul-Husna), ndaj luteni Atë me ta!",
                "surah": "Al-A'raf",
                "ayah": 180,
                "explanation": f"Urdhri kuranor për t'u lutur me Emrat e Bukur të Allahut duke përfshirë {translit}."
            }
        ],
        "hadith": [
            {
                "collection": "Sahih al-Bukhari",
                "book": "Kitab al-Da'awat",
                "number": "6410",
                "text": "Profeti ﷺ ka thënë: 'Allahu ka 99 emra, njëqind pa një. Kush i mëson, i kupton dhe jeton sipas tyre do të hyjë në Xhenet!'",
                "explanation": "Vlera e madhe e njohjes dhe meditimit mbi Asma ul-Husna.",
                "authenticity": "Sahih"
            }
        ],
        "mistakes": [
            f"Përngjasimi i cilësive të Allahut me cilësitë e krijesave apo mohimi i emrit {translit}."
        ],
        "summary": f"{translit} ({meaning}) është një nga Emrat më të Bukur të Allahut që tregon madhështinë dhe përsosmërinë hyjnore.",
        "references": ["Tafsir Ibn Kathir", "Sahih al-Bukhari", "Lisan al-Arab"]
    }
    with open(os.path.join(ndir, "article.json"), "w", encoding="utf-8") as f:
        json.dump(article, f, ensure_ascii=False, indent=2)

print(f"Successfully generated datasets for all {len(names_data)} names of Allah!")
