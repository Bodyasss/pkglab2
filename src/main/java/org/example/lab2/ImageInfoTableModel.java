package org.example.lab2;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class ImageInfoTableModel extends AbstractTableModel {

    private final String[] columns = {
            "Имя файла",
            "Формат",
            "Размер (пикс.)",
            "DPI",
            "Глубина цвета",
            "Сжатие"
    };

    private final List<ImageInfo> data = new ArrayList<ImageInfo>();

    public void setData(List<ImageInfo> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        fireTableDataChanged();
    }

    public ImageInfo getImageInfoAt(int row) {
        if (row < 0 || row >= data.size()) return null;
        return data.get(row);
    }

    @Override
    public int getRowCount() {
        return data.size();
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        ImageInfo info = data.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return info.getFileName();
            case 1:
                return info.getFormat();
            case 2:
                return info.getSizeString();
            case 3:
                return info.getDpiString();
            case 4:
                return info.getColorDepthString();
            case 5:
                return info.getCompressionString();
            default:
                return "";
        }
    }
}
