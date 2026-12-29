package com.trekverse.dto;

import java.util.ArrayList;
import java.util.List;

public class ImportResult {

    private int totalRows;
    private int successfulRows;
    private int failedRows;

    private List<ImportRowResult> rowResults =
            new ArrayList<>();

    public int getTotalRows() {
        return totalRows;
    }

    public void setTotalRows(int totalRows) {
        this.totalRows = totalRows;
    }

    public int getSuccessfulRows() {
        return successfulRows;
    }

    public void setSuccessfulRows(int successfulRows) {
        this.successfulRows = successfulRows;
    }

    public int getFailedRows() {
        return failedRows;
    }

    public void setFailedRows(int failedRows) {
        this.failedRows = failedRows;
    }

    public List<ImportRowResult> getRowResults() {
        return rowResults;
    }

    public void setRowResults(
            List<ImportRowResult> rowResults) {
        this.rowResults = rowResults;
    }
}