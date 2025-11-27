package org.example.lab2;

public class ImageInfo {
    private final String fileName;
    private final String format;
    private final int width;
    private final int height;
    private final Integer dpiX;
    private final Integer dpiY;
    private final Integer colorDepthBits;
    private final Double compressionPercent; // степень сжатия, %

    public ImageInfo(String fileName,
                     String format,
                     int width,
                     int height,
                     Integer dpiX,
                     Integer dpiY,
                     Integer colorDepthBits,
                     Double compressionPercent) {
        this.fileName = fileName;
        this.format = format;
        this.width = width;
        this.height = height;
        this.dpiX = dpiX;
        this.dpiY = dpiY;
        this.colorDepthBits = colorDepthBits;
        this.compressionPercent = compressionPercent;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFormat() {
        return format;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Integer getDpiX() {
        return dpiX;
    }

    public Integer getDpiY() {
        return dpiY;
    }

    public Integer getColorDepthBits() {
        return colorDepthBits;
    }

    public Double getCompressionPercent() {
        return compressionPercent;
    }

    public String getSizeString() {
        if (width <= 0 || height <= 0) {
            return "-";
        }
        return width + " x " + height;
    }

    public String getDpiString() {
        if (dpiX == null && dpiY == null) {
            return "-";
        }
        if (dpiX != null && dpiY != null && !dpiX.equals(dpiY)) {
            return dpiX + " x " + dpiY;
        }
        Integer dpi = (dpiX != null) ? dpiX : dpiY;
        return String.valueOf(dpi);
    }

    public String getColorDepthString() {
        return (colorDepthBits == null) ? "-" : (colorDepthBits + " бит");
    }

    /**
     * Строка для вывода степени сжатия.
     * Если данные посчитать не удалось — "-".
     * Иначе, например "72.5%".
     */
    public String getCompressionString() {
        if (compressionPercent == null) {
            return "-";
        }
        double val = compressionPercent;
        if (val < 0) val = 0;
        if (val > 100) val = 100;
        return String.format(java.util.Locale.ROOT, "%.1f%%", val);
    }
}
