package com.liftr.ai.dto;

/** Lets the Coach page show whether AI is set up and how many requests are left this hour. */
public record AiStatusResponse(boolean configured, int requestsLeftThisHour, int requestsPerHour) {
}
