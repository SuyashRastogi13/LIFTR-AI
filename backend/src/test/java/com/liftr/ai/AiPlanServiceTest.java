package com.liftr.ai;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AiPlanServiceTest {

    @Test
    void repsAreCleanedUp() {
        assertThat(AiPlanService.cleanReps("10")).isEqualTo("10");
        assertThat(AiPlanService.cleanReps("8-12")).isEqualTo("8-12");
        assertThat(AiPlanService.cleanReps("12-8")).isEqualTo("8-12");
        assertThat(AiPlanService.cleanReps("10-10")).isEqualTo("10");
        assertThat(AiPlanService.cleanReps("0")).isEqualTo("8-12");
        assertThat(AiPlanService.cleanReps("AMRAP")).isEqualTo("8-12");
        assertThat(AiPlanService.cleanReps("")).isEqualTo("8-12");
    }

    @Test
    void scheduleSpreadsTrainingDays() {
        AiPlanService.SCHEDULE.forEach((days, list) -> assertThat(list).hasSize(days).doesNotHaveDuplicates());
    }

    @Test
    void safetyFilterCatchesUrgentAndDrugQuestions() {
        assertThat(AiCoachService.safetyReply("I have chest pain when I run")).contains("emergency");
        assertThat(AiCoachService.safetyReply("best SARMs for bulking?")).contains("can't advise");
        assertThat(AiCoachService.safetyReply("How much protein do I need?")).isNull();
    }
}
