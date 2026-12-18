package com.liftr.hydration.dto;

import jakarta.validation.constraints.NotNull;

public record CreatineRequest(@NotNull Boolean takesCreatine) {
}
