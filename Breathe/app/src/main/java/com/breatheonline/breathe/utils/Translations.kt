package com.breatheonline.breathe.utils

/**
 * Translates text that is built outside string resources: statistics, sleep analysis and
 * messages from view models. The English text is the key, as in gettext.
 *
 * Fixed screen texts belong in res/values*. TranslationsTest checks that every tr("...")
 * in the code has both translations.
 */
fun tr(english: String, vararg args: Any): String = translate(english, appLanguage(), *args)

internal fun translate(english: String, language: String, vararg args: Any): String {
    val entry = TRANSLATIONS[english]
    val text = when (language) {
        "ru" -> entry?.ru
        "es" -> entry?.es
        else -> null
    } ?: english
    return if (args.isEmpty()) text else text.format(*args)
}

internal class Translation(val ru: String, val es: String)

internal val TRANSLATIONS: Map<String, Translation> = mapOf(
    "Watch connected" to
        Translation("Часы подключены", "Reloj conectado"),
    "bpm" to
        Translation("уд/мин", "lpm"),
    "Watch" to
        Translation("Часы", "Reloj"),
    "Live" to
        Translation("Живой", "En vivo"),
    "now" to
        Translation("только что", "ahora"),
    "Connect your watch" to
        Translation("Подключите часы", "Conecta tu reloj"),
    "See your pulse while you breathe: Garmin, Xiaomi, Amazfit, Huawei or a chest strap" to
        Translation("Пульс прямо во время дыхания: Garmin, Xiaomi, Amazfit, Huawei или нагрудный датчик", "Tu pulso mientras respiras: Garmin, Xiaomi, Amazfit, Huawei o una banda de pecho"),
    "This phone has no Bluetooth LE." to
        Translation("В этом телефоне нет Bluetooth LE.", "Este teléfono no tiene Bluetooth LE."),
    "Last pulse from your watch app: %1\$s bpm" to
        Translation("Последний пульс из приложения часов: %1\$s уд/мин", "Último pulso de la app del reloj: %1\$s lpm"),
    "How to turn on pulse broadcast" to
        Translation("Как включить трансляцию пульса", "Cómo activar la transmisión del pulso"),
    "Also keep your watch app syncing to Health Connect: then Breathe shows your pulse even without broadcast." to
        Translation("Включите в приложении часов синхронизацию с Health Connect: тогда Breathe покажет пульс даже без трансляции.", "Activa también la sincronización de la app del reloj con Health Connect: así Breathe muestra tu pulso incluso sin transmisión."),
    "Chest strap" to
        Translation("Нагрудный датчик", "Banda de pecho"),
    "On the watch: hold the menu button, open Settings › Health & Wellness (or Sensors & Accessories) › Wrist Heart Rate › Broadcast Heart Rate. On many models it is also in the controls menu. Then tap Find a sensor." to
        Translation("На часах: зажмите кнопку меню, откройте Настройки › Здоровье и самочувствие (или Датчики и аксессуары) › Пульс на запястье › Трансляция пульса. На многих моделях это есть и в меню управления. Затем нажмите «Найти датчик».", "En el reloj: mantén pulsado el botón de menú, abre Configuración › Salud y bienestar (o Sensores y accesorios) › Frecuencia cardiaca en la muñeca › Transmitir frecuencia cardiaca. En muchos modelos también está en el menú de controles. Luego toca «Buscar sensor»."),
    "Smart Band 7 and newer, Redmi Watch: on the band open Settings › Heart rate broadcast, or in Mi Fitness open your device › Heart rate broadcast. Then tap Find a sensor." to
        Translation("Smart Band 7 и новее, Redmi Watch: на браслете откройте Настройки › Трансляция пульса, или в Mi Fitness откройте устройство › Трансляция пульса. Затем нажмите «Найти датчик».", "Smart Band 7 y posteriores, Redmi Watch: en la pulsera abre Ajustes › Transmisión de frecuencia cardiaca, o en Mi Fitness abre tu dispositivo › Transmisión de frecuencia cardiaca. Luego toca «Buscar sensor»."),
    "In the Zepp app open Profile › your watch › Heart rate sharing (Discoverable) and turn it on. Some models share only during a workout." to
        Translation("В приложении Zepp откройте Профиль › ваши часы › Передача пульса (Обнаружение) и включите. Некоторые модели передают пульс только во время тренировки.", "En la app Zepp abre Perfil › tu reloj › Compartir frecuencia cardiaca (Detectable) y actívalo. Algunos modelos solo lo comparten durante un entrenamiento."),
    "In the Huawei Health app open your watch › Heart rate sharing and turn it on (Watch GT, Watch Fit and newer)." to
        Translation("В приложении Huawei Health откройте часы › Передача данных о пульсе и включите (Watch GT, Watch Fit и новее).", "En la app Huawei Health abre tu reloj › Compartir frecuencia cardiaca y actívalo (Watch GT, Watch Fit y posteriores)."),
    "Polar, Wahoo, Garmin HRM and others: put it on with a little moisture on the pads and tap Find a sensor." to
        Translation("Polar, Wahoo, Garmin HRM и другие: наденьте, слегка смочив электроды, и нажмите «Найти датчик».", "Polar, Wahoo, Garmin HRM y otras: póntela con los electrodos un poco húmedos y toca «Buscar sensor»."),
    "Apple Watch works only with an iPhone. Breathe for iPhone will read your pulse from Apple Health and show it here too." to
        Translation("Apple Watch работает только с iPhone. Breathe для iPhone будет брать пульс из Apple Health и показывать его и здесь.", "El Apple Watch solo funciona con iPhone. Breathe para iPhone leerá tu pulso de Apple Health y también lo mostrará aquí."),
    "AI COACH" to
        Translation("AI-ТРЕНЕР", "COACH DE IA"),
    "%1\$s left today" to
        Translation("осталось сегодня: %1\$s", "quedan hoy: %1\$s"),
    "Reset" to
        Translation("Начать заново", "Reiniciar"),
    "Close" to
        Translation("Закрыть", "Cerrar"),
    "Clear" to
        Translation("Очистить", "Borrar"),
    "Back" to
        Translation("Назад", "Atrás"),
    "Refresh" to
        Translation("Обновить", "Actualizar"),
    "Play" to
        Translation("Играть", "Reproducir"),
    "Pause" to
        Translation("Пауза", "Pausar"),
    "Send" to
        Translation("Отправить", "Enviar"),
    "POWERED BY GEMINI AI" to
        Translation("НА ОСНОВЕ GEMINI", "CON GEMINI AI"),
    "Try %1\$s" to
        Translation("Попробовать: %1\$s", "Probar: %1\$s"),
    "Ask about meditation..." to
        Translation("Спросите о дыхании…", "Pregunta sobre respiración…"),
    "Daily limit reached" to
        Translation("Лимит на сегодня исчерпан", "Límite diario alcanzado"),
    "Resets in %1\$sh. Create an account for more queries." to
        Translation("Обновится через %1\$s ч. С аккаунтом запросов больше.", "Se renueva en %1\$s h. Con una cuenta tienes más consultas."),
    "Hi! I'm your AI breathing coach. Tell me how you're feeling — stressed, anxious, tired — and I'll recommend the perfect technique for you. 🌿" to
        Translation("Здравствуйте! Я AI-тренер по дыханию. Расскажите, как вы себя чувствуете: стресс, тревога, усталость, и я подберу технику. 🌿", "¡Hola! Soy tu coach de respiración con IA. Cuéntame cómo te sientes (estrés, ansiedad, cansancio) y te recomendaré una técnica. 🌿"),
    "Empty response from server. Please try again." to
        Translation("Сервер не ответил. Попробуйте ещё раз.", "El servidor no respondió. Inténtalo de nuevo."),
    "Server error %1\$s. Please try again." to
        Translation("Ошибка сервера %1\$s. Попробуйте ещё раз.", "Error del servidor %1\$s. Inténtalo de nuevo."),
    "Network error. Check your connection and try again." to
        Translation("Нет связи. Проверьте интернет и попробуйте ещё раз.", "Sin conexión. Revisa tu internet e inténtalo de nuevo."),
    "ACHIEVEMENTS" to
        Translation("ДОСТИЖЕНИЯ", "LOGROS"),
    "Sources" to
        Translation("Источники", "Fuentes"),
    "Last progress" to
        Translation("Последний прогресс", "Último progreso"),
    "Not started yet" to
        Translation("Ещё не начато", "Sin empezar"),
    "Completed" to
        Translation("Завершено", "Completado"),
    "Yes" to
        Translation("Да", "Sí"),
    "Not yet" to
        Translation("Ещё нет", "Todavía no"),
    "Next target" to
        Translation("Следующая цель", "Próximo objetivo"),
    "All levels complete" to
        Translation("Все уровни пройдены", "Todos los niveles completados"),
    "Unlocked" to
        Translation("Открыто", "Desbloqueado"),
    "Completed %1\$s/%2\$s levels" to
        Translation("Пройдено уровней: %1\$s/%2\$s", "Niveles completados: %1\$s/%2\$s"),
    "Level %1\$s/%2\$s" to
        Translation("Уровень %1\$s/%2\$s", "Nivel %1\$s/%2\$s"),
    "%1\$s bpm" to
        Translation("%1\$s уд/мин", "%1\$s lpm"),
    "Box" to
        Translation("Квадрат", "Cuadrada"),
    "Coherent" to
        Translation("Когерентное", "Coherente"),
    "Belly" to
        Translation("Животом", "Abdominal"),
    "Alternate" to
        Translation("Попеременное", "Alterna"),
    "Other" to
        Translation("Другое", "Otra"),
    "Positive" to
        Translation("Хорошее", "Positivo"),
    "Neutral" to
        Translation("Ровное", "Neutral"),
    "Difficult" to
        Translation("Трудное", "Difícil"),
    "Tough" to
        Translation("Трудное", "Difícil"),
    "Good" to
        Translation("Хорошо", "Bien"),
    "The more you journal, the better the AI understands your emotional patterns and can recommend the right technique at the right time." to
        Translation("Чем чаще вы пишете, тем лучше AI понимает ваши эмоции и подбирает технику.", "Cuanto más escribas, mejor entenderá la IA tus emociones y te recomendará la técnica adecuada."),
    "Google Sign-In failed. Please try again." to
        Translation("Не удалось войти через Google. Попробуйте ещё раз.", "No se pudo iniciar sesión con Google. Inténtalo de nuevo."),
    "Unexpected error. Please try again." to
        Translation("Что-то пошло не так. Попробуйте ещё раз.", "Algo salió mal. Inténtalo de nuevo."),
    "%1\$s min" to
        Translation("%1\$s мин", "%1\$s min"),
    "%1\$s cycles" to
        Translation("циклов: %1\$s", "ciclos: %1\$s"),
    "Sleep" to
        Translation("Сон", "Sueño"),
    "Heart" to
        Translation("Пульс", "Pulso"),
    "Latest data date: %1\$s" to
        Translation("Последние данные: %1\$s", "Últimos datos: %1\$s"),
    "just now" to
        Translation("только что", "ahora mismo"),
    "%1\$sm ago" to
        Translation("%1\$s мин назад", "hace %1\$s min"),
    "%1\$sh ago" to
        Translation("%1\$s ч назад", "hace %1\$s h"),
    "%1\$sd ago" to
        Translation("%1\$s дн. назад", "hace %1\$s d"),
    "BMI %1\$s %2\$s" to
        Translation("ИМТ %1\$s %2\$s", "IMC %1\$s %2\$s"),
    "Underweight" to
        Translation("ниже нормы", "bajo peso"),
    "Normal" to
        Translation("норма", "normal"),
    "Overweight" to
        Translation("выше нормы", "sobrepeso"),
    "Obese" to
        Translation("ожирение", "obesidad"),
    "Box Breathing" to
        Translation("Дыхание по квадрату", "Respiración cuadrada"),
    "4-7-8 Breathing" to
        Translation("Дыхание 4-7-8", "Respiración 4-7-8"),
    "Breathing Session" to
        Translation("Занятие", "Sesión de respiración"),
    "Meditation statistics" to
        Translation("Медитация", "Meditación"),
    "Sleep statistics" to
        Translation("Сон", "Sueño"),
    "Short ≤5m" to
        Translation("Короткие ≤5 мин", "Cortas ≤5 min"),
    "Medium 6-15m" to
        Translation("Средние 6–15 мин", "Medias 6-15 min"),
    "Long 16-30m" to
        Translation("Длинные 16–30 мин", "Largas 16-30 min"),
    "Extended 30+m" to
        Translation("Долгие 30+ мин", "Extensas 30+ min"),
    "Session duration" to
        Translation("Длина занятий", "Duración de las sesiones"),
    "avg min" to
        Translation("мин в среднем", "min de media"),
    "Last 7 days" to
        Translation("Последние 7 дней", "Últimos 7 días"),
    "Sessions · 7 days" to
        Translation("Занятия · 7 дней", "Sesiones · 7 días"),
    "Consistency" to
        Translation("Регулярность", "Constancia"),
    "Avg session · 7 days" to
        Translation("Среднее занятие · 7 дней", "Sesión media · 7 días"),
    "Best day · avg %1\$sm" to
        Translation("Лучший день · в среднем %1\$s мин", "Mejor día · media %1\$s min"),
    "Positive mood" to
        Translation("Хорошее настроение", "Ánimo positivo"),
    "%1\$s total" to
        Translation("всего: %1\$s", "total: %1\$s"),
    "Activity · 28 days" to
        Translation("Активность · 28 дней", "Actividad · 28 días"),
    "%1\$s vs 7d" to
        Translation("%1\$s за 7 дней", "%1\$s vs 7 d"),
    "Mood lift" to
        Translation("Настроение растёт", "Mejora del ánimo"),
    "Mood overview" to
        Translation("Настроение", "Estado de ánimo"),
    "Health data" to
        Translation("Данные о здоровье", "Datos de salud"),
    "AVG SLEEP" to
        Translation("СОН", "SUEÑO MEDIO"),
    "AVG HRV" to
        Translation("HRV", "HRV MEDIA"),
    "RESTING HR" to
        Translation("ПУЛЬС В ПОКОЕ", "PULSO EN REPOSO"),
    "RECOVERY" to
        Translation("ВОССТАНОВЛЕНИЕ", "RECUPERACIÓN"),
    "From: %1\$s" to
        Translation("Источник: %1\$s", "Fuente: %1\$s"),
    "EXPLORE" to
        Translation("ЕЩЁ", "EXPLORAR"),
    "Ideal sleep duration" to
        Translation("Идеальная длина сна", "Duración ideal del sueño"),
    "Average" to
        Translation("В среднем", "Media"),
    "Avg" to
        Translation("Среднее", "Media"),
    "Deep" to
        Translation("Глубокий", "Profundo"),
    "Light" to
        Translation("Лёгкий", "Ligero"),
    "Awake" to
        Translation("Без сна", "Despierto"),
    "Stage totals for this period are still too sparse to estimate an ideal duration pattern." to
        Translation("За этот период мало данных о фазах сна, чтобы оценить идеальную длину.", "Aún hay pocos datos de fases en este período para estimar la duración ideal."),
    "Night timeline" to
        Translation("Как прошла ночь", "Cronología de la noche"),
    "Track when you moved through light, deep, REM, and awake phases." to
        Translation("Когда вы были в лёгком, глубоком и REM-сне и когда просыпались.", "Cuándo pasaste por sueño ligero, profundo, REM y vigilia."),
    "Detailed segments are missing, but the nightly schedule and stage totals are still usable." to
        Translation("Подробных данных нет, но время сна и общая длина фаз известны.", "Faltan los detalles, pero el horario y el total de cada fase son válidos."),
    "Fell asleep" to
        Translation("Уснули", "Te dormiste"),
    "Woke up" to
        Translation("Проснулись", "Te despertaste"),
    "Sleep stages" to
        Translation("Фазы сна", "Fases del sueño"),
    "Night metrics" to
        Translation("Показатели ночи", "Métricas de la noche"),
    "Modeled from tonight's duration, stage balance, awake time, and sleeping HR." to
        Translation("Рассчитано по длине сна, фазам, времени без сна и пульсу.", "Calculado a partir de la duración, las fases, el tiempo despierto y el pulso."),
    "Stage summary fallback. Connect a provider with detailed sleep segments to see the full hypnogram." to
        Translation("Это общий итог по фазам. Подключите источник с подробными данными, чтобы увидеть полный график.", "Resumen por fases. Conecta una fuente con más detalle para ver el gráfico completo."),
    "Deep sleep" to
        Translation("Глубокий сон", "Sueño profundo"),
    "Light sleep" to
        Translation("Лёгкий сон", "Sueño ligero"),
    "REM sleep" to
        Translation("REM-сон", "Sueño REM"),
    "Deep sleep ran short tonight. Ease off stimulation late in the evening and protect the first sleep cycle." to
        Translation("Глубокого сна было мало. Вечером избегайте нагрузки и ярких экранов.", "Hubo poco sueño profundo. Evita la estimulación por la noche y cuida el primer ciclo."),
    "REM looked compressed. A steadier sleep window can help cognitive recovery and dream-rich sleep." to
        Translation("REM-сна было мало. Поможет более стабильный режим сна.", "Hubo poco sueño REM. Un horario más estable puede ayudar."),
    "%1\$s dominated the night. That usually means your body had enough uninterrupted time to settle." to
        Translation("Больше всего было: %1\$s. Обычно это значит, что сон был достаточно непрерывным.", "Predominó: %1\$s. Suele indicar que dormiste con pocas interrupciones."),
    "Not enough stage detail to interpret the recovery pattern yet." to
        Translation("Пока мало данных о фазах, чтобы оценить восстановление.", "Aún faltan datos de fases para interpretar la recuperación."),
    "Recovery note" to
        Translation("О восстановлении", "Nota sobre la recuperación"),
    "Strongest signal" to
        Translation("Лучший показатель", "Lo mejor"),
    "Worth watching" to
        Translation("Обратите внимание", "A vigilar"),
    "Sleep score" to
        Translation("Оценка сна", "Puntuación del sueño"),
    "Recovered" to
        Translation("Восстановились", "Recuperado"),
    "Stable" to
        Translation("Стабильно", "Estable"),
    "Needs work" to
        Translation("Можно лучше", "Mejorable"),
    "Sleep interpretation and suggestions" to
        Translation("Разбор сна и советы", "Interpretación y consejos"),
    "Local insight is shown instantly. AI coach only responds when you tap a prompt." to
        Translation("Совет считается на телефоне. AI-тренер отвечает, только если нажать на вопрос.", "El consejo se calcula en el móvil. El coach de IA solo responde si tocas una pregunta."),
    "Was this useful?" to
        Translation("Это полезно?", "¿Te resultó útil?"),
    "Helpful" to
        Translation("Да", "Sí"),
    "Off target" to
        Translation("Нет", "No"),
    "%1\$s vs last month" to
        Translation("%1\$s к прошлому месяцу", "%1\$s vs el mes pasado"),
    "%1\$s vs last week" to
        Translation("%1\$s к прошлой неделе", "%1\$s vs la semana pasada"),
    "Excellent recovery" to
        Translation("Отличное восстановление", "Recuperación excelente"),
    "Good rhythm" to
        Translation("Хороший ритм", "Buen ritmo"),
    "Mixed sleep" to
        Translation("Сон неровный", "Sueño irregular"),
    "Poor sleep quality" to
        Translation("Сон слабый", "Mala calidad del sueño"),
    "Average for users your age" to
        Translation("В среднем для вашего возраста", "Media de tu edad"),
    "Not enough scored nights yet to draw a trend for this period." to
        Translation("Пока мало ночей с оценкой, чтобы построить график.", "Aún hay pocas noches puntuadas para ver la tendencia."),
    "Reference %1\$s" to
        Translation("Обычно %1\$s", "Referencia %1\$s"),
    "Sleep debt" to
        Translation("Недосып", "Falta de sueño"),
    "No trend" to
        Translation("Нет данных", "Sin tendencia"),
    "Recovery" to
        Translation("Восстановление", "Recuperación"),
    "Avg duration" to
        Translation("Средняя длина", "Duración media"),
    "Avg score" to
        Translation("Средняя оценка", "Puntuación media"),
    "Wake regularity" to
        Translation("Регулярность подъёма", "Regularidad al despertar"),
    "Bedtime regularity" to
        Translation("Регулярность отбоя", "Regularidad al acostarse"),
    "Night overview - %1\$s" to
        Translation("Ночь · %1\$s", "Noche · %1\$s"),
    "Bedtime" to
        Translation("Отбой", "Hora de dormir"),
    "Wake-up" to
        Translation("Подъём", "Hora de despertar"),
    "Sleeping HR" to
        Translation("Пульс во сне", "Pulso al dormir"),
    "No data" to
        Translation("Нет данных", "Sin datos"),
    "Weekly sleep" to
        Translation("Сон за неделю", "Sueño semanal"),
    "Monthly sleep" to
        Translation("Сон за месяц", "Sueño mensual"),
    "Avg bedtime" to
        Translation("Обычный отбой", "Hora media de dormir"),
    "Avg wake-up" to
        Translation("Обычный подъём", "Hora media de despertar"),
    "Regularity" to
        Translation("Регулярность", "Regularidad"),
    "7-day avg" to
        Translation("среднее за 7 дней", "media de 7 días"),
    "last week" to
        Translation("прошлая неделя", "semana pasada"),
    "last month" to
        Translation("прошлый месяц", "mes pasado"),
    "On par with %1\$s" to
        Translation("Столько же, как %1\$s", "Igual que %1\$s"),
    "%1\$s vs %2\$s" to
        Translation("%1\$s · %2\$s", "%1\$s vs %2\$s"),
    "Ahead by %1\$sm" to
        Translation("Больше на %1\$s мин", "%1\$s min más"),
    "Behind by %1\$sm" to
        Translation("Меньше на %1\$s мин", "%1\$s min menos"),
    "Near baseline" to
        Translation("Как обычно", "Como siempre"),
    "Regular" to
        Translation("Регулярно", "Regular"),
    "Irregular" to
        Translation("Нерегулярно", "Irregular"),
    "Unknown" to
        Translation("Нет данных", "Desconocido"),
    "Excellent" to
        Translation("Отлично", "Excelente"),
    "Fair" to
        Translation("Средне", "Regular"),
    "Poor" to
        Translation("Слабо", "Flojo"),
    "Help me build an earlier bedtime routine" to
        Translation("Помоги ложиться раньше", "Ayúdame a acostarme antes"),
    "How can I increase deep sleep?" to
        Translation("Как увеличить глубокий сон?", "¿Cómo aumento el sueño profundo?"),
    "How do I stabilize my wake-up time?" to
        Translation("Как вставать в одно время?", "¿Cómo despierto siempre a la misma hora?"),
    "Suggest a breathing technique before sleep" to
        Translation("Посоветуй дыхание перед сном", "Sugiere una respiración antes de dormir"),
    "Why is my sleep quality dropping?" to
        Translation("Почему я сплю хуже?", "¿Por qué duermo peor?"),
    "%1\$s hrs" to
        Translation("%1\$s ч", "%1\$s h"),
    "%1\$s hrs %2\$s mins" to
        Translation("%1\$s ч %2\$s мин", "%1\$s h %2\$s min"),
    "Could not publish the post. Try again." to
        Translation("Не удалось опубликовать пост. Попробуйте ещё раз.", "No se pudo publicar. Inténtalo de nuevo."),
    "Report submitted. Thank you." to
        Translation("Жалоба отправлена. Спасибо.", "Denuncia enviada. Gracias."),
    "Could not submit report. Try again." to
        Translation("Не удалось отправить жалобу. Попробуйте ещё раз.", "No se pudo enviar la denuncia. Inténtalo de nuevo."),
    "User blocked. You won't see their posts." to
        Translation("Пользователь заблокирован. Его посты больше не видны.", "Usuario bloqueado. Ya no verás sus publicaciones."),
    "Could not block user. Try again." to
        Translation("Не удалось заблокировать. Попробуйте ещё раз.", "No se pudo bloquear. Inténtalo de nuevo."),
    "Could not delete the post. Try again." to
        Translation("Не удалось удалить пост. Попробуйте ещё раз.", "No se pudo eliminar la publicación. Inténtalo de nuevo."),
    "Could not load comments. Try again." to
        Translation("Не удалось загрузить комментарии. Попробуйте ещё раз.", "No se pudieron cargar los comentarios. Inténtalo de nuevo."),
    "Could not send the comment. Try again." to
        Translation("Не удалось отправить комментарий. Попробуйте ещё раз.", "No se pudo enviar el comentario. Inténtalo de nuevo."),
    "Could not delete the comment. Try again." to
        Translation("Не удалось удалить комментарий. Попробуйте ещё раз.", "No se pudo eliminar el comentario. Inténtalo de nuevo."),
    "Server error %1\$s" to
        Translation("Ошибка сервера %1\$s", "Error del servidor %1\$s"),
    "Network error" to
        Translation("Нет связи", "Sin conexión"),
    "Network error loading profile" to
        Translation("Не удалось загрузить профиль", "No se pudo cargar el perfil"),
    "Network error loading challenges" to
        Translation("Не удалось загрузить челленджи", "No se pudieron cargar los retos"),
    "Health Connect is not available on this device." to
        Translation("Health Connect недоступен на этом телефоне.", "Health Connect no está disponible en este dispositivo."),
    "Health Connect permissions not granted. Check app settings." to
        Translation("Нет доступа к Health Connect. Проверьте настройки приложения.", "Sin permiso de Health Connect. Revisa los ajustes de la app."),
    "Sync failed" to
        Translation("Не удалось синхронизировать", "Error al sincronizar"),
    "This track is unavailable. Try another one." to
        Translation("Этот трек недоступен. Попробуйте другой.", "Esta pista no está disponible. Prueba otra."),
    "Favourite technique" to
        Translation("Любимая техника", "Técnica favorita"),
    "%1\$s is your go-to. Sessions: %2\$s." to
        Translation("Чаще всего вы выбираете: %1\$s. Занятий: %2\$s.", "La que más usas: %1\$s. Sesiones: %2\$s."),
    "Best time of day" to
        Translation("Лучшее время дня", "Mejor momento del día"),
    "You practise most often: %1\$s. Keep that rhythm!" to
        Translation("Чаще всего вы занимаетесь: %1\$s. Так держать!", "Practicas sobre todo: %1\$s. ¡Sigue así!"),
    "morning" to
        Translation("утром", "por la mañana"),
    "afternoon" to
        Translation("днём", "por la tarde"),
    "evening" to
        Translation("вечером", "al anochecer"),
    "night" to
        Translation("ночью", "por la noche"),
    "Average mood change per session: %1\$s pts." to
        Translation("Настроение за занятие меняется в среднем на %1\$s балла.", "Cambio medio del ánimo por sesión: %1\$s puntos."),
    "Calmness improving" to
        Translation("Спокойствие растёт", "Más calma"),
    "Your calmness score has grown +%1\$s pts over time!" to
        Translation("Оценка спокойствия выросла на %1\$s балла!", "¡Tu calma ha subido %1\$s puntos!"),
    "Daily sleep insight: connect sleep data to start building your nightly baseline." to
        Translation("Подключите данные о сне, чтобы видеть свою норму.", "Conecta tus datos de sueño para ver tu referencia."),
    "Daily sleep insight: your recent sleep is holding near %1\$s. Keep bedtime consistent." to
        Translation("В последнее время вы спите около %1\$s. Ложитесь в одно и то же время.", "Últimamente duermes unas %1\$s. Mantén tu hora de dormir."),
    "Daily sleep insight: you're averaging %1\$s. Aim for a slightly earlier wind-down tonight." to
        Translation("В среднем вы спите %1\$s. Попробуйте сегодня лечь чуть раньше.", "Duermes %1\$s de media. Intenta acostarte un poco antes hoy."),
    "Daily sleep insight: last night landed at %1\$s. Try to repeat the same sleep window." to
        Translation("Прошлой ночью вы спали %1\$s. Постарайтесь повторить этот режим.", "Anoche dormiste %1\$s. Intenta repetir ese horario."),
    "You slept less than 6 hours. Try moving bedtime earlier tonight." to
        Translation("Вы спали меньше 6 часов. Попробуйте сегодня лечь раньше.", "Dormiste menos de 6 horas. Intenta acostarte antes hoy."),
    "Deep sleep was limited. Reduce screens and stimulation during the last hour before bed." to
        Translation("Глубокого сна было мало. За час до сна уберите экраны.", "Hubo poco sueño profundo. Evita las pantallas una hora antes de dormir."),
    "Your sleep schedule looks irregular. A more consistent wake-up time should help recovery." to
        Translation("Режим сна неровный. Поможет вставать в одно и то же время.", "Tu horario es irregular. Despertarte siempre a la misma hora ayudará."),
    "Sleep quality looks strong. Keep the same sleep window and pre-bed routine." to
        Translation("Вы хорошо спите. Сохраняйте этот режим.", "Duermes bien. Mantén el mismo horario y rutina."),
    "Sleep was decent overall. A slightly earlier wind-down could improve recovery." to
        Translation("Сон в целом неплохой. Попробуйте готовиться ко сну чуть раньше.", "El sueño fue aceptable. Relajarte un poco antes puede ayudar."),
    "Fragmented" to
        Translation("Прерывистый", "Fragmentado"),
    "Interrupted" to
        Translation("С пробуждениями", "Interrumpido"),
    "On target" to
        Translation("В норме", "En el objetivo"),
    "Slightly short" to
        Translation("Чуть мало", "Algo corto"),
    "Sleep efficiency" to
        Translation("Эффективность сна", "Eficiencia del sueño"),
    "Efficient" to
        Translation("Высокая", "Alta"),
    "Okay" to
        Translation("Средняя", "Media"),
    "Low" to
        Translation("Низкая", "Baja"),
    "Duration vs target" to
        Translation("Длина и цель", "Duración y objetivo"),
    "Continuity" to
        Translation("Непрерывность", "Continuidad"),
    "%1\$s awake segments" to
        Translation("пробуждений: %1\$s", "despertares: %1\$s"),
    "%1\$s min awake" to
        Translation("без сна %1\$s мин", "%1\$s min despierto"),
    "No stage data" to
        Translation("Нет данных о фазах", "Sin datos de fases"),
    "REM balance" to
        Translation("Доля REM-сна", "Equilibrio REM"),
    "Unavailable" to
        Translation("Нет данных", "No disponible"),
    "Calm" to
        Translation("Спокойный", "Tranquilo"),
    "Elevated" to
        Translation("Повышенный", "Elevado"),
    "High" to
        Translation("Высокий", "Alto"),
    "Blends duration, deep sleep, REM share, and awake time into one nightly recovery signal." to
        Translation("Общая оценка по длине сна, глубокому и REM-сну и времени без сна.", "Combina duración, sueño profundo, REM y tiempo despierto en una sola señal."),
    "Estimated from time asleep vs awake-in-bed. Lower values usually mean a more broken night." to
        Translation("Доля сна от времени в кровати. Чем ниже, тем чаще вы просыпались.", "Tiempo dormido frente al tiempo en la cama. Un valor bajo indica una noche con cortes."),
    "Compared with an 8-hour target so you can see whether the night paid down or added sleep debt." to
        Translation("Сравнение с целью в 8 часов.", "Comparado con un objetivo de 8 horas."),
    "Derived from awake minutes and visible awake segments. Stable nights usually improve recovery quality." to
        Translation("По числу и длине пробуждений. После спокойной ночи легче восстановиться.", "Según los minutos despierto y los despertares. Las noches estables ayudan a recuperarse."),
    "Deep sleep is the most physically restorative phase. Around 15-25% is a strong range for many nights." to
        Translation("В глубоком сне тело восстанавливается лучше всего. Обычно это 15–25% ночи.", "Es la fase más reparadora para el cuerpo. Lo habitual es un 15-25 %."),
    "REM supports mental recovery and memory processing. Too little REM can follow short or irregular nights." to
        Translation("REM-сон важен для памяти и отдыха мозга. Его меньше после коротких ночей.", "El sueño REM ayuda a la memoria y al descanso mental. Baja tras noches cortas o irregulares."),
    "Heart-rate data was not recorded for this night." to
        Translation("Пульс этой ночью не записан.", "No se registró el pulso esta noche."),
    "A lower sleeping heart rate often points to calmer recovery, assuming the value is typical for you." to
        Translation("Более низкий пульс во сне часто говорит о спокойном отдыхе, если для вас он обычный.", "Un pulso más bajo al dormir suele indicar mejor descanso, si es normal en ti."),
    "All" to
        Translation("Все", "Todo"),
    "Experience" to
        Translation("Опыт", "Experiencia"),
    "Question" to
        Translation("Вопрос", "Pregunta"),
    "Achievement" to
        Translation("Достижение", "Logro"),
    "Tip" to
        Translation("Совет", "Consejo"),
    "Be the first to share!" to
        Translation("Поделитесь первым!", "¡Sé el primero en compartir!"),
    "%1\$s spots" to
        Translation("мест: %1\$s", "lugares: %1\$s"),
    "%1\$s countries" to
        Translation("стран: %1\$s", "países: %1\$s"),
    "Add the first breathing place for this technique." to
        Translation("Добавьте первое место для этой техники.", "Añade el primer lugar para esta técnica."),
    "Meditation spot" to
        Translation("Место для медитации", "Lugar de meditación"),
    "Anonymous" to
        Translation("Аноним", "Anónimo"),
    "by %1\$s" to
        Translation("автор: %1\$s", "por %1\$s"),
    "%1\$s likes" to
        Translation("лайков: %1\$s", "me gusta: %1\$s"),
    "Location unavailable" to
        Translation("Местоположение недоступно", "Ubicación no disponible"),
    "Permission denied" to
        Translation("Нет доступа к местоположению", "Permiso denegado"),
    "Add meditation spot" to
        Translation("Добавить место", "Añadir lugar"),
    "No location set" to
        Translation("Место не выбрано", "Sin ubicación"),
    "Morning" to
        Translation("Утро", "Mañana"),
    "Daily Reminders" to
        Translation("Напоминания", "Recordatorios diarios"),
    "Daily breathing exercise reminders" to
        Translation("Напоминания о дыхании", "Recordatorios para respirar"),
    "Please check your details and try again." to
        Translation("Проверьте данные и попробуйте ещё раз.", "Revisa tus datos e inténtalo de nuevo."),
    "An account with this email already exists." to
        Translation("Аккаунт с этим email уже есть.", "Ya existe una cuenta con este correo."),
    "Please check your inputs and try again." to
        Translation("Проверьте данные и попробуйте ещё раз.", "Revisa los datos e inténtalo de nuevo."),
    "Email or password is incorrect." to
        Translation("Неверный email или пароль.", "El correo o la contraseña no son correctos."),
    "Login failed" to
        Translation("Не удалось войти", "No se pudo iniciar sesión"),
    "Registration failed" to
        Translation("Не удалось создать аккаунт", "No se pudo crear la cuenta"),
    "Failed to load health data" to
        Translation("Не удалось загрузить данные о здоровье", "No se pudieron cargar los datos de salud"),
    "Unknown error loading challenges" to
        Translation("Не удалось загрузить челленджи", "No se pudieron cargar los retos"),
    "Unknown error loading my challenges" to
        Translation("Не удалось загрузить ваши челленджи", "No se pudieron cargar tus retos"),
    "Unknown error loading recommendation" to
        Translation("Не удалось загрузить рекомендацию", "No se pudo cargar la recomendación"),
    "Failed to join challenge" to
        Translation("Не удалось начать челлендж", "No se pudo empezar el reto"),
    "Failed to check in" to
        Translation("Не удалось отметиться", "No se pudo registrar"),
    "Failed to abandon challenge" to
        Translation("Не удалось выйти из челленджа", "No se pudo abandonar el reto"),
    "Globe with meditation places" to
        Translation("Глобус с местами для медитации", "Globo con lugares de meditación"),
    "Tap the globe to choose a place" to
        Translation("Выберите место на глобусе", "Toca el lugar en el globo"),
    "Pinch to zoom in for accuracy" to
        Translation("Двумя пальцами можно приблизить", "Acerca con dos dedos"),
    "Tap again to open" to
        Translation("Нажмите ещё раз, чтобы открыть", "Toca otra vez para abrir"),
    "Sign in to add a place." to
        Translation("Войдите, чтобы добавить место.", "Inicia sesión para añadir un lugar."),
    "Could not add the place. Try again." to
        Translation("Не удалось добавить место. Попробуйте ещё раз.", "No se pudo añadir el lugar. Inténtalo de nuevo."),
    "Connect a pulse sensor" to
        Translation("Подключить датчик пульса", "Conectar sensor de pulso"),
    "Waiting for the pulse…" to
        Translation("Ждём пульс…", "Esperando el pulso…"),
    "Connecting…" to
        Translation("Подключаемся…", "Conectando…"),
    "Sensor disconnected" to
        Translation("Датчик отключился", "Sensor desconectado"),
    "Live pulse" to
        Translation("Пульс сейчас", "Pulso en vivo"),
    "Works with chest straps, arm bands and watches that broadcast heart rate over Bluetooth. Your pulse is only shown here: it is not saved or sent anywhere." to
        Translation("Подойдут нагрудный датчик, браслет на руку или часы, которые передают пульс по Bluetooth. Пульс только показывается здесь: он не сохраняется и никуда не отправляется.", "Funciona con bandas de pecho, brazaletes y relojes que transmiten el pulso por Bluetooth. Tu pulso solo se muestra aquí: no se guarda ni se envía."),
    "Bluetooth access is needed to find the sensor." to
        Translation("Чтобы найти датчик, нужен доступ к Bluetooth.", "Se necesita acceso a Bluetooth para encontrar el sensor."),
    "Bluetooth is off." to
        Translation("Bluetooth выключен.", "El Bluetooth está apagado."),
    "Searching. Put the sensor on so it wakes up." to
        Translation("Ищем. Наденьте датчик, чтобы он включился.", "Buscando. Ponte el sensor para que se active."),
    "No sensors found. Put the sensor on and disconnect it from other apps." to
        Translation("Датчики не найдены. Наденьте датчик и отключите его от других приложений.", "No se encontraron sensores. Póntelo y desconéctalo de otras apps."),
    "Could not connect. Try again." to
        Translation("Не удалось подключиться. Попробуйте ещё раз.", "No se pudo conectar. Inténtalo de nuevo."),
    "Connect" to
        Translation("Подключить", "Conectar"),
    "Find a sensor" to
        Translation("Найти датчик", "Buscar sensor"),
    "Search again" to
        Translation("Искать ещё раз", "Buscar de nuevo"),
    "Open app settings" to
        Translation("Открыть настройки приложения", "Abrir ajustes de la app"),
    "No signal. Check that the sensor touches the skin." to
        Translation("Нет сигнала. Проверьте, что датчик касается кожи.", "Sin señal. Comprueba que el sensor toca la piel."),
    "Lowest" to
        Translation("Минимум", "Mínimo"),
    "Highest" to
        Translation("Максимум", "Máximo"),
    "Disconnect" to
        Translation("Отключить", "Desconectar"),
    "At rest" to
        Translation("В покое", "En reposo"),
    "Calm pulse" to
        Translation("Спокойный", "Tranquilo"),
    "Raised" to
        Translation("Повышенный", "Elevado"),
    "High pulse" to
        Translation("Высокий", "Alto"),
    "Very high" to
        Translation("Очень высокий", "Muy alto"),
    "Pulse: %1\$s → %2\$s bpm" to
        Translation("Пульс: %1\$s → %2\$s уд/мин", "Pulso: %1\$s → %2\$s lpm"),
    "%1\$sh %2\$sm" to
        Translation("%1\$s ч %2\$s мин", "%1\$s h %2\$s min"),
    "%1\$sm %2\$ss" to
        Translation("%1\$s мин %2\$s с", "%1\$s min %2\$s s"),
    "%1\$sh" to
        Translation("%1\$s ч", "%1\$s h"),
    "%1\$sm" to
        Translation("%1\$s мин", "%1\$s min"),
    "%1\$sd" to
        Translation("%1\$s дн.", "%1\$s d"),
    "%1\$ss" to
        Translation("%1\$s с", "%1\$s s"),
    "%1\$sms" to
        Translation("%1\$s мс", "%1\$s ms"),
    "Sign in to send health data to your account." to
        Translation("Войдите, чтобы отправить данные о здоровье в аккаунт.", "Inicia sesión para enviar tus datos de salud a tu cuenta."),
    "Day" to
        Translation("День", "Día"),
    "Week" to
        Translation("Неделя", "Semana"),
    "Month" to
        Translation("Месяц", "Mes"),
    // Password reset (email → 6-digit code → new password)
    "Enter the email of your account. We'll send a 6-digit code to it." to
        Translation("Введите email аккаунта — мы отправим на него код из 6 цифр.", "Escribe el correo de tu cuenta: te enviaremos un código de 6 dígitos."),
    "Signed up with Google? Just tap \"Sign in with Google\": no password needed." to
        Translation("Регистрировались через Google? Просто нажмите «Войти через Google» — пароль не нужен.", "¿Te registraste con Google? Toca «Iniciar sesión con Google»: no necesitas contraseña."),
    "We sent a code to %1\$s. Check your inbox and spam folder." to
        Translation("Мы отправили код на %1\$s. Проверьте почту и папку «Спам».", "Enviamos un código a %1\$s. Revisa tu bandeja de entrada y el spam."),
    "Code from the email" to
        Translation("Код из письма", "Código del correo"),
    "Change email" to
        Translation("Изменить email", "Cambiar correo"),
    "Send again" to
        Translation("Отправить ещё раз", "Enviar de nuevo"),
    "Send again in %1\$d s" to
        Translation("Отправить ещё раз через %1\$d с", "Reenviar en %1\$d s"),
    "Code accepted. Choose a new password: at least 8 characters." to
        Translation("Код подтверждён. Придумайте новый пароль — не меньше 8 символов.", "Código aceptado. Elige una contraseña nueva: al menos 8 caracteres."),
    "New password" to
        Translation("Новый пароль", "Nueva contraseña"),
    "Send code" to
        Translation("Отправить код", "Enviar código"),
    "Next" to
        Translation("Далее", "Siguiente"),
    "Save and sign in" to
        Translation("Сохранить и войти", "Guardar y entrar"),
    "Wrong code. Attempts left: %1\$d" to
        Translation("Неверный код. Осталось попыток: %1\$d", "Código incorrecto. Intentos restantes: %1\$d"),
    "This code is not right. Check the email and try again." to
        Translation("Неверный код. Проверьте письмо и попробуйте ещё раз.", "El código no es correcto. Revisa el correo e inténtalo de nuevo."),
    "This code has expired. Ask for a new one." to
        Translation("Срок действия кода истёк. Запросите новый.", "El código ha caducado. Pide uno nuevo."),
    "Too many wrong codes. Ask for a new one." to
        Translation("Слишком много неверных попыток. Запросите новый код.", "Demasiados códigos incorrectos. Pide uno nuevo."),
    "The password needs at least 8 characters." to
        Translation("Пароль должен быть не короче 8 символов.", "La contraseña necesita al menos 8 caracteres."),
    "Too many attempts. Please wait a few minutes." to
        Translation("Слишком много попыток. Подождите несколько минут.", "Demasiados intentos. Espera unos minutos."),
    "We couldn't send the email. Please try again in a few minutes." to
        Translation("Не удалось отправить письмо. Попробуйте ещё раз через несколько минут.", "No pudimos enviar el correo. Inténtalo de nuevo en unos minutos."),
    "Something went wrong. Please try again." to
        Translation("Что-то пошло не так. Попробуйте ещё раз.", "Algo salió mal. Inténtalo de nuevo."),
    "Change password" to
        Translation("Сменить пароль", "Cambiar contraseña"),
    "Current password" to
        Translation("Текущий пароль", "Contraseña actual"),
    "Password changed." to
        Translation("Пароль изменён.", "Contraseña cambiada."),
    "The current password is wrong." to
        Translation("Текущий пароль неверный.", "La contraseña actual no es correcta."),
    "You sign in with Google, so this account has no password." to
        Translation("Вы входите через Google, у этого аккаунта нет пароля.", "Entras con Google, así que esta cuenta no tiene contraseña."),
    "At least 8 characters. Forgot the current one? Sign out and tap \"Forgot your password?\"." to
        Translation(
            "Не короче 8 символов. Забыли текущий? Выйдите и нажмите «Забыли пароль?».",
            "Al menos 8 caracteres. ¿Olvidaste la actual? Cierra sesión y toca «¿Olvidaste tu contraseña?».",
        ),
    "Save" to
        Translation("Сохранить", "Guardar"),
    "Google sign-in failed. Please try again." to
        Translation("Не удалось войти через Google. Попробуйте ещё раз.", "No se pudo entrar con Google. Inténtalo de nuevo."),
    "Sign-in failed. Please try again." to
        Translation("Не удалось войти. Попробуйте ещё раз.", "No se pudo iniciar sesión. Inténtalo de nuevo."),
    "This email may already have an account. Try signing in instead." to
        Translation("Возможно, с этим email уже есть аккаунт. Попробуйте войти.", "Puede que este correo ya tenga una cuenta. Prueba a iniciar sesión."),
    "Too many attempts. Please wait a moment." to
        Translation("Слишком много попыток. Подождите немного.", "Demasiados intentos. Espera un momento."),
    "Password must be at least 8 characters" to
        Translation("Пароль должен быть не короче 8 символов", "La contraseña debe tener al menos 8 caracteres"),
    "Valid email required" to
        Translation("Введите правильный email", "Introduce un correo válido"),
    "Server error. Please try again later." to
        Translation("Ошибка сервера. Попробуйте позже.", "Error del servidor. Inténtalo más tarde."),
    "Changes saved." to
        Translation("Изменения сохранены.", "Cambios guardados."),
    "Could not save. Try again later." to
        Translation("Не удалось сохранить. Попробуйте позже.", "No se pudo guardar. Inténtalo más tarde."),
    "Could not load your profile. Try again later." to
        Translation("Не удалось загрузить профиль. Попробуйте позже.", "No se pudo cargar tu perfil. Inténtalo más tarde."),
    "Could not load challenges. Try again later." to
        Translation("Не удалось загрузить челленджи. Попробуйте позже.", "No se pudieron cargar los retos. Inténtalo más tarde."),
    "That did not work. Try again later." to
        Translation("Не получилось. Попробуйте позже.", "No funcionó. Inténtalo más tarde."),
    "Badges" to
        Translation("Значки", "Insignias"),
    "The same badges as on the website." to
        Translation("Те же значки, что и на сайте.", "Las mismas insignias que en la web."),
    "First Breath" to
        Translation("Первый вдох", "Primer respiro"),
    "Complete your first session" to
        Translation("Пройдите первое занятие", "Completa tu primera sesión"),
    "Getting Started" to
        Translation("Начало положено", "Primeros pasos"),
    "5 sessions completed" to
        Translation("5 занятий", "5 sesiones"),
    "Dedicated" to
        Translation("Увлечённость", "Constancia"),
    "10 sessions completed" to
        Translation("10 занятий", "10 sesiones"),
    "Committed" to
        Translation("Преданность", "Compromiso"),
    "50 sessions completed" to
        Translation("50 занятий", "50 sesiones"),
    "Century" to
        Translation("Сотня", "Centenario"),
    "100 sessions completed" to
        Translation("100 занятий", "100 sesiones"),
    "Warming Up" to
        Translation("Разминка", "Calentando"),
    "3-day streak" to
        Translation("3 дня подряд", "3 días seguidos"),
    "Week Warrior" to
        Translation("Неделя подряд", "Semana completa"),
    "7-day streak" to
        Translation("7 дней подряд", "7 días seguidos"),
    "Monthly Master" to
        Translation("Месяц подряд", "Mes completo"),
    "30-day streak" to
        Translation("30 дней подряд", "30 días seguidos"),
    "Deep Diver" to
        Translation("Глубокое погружение", "Inmersión profunda"),
    "A session lasting 20+ minutes" to
        Translation("Занятие дольше 20 минут", "Una sesión de más de 20 minutos"),
    "Early Bird" to
        Translation("Ранняя пташка", "Madrugador"),
    "Session before 7 AM" to
        Translation("Занятие до 7 утра", "Sesión antes de las 7"),
    "Night Owl" to
        Translation("Сова", "Noctámbulo"),
    "Session after 11 PM" to
        Translation("Занятие после 23:00", "Sesión después de las 23:00"),
    "Mood Boost" to
        Translation("Настроение вверх", "Ánimo arriba"),
    "Mood improved by 3+ points after a session" to
        Translation("Настроение выросло на 3+ балла за занятие", "El ánimo subió 3+ puntos en una sesión"),
    "No connection. Check the internet and try again." to
        Translation("Нет связи. Проверьте интернет и попробуйте ещё раз.", "Sin conexión. Revisa internet e inténtalo de nuevo."),
    "Could not read your sessions." to
        Translation("Не удалось прочитать ваши занятия.", "No se pudieron leer tus sesiones."),
    "Could not disconnect. Try again." to
        Translation("Не удалось отключить. Попробуйте ещё раз.", "No se pudo desconectar. Inténtalo de nuevo."),
    "Place deleted." to
        Translation("Место удалено.", "Lugar eliminado."),
    "Could not delete the place. Try again." to
        Translation("Не удалось удалить место. Попробуйте ещё раз.", "No se pudo eliminar el lugar. Inténtalo de nuevo."),
    "Delete my place" to
        Translation("Удалить моё место", "Eliminar mi lugar"),
    "Delete this place?" to
        Translation("Удалить это место?", "¿Eliminar este lugar?"),
    "It disappears from the globe for everyone." to
        Translation("Оно исчезнет с глобуса у всех.", "Desaparecerá del globo para todos."),
    "Delete" to
        Translation("Удалить", "Eliminar"),
    "Add a session" to
        Translation("Добавить занятие", "Añadir sesión"),
    "For breathing you did without the app. It counts in your statistics and on the website." to
        Translation("Для дыхания без приложения. Занятие попадёт в статистику и на сайт.", "Para respiraciones sin la app. Cuenta en tus estadísticas y en la web."),
    "Technique" to
        Translation("Техника", "Técnica"),
    "Today" to
        Translation("Сегодня", "Hoy"),
    "Yesterday" to
        Translation("Вчера", "Ayer"),
    "Time" to
        Translation("Время", "Hora"),
    "This time has not come yet today." to
        Translation("Это время сегодня ещё не наступило.", "Esa hora aún no ha llegado hoy."),
    "Length" to
        Translation("Длительность", "Duración"),
    "Mood before" to
        Translation("Настроение до", "Ánimo antes"),
    "Mood after" to
        Translation("Настроение после", "Ánimo después"),
    "Notes (optional)" to
        Translation("Заметки (необязательно)", "Notas (opcional)"),
    "Save session" to
        Translation("Сохранить занятие", "Guardar sesión"),
    "Could not like the comment. Try again." to
        Translation("Не удалось поставить лайк. Попробуйте ещё раз.", "No se pudo dar me gusta. Inténtalo de nuevo."),
    "Show all posts" to
        Translation("Показать все посты", "Mostrar todas las publicaciones"),
    "Show posts with this tag" to
        Translation("Показать посты с этим тегом", "Mostrar publicaciones con esta etiqueta"),
    "Like" to
        Translation("Нравится", "Me gusta"),
    "Unlike" to
        Translation("Убрать лайк", "Quitar me gusta"),
    "Could not like the place. Try again." to
        Translation("Не удалось поставить лайк. Попробуйте ещё раз.", "No se pudo dar me gusta. Inténtalo de nuevo."),
    "Could not like the post. Try again." to
        Translation("Не удалось поставить лайк. Попробуйте ещё раз.", "No se pudo dar me gusta. Inténtalo de nuevo."),

    // Challenge titles come from the server in English (see challengeTitle)
    "Box Breathing — 7 Days" to
        Translation("Квадратное дыхание — 7 дней", "Respiración cuadrada — 7 días"),
    "Morning Ritual — 7 Days" to
        Translation("Утренний ритуал — 7 дней", "Ritual matutino — 7 días"),
    "Sleep Reset — 7 Days" to
        Translation("Перезагрузка сна — 7 дней", "Reinicio del sueño — 7 días"),
    "Box Breathing — 21 Days" to
        Translation("Квадратное дыхание — 21 день", "Respiración cuadrada — 21 días"),
    "Anxiety Buster — 21 Days" to
        Translation("Прощай, тревога — 21 день", "Adiós, ansiedad — 21 días"),
    "Energy Boost — 21 Days" to
        Translation("Заряд энергии — 21 день", "Impulso de energía — 21 días"),
    // The server's own reasons when its AI can't pick a challenge
    "A great starting point for any breathing goal." to
        Translation("Отличное начало для любой дыхательной цели.", "Un gran punto de partida para cualquier objetivo de respiración."),
    "A great starting point for any goal." to
        Translation("Отличное начало для любой цели.", "Un gran punto de partida para cualquier objetivo."),
    // Session feedback and journal
    "Mood %1\$s→%2\$s" to
        Translation("Настроение %1\$s→%2\$s", "Ánimo %1\$s→%2\$s"),
    "Feelings: %1\$s" to
        Translation("Самочувствие: %1\$s", "Sensaciones: %1\$s"),
    // Achievement sources
    "App sessions" to
        Translation("Занятия в приложении", "Sesiones en la app"),
    "Website sessions" to
        Translation("Занятия на сайте", "Sesiones en la web"),
    "Wearables" to
        Translation("Носимые устройства", "Dispositivos vestibles"),
    "App and website" to
        Translation("Приложение и сайт", "App y web"),
    // Music genres
    "Meditation" to
        Translation("Медитация", "Meditación"),
    "Ambient" to
        Translation("Эмбиент", "Ambient"),
    "Relaxation" to
        Translation("Релакс", "Relajación"),
    "Chill Out" to
        Translation("Чилаут", "Chill out"),
    "Lounge" to
        Translation("Лаунж", "Lounge"),
    "The AI coach is unavailable right now. Please try again later." to
        Translation("AI-тренер сейчас недоступен. Попробуйте позже.", "El coach de IA no está disponible ahora. Inténtalo más tarde."),
    "Premium" to
        Translation("Премиум", "Premium"),
    "Premium forever" to
        Translation("Премиум навсегда", "Premium para siempre"),
    "Get Premium" to
        Translation("Получить Премиум", "Obtener Premium"),
    "Active" to
        Translation("Активен", "Activo"),
    "The price of one cup of coffee. Once, forever, no subscriptions." to
        Translation("Цена одной чашки кофе. Один раз, навсегда, без подписок.", "El precio de una taza de café. Una vez, para siempre, sin suscripciones."),
    "Unlimited AI coach" to
        Translation("AI-тренер без лимита", "Coach de IA sin límite"),
    "Talk as much as you need. Free accounts get 5 messages a day." to
        Translation("Общайтесь сколько нужно. Бесплатно — 5 сообщений в день.", "Habla todo lo que necesites. La versión gratuita tiene 5 mensajes al día."),
    "Sleep stories" to
        Translation("Истории для сна", "Historias para dormir"),
    "A new calm story every night, read aloud." to
        Translation("Каждый вечер новая спокойная история, прочитанная вслух.", "Cada noche una nueva historia tranquila, leída en voz alta."),
    "AI insights from your diary" to
        Translation("AI-разбор дневника", "Análisis de IA de tu diario"),
    "Themes and mood in your notes, explained." to
        Translation("Темы и настроение ваших заметок — понятным языком.", "Temas y estado de ánimo de tus notas, explicados."),
    "Buy for %1\$s" to
        Translation("Купить за %1\$s", "Comprar por %1\$s"),
    "Restore purchase" to
        Translation("Восстановить покупку", "Restaurar compra"),
    "Payment through Google Play. One time, no subscription, nothing charged later." to
        Translation("Оплата через Google Play. Один раз, без подписки, больше ничего не спишется.", "Pago con Google Play. Una sola vez, sin suscripción, sin cobros posteriores."),
    "Premium is active. Thank you!" to
        Translation("Премиум активен. Спасибо!", "Premium está activo. ¡Gracias!"),
    "Your payment is waiting for confirmation. Premium turns on as soon as it goes through." to
        Translation("Платёж ожидает подтверждения. Премиум включится, как только он пройдёт.", "Tu pago está pendiente de confirmación. Premium se activará en cuanto se complete."),
    "This purchase belongs to another Breathe account. Sign in with that account." to
        Translation("Эта покупка привязана к другому аккаунту Breathe. Войдите в тот аккаунт.", "Esta compra pertenece a otra cuenta de Breathe. Inicia sesión con esa cuenta."),
    "No purchase found on this Google account." to
        Translation("На этом аккаунте Google покупка не найдена.", "No se encontró ninguna compra en esta cuenta de Google."),
    "Google Play is not available right now. Try again later." to
        Translation("Google Play сейчас недоступен. Попробуйте позже.", "Google Play no está disponible ahora. Inténtalo más tarde."),
    "Premium isn't on sale yet. Check back soon." to
        Translation("Премиум ещё не в продаже. Загляните чуть позже.", "Premium aún no está a la venta. Vuelve pronto."),
    "Could not confirm the purchase. We'll try again automatically." to
        Translation("Не удалось подтвердить покупку. Попробуем снова автоматически.", "No se pudo confirmar la compra. Lo intentaremos de nuevo automáticamente."),
    "The purchase did not go through. Try again." to
        Translation("Покупка не прошла. Попробуйте ещё раз.", "La compra no se completó. Inténtalo de nuevo."),
    "5 free messages a day. Unlimited with Premium." to
        Translation("5 бесплатных сообщений в день. Без лимита — в Премиум.", "5 mensajes gratis al día. Sin límite con Premium."),
    "Resets in %1\$sh." to
        Translation("Обновится через %1\$s ч.", "Se reinicia en %1\$s h."),
    "Sleep stories are part of Premium." to
        Translation("Истории для сна — часть Премиум.", "Las historias para dormir son parte de Premium."),
    "AI insights from your notes are part of Premium." to
        Translation("AI-разбор заметок — часть Премиум.", "El análisis de IA de tus notas es parte de Premium."),
    "Unlimited AI coach, sleep stories and diary insights" to
        Translation("AI-тренер без лимита, истории для сна и разбор дневника", "Coach de IA sin límite, historias para dormir y análisis del diario"),
)

/** A challenge title in the app language; titles the app does not know stay as the server sent them. */
fun challengeTitle(serverTitle: String?): String = serverTitle?.let { tr(it) }.orEmpty()
