const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const functions = require("firebase-functions");
const admin = require("firebase-admin");
const moment = require('moment-timezone');

admin.initializeApp();
const db = admin.firestore();

// ==================================================================
// ВСПОМОГАТЕЛЬНЫЕ ФУНКЦИИ И МАССИВЫ ФРАЗ
// ==================================================================

function declension(number, words) {
    const cases = [2, 0, 1, 1, 1, 2];
    return words[(number % 100 > 4 && number % 100 < 20) ? 2 : cases[(number % 10 < 5) ? number % 10 : 5]];
}

function getRandomPhrase(array) {
    return array[Math.floor(Math.random() * array.length)];
}

function formatMinutesToText(minutes) {
    if (minutes === 60) return "1 час";
    if (minutes === 120) return "2 часа";
    if (minutes === 180) return "3 часа";
    if (minutes >= 60 && minutes % 60 === 0) return `${minutes / 60} ч.`;
    return `${minutes} мин.`;
}

// Вспомогательная функция отправки
async function sendPush(token, title, body, targetTab) {
    const message = {
        token: token,
        notification: { title, body },
        data: {
            type: "daily_smart",
            target_tab: targetTab,
            click_action: "FLUTTER_NOTIFICATION_CLICK"
        }
    };
    return admin.messaging().send(message);
}

// --- ФРАЗЫ ДЛЯ УМНОГО ЕЖЕДНЕВНИКА ---
const startDayPhrases = [
    "Доброе утро! ☀️ Через 15 мин первая задача: {task}. Погнали!",
    "День начинается! 🚀 В {time} стартует задача: {task}.",
    "Готовы к продуктивному дню? Первая цель: {task}."
];

const checkPhrases = [
    "Как успехи? 👀 У вас еще есть незаконченные дела.",
    "Не забудьте заглянуть в ежедневник! ✅",
    "Маленький шаг к большим целям: отметьте выполненное! 📝",
    "Держим темп! 💪 Осталось несколько задач."
];

const endDayPhrases = [
    "День подходит к концу 🌙 Проверьте свой список дел.",
    "Отличная работа сегодня! Осталось совсем немного. ✨",
    "Время подводить итоги. Загляните в ежедневник 📅",
    "Не оставляйте долги на завтра! Закройте задачи сейчас ✅"
];

// --- ФРАЗЫ ДЛЯ НАПОМИНАНИЙ О СОБЫТИЯХ ---
const eventTitles = [
    "Скоро начнется что-то интересное! ✨",
    "Важный момент на подходе ⏰",
    "Не пропустите это событие! 🚀",
    "Время приключений! 🌟",
    "Ваш календарь напоминает 📅"
];

const taskTitles = [
    "Время действовать! 💪",
    "Маленький шаг к большой цели 🎯",
    "Давайте закроем этот гештальт ✅",
    "Продуктивность на максимум 🔥",
    "Вы справитесь! 😎"
];

const groupTitles = [
    "Команда рассчитывает на вас! 🤝",
    "Семейные дела не ждут 👨‍👩‍👧‍👦",
    "Вместе веселее! 🎉",
    "Общий сбор! 📣",
    "Важная встреча с близкими ❤️"
];

function generateSmartText(myEvents, myTasks, groupEvents) {
    const parts = [];
    if (myEvents > 0) {
        const word = declension(myEvents, ['личное событие', 'личных события', 'личных событий']);
        parts.push(`${myEvents} ${word}`);
    }
    if (myTasks > 0) {
        const word = declension(myTasks, ['задача', 'задачи', 'задач']);
        parts.push(`${myTasks} ${word}`);
    }
    if (groupEvents > 0) {
        const word = declension(groupEvents, ['событие', 'события', 'событий']);
        parts.push(`${groupEvents} ${word} от группы`);
    }
    if (parts.length === 0) return null;
    if (parts.length === 1) return `Сегодня у вас ${parts[0]}.`;
    const lastPart = parts.pop();
    return `Сегодня у вас ${parts.join(', ')} и ${lastPart}.`;
}

