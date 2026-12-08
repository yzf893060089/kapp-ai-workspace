package com.kapp.trade.infrastructure.payment;

import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.model.TradeException;
import com.kapp.trade.domain.port.PaymentRouterPort;
import com.kapp.trade.domain.port.ThirdPartyPaymentPort;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class PaymentClientRouter implements PaymentRouterPort {

    private final Map<PaymentChannel, ThirdPartyPaymentPort> ports = new EnumMap<>(PaymentChannel.class);

    public PaymentClientRouter(List<ThirdPartyPaymentPort> portList) {
        for (ThirdPartyPaymentPort port : portList) {
            ports.put(port.channel(), port);
        }
    }

    @Override
    public ThirdPartyPaymentPort route(PaymentChannel channel) {
        ThirdPartyPaymentPort port = ports.get(channel);
        if (port == null) {
            throw TradeException.badRequest("UNSUPPORTED_CHANNEL", "暂不支持的支付渠道: " + channel);
        }
        return port;
    }
}
