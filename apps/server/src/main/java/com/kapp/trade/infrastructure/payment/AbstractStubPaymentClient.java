package com.kapp.trade.infrastructure.payment;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.port.ThirdPartyPaymentPort;
import com.kapp.trade.infrastructure.persistence.mapper.ChannelConfigMapper;
import com.kapp.trade.infrastructure.persistence.po.ChannelConfigPO;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared base for encapsulated empty/stub third-party payment ACL clients.
 */
public abstract class AbstractStubPaymentClient implements ThirdPartyPaymentPort {

    protected static final String INTEGRATION_MODE_STUB = "STUB_EMPTY_IMPL";

    private final ObjectMapper objectMapper;
    private final ChannelConfigMapper channelConfigMapper;

    protected AbstractStubPaymentClient(ObjectMapper objectMapper, ChannelConfigMapper channelConfigMapper) {
        this.objectMapper = objectMapper;
        this.channelConfigMapper = channelConfigMapper;
    }

    protected ChannelConfigPO loadConfig(PaymentChannel channel) {
        ChannelConfigPO cfg = channelConfigMapper.findByChannel(channel.name());
        if (cfg != null) {
            return cfg;
        }
        ChannelConfigPO fallback = new ChannelConfigPO();
        fallback.setChannel(channel.name());
        fallback.setAppId("stub_" + channel.name().toLowerCase());
        fallback.setMerchantOrBundleId("stub_merchant");
        fallback.setNotifyUrl("/api/capp/v1/webhooks/" + channel.name().toLowerCase());
        fallback.setSandboxMode(1);
        fallback.setEnabled(1);
        return fallback;
    }

    protected boolean isSandbox(ChannelConfigPO cfg) {
        return cfg.getSandboxMode() != null && cfg.getSandboxMode() == 1;
    }

    protected String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception ex) {
            return "{}";
        }
    }

    protected Map<String, Object> parseJsonMap(String payload) {
        try {
            if (payload == null || payload.isBlank()) {
                return Map.of();
            }
            return objectMapper.readValue(payload, new TypeReference<LinkedHashMap<String, Object>>() {});
        } catch (Exception ex) {
            return Map.of("raw", String.valueOf(payload));
        }
    }

    protected String firstNonBlank(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            Object val = map.get(key);
            if (val != null && !String.valueOf(val).isBlank()) {
                return String.valueOf(val);
            }
        }
        return null;
    }

    protected Long firstLong(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            Object val = map.get(key);
            if (val instanceof Number n) {
                return n.longValue();
            }
            if (val != null) {
                try {
                    return Long.parseLong(String.valueOf(val));
                } catch (NumberFormatException ignored) {
                    // try next key
                }
            }
        }
        return null;
    }
}
