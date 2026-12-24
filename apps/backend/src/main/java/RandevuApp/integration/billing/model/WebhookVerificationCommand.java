package RandevuApp.integration.billing.model;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;

public record WebhookVerificationCommand(
        byte[] rawBody,
        Map<String, String> headers
) {
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof WebhookVerificationCommand other)) {
            return false;
        }
        return Arrays.equals(rawBody, other.rawBody) && Objects.equals(headers, other.headers);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(headers);
        result = 31 * result + Arrays.hashCode(rawBody);
        return result;
    }

    @Override
    public String toString() {
        return "WebhookVerificationCommand[rawBodyLength="
                + (rawBody != null ? rawBody.length : 0)
                + ", headers=" + headers + "]";
    }
}
