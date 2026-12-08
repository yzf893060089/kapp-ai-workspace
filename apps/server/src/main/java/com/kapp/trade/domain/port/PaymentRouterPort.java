package com.kapp.trade.domain.port;

import com.kapp.trade.domain.enums.PaymentChannel;

public interface PaymentRouterPort {
    ThirdPartyPaymentPort route(PaymentChannel channel);
}
