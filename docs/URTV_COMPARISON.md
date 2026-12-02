# مرجع مقارنة منهجية UrTV لمشروع Palestine TV Launcher
- حذف TrustAllManager تماماً والاعتماد على اتصال HttpsURLConnection القياسي النظيف مع USER_AGENT = "urtv/2 (Android TV)".
- بوابة NetGate للتحكم في الجلب: الطقس 30 دقيقة جلب / 3 ساعات عرض، الصلاة مرة يومياً مع الحساب الفلكي المحلي دائماً، والأسواق 48 ساعة من ملفات markets.json و fx.json في فرع data-markets مع ثوابت العملات المربوطة (FX_PEGS).
- القرآن والإذاعات: الاعتماد على ملفات محلية في assets/quran/stations.json لقائمة الإذاعات والسور، وحفظ السور المفتوحة في SharedPreferences للأبد.
- المباريات: استخدام TheSportsDB (thesportsdb.com) بدلاً من ESPN.
- الموقع الجغرافي: مصدر واحد موحّد (LauncherPreferences) يقرأ cityLat, cityLon, TimeZone مرة واحدة عند بدء الجلسة.
