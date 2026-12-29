package com.trekverse.dto;

import java.util.ArrayList;
import java.util.List;

public class ImportRowResult {

    private int rowNumber;
    private boolean valid;

    private List<String> errors =
            new ArrayList<>();

    public ImportRowResult() {
    }

    public ImportRowResult(
            int rowNumber,
            boolean valid,
            List<String> errors) {

        this.rowNumber = rowNumber;
        this.valid = valid;
        this.errors = errors;
    }

    public int getRowNumber() {
        return rowNumber;
    }

    public void setRowNumber(int rowNumber) {
        this.rowNumber = rowNumber;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public List<String> getErrors() {
        return errors;
    }

    public void setErrors(List<String> errors) {
        this.errors = errors;
    }
}