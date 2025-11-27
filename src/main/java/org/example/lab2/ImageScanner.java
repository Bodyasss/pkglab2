package org.example.lab2;

import com.drew.imaging.ImageMetadataReader;
import com.drew.imaging.ImageProcessingException;
import com.drew.lang.Rational;
import com.drew.metadata.Directory;
import com.drew.metadata.Metadata;
import com.drew.metadata.Tag;
import com.drew.metadata.exif.ExifDirectoryBase;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.drew.metadata.file.FileTypeDirectory;
import com.drew.metadata.jpeg.JpegDirectory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ImageScanner {

    private static final Set<String> SUPPORTED_EXTENSIONS;

    static {
        Set<String> set = new HashSet<String>();
        Collections.addAll(set, "jpg", "jpeg", "png", "gif", "tif", "tiff", "bmp", "pcx");
        SUPPORTED_EXTENSIONS = Collections.unmodifiableSet(set);
    }

    // Старый метод, оставлен для совместимости
    public static List<ImageInfo> scanFolder(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            throw new IllegalArgumentException("Путь не является папкой: " + folder);
        }
        return scanDirectory(folder);
    }

    // Новый метод: либо папка, либо zip
    public static List<ImageInfo> scanPath(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            return scanDirectory(path);
        } else if (Files.isRegularFile(path)) {
            String ext = getFileExtension(path.getFileName().toString()).toLowerCase(Locale.ROOT);
            if ("zip".equals(ext)) {
                return scanZip(path);
            } else {
                throw new IllegalArgumentException("Ожидалась папка или zip-архив: " + path);
            }
        } else {
            throw new IllegalArgumentException("Путь недоступен: " + path);
        }
    }

    private static List<ImageInfo> scanDirectory(Path folder) throws IOException {
        List<ImageInfo> result = new ArrayList<ImageInfo>();

        DirectoryStream<Path> stream = Files.newDirectoryStream(folder);
        try {
            for (Path path : stream) {
                if (!Files.isRegularFile(path)) {
                    continue;
                }
                String ext = getFileExtension(path.getFileName().toString());
                if (!SUPPORTED_EXTENSIONS.contains(ext.toLowerCase(Locale.ROOT))) {
                    continue;
                }
                try {
                    File file = path.toFile();
                    long fileSize = file.length();

                    Metadata metadata = ImageMetadataReader.readMetadata(file);

                    ImageInfo info = extractImageInfo(
                            file.getName(),
                            ext,
                            fileSize,
                            metadata
                    );
                    result.add(info);
                } catch (Exception e) {
                    System.err.println("Ошибка обработки файла " + path.getFileName() + ": " + e.getMessage());
                }
            }
        } finally {
            stream.close();
        }

        return sortInfos(result);
    }

    private static List<ImageInfo> scanZip(Path zipPath) throws IOException {
        List<ImageInfo> result = new ArrayList<ImageInfo>();

        ZipFile zipFile = new ZipFile(zipPath.toFile());
        try {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String entryName = entry.getName();
                String ext = getFileExtension(entryName).toLowerCase(Locale.ROOT);
                if (!SUPPORTED_EXTENSIONS.contains(ext)) {
                    continue;
                }

                long fileSize = entry.getSize();
                if (fileSize <= 0) {
                    fileSize = -1;
                }

                try (InputStream is = zipFile.getInputStream(entry)) {
                    Metadata metadata = ImageMetadataReader.readMetadata(is);
                    String displayName = zipPath.getFileName().toString() + "!" + entryName;
                    ImageInfo info = extractImageInfo(displayName, ext, fileSize, metadata);
                    result.add(info);
                } catch (Exception e) {
                    System.err.println("Ошибка обработки файла в архиве " + entryName + ": " + e.getMessage());
                }
            }
        } finally {
            zipFile.close();
        }

        return sortInfos(result);
    }

    private static List<ImageInfo> sortInfos(List<ImageInfo> list) {
        return list.stream()
                .sorted(new Comparator<ImageInfo>() {
                    @Override
                    public int compare(ImageInfo o1, ImageInfo o2) {
                        return o1.getFileName().compareToIgnoreCase(o2.getFileName());
                    }
                })
                .collect(Collectors.<ImageInfo>toList());
    }

    private static String getFileExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1);
    }

    /**
     * Общий метод для файлов и записей в zip.
     */
    private static ImageInfo extractImageInfo(String displayName,
                                              String ext,
                                              long fileSizeBytes,
                                              Metadata metadata) {

        String format = ext.toUpperCase(Locale.ROOT);
        FileTypeDirectory fileTypeDir = metadata.getFirstDirectoryOfType(FileTypeDirectory.class);
        if (fileTypeDir != null) {
            String detected = fileTypeDir.getString(FileTypeDirectory.TAG_DETECTED_FILE_TYPE_NAME);
            if (detected != null && !detected.trim().isEmpty()) {
                format = detected;
            }
        }

        int width = -1;
        int height = -1;
        Integer colorDepthBits = null;
        Integer dpiX = null;
        Integer dpiY = null;

        // DPI из EXIF
        ExifIFD0Directory exif0 = metadata.getFirstDirectoryOfType(ExifIFD0Directory.class);
        if (exif0 != null) {
            Rational xr = exif0.getRational(ExifDirectoryBase.TAG_X_RESOLUTION);
            Rational yr = exif0.getRational(ExifDirectoryBase.TAG_Y_RESOLUTION);
            Integer unit = exif0.getInteger(ExifDirectoryBase.TAG_RESOLUTION_UNIT); // 2=inch, 3=cm

            if (xr != null) {
                double val = xr.doubleValue();
                if (unit != null && unit.intValue() == 3) {
                    val *= 2.54;
                }
                dpiX = (int) Math.round(val);
            }
            if (yr != null) {
                double val = yr.doubleValue();
                if (unit != null && unit.intValue() == 3) {
                    val *= 2.54;
                }
                dpiY = (int) Math.round(val);
            }
        }

        // Общий проход: width/height/depth/DPI
        for (Directory dir : metadata.getDirectories()) {
            for (Tag tag : dir.getTags()) {
                String name = tag.getTagName();
                String lower = name.toLowerCase(Locale.ROOT);

                try {
                    if (width <= 0 && lower.contains("image width")) {
                        Integer v = dir.getInteger(tag.getTagType());
                        if (v != null && v.intValue() > 0) {
                            width = v;
                        }
                    }
                    if (height <= 0 && lower.contains("image height")) {
                        Integer v = dir.getInteger(tag.getTagType());
                        if (v != null && v.intValue() > 0) {
                            height = v;
                        }
                    }

                    if (colorDepthBits == null &&
                            (lower.contains("bits per pixel") || lower.contains("bits per sample"))) {
                        Integer v = dir.getInteger(tag.getTagType());
                        if (v != null && v.intValue() > 0) {
                            colorDepthBits = v;
                        }
                    }

                    if (lower.contains("x resolution")
                            || lower.contains("pixels per unit x")
                            || lower.contains("x pixels per meter")) {
                        Integer v = dir.getInteger(tag.getTagType());
                        if (v != null && v.intValue() > 0) {
                            dpiX = convertToDpi(v, lower);
                        }
                    }
                    if (lower.contains("y resolution")
                            || lower.contains("pixels per unit y")
                            || lower.contains("y pixels per meter")) {
                        Integer v = dir.getInteger(tag.getTagType());
                        if (v != null && v.intValue() > 0) {
                            dpiY = convertToDpi(v, lower);
                        }
                    }

                } catch (Exception ignored) {
                }
            }
        }

        // Доп. обработка JPEG для глубины цвета
        if (colorDepthBits == null) {
            JpegDirectory jpegDir = metadata.getFirstDirectoryOfType(JpegDirectory.class);
            if (jpegDir != null) {
                try {
                    Integer precision = jpegDir.getInteger(JpegDirectory.TAG_DATA_PRECISION); // обычно 8
                    if (precision != null && precision.intValue() > 0) {
                        colorDepthBits = precision.intValue() * 3; // RGB
                    }
                } catch (Exception ignored) {
                }
            }
        }

        // Оценка степени сжатия в процентах
        Double compressionPercent = computeCompressionPercent(width, height, colorDepthBits, fileSizeBytes, format);

        return new ImageInfo(
                displayName,
                format,
                width,
                height,
                dpiX,
                dpiY,
                colorDepthBits,
                compressionPercent
        );
    }

    private static int convertToDpi(int value, String tagNameLower) {
        if (tagNameLower.contains("per meter")) {
            double dpi = value / 39.3701;
            return (int) Math.round(dpi);
        }
        return value;
    }

    /**
     * Оценка степени сжатия.
     */
    private static Double computeCompressionPercent(int width,
                                                    int height,
                                                    Integer colorDepthBits,
                                                    long fileSizeBytes,
                                                    String format) {
        if (width <= 0 || height <= 0) return null;
        if (fileSizeBytes <= 0) return null;

        if (colorDepthBits == null) {
            colorDepthBits = 24;
        } else {
            String fmtLower = format.toLowerCase(Locale.ROOT);
            if ((fmtLower.contains("jpeg") || fmtLower.contains("jpg")) && colorDepthBits == 8) {
                colorDepthBits = 24;
            }
        }

        long rawBytes = (long) width * (long) height * (long) colorDepthBits / 8L;
        if (rawBytes <= 0) return null;

        double ratio = 1.0 - ((double) fileSizeBytes / (double) rawBytes);
        double percent = ratio * 100.0;

        if (percent < 0) {
            percent = 0;
        }
        if (percent > 100) {
            percent = 100;
        }

        return percent;
    }
}
