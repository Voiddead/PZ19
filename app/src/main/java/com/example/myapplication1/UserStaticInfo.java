
package com.example.myapplication1;

import java.util.ArrayList;
import java.util.List;

public class UserStaticInfo {

    // Ключ параметра позиции
    public static final String POSITION = "position";

    // Ключ списка пользователей Firebase
    public static final String USERS_SIGN_IN_INFO = "UsersSignInInfo";

    // Ключ информации о профилях
    public static final String USERS_PROFILE_INFO = "UsersProfileInfo";

    // Ключ пароля
    public static final String PASSWORD = "password";

    // Ключ идентификатора профиля
    public static final String PROFILE_ID = "profileId";

    // Ключ имени пользователя
    public static final String NAME = "name";

    // Ключ возраста пользователя
    public static final String AGE = "age";

    // Ключ статуса пользователя
    public static final String STATE = "state";

    // ID авторизованного пользователя
    public static String profileId;

    // Локальный список пользователей
    public static List<User> users = new ArrayList<>();

    public UserStaticInfo() {
        if (users.size() == 0) {
            AddUsersInList();
        }
    }

    private void AddUsersInList() {

        users.add(new User("Иван Петров", "Сдаю сессию, не беспокоить", 19, 1));
        users.add(new User("Анна Смирнова", "Гуляю с собакой", 22, 2));
        users.add(new User("Дмитрий Козлов", "На работе до 18:00", 27, 0));
        users.add(new User("Мария Новикова", "Люблю кофе и книги", 24, 1));
        users.add(new User("Алексей Волков", "Играю в футбол", 21, 2));
        users.add(new User("Екатерина Лебедева", "В отпуске до конца месяца", 30, 0));
        users.add(new User("Сергей Морозов", "Учу Java", 20, 1));
        users.add(new User("Ольга Соколова", "Готовлю ужин", 35, 2));
        users.add(new User("Никита Орлов", "Нет настроения", 18, 0));
        users.add(new User("Полина Зайцева", "Рисую, пишите позже", 23, 1));
        users.add(new User("Артём Фёдоров", "Еду в метро", 26, 2));
        users.add(new User("Виктория Попова", "Всем привет!", 29, 1));
    }
}
