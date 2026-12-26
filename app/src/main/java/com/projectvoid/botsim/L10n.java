package com.projectvoid.botsim;

import android.content.ContextWrapper;
import java.util.HashMap;

/**
 * Localization helper. Russian strings are the source text; {@link #c(String)} returns the
 * English translation when the selected language is "en".
 * (was L10n)
 */
public abstract class L10n {
    /** Current language code ("ru" / "en" / ""). */
    public static volatile String a;
    /** Translation table: Russian source string -> English string. */
    public static final HashMap b = new HashMap();


    static {
        b(" (включается через 24 часа — это нормально, включите и ждите),", " (enables after 24 hours — this is normal, enable and wait),");
        b(" (не цель ", " (not target ");
        b(" | XIAOMI: включите «Отладка по USB (разрешить симуляцию ввода)» в настройках разработчика!", " | XIAOMI: enable \"USB debugging (Security settings)\" in developer options!");
        b(" | НЕТ ТРАНСПОРТА", " | NO TRANSPORT");
        b(" | контроллер не активен (", " | controller inactive (");
        b(" | прямой режим, code=+", " | direct mode, code=+");
        b(" · Xiaomi: держите Shizuku без ограничения батареи", " · Xiaomi: keep Shizuku battery-unrestricted");
        b(" · НЕТ ACCESSIBILITY", " · NO ACCESSIBILITY");
        b(" · ОГОНЬ", " · FIRE");
        b(" ЦЕЛЬ ДОСТИГНУТА", " TARGET REACHED");
        b(" бойца · можно выбрать несколько", " brawlers · multiple selection allowed");
        b(" поведение прошивки; пришлите этот текст разработчику.", " firmware behavior; send this text to the developer.");
        b(") — ПЕРЕШЁЛ НА СЛУЖБУ ДОСТУПНОСТИ", ") — FELL BACK TO ACCESSIBILITY SERVICE");
        b(") — пропуск", ") — skip");
        b("+ ещё %d", "+ %d more");
        b("1  Выберите бойца\n2  Настройте 7 зон управления\n3  Разрешите захват экрана и Accessibility\n4  Раннер сам нажимает PLAY и продолжает после матча", "1  Pick a brawler\n2  Calibrate the 7 control zones\n3  Allow screen capture and Accessibility\n4  The runner presses PLAY itself and continues after the match");
        b("7 зон · перетащите центры поверх кнопок в игре", "7 zones · drag the centers over the in-game buttons");
        b("ADB НЕ РАБОТАЕТ (", "ADB NOT WORKING (");
        b("ADB НЕ РАБОТАЕТ: ", "ADB NOT WORKING: ");
        b("ADB-ввод: ", "ADB input: ");
        b("AOSP таблица", "AOSP table");
        b("ПРОИЗВОДИТЕЛЬНОСТЬ НЕЙРОСЕТИ", "NEURAL NET PERFORMANCE");
        b("fps и реакция бота", "fps and bot reaction");
        b("ONNX-ДЕТЕКЦИЯ", "ONNX DETECTION");
        b("RELOAD-ВОТЧДОГ", "RELOAD WATCHDOG");
        b("RELOAD-ВОТЧДОГ ", "RELOAD WATCHDOG ");
        b("Shizuku API недоступен: ", "Shizuku API unavailable: ");
        b("Shizuku не готов", "Shizuku not ready");
        b("Shizuku не запущен", "Shizuku not running");
        b("Shizuku не запущен — откройте приложение Shizuku", "Shizuku not running — open the Shizuku app");
        b("Shizuku остановлен", "Shizuku stopped");
        b("UserService вернул мёртвый binder", "UserService returned a dead binder");
        b("UserService не ответил за 25с (попытка ", "UserService did not respond in 25s (attempt ");
        b("UserService недоступен, прямой режим не поднялся", "UserService unavailable, direct mode failed to start");
        b("UserService отключён (процесс умер?)", "UserService disconnected (process died?)");
        b("UserService привязан · ", "UserService bound · ");
        b("\n1) «Для разработчиков → Отладка по USB (разрешить симуляцию ввода)» — ВКЛ,", "\n1) Developer options → USB debugging (Security settings) — ON,");
        b("\n2) «Для разработчиков → Приложения от непроверенных разработчиков» — ВКЛ", "\n2) Developer options → Apps from unverified developers — ON");
        b("\n3) ПЕРЕЗАГРУЗКА телефона после обоих тумблеров (без ребута HyperOS не применяет их),", "\n3) REBOOT the phone after both toggles (HyperOS applies them only after a reboot),");
        b("\n4) перезапустите Shizuku после перезагрузки.", "\n4) restart Shizuku after the reboot.");
        b("\nADB-ВВОД АКТИВЕН · ", "\nADB INPUT ACTIVE · ");
        b("\n\nHyperOS/MIUI забирает у shell право INJECT_EVENTS, пока не выполнены условия:", "\n\nHyperOS/MIUI strips INJECT_EVENTS from shell until these conditions are met:");
        b("\n\nKeyEvent проходят, MotionEvent отклоняются — нестандартное", "\n\nKeyEvents pass, MotionEvents are rejected — non-standard");
        b("\n\nСИСТЕМА ОТКЛОНЯЕТ ВСЕ ИНЪЕКЦИИ (даже KeyEvent).", "\n\nTHE SYSTEM REJECTS ALL INJECTIONS (even KeyEvent).");
        b("\nБез этого любые ADB-нажатия запрещены — scrcpy и подобные боты тоже не будут работать.", "\nWithout this, any ADB taps are blocked — scrcpy and similar bots won't work either.");
        b("\nПохоже на запрет инъекции на уровне прошивки (INJECT_EVENTS не действует).", "\nLooks like a firmware-level injection ban (INJECT_EVENTS not effective).");
        b("capture %.1f FPS · ONNX %.1f FPS / %.0f ms · det %d (P%d E%d) · кадры %d", "capture %.1f FPS · ONNX %.1f FPS / %.0f ms · det %d (P%d E%d) · frames %d");
        b("probe не прошёл — нестандартная прошивка?", "probe failed — custom firmware?");
        b("АВТОКЛИКЕР", "AUTOCLICKER");
        b("АВТОКЛИКЕР ", "AUTOCLICKER ");
        b("АВТОКЛИКЕР · ВЫБОР БОЙЦА", "AUTOCLICKER · BRAWLER PICK");
        b("АВТОКЛИКЕР · ЖДУ КНОПКУ PLAY", "AUTOCLICKER · WAITING FOR PLAY");
        b("АВТОКЛИКЕР · КООРДИНАТЫ PLAY ЗАПОМНЕНЫ", "AUTOCLICKER · PLAY COORDS SAVED");
        b("АВТОКЛИКЕР · ТАП ПО PLAY", "AUTOCLICKER · TAP ON PLAY");
        b("АВТОКЛИКЕР: ТАП ПО PLAY", "AUTOCLICKER: TAP ON PLAY");
        b("АНАЛИЗ КАДРА", "FRAME ANALYSIS");
        b("БОЕЦ", "BRAWLER");
        b("БОЕЦ ВЫБРАН · ИДЁМ В КАТКУ", "BRAWLER SELECTED · GOING INTO MATCH");
        b("БОЕЦ НЕ НАЙДЕН (ПРОКРУТКА)", "BRAWLER NOT FOUND (SCROLL)");
        b("БОЙ · ", "FIGHT · ");
        b("БОТ", "BOT");
        b("Бойцы не найдены", "No brawlers found");
        b("В ОЧЕРЕДЬ: ", "QUEUED: ");
        b("ПОКАЗЫВАТЬ НАЖАТИЯ ИИ", "SHOW AI TAPS");
        b("ВИНРЕЙТ", "WINRATE");
        b("ВКЛ", "ON");
        b("ВРЕМЯ", "TIME");
        b("ВСЕ БОЙЦЫ ЗАВЕРШЕНЫ", "ALL BRAWLERS DONE");
        b("ВЫБОР БОЙЦА", "BRAWLER PICK");
        b("ВЫБОР БОЙЦА · БЛОК ТАПОВ ЛОББИ (OCR)", "BRAWLER PICK · LOBBY TAPS BLOCKED (OCR)");
        b("ВЫБОР БОЙЦА · НЕ ЗАКРЫВАЕМ", "BRAWLER PICK · NOT CLOSING");
        b("ВЫБОР БОЙЦОВ", "BRAWLER SELECT");
        b("ВЫБОР: %s (%d/%d) OCR", "PICK: %s (%d/%d) OCR");
        b("ВЫБРАЛ ", "PICKED ");
        b("ВЫБРАНО", "SELECTED");
        b("ВЫБРАТЬ", "SELECT");
        b("ВЫКЛ", "OFF");
        b("ВЫСОТА", "HEIGHT");
        b("Визуализация детекций", "Detection overlay");
        b("ГАДЖЕТ НАЖАТ", "GADGET PRESSED");
        b("ГАЗ — УХОД", "GAS — EVASION");
        b("ГАЗ — УХОД (БЕЗ ВРАГА)", "GAS — EVASION (NO ENEMY)");
        b("ГИПЕРЗАРЯД НАЖАТ", "HYPERCHARGE PRESSED");
        b("ГЛАВНАЯ", "HOME");
        b("ГОТОВ", "READY");
        b("ДОСТУП?", "ACCESS?");
        b("Доступность и отображение поверх окон", "Accessibility and overlay permission");
        b("ЖДУ КНОПКУ BRAWLERS", "WAITING FOR BRAWLERS BUTTON");
        b("Управление через жесты Android", "Control via Android gestures");
        b("ЗАГРУЗКА ONNX", "LOADING ONNX");
        b("ЗАНОВО", "AGAIN");
        b("Запустить бота", "Start the bot");
        b("Зоны сброшены · real creator tg @mechabrawl_ai", "Zones reset · real creator tg @mechabrawl_ai");
        b("К ТИММЕЙТУ", "TO TEAMMATE");
        b("К ЦЕНТРУ", "TO CENTER");
        b("КАДР ПОРТРЕТНЫЙ — ОТКРОЙТЕ ИГРУ", "PORTRAIT FRAME — OPEN THE GAME");
        b("КАК ЭТО РАБОТАЕТ", "HOW IT WORKS");
        b("Калибровка управления", "Control calibration");
        b("Кубки сейчас", "Current trophies");
        b("Кубки цель", "Target trophies");
        b("ЛОББИ: %s %.0f%%", "LOBBY: %s %.0f%%");
        b("ЛОББИ: %s %.0f%% (%d)", "LOBBY: %s %.0f%% (%d)");
        b("МАТЧЕЙ", "MATCHES");
        b("Меню бота", "Bot menu");
        b("Локальное управление через ADB", "Local control via ADB");
        b("НАСТРОЙКИ", "SETTINGS");
        b("НЕ ВИЖУ СЕБЯ — СТОИМ", "NO SELF VISIBLE — STANDING");
        b("Не удалось открыть Play Market. Найдите «Shizuku» в поиске магазина", "Failed to open Play Market. Search for \"Shizuku\" in the store");
        b("Нужен запущенный Shizuku и разрешение — нажмите «ПОДКЛЮЧИТЬ SHIZUKU»", "Need running Shizuku and permission — press \"CONNECT SHIZUKU\"");
        b("ОЖИДАНИЕ", "WAITING");
        b("ОЖИДАНИЕ КАДРА", "WAITING FOR FRAME");
        b("ОЖИДАНИЕ ПОВОРОТА В ИГРУ", "WAITING FOR GAME ROTATION");
        b("ОТКРЫЛ ВЫБОР БОЙЦА", "OPENED BRAWLER PICK");
        b("ОТЛАДКА", "DEBUG");
        b("ОЧЕРЕДЬ", "QUEUE");
        b("ОЧЕРЕДЬ · КУБКИ", "QUEUE · TROPHIES");
        b("ОЧЕРЕДЬ СОХРАНЕНА (", "QUEUE SAVED (");
        b("ОШИБКА ONNX", "ONNX ERROR");
        b("ОШИБКА ИНЪЕКЦИИ (без a11y-фолбэка): ", "INJECTION ERROR (no a11y fallback): ");
        b("ОШИБКА ИНЪЕКЦИИ: ", "INJECTION ERROR: ");
        b("ПАУЗА", "PAUSED");
        b("ПЕРЕЗАГРУЗИТЬ", "RELOAD");
        b("ПЕРЕЗАПУСК", "RESTART");
        b("ПЕРЕЗАПУСТИТЬ", "RESTART");
        b("ПИСАТЬ СОСТОЯНИЕ БОТА", "SHOW BOT STATE");
        b("ПЛАВНОЕ ПЕРЕДВИЖЕНИЕ", "SMOOTH MOVEMENT");
        b("ПЛЕЙСТАЙЛ", "PLAYSTYLE");
        b("ПОБЕД", "WINS");
        b("ПОВЕРНИТЕ ИГРУ", "ROTATE THE GAME");
        b("ПОВЕРХ ДРУГИХ ОКОН", "OVER OTHER APPS");
        b("ПОВТОРИТЬ", "RETRY");
        b("ПОДКЛЮЧИТЬ SHIZUKU", "CONNECT SHIZUKU");
        b("ПОДКЛЮЧИТЬСЯ", "CONNECT");
        b("ПОЛУЧЕН LANDSCAPE-КАДР", "LANDSCAPE FRAME RECEIVED");
        b("Подключаю ADB-ввод… (статус обновится ниже)", "Connecting ADB input… (status updates below)");
        b("Поиск бойца или редкости...", "Search brawler or rarity...");
        b("Пока нет завершённых матчей", "No finished matches yet");
        b("Показывать рамки детекций на экране", "Show detection boxes on screen");
        b("Показывать тапы, режим и причину клика рядом с плавающей кнопкой", "Show taps, mode and click reason next to the floating button");
        b("Показывать текущее состояние бота рядом с плавающей кнопкой", "Show current bot state next to the floating button");
        b("Профиль сохранён · tg @mechabrawl_ai", "Profile saved · tg @mechabrawl_ai");
        b("РАЗМЕР", "SIZE");
        b("РАЗМЕР МЕНЮ (dp)", "MENU SIZE (dp)");
        b("РАЗРЕШЕНИЯ", "PERMISSIONS");
        b("РЕЗУЛЬТАТ: ", "RESULT: ");
        b("Разрешение получено — подключаю ADB-ввод…", "Permission granted — connecting ADB input…");
        b("Разрешите отображение поверх окон", "Allow display over other apps");
        b("Режим ADB (Shizuku) активен", "ADB (Shizuku) mode active");
        b("Режим для слабых устройств", "Mode for weak devices");
        b("СБРОС", "RESET");
        b("СЛУЖБА ДОСТУПНОСТИ", "ACCESSIBILITY SERVICE");
        b("СОХРАНИТЬ", "SAVE");
        b("СТАТИСТИКА", "STATS");
        b("Скрыть пульт", "Hide the pad");
        b("Служба включена — Android завершает подключение", "Service enabled — Android is finishing the connection");
        b("Служба жестов не обнаружена системой (состояние: ", "Gesture service not found by the system (state: ");
        b("Способ нажатий на экран", "Screen input method");
        b("Стратегия поведения бота в бою", "Bot combat behavior strategy");
        b("ТАЙМАУТ теста (поток инъекций не отвечает)", "Test TIMEOUT (injection thread not responding)");
        b("ТАП НЕ ПРОШЁЛ (", "TAP FAILED (");
        b("ТАП ПО ЦЕНТРУ: OK (", "CENTER TAP: OK (");
        b("ТЕСТ ADB-ВВОДА", "TEST ADB INPUT");
        b("УБРАН: ", "REMOVED: ");
        b("УЛЬТА НАЖАТА", "SUPER PRESSED");
        b("УПРАВЛЕНИЕ", "CONTROL");
        b("УСТАНОВИТЬ/ОТКРЫТЬ SHIZUKU", "INSTALL/OPEN SHIZUKU");
        b("Убрать бойца", "Remove brawler");
        b("ЦЕЛЬ ПО ПАМЯТИ", "TARGET FROM MEMORY");
        b("ШИРИНА", "WIDTH");
        b("ЭТО НЕ КАТКА — ВОЗВРАТ В ЛОББИ-ЛОГИКУ", "NOT A MATCH — RETURNING TO LOBBY LOGIC");
        b("контроллер не активен: ", "controller inactive: ");
        b("не активирован", "not activated");
        b("не инициализирован", "not initialized");
        b("не привязан", "not bound");
        b("недоступен", "unavailable");
        b("нет binder", "no binder");
        b("нет контроллера", "no controller");
        b("нет транспорта", "no transport");
        b("ожидание подтверждения в Shizuku…", "waiting for Shizuku confirmation…");
        b("отключён", "disabled");
        b("отключён пользователем", "disabled by user");
        b("ошибка запроса: ", "request error: ");
        b("подключён (разрешение выдано)", "connected (permission granted)");
        b("подключён, нужно разрешение", "connected, permission required");
        b("привязка UserService (попытка ", "binding UserService (attempt ");
        b("прямой binder", "direct binder");
        b("прямой режим (UserService не ответил)", "direct mode (UserService did not respond)");
        b("прямой режим · inject code +", "direct mode · inject code +");
        b("размер меняется сразу", "size applies immediately");
        b("разрешение НЕ выдано", "permission NOT granted");
        b("разрешение отклонено ранее — выдайте его в Shizuku вручную", "permission denied earlier — grant it in Shizuku manually");
        b("сейчас", "current");
        b("сервис: ", "service: ");
        b("системная служба input недоступна", "system input service unavailable");
        b("цель", "target");
        b("▶  ЗАПУСТИТЬ", "▶  LAUNCH");
        b("● ГОТОВ\nнажмите ▶", "● READY\npress ▶");
        b("● НЕТ ЗАХВАТА", "● NO CAPTURE");
        b("● ОШИБКА ONNX\nоткройте приложение", "● ONNX ERROR\nopen the app");
        b("● ПАУЗА", "● PAUSED");
        b("✓  ПОДТВЕРДИТЬ", "✓  CONFIRM");
        b("НАЧАЛЬНЫЙ", "STARTING");
        b("РЕДКИЙ", "RARE");
        b("СВЕРХРЕДКИЙ", "SUPER RARE");
        b("ЭПИЧЕСКИЙ", "EPIC");
        b("МИФИЧЕСКИЙ", "MYTHIC");
        b("ЛЕГЕНДАРНЫЙ", "LEGENDARY");
        b("УЛЬТРАЛЕГЕНДАРНЫЙ", "ULTRA LEGENDARY");
        b("ЯЗЫК", "LANGUAGE");
        b("Язык интерфейса", "Interface language");
        b("Выберите язык приложения", "Choose the app language");
        b("Засада в кустах", "Bush Ambush");
    }

    public static void a(ContextWrapper contextWrapper) {
        if (a == null) {
            a = contextWrapper.getApplicationContext().getSharedPreferences("botsim_profile", 0).getString("lang", "");
        }
    }

    public static void b(String str, String str2) {
        b.put(str, str2);
    }

    public static String c(String str) {
        String str2;
        return (!"en".equals(a) || str == null || (str2 = (String) b.get(str)) == null) ? str : str2;
    }
}
