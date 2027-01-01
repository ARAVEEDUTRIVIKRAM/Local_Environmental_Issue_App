package com.environment.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
@Data
public class AuthRequest {
    @NotBlank @Size(max = 100)
    private String username;
    @NotBlank @Size(max = 72)
    private String password;
}
