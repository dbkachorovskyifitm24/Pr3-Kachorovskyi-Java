import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/*
 * ========================================================================
 * ЗАВДАННЯ 1: Опис анотацій
 * (Вони знаходяться ЗОВНІ класу Main)
 * ========================================================================
 */

/**
 * 1. Анотація @Required
 * Позначає поле, яке не може бути null або порожнім (для рядків).
 */
@Retention(RetentionPolicy.RUNTIME) // Політика збереження: під час виконання
@Target(ElementType.FIELD)         // Ціль: можна використовувати тільки для полів
@interface Required {
    // Параметр за замовчуванням
    String message() default "Поле не може бути порожнім";
}

/**
 * 2. Анотація @Range
 * Позначає поле (типу String), яке має бути певної довжини.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@interface Range {
    int min() default 0; // Параметр за замовчуванням
    int max() default Integer.MAX_VALUE; // Параметр за замовчуванням
    String message() default "Довжина поля виходить за межі діапазону";
}

/**
 * 3. Анотація @Format (в нашому випадку @Email)
 * Позначає поле, яке має відповідати формату email.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@interface Email {
    String message() default "Некоректний формат email";
}


/*
 * ========================================================================
 * ЗАВДАННЯ 2: Модель User
 * (Клас User знаходиться ЗОВНІ класу Main)
 * ========================================================================
 */

/**
 * Модель User, поля якої позначено нашими анотаціями.
 */
class User {
    @Required(message = "Логін користувача є обов'язковим")
    @Range(min = 4, max = 20, message = "Довжина логіну має бути від 4 до 20 символів")
    private String username;

    @Required(message = "Email не може бути порожнім")
    @Email(message = "Email має невірний формат (напр. 'user@example.com')")
    private String email;

    @Range(min = 8, message = "Пароль має бути мінімум 8 символів")
    private String password;

    public User(String username, String email, String password) {
        this.username = username;
        this.email = email;
        this.password = password;
    }

    @Override
    public String toString() {
        return "User{" +
                "username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", password='" + (password != null ? "******" : "null") + '\'' +
                '}';
    }
}

/*
 * ========================================================================
 * ЗАВДАННЯ 2: Валідатор
 * (Клас Validator знаходиться ЗОВНІ класу Main)
 * ========================================================================
 */

/**
 * Клас Валідатора, який перевіряє об'єкти за допомогою рефлексії.
 */
class Validator {

    // Простий Regex для перевірки email
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,6}$", Pattern.CASE_INSENSITIVE);

    /**
     * Головний метод валідації.
     * Приймає будь-який об'єкт та повертає список помилок.
     */
    public static List<String> validate(Object obj) {
        List<String> errors = new ArrayList<>();
        Class<?> clazz = obj.getClass();

        // Проходимо по всіх полях класу
        for (Field field : clazz.getDeclaredFields()) {
            // Робимо приватні поля доступними для читання
            field.setAccessible(true);
            Object value;
            try {
                // Отримуємо значення поля
                value = field.get(obj);
            } catch (IllegalAccessException e) {
                errors.add("Не вдалося отримати доступ до поля: " + field.getName());
                continue; // Переходимо до наступного поля
            }

            // --- 1. Перевірка анотації @Required ---
            if (field.isAnnotationPresent(Required.class)) {
                Required annotation = field.getAnnotation(Required.class);
                boolean isError = false;

                if (value == null) {
                    isError = true;
                } else if (value instanceof String) {
                    if (((String) value).trim().isEmpty()) {
                        isError = true;
                    }
                }

                if (isError) {
                    errors.add(field.getName() + ": " + annotation.message());
                }
            }

            // --- 2. Перевірка анотації @Range (для рядків) ---
            if (field.isAnnotationPresent(Range.class) && value instanceof String) {
                Range annotation = field.getAnnotation(Range.class);
                String strValue = (String) value;
                int len = strValue.length();

                if (len < annotation.min() || len > annotation.max()) {
                    errors.add(field.getName() + ": " + annotation.message());
                }
            }

            // --- 3. Перевірка анотації @Email ---
            if (field.isAnnotationPresent(Email.class) && value instanceof String) {
                Email annotation = field.getAnnotation(Email.class);
                String strValue = (String) value;

                if (!EMAIL_PATTERN.matcher(strValue).matches()) {
                    errors.add(field.getName() + ": " + annotation.message());
                }
            }
        }
        return errors;
    }
}


/*
 * ========================================================================
 * ЗАВДАННЯ 3: Генерація звіту (демонстрація)
 * (Це єдиний public клас у файлі)
 * ========================================================================
 */

public class Main {
    public static void main(String[] args) {
        System.out.println("--- Демонстрація Валідатора на основі Анотацій та Рефлексії ---");

        // 1. Приклад "Поганого" об'єкта (з порушеннями)
        System.out.println("\n[1] Перевірка НЕВАЛІДНОГО користувача:");
        // Цей виклик тепер коректний, бо User не є non-static
        User invalidUser = new User("ua", "bad-email", "123");
        System.out.println("  Об'єкт: " + invalidUser);

        List<String> errors = Validator.validate(invalidUser);

        System.out.println("  Результат валідації (Звіт про порушення):");
        if (errors.isEmpty()) {
            System.out.println("    Порушень не знайдено.");
        } else {
            for (String error : errors) {
                System.out.println("    - " + error);
            }
        }

        // 2. Приклад "Хорошого" об'єкта (коректного)
        System.out.println("\n[2] Перевірка ВАЛІДНОГО користувача:");
        User validUser = new User("valid_user", "test@example.com", "mySecurePassword123");
        System.out.println("  Об'єкт: " + validUser);

        List<String> noErrors = Validator.validate(validUser);

        System.out.println("  Результат валідації (Звіт про порушення):");
        if (noErrors.isEmpty()) {
            System.out.println("    Порушень не знайдено.");
        } else {
            for (String error : noErrors) {
                System.out.println("    - " + error);
            }
        }

        // 3. Короткий висновок
        System.out.println("\n--- Висновок ---");
        System.out.println("Рефлексія дозволила нам створити універсальний валідатор, " +
                "який аналізує правила (анотації) під час виконання програми.");
        System.out.println("Нам не потрібно вручну викликати `user.validateUsername()`, `user.validateEmail()` тощо. " +
                "Достатньо просто позначити поля анотаціями, і валідатор сам їх знайде і перевірить.");
    }
}