// ==================================================================
// 1. ТРИГГЕР: НОВОЕ СОБЫТИЕ В ГРУППЕ
// ==================================================================
exports.sendScheduleNotification = onDocumentCreated("notifications_queue/{docId}", async (event) => {
    const snap = event.data;
    if (!snap) return;
    const requestData = snap.data();
    const groupId = requestData.groupId;
    const groupName = requestData.groupName;
    const senderId = requestData.senderId;
    const title = requestData.title;
    const body = requestData.body;

    const groupSnapshot = await admin.firestore().collection("groups").doc(groupId).get();
    if (!groupSnapshot.exists) return null;
    const groupData = groupSnapshot.data();
    const membersList = groupData.members;
    if (!membersList || membersList.length === 0) return null;

    const tokens = [];
    for (const member of membersList) {
        const userId = member.userId;
        if (userId === senderId) continue;
        const userDoc = await admin.firestore().collection("users_family").doc(userId).get();
        if (userDoc.exists) {
            const userData = userDoc.data();
            if (userData.fcmToken) tokens.push(userData.fcmToken);
        }
    }
    if (tokens.length === 0) return null;

    const message = {
        notification: { title: title, body: body },
        data: { groupId: groupId, groupName: groupName || "Группа", click_action: "GROUP_CALENDAR_ACTIVITY" },
        tokens: tokens,
    };
    return admin.messaging().sendEachForMulticast(message)
        .then((response) => snap.ref.delete())
        .catch((error) => console.error("Ошибка FCM:", error));
});

// ==================================================================
// 2. CRON: УТРЕННИЙ БРИФИНГ
// ==================================================================
exports.sendMorningBriefing = onSchedule({
    schedule: "every 1 minutes",
    timeZone: "UTC",
    retryCount: 3,
}, async (event) => {
    
    const usersSnapshot = await db.collection('users_family').get();
    const sendPromises = [];

    for (const userDoc of usersSnapshot.docs) {
        const userData = userDoc.data();
        const userId = userDoc.id;
        const token = userData.fcmToken;
        if (!token) continue;

        const settings = userData.notificationSettings || {};
        if (settings.morningBriefingEnabled !== true) continue;

        const userTimeZone = settings.timeZone || 'Europe/Moscow';
        const userMoment = moment().tz(userTimeZone);
        const userTimeStr = userMoment.format('HH:mm');
        const userDateStr = userMoment.format('YYYY-MM-DD');

        if (settings.morningTime !== userTimeStr) continue;

        console.log(`>>> БРИФИНГ: Отправка для ${userId} в ${userTimeStr}`);

        const eventsSnapshot = await db.collection('event_family')
            .where('date', '==', userDateStr)
            .get();

        let myTasks = 0; let myEvents = 0; let myGroupEvents = 0;

        eventsSnapshot.forEach(doc => {
            const data = doc.data();
            const type = data.type;
            if (data.userId === userId && !data.groupId) {
                if (type === 'task') myTasks++; else myEvents++;
            }
            if (data.groupId && userData.groupIds && userData.groupIds.includes(data.groupId)) {
                myGroupEvents++;
            }
        });

        const bodyText = generateSmartText(myEvents, myTasks, myGroupEvents);
        if (!bodyText) continue;

        const greeting = ["Доброе утро! ☀️", "Привет! Планы на сегодня 📝", "Салют! Продуктивного дня 🚀", "Пора за дело! ✨"][Math.floor(Math.random() * 4)];
        
        sendPromises.push(sendPush(token, greeting, bodyText, "0"));
    }
    await Promise.allSettled(sendPromises);
});

