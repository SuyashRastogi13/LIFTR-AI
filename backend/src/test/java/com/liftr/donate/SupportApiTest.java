package com.liftr.donate;

import com.liftr.donate.SupportController.SupportOptions;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SupportApiTest {

    @Test
    void onlyWellFormedOptionsAreShown() {
        SupportOptions ok = new SupportController("suyash@okaxis", "Suyash <b>R</b>", "https://buy.stripe.com/test_abc123",
                "https://buymeacoffee.com/suyash").support();
        assertThat(ok.enabled()).isTrue();
        assertThat(ok.upiId()).isEqualTo("suyash@okaxis");
        assertThat(ok.upiName()).isEqualTo("Suyash bRb");
        assertThat(ok.stripeUrl()).isEqualTo("https://buy.stripe.com/test_abc123");

        SupportOptions bad = new SupportController("not a upi", "", "https://evil.example/pay", "javascript:alert(1)").support();
        assertThat(bad.enabled()).isFalse();
        assertThat(bad.upiId()).isNull();
        assertThat(bad.stripeUrl()).isNull();
        assertThat(bad.coffeeUrl()).isNull();
    }
}
