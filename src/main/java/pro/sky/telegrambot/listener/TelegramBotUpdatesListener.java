package pro.sky.telegrambot.listener;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.model.NotificationTask;
import pro.sky.telegrambot.repository.NotificationTaskRepository;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


@Service
public class TelegramBotUpdatesListener implements UpdatesListener {

    private Logger logger = LoggerFactory.getLogger(TelegramBotUpdatesListener.class);

    @Autowired
    private TelegramBot telegramBot;

    @Autowired
    private NotificationTaskRepository repository;

    // Паттерн для парсинга строки: "ДД.ММ.ГГГГ ЧЧ:ММ Текст сообщения"
    // Группа 1: дата и время
    // Группа 2: пробелы
    // Группа 3: текст сообщения
    private static final Pattern DATE_MESSAGE_PATTERN = Pattern.compile("(\\d{2}\\.\\d{2}\\.\\d{4}\\s\\d{2}:\\d{2})(\\s+)(.+)");

    @PostConstruct
    public void init() {
        // Регистрируем этот класс как слушатель обновлений
        telegramBot.setUpdatesListener(this);
        logger.info("Telegram Bot Listener initialized");
    }

    @Override
    public int process(List<Update> updates) {
        // Цикл forEach обрабатывает все элементы списка updates (критерий выполнен)
        updates.forEach(update -> {
            logger.info("Processing update: {}", update);

            // Проверка на null и наличие сообщения
            if (update.message() != null && update.message().text() != null) {
                String text = update.message().text();
                long chatId = update.message().chat().id();

                // 1. Обработка команды /start
                if ("/start".equals(text)) {
                    String greetingMessage = "Привет! Я твой Telegram-бот. Выпьем пива? 😊\n" +
                            "Отправь мне напоминание в формате:\n" +
                            "01.01.2022 20:00 Сделать домашнее задание";
                    telegramBot.execute(new SendMessage(chatId, greetingMessage));
                    logger.info("Sent greeting to chat: {}", chatId);
                    return; // Прерываем обработку этого апдейта, дальше не идем
                }

                // 2. Попытка распарсить напоминание
                Matcher matcher = DATE_MESSAGE_PATTERN.matcher(text);

                // Проверяем, соответствует ли сообщение нашему шаблону
                if (matcher.matches()) {
                    try {
                        // Извлекаем части из регулярного выражения
                        String dateTimeString = matcher.group(1); // "01.01.2022 20:00"
                        String reminderText = matcher.group(3);   // "Сделать домашнее задание"

                        // Конвертируем строку в LocalDateTime
                        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
                        LocalDateTime dateTime = LocalDateTime.parse(dateTimeString, formatter);

                        // Создаем сущность
                        NotificationTask task = new NotificationTask();
                        task.setChatId(chatId);
                        task.setMessage(reminderText);
                        task.setDateTime(dateTime);

                        // Сохраняем в БД
                        repository.save(task);

                        logger.info("Saved task: chat={}, time={}, text={}", chatId, dateTime, reminderText);

                        // Отправляем подтверждение пользователю
                        telegramBot.execute(new SendMessage(chatId, "Напоминание сохранено! ⏰"));

                    } catch (Exception e) {
                        logger.error("Error parsing date or saving task", e);
                        telegramBot.execute(new SendMessage(chatId, "Ошибка формата даты. Попробуй еще раз!"));
                    }
                } else {
                    // Если сообщение не /start и не похоже на напоминание
                    telegramBot.execute(new SendMessage(chatId, "Я не понял команду. Используй /start или формат даты + текста."));
                }
            }
        });

        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

}
