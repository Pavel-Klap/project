package work;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Stream;

public class FileManager {
    private static Path currentDirectory = Paths.get(".").toAbsolutePath().normalize();
    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    public static void main(String[] args) {
        System.out.println("Консольный файловый менеджер" + "\n" + "Текущая директория: " + currentDirectory + "\n" + "Введите 'help' для списка команд");

        while (true) {
            System.out.print("\n" + currentDirectory + ">");
            String input = scanner.nextLine();

            if (input.isEmpty()) {
                continue;
            }

            String[] parts = input.split("\\s+");
            String command = parts[0].toLowerCase();
            String[] arguments = Arrays.copyOfRange(parts, 1, parts.length);

            try {
                switch (command) {
                    case "ls":
                        processingLs(arguments);
                        break;
                    case "cd":
                        processingCd(arguments);
                        break;
                    case "mkdir":
                        processingMkdir(arguments);
                        break;
                    case "rm":
                        processingRm(arguments);
                        break;
                    case "mv":
                        processingMv(arguments);
                        break;
                    case "cp":
                        processingCp(arguments);
                        break;
                    case "finfo":
                        processingFinfo(arguments);
                        break;
                    case "find":
                        processingFind(arguments);
                        break;
                    case "help":
                        printHelp();
                        break;
                    case "exit":
                        System.out.println("Выход из программы");
                        return;
                    default:
                        System.out.println("Неизвестная команда: " + command);
                }
            } catch (Exception e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
    }

    private static void processingLs(String[] args) throws IOException {
        boolean detailed = false;

        for (String arg : args) {
            if ("-i".equals(arg)) {
                detailed = true;
            }
        }

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
            List<Path> files = new ArrayList<>();
            for (Path entry : stream) {
                files.add(entry);
            }

            for (Path file : files) {
                String fileName = file.getFileName().toString();

                if (detailed) {
                    try {
                        BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
                        long size = attrs.size();
                        LocalDateTime lastModified = LocalDateTime.ofInstant(attrs.lastModifiedTime().toInstant(), ZoneId.systemDefault());
                        System.out.printf("%-30s %10d bytes %20s%n", fileName, size, lastModified.format(DATE_FORMATTER));
                    } catch (IOException e) {
                        System.out.println(fileName + " - ошибка чтения атрибутов");
                    }
                } else {
                    System.out.println(fileName);
                }
            }
        }
    }

    private static void processingCd(String[] args) throws IOException {
        if (args.length == 0) {
            System.out.println("Использование: cd [path]");
            return;
        }

        String pathStr = args[0];
        Path newPath;

        if ("..".equals(pathStr)) {
            newPath = currentDirectory.getParent();
            if (newPath == null) {
                System.out.println("Уже в корневой директории");
                return;
            }
        } else {
            newPath = currentDirectory.resolve(pathStr);
        }
        if (!Files.exists(newPath)) {
            System.out.println("Директория не существует: " + newPath);
            return;
        }
        if (!Files.isDirectory(newPath)) {
            System.out.println("Указанный путь не является директорией: " + newPath);
            return;
        }
        currentDirectory = newPath.toAbsolutePath().normalize();
        System.out.println("Текущая директория: " + currentDirectory);
    }

    private static void processingMkdir(String[] args) throws IOException {
        if (args.length == 0) {
            System.out.println("Использование: mkdir [name]");
            return;
        }
        for (String dirName : args) {
            Path newDir = currentDirectory.resolve(dirName);
            if (Files.exists(newDir)) {
                System.out.println("Директория уже существует: " + dirName);
                continue;
            }
            Files.createDirectory(newDir);
            System.out.println("Создана директория: " + dirName);
        }
    }

    private static void processingRm(String[] args) throws IOException {
        if (args.length == 0) {
            System.out.println("Использование: rm [filename]");
            return;
        }
        for (String fileName : args) {
            Path target = currentDirectory.resolve(fileName);
            if (!Files.exists(target)) {
                System.out.println("Файл/директория не существует: " + fileName);
                continue;
            }
            if (Files.isDirectory(target)) {
                deleteDirectoryRecursively(target);
                System.out.println("Удалена директория: " + fileName);
            } else {
                Files.delete(target);
                System.out.println("Удален файл: " + fileName);
            }
        }
    }

    private static void deleteDirectoryRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.delete(path);
                } catch (IOException e) {
                    System.out.println("Не удалось удалить: " + path);
                }
            });
        }
    }

    private static void processingMv(String[] args) throws IOException {
        if (args.length < 2) {
            System.out.println("Использование: mv [source] [destination]");
            System.out.println("Для принудительной перезаписи используйте ключ -f");
            return;
        }

        boolean force = false;
        List<String> files = new ArrayList<>();

        for (String arg : args) {
            if ("-f".equals(arg)) {
                force = true;
            } else {
                files.add(arg);
            }
        }
        if (files.size() < 2) {
            System.out.println("Не указаны исходный и целевой файлы");
            return;
        }

        Path source = currentDirectory.resolve(files.get(0));
        Path destination = currentDirectory.resolve(files.get(1));

        if (!Files.exists(source)) {
            System.out.println("Исходный файл не существует: " + files.get(0));
            return;
        }
        if (Files.exists(destination) && !force) {
            System.out.print("Файл назначения уже существует. Перезаписать? (y/n): ");
            String answer = scanner.nextLine().trim().toLowerCase();
            if (!answer.equals("y") && !answer.equals("yes")) {
                System.out.println("Операция отменена");
                return;
            }
        }

        Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("Файл перемещен/переименован: " + files.get(0) + " -> " + files.get(1));
    }

    private static void processingCp(String[] args) throws IOException {
        if (args.length < 2) {
            System.out.println("Использование: cp [source] [destination]");
            System.out.println("Для принудительной перезаписи используйте ключ -f");
            return;
        }

        boolean force = false;
        List<String> files = new ArrayList<>();

        for (String arg : args) {
            if ("-f".equals(arg)) {
                force = true;
            } else {
                files.add(arg);
            }
        }
        if (files.size() < 2) {
            System.out.println("Не указаны исходный и целевой файлы");
            return;
        }

        Path source = currentDirectory.resolve(files.get(0));
        Path destination = currentDirectory.resolve(files.get(1));

        if (!Files.exists(source)) {
            System.out.println("Исходный файл не существует: " + files.get(0));
            return;
        }
        if (Files.isDirectory(source)) {
            System.out.println("Копирование директорий не поддерживается");
            return;
        }
        if (Files.exists(destination) && !force) {
            System.out.print("Файл назначения уже существует. Перезаписать? (y/n): ");
            String answer = scanner.nextLine().trim().toLowerCase();
            if (!answer.equals("y") && !answer.equals("yes")) {
                System.out.println("Операция отменена");
                return;
            }
        }

        Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("Файл скопирован: " + files.get(0) + " -> " + files.get(1));
    }

    private static void processingFinfo(String[] args) throws IOException {
        if (args.length == 0) {
            System.out.println("Использование: finfo [filename]");
            return;
        }
        Path file = currentDirectory.resolve(args[0]);
        if (!Files.exists(file)) {
            System.out.println("Файл не существует: " + args[0]);
            return;
        }

        BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
        FileOwnerAttributeView ownerView = Files.getFileAttributeView(file,
                FileOwnerAttributeView.class);

        System.out.println("Информация о файле");
        System.out.println("Имя: " + file.getFileName());
        System.out.println("Путь: " + file.toAbsolutePath());
        System.out.println("Тип: " + (Files.isDirectory(file) ? "Директория" : Files.isRegularFile(file) ? "Обычный файл" : "Другой"));
        System.out.println("Размер: " + attrs.size() + " bytes");

        LocalDateTime created = LocalDateTime.ofInstant(attrs.creationTime().toInstant(), ZoneId.systemDefault());
        LocalDateTime modified = LocalDateTime.ofInstant(attrs.lastModifiedTime().toInstant(), ZoneId.systemDefault());
        LocalDateTime accessed = LocalDateTime.ofInstant(attrs.lastAccessTime().toInstant(), ZoneId.systemDefault());

        System.out.println("Создан: " + created.format(DATE_FORMATTER));
        System.out.println("Изменен: " + modified.format(DATE_FORMATTER));
        System.out.println("Открыт: " + accessed.format(DATE_FORMATTER));

        try {
            System.out.println("Владелец: " + ownerView.getOwner().getName());
        } catch (Exception e) {
            System.out.println("Владелец: информация недоступна");
        }

        System.out.println("Скрытый: " + Files.isHidden(file));
        System.out.println("Исполняемый: " + Files.isExecutable(file));
        System.out.println("Читаемый: " + Files.isReadable(file));
        System.out.println("Записываемый: " + Files.isWritable(file));
    }

    private static void processingFind(String[] args) throws IOException {
        if (args.length == 0) {
            System.out.println("Использование: find [filename]");
            return;
        }

        String searchName = args[0];
        List<Path> foundFiles = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(currentDirectory)) {
            paths.filter(path -> path.getFileName() != null).filter(path -> path.getFileName().toString().contains(searchName)).forEach(foundFiles::add);
        }

        if (foundFiles.isEmpty()) {
            System.out.println("Файлы не найдены");
        } else {
            System.out.println("Найдено " + foundFiles.size() + " файлов:");
        }
    }

    private static void printHelp() {
        System.out.println("Список доступных команд:");
        System.out.println("ls [-i]                - список файлов в текущей директории");
        System.out.println("                       - i: подробная информация (размер, дата)");
        System.out.println("cd [path]              - переход в указанную директорию");
        System.out.println("cd ..                  - переход в родительский каталог");
        System.out.println("mkdir [name]           - создание новой директории");
        System.out.println("rm [filename]          - удаление файла или директории");
        System.out.println("mv [source] [dest]     - перемещение/переименование файла");
        System.out.println("    -f                 - принудительная перезапись");
        System.out.println("cp [source] [dest]     - копирование файла");
        System.out.println("    -f                 - принудительная перезапись");
        System.out.println("finfo [filename]       - подробная информация о файле");
        System.out.println("find [filename]        - поиск файла в текущей директории и поддиректориях");
        System.out.println("help                   - показать список доступных команд");
        System.out.println("exit                   - выход из программы");
    }
}
