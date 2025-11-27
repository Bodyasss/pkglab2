package org.example.lab2;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class ConsoleMain {

    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Использование: java -cp <jar> org.example.lab2.ConsoleMain <путь_к_папке_или_zip>");
            return;
        }

        Path path = Paths.get(args[0]);

        long start = System.currentTimeMillis();

        List<ImageInfo> infos;
        try {
            infos = ImageScanner.scanPath(path);
        } catch (IOException e) {
            System.err.println("Ошибка чтения: " + e.getMessage());
            return;
        }

        long end = System.currentTimeMillis();

        printTable(infos);
        System.out.println();
        System.out.printf("Всего файлов: %d, время обработки: %d мс%n",
                infos.size(), (end - start));
    }

    private static void printTable(List<ImageInfo> infos) {
        String format = "%-40s %-12s %-15s %-12s %-18s %-15s%n";

        System.out.printf(format,
                "Имя файла",
                "Формат",
                "Размер (пикс.)",
                "DPI",
                "Глубина цвета",
                "Сжатие");
        System.out.println(repeat('=', 120));

        for (ImageInfo info : infos) {
            System.out.printf(format,
                    truncate(info.getFileName(), 40),
                    truncate(info.getFormat(), 12),
                    info.getSizeString(),
                    info.getDpiString(),
                    info.getColorDepthString(),
                    info.getCompressionString()
            );
        }
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) return "";
        if (s.length() <= maxLen) return s;
        if (maxLen <= 3) return s.substring(0, maxLen);
        return s.substring(0, maxLen - 3) + "...";
    }

    private static String repeat(char ch, int count) {
        StringBuilder sb = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            sb.append(ch);
        }
        return sb.toString();
    }
}
