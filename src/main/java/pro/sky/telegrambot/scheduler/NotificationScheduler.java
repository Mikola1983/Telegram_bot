package pro.sky.telegrambot.scheduler;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pro.sky.telegrambot.model.NotificationTask;
import pro.sky.telegrambot.repository.NotificationTaskRepository;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class NotificationScheduler {

    private static final Logger logger = LoggerFactory.getLogger(NotificationScheduler.class);

    @Autowired
    private TelegramBot telegramBot;

    @Autowired
    private NotificationTaskRepository repository;

    //Этот метод запускается каждую минуту.
    @Scheduled(cron = "0 0/1 * * * *")
    public void sendNotifications() {
        logger.debug("Checking notifications...");

        // 1. Получаем текущее время, обрезанное до минут (секунды = 00)
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);

        // 2. Ищем задачи, время которых точно совпадает с текущим временем
        List<NotificationTask> tasks = repository.findByDateTime(now);

        logger.info("Found {} tasks for time {}", tasks.size(), now);

        // 3. Цикл для обработки всех найденных задач
        for (NotificationTask task : tasks) {
            try {
                SendMessage message = new SendMessage(task.getChatId(), task.getMessage());
                var response = telegramBot.execute(message);

                if (response.isOk()) {
                    logger.info("Notification sent to chat {}: {}", task.getChatId(), task.getMessage());
                    repository.delete(task);
                } else {
                    // ИСПРАВЛЕНО: Используем response.toString() для получения текста ошибки
                    // Это выведет полный JSON ответа от Telegram, включая error_code и description
                    String errorDetails = response.toString();

                    logger.warn("Failed to send notification to chat {}. Telegram Response: {}",
                            task.getChatId(),
                            errorDetails);

                    // Здесь можно добавить логику: если ошибка временная (например, 502 Bad Gateway),
                    // задачу лучше не удалять, а оставить для следующей попытки.
                    // Если ошибка постоянная (403 Forbidden - бот заблокирован), можно пометить задачу как неудачную.
                }
            } catch (Exception e) {
                logger.error("Error while processing notification for chat {}: {}",
                        task != null ? task.getChatId() : "unknown", e.getMessage(), e);
                // Задача остается в БД, чтобы попробовать отправить позже
            }
        }
    }
}