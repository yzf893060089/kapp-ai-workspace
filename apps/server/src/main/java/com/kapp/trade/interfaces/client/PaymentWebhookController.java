package com.kapp.trade.interfaces.client;

import com.kapp.trade.application.service.WebhookAppService;
import com.kapp.trade.common.ApiResponse;
import com.kapp.trade.domain.enums.PaymentChannel;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class PaymentWebhookController {

    private final WebhookAppService webhookAppService;

    public PaymentWebhookController(WebhookAppService webhookAppService) {
        this.webhookAppService = webhookAppService;
    }

    @PostMapping({"/api/capp/v1/webhooks/{channel}", "/api/trade/v1/webhooks/{channel}"})
    public ApiResponse<Map<String, Object>> receive(
            @PathVariable String channel,
            @RequestBody String payload,
            @RequestHeader Map<String, String> headers) {
        PaymentChannel parsedChannel = PaymentChannel.fromPathSegment(channel);
        return ApiResponse.ok(webhookAppService.ingestWebhook(parsedChannel, payload, headers));
    }
}
