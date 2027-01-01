package com.environment.dto;
import com.environment.model.IssueCategory;
import com.environment.model.IssueSeverity;
import jakarta.validation.constraints.*;

public record CreateIssueRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 5000) String description,
        @NotNull IssueCategory category,
        @NotNull IssueSeverity severity,
        @Size(max = 1000) String suggestedAction,
        @Size(max = 255) String location,
        @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @Size(max = 255) @Pattern(regexp = "^/uploads/[A-Za-z0-9][A-Za-z0-9._-]*$") String imagePath
) {
    @AssertTrue(message = "Latitude and longitude must be supplied together")
    public boolean isCoordinatePairValid() {
        return (latitude == null && longitude == null)
                || (latitude != null && longitude != null
                    && Double.isFinite(latitude) && Double.isFinite(longitude));
    }
}
