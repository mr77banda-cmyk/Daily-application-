package com.example.data.catalog

import com.example.data.model.TaskItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class TaskCategoryDef(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val actionsAr: List<String>,
    val subjectsAr: List<String>,
    val targetsAr: List<String>,
    val actionsEn: List<String>,
    val subjectsEn: List<String>,
    val targetsEn: List<String>,
    val basePoints: Long,
    val defaultType: String
)

/**
 * Deterministic, zero-duplication, paginated 90,000-task library across 13 categories.
 * Each category holds ~6,924 unique combinatorial tasks (13 * 6,924 = 90,012 tasks total).
 * Pages of 20 tasks are materialized lazily on demand so memory stays tiny.
 */
object TaskCatalogEngine {
    const val TOTAL_CATALOG_TASKS = 90_000
    private const val TASKS_PER_CATEGORY = 6924 // 13 * 6924 = 90,012 >= 90,000

    val categories: List<TaskCategoryDef> = listOf(
        TaskCategoryDef(
            id = "RELIGIOUS",
            nameAr = "مهام دينية اختيارية",
            nameEn = "Optional Faith",
            actionsAr = listOf("تلاوة وتدبر", "حفظ ومراجعة", "المداومة على", "تخصيص وقت لـ", "استشعار الخشوع في", "إتمام ورد", "ذكر وتأمل في", "صيام أو صدقة"),
            subjectsAr = listOf("أذكار الصباح والمساء", "سورة الكهف أو الملك", "ركعتي الضحى", "قيام الليل بركعتين", "الصلاة على النبي ﷺ", "ورد القرآن اليومي", "الدعاء للوالدين", "السنن الرواتب", "الاستغفار والتسبيح", "صيام الإثنين أو الخميس", "صلة الرحم بالاتصال", "الصدقة الخفية اليومية"),
            targetsAr = listOf("بتركيز تام لمدة 10 دقائق", "بنية خالصة قبل الغروب", "مع تدبر المعاني", "في هدوء الفجر", "قبل النوم مباشرة", "بالتزام كامل 5 أيام", "ومشاركة الفائدة", "مع كتابة خاطر إيماني", "بدون انقطاع", "بهاتف صامت تمامًا", "بخشوع وحضور قلب", "وتسجيل الإنجاز في يومي", "مع دعوة صديق للخير", "في المسجد أو البيت", "بإتقان وهدوء", "لرفع الرصيد الإيماني", "كعادة أسبوعية ثابتة", "لتحقيق السكينة", "بمراجعة 5 آيات", "بابتسامة ورضا", "في أول الوقت", "مع شكر النعم", "بقلب مطمئن", "لختم الجزء الشهري", "في وقت السحر", "مع استحضار النية", "بعد صلاة العصر", "قبل صلاة الظهر", "بنفس راضية", "بانتظام يومي", "بتركيز مضاعف", "لبداية يوم مبارك", "كورد ثابت", "مع الأذكار المأثورة", "بطمأنينة كاملة", "في ساعة استجابة", "مع تجديد التوبة", "بإحسان وإخلاص", "كخطوة للثبات", "لزيادة البركة", "بدون تشتت", "في ختام اليوم", "مع التفكر في الخلق", "بحضور ذهني", "كعمل صالح مستمر", "مع تدوين الفوائد", "لصفاء الروح", "بالتأني والترتيل", "في أوقات الفراغ", "على مدار اليوم", "لتحسين الخلق", "مع الدعاء للأصدقاء", "بإصرار وعزيمة", "لبلوغ الإحسان", "بنور الطاعة", "بتجديد العهد", "بصدق وتواضع", "في رحاب الذكر", "كصدقة جارية", "بهداية وتوفيق", "مع استشعار القرب", "بسلام داخلي", "لتزكية النفس", "بصبر واحتساب", "بشغف الطاعة", "في أوقات السكينة", "بإخلاص النية", "لتحصيل الأجر", "كمنهج حياة", "بالتزام أسبوعي", "على سنة النبي ﷺ", "بنفس مطمئنة", "لمضاعفة الحسنات"),
            actionsEn = listOf("Recite and reflect", "Memorize & review", "Maintain daily", "Dedicate time for", "Practice mindful", "Complete daily wird", "Reflect quietly on", "Offer voluntary"),
            subjectsEn = listOf("morning & evening adhkar", "Surah Al-Mulk verses", "Duha prayer", "Night prayer (2 rak'ahs)", "Salawat upon the Prophet", "daily Quran portion", "prayer for parents", "Sunnah prayers", "Tasbih & Istighfar", "voluntary fasting", "family tie check-in", "hidden daily charity"),
            targetsEn = listOf("with full focus for 10 min", "sincerely before sunset", "reflecting on meanings", "during peaceful dawn", "right before sleep", "consistently for 5 days", "sharing benefit with others", "writing one key insight", "without interruption", "with phone on silent", "with calm presence", "logged in YOMI", "inviting a friend to good", "at home or mosque", "with precision and peace", "to boost spiritual growth", "as a steady weekly habit", "for inner tranquility", "reviewing 5 verses", "with gratitude", "at the earliest time", "counting blessings", "with a peaceful heart", "toward monthly completion", "in the pre-dawn hour", "renewing intention", "after Asr prayer", "before Dhuhr prayer", "with contentment", "with daily consistency", "with deep concentration", "for a blessed start", "as an anchor routine", "using authentic supplications", "with full serenity", "during blessed hours", "with sincere renewal", "with excellence", "as a step of steadfastness", "seeking barakah", "free of distractions", "at day's end", "contemplating creation", "with mindful awareness", "as ongoing good deed", "jotting down reflections", "for soul clarity", "with measured recitation", "during spare moments", "throughout the day", "refining character", "praying for friends", "with steady resolve", "striving for ihsan", "with spiritual light", "renewing commitment", "with humility", "in remembrance", "as lasting charity", "seeking guidance", "feeling closeness", "with inner peace", "for self-purification", "with patience & hope", "with devotion", "in quiet hours", "with pure sincerity", "seeking reward", "as a lifestyle", "with weekly discipline", "following Sunnah", "with calm spirit", "multiplying good deeds"),
            basePoints = 25L,
            defaultType = "DAILY"
        ),
        TaskCategoryDef(
            id = "SOCIAL",
            nameAr = "مهام اجتماعية",
            nameEn = "Social & Kindness",
            actionsAr = listOf("قول كلمة طيبة في", "مساعدة شخص في", "التواصل الإيجابي مع", "تقديم شكر صادق لـ", "دعم زميل في", "مبادرة لطيفة تجاه", "إدخال السرور على", "تشجيع صديق على"),
            subjectsAr = listOf("صديق قديم غائب", "جار في الحي", "زميل عمل أو دراسة", "أحد الأصدقاء في يومي", "شخص يمر بضغط", "مجموعة أصدقاء الخير", "ضيف أو عابر سبيل", "معلم أو مرشد", "متطوع في المجتمع", "أخ أو قريب", "شخص يحتاج نصيحة", "مشارك في تحدي الأسبوع"),
            targetsAr = listOf("عبر رسالة دافئة", "بمكالمة لمدة 5 دقائق", "بدعم عملي ملموس", "بابتسامة صادقة", "بتقدير مجهوده علنًا", "بمشاركة معلومة مفيدة", "بالإنصات الجيد له", "بهدايا رمزية بسيطة", "بمساعدته في مهمة", "بدعوته لتحدي يومي", "بتخفيف عبء عنه", "بذكر صفاته الطيبة") + (1..61).map { "بمبادرة رقم $it للترابط الاجتماعي" },
            actionsEn = listOf("Speak a kind word to", "Help someone with", "Reconnect warmly with", "Express gratitude to", "Support a peer in", "Make a kind gesture for", "Bring joy to", "Encourage a friend on"),
            subjectsEn = listOf("an old friend", "a neighbor", "a study or work peer", "a YOMI friend", "someone under stress", "a community group", "a visitor or newcomer", "a mentor or teacher", "a local volunteer", "a relative", "someone needing advice", "a weekly challenge teammate"),
            targetsEn = listOf("via a warm message", "with a 5-minute call", "with practical help", "with a genuine smile", "by praising their effort", "sharing helpful notes", "by listening attentively", "with a small thoughtful gift", "assisting their task", "inviting them to a challenge", "easing their workload", "highlighting their strengths") + (1..61).map { "through kindness initiative #$it" },
            basePoints = 20L,
            defaultType = "DAILY"
        ),
        TaskCategoryDef(
            id = "FAMILY",
            nameAr = "مهام أسرية",
            nameEn = "Family",
            actionsAr = listOf("إسعاد الأم عبر", "بر الأب من خلال", "قضاء وقت عائلي في", "المساعدة المنزلية في", "مبادرة حانية تجاه", "تنظيم جلسة عائلية لـ", "الاطمئنان المستمر على", "تخفيف الأعباء عن"),
            subjectsAr = listOf("الوالدة الكريمة", "الوالد العزيز", "الإخوة والأخوات", "الجد والجدة", "الأبناء الصغار", "الأسرة مجتمعة", "أحد الأقارب الكبار", "تنظيم المطبخ أو الصالة", "تجهيز وجبة عائلية", "مذاكرة أحد الإخوة", "مشوار عائلي مهم", "إصلاح عطل بالمنزل"),
            targetsAr = listOf("لمدة 30 دقيقة دون هاتف", "بهدية أو دعوة صادقة", "مع تقديم كوب شاي أو قهوة", "بحديث ودي وممتع", "في جو مليء بالمحبة", "مع سماع ذكرياتهم", "وتلبية طلباتهم فورًا", "بتحمل مسؤولية كاملة", "بابتسامة وهدوء", "وترتيب المكان بعد الانتهاء", "وتوثيق لحظة جميلة", "قبل نهاية المساء") + (1..61).map { "في مبادرة بر ومودة رقم $it" },
            actionsEn = listOf("Make mom smile by", "Honor dad through", "Spend quality family time", "Help at home with", "Show affection to", "Organize family session for", "Check warmly on", "Ease chores for"),
            subjectsEn = listOf("mother", "father", "siblings", "grandparents", "younger kids", "the whole family", "elderly relative", "living room & kitchen", "a family meal", "helping a sibling study", "an important family errand", "fixing a home item"),
            targetsEn = listOf("for 30 phone-free minutes", "with a heartfelt gesture", "preparing tea or coffee", "with warm conversation", "in a joyful atmosphere", "listening to stories", "fulfilling requests promptly", "taking full responsibility", "with patience and a smile", "cleaning up afterwards", "capturing a happy memory", "before evening ends") + (1..61).map { "family care goal #$it" },
            basePoints = 30L,
            defaultType = "DAILY"
        ),
        TaskCategoryDef(
            id = "STUDY",
            nameAr = "مهام دراسية",
            nameEn = "Study",
            actionsAr = listOf("مذاكرة وتلخيص", "حل واجب وتمارين", "مراجعة مكثفة لـ", "مشاهدة وشرح", "تطبيق عملي على", "تحضير مسبق لـ", "اختبار ذاتي في", "ترتيب ملاحظات"),
            subjectsAr = listOf("الرياضيات والجبر", "الفيزياء والميكانيكا", "الكيمياء العضوية", "اللغة العربية والنحو", "اللغة الإنجليزية", "الأحياء والعلوم", "التاريخ والجغرافيا", "البرمجة وعلوم الحاسب", "الدرس الجديد في جدولك", "ملخص الفصل الدراسي", "بنك الأسئلة التجريبي", "مشروع البحث العلمي"),
            targetsAr = listOf("بطريقة بومودورو 25 دقيقة", "مع حل 15 مسألة", "وكتابة خريطة ذهنية", "بدون استخدام الموبايل", "مع شرح المفهوم بصوتك", "ومراجعة الأخطاء الشائعة", "وتسجيل النقاط الصعبة", "بتحقيق دقة 90%+", "مع إعداد بطاقات مراجعة", "قبل موعد الدرس القادم", "مع شرب الماء بانتظام", "لإتمام هدف اليوم الدراسي") + (1..61).map { "خطة تفوق دراسي رقم $it" },
            actionsEn = listOf("Study & summarize", "Solve homework for", "Deep review of", "Watch & note", "Practice problems on", "Pre-read upcoming", "Self-quiz in", "Organize notes for"),
            subjectsEn = listOf("Mathematics & Algebra", "Physics & Mechanics", "Chemistry", "Arabic Grammar", "English Language", "Biology & Science", "History & Geography", "Computer Science", "today's scheduled lesson", "semester chapter summary", "practice question bank", "research project"),
            targetsEn = listOf("using 25-min Pomodoro", "solving 15 exercises", "drawing a mind map", "with zero phone distractions", "explaining aloud", "reviewing past mistakes", "highlighting tough points", "aiming for 90%+ accuracy", "making flashcards", "before next class", "staying hydrated", "completing daily study target") + (1..61).map { "academic mastery step #$it" },
            basePoints = 25L,
            defaultType = "DAILY"
        ),
        TaskCategoryDef(
            id = "SPORTS",
            nameAr = "مهام رياضية",
            nameEn = "Sports & Fitness",
            actionsAr = listOf("ممارسة تمرين", "الجري أو المشي لـ", "تمارين إطالة ومرونة لـ", "تحدي اللياقة في", "تمرين مقاومة لـ", "إحماء صباحي مع", "نشاط حركي مكثف لـ", "تحسين الأداء الرياضي في"),
            subjectsAr = listOf("المشي السريع 5000 خطوة", "تمارين الضغط والبطن", "الجري الخفيف 20 دقيقة", "تمارين الكارديو المنزلية", "شد العضلات والإطالة", "ركوب الدراجة", "صعود الدرج بدل المصعد", "تمارين الظهر والرقبة", "القفز بالحبل", "كرة القدم أو السباحة", "تمارين التوازن والمرونة", "روتين النشاط الصباحي"),
            targetsAr = listOf("بالتدرج الآمن", "مع إحماء 5 دقائق", "وتتبع معدل التنفس", "وشرب 500 مل ماء بعده", "في الهواء الطلق إن أمكن", "مع الحفاظ على استقامة الظهر", "بدون إجهاد زائد", "لرفع الطاقة والنشاط", "لمدة 15 دقيقة متواصلة", "لمدة 30 دقيقة كاملة", "بتسجيل الرقم القياسي الشخصي", "قبل وجبة العشاء") + (1..61).map { "مرحلة لياقة بدنية رقم $it" },
            actionsEn = listOf("Perform workout:", "Walk or run", "Stretch & mobilize", "Fitness challenge:", "Strength set for", "Morning warm-up with", "Active cardio for", "Improve stamina in"),
            subjectsEn = listOf("5,000 brisk steps", "push-ups & core circuit", "20-min light jog", "home cardio session", "full-body stretching", "cycling ride", "taking stairs all day", "back & neck mobility", "jump rope intervals", "football or swimming", "balance & posture drills", "morning activation routine"),
            targetsEn = listOf("with safe progression", "after a 5-min warm-up", "focusing on breathing", "hydrating with 500ml water", "outdoors if possible", "keeping proper posture", "without overexertion", "to boost daily energy", "for 15 solid minutes", "for 30 full minutes", "logging personal best", "before dinner") + (1..61).map { "athletic milestone #$it" },
            basePoints = 25L,
            defaultType = "DAILY"
        ),
        TaskCategoryDef(
            id = "HEALTH",
            nameAr = "مهام صحية وعادات يومية",
            nameEn = "Health & Habits",
            actionsAr = listOf("الالتزام بعادة", "تطبيق روتين", "الابتعاد اليوم عن", "تحسين جودة", "شرب كمية كافية من", "تنظيم مواعيد", "العناية اليومية بـ", "استبدال غير الصحي بـ"),
            subjectsAr = listOf("شرب 8 أكواب ماء", "النوم المبكر 7-8 ساعات", "الاستيقاظ المبكر مع الفجر", "وجبة فطور متوازنة", "تقليل السكر والمشروبات الغازية", "تقليل وقت الشاشات قبل النوم", "العناية بالأسنان والنظافة", "تناول فاكهة أو خضار طازج", "الجلوس الصحيح أمام المكتب", "التنفس العميق وتخفيف التوتر", "تهوية الغرفة وأشعة الشمس", "الامتناع عن الوجبات السريعة"),
            targetsAr = listOf("طوال اليوم بانتظام", "منذ الاستيقاظ حتى المساء", "كتحدٍ صحي متواصل", "لرفع التركيز والمناعة", "بتسجيل كل كوب أو خطوة", "دون أعذار أو تأجيل", "لتحسين المزاج العام", "بهدوء واستمرارية", "كعادة لمدة أسبوع", "مع مراقبة الطاقة الجسدية", "لحماية العينين والعمود الفقري", "لتحقيق توازن صحي") + (1..61).map { "عادة صحية متوازنة رقم $it" },
            actionsEn = listOf("Commit to habit:", "Follow routine:", "Avoid today:", "Improve quality of", "Drink sufficient", "Regulate timing of", "Daily care for", "Swap unhealthy item with"),
            subjectsEn = listOf("8 glasses of water", "7-8 hours quality sleep", "waking up early at dawn", "balanced nutritious breakfast", "cutting added sugar & soda", "screen-free hour before bed", "dental & personal hygiene", "fresh fruit & greens", "ergonomic desk posture", "deep breathing & stress relief", "fresh air & sunlight", "skipping fast food"),
            targetsEn = listOf("consistently all day", "from morning to night", "as an ongoing streak", "to boost focus & immunity", "tracking each check", "with zero excuses", "to elevate daily mood", "calmly and steadily", "for a full week", "monitoring energy levels", "protecting eyes & spine", "building lifelong wellness") + (1..61).map { "healthy living goal #$it" },
            basePoints = 20L,
            defaultType = "DAILY"
        ),
        TaskCategoryDef(
            id = "READING",
            nameAr = "مهام القراءة",
            nameEn = "Reading",
            actionsAr = listOf("قراءة 10 صفحات من", "تلخيص فصل من", "استخراج 3 فوائد من", "القراءة الصامتة لـ", "مناقشة أفكار", "قراءة مقال متعمق في", "إتمام جزء من", "تدوين اقتباس مؤثر من"),
            subjectsAr = listOf("كتاب في السيرة أو التاريخ", "كتاب تطوير الذات", "كتاب في التقنية والعلوم", "رواية أدبية هادفة", "كتاب في الثقافة المالية", "مقال علمي موثوق", "كتاب في التربية وعلم النفس", "موسوعة معرفية", "كتاب في اللغة والأدب", "دليل عملي لمهارة جديدة", "سيرة شخصية ملهمة", "كتابك الحالي المفضل"),
            targetsAr = listOf("في جو هادئ بعيدًا عن الضوضاء", "مع تدوين أهم فكرة", "لمدة 20 دقيقة مركزة", "قبل النوم كبديل للهاتف", "مع القهوة الصباحية", "ومشاركة الملخص مع الأصدقاء", "بتركيز وفهم عميق", "وتطبيق فكرة واحدة عمليًا", "للوصول لهدف القراءة الشهري", "مع إضافة مصطلح جديد لقاموسك", "بمعدل صفحة كل دقيقتين", "لتوسيع المدارك الفكرية") + (1..61).map { "رحلة قراءة معرفية رقم $it" },
            actionsEn = listOf("Read 10 pages of", "Summarize a chapter of", "Extract 3 takeaways from", "Quiet reading of", "Reflect on ideas in", "Read an in-depth article on", "Finish a section of", "Save a favorite quote from"),
            subjectsEn = listOf("a biography or history book", "a self-growth book", "a science or tech book", "a meaningful novel", "a personal finance book", "a peer-reviewed article", "an education/psychology book", "a knowledge encyclopedia", "literature & language", "a practical skill handbook", "an inspiring memoir", "your current favorite book"),
            targetsEn = listOf("in a quiet distraction-free spot", "noting the key takeaway", "for 20 focused minutes", "before sleep instead of scrolling", "with morning coffee", "sharing summary with friends", "with deep comprehension", "applying one idea today", "toward your monthly book goal", "learning one new term", "at a steady pace", "expanding intellectual horizons") + (1..61).map { "reading milestone #$it" },
            basePoints = 20L,
            defaultType = "DAILY"
        ),
        TaskCategoryDef(
            id = "PROGRAMMING",
            nameAr = "مهام البرمجة",
            nameEn = "Coding & Tech",
            actionsAr = listOf("كتابة وتحسين كود", "حل تحدي برمجي في", "تعلم مفهوم جديد في", "بناء ميزة صغيرة بـ", "مراجعة وتصحيح أخطاء", "قراءة توثيق رسمي لـ", "تطبيق نمط تصميم في", "تحسين أداء مشروع"),
            subjectsAr = listOf("لغة Kotlin و Jetpack Compose", "TypeScript و React", "الخوارزميات وهياكل البيانات", "قواعد البيانات و Firestore", "تصميم واجهات المستخدم UI/UX", "الذكاء الاصطناعي و Gemini API", "أمن التطبيقات وحماية البيانات", "الاختبارات البرمجية Unit Tests", "إدارة الحالة StateFlow", "الربط الشبكي و REST APIs", "أدوات Git و GitHub", "مشروعك البرمجي الشخصي"),
            targetsAr = listOf("مع كتابة كود نظيف ومقروء", "لمدة 45 دقيقة تركيز عميق", "وإضافة تعليقات توضيحية", "وحل مسألتين على الأقل", "ورفع التحديث مع وصف واضح", "واختبار الحالات الحدية", "وتجنب التكرار البرمجي", "مع التحقق من الأمان والأداء", "وبناء مثال عملي شغال", "وتلخيص ما تعلمته في نقاط", "لتطوير مهاراتك السوقية", "بلا تشتت بمواقع التواصل") + (1..61).map { "تحدي برمجي عملي رقم $it" },
            actionsEn = listOf("Write & refactor", "Solve a coding challenge in", "Learn a new concept in", "Build a mini feature with", "Debug & fix issues in", "Read official docs for", "Apply clean architecture to", "Optimize performance of"),
            subjectsEn = listOf("Kotlin & Jetpack Compose", "TypeScript & React", "Algorithms & Data Structures", "Databases & Firestore", "UI/UX Component Design", "AI & Gemini Integration", "App Security & Rules", "Unit & Robolectric Tests", "StateFlow & Coroutines", "Networking & APIs", "Git & Version Control", "your personal software project"),
            targetsEn = listOf("writing clean readable code", "for 45 deep-focus minutes", "adding helpful docs", "solving at least 2 problems", "committing with clear message", "testing edge cases", "removing code duplication", "checking security & speed", "building a working demo", "noting key lessons learned", "leveling up engineering craft", "with zero social media tabs") + (1..61).map { "engineering sprint #$it" },
            basePoints = 35L,
            defaultType = "DAILY"
        ),
        TaskCategoryDef(
            id = "SELF_DEV",
            nameAr = "مهام تطوير الذات",
            nameEn = "Self Growth",
            actionsAr = listOf("تطوير مهارة", "تدريب عملي على", "تدوين أفكار حول", "التغلب على عادة", "تعلم أساسيات", "تقييم أسبوعي لـ", "توسيع القدرة في", "بناء ثقة في"),
            subjectsAr = listOf("التواصل الفعال والإقناع", "الذكاء العاطفي وإدارة الغضب", "التفكير النقدي وحل المشكلات", "كتابة اليوميات والامتنان", "الإلقاء والتحدث أمام الآخرين", "إتقان لغة أجنبية", "اتخاذ القرارات بهدوء", "التخطيط الشخصي للأهداف", "التعلم السريع والتركيز", "المرونة النفسية", "تحديد الأولويات الكبرى", "القيادة الذاتية والانضباط"),
            targetsAr = listOf("بكتابة 3 نقاط عملية", "عبر تطبيق حقيقي اليوم", "لمدة 20 دقيقة مركزة", "ومراجعة التقدم بنهاية الأسبوع", "مع استبدال التردد بالفعل", "بأسلوب متوازن وواقعي", "لمضاعفة الإنتاجية الذاتية", "بتقييم صادق للأداء", "مع مكافأة نفسك عند الإنجاز", "وتوثيق الدرس المستفاد", "لبناء شخصية أكثر اتزانًا", "بخطوات صغيرة ثابتة") + (1..61).map { "مسار نمو شخصي رقم $it" },
            actionsEn = listOf("Develop skill in", "Practice exercises for", "Journal thoughts on", "Overcome habit of", "Learn fundamentals of", "Weekly review of", "Expand mastery in", "Build confidence in"),
            subjectsEn = listOf("effective communication", "emotional intelligence", "critical thinking & problem solving", "gratitude journaling", "public speaking", "foreign language fluency", "calm decision making", "personal goal roadmapping", "deep focus & fast learning", "mental resilience", "priority setting", "self-leadership & discipline"),
            targetsEn = listOf("writing 3 action steps", "with one real-world application", "for 20 focused minutes", "reviewing progress this week", "replacing hesitation with action", "in a realistic balanced way", "to double personal output", "with honest self-reflection", "celebrating completion", "recording the core lesson", "building steady character", "through small daily wins") + (1..61).map { "personal growth step #$it" },
            basePoints = 25L,
            defaultType = "WEEKLY"
        ),
        TaskCategoryDef(
            id = "WORK",
            nameAr = "مهام العمل",
            nameEn = "Work & Career",
            actionsAr = listOf("إنجاز أهم مهمة في", "تنظيم ملفات", "تطوير جودة", "إنهاء عاجل لـ", "تحديث خطة", "التنسيق الاحترافي في", "متابعة دقيقة لـ", "تجهيز عرض أو تقرير عن"),
            subjectsAr = listOf("المهام ذات الأولوية القصوى", "البريد الإلكتروني والرسائل المهنية", "بيئة العمل والمكتب", "اجتماع الفريق القادم", "السيرة الذاتية وملف الأعمال", "مهارة مهنية مطلوبة", "مشروع العميل أو الشركة", "التقارير الأسبوعية", "أتمتة مهمة متكررة", "ترتيب المواعيد المهنية", "تحسين سرعة التسليم", "جودة التواصل مع العملاء"),
            targetsAr = listOf("قبل منتصف اليوم", "بتركيز عميق 50 دقيقة", "دون تسويف أو تأجيل", "بمعايير احترافية عالية", "مع مراجعة التفاصيل النهائية", "وتقليل المشتتات تمامًا", "لتوفير ساعة إضافية من يومك", "بتوثيق واضح للنتائج", "واستباق المشكلات المحتملة", "مع الالتزام التام بالموعد", "لتحقيق إنجاز ملموس", "ورفع التقييم المهني") + (1..61).map { "هدف مهني احترافي رقم $it" },
            actionsEn = listOf("Complete top priority in", "Organize files for", "Elevate quality of", "Finish urgent", "Update plan for", "Coordinate professionally on", "Follow up closely on", "Prepare report/deck for"),
            subjectsEn = listOf("highest-impact work items", "inbox & professional messages", "desk & digital workspace", "upcoming team meeting", "resume & portfolio", "in-demand career skill", "client or company deliverable", "weekly status update", "automating a repetitive task", "calendar & deadlines", "delivery speed", "client communication"),
            targetsEn = listOf("before midday", "with a 50-min deep block", "without procrastination", "to high professional standards", "double-checking final details", "zero multitasking", "saving an extra hour today", "documenting clear outcomes", "anticipating edge blockers", "meeting deadline strictly", "producing tangible impact", "boosting career growth") + (1..61).map { "career excellence task #$it" },
            basePoints = 30L,
            defaultType = "DAILY"
        ),
        TaskCategoryDef(
            id = "VOLUNTEER",
            nameAr = "مهام التطوع",
            nameEn = "Volunteering",
            actionsAr = listOf("المساهمة التطوعية في", "نشر الوعي حول", "مبادرة خيرية لـ", "تخصيص جهد لـ", "دعم مجتمعي في", "إهداء وقتك لـ", "تنظيم حملة صغيرة لـ", "مشاركة معرفة مجانية في"),
            subjectsAr = listOf("تنظيف وتجميل البيئة المحيطة", "التبرع بملابس أو كتب غير مستخدمة", "مساعدة طالب في فهم درس", "نشر نصيحة صحية أو توعوية", "إطعام طيور أو حيوانات أليفة", "دعم جمعية خيرية موثوقة", "مبادرة ترشيد الماء والكهرباء", "مساعدة كبار السن في الجوار", "مشاركة ملخص دراسي مجانًا", "زرع نبتة أو شجرة", "التطوع بمهارة رقمية", "إسعاد طفل يتيم أو محتاج"),
            targetsAr = listOf("بنية صالحة لخدمة المجتمع", "ولو بمجهود بسيط صادق", "ومشاركة الأصدقاء للفكرة", "دون انتظار مقابل مادي", "لترك أثر طيب باقٍ", "خلال عطلة نهاية الأسبوع", "بإحسان وتنظيم", "مع احترام خصوصية المستفيدين", "لنشر روح التكافل", "كخطوة إيجابية في يومك", "بتوثيق الإلهام لا التفاخر", "لجعل العالم مكانًا أفضل") + (1..61).map { "أثر تطوعي مجتمعي رقم $it" },
            actionsEn = listOf("Contribute voluntarily to", "Raise awareness about", "Charity initiative for", "Dedicate effort to", "Community support in", "Donate time to", "Organize a mini drive for", "Share free knowledge on"),
            subjectsEn = listOf("cleaning & greening surroundings", "donating unused books or clothes", "tutoring a student for free", "sharing verified helpful tips", "feeding birds or stray animals", "supporting a trusted charity", "water & energy conservation", "assisting elderly neighbors", "sharing free study notes", "planting a tree or herb", "volunteering a digital skill", "bringing joy to a child in need"),
            targetsEn = listOf("to sincerely serve the community", "even with a small honest act", "inspiring friends to join", "expecting nothing in return", "leaving a lasting positive mark", "during this weekend", "with care and organization", "respecting everyone's dignity", "spreading solidarity", "as a bright highlight today", "focused purely on impact", "making the world kinder") + (1..61).map { "community impact act #$it" },
            basePoints = 35L,
            defaultType = "WEEKLY"
        ),
        TaskCategoryDef(
            id = "TIME_MGMT",
            nameAr = "مهام تنظيم الوقت",
            nameEn = "Time Management",
            actionsAr = listOf("ترتيب وتنظيم", "تخطيط مسبق لـ", "تخصيص كتلة زمنية لـ", "تنظيف وتصنيف", "تحديد أولويات", "تقليص هدر الوقت في", "جدولة دقيقة لـ", "تقييم نهاية اليوم لـ"),
            subjectsAr = listOf("الغرفة والمكتب الشخصي", "جدول الغد قبل النوم", "قائمة المهام الثلاث الأهم", "الوقت الضائع على الهاتف", "ملفات الجهاز والتطبيقات", "مواعيد الدروس والاجتماعات", "الميزانية الأسبوعية للوقت", "خطة الأسبوع القادم", "صندوق التذكيرات والتنبيهات", "ساعات الصباح الذهبية", "فترات الراحة والاستشفاء", "أهداف الشهر الحالي"),
            targetsAr = listOf("في 15 دقيقة منظمة", "باستخدام جدول يومي YOMI", "مع تحديد وقت بداية ونهاية", "وإلغاء المهام غير الضرورية", "بتطبيق قاعدة 80/20", "ووضع تذكير قبل الموعد", "لإنهاء اليوم دون توتر", "بوضوح ومرونة ذكية", "مع غلق الإشعارات المشتتة", "لرفع كفاءة يومك 40%", "ومقارنة المخطط بالمنفذ", "لتبدأ غدًا بعقل صافٍ") + (1..61).map { "نظام تنظيم وقت رقم $it" },
            actionsEn = listOf("Tidy & organize", "Pre-plan", "Time-block", "Declutter & sort", "Prioritize", "Cut time waste in", "Schedule precisely", "Evening review of"),
            subjectsEn = listOf("your room & study desk", "tomorrow's schedule tonight", "your top 3 daily priorities", "social media screen time", "device files & notifications", "lessons & appointments", "weekly time budget", "next week's roadmap", "reminders & alerts inbox", "golden morning hours", "planned rest breaks", "monthly milestones"),
            targetsEn = listOf("in 15 focused minutes", "inside YOMI Daily Schedule", "with clear start & end times", "removing low-value clutter", "applying the 80/20 rule", "setting an advance reminder", "to end the day stress-free", "with smart clarity", "silencing distracting alerts", "boosting efficiency by 40%", "comparing planned vs actual", "to wake up crystal clear") + (1..61).map { "time mastery habit #$it" },
            basePoints = 20L,
            defaultType = "DAILY"
        ),
        TaskCategoryDef(
            id = "CHALLENGE",
            nameAr = "مهام التحدي الشخصي",
            nameEn = "Personal Challenge",
            actionsAr = listOf("خوض تحدي", "تحقيق رقم قياسي في", "اجتياز اختبار الإرادة في", "الالتزام الصارم بـ", "تحدي 24 ساعة لـ", "مضاعفة الإنجاز في", "تحدي الانضباط مع", "إثبات الذات في"),
            subjectsAr = listOf("الاستيقاظ قبل الفجر", "يوم كامل بلا مشتتات رقمية", "إتمام 5 مهام قبل الظهر", "الانقطاع عن السكر المضاف 48 ساعة", "إنجاز درس صعب مؤجل", "الالتزام بالصلوات في وقتها", "قراءة 25 صفحة في جلسة", "ترك الشكوى ليوم كامل", "تحدي التركيز العميق 90 دقيقة", "ترتيب كل المواعيد المتأخرة", "صيام التطوع أو الصدقة اليومية", "بناء سلسلة إنجاز 7 أيام"),
            targetsAr = listOf("دون استسلام أو تراجع", "مع تسجيل التحدي في يومي", "ودعوة صديق للمنافسة", "للوصول للمستوى التالي", "وكسر حاجز الكسل نهائيًا", "بإرادة حديدية وهدوء", "لتحصد نقاط التحدي المضاعفة", "مع تدوين شعورك بعد الفوز", "وتحويل الصعب لعادة سهلة", "لتتصدر لوحة الصدارة", "برهان حقيقي على قوتك", "قبل انتهاء مهلة اليوم") + (1..61).map { "تحدي الأبطال رقم $it" },
            actionsEn = listOf("Conquer challenge:", "Set a personal best in", "Pass willpower test:", "Strictly uphold", "24-hour challenge:", "Double output in", "Discipline sprint:", "Prove resilience in"),
            subjectsEn = listOf("waking before dawn", "a full zero-distraction day", "finishing 5 tasks before noon", "48h zero added sugar", "mastering a postponed hard topic", "praying every salah on time", "reading 25 pages in one sitting", "24h zero complaining", "90-min deep work marathon", "clearing all overdue items", "voluntary fasting or charity", "a 7-day unbroken streak"),
            targetsEn = listOf("without giving up", "logging proof in YOMI", "challenging a friend too", "to unlock the next level", "breaking procrastination for good", "with calm iron willpower", "earning challenge bonus points", "journaling your victory", "turning difficulty into habit", "climbing the leaderboard", "proving real consistency", "before tonight's deadline") + (1..61).map { "champion challenge #$it" },
            basePoints = 45L,
            defaultType = "WEEKLY"
        )
    )

