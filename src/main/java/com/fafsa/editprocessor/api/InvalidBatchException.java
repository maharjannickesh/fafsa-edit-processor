package com.fafsa.editprocessor.api;

/** A batch request that is structurally unacceptable: empty, too large, or containing a null item. */
public class InvalidBatchException extends RuntimeException {

    public InvalidBatchException(String message) {
        super(message);
    }
}
