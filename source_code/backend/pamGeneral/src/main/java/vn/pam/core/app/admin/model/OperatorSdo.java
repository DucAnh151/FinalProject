package vn.pam.core.app.admin.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

public record OperatorSdo(
        @JsonInclude(JsonInclude.Include.NON_NULL) Boolean success,
        Integer id,
        String name,
        String hotline,
        @JsonProperty("isActive") Boolean isActive,
        Double rating,
        String description,
        @JsonInclude(JsonInclude.Include.NON_NULL) Long tripCount,
        @JsonInclude(JsonInclude.Include.NON_NULL) Long vehicleCount) {
}
