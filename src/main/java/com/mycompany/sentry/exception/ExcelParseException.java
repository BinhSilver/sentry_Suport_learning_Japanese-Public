package com.mycompany.sentry.exception;

public class ExcelParseException extends RuntimeException {
    
    private String sheetName;
    private Integer rowNumber;
    
    public ExcelParseException(String message) {
        super(message);
    }
    
    public ExcelParseException(String message, Throwable cause) {
        super(message, cause);
    }
    
    public ExcelParseException(String sheetName, Integer rowNumber, String message) {
        super(String.format("Lỗi tại sheet '%s', dòng %d: %s", sheetName, rowNumber, message));
        this.sheetName = sheetName;
        this.rowNumber = rowNumber;
    }
    
    public String getSheetName() {
        return sheetName;
    }
    
    public Integer getRowNumber() {
        return rowNumber;
    }
}