// ==================================================================
// 3. CRON: НАПОМИНАНИЯ О СОБЫТИЯХ
// ==================================================================
exports.sendEventReminders = onSchedule({
    schedule: "every 1 minutes",
    timeZone: "UTC",
    retryCount: 3,
}, async (event) => {

    const usersSnapshot = await db.collection('users_family').get();
    const sendPromises = [];

    for (const userDoc of usersSnapshot.docs) {
        const userData = userDoc.data();
        const userId = userDoc.id;
        const token = userData.fcmToken;
        if (!token) continue;

        const settings = userData.notificationSettings || {};
        if (settings.eventReminderEnabled !== true) continue;

        const minutesBefore = settings.eventReminderMinutes || 15;
        const userTimeZone = settings.timeZone || 'Europe/Moscow';
        const userNow = moment().tz(userTimeZone);
        
        const targetTime = userNow.clone().add(minutesBefore, 'minutes');
        const targetDateStr = targetTime.format('YYYY-MM-DD');
        const targetTimeStr = targetTime.format('HH:mm');

        const eventsSnapshot = await db.collection('event_family')
            .where('date', '==', targetDateStr)
            .where('time', '==', targetTimeStr) 
            .get();

        if (eventsSnapshot.empty) continue;

        const upcomingEvents = [];
        eventsSnapshot.forEach(doc => {
            const data = doc.data();
            let isMine = false;
            if (data.userId === userId && !data.groupId) isMine = true;
            else if (data.groupId && userData.groupIds && userData.groupIds.includes(data.groupId)) isMine = true;
            if (isMine) upcomingEvents.push(data);
        });

        if (upcomingEvents.length > 0) {
            console.log(`>>> НАПОМИНАНИЕ: User ${userId} через ${minutesBefore} мин.`);
            const timeText = formatMinutesToText(minutesBefore);
            const firstEvent = upcomingEvents[0];
            const eventNames = upcomingEvents.map(e => e.name).join(", ");
            
            let title = "Напоминание 🔔";
            let body = `Через ${timeText}: ${eventNames}`;

            if (firstEvent.groupId) {
                title = getRandomPhrase(groupTitles);
                body = `Команда ждет! Через ${timeText}: ${eventNames}`;
            } else if (firstEvent.type === 'task') {
                title = getRandomPhrase(taskTitles);
                body = `Пора выполнить: ${eventNames}. Дедлайн через ${timeText}!`;
            } else {
                title = getRandomPhrase(eventTitles);
                body = `Через ${timeText} начнется: ${eventNames}. Будьте готовы!`;
            }
            
            sendPromises.push(sendPush(token, title, body, "0"));
        }
    }
    await Promise.allSettled(sendPromises);
});

// ==================================================================
// 4. CRON: УМНЫЙ ЕЖЕДНЕВНИК (Start Day, Checkpoints)
// ==================================================================
exports.sendSmartDailyNotifications = onSchedule({
    schedule: "every 1 minutes",
    timeZone: "UTC",
    retryCount: 3,
}, async (event) => {

    const usersSnapshot = await db.collection('users_family').get();
    const sendPromises = [];

    for (const userDoc of usersSnapshot.docs) {
        const userData = userDoc.data();
        const userId = userDoc.id;
        const token = userData.fcmToken;

        if (!token) continue;

        const settings = userData.notificationSettings || {};
        // По умолчанию ВКЛЮЧЕНО (true), если настройки нет или она явно true
        if (settings.dailySmartEnabled === false) continue;

        // 1. Время пользователя
        const userTimeZone = settings.timeZone || 'Europe/Moscow';
        const userNow = moment().tz(userTimeZone);
        const userTimeStr = userNow.format('HH:mm'); 
        const dateStr = userNow.format('YYYY-MM-DD');

        // 2. Ищем планер
        const plannersSnap = await db.collection('daily_planners')
            .where('user_id', '==', userId)
            .limit(1)
            .get();

        if (plannersSnap.empty) continue;
        const plannerId = plannersSnap.docs[0].id;

        // 3. Загружаем задачи на сегодня
        const tasksDocRef = db.collection('daily_tasks').doc(`${plannerId}_${dateStr}`);
        const tasksDoc = await tasksDocRef.get();

        if (!tasksDoc.exists) continue;

        const tasksData = tasksDoc.data();
        const tasksList = tasksData.tasks || [];

        if (tasksList.length === 0) continue;

        // Сортируем задачи по времени
        tasksList.sort((a, b) => a.time.localeCompare(b.time));

        // --- ЛОГИКА 1: СТАРТ ДНЯ (За 15 мин до первой задачи) ---
        const firstTask = tasksList[0];
        // Парсим время задачи
        const firstTaskMoment = moment.tz(`${dateStr} ${firstTask.time}`, "YYYY-MM-DD HH:mm", userTimeZone);
        // Отнимаем 15 минут
        const notifyTimeMoment = firstTaskMoment.clone().subtract(15, 'minutes');
        const notifyTimeStr = notifyTimeMoment.format('HH:mm');

        // Если текущее время совпадает с расчетным и задача еще не выполнена
        if (userTimeStr === notifyTimeStr && firstTask.completed !== true) {
            console.log(`>>> SMART DAY: Start Day for ${userId} at ${userTimeStr}`);
            const textTemplate = getRandomPhrase(startDayPhrases);
            const body = textTemplate.replace("{task}", firstTask.title).replace("{time}", firstTask.time);
            
            sendPromises.push(sendPush(token, "Начало дня ☀️", body, "1"));
            continue; // Если отправили старт дня, пропускаем проверки чекпоинтов
        }

        // --- ЛОГИКА 2: ДНЕВНЫЕ ПРОВЕРКИ (14:00, 18:00, 21:00) ---
        if (["14:00", "18:00", "21:00"].includes(userTimeStr)) {
            
            const incompleteCount = tasksList.filter(t => t.completed === false).length;

            if (incompleteCount > 0) {
                console.log(`>>> SMART DAY: Checkpoint ${userTimeStr} for ${userId} (${incompleteCount} tasks left)`);
                
                let title = "Ежедневник 📅";
                let body = "";

                if (userTimeStr === "14:00") {
                    title = "Середина дня ☀️";
                    body = getRandomPhrase(checkPhrases);
                } else if (userTimeStr === "18:00") {
                    title = "Добрый вечер 🌇";
                    body = `Осталось ${incompleteCount} задач. Самое время их завершить!`;
                } else {
                    title = "Итоги дня 🌙";
                    body = getRandomPhrase(endDayPhrases);
                }

                sendPromises.push(sendPush(token, title, body, "1"));
            }
        }
    }

    await Promise.allSettled(sendPromises);
});

