package RandevuApp.exceptions.server;

import RandevuApp.api.ErrorCode;
import RandevuApp.exceptions.BaseApiException;

public class BillingProviderException extends BaseApiException {

    public BillingProviderException(String message) {
        super(ErrorCode.BILLING_PROVIDER_ERROR, message);
    }

    public BillingProviderException(String message, Throwable cause) {
        super(ErrorCode.BILLING_PROVIDER_ERROR, message, cause);
    }
}
