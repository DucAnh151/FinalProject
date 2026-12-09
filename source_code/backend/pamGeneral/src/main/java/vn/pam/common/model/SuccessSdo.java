package vn.pam.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Response chung dạng { success: true, message? }. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SuccessSdo(boolean success, String message) {

    public static SuccessSdo ok() {
        return new SuccessSdo(true, null);
    }

    public static SuccessSdo ok(String message) {
        return new SuccessSdo(true, message);
    }
}
