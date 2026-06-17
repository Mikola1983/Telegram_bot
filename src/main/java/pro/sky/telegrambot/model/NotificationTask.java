package pro.sky.telegrambot.model;

import javax.persistence.*;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * Сущность NotificationTask.
 * Соответствует таблице notification_task в БД.
 * @Entity говорит Hibernate, что этот класс нужно мапить на таблицу.
 */
@Entity
@Table(name = "notification_task")
@Data // Автоматически создает геттеры, сеттеры, toString, equals, hashCode
@AllArgsConstructor
@NoArgsConstructor
public class NotificationTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Автогенерация ID базой данных
    private Long id;

    private Long chatId;
    private String message;

    // Тип LocalDateTime идеально подходит для хранения даты и времени
    private LocalDateTime dateTime;
}