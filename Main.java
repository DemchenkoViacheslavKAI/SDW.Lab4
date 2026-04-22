import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {
    private static final Pattern WORD_PATTERN = Pattern.compile("[\\p{L}\\p{Nd}_$]+");
    private static final Locale UPPERCASE_LOCALE = Locale.forLanguageTag("uk-UA");
    private static final int SAMPLE_LIMIT = 10;

    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));

        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);

        System.out.println("=== Лабораторна робота №4 ===");
        System.out.println("Обробка Java-файлу: у словах довжиною понад 2 символи переводимо символи у верхній регістр.");

        // Шляхи до файлів вводимо з клавіатури відповідно до вимог завдання.
        Path sourcePath = readSourcePath(scanner);
        Path outputPath = readOutputPath(scanner, sourcePath);

        try {
            System.out.println("\nВідкриваємо вхідний файл...");
            String sourceContent = Files.readString(sourcePath, StandardCharsets.UTF_8);
            System.out.println("Файл успішно прочитано. Кількість символів: " + sourceContent.length());

            System.out.println("\nРозпочато обробку даних...");
            // Працюємо з файлом як із текстом, не змінюючи правила розбиття за роздільниками.
            ProcessingResult result = transformContent(sourceContent);

            printSummary(result);

            Path outputParent = outputPath.getParent();
            if (outputParent != null && Files.notExists(outputParent)) {
                Files.createDirectories(outputParent);
                System.out.println("Створено папку для результуючого файлу: " + outputParent.toAbsolutePath());
            }

            Files.writeString(outputPath, result.transformedContent, StandardCharsets.UTF_8);
            System.out.println("\nРезультат записано у файл: " + outputPath.toAbsolutePath());
            System.out.println("Обробку завершено успішно.");
        } catch (IOException e) {
            System.out.println("Помилка під час роботи з файлами: " + e.getMessage());
        } finally {
            scanner.close();
        }
    }

    private static Path readSourcePath(Scanner scanner) {
        while (true) {
            try {
                System.out.print("\nВведіть повний шлях до вхідного Java-файлу: ");
                String inputPath = normalizePathInput(scanner.nextLine());
                Path sourcePath = Path.of(inputPath).toAbsolutePath().normalize();

                if (!Files.exists(sourcePath)) {
                    System.out.println("Помилка: файл не знайдено.");
                    continue;
                }
                if (!Files.isRegularFile(sourcePath)) {
                    System.out.println("Помилка: вказаний шлях не є файлом.");
                    continue;
                }
                if (!sourcePath.toString().toLowerCase(Locale.ROOT).endsWith(".java")) {
                    System.out.println("Помилка: потрібно вибрати файл з розширенням .java.");
                    continue;
                }

                return sourcePath;
            } catch (InvalidPathException e) {
                System.out.println("Помилка: некоректний шлях до файлу.");
            }
        }
    }

    private static Path readOutputPath(Scanner scanner, Path sourcePath) {
        while (true) {
            try {
                System.out.print("Введіть повний шлях до результуючого файлу: ");
                String inputPath = normalizePathInput(scanner.nextLine());
                Path outputPath = Path.of(inputPath).toAbsolutePath().normalize();

                if (outputPath.equals(sourcePath)) {
                    System.out.println("Помилка: результуючий файл має бути іншим, ніж вхідний.");
                    continue;
                }

                return outputPath;
            } catch (InvalidPathException e) {
                System.out.println("Помилка: некоректний шлях до результуючого файлу.");
            }
        }
    }

    private static String normalizePathInput(String rawInput) {
        String trimmed = rawInput.trim();
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static ProcessingResult transformContent(String sourceContent) {
        Matcher matcher = WORD_PATTERN.matcher(sourceContent);
        StringBuffer transformedText = new StringBuffer();

        int totalWords = 0;
        int wordsLongerThanTwo = 0;
        int changedWords = 0;
        List<String> sampleChanges = new ArrayList<>();

        while (matcher.find()) {
            totalWords++;
            String originalWord = matcher.group();
            String replacementWord = originalWord;

            if (originalWord.length() > 2) {
                wordsLongerThanTwo++;
                replacementWord = originalWord.toUpperCase(UPPERCASE_LOCALE);

                if (!replacementWord.equals(originalWord)) {
                    changedWords++;
                    if (sampleChanges.size() < SAMPLE_LIMIT) {
                        sampleChanges.add(originalWord + " -> " + replacementWord);
                    }
                }
            }

            matcher.appendReplacement(transformedText, Matcher.quoteReplacement(replacementWord));
        }
        matcher.appendTail(transformedText);

        return new ProcessingResult(
                transformedText.toString(),
                totalWords,
                wordsLongerThanTwo,
                changedWords,
                sampleChanges
        );
    }

    private static void printSummary(ProcessingResult result) {
        System.out.println("\nПідсумок обробки:");
        System.out.println("- Усього слів у файлі: " + result.totalWords);
        System.out.println("- Слів довжиною понад 2 символи: " + result.wordsLongerThanTwo);
        System.out.println("- Слів, які змінилися після перетворення: " + result.changedWords);

        // Виводимо кілька прикладів для наочного контролю результату.
        if (result.sampleChanges.isEmpty()) {
            System.out.println("- Приклади змін: відсутні (слова вже були у верхньому регістрі або не знайдені).");
            return;
        }

        System.out.println("- Приклади змінених слів:");
        for (String sample : result.sampleChanges) {
            System.out.println("  * " + sample);
        }
    }

    private static class ProcessingResult {
        private final String transformedContent;
        private final int totalWords;
        private final int wordsLongerThanTwo;
        private final int changedWords;
        private final List<String> sampleChanges;

        private ProcessingResult(
                String transformedContent,
                int totalWords,
                int wordsLongerThanTwo,
                int changedWords,
                List<String> sampleChanges
        ) {
            this.transformedContent = transformedContent;
            this.totalWords = totalWords;
            this.wordsLongerThanTwo = wordsLongerThanTwo;
            this.changedWords = changedWords;
            this.sampleChanges = sampleChanges;
        }
    }
}
