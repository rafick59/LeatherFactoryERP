package com.leatherfactoryerp.chemicals;

import jakarta.validation.constraints.NotBlank;

public record CreateChemicalRequest(@NotBlank String name) {}
