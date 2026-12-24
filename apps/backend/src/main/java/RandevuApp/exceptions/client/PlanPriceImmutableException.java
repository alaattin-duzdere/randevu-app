package RandevuApp.exceptions.client;

import RandevuApp.api.ErrorCode;
import RandevuApp.exceptions.BaseApiException;

public class PlanPriceImmutableException extends BaseApiException {

    public PlanPriceImmutableException(String message) {
        super(ErrorCode.PLAN_PRICE_IMMUTABLE, message);
    }
}
