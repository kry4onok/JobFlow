package dev.kry4onok.jobflow.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RetryPolicyTest {

    @Test
    void delayForAttempt_shouldUseExponentialBackoffAndCapAtMaxDelay() {
        RetryPolicy retryPolicy = new RetryPolicy(Duration.ofSeconds(5), Duration.ofSeconds(20));

        assertThat(retryPolicy.delayForAttempt(1)).isEqualTo(Duration.ofSeconds(5));
        assertThat(retryPolicy.delayForAttempt(2)).isEqualTo(Duration.ofSeconds(10));
        assertThat(retryPolicy.delayForAttempt(3)).isEqualTo(Duration.ofSeconds(20));
        assertThat(retryPolicy.delayForAttempt(4)).isEqualTo(Duration.ofSeconds(20));
    }

    @Test
    void constructor_whenMaxDelayIsSmallerThanBaseDelay_shouldThrow() {
        assertThatThrownBy(() -> new RetryPolicy(Duration.ofSeconds(10), Duration.ofSeconds(1)))
                .isInstanceOf(DomainException.class);
    }
}