// ==================================================================
// 5. PASSWORD RESET: ОТПРАВКА КОДА (Callable)
// ==================================================================
exports.sendResetCode = functions.https.onCall(async (data, context) => {
    // Получаем номер телефона от клиента
    const phoneNumber = data.phoneNumber; // Ожидаем формат: +7999...

    // 1. Проверяем, есть ли такой пользователь в базе users_family
    const userQuery = await db.collection("users_family")
        .where("number", "==", phoneNumber)
        .limit(1)
        .get();

    if (userQuery.empty) {
        throw new functions.https.HttpsError('not-found', 'Пользователь с таким номером не найден');
    }

    // 2. Генерируем 4-значный код
    const code = Math.floor(1000 + Math.random() * 9000).toString();

    // 3. Сохраняем код во временную коллекцию (действует 5 минут)
    // Используем номер телефона как ID документа для простоты поиска
    await db.collection("reset_codes").doc(phoneNumber).set({
        code: code,
        expiresAt: admin.firestore.Timestamp.fromMillis(Date.now() + 300000) // +5 минут
    });

    // 4. Отправляем СМС через Twilio
    try {
        await client.messages.create({
            body: `Ваш код для Family Calendar: ${code}`, // <--- ВАШ ТЕКСТ ЗДЕСЬ
            to: phoneNumber,
            from: twilioNumber
        });
        return { success: true };
    } catch (error) {
        console.error("Twilio Error:", error);
        // Возвращаем понятную ошибку клиенту
        throw new functions.https.HttpsError('internal', 'Не удалось отправить СМС. Попробуйте позже.');
    }
});

// ==================================================================
// 6. PASSWORD RESET: ПРОВЕРКА И СМЕНА ПАРОЛЯ (Callable)
// ==================================================================
exports.confirmAndResetPassword = functions.https.onCall(async (data, context) => {
    const phoneNumber = data.phoneNumber;
    const code = data.code;
    const newPassword = data.newPassword;

    // 1. Ищем сохраненный код
    const docRef = db.collection("reset_codes").doc(phoneNumber);
    const doc = await docRef.get();

    if (!doc.exists) {
        throw new functions.https.HttpsError('invalid-argument', 'Код не был запрошен или истек');
    }

    const savedData = doc.data();
    
    // 2. Проверяем срок действия
    if (savedData.expiresAt.toMillis() < Date.now()) {
        throw new functions.https.HttpsError('deadline-exceeded', 'Срок действия кода истек');
    }

    // 3. Сверяем цифры
    if (savedData.code !== code) {
        throw new functions.https.HttpsError('invalid-argument', 'Неверный код подтверждения');
    }

    // 4. Находим UID пользователя по номеру телефона
    const userQuery = await db.collection("users_family")
        .where("number", "==", phoneNumber)
        .limit(1)
        .get();
    
    if (userQuery.empty) {
        throw new functions.https.HttpsError('not-found', 'Пользователь не найден');
    }

    const userId = userQuery.docs[0].id; 

    // 5. Меняем пароль через Admin SDK (Firebase Auth)
    try {
        await admin.auth().updateUser(userId, {
            password: newPassword
        });
    } catch (error) {
        console.error("Auth Update Error:", error);
        throw new functions.https.HttpsError('internal', 'Ошибка при обновлении пароля');
    }

    // 6. Удаляем использованный код из базы, чтобы его нельзя было использовать повторно
    await docRef.delete();

    return { success: true, message: "Пароль успешно изменен" };
});