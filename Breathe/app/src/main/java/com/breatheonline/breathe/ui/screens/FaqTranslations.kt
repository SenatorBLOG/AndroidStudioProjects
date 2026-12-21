package com.breatheonline.breathe.ui.screens

/** The FAQ in the app language. Every translation must keep the ids and order of [FAQ_DATA]. */
internal fun faqFor(language: String): List<FaqCategory> = when (language) {
    "ru" -> FAQ_RU
    "es" -> FAQ_ES
    else -> FAQ_DATA
}

/** Reuses ids and icons from the English list, so only texts live here. */
private fun translate(vararg categories: Pair<String, List<FaqItem>>): List<FaqCategory> =
    FAQ_DATA.zip(categories) { original, (label, items) -> original.copy(label = label, items = items) }

private val FAQ_RU = translate(
    "Начало" to listOf(
        FaqItem("Что такое Breathe?", "Это приложение для дыхательных практик и медитации. Следите за шаром: он растёт — вдыхайте, уменьшается — выдыхайте. Опыт не нужен."),
        FaqItem("Нужен ли аккаунт?", "Нет. Дышать можно бесплатно и без аккаунта. С аккаунтом сохраняется история занятий, считаются серии и открывается сообщество."),
        FaqItem("Сколько должно длиться первое занятие?", "Начните с 3–5 минут. Даже 2 минуты спокойного дыхания уже помогают расслабиться. Увеличивайте время постепенно: многие приходят к 10–15 минутам в день."),
        FaqItem("В какое время лучше заниматься?", "Утреннее занятие задаёт спокойный тон на день, вечернее помогает расслабиться. Лучшее время — то, когда вы сможете заниматься регулярно. Подойдёт и обеденный перерыв."),
    ),
    "Техники" to listOf(
        FaqItem("Что такое дыхание по квадрату (4-4-4-4)?", "Вдох 4 секунды, задержка 4, выдох 4 и снова задержка 4. Помогает собраться под давлением, хорошо подходит при стрессе и волнении."),
        FaqItem("Что такое дыхание 4-7-8?", "Вдох 4 секунды, задержка 7, медленный выдох 8. Длинный выдох помогает телу расслабиться. Многие чувствуют сонливость уже через 2–3 цикла."),
        FaqItem("Что такое метод Вима Хофа?", "30 глубоких вдохов, затем задержка дыхания. Техника бодрит. Не выполняйте её за рулём и в воде."),
        FaqItem("Что такое когерентное дыхание?", "Примерно 5–6 вдохов в минуту в ровном ритме. Такое дыхание связывают со спокойствием и хорошим настроением."),
        FaqItem("Можно ли создать свой ритм?", "Да. На экране дыхания можно задать длину вдоха, задержки, выдоха и паузы. Ритм сразу применится к занятию."),
    ),
    "Наука" to listOf(
        FaqItem("Почему медленное дыхание снижает стресс?", "Медленный выдох воздействует на блуждающий нерв, а он подаёт мозгу сигнал успокоиться. Пульс замедляется, напряжение уходит."),
        FaqItem("Что такое вариабельность пульса (HRV)?", "Это разница во времени между ударами сердца. Обычно чем она выше, тем легче организм справляется с нагрузкой. Дыхательные практики, особенно когерентное дыхание, помогают её повышать."),
        FaqItem("Через сколько занятий я почувствую разницу?", "Многие замечают, что тревоги стало меньше, после 5–7 регулярных занятий. Более устойчивый результат обычно появляется через 3–4 недели ежедневной практики."),
    ),
    "Аккаунт" to listOf(
        FaqItem("Как сохраняются занятия?", "Автоматически, когда вы завершаете занятие. После этого можно оценить настроение и добавить заметку."),
        FaqItem("Зачем отмечать настроение?", "После занятия можно оценить настроение до и после по шкале от 1 до 10. В статистике видно, как оно меняется со временем."),
        FaqItem("Можно ли удалить занятия?", "Да. Откройте «Статистику», затем историю занятий и нажмите на корзину рядом с занятием. Оно исчезнет из приложения и с сайта."),
        FaqItem("Как удалить аккаунт?", "Откройте «Профиль» и нажмите «Удалить аккаунт». Аккаунт, занятия, данные о здоровье, посты и комментарии удалятся навсегда. Перед этим там же можно скачать свои данные."),
    ),
    "Сообщество" to listOf(
        FaqItem("Кто видит посты?", "Все: для чтения постов и комментариев аккаунт не нужен. Он нужен, чтобы писать посты, комментировать и ставить лайки."),
        FaqItem("О чём можно писать?", "Делитесь опытом, спрашивайте о техниках, отмечайте успехи и давайте советы. Пишите по теме и поддерживайте друг друга."),
        FaqItem("Как пожаловаться на пост?", "Откройте меню поста и выберите «Пожаловаться». Жалобы мы проверяем вручную и стараемся ответить в течение 24 часов."),
    ),
)