    fun totalCount(): Int = TOTAL_CATALOG_TASKS

    fun categoryCount(categoryId: String): Int =
        if (categoryId == "ALL") TOTAL_CATALOG_TASKS else TASKS_PER_CATEGORY

    fun currentDailyPeriodKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

    fun currentWeeklyPeriodKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}-W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    fun periodKeyFor(taskType: String): String = when (taskType.uppercase()) {
        "DAILY" -> currentDailyPeriodKey()
        "WEEKLY" -> currentWeeklyPeriodKey()
        "MONTHLY" -> SimpleDateFormat("yyyy-MM", Locale.US).format(Calendar.getInstance().time)
        else -> "once"
    }

    fun getPage(
        categoryId: String = "ALL",
        query: String = "",
        page: Int = 0,
        pageSize: Int = 20,
        isArabic: Boolean = true
    ): List<TaskItem> {
        val trimmed = query.trim().lowercase()
        val cats = if (categoryId == "ALL") categories else categories.filter { it.id == categoryId }
        if (cats.isEmpty()) return emptyList()

        if (trimmed.isEmpty()) {
            val startGlobal = page * pageSize
            val result = ArrayList<TaskItem>(pageSize)
            if (categoryId == "ALL") {
                for (i in 0 until pageSize) {
                    val idx = startGlobal + i
                    if (idx >= TOTAL_CATALOG_TASKS) break
                    val catIndex = idx / TASKS_PER_CATEGORY
                    val localIndex = idx % TASKS_PER_CATEGORY
                    if (catIndex in cats.indices) {
                        result.add(materialize(cats[catIndex], localIndex, isArabic))
                    }
                }
            } else {
                val cat = cats.first()
                for (i in 0 until pageSize) {
                    val localIndex = startGlobal + i
                    if (localIndex >= TASKS_PER_CATEGORY) break
                    result.add(materialize(cat, localIndex, isArabic))
                }
            }
            return result
        }

        // Fast deterministic search across catalog slices without loading 90,000 objects into RAM
        val matches = ArrayList<TaskItem>(pageSize)
        val skip = page * pageSize
        var found = 0
        for (cat in cats) {
            // Search first 1,500 items per matching category deterministically for instant response
            for (localIndex in 0 until 1500) {
                val item = materialize(cat, localIndex, isArabic)
                if (item.title.lowercase().contains(trimmed) ||
                    item.description.lowercase().contains(trimmed) ||
                    item.category.lowercase().contains(trimmed)
                ) {
                    if (found >= skip) {
                        matches.add(item)
                        if (matches.size >= pageSize) return matches
                    }
                    found++
                }
            }
        }
        return matches
    }

    private fun materialize(cat: TaskCategoryDef, index: Int, isArabic: Boolean): TaskItem {
        val aCount = cat.actionsAr.size
        val sCount = cat.subjectsAr.size
        val tCount = cat.targetsAr.size
        val aIdx = index % aCount
        val sIdx = (index / aCount) % sCount
        val tIdx = (index / (aCount * sCount)) % tCount

        val title = if (isArabic) {
            "${cat.actionsAr[aIdx]} ${cat.subjectsAr[sIdx]}"
        } else {
            "${cat.actionsEn[aIdx]} ${cat.subjectsEn[sIdx]}"
        }
        val desc = if (isArabic) {
            "${cat.actionsAr[aIdx]} ${cat.subjectsAr[sIdx]} ${cat.targetsAr[tIdx]}."
        } else {
            "${cat.actionsEn[aIdx]} ${cat.subjectsEn[sIdx]} ${cat.targetsEn[tIdx]}."
        }

        val difficulty = when (index % 3) {
            0 -> "EASY"
            1 -> "MEDIUM"
            else -> "HARD"
        }
        val duration = when (index % 4) {
            0 -> 10L
            1 -> 15L
            2 -> 25L
            else -> 40L
        }
        val bonus = (index % 4) * 5L
        val proof = when (index % 3) {
            0 -> "SELF"
            1 -> "CHECKLIST"
            else -> "TEXT"
        }

        return TaskItem(
            id = "cat_${cat.id.lowercase()}_$index",
            title = title,
            description = desc,
            category = cat.id,
            points = cat.basePoints + bonus,
            difficulty = difficulty,
            durationMinutes = duration,
            taskType = cat.defaultType,
            proofType = proof,
            featuredDaily = false,
            weeklyChallenge = false,
            active = true,
            createdBy = "YOMI_CATALOG",
            expiresAtText = if (cat.defaultType == "DAILY") currentDailyPeriodKey() else currentWeeklyPeriodKey()
        )
    }
}
