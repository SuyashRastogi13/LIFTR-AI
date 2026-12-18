package com.liftr.ai.dto;

import com.liftr.plan.dto.PlanResponse;

/**
 * A generated plan that is NOT saved yet. The frontend opens it in the plan
 * editor; it is only stored if the user presses Save.
 *
 * @param fallback true when the AI was unavailable and a ready-made template was returned instead
 * @param note     shown to the user above the draft
 */
public record PlanDraftResponse(PlanResponse plan, boolean fallback, String note) {
}