private val FAQ_ES = translate(
    "Primeros pasos" to listOf(
        FaqItem("¿Qué es Breathe?", "Es una app de respiración guiada y meditación. Sigue el orbe: inhala cuando crece y exhala cuando se encoge. No necesitas experiencia."),
        FaqItem("¿Necesito una cuenta?", "No. Puedes respirar gratis y sin cuenta. Con una cuenta guardas tu historial, sigues tus rachas y participas en la comunidad."),
        FaqItem("¿Cuánto debe durar mi primera sesión?", "Empieza con 3-5 minutos. Incluso 2 minutos de respiración tranquila ayudan a relajarte. Aumenta poco a poco: muchas personas llegan a 10-15 minutos al día."),
        FaqItem("¿Cuál es el mejor momento del día?", "Por la mañana te da calma para el día y por la noche te ayuda a desconectar. El mejor momento es el que puedas mantener, aunque sea en la pausa del almuerzo."),
    ),
    "Técnicas" to listOf(
        FaqItem("¿Qué es la respiración cuadrada (4-4-4-4)?", "Inhala 4 segundos, mantén 4, exhala 4 y mantén otros 4. Ayuda a concentrarse bajo presión y va bien para el estrés y los nervios."),
        FaqItem("¿Qué es la respiración 4-7-8?", "Inhala 4 segundos, mantén 7 y exhala despacio durante 8. La exhalación larga relaja el cuerpo. Muchas personas sienten sueño tras 2-3 ciclos."),
        FaqItem("¿Qué es el método Wim Hof?", "30 respiraciones profundas seguidas de una retención. Da energía. No lo practiques al conducir ni en el agua."),
        FaqItem("¿Qué es la respiración coherente?", "Unas 5-6 respiraciones por minuto con un ritmo uniforme. Se asocia con más calma y mejor estado de ánimo."),
        FaqItem("¿Puedo crear mi propio ritmo?", "Sí. En la pantalla de respiración puedes elegir la duración de cada fase. El ritmo se aplica al momento."),
    ),
    "La ciencia" to listOf(
        FaqItem("¿Por qué respirar despacio reduce el estrés?", "La exhalación lenta estimula el nervio vago, que le indica al cerebro que se calme. El pulso baja y la tensión disminuye."),
        FaqItem("¿Qué es la variabilidad de la frecuencia cardíaca (HRV)?", "Es la variación del tiempo entre latidos. En general, cuanto más alta, mejor se adapta el cuerpo al esfuerzo. La respiración, sobre todo la coherente, ayuda a mejorarla."),
        FaqItem("¿Cuántas sesiones necesito para notar la diferencia?", "Muchas personas notan menos ansiedad tras 5-7 sesiones seguidas. Los cambios más estables suelen llegar tras 3-4 semanas de práctica diaria."),
    ),
    "Cuenta" to listOf(
        FaqItem("¿Cómo se guardan mis sesiones?", "Automáticamente, al terminar una sesión. Después puedes valorar tu estado de ánimo y añadir una nota."),
        FaqItem("¿Para qué sirve registrar el ánimo?", "Tras cada sesión puedes valorar tu ánimo antes y después del 1 al 10. En Estadísticas verás cómo cambia con el tiempo."),
        FaqItem("¿Puedo borrar mi historial?", "Sí. Abre Estadísticas, luego el historial de sesiones, y toca la papelera junto a una sesión. Se elimina de la app y del sitio web."),
        FaqItem("¿Cómo elimino mi cuenta?", "Abre Perfil y toca Eliminar cuenta. La cuenta, las sesiones, los datos de salud, las publicaciones y los comentarios se borran para siempre. Antes puedes exportar tus datos ahí mismo."),
    ),
    "Comunidad" to listOf(
        FaqItem("¿Quién puede leer las publicaciones?", "Cualquiera: no hace falta cuenta para leer. Solo la necesitas para publicar, comentar o dar me gusta."),
        FaqItem("¿Qué puedo publicar?", "Comparte tu experiencia, pregunta sobre técnicas, celebra tus logros o da consejos. Sé amable y no te salgas del tema."),
        FaqItem("¿Cómo denuncio contenido inapropiado?", "Abre el menú de la publicación y elige Denunciar. Revisamos las denuncias a mano e intentamos responder en 24 horas."),
    ),
)